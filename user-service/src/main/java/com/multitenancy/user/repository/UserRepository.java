package com.multitenancy.user.repository;

import com.multitenancy.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * UserRepository — Spring Data JPA repository for User entity.
 *
 * At runtime, when findAll() or save() is called:
 *   1. JPA needs a DB connection
 *   2. It calls EntityManagerFactory → EntityManager → DataSource.getConnection()
 *   3. DataSource here is TenantDataSourceRouter
 *   4. Router reads TenantContext.getCurrentTenant() → returns tenant's pool
 *   5. Query executes against the correct tenant database
 *
 * No special multi-tenancy code needed in the repository — it's all handled
 * transparently by TenantDataSourceRouter at the DataSource layer.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
