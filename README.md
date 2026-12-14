# Sun Baby Payment Service (`sunbaby-payment-service`)

**Monthly Class Payment & GCS Receipt Verification Microservice** for the **Sun Baby English Student Management System** (ITS 2130 – Enterprise Cloud Architecture).

## Role in Architecture
- **Parent Repository:** `sunbaby-backend-services` (Git submodule)
- **Port:** `8082`
- **Database & Storage:** MongoDB (`db_payment`) + Google Cloud Storage (private receipt bucket)
- **Stack:** Java 25, Spring Boot `4.0.10`, Spring Cloud `2025.1.5`, Spring Data MongoDB, Spring Security (RS256 JWKS), OpenFeign + Resilience4j, Google Cloud Storage SDK `2.81.0`

## Implemented Capabilities (Phase 3)
- **Fee Structures & Monthly Generation:** `/api/v1/fee-structures`, `/api/v1/payments/generate-monthly`
- **Receipt Upload (GCS, Zero Online Payment Gateways):** `/api/v1/payments/{id}/receipt` (5 MB limit, magic-byte validation for JPEG/PNG/PDF, compensating GCS delete on DB failure)
- **Secure Receipt Access:** `/api/v1/payments/{id}/receipts/{receiptId}/download-url` (10-minute GCS V4 Signed URL)
- **Admin Review & Reports:** `/api/v1/payments/{id}/review` (`PENDING` / `APPROVED` / `REJECTED` with mandatory rejection reason & audit trail), `/api/v1/payments/reports/monthly-summary`

## Build, Test & Run (Java 25, Non-Containerized)

```powershell
$env:JAVA_HOME = "C:\Users\USER\.jdks\jdk-25.0.5.1+2"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

# Build & run all unit, MongoDB repository, security, and integration tests
mvn clean test package

# Run against local MongoDB & GCP ADC
java -jar target/sunbaby-payment-service-0.1.0-SNAPSHOT.jar
```
