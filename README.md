# Sun Baby Payment Service (`sunbaby-payment-service`)

**Monthly Class Payment & Receipt Verification Microservice** for the **Sun Baby English Student Management System** (ITS 2130 – Enterprise Cloud Architecture).

## Role in Architecture
- **Parent Repository:** `sunbaby-backend-services` (Git submodule)
- **Port:** `8082`
- **Database & Storage:** MongoDB (`db_payment`) + Google Cloud Storage (private receipt bucket)
- **Stack:** Java 25, Spring Boot, Spring Data MongoDB, Spring Cloud OpenFeign & Resilience4j, GCS SDK
- **Responsibilities:** Fee structures, monthly class payment records, payment receipt uploading (no online payment gateways), admin receipt review/approval/rejection workflows, and payment audit trails.

## Status
Repository structure initialized. Application implementation pending design approval.
