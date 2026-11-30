# Export Management

Export Management is a purchase-order tracking application with a JavaFX desktop client and a Spring Boot REST API. It stores purchase orders and document status in PostgreSQL, while uploaded PDF files are stored on the server's filesystem.

## Features

- Create, list, and update purchase orders.
- Track the PO status (`INITIATED`, `PROCESSING`, `COMPLETED`, or `CANCELLED`).
- Track four document types per PO: PO sheet, design sheet, label artwork, and packing material artwork.
- Upload or replace PDF documents, mark a document as pending with a reason, and remove uploaded documents.
- View document status and pending reasons in the desktop tracking screen.

Uploading a PO sheet changes a purchase order from `INITIATED` to `PROCESSING`. Each PO can have at most one record per document type.

## Technology

- Java 21
- Spring Boot 4.1.1, Spring MVC, Spring Data JPA, and Jakarta Bean Validation
- PostgreSQL
- JavaFX 21 with FXML
- Maven (the Maven Wrapper is included)

## Project layout

```text
src/main/java/com/aarudh/export_management/
  ExportManagementApplication.java       Spring Boot entry point
  JavaFxApplication.java                 JavaFX entry point
  controller/                            REST API controllers
  dto/                                   API request and response types
  model/                                 JPA entities and enums
  repository/                            Spring Data repositories
  service/                               Purchase-order and document workflows
  windows/                               JavaFX API client, views, and controllers
src/main/resources/
  application.properties                Application and database configuration
  com/aarudh/export_management/po/       JavaFX FXML screens
src/test/                                Automated tests
```

## Prerequisites

- JDK 21
- PostgreSQL
- A writable directory for uploaded PDFs

## Configuration

The application settings are in `src/main/resources/application.properties`. Configure the PostgreSQL connection and `file.storage.location` for your environment before starting the application. The checked-in file uses local-development settings, including a Windows-specific document directory; override these settings rather than relying on that path on another machine.

Spring Boot supports environment-variable overrides. For example:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/postgres
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD='<your-local-password>'
export FILE_STORAGE_LOCATION=/path/to/po-documents
```

The configured database must exist and be accessible to the application. Hibernate is currently set to update the schema automatically (`spring.jpa.hibernate.ddl-auto=update`).

## Run

Start the REST API from the repository root:

```bash
./mvnw spring-boot:run
```

In another terminal, launch the JavaFX desktop client:

```bash
./mvnw javafx:run
```

The API listens on port `8080` by default and uses the `/api/v1` context path. The desktop client currently connects to `http://localhost:8080/api/v1`, so run the API locally at that address when using the client.

## REST API

All routes below are prefixed with `/api/v1`.

| Method | Route | Purpose |
| --- | --- | --- |
| `GET` | `/windows/po` | List purchase orders and document statuses |
| `POST` | `/windows/po` | Create a purchase order |
| `PUT` | `/windows/po/{poId}` | Update a purchase order |
| `POST` | `/windows/po/{poId}/documents?documentType={type}` | Upload a PDF (`file`) or record a pending reason (`pendingReason`) |
| `GET` | `/windows/po/{poId}/documents/{documentType}` | Download a document by PO and type |
| `GET` | `/windows/po/documents/{documentId}` | Download a document by ID |
| `DELETE` | `/windows/po/{poId}/documents/{documentType}` | Remove an uploaded document by PO and type |
| `DELETE` | `/windows/po/documents/{documentId}` | Remove an uploaded document by ID |

Document types are `PO_SHEET`, `DESIGN_SHEET`, `LABEL_ARTWORK`, and `PACKING_MATERIAL_ARTWORK`. Pending reasons are `CUSTOMER_NOT_ISSUED`, `DESIGNER_NOT_ISSUED`, and `CUSTOMER_NOT_YET_APPROVED`. Purchase-order creation requires a non-blank `poNumber` and a `deliveryDate` in ISO format (`YYYY-MM-DD`).

## Tests

Run the test suite with:

```bash
./mvnw test
```

The current Spring application-context test requires the configured application dependencies, including a reachable PostgreSQL database.
