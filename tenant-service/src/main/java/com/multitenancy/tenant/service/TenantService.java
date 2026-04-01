package com.multitenancy.tenant.service;

import com.multitenancy.tenant.dto.CreateTenantRequest;
import com.multitenancy.tenant.dto.TenantDatabaseConfigResponse;
import com.multitenancy.tenant.dto.TenantResponse;
import com.multitenancy.tenant.dto.TenantServiceDatabaseResponse;
import com.multitenancy.tenant.entity.Tenant;
import com.multitenancy.tenant.entity.TenantServiceDatabase;
import com.multitenancy.tenant.repository.TenantRepository;
import com.multitenancy.tenant.repository.TenantServiceDatabaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class TenantService {

    private static final Logger log = LoggerFactory.getLogger(TenantService.class);
    private static final List<String> SUPPORTED_SERVICES = List.of(
            "user-service",
            "product-service",
            "order-service"
    );
    private static final Map<String, String> DATABASE_PREFIXES = Map.of(
            "user-service", "user",
            "product-service", "product",
            "order-service", "order"
    );

    private final TenantRepository tenantRepository;
    private final TenantServiceDatabaseRepository tenantServiceDatabaseRepository;

    public TenantService(TenantRepository tenantRepository,
                         TenantServiceDatabaseRepository tenantServiceDatabaseRepository) {
        this.tenantRepository = tenantRepository;
        this.tenantServiceDatabaseRepository = tenantServiceDatabaseRepository;
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> getAllTenants() {
        return tenantRepository.findAll().stream()
                .map(this::toTenantResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TenantResponse getTenantById(String tenantId) {
        return tenantRepository.findById(tenantId)
                .map(this::toTenantResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tenant '" + tenantId + "' not found"
                ));
    }

    @Transactional(readOnly = true)
    public List<TenantServiceDatabaseResponse> getTenantServiceDatabases(String tenantId) {
        ensureTenantExists(tenantId);
        return tenantServiceDatabaseRepository.findByTenant_TenantId(tenantId).stream()
                .map(this::toMaskedServiceDatabaseResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TenantDatabaseConfigResponse getDatabaseConfig(String tenantId, String serviceName) {
        tenantRepository.findByTenantIdAndActiveTrue(tenantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tenant '" + tenantId + "' not found or inactive"
                ));

        return tenantServiceDatabaseRepository
                .findByTenant_TenantIdAndServiceName(tenantId, serviceName)
                .filter(TenantServiceDatabase::isActive)
                .map(this::toDatabaseConfigResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No database configuration found for tenant '" + tenantId
                                + "' and service '" + serviceName + "'"
                ));
    }

    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        if (tenantRepository.existsByTenantId(request.tenantId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Tenant '" + request.tenantId() + "' already exists"
            );
        }

        Tenant tenant = new Tenant();
        tenant.setTenantId(request.tenantId());
        tenant.setTenantName(request.tenantName());
        tenant.setActive(true);

        Tenant savedTenant = tenantRepository.save(tenant);
        SUPPORTED_SERVICES.forEach(serviceName ->
                tenantServiceDatabaseRepository.save(buildServiceDatabase(savedTenant, serviceName))
        );

        log.info("Registered tenant {}", savedTenant.getTenantId());
        return toTenantResponse(savedTenant);
    }

    @Transactional
    public void deactivateTenant(String tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tenant not found: " + tenantId
                ));
        tenant.setActive(false);
        tenantRepository.save(tenant);
        log.info("Deactivated tenant {}", tenantId);
    }

    private void ensureTenantExists(String tenantId) {
        if (!tenantRepository.existsByTenantId(tenantId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Tenant '" + tenantId + "' not found"
            );
        }
    }

    private TenantServiceDatabase buildServiceDatabase(Tenant tenant, String serviceName) {
        TenantServiceDatabase database = new TenantServiceDatabase();
        database.setTenant(tenant);
        database.setServiceName(serviceName);
        database.setDbUrl(buildDatabaseUrl(tenant.getTenantId(), serviceName));
        database.setDbUsername("root");
        database.setDbPassword("root");
        database.setActive(true);
        return database;
    }

    private String buildDatabaseUrl(String tenantId, String serviceName) {
        String prefix = DATABASE_PREFIXES.get(serviceName);
        if (prefix == null) {
            throw new IllegalArgumentException("Unsupported service: " + serviceName);
        }

        return "jdbc:mysql://mysql:3306/" + prefix + "_" + tenantId
                + "_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    }

    private TenantResponse toTenantResponse(Tenant tenant) {
        return new TenantResponse(
                tenant.getTenantId(),
                tenant.getTenantName(),
                tenant.isActive(),
                tenant.getCreatedAt(),
                tenant.getUpdatedAt()
        );
    }

    private TenantServiceDatabaseResponse toMaskedServiceDatabaseResponse(TenantServiceDatabase database) {
        return new TenantServiceDatabaseResponse(
                database.getTenant().getTenantId(),
                database.getServiceName(),
                database.getDbUrl(),
                database.getDbUsername(),
                "***MASKED***",
                database.isActive()
        );
    }

    private TenantDatabaseConfigResponse toDatabaseConfigResponse(TenantServiceDatabase database) {
        return new TenantDatabaseConfigResponse(
                database.getTenant().getTenantId(),
                database.getServiceName(),
                database.getDbUrl(),
                database.getDbUsername(),
                database.getDbPassword(),
                database.isActive()
        );
    }
}
