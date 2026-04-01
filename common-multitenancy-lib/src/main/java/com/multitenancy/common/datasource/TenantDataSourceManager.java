package com.multitenancy.common.datasource;

import com.multitenancy.common.client.TenantServiceClient;
import com.multitenancy.common.dto.TenantDto;
import com.multitenancy.common.exception.TenantNotFoundException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class TenantDataSourceManager {

    private static final Logger log = LoggerFactory.getLogger(TenantDataSourceManager.class);

    private final ConcurrentHashMap<String, DataSource> dataSourceCache = new ConcurrentHashMap<>();
    private final TenantServiceClient tenantServiceClient;
    private final String serviceName;

    public TenantDataSourceManager(TenantServiceClient tenantServiceClient, String serviceName) {
        this.tenantServiceClient = tenantServiceClient;
        this.serviceName = serviceName;
    }

    public DataSource getDataSource(String tenantId) {
        String cacheKey = buildCacheKey(tenantId);
        return dataSourceCache.computeIfAbsent(cacheKey, ignored -> createDataSource(tenantId));
    }

    private DataSource createDataSource(String tenantId) {
        log.info("Loading datasource for tenant {} in {}", tenantId, serviceName);

        TenantDto tenantDto = fetchTenantConfig(tenantId);

        HikariConfig config = new HikariConfig();
        config.setPoolName("HikariPool-" + serviceName + "-" + tenantId);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(tenantDto.dbUrl());
        config.setUsername(tenantDto.dbUsername());
        config.setPassword(tenantDto.dbPassword());
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);
        config.setKeepaliveTime(300000);
        config.setConnectionTestQuery("SELECT 1");

        return new HikariDataSource(config);
    }

    private TenantDto fetchTenantConfig(String tenantId) {
        try {
            TenantDto tenantDto = tenantServiceClient.getDatabaseConfig(tenantId, serviceName);
            if (tenantDto == null) {
                throw new TenantNotFoundException(
                        tenantId,
                        "Tenant '" + tenantId + "' not found in tenant registry for service '" + serviceName + "'"
                );
            }
            return tenantDto;
        } catch (TenantNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to fetch config for tenant {} in {}", tenantId, serviceName, e);
            throw new TenantNotFoundException(
                    tenantId,
                    "Unable to resolve tenant '" + tenantId + "' for service '" + serviceName + "': " + e.getMessage(),
                    e
            );
        }
    }

    private String buildCacheKey(String tenantId) {
        return serviceName + "::" + tenantId;
    }

    public void evictDataSource(String tenantId) {
        DataSource dataSource = dataSourceCache.remove(buildCacheKey(tenantId));
        if (dataSource instanceof HikariDataSource hikariDataSource) {
            log.info("Closing datasource for tenant {} in {}", tenantId, serviceName);
            hikariDataSource.close();
        }
    }

    public int getCachedDataSourceCount() {
        return dataSourceCache.size();
    }

    public Set<String> getCachedTenantIds() {
        return Collections.unmodifiableSet(dataSourceCache.keySet());
    }
}
