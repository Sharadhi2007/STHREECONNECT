document.addEventListener('DOMContentLoaded', async () => {
    const {
        request,
        formatCurrency,
        formatDateTime,
        statusBadge,
        escapeHtml,
        showToast
    } = window.SthreeAPI;

    const user = await window.SthreeAuth.requireRole(['CUSTOMER']);
    if (!user) return;

    await window.SthreeAuth.renderNavbar();

    document.getElementById('custSidebarName').textContent = user.fullName;
    document.getElementById('profName').value = user.fullName;
    document.getElementById('profEmail').value = user.email;
    document.getElementById('profPhone').value = user.phone;
    document.getElementById('profRole').value = user.role;

    document.querySelectorAll('.sc-side-link[data-tab]').forEach(btn => {
        btn.addEventListener('click', () => {
            document.querySelectorAll('.sc-side-link[data-tab]')
                .forEach(b => b.classList.remove('active'));

            btn.classList.add('active');

            document.querySelectorAll('.dash-tab')
                .forEach(sec => sec.classList.add('d-none'));

            document.getElementById(btn.dataset.tab).classList.remove('d-none');
        });
    });

    let ordersCache = [];

    function renderStepper(status) {
        if (status === 'CANCELLED') {
            return `<div class="alert alert-danger py-2 small mb-2">This order was cancelled.</div>`;
        }

        const steps = [
            'NEW_ORDER',
            'CONFIRMED',
            'IN_PRODUCTION',
            'READY_FOR_DELIVERY',
            'COMPLETED'
        ];

        const labels = [
            'New Order',
            'Confirmed',
            'In Production',
            'Ready for Delivery',
            'Completed'
        ];

        const currentIdx = steps.indexOf(status);

        return `
            <div class="sc-stepper">
                ${steps.map((st, idx) => {
                    const cls = idx < currentIdx
                        ? 'done'
                        : (idx === currentIdx
                            ? (st === 'COMPLETED' ? 'done' : 'current')
                            : '');

                    return `<div class="sc-step ${cls}">${labels[idx]}</div>`;
                }).join('')}
            </div>
        `;
    }

    // Load Razorpay checkout and pay all pending orders
    async function startPendingPayment() {
        const button = document.getElementById('payPendingOrdersBtn');

        try {
            if (button) {
                button.disabled = true;
                button.textContent = 'Processing...';
            }

            const payment = await request('/api/payments/pending', {
                method: 'POST'
            });

            if (!window.Razorpay) {
                await new Promise((resolve, reject) => {
                    const script = document.createElement('script');
                    script.src = 'https://checkout.razorpay.com/v1/checkout.js';
                    script.onload = resolve;
                    script.onerror = () => reject(
                        new Error('Unable to load Razorpay checkout.')
                    );
                    document.body.appendChild(script);
                });
            }

            const options = {
                key: payment.keyId,
                amount: payment.amount,
                currency: payment.currency,
                name: 'SthreeConnect',
                description: 'Pending Orders Test Payment',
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

                        showToast(
                            'Test payment verified successfully!',
                            'success'
                        );

                        await loadOrders();

                    } catch (err) {
                        showToast(err.message, 'error');
                    }
                },

                modal: {
                    ondismiss: function () {
                        showToast(
                            'Payment window closed. Orders remain pending.',
                            'warning'
                        );

                        if (button) {
                            button.disabled = false;
                            button.textContent = 'Pay Pending Orders';
                        }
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

            if (button) {
                button.disabled = false;
                button.textContent = 'Pay Pending Orders';
            }
        }
    }

    function renderOrders() {
        const q = document.getElementById('custOrderSearch')
            .value.trim().toLowerCase();

        const st = document.getElementById('custOrderStatusFilter').value;

        const filtered = ordersCache.filter(o => {
            const matchQ = !q ||
                o.orderNumber.toLowerCase().includes(q) ||
                o.groupName.toLowerCase().includes(q);

            const matchSt = !st || o.status === st;

            return matchQ && matchSt;
        });

        const list = document.getElementById('custOrdersList');

        const hasPendingOrders = ordersCache.some(
            order => order.status === 'NEW_ORDER'
        );

        const paymentButton = hasPendingOrders ? `
            <div class="alert alert-warning d-flex justify-content-between align-items-center flex-wrap gap-2">
                <span>You have orders awaiting payment.</span>
                <button class="btn btn-warning btn-sm" id="payPendingOrdersBtn">
                    Pay Pending Orders
                </button>
            </div>
        ` : '';

        if (filtered.length === 0) {
            list.innerHTML = `
                ${paymentButton}
                <div class="text-center py-5 text-muted">
                    No matching orders found.
                    <a href="marketplace.html">Start shopping</a>.
                </div>
            `;

            const payButton = document.getElementById('payPendingOrdersBtn');

            if (payButton) {
                payButton.addEventListener('click', startPendingPayment);
            }

            return;
        }

        list.innerHTML = `
            ${paymentButton}

            ${filtered.map(o => {
                const canCancel =
                    o.status === 'NEW_ORDER' || o.status === 'CONFIRMED';

                return `
                    <div class="border rounded-3 p-3 mb-3 bg-white">

                        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                            <div>
                                <span class="fw-bold text-success">
                                    ${escapeHtml(o.orderNumber)}
                                </span>

                                <span class="text-muted small ms-2">
                                    from <strong>${escapeHtml(o.groupName)}</strong>
                                </span>

                                <div class="small text-muted">
                                    Placed on ${formatDateTime(o.createdAt)}
                                    • Deliver to: ${escapeHtml(o.shippingAddress)}
                                </div>
                            </div>

                            <div class="d-flex align-items-center gap-2">
                                ${statusBadge(o.status)}
                                <strong class="text-success fs-5 ms-2">
                                    ${formatCurrency(o.totalAmount)}
                                </strong>
                            </div>
                        </div>

                        ${renderStepper(o.status)}

                        ${o.status === 'IN_PRODUCTION' && o.totalQuantity > 0 ? `
                            <div class="mb-2">
                                <div class="d-flex justify-content-between small mb-1">
                                    <span>SHG Production Progress</span>
                                    <strong>
                                        ${o.completedQuantity} / ${o.totalQuantity}
                                        units (${o.completionPercentage}%)
                                    </strong>
                                </div>

                                <div class="sc-progress">
                                    <div class="sc-progress-bar"
                                         style="width:${o.completionPercentage}%">
                                    </div>
                                </div>
                            </div>
                        ` : ''}

                        <div class="table-responsive">
                            <table class="table table-sm mb-2">
                                <thead class="table-light">
                                    <tr>
                                        <th>Product</th>
                                        <th>Qty</th>
                                        <th>Unit Price</th>
                                        <th>Subtotal</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    ${o.items.map(i => `
                                        <tr>
                                            <td>${escapeHtml(i.productName)}</td>
                                            <td>${i.quantity}</td>
                                            <td>${formatCurrency(i.unitPrice)}</td>
                                            <td>${formatCurrency(i.subtotal)}</td>
                                        </tr>
                                    `).join('')}
                                </tbody>
                            </table>
                        </div>

                        <div class="d-flex justify-content-end">
                            ${canCancel ? `
                                <button
                                    class="btn btn-sm btn-outline-danger cancel-order-btn"
                                    data-id="${o.id}">
                                    Cancel Order
                                </button>
                            ` : ''}
                        </div>

                    </div>
                `;
            }).join('')}
        `;

        const payButton = document.getElementById('payPendingOrdersBtn');

        if (payButton) {
            payButton.addEventListener('click', startPendingPayment);
        }

        list.querySelectorAll('.cancel-order-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                if (!confirm('Are you sure you want to cancel this order?')) {
                    return;
                }

                try {
                    await request(`/api/orders/${btn.dataset.id}/cancel`, {
                        method: 'POST'
                    });

                    showToast(
                        'Order cancelled and stock restored.',
                        'info'
                    );

                    await loadOrders();

                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    }

    async function loadOrders() {
        ordersCache = await request('/api/orders/my');

        document.getElementById('statCustOrders').textContent =
            ordersCache.length;

        document.getElementById('statCustActive').textContent =
            ordersCache.filter(o =>
                !['COMPLETED', 'CANCELLED'].includes(o.status)
            ).length;

        document.getElementById('statCustDone').textContent =
            ordersCache.filter(o => o.status === 'COMPLETED').length;

        const spent = ordersCache
            .filter(o => o.status !== 'CANCELLED')
            .reduce((acc, o) => acc + Number(o.totalAmount || 0), 0);

        document.getElementById('statCustSpent').textContent =
            formatCurrency(spent);

        renderOrders();
    }

    async function loadNotifications() {
        const notifs = await request('/api/notifications');

        const list = document.getElementById('custNotificationsList');

        if (notifs.length === 0) {
            list.innerHTML = `
                <div class="text-muted py-4 text-center">
                    No notifications yet.
                </div>
            `;
            return;
        }

        list.innerHTML = notifs.map(n => `
            <div class="p-3 border rounded-3 mb-2
                ${n.isRead ? 'bg-light' : 'bg-white border-success'}">

                <div class="d-flex justify-content-between">
                    <strong>${escapeHtml(n.title)}</strong>
                    <small class="text-muted">
                        ${formatDateTime(n.createdAt)}
                    </small>
                </div>

                <p class="small text-muted mb-1">
                    ${escapeHtml(n.message)}
                </p>

                ${!n.isRead ? `
                    <button
                        class="btn btn-link btn-sm p-0 text-success mark-read-btn"
                        data-id="${n.id}">
                        Mark as read
                    </button>
                ` : ''}
            </div>
        `).join('');

        list.querySelectorAll('.mark-read-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                await request(`/api/notifications/${btn.dataset.id}/read`, {
                    method: 'PATCH'
                });

                await loadNotifications();
            });
        });
    }

    document.getElementById('custReadAllBtn')
        .addEventListener('click', async () => {
            await request('/api/notifications/read-all', {
                method: 'PATCH'
            });

            await loadNotifications();

            showToast('All notifications marked read', 'success');
        });

    document.getElementById('custOrderSearch')
        .addEventListener('input', renderOrders);

    document.getElementById('custOrderStatusFilter')
        .addEventListener('change', renderOrders);

    document.getElementById('custProfileForm')
        .addEventListener('submit', async (e) => {
            e.preventDefault();

            try {
                const updated = await request('/api/profile', {
                    method: 'PUT',
                    body: JSON.stringify({
                        fullName: document.getElementById('profName').value.trim(),
                        phone: document.getElementById('profPhone').value.trim()
                    })
                });

                document.getElementById('custSidebarName').textContent =
                    updated.fullName;

                showToast('Profile updated!', 'success');

            } catch (err) {
                showToast(err.message, 'error');
            }
        });

    await Promise.all([
        loadOrders(),
        loadNotifications()
    ]);
});