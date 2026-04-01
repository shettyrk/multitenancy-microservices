package com.multitenancy.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when:
 *   1. X-Tenant-ID header is missing (caught in TenantFilter)
 *   2. Tenant ID is provided but not found in tenant-service registry
 *   3. TenantContext is empty when DataSource is needed
 *
 * @ResponseStatus(HttpStatus.NOT_FOUND) ensures Spring MVC returns HTTP 404
 * automatically when this exception propagates to the controller layer.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class TenantNotFoundException extends RuntimeException {

    private final String tenantId;

    public TenantNotFoundException(String message) {
        super(message);
        this.tenantId = null;
    }

    public TenantNotFoundException(String tenantId, String message) {
        super(message);
        this.tenantId = tenantId;
    }

    public TenantNotFoundException(String tenantId, String message, Throwable cause) {
        super(message, cause);
        this.tenantId = tenantId;
    }

    public String getTenantId() {
        return tenantId;
    }
}
