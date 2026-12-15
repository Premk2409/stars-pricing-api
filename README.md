# Stars Pricing API (`stars-pricing-api`)

Spring Boot 4.2.0 / Java 25 REST API serving operational pricing data for **MCOM** and **BCOM** from PostgreSQL.

## Architecture
- **Framework:** Spring Boot 4.2.0 / Spring Framework 7 / Java 25
- **Database:** PostgreSQL 16 (Cloud SQL) with Flyway migrations
- **Concurrency:** Java 25 Virtual Threads (`spring.threads.virtual.enabled: true`)
- **Engine:** 3-Tier Pricing Precedence Engine (`UPC_SPECIFIC > COLORWAY_INHERITED > PRODUCT_INHERITED > BASE_TICKET`)

## Key Endpoints
```http
GET /api/v1/tenants/{tenant}/products/{productId}/summary
GET /api/v1/tenants/{tenant}/products/{productId}?view=CURRENT
GET /api/v1/tenants/{tenant}/products/{productId}/colorways?view=CURRENT
GET /api/v1/tenants/{tenant}/products/{productId}/upcs?view=CURRENT
GET /api/v1/tenants/{tenant}/prices/{type}/{businessId}
POST /api/v1/tenants/{tenant}/prices/resolve-batch
GET /swagger-ui.html
```

## Local Development
```bash
mvn clean test
mvn spring-boot:run
```
