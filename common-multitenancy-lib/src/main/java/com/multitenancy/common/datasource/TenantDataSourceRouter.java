package com.multitenancy.common.datasource;

import com.multitenancy.common.context.TenantContext;
import com.multitenancy.common.exception.TenantNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;

public class TenantDataSourceRouter extends AbstractRoutingDataSource {

    private static final Logger log = LoggerFactory.getLogger(TenantDataSourceRouter.class);

    private final TenantDataSourceManager dataSourceManager;

    public TenantDataSourceRouter(TenantDataSourceManager dataSourceManager) {
        this.dataSourceManager = dataSourceManager;
    }

    @Override
    protected Object determineCurrentLookupKey() {
        return TenantContext.getCurrentTenant();
    }

    @Override
    protected DataSource determineTargetDataSource() {
        String tenantId = TenantContext.getCurrentTenant();

        if (tenantId == null || tenantId.isBlank()) {
            throw new TenantNotFoundException(
                    "No tenant ID found in request context. Ensure X-Tenant-ID header is included in your request."
            );
        }

        log.debug("Routing datasource for tenant {}", tenantId);
        return dataSourceManager.getDataSource(tenantId);
    }
}
