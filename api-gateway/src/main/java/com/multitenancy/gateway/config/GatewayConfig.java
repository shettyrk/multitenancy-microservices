package com.multitenancy.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Value("${services.tenant-service.url:http://localhost:8085}")
    private String tenantServiceUrl;

    @Value("${services.user-service.url:http://localhost:8081}")
    private String userServiceUrl;

    @Value("${services.product-service.url:http://localhost:8082}")
    private String productServiceUrl;

    @Value("${services.order-service.url:http://localhost:8083}")
    private String orderServiceUrl;

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("tenant-service", r -> r
                        .path("/api/tenants/**")
                        .uri(tenantServiceUrl)
                )
                .route("user-service", r -> r
                        .path("/api/users/**")
                        .uri(userServiceUrl)
                )
                .route("product-service", r -> r
                        .path("/api/products/**")
                        .uri(productServiceUrl)
                )
                .route("order-service", r -> r
                        .path("/api/orders/**")
                        .uri(orderServiceUrl)
                )
                .build();
    }
}
