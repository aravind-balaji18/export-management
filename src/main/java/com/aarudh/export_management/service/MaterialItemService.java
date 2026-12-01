package com.aarudh.export_management.service;

import com.aarudh.export_management.dto.MaterialRequest;
import com.aarudh.export_management.dto.MaterialResponse;
import com.aarudh.export_management.model.MaterialItem;
import com.aarudh.export_management.model.PurchaseOrder;
import com.aarudh.export_management.model.enums.MaterialStatus;
import com.aarudh.export_management.model.enums.MaterialType;
import com.aarudh.export_management.repository.MaterialItemRepository;
import com.aarudh.export_management.repository.PurchaseOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MaterialItemService {
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final MaterialItemRepository materialItemRepository;

    @Value("${file.storage.location}")
    private String storageLocation;

    public List<MaterialResponse> getMaterials(UUID poId) {
        findPurchaseOrder(poId);
        return materialItemRepository.findByPurchaseOrderIdOrderByCreatedAtDesc(poId)
                .stream().map(this::toResponse).toList();
    }

    public MaterialResponse create(UUID poId, MaterialRequest request) {
        PurchaseOrder po = findPurchaseOrder(poId);
        ensureOpen(po);
        validateStatus(request.type(), request.status());
        validateRequest(request);
        MaterialItem item = new MaterialItem();
        item.setPurchaseOrder(po);
        applyRequest(item, request);
        return toResponse(materialItemRepository.save(item));
    }

    public MaterialResponse update(UUID materialId, MaterialRequest request) {
        MaterialItem item = materialItemRepository.findById(materialId)
                .orElseThrow(() -> new IllegalArgumentException("Material not found: " + materialId));
        ensureOpen(item.getPurchaseOrder());
        validateStatus(request.type(), request.status());
        validateRequest(request);
        applyRequest(item, request);
        return toResponse(materialItemRepository.save(item));
    }

    public MaterialResponse uploadArtwork(UUID materialId, MultipartFile file) {
        return uploadMaterialDocument(materialId, file, ArtworkDocument.OUR);
    }

    public MaterialResponse uploadArtworkDocument(UUID materialId, MultipartFile file) {
        return uploadMaterialDocument(materialId, file, ArtworkDocument.ARTWORK);
    }

    public MaterialResponse uploadCustomerArtworkDocument(UUID materialId, MultipartFile file) {
        return uploadMaterialDocument(materialId, file, ArtworkDocument.CUSTOMER);
    }

    private MaterialResponse uploadMaterialDocument(
            UUID materialId,
            MultipartFile file,
            ArtworkDocument document) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Artwork document is required");
        }
        MaterialItem item = materialItemRepository.findById(materialId)
                .orElseThrow(() -> new IllegalArgumentException("Material not found: " + materialId));
        ensureOpen(item.getPurchaseOrder());
        try {
            String extension = safeExtension(file.getOriginalFilename());
            String fileName = materialId + "_" + UUID.randomUUID() + extension;
            Path directory = Paths.get(storageLocation, item.getPurchaseOrder().getPoNumber(), "materials");
            Files.createDirectories(directory);
            Path target = directory.resolve(fileName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            String relativePath = Paths.get(item.getPurchaseOrder().getPoNumber(), "materials", fileName).toString();
            String previousPath = switch (document) {
                case ARTWORK -> item.getArtworkPath();
                case CUSTOMER -> item.getCustomerArtworkPath();
                case OUR -> item.getOurArtworkPath();
            };
            switch (document) {
                case ARTWORK -> {
                    item.setArtworkFileName(file.getOriginalFilename());
                    item.setArtworkPath(relativePath);
                }
                case CUSTOMER -> {
                    item.setCustomerArtworkFileName(file.getOriginalFilename());
                    item.setCustomerArtworkPath(relativePath);
                }
                case OUR -> {
                    item.setOurArtworkFileName(file.getOriginalFilename());
                    item.setOurArtworkPath(relativePath);
                }
            }
            MaterialResponse response = toResponse(materialItemRepository.save(item));
            if (previousPath != null) {
                Files.deleteIfExists(Paths.get(storageLocation, previousPath));
            }
            return response;
        } catch (IOException e) {
            throw new RuntimeException("Failed to store material artwork", e);
        }
    }

    public Resource getArtworkDocument(UUID materialId) {
        return getMaterialDocument(materialId, ArtworkDocument.ARTWORK);
    }

    public Resource getCustomerArtworkDocument(UUID materialId) {
        return getMaterialDocument(materialId, ArtworkDocument.CUSTOMER);
    }

    public Resource getArtworkFile(UUID materialId) {
        return getMaterialDocument(materialId, ArtworkDocument.OUR);
    }

    private Resource getMaterialDocument(UUID materialId, ArtworkDocument document) {
        MaterialItem item = materialItemRepository.findById(materialId)
                .orElseThrow(() -> new IllegalArgumentException("Material not found: " + materialId));
        String relativePath = switch (document) {
            case ARTWORK -> item.getArtworkPath();
            case CUSTOMER -> item.getCustomerArtworkPath();
            case OUR -> item.getOurArtworkPath();
        };
        if (relativePath == null) {
            throw new IllegalArgumentException(document.displayName + " has not been uploaded for material: " + materialId);
        }
        Path path = Paths.get(storageLocation, relativePath);
        FileSystemResource resource = new FileSystemResource(path);
        if (!resource.exists() || !resource.isReadable()) {
            throw new IllegalArgumentException(document.displayName + " file not found: " + materialId);
        }
        return resource;
    }

    public void delete(UUID materialId) {
        MaterialItem item = materialItemRepository.findById(materialId)
                .orElseThrow(() -> new IllegalArgumentException("Material not found: " + materialId));
        ensureOpen(item.getPurchaseOrder());
        try {
            for (String relativePath : new String[] {
                    item.getArtworkPath(), item.getCustomerArtworkPath(), item.getOurArtworkPath()
            }) {
                if (relativePath != null) {
                    Files.deleteIfExists(Paths.get(storageLocation, relativePath));
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to remove material artwork", e);
        }
        materialItemRepository.delete(item);
    }

    private PurchaseOrder findPurchaseOrder(UUID poId) {
        return purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("PO not found: " + poId));
    }

    private void applyRequest(MaterialItem item, MaterialRequest request) {
        if (request.orderQuantity() != null && request.orderQuantity().signum() < 0) {
            throw new IllegalArgumentException("Order quantity must be zero or greater");
        }
        item.setType(request.type());
        item.setArtwork(request.artwork());
        item.setCustomerArtwork(request.customerArtwork());
        item.setSize(request.size());
        item.setQuality(request.quality());
        item.setOrderQuantity(request.orderQuantity());
        item.setMaterial(request.material());
        item.setShippingMark(request.shippingMark());
        item.setCartonColour(request.cartonColour());
        item.setStatus(request.status());
    }

    private void validateRequest(MaterialRequest request) {
        if (request.orderQuantity() != null && request.orderQuantity().signum() < 0) {
            throw new IllegalArgumentException("Order quantity must be zero or greater");
        }
        switch (request.type()) {
            case LABEL -> {
                if (request.quality() != null
                        && !List.of("Taffeta", "Satin", "Woven").contains(request.quality())) {
                    throw new IllegalArgumentException("Label quality must be Taffeta, Satin, or Woven");
                }
            }
            case PACKING_MATERIAL -> { }
            case POLYBAG -> {
                if (request.material() != null && !"LD".equals(request.material()) && !"PP".equals(request.material())) {
                    throw new IllegalArgumentException("Polybag material must be LD or PP");
                }
            }
            case CARTON_BOX -> {
                if (request.quality() != null
                        && !List.of("3 ply", "5 ply", "7 ply", "9 ply").contains(request.quality())) {
                    throw new IllegalArgumentException("Carton quality must be 3, 5, 7, or 9 ply");
                }
            }
        }
    }

    private void ensureOpen(PurchaseOrder purchaseOrder) {
        if (purchaseOrder.getClosedAt() != null) {
            throw new IllegalStateException("Materials on a closed purchase order cannot be changed");
        }
    }

    private void validateStatus(MaterialType type, MaterialStatus status) {
        boolean valid = switch (type) {
            case LABEL -> switch (status) {
                case AWAITING_SIZE_CONFIRMATION, AWAITING_FOR_APPROVAL, DESIGNING, ORDERED, RECEIVED -> true;
                default -> false;
            };
            case PACKING_MATERIAL -> switch (status) {
                case CUSTOMER_PENDING, OUR_ARTWORK_PENDING, AWAITING_FOR_APPROVAL, CORRECTIONS -> true;
                default -> false;
            };
            case POLYBAG, CARTON_BOX -> switch (status) {
                case AWAITING_SIZE_CONFIRMATION, ORDERED, RECEIVED -> true;
                default -> false;
            };
        };
        if (!valid) {
            throw new IllegalArgumentException("Status " + status + " is not valid for " + type);
        }
    }

    private MaterialResponse toResponse(MaterialItem item) {
        return new MaterialResponse(item.getId(), item.getType(), item.getArtwork(),
                item.getCustomerArtwork(), item.getArtworkFileName(), item.getCustomerArtworkFileName(),
                item.getOurArtworkFileName(), item.getSize(),
                item.getQuality(), item.getOrderQuantity(), item.getMaterial(),
                item.getShippingMark(), item.getCartonColour(), item.getStatus());
    }

    private enum ArtworkDocument {
        ARTWORK("Artwork document"),
        CUSTOMER("Custom artwork document"),
        OUR("Our artwork");

        private final String displayName;

        ArtworkDocument(String displayName) {
            this.displayName = displayName;
        }
    }

    private String safeExtension(String originalName) {
        if (originalName == null) {
            return "";
        }
        String extension = originalName.substring(originalName.lastIndexOf('/') + 1);
        extension = extension.substring(extension.lastIndexOf('\\') + 1);
        int dot = extension.lastIndexOf('.');
        return dot >= 0 ? extension.substring(dot) : "";
    }
}
