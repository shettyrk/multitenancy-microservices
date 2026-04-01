package com.multitenancy.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * User Service Application
 *
 * Key Annotations:
 *
 * @SpringBootApplication(exclude = {...})
 *   We EXCLUDE Spring Boot's auto-configuration for DataSource, TransactionManager,
 *   and Hibernate JPA. Why? Because we provide our own custom configuration in
 *   UserJpaConfig.java that uses the multi-tenant TenantDataSourceRouter.
 *   Without excluding these, Spring Boot would try to auto-configure a single
 *   DataSource from application.yml (which doesn't exist here) and fail.
 *
 * @EnableFeignClients(basePackages = "com.multitenancy.common.client")
 *   Tells Spring to scan for @FeignClient interfaces in the common library.
 *   This enables TenantServiceClient to be injected as a Spring bean.
 *   Without this, Feign would not find the TenantServiceClient interface.
 */
@SpringBootApplication(exclude = {
        DataSourceAutoConfiguration.class,
        DataSourceTransactionManagerAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class
})
@EnableFeignClients(basePackages = "com.multitenancy.common.client")
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
