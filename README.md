# Multi-Tenancy Microservices Demo

This repository is a small Spring Boot system that shows tenant-aware routing with an API gateway, a central tenant registry, and service-owned MySQL databases.

## Modules

- `api-gateway` exposes the public API on `http://localhost:8080`
- `tenant-service` stores tenant metadata and per-service database mappings on `http://localhost:8085`
- `user-service` serves `/api/users` on `http://localhost:8081`
- `product-service` serves `/api/products` on `http://localhost:8082`
- `order-service` serves `/api/orders` on `http://localhost:8083`
- `common-multitenancy-lib` contains the shared tenant filter, datasource routing, and tenant-service client
- `frontend-poc` is a lightweight browser UI for manual testing

## Architecture

The current Docker setup uses one MySQL container with multiple databases:

- `tenant_registry`
- `user_tenant1_db`
- `user_tenant2_db`
- `product_tenant1_db`
- `product_tenant2_db`
- `order_tenant1_db`
- `order_tenant2_db`

Each business service owns its own tenant-specific database. The tenant registry stores the JDBC connection details that the services resolve at runtime.

## Request Flow

1. Clients send every request through the gateway.
2. Tenant-scoped routes must include `X-Tenant-ID`.
3. The gateway validates the header and forwards the request.
4. The target service asks `tenant-service` for the database config that matches the tenant and the current service.
5. The shared datasource router selects or creates a cached datasource for that tenant.

Tenant management endpoints are excluded from tenant header validation.

## Running Locally

Build the Maven modules with Java 17:

```powershell
powershell -ExecutionPolicy Bypass -File .\build-java17.ps1
```

Build and start the Docker stack:

```powershell
powershell -ExecutionPolicy Bypass -File .\run-docker-java17.ps1
```

Stop everything and remove the containers and volumes:

```powershell
docker compose down -v
```

## Frontend

Start the test UI after the backend is up:

```powershell
powershell -ExecutionPolicy Bypass -File .\frontend-poc\start-frontend.ps1
```

Open `http://localhost:4173`.

The UI talks to the gateway at `http://localhost:8080` and lets you:

- switch tenants
- create and list users
- create and list products
- create and list orders
- inspect the request log from the browser

## Seed Data

The SQL bootstrap creates two tenants, `tenant1` and `tenant2`, plus the service databases they need.

If you register an additional tenant through the UI or API, the project creates tenant metadata and the expected database URLs, but it does not provision new MySQL databases automatically. For a new tenant to work end-to-end, the matching databases still need to exist.

## Useful Files

- `docker-compose.yml`
- `sql/init-registry.sql`
- `sql/init-tenant.sql`
- `common-multitenancy-lib/src/main/java/com/multitenancy/common/config/MultiTenancyAutoConfiguration.java`
- `common-multitenancy-lib/src/main/java/com/multitenancy/common/datasource/TenantDataSourceRouter.java`
- `api-gateway/src/main/java/com/multitenancy/gateway/config/GatewayConfig.java`
- `api-gateway/src/main/java/com/multitenancy/gateway/filter/TenantValidationFilter.java`
- `frontend-poc/app.js`
