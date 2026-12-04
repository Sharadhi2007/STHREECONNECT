document.addEventListener('DOMContentLoaded', async () => {
    const { request, resolveImageUrl, formatCurrency, escapeHtml, showToast } = window.SthreeAPI;
    await window.SthreeAuth.renderNavbar('marketplace');
    window.SthreeAuth.renderFooter();

    const searchInput = document.getElementById('marketSearch');
    const categorySelect = document.getElementById('marketCategory');
    const groupSelect = document.getElementById('marketGroup');
    const grid = document.getElementById('marketplaceGrid');

    async function loadFilters() {
        const [categories, groups] = await Promise.all([
            request('/api/categories'),
            request('/api/groups')
        ]);
        categorySelect.innerHTML = '<option value="">All Categories</option>' +
            categories.map(c => `<option value="${c.id}">${escapeHtml(c.name)}</option>`).join('');
        groupSelect.innerHTML = '<option value="">All SHG Groups</option>' +
            groups.map(g => `<option value="${g.id}">${escapeHtml(g.name)}</option>`).join('');
    }

    async function loadProducts() {
        const params = new URLSearchParams({ onlyAvailable: 'true' });
        if (searchInput.value.trim()) params.set('search', searchInput.value.trim());
        if (categorySelect.value) params.set('categoryId', categorySelect.value);
        if (groupSelect.value) params.set('groupId', groupSelect.value);

        grid.innerHTML = '<div class="col-12 text-center py-5 text-muted"><div class="spinner-border text-success me-2"></div>Loading products...</div>';
        try {
            const products = await request(`/api/products?${params.toString()}`);
            if (products.length === 0) {
                grid.innerHTML = `
                    <div class="col-12">
                        <div class="sc-card p-5 text-center">
                            <i class="bi bi-search fs-1 text-muted"></i>
                            <h5 class="mt-3 text-success">No Matching Products Found</h5>
                            <p class="text-muted small mb-0">Try clearing your search or choosing another category.</p>
                        </div>
                    </div>`;
                return;
            }

            grid.innerHTML = products.map(p => `
                <div class="col-sm-6 col-lg-4 col-xl-3">
                    <div class="sc-product-card">
                        <img src="${resolveImageUrl(p.imageUrl)}" alt="${escapeHtml(p.name)}" class="sc-product-img"
                             onerror="this.src='images/product-placeholder.svg'">
                        <div class="sc-product-body">
                            <div class="d-flex justify-content-between align-items-center mb-2 gap-1">
                                <span class="badge badge-sc-soft">${escapeHtml(p.categoryName)}</span>
                                <span class="small text-muted">${p.availableQuantity} in stock</span>
                            </div>
                            <h6 class="fw-bold mb-1">${escapeHtml(p.name)}</h6>
                            <div class="small text-success fw-semibold mb-2">
                                <i class="bi bi-people me-1"></i>${escapeHtml(p.groupName)}
                            </div>
                            <p class="text-muted small flex-grow-1 mb-3">${escapeHtml(p.description.slice(0, 80))}${p.description.length > 80 ? '...' : ''}</p>
                            <div class="d-flex justify-content-between align-items-center pt-2 border-top mb-2">
                                <span class="sc-price">${formatCurrency(p.price)}</span>
                                <a href="product-details.html?id=${p.id}" class="btn btn-sm btn-link text-success fw-semibold p-0">Details</a>
                            </div>
                            <button class="btn btn-sc-primary btn-sm w-100 add-cart-btn" data-id="${p.id}" ${p.availableQuantity < 1 ? 'disabled' : ''}>
                                <i class="bi bi-bag-plus me-1"></i> Add to Cart
                            </button>
                        </div>
                    </div>
                </div>
            `).join('');

            grid.querySelectorAll('.add-cart-btn').forEach(btn => {
                btn.addEventListener('click', () => handleAddToCart(Number(btn.dataset.id)));
            });
        } catch (err) {
            grid.innerHTML = `<div class="col-12"><div class="alert alert-danger">${escapeHtml(err.message)}</div></div>`;
        }
    }

    async function handleAddToCart(productId) {
        const user = window.SthreeAuth.getCurrentUser();
        if (!user) {
            showToast('Please log in as a Customer to add items to your cart.', 'info');
            setTimeout(() => { window.location.href = 'login.html?next=marketplace.html'; }, 800);
            return;
        }
        if (user.role !== 'CUSTOMER') {
            showToast('Only Customer accounts can place marketplace orders.', 'warning');
            return;
        }
        try {
            const cart = await request('/api/cart/items', {
                method: 'POST',
                body: JSON.stringify({ productId, quantity: 1 })
            });
            const badge = document.getElementById('navCartBadge');
            if (badge) badge.textContent = cart.totalItems || 0;
            showToast('Added to cart!', 'success');
        } catch (err) {
            showToast(err.message, 'error');
        }
    }

    let searchTimer = null;
    searchInput.addEventListener('input', () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(loadProducts, 250);
    });
    categorySelect.addEventListener('change', loadProducts);
    groupSelect.addEventListener('change', loadProducts);

    await loadFilters();
    await loadProducts();
});
