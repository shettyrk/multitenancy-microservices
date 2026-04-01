package com.multitenancy.tenant.repository;

import com.multitenancy.tenant.entity.TenantServiceDatabase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TenantServiceDatabaseRepository extends JpaRepository<TenantServiceDatabase, Long> {

    List<TenantServiceDatabase> findByTenant_TenantId(String tenantId);

    Optional<TenantServiceDatabase> findByTenant_TenantIdAndServiceName(String tenantId, String serviceName);

    boolean existsByTenant_TenantIdAndServiceName(String tenantId, String serviceName);
}
