const state = {
    baseUrl: localStorage.getItem("poc.baseUrl") || "http://localhost:8080",
    activeTenant: localStorage.getItem("poc.activeTenant") || "",
    tenants: [],
    users: [],
    products: [],
    orders: []
};

const elements = {
    baseUrl: document.getElementById("base-url"),
    healthDot: document.getElementById("health-dot"),
    healthText: document.getElementById("health-text"),
    tenantSelect: document.getElementById("tenant-select"),
    activeTenantLabel: document.getElementById("active-tenant-label"),
    tenantCards: document.getElementById("tenant-cards"),
    usersTable: document.getElementById("users-table"),
    productsTable: document.getElementById("products-table"),
    ordersTable: document.getElementById("orders-table"),
    orderUserId: document.getElementById("order-user-id"),
    orderProductId: document.getElementById("order-product-id"),
    eventLog: document.getElementById("event-log")
};

document.addEventListener("DOMContentLoaded", () => {
    elements.baseUrl.value = state.baseUrl;

    wireControls();
    logEvent("Console loaded. Checking gateway and tenant registry.");

    Promise.all([loadHealth(), loadTenants()]).then(() => {
        if (state.activeTenant) {
            refreshWorkspace().catch(handleError);
        } else {
            renderAll();
        }
    }).catch(handleError);
});

function wireControls() {
    document.getElementById("ping-button").addEventListener("click", () => loadHealth().catch(handleError));
    document.getElementById("refresh-all-button").addEventListener("click", () => refreshWorkspace().catch(handleError));
    document.getElementById("load-tenants-button").addEventListener("click", () => loadTenants().catch(handleError));
    document.getElementById("use-tenant-button").addEventListener("click", () => {
        state.activeTenant = elements.tenantSelect.value;
        persistTenant();
        refreshWorkspace().catch(handleError);
    });
    document.getElementById("load-users-button").addEventListener("click", () => loadUsers().catch(handleError));
    document.getElementById("load-products-button").addEventListener("click", () => loadProducts().catch(handleError));
    document.getElementById("load-orders-button").addEventListener("click", () => loadOrders().catch(handleError));
    document.getElementById("clear-log-button").addEventListener("click", () => {
        elements.eventLog.textContent = "";
    });

    elements.baseUrl.addEventListener("change", () => {
        state.baseUrl = elements.baseUrl.value.trim().replace(/\/$/, "");
        localStorage.setItem("poc.baseUrl", state.baseUrl);
        logEvent(`Gateway base URL set to ${state.baseUrl}`);
    });

    document.getElementById("tenant-form").addEventListener("submit", onCreateTenant);
    document.getElementById("user-form").addEventListener("submit", onCreateUser);
    document.getElementById("product-form").addEventListener("submit", onCreateProduct);
    document.getElementById("order-form").addEventListener("submit", onCreateOrder);
}

async function apiFetch(path, options = {}, tenantAware = true) {
    const headers = new Headers(options.headers || {});
    headers.set("Content-Type", "application/json");

    if (tenantAware) {
        ensureActiveTenant();
        headers.set("X-Tenant-ID", state.activeTenant);
    }

    const response = await fetch(`${currentBaseUrl()}${path}`, {
        ...options,
        headers
    });

    const raw = await response.text();
    const body = raw ? safeJsonParse(raw) : null;

    if (!response.ok) {
        const message = body?.message || body?.error || `${response.status} ${response.statusText}`;
        throw new Error(message);
    }

    return body;
}

async function loadHealth() {
    try {
        const body = await fetchJson("/actuator/health");
        elements.healthDot.className = "status-dot up";
        elements.healthText.textContent = `Gateway status ${body.status}`;
        logEvent(`Health check passed: ${body.status}`);
    } catch (error) {
        elements.healthDot.className = "status-dot down";
        elements.healthText.textContent = "Gateway unreachable";
        throw error;
    }
}

async function loadTenants() {
    state.tenants = await apiFetch("/api/tenants", {}, false);

    if (!state.activeTenant && state.tenants.length > 0) {
        state.activeTenant = state.tenants[0].tenantId;
        persistTenant();
    }

    renderTenants();
    logEvent(`Loaded ${state.tenants.length} tenant record(s).`);
}

