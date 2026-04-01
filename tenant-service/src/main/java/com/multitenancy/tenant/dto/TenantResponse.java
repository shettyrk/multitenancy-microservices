package com.multitenancy.tenant.dto;

public record TenantResponse(
        String tenantId,
        String tenantName,
        boolean active,
        java.time.LocalDateTime createdAt,
        java.time.LocalDateTime updatedAt
) {}
