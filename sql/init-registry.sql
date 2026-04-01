-- Tenant registry bootstrap for the MySQL single-engine topology.
-- One registry database stores tenant metadata and per-service DB mappings.

USE tenant_registry;

CREATE TABLE IF NOT EXISTS tenants (
    tenant_id VARCHAR(100) NOT NULL,
    tenant_name VARCHAR(200) NOT NULL,
    active BIT(1) NOT NULL,
    created_at DATETIME(6),
    updated_at DATETIME(6),
    PRIMARY KEY (tenant_id)
);

CREATE TABLE IF NOT EXISTS tenant_service_databases (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id VARCHAR(100) NOT NULL,
    service_name VARCHAR(100) NOT NULL,
    db_url VARCHAR(500) NOT NULL,
    db_username VARCHAR(100) NOT NULL,
    db_password VARCHAR(255) NOT NULL,
    active BIT(1) NOT NULL,
    created_at DATETIME(6),
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_tenant_service UNIQUE (tenant_id, service_name),
    CONSTRAINT fk_tenant_service_db_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id)
);

INSERT IGNORE INTO tenants (tenant_id, tenant_name, active, created_at, updated_at)
VALUES
    (
        'tenant1',
        'Tenant One Corporation',
        1,
        NOW(),
        NOW()
    ),
    (
        'tenant2',
        'Tenant Two Ltd',
        1,
        NOW(),
        NOW()
    );

INSERT IGNORE INTO tenant_service_databases
    (tenant_id, service_name, db_url, db_username, db_password, active, created_at, updated_at)
VALUES
    (
        'tenant1',
        'user-service',
        'jdbc:mysql://mysql:3306/user_tenant1_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true',
        'root',
        'root',
        1,
        NOW(),
        NOW()
    ),
    (
        'tenant1',
        'product-service',
        'jdbc:mysql://mysql:3306/product_tenant1_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true',
        'root',
        'root',
        1,
        NOW(),
        NOW()
    ),
    (
        'tenant1',
        'order-service',
        'jdbc:mysql://mysql:3306/order_tenant1_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true',
        'root',
        'root',
        1,
        NOW(),
        NOW()
    ),
    (
        'tenant2',
        'user-service',
        'jdbc:mysql://mysql:3306/user_tenant2_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true',
        'root',
        'root',
        1,
        NOW(),
        NOW()
    ),
    (
        'tenant2',
        'product-service',
        'jdbc:mysql://mysql:3306/product_tenant2_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true',
        'root',
        'root',
        1,
        NOW(),
        NOW()
    ),
    (
        'tenant2',
        'order-service',
        'jdbc:mysql://mysql:3306/order_tenant2_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true',
        'root',
        'root',
        1,
        NOW(),
        NOW()
    );
