package com.multitenancy.tenant.dto;

public record CreateTenantRequest(
        String tenantId,
        String tenantName
) {}
