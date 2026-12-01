package com.aarudh.export_management.windows.client;

import com.aarudh.export_management.dto.PurchaseOrderResponse;
import com.aarudh.export_management.dto.CreateProductionLogRequest;
import com.aarudh.export_management.dto.MaterialRequest;
import com.aarudh.export_management.dto.MaterialResponse;
import com.aarudh.export_management.dto.ProductionLogResponse;
import com.aarudh.export_management.dto.PurchaseInvoiceResponse;
import com.aarudh.export_management.dto.PurchaseInvoiceTotalsResponse;
import com.aarudh.export_management.model.enums.OrderType;
import com.aarudh.export_management.model.enums.ProductionStage;
import com.aarudh.export_management.model.enums.PoDocumentType;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.awt.Desktop;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PurchaseOrderApiClient {
    private static final String BASE_URL = "http://localhost:8080/api/v1";
    private final HttpClient httpClient;
    private ObjectMapper objectMapper = new ObjectMapper();

    public PurchaseOrderApiClient() {
        this.httpClient = HttpClient.newHttpClient();
    }

    public void uploadDocument(UUID poId, PoDocumentType documentType, File file)
            throws Exception {

        String boundary = "----JavaFXBoundary" + UUID.randomUUID();
        String lineBreak = "\r\n";
        byte[] fileBytes = Files.readAllBytes(file.toPath());
        ByteArrayOutputStream body = new ByteArrayOutputStream();

        // File part
        body.write(("--" + boundary + lineBreak).getBytes(StandardCharsets.UTF_8));

        body.write((
                "Content-Disposition: form-data; name=\"file\"; filename=\""
                        + file.getName() + "\""
                        + lineBreak
        ).getBytes(StandardCharsets.UTF_8));

        body.write((
                "Content-Type: application/pdf"
                        + lineBreak + lineBreak
        ).getBytes(StandardCharsets.UTF_8));

        body.write(fileBytes);
        body.write(lineBreak.getBytes(StandardCharsets.UTF_8));

        // End multipart
        body.write(
                ("--" + boundary + "--" + lineBreak)
                        .getBytes(StandardCharsets.UTF_8)
        );

        String url = BASE_URL
                + "/windows/po/"
                + poId
                + "/documents?documentType="
                + documentType.name();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary
                )
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();

        HttpResponse<String> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        if (response.statusCode() != 201) {
            throw new RuntimeException(
                    "Failed to upload document. Status: "
                            + response.statusCode()
                            + ", Response: "
                            + response.body()
            );
        }

    }

    public void openDocument(UUID poId, PoDocumentType documentType) throws Exception {
        openDownloadedFile(BASE_URL + "/windows/po/" + poId + "/documents/" + documentType.name(),
                ".pdf", "Failed to fetch document");
    }

    public void openMaterialArtwork(UUID materialId, String fileName) throws Exception {
        openDownloadedFile(BASE_URL + "/windows/po/materials/" + materialId + "/artwork",
                extension(fileName), "Failed to fetch material artwork");
    }

    public void uploadArtworkDocument(UUID materialId, File file) throws Exception {
        sendFile(BASE_URL + "/windows/po/materials/" + materialId + "/artwork-document", file, null);
    }

    public void openArtworkDocument(UUID materialId, String fileName) throws Exception {
        openDownloadedFile(BASE_URL + "/windows/po/materials/" + materialId + "/artwork-document",
                extension(fileName), "Failed to fetch artwork document");
    }

    public void uploadCustomerArtworkDocument(UUID materialId, File file) throws Exception {
        sendFile(BASE_URL + "/windows/po/materials/" + materialId + "/customer-artwork-document", file, null);
    }

    public void openCustomerArtworkDocument(UUID materialId, String fileName) throws Exception {
        openDownloadedFile(BASE_URL + "/windows/po/materials/" + materialId + "/customer-artwork-document",
                extension(fileName), "Failed to fetch custom artwork document");
    }

    public void openPurchaseInvoice(UUID invoiceId, String fileName) throws Exception {
        openDownloadedFile(BASE_URL + "/windows/po/invoices/" + invoiceId + "/file",
                extension(fileName), "Failed to fetch purchase invoice");
    }

    public void updatePurchaseOrder(UUID poId, String poNumber, String deliveryDate, String status)
            throws Exception {

        String json = """
        {
            "poNumber": "%s",
            "deliveryDate": "%s",
            "status": "%s"
        }
        """.formatted(
                poNumber,
                deliveryDate,
                status
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        BASE_URL + "/windows/po/" + poId
                ))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "Failed to update purchase order. Status: "
                            + response.statusCode()
                            + ", Response: "
                            + response.body()
            );
        }
    }

    public void updatePurchaseOrder(UUID poId, String poNumber, String deliveryDate,
                                    String status, OrderType orderType,
                                    BigDecimal allocatedAmount) throws Exception {
        String json = objectMapper.writeValueAsString(Map.of(
                "poNumber", poNumber,
                "deliveryDate", deliveryDate,
                "status", status,
                "orderType", orderType.name(),
                "allocatedPurchaseAmount", allocatedAmount
        ));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po/" + poId))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json)).build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureStatus(response, 200, "Failed to update purchase order");
    }

    public void removeDocument(UUID documentId) throws Exception {
        String url = BASE_URL + "/windows/po/documents/" + documentId;
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).DELETE().build();
        HttpResponse<String> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 204) {
            throw new RuntimeException(
                    "Failed to remove document. Status: " + response.statusCode()
                            + ", Response: " + response.body());
        }
    }

    public List<PurchaseOrderResponse> getAllPurchaseOrders() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po"))
                .GET()
                .build();

        HttpResponse<String> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "Failed to fetch purchase orders. Status: "
                            + response.statusCode()
            );
        }

        return objectMapper.readValue(
                response.body(),
                objectMapper.getTypeFactory()
                        .constructCollectionType(List.class, PurchaseOrderResponse.class)
        );
    }

    public void createPurchaseOrder(String poNumber, String deliveryDate) throws Exception {
        createPurchaseOrder(poNumber, deliveryDate, OrderType.DOMESTIC, BigDecimal.ZERO);
    }

    public void createPurchaseOrder(String poNumber, String deliveryDate,
                                    OrderType orderType, BigDecimal allocatedAmount) throws Exception {

        String json = objectMapper.writeValueAsString(Map.of(
                "poNumber", poNumber,
                "deliveryDate", deliveryDate,
                "orderType", orderType.name(),
                "allocatedPurchaseAmount", allocatedAmount
        ));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 201) {
            throw new RuntimeException("Failed to create purchase order. Status: "
                    + response.statusCode() + ", Response: " + response.body());
        }
    }

    public List<ProductionLogResponse> getProductionLogs(UUID poId, ProductionStage stage) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po/" + poId + "/production-logs?stage=" + stage.name()))
                .GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureStatus(response, 200, "Failed to fetch production logs");
        return objectMapper.readValue(response.body(), objectMapper.getTypeFactory()
                .constructCollectionType(List.class, ProductionLogResponse.class));
    }

    public void addProductionLog(UUID poId, CreateProductionLogRequest log) throws Exception {
        sendJson("POST", BASE_URL + "/windows/po/" + poId + "/production-logs",
                objectMapper.writeValueAsString(log), 201, "Failed to save production log");
    }

    public List<MaterialResponse> getMaterials(UUID poId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po/" + poId + "/materials"))
                .GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureStatus(response, 200, "Failed to fetch materials");
        return objectMapper.readValue(response.body(), objectMapper.getTypeFactory()
                .constructCollectionType(List.class, MaterialResponse.class));
    }

    public MaterialResponse saveMaterial(UUID poId, MaterialRequest material, UUID materialId) throws Exception {
        String method = materialId == null ? "POST" : "PUT";
        String url = materialId == null
                ? BASE_URL + "/windows/po/" + poId + "/materials"
                : BASE_URL + "/windows/po/materials/" + materialId;
        HttpResponse<String> response = sendJson(method, url, objectMapper.writeValueAsString(material),
                materialId == null ? 201 : 200, "Failed to save material");
        return objectMapper.readValue(response.body(), MaterialResponse.class);
    }

    public void deleteMaterial(UUID materialId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po/materials/" + materialId))
                .DELETE().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureStatus(response, 204, "Failed to remove material");
    }

    public void uploadMaterialArtwork(UUID materialId, File file) throws Exception {
        sendFile(BASE_URL + "/windows/po/materials/" + materialId + "/artwork", file, null);
    }

    public PurchaseInvoiceTotalsResponse getPurchaseInvoices(UUID poId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po/" + poId + "/invoices"))
                .GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureStatus(response, 200, "Failed to fetch purchase invoices");
        return objectMapper.readValue(response.body(), PurchaseInvoiceTotalsResponse.class);
    }

    public void uploadPurchaseInvoice(UUID poId, BigDecimal amount, String currency, File file) throws Exception {
        sendFile(BASE_URL + "/windows/po/" + poId + "/invoices?amount=" + amount
                + "&currencyCode=" + currency, file, null);
    }

    public void startDispatch(UUID poId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po/" + poId + "/dispatch"))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureStatus(response, 200, "Failed to start dispatch");
    }

    private HttpResponse<String> sendJson(String method, String url, String json,
                                          int expectedStatus, String failureMessage) throws Exception {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json)).build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureStatus(response, expectedStatus, failureMessage);
        return response;
    }

    private void sendFile(String url, File file, Map<String, String> fields) throws Exception {
        String boundary = "----JavaFXBoundary" + UUID.randomUUID();
        String lineBreak = "\r\n";
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        if (fields != null) {
            for (Map.Entry<String, String> field : fields.entrySet()) {
                body.write(("--" + boundary + lineBreak).getBytes(StandardCharsets.UTF_8));
                body.write(("Content-Disposition: form-data; name=\"" + field.getKey() + "\""
                        + lineBreak + lineBreak + field.getValue() + lineBreak).getBytes(StandardCharsets.UTF_8));
            }
        }
        body.write(("--" + boundary + lineBreak).getBytes(StandardCharsets.UTF_8));
        body.write(("Content-Disposition: form-data; name=\"file\"; filename=\""
                + file.getName() + "\"" + lineBreak + "Content-Type: application/octet-stream"
                + lineBreak + lineBreak).getBytes(StandardCharsets.UTF_8));
        body.write(Files.readAllBytes(file.toPath()));
        body.write(lineBreak.getBytes(StandardCharsets.UTF_8));
        body.write(("--" + boundary + "--" + lineBreak).getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 201 && response.statusCode() != 200) {
            throw new RuntimeException("Failed to upload file. Status: " + response.statusCode()
                    + ", Response: " + response.body());
        }
    }

    private void ensureStatus(HttpResponse<String> response, int expectedStatus, String message) {
        if (response.statusCode() != expectedStatus) {
            throw new RuntimeException(message + ". Status: " + response.statusCode()
                    + ", Response: " + response.body());
        }
    }

    private void openDownloadedFile(String url, String suffix, String failureMessage) throws Exception {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
        HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            throw new RuntimeException(failureMessage + ". Status: " + response.statusCode());
        }
        File file = Files.createTempFile("export-management-", suffix).toFile();
        Files.write(file.toPath(), response.body());
        file.deleteOnExit();
        if (!Desktop.isDesktopSupported()) {
            throw new IOException("Opening files is not supported on this computer");
        }
        Desktop.getDesktop().open(file);
    }

    private String extension(String fileName) {
        if (fileName == null) return ".bin";
        String baseName = fileName.substring(Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
        int dot = baseName.lastIndexOf('.');
        if (dot < 0) return ".bin";
        String extension = baseName.substring(dot).toLowerCase(java.util.Locale.ROOT);
        return List.of(".pdf", ".xlsx", ".xls", ".png", ".jpg", ".jpeg",
                        ".ai", ".eps", ".svg", ".tif", ".tiff", ".doc", ".docx")
                .contains(extension)
                ? extension : ".bin";
    }
}