async function loadUsers() {
    state.users = await apiFetch("/api/users");
    renderUsers();
    syncOrderSelects();
    logEvent(`Loaded ${state.users.length} user record(s) for tenant ${state.activeTenant}.`);
}

async function loadProducts() {
    state.products = await apiFetch("/api/products");
    renderProducts();
    syncOrderSelects();
    logEvent(`Loaded ${state.products.length} product record(s) for tenant ${state.activeTenant}.`);
}

async function loadOrders() {
    state.orders = await apiFetch("/api/orders");
    renderOrders();
    logEvent(`Loaded ${state.orders.length} order record(s) for tenant ${state.activeTenant}.`);
}

async function refreshWorkspace() {
    renderTenants();

    if (!state.activeTenant) {
        renderAll();
        return;
    }

    logEvent(`Refreshing workspace for tenant ${state.activeTenant}.`);
    await Promise.all([loadUsers(), loadProducts(), loadOrders()]);
}

async function onCreateTenant(event) {
    event.preventDefault();
    const formData = new FormData(event.currentTarget);
    const payload = Object.fromEntries(formData.entries());

    const created = await apiFetch("/api/tenants", {
        method: "POST",
        body: JSON.stringify(payload)
    }, false);

    logEvent(`Created tenant metadata for ${created.tenantId}.`);
    event.currentTarget.reset();
    await loadTenants();
}

async function onCreateUser(event) {
    event.preventDefault();
    const payload = objectFromForm(event.currentTarget);
    const created = await apiFetch("/api/users", {
        method: "POST",
        body: JSON.stringify(payload)
    });

    logEvent(`Created user ${created.name} (#${created.id}) in ${state.activeTenant}.`);
    event.currentTarget.reset();
    event.currentTarget.role.value = "USER";
    await loadUsers();
}

async function onCreateProduct(event) {
    event.preventDefault();
    const payload = objectFromForm(event.currentTarget, ["price", "stockQuantity"]);
    const created = await apiFetch("/api/products", {
        method: "POST",
        body: JSON.stringify(payload)
    });

    logEvent(`Created product ${created.name} (#${created.id}) in ${state.activeTenant}.`);
    event.currentTarget.reset();
    event.currentTarget.price.value = "29.99";
    event.currentTarget.stockQuantity.value = "100";
    await loadProducts();
}

async function onCreateOrder(event) {
    event.preventDefault();
    ensureActiveTenant();

    const form = event.currentTarget;
    const product = state.products.find((entry) => String(entry.id) === form.productId.value);

    if (!product) {
        throw new Error("Select a valid product before creating an order.");
    }

    const payload = {
        userId: Number(form.userId.value),
        productId: Number(form.productId.value),
        productName: product.name,
        quantity: Number(form.quantity.value),
        unitPrice: product.price,
        status: form.status.value,
        notes: form.notes.value || null
    };

    const created = await apiFetch("/api/orders", {
        method: "POST",
        body: JSON.stringify(payload)
    });

    logEvent(`Created order ${created.orderNumber} for tenant ${state.activeTenant}.`);
    form.reset();
    form.quantity.value = "1";
    form.status.value = "PENDING";
    syncOrderSelects();
    await loadOrders();
}

async function fetchJson(path) {
    const response = await fetch(`${currentBaseUrl()}${path}`);
    const raw = await response.text();
    const body = raw ? safeJsonParse(raw) : null;

    if (!response.ok) {
        const message = body?.message || `${response.status} ${response.statusText}`;
        throw new Error(message);
    }

    return body;
}

function renderAll() {
    renderTenants();
    renderUsers();
    renderProducts();
    renderOrders();
    syncOrderSelects();
}

function renderTenants() {
    const options = state.tenants.map((tenant) => {
        const selected = tenant.tenantId === state.activeTenant ? "selected" : "";
        return `<option value="${tenant.tenantId}" ${selected}>${tenant.tenantId}</option>`;
    }).join("");

    elements.tenantSelect.innerHTML = options || `<option value="">No tenants</option>`;
    elements.activeTenantLabel.textContent = state.activeTenant
        ? `Active tenant: ${state.activeTenant}`
        : "No tenant selected.";

    if (state.tenants.length === 0) {
        elements.tenantCards.innerHTML = `<div class="empty-state">No tenant metadata found.</div>`;
        return;
    }

    elements.tenantCards.innerHTML = state.tenants.map((tenant) => `
        <article class="tenant-card ${tenant.tenantId === state.activeTenant ? "active" : ""}">
            <h3>${escapeHtml(tenant.tenantName || tenant.tenantId)}</h3>
            <p><code>${escapeHtml(tenant.tenantId)}</code></p>
            <div class="meta">
                <div>Status: <span class="pill">${tenant.active ? "ACTIVE" : "INACTIVE"}</span></div>
            </div>
        </article>
    `).join("");
}

