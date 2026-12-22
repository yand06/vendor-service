# vendor-service

Vendor management service: vendor CRUD with soft delete, audit events to Kafka, behind the API gateway.

## Stack

- Java 21
- Spring Boot 3.5.16
- PostgreSQL (JPA + Flyway)
- Kafka (audit producer)
- Port 8082
- Package root `com.laawe.purchasing.vendor`

## Endpoints

Base path `/api/v1/vendor`:

| Method | Path | Access | Summary |
|---|---|---|---|
| GET | `/vendors` | authenticated | Paginated list. Optional `search` and `status` (1 or 2). `page` default 1, `size` default 10 (clamped to 1..100), newest first. Soft-deleted vendors are excluded. |
| GET | `/vendors/{idf}` | authenticated | Vendor detail by UUID `idf`. |
| POST | `/vendors` | ADMIN or SUPERUSER | Create a vendor. Status defaults to ACTIVE (1). |
| PUT | `/vendors/{idf}` | ADMIN or SUPERUSER | Partial update. |
| DELETE | `/vendors/{idf}` | ADMIN or SUPERUSER | Soft delete: sets status DELETED (3). |

Vendor status: `1` ACTIVE, `2` INACTIVE, `3` DELETED. The list filter accepts only 1 and 2.

Downstream security trusts only the gateway: `GatewayHeaderAuthenticationFilter` validates
`X-Gateway-Secret` and builds the authentication from `X-User-ID`, `X-User-Name` and
`X-User-Roles`. Health, Prometheus and OpenAPI paths are public.

## Run

```powershell
.\mvnw.cmd spring-boot:run
```

## Testing

```powershell
.\mvnw.cmd test
```

Tests use `src/test/resources/application-test.yaml`: H2 in PostgreSQL mode (`create-drop`),
Flyway off, Kafka listeners off, a test gateway secret. No Docker needed.

## Configuration

| Variable | Required |
|---|---|
| `DATABASE_URL` | yes |
| `DATABASE_USERNAME` | yes |
| `DATABASE_PASSWORD` | yes |
| `LAAWE_BOOTSTRAP_KFK_SERVER` | yes |
| `GATEWAY_SHARED_SECRET` | yes |
| `TRACING_PROBABILITY` | no (default `1.0`) |
| `ZIPKIN_ENDPOINT` | no (default `http://localhost:9411/api/v2/spans`) |
| `SWAGGER_ENABLED` | no (default `true`) |

Flyway uses its own history table `vendor_schema_history`.

## Dependencies

Depends on `purchasing-common` 1.0.6, resolved from the [JitPack](https://jitpack.io) repository.
Uses Spring Boot web, security, data JPA and validation, Spring Kafka, Flyway with PostgreSQL,
Actuator with Prometheus, Micrometer tracing (Brave + Zipkin), springdoc OpenAPI and Lombok.
H2 is test-scoped.
