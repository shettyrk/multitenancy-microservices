package com.multitenancy.common.client;

import com.multitenancy.common.dto.TenantDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "tenant-service-client",
        url = "${tenant.service.url}"
)
public interface TenantServiceClient {

    @GetMapping("/api/tenants/{tenantId}/services/{serviceName}/database")
    TenantDto getDatabaseConfig(@PathVariable("tenantId") String tenantId,
                                @PathVariable("serviceName") String serviceName);
}
