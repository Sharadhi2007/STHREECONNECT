document.addEventListener('DOMContentLoaded', async () => {
    const { request, resolveImageUrl, formatCurrency, escapeHtml, showToast } = window.SthreeAPI;
    await window.SthreeAuth.renderNavbar('marketplace');
    window.SthreeAuth.renderFooter();

    const params = new URLSearchParams(window.location.search);
    const id = params.get('id');
    const box = document.getElementById('productDetailsBox');

    if (!id) {
        box.innerHTML = '<div class="alert alert-warning mb-0">No product selected. <a href="marketplace.html">Return to Marketplace</a></div>';
        return;
    }

    try {
        const p = await request(`/api/products/${encodeURIComponent(id)}`);
        document.getElementById('crumbName').textContent = p.name;

        box.innerHTML = `
            <div class="row g-4 align-items-center">
                <div class="col-md-5">
                    <img src="${resolveImageUrl(p.imageUrl)}" alt="${escapeHtml(p.name)}"
                         class="img-fluid rounded-4 border w-100" style="max-height: 360px; object-fit: cover;"
                         onerror="this.src='images/product-placeholder.svg'">
                </div>
                <div class="col-md-7">
                    <div class="d-flex flex-wrap gap-2 mb-2">
                        <span class="badge badge-sc-soft">${escapeHtml(p.categoryName)}</span>
                        <span class="badge ${p.isAvailable && p.availableQuantity > 0 ? 'bg-success' : 'bg-danger'}">
                            ${p.isAvailable && p.availableQuantity > 0 ? 'Available (' + p.availableQuantity + ' units)' : 'Out of Stock'}
                        </span>
                    </div>
                    <h2 class="fw-bold text-success mb-2">${escapeHtml(p.name)}</h2>
                    <p class="text-muted mb-3">
                        <i class="bi bi-people-fill text-success me-1"></i> Crafted by <strong>${escapeHtml(p.groupName)}</strong>
                        ${p.groupLocation ? `(${escapeHtml(p.groupLocation)})` : ''}
                    </p>
                    <div class="fs-2 fw-bold text-success mb-3">${formatCurrency(p.price)}</div>
                    <p class="lh-lg text-muted mb-4">${escapeHtml(p.description)}</p>

                    <div class="d-flex flex-wrap align-items-center gap-3">
                        <div style="width: 120px;">
                            <label for="detailQty" class="form-label small fw-semibold mb-1">Quantity</label>
                            <input type="number" id="detailQty" class="form-control" min="1" max="${Math.max(1, p.availableQuantity)}" value="1">
                        </div>
                        <div class="pt-4">
                            <button id="detailAddBtn" class="btn btn-sc-primary btn-lg" ${!p.isAvailable || p.availableQuantity < 1 ? 'disabled' : ''}>
                                <i class="bi bi-bag-plus me-2"></i>Add to Cart
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        `;

        document.getElementById('detailAddBtn').addEventListener('click', async () => {
            const user = window.SthreeAuth.getCurrentUser();
            if (!user) {
                showToast('Please log in as a Customer to add products to your cart.', 'info');
                setTimeout(() => { window.location.href = `login.html?next=${encodeURIComponent('product-details.html?id=' + p.id)}`; }, 800);
                return;
            }
            if (user.role !== 'CUSTOMER') {
                showToast('Only Customer accounts can place orders.', 'warning');
                return;
            }
            const qty = Number(document.getElementById('detailQty').value || 1);
            try {
                const cart = await request('/api/cart/items', {
                    method: 'POST',
                    body: JSON.stringify({ productId: p.id, quantity: qty })
                });
                const badge = document.getElementById('navCartBadge');
                if (badge) badge.textContent = cart.totalItems || 0;
                showToast('Product added to your cart!', 'success');
            } catch (err) {
                showToast(err.message, 'error');
            }
        });
    } catch (err) {
        box.innerHTML = `<div class="alert alert-danger mb-0">${escapeHtml(err.message)}</div>`;
    }
});
