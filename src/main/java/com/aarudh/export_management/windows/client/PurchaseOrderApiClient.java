package com.aarudh.export_management.windows.client;

import com.aarudh.export_management.dto.PurchaseOrderResponse;
import com.aarudh.export_management.model.enums.PoDocumentType;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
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

        String json = """
            {
                "poNumber": "%s",
                "deliveryDate": "%s"
            }
            """.formatted(poNumber, deliveryDate);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/windows/po"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("Response status: " + response.statusCode());
        System.out.println("Response body: " + response.body());
    }
}
