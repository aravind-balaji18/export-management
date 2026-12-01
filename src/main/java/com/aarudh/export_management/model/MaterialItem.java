package com.aarudh.export_management.model;

import com.aarudh.export_management.model.enums.MaterialStatus;
import com.aarudh.export_management.model.enums.MaterialType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "po_materials")
@Getter
@Setter
public class MaterialItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "po_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MaterialType type;

    @Column(columnDefinition = "TEXT")
    private String artwork;

    @Column(name = "customer_artwork", columnDefinition = "TEXT")
    private String customerArtwork;

    @Column(name = "artwork_file_name")
    private String artworkFileName;

    @Column(name = "artwork_path")
    private String artworkPath;

    @Column(name = "customer_artwork_file_name")
    private String customerArtworkFileName;

    @Column(name = "customer_artwork_path")
    private String customerArtworkPath;

    @Column(name = "our_artwork_file_name")
    private String ourArtworkFileName;

    @Column(name = "our_artwork_path")
    private String ourArtworkPath;

    @Column(name = "material_size")
    private String size;

    private String quality;

    @Column(name = "order_quantity", precision = 19, scale = 3)
    private BigDecimal orderQuantity;

    private String material;

    @Column(name = "shipping_mark", columnDefinition = "TEXT")
    private String shippingMark;

    @Column(name = "carton_colour")
    private String cartonColour;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MaterialStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
