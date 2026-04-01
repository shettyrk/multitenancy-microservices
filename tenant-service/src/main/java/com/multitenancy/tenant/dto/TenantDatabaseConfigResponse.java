package com.multitenancy.tenant.dto;

public record TenantDatabaseConfigResponse(
        String tenantId,
        String serviceName,
        String dbUrl,
        String dbUsername,
        String dbPassword,
        boolean active
) {}
