package com.multitenancy.tenant.controller;

import com.multitenancy.tenant.dto.CreateTenantRequest;
import com.multitenancy.tenant.dto.TenantDatabaseConfigResponse;
import com.multitenancy.tenant.dto.TenantResponse;
import com.multitenancy.tenant.dto.TenantServiceDatabaseResponse;
import com.multitenancy.tenant.service.TenantService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    public ResponseEntity<List<TenantResponse>> getAllTenants() {
        return ResponseEntity.ok(tenantService.getAllTenants());
    }

    @GetMapping("/{tenantId}")
    public ResponseEntity<TenantResponse> getTenantById(@PathVariable String tenantId) {
        return ResponseEntity.ok(tenantService.getTenantById(tenantId));
    }

    @GetMapping("/{tenantId}/services")
    public ResponseEntity<List<TenantServiceDatabaseResponse>> getTenantServiceDatabases(
            @PathVariable String tenantId) {
        return ResponseEntity.ok(tenantService.getTenantServiceDatabases(tenantId));
    }

    @GetMapping("/{tenantId}/services/{serviceName}/database")
    public ResponseEntity<TenantDatabaseConfigResponse> getDatabaseConfig(
            @PathVariable String tenantId,
            @PathVariable String serviceName) {
        return ResponseEntity.ok(tenantService.getDatabaseConfig(tenantId, serviceName));
    }

    @PostMapping
    public ResponseEntity<TenantResponse> createTenant(@RequestBody CreateTenantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.createTenant(request));
    }

    @DeleteMapping("/{tenantId}")
    public ResponseEntity<Void> deactivateTenant(@PathVariable String tenantId) {
        tenantService.deactivateTenant(tenantId);
        return ResponseEntity.noContent().build();
    }
}