function renderUsers() {
    elements.usersTable.innerHTML = renderTable(
        ["Id", "Name", "Email", "Phone", "Role"],
        state.users.map((user) => [
            user.id,
            escapeHtml(user.name),
            escapeHtml(user.email),
            escapeHtml(user.phone || "-"),
            `<span class="pill">${escapeHtml(user.role || "USER")}</span>`
        ]),
        "No users for the selected tenant yet."
    );
}

function renderProducts() {
    elements.productsTable.innerHTML = renderTable(
        ["Id", "Name", "SKU", "Price", "Stock", "Category"],
        state.products.map((product) => [
            product.id,
            escapeHtml(product.name),
            escapeHtml(product.sku || "-"),
            escapeHtml(product.price),
            escapeHtml(product.stockQuantity),
            escapeHtml(product.category || "-")
        ]),
        "No products for the selected tenant yet."
    );
}

function renderOrders() {
    elements.ordersTable.innerHTML = renderTable(
        ["Id", "Order No", "User Id", "Product", "Qty", "Total", "Status"],
        state.orders.map((order) => [
            order.id,
            escapeHtml(order.orderNumber),
            escapeHtml(order.userId),
            escapeHtml(order.productName),
            escapeHtml(order.quantity),
            escapeHtml(order.totalAmount),
            `<span class="pill">${escapeHtml(order.status)}</span>`
        ]),
        "No orders for the selected tenant yet."
    );
}

function renderTable(headers, rows, emptyMessage) {
    if (!state.activeTenant) {
        return `<div class="empty-state">Select a tenant to load records.</div>`;
    }

    if (rows.length === 0) {
        return `<div class="empty-state">${emptyMessage}</div>`;
    }

    return `
        <table>
            <thead>
            <tr>${headers.map((header) => `<th>${escapeHtml(header)}</th>`).join("")}</tr>
            </thead>
            <tbody>
            ${rows.map((row) => `
                <tr>${row.map((cell) => `<td>${cell}</td>`).join("")}</tr>
            `).join("")}
            </tbody>
        </table>
    `;
}

function syncOrderSelects() {
    elements.orderUserId.innerHTML = buildSelectOptions(
        state.users,
        "id",
        (user) => `${user.id} - ${user.name}`
    );

    elements.orderProductId.innerHTML = buildSelectOptions(
        state.products,
        "id",
        (product) => `${product.id} - ${product.name} - ${product.price}`
    );
}

function buildSelectOptions(items, valueKey, labelBuilder) {
    if (items.length === 0) {
        return `<option value="">Load data first</option>`;
    }

    return items.map((item, index) => `
        <option value="${item[valueKey]}" ${index === 0 ? "selected" : ""}>
            ${escapeHtml(labelBuilder(item))}
        </option>
    `).join("");
}

function objectFromForm(form, numericFields = []) {
    const payload = {};
    new FormData(form).forEach((value, key) => {
        payload[key] = numericFields.includes(key) ? Number(value) : value;
    });
    return payload;
}

function currentBaseUrl() {
    return state.baseUrl || "http://localhost:8080";
}

function persistTenant() {
    localStorage.setItem("poc.activeTenant", state.activeTenant);
}

function ensureActiveTenant() {
    if (!state.activeTenant) {
        throw new Error("Select a tenant before using tenant-scoped APIs.");
    }
}

function handleError(error) {
    console.error(error);
    logEvent(`ERROR: ${error.message}`);
    elements.healthDot.className = "status-dot down";
}

function logEvent(message) {
    const line = `[${new Date().toLocaleTimeString()}] ${message}`;
    elements.eventLog.textContent = `${line}\n${elements.eventLog.textContent}`.trim();
}

function safeJsonParse(raw) {
    try {
        return JSON.parse(raw);
    } catch {
        return { raw };
    }
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}
