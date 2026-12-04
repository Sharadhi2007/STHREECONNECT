document.addEventListener('DOMContentLoaded', async () => {
    const { request, resolveImageUrl, formatCurrency, escapeHtml } = window.SthreeAPI;
    await window.SthreeAuth.renderNavbar('home');
    window.SthreeAuth.renderFooter();

    try {
        const [products, groups] = await Promise.all([
            request('/api/products?onlyAvailable=true'),
            request('/api/groups')
        ]);

        const statGroups = document.getElementById('statGroups');
        const statProducts = document.getElementById('statProducts');
        if (statGroups) statGroups.textContent = groups.length;
        if (statProducts) statProducts.textContent = products.length;

        const grid = document.getElementById('featuredProductsGrid');
        if (!grid) return;

        const featured = products.slice(0, 6);
        if (featured.length === 0) {
            grid.innerHTML = `<div class="col-12 text-center py-4 text-muted">No products available yet.</div>`;
            return;
        }

        grid.innerHTML = featured.map(p => `
            <div class="col-sm-6 col-lg-4">
                <div class="sc-product-card">
                    <img src="${resolveImageUrl(p.imageUrl)}" alt="${escapeHtml(p.name)}" class="sc-product-img"
                         onerror="this.src='images/product-placeholder.svg'">
                    <div class="sc-product-body">
                        <div class="d-flex justify-content-between align-items-center mb-2">
                            <span class="badge badge-sc-soft">${escapeHtml(p.categoryName)}</span>
                            <small class="text-muted">${escapeHtml(p.groupName)}</small>
                        </div>
                        <h5 class="fw-bold mb-1">${escapeHtml(p.name)}</h5>
                        <p class="text-muted small flex-grow-1">${escapeHtml(p.description.slice(0, 90))}${p.description.length > 90 ? '...' : ''}</p>
                        <div class="d-flex justify-content-between align-items-center pt-2 border-top">
                            <span class="sc-price">${formatCurrency(p.price)}</span>
                            <a href="product-details.html?id=${p.id}" class="btn btn-sc-outline btn-sm">View Details</a>
                        </div>
                    </div>
                </div>
            </div>
        `).join('');
    } catch (err) {
        const grid = document.getElementById('featuredProductsGrid');
        if (grid) {
            grid.innerHTML = `<div class="col-12"><div class="alert alert-warning">Unable to load featured products right now. Make sure the backend server is running on port 8080.</div></div>`;
        }
    }
});
