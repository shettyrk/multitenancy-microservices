package com.multitenancy.common.config;

import com.multitenancy.common.client.TenantServiceClient;
import com.multitenancy.common.datasource.TenantDataSourceManager;
import com.multitenancy.common.datasource.TenantDataSourceRouter;
import com.multitenancy.common.filter.TenantFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

import javax.sql.DataSource;
import java.util.HashMap;

@AutoConfiguration
@ConditionalOnClass(DataSource.class)
public class MultiTenancyAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public TenantDataSourceManager tenantDataSourceManager(
            TenantServiceClient tenantServiceClient,
            @Value("${spring.application.name}") String serviceName) {
        return new TenantDataSourceManager(tenantServiceClient, serviceName);
    }

    @Bean
    @ConditionalOnMissingBean
    public TenantDataSourceRouter tenantDataSourceRouter(TenantDataSourceManager tenantDataSourceManager) {
        TenantDataSourceRouter router = new TenantDataSourceRouter(tenantDataSourceManager);
        router.setTargetDataSources(new HashMap<>());
        router.afterPropertiesSet();
        return router;
    }

    @Bean
    @ConditionalOnMissingBean(TenantFilter.class)
    public FilterRegistrationBean<TenantFilter> tenantFilterRegistration() {
        FilterRegistrationBean<TenantFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new TenantFilter());
        registration.addUrlPatterns("/api/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registration.setName("tenantFilter");
        return registration;
    }
}
