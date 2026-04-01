package com.multitenancy.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TenantDto(
        String tenantId,
        String serviceName,
        String dbUrl,
        String dbUsername,
        String dbPassword,
        boolean active
) {}
