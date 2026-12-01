# Export Management

Export Management is a production and purchase-order tracking application with a JavaFX desktop client and a Spring Boot REST API. It stores purchase orders and production/material records in PostgreSQL, while uploaded files are stored on the server's filesystem.

## Features

- Create, list, and update purchase orders.
- Record whether an order is domestic or export, its delivery date, and its allocated purchase amount.
- Track the PO status (`INITIATED`, `PROCESSING`, `COMPLETED`, or `CANCELLED`) and view a delivery countdown.
- Track four document types per PO: PO sheet, design sheet, label artwork, and packing material artwork.
- Upload or replace PDF documents, mark a document as pending with a reason, and remove uploaded documents.
- Record dated production entries for yarn dispatch, weaving, stitching, and packing.
- Maintain label, packing material, polybag, and carton-box details and statuses.
- Upload purchase invoices with manually entered amount and currency; totals are grouped by currency and INR purchases are compared with the allocated amount.
- Record dispatch and require the appropriate domestic or export documents before the PO is closed.
- Play a daily 9:00 AM local reminder while the desktop client is running.

Uploading a PO sheet changes a purchase order from `INITIATED` to `PROCESSING`. Each PO can have at most one record per document type. Closed POs are read-only through the application.

## Technology

- Java 21
- Spring Boot 4.1.1, Spring MVC, Spring Data JPA, and Jakarta Bean Validation
- PostgreSQL
- JavaFX 21 with FXML
- Apache Maven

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
mvn spring-boot:run
```

In another terminal, launch the JavaFX desktop client:

```bash
mvn javafx:run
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
| `POST` | `/windows/po/{poId}/dispatch` | Record dispatch; closes the PO after all required documents are uploaded |
| `GET` | `/windows/po/{poId}/production-logs?stage={stage}` | List production entries for a stage |
| `POST` | `/windows/po/{poId}/production-logs` | Add a production entry |
| `DELETE` | `/windows/po/production-logs/{logId}` | Remove a production entry |
| `GET` / `POST` | `/windows/po/{poId}/materials` | List or add material records |
| `PUT` / `DELETE` | `/windows/po/materials/{materialId}` | Update or remove a material record |
| `POST` | `/windows/po/materials/{materialId}/artwork` | Upload material artwork |
| `GET` | `/windows/po/materials/{materialId}/artwork` | Download material artwork |
| `GET` / `POST` | `/windows/po/{poId}/invoices` | List invoice totals or upload an invoice with its amount and currency |
| `GET` / `DELETE` | `/windows/po/invoices/{invoiceId}/file` or `/windows/po/invoices/{invoiceId}` | Download or remove an invoice |

Document types are `PO_SHEET`, `DESIGN_SHEET`, `LABEL_ARTWORK`, and `PACKING_MATERIAL_ARTWORK`. Pending reasons are `CUSTOMER_NOT_ISSUED`, `DESIGNER_NOT_ISSUED`, and `CUSTOMER_NOT_YET_APPROVED`. Purchase-order creation requires a non-blank `poNumber` and a `deliveryDate` in ISO format (`YYYY-MM-DD`).

Production stages are `YARN_DESPATCHED`, `WEAVING_PRODUCTION`, `STITCHING_STATUS`, and `PACKING_STATUS`. Material types and statuses follow the options shown in the desktop client. Domestic dispatch requires `DOMESTIC_INVOICE`, `PACKING_LIST`, and `E_WAY_BILL`; export dispatch requires `EXPORT_INVOICE`, `PACKING_LIST`, `SHIPPING_BILL`, `SEA_WAY_BILL`, and `BILL_OF_LADING`. Purchase budgets are currently treated as INR; invoice totals in other currencies are displayed separately and are not converted.

## Tests

Run the test suite with:

```bash
mvn test
```

The current Spring application-context test requires the configured application dependencies, including a reachable PostgreSQL database.
