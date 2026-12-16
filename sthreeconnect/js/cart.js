document.addEventListener('DOMContentLoaded', async () => {
    const { request, resolveImageUrl, formatCurrency, escapeHtml, showToast } = window.SthreeAPI;
    const user = await window.SthreeAuth.requireRole(['CUSTOMER']);
    if (!user) return;

    await window.SthreeAuth.renderNavbar();
    window.SthreeAuth.renderFooter();

    document.getElementById('checkoutPhone').value = user.phone || '';

    const wrap = document.getElementById('cartItemsWrap');
    const totalItemsEl = document.getElementById('cartTotalItems');
    const totalAmountEl = document.getElementById('cartTotalAmount');
    const placeOrderBtn = document.getElementById('placeOrderBtn');

    async function loadCart() {
        try {
            const cart = await request('/api/cart');
            totalItemsEl.textContent = cart.totalItems || 0;
            totalAmountEl.textContent = formatCurrency(cart.totalAmount || 0);
            const badge = document.getElementById('navCartBadge');
            if (badge) badge.textContent = cart.totalItems || 0;

            if (!cart.items || cart.items.length === 0) {
                placeOrderBtn.disabled = true;
                wrap.innerHTML = `
                    <div class="text-center py-5">
                        <i class="bi bi-bag fs-1 text-muted"></i>
                        <h5 class="mt-3 text-success">Your Cart is Empty</h5>
                        <p class="small text-muted">Explore handmade products from our Women Self-Help Groups.</p>
                        <a href="marketplace.html" class="btn btn-sc-primary">Browse Marketplace</a>
                    </div>`;
                return;
            }

            placeOrderBtn.disabled = false;
            wrap.innerHTML = cart.items.map(item => `
                <div class="d-flex flex-wrap align-items-center justify-content-between gap-3 py-3 border-bottom">
                    <div class="d-flex align-items-center gap-3">
                        <img src="${resolveImageUrl(item.imageUrl)}" alt="${escapeHtml(item.productName)}"
                             class="rounded-3 border" style="width:72px; height:72px; object-fit:cover;"
                             onerror="this.src='images/product-placeholder.svg'">
                        <div>
                            <h6 class="fw-bold mb-1">${escapeHtml(item.productName)}</h6>
                            <div class="small text-muted">By ${escapeHtml(item.groupName)} • ${formatCurrency(item.unitPrice)} each</div>
                        </div>
                    </div>
                    <div class="d-flex align-items-center gap-2">
                        <input type="number" min="1" max="${item.availableQuantity}" value="${item.quantity}"
                               class="form-control form-control-sm qty-input" data-id="${item.id}" style="width:78px;" aria-label="Quantity">
                        <strong class="ms-2" style="min-width:92px; text-align:right;">${formatCurrency(item.subtotal)}</strong>
                        <button class="btn btn-sm btn-outline-danger remove-btn ms-2" data-id="${item.id}" title="Remove">
                            <i class="bi bi-trash"></i>
                        </button>
                    </div>
                </div>
            `).join('');

            wrap.querySelectorAll('.qty-input').forEach(inp => {
                inp.addEventListener('change', async () => {
                    const qty = Number(inp.value);
                    if (qty < 1) {
                        inp.value = 1;
                        return;
                    }
                    try {
                        await request(`/api/cart/items/${inp.dataset.id}`, {
                            method: 'PUT',
                            body: JSON.stringify({ quantity: qty })
                        });
                        await loadCart();
                    } catch (err) {
                        showToast(err.message, 'error');
                        await loadCart();
                    }
                });
            });

            wrap.querySelectorAll('.remove-btn').forEach(btn => {
                btn.addEventListener('click', async () => {
                    if (!confirm('Remove this item from your cart?')) return;
                    try {
                        await request(`/api/cart/items/${btn.dataset.id}`, { method: 'DELETE' });
                        showToast('Item removed from cart', 'info');
                        await loadCart();
                    } catch (err) {
                        showToast(err.message, 'error');
                    }
                });
            });
        } catch (err) {
            wrap.innerHTML = `<div class="alert alert-danger mb-0">${escapeHtml(err.message)}</div>`;
        }
    }

   document.getElementById('checkoutForm').addEventListener('submit', async (e) => {
    e.preventDefault();

    placeOrderBtn.disabled = true;
    placeOrderBtn.innerHTML =
        '<span class="spinner-border spinner-border-sm me-2"></span>Processing...';

    try {
        // Step 1: Place separate orders for the SHG groups
        const orders = await request('/api/orders', {
            method: 'POST',
            body: JSON.stringify({
                shippingAddress: document.getElementById('checkoutAddress').value.trim(),
                contactPhone: document.getElementById('checkoutPhone').value.trim(),
                notes: document.getElementById('checkoutNotes').value.trim()
            })
        });

        if (!orders || orders.length === 0) {
            throw new Error('No orders were created.');
        }

        // Step 2: Collect all order numbers
        const orderNumbers = orders.map(order => order.orderNumber);

        // Step 3: Create one combined Razorpay test payment
        const payment = await request('/api/payments/orders', {
            method: 'POST',
            body: JSON.stringify(orderNumbers)
        });

        // Step 4: Load Razorpay Checkout
        const scriptLoaded = await new Promise((resolve) => {
            if (window.Razorpay) {
                resolve(true);
                return;
            }

            const script = document.createElement('script');
            script.src = 'https://checkout.razorpay.com/v1/checkout.js';
            script.onload = () => resolve(true);
            script.onerror = () => resolve(false);
            document.body.appendChild(script);
        });

        if (!scriptLoaded) {
            throw new Error('Unable to load payment checkout.');
        }

        // Step 5: Open test payment window
        const options = {
            key: payment.keyId,
            amount: payment.amount,
            currency: payment.currency,
            name: 'SthreeConnect',
            description: 'Combined SHG Order Payment',
            order_id: payment.razorpayOrderId,

            handler: async function (response) {
                try {
                    await request('/api/payments/verify', {
                        method: 'POST',
                        body: JSON.stringify({
                            razorpayOrderId: response.razorpay_order_id,
                            razorpayPaymentId: response.razorpay_payment_id,
                            razorpaySignature: response.razorpay_signature
                        })
                    });

                    showToast('Test payment verified successfully!', 'success');

                    setTimeout(() => {
                        window.location.href = 'customer-dashboard.html';
                    }, 1000);

                } catch (err) {
                    showToast(err.message, 'error');
                    placeOrderBtn.disabled = false;
                    placeOrderBtn.textContent = 'Payment Verification Failed';
                }
            },

            modal: {
                ondismiss: function () {
                    showToast(
                        'Payment window closed. Your orders are still awaiting payment.',
                        'warning'
                    );
                    placeOrderBtn.disabled = true;
                    placeOrderBtn.textContent = 'Payment Pending';
                }
            },

            theme: {
                color: '#8e44ad'
            }
        };

        const razorpay = new window.Razorpay(options);
        razorpay.open();

    } catch (err) {
        showToast(err.message, 'error');
        placeOrderBtn.disabled = false;
        placeOrderBtn.innerHTML =
            '<i class="bi bi-check2-circle me-1"></i> Place Order';
    }
});

    await loadCart();
});
