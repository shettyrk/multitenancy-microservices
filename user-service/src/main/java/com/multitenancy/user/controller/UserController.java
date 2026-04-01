package com.multitenancy.user.controller;

import com.multitenancy.common.context.TenantContext;
import com.multitenancy.user.entity.User;
import com.multitenancy.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UserController — REST API for user management.
 *
 * All endpoints require X-Tenant-ID header (enforced by TenantFilter).
 * The tenant ID is transparently used by JPA to route to the correct database.
 *
 * The controller itself has NO awareness of multi-tenancy — it just calls
 * UserService normally. The routing magic happens at the DataSource level.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * GET /api/users
     * Header: X-Tenant-ID: tenant1
     *
     * Returns all users from the current tenant's database.
     */
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        log.info("Fetching all users for tenant: {}", TenantContext.getCurrentTenant());
        return ResponseEntity.ok(userService.getAllUsers());
    }

    /**
     * POST /api/users
     * Header: X-Tenant-ID: tenant1
     * Body: {"name": "John", "email": "john@example.com"}
     *
     * Creates a user in the current tenant's database.
     */
    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User user) {
        log.info("Creating user for tenant: {}", TenantContext.getCurrentTenant());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUser(user));
    }

    /**
     * GET /api/users/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }
}
