package com.multitenancy.user.config;

import com.multitenancy.common.datasource.TenantDataSourceRouter;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import java.util.Properties;

/**
 * ============================================================
 * UserJpaConfig — JPA Configuration for User Service
 * ============================================================
 *
 * WHY MANUAL JPA CONFIGURATION?
 *   Spring Boot's JPA auto-configuration creates a single EntityManagerFactory
 *   bound to a single DataSource (from application.yml).
 *   In multi-tenant mode, we have NO single DataSource — instead we have a
 *   TenantDataSourceRouter that dynamically picks the DataSource per request.
 *
 *   We must:
 *   1. Exclude Spring Boot's auto-configuration (done in UserServiceApplication)
 *   2. Create EntityManagerFactory manually, pointing it to TenantDataSourceRouter
 *   3. Create TransactionManager using our EntityManagerFactory
 *   4. Enable JPA Repositories with explicit references to our custom beans
 *
 * @EnableJpaRepositories:
 *   - basePackages: Tells Spring where to find Repository interfaces
 *   - entityManagerFactoryRef: Use OUR factory (not a non-existent default)
 *   - transactionManagerRef: Use OUR transaction manager
 *
 * HIBERNATE DDL-AUTO: update
 *   When a new tenant first connects, Hibernate automatically creates/updates
 *   the 'users' table in THAT tenant's database. This is how tenant databases
 *   get their schema automatically.
 */
@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
        basePackages = "com.multitenancy.user.repository",
        entityManagerFactoryRef = "entityManagerFactory",
        transactionManagerRef = "transactionManager"
)
public class UserJpaConfig {

    private final TenantDataSourceRouter tenantDataSourceRouter;

    public UserJpaConfig(TenantDataSourceRouter tenantDataSourceRouter) {
        this.tenantDataSourceRouter = tenantDataSourceRouter;
    }

    /**
     * Creates the EntityManagerFactory using TenantDataSourceRouter as DataSource.
     *
     * When JPA needs a connection for any operation:
     *   entityManagerFactory → creates EntityManager → needs DataSource
     *   → calls tenantDataSourceRouter.getConnection()
     *   → router reads ThreadLocal → returns tenant-specific connection
     *
     * packagesToScan: Where to find @Entity classes for this service.
     */
    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory() {
        LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();

        // THE KEY: Point EntityManagerFactory to our routing DataSource
        emf.setDataSource(tenantDataSourceRouter);

        // Scan this service's entity package
        emf.setPackagesToScan("com.multitenancy.user.entity");

        // Use Hibernate as JPA provider
        HibernateJpaVendorAdapter adapter = new HibernateJpaVendorAdapter();
        adapter.setGenerateDdl(false);
        emf.setJpaVendorAdapter(adapter);

        // Hibernate properties
        Properties jpaProperties = new Properties();
        jpaProperties.setProperty("hibernate.hbm2ddl.auto", "none");
        jpaProperties.setProperty("hibernate.boot.allow_jdbc_metadata_access", "false");
        jpaProperties.setProperty("hibernate.dialect", "org.hibernate.dialect.MySQLDialect");
        jpaProperties.setProperty("hibernate.show_sql", "true");
        jpaProperties.setProperty("hibernate.format_sql", "true");
        jpaProperties.setProperty("hibernate.globally_quoted_identifiers", "false");

        // CRITICAL: Disable second-level cache — multi-tenancy + L2 cache can cause
        // cross-tenant data leaks if not configured carefully
        jpaProperties.setProperty("hibernate.cache.use_second_level_cache", "false");

        emf.setJpaProperties(jpaProperties);

        return emf;
    }

    /**
     * Creates the JPA transaction manager bound to our EntityManagerFactory.
     * Used for @Transactional annotations in service classes.
     */
    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}
