-- Reference setup for the MySQL single-engine topology.
-- Docker initializes tenant_registry via MYSQL_DATABASE and then runs
-- init-registry.sql and init-tenant.sql from this same directory.

CREATE DATABASE IF NOT EXISTS tenant_registry;
CREATE DATABASE IF NOT EXISTS user_tenant1_db;
CREATE DATABASE IF NOT EXISTS user_tenant2_db;
CREATE DATABASE IF NOT EXISTS product_tenant1_db;
CREATE DATABASE IF NOT EXISTS product_tenant2_db;
CREATE DATABASE IF NOT EXISTS order_tenant1_db;
CREATE DATABASE IF NOT EXISTS order_tenant2_db;
