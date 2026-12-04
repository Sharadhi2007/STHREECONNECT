document.addEventListener('DOMContentLoaded', async () => {
    const { API_BASE, request, resolveImageUrl, formatCurrency, formatDate, formatDateTime, statusBadge, escapeHtml, showToast } = window.SthreeAPI;
    const user = await window.SthreeAuth.requireRole(['GROUP_LEADER']);
    if (!user) return;

    await window.SthreeAuth.renderNavbar();

    document.getElementById('leadSidebarName').textContent = user.fullName;
    document.getElementById('leadSidebarGroup').textContent = user.groupName || 'SHG Group';
    document.getElementById('leadSidebarCode').textContent = user.groupCode ? `Group Code: ${user.groupCode}` : '';

    document.querySelectorAll('.sc-side-link[data-tab]').forEach(btn => {
        btn.addEventListener('click', () => {
            document.querySelectorAll('.sc-side-link[data-tab]').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');
            document.querySelectorAll('.dash-tab').forEach(sec => sec.classList.add('d-none'));
            document.getElementById(btn.dataset.tab).classList.remove('d-none');
        });
    });

    let membersCache = [];
    let approvedMembers = [];
    let ordersCache = [];
    let productsCache = [];
    let financialChart = null;
    let orderChart = null;

    async function loadSummary() {
        const s = await request('/api/dashboard/leader');
        document.getElementById('statLeadMembers').textContent = s.totalMembers;
        document.getElementById('statLeadPendingReq').textContent = s.pendingJoinRequests > 0 ? `${s.pendingJoinRequests} pending request(s)` : '';
        document.getElementById('statLeadProducts').textContent = s.activeProducts;
        document.getElementById('statLeadOrders').textContent = s.totalOrders;
        document.getElementById('statLeadOrderSub').textContent = `${s.pendingOrders} pending • ${s.ordersInProduction} in prod`;
        document.getElementById('statLeadTasks').textContent = s.pendingTasks;
        document.getElementById('statLeadRevenue').textContent = formatCurrency(s.totalRevenue);
        document.getElementById('statLeadProfit').textContent = formatCurrency(s.netProfit);
    }

    async function loadMembers() {
        membersCache = await request('/api/members');
        approvedMembers = membersCache.filter(m => m.status === 'APPROVED');

        const tbody = document.getElementById('leadMembersBody');
        tbody.innerHTML = membersCache.length ? membersCache.map(m => `
            <tr>
                <td>
                    <strong>${escapeHtml(m.fullName)}</strong>
                    <div class="small text-muted">${escapeHtml(m.email)} • ${escapeHtml(m.phone)}</div>
                </td>
                <td>${escapeHtml(m.specialty || '-')}</td>
                <td>${m.dailyCapacity} / day</td>
                <td>${m.completedUnits} units (${m.completedTasks} tasks)</td>
                <td>${statusBadge(m.status)}</td>
                <td>
                    ${m.status === 'PENDING' ? `
                        <button class="btn btn-sm btn-success me-1 mem-status-btn" data-id="${m.membershipId}" data-status="APPROVED">Approve</button>
                        <button class="btn btn-sm btn-outline-danger mem-status-btn" data-id="${m.membershipId}" data-status="REJECTED">Reject</button>
                    ` : `
                        <button class="btn btn-sm btn-outline-success mem-cap-btn" data-id="${m.membershipId}" data-cap="${m.dailyCapacity}">Edit Capacity</button>
                    `}
                </td>
            </tr>
        `).join('') : '<tr><td colspan="6" class="text-center text-muted py-4">No members yet.</td></tr>';

        tbody.querySelectorAll('.mem-status-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await request(`/api/members/${btn.dataset.id}`, {
                        method: 'PATCH',
                        body: JSON.stringify({ status: btn.dataset.status })
                    });
                    showToast(`Member ${btn.dataset.status.toLowerCase()}!`, 'success');
                    await Promise.all([loadMembers(), loadSummary()]);
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        tbody.querySelectorAll('.mem-cap-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                const nextCap = prompt('Enter new daily production capacity:', btn.dataset.cap);
                if (!nextCap || Number(nextCap) < 1) return;
                try {
                    await request(`/api/members/${btn.dataset.id}`, {
                        method: 'PATCH',
                        body: JSON.stringify({ dailyCapacity: Number(nextCap) })
                    });
                    showToast('Member capacity updated!', 'success');
                    await loadMembers();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        document.getElementById('taskAssignee').innerHTML = approvedMembers.length
            ? approvedMembers.map(m => `<option value="${m.userId}">${escapeHtml(m.fullName)} (Cap: ${m.dailyCapacity}/day)</option>`).join('')
            : '<option value="">No approved members</option>';
    }

    const addMemModal = new bootstrap.Modal(document.getElementById('addMemberModal'));
    document.getElementById('addMemberForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await request('/api/members', {
                method: 'POST',
                body: JSON.stringify({
                    fullName: document.getElementById('newMemName').value.trim(),
                    email: document.getElementById('newMemEmail').value.trim(),
                    phone: document.getElementById('newMemPhone').value.trim(),
                    password: document.getElementById('newMemPass').value,
                    specialty: document.getElementById('newMemSpecialty').value.trim(),
                    dailyCapacity: Number(document.getElementById('newMemCap').value || 10)
                })
            });
            showToast('Member added to SHG!', 'success');
            e.target.reset();
            addMemModal.hide();
            await Promise.all([loadMembers(), loadSummary()]);
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    // Orders & Collaborative Allocation
    const allocModal = new bootstrap.Modal(document.getElementById('allocateOrderModal'));

    function renderOrders() {
        const q = document.getElementById('leadOrderSearch').value.trim().toLowerCase();
        const st = document.getElementById('leadOrderFilter').value;
        const filtered = ordersCache.filter(o => {
            const matchQ = !q || o.orderNumber.toLowerCase().includes(q) || o.customerName.toLowerCase().includes(q);
            const matchSt = !st || o.status === st;
            return matchQ && matchSt;
        });

        const wrap = document.getElementById('leadOrdersList');
        if (!filtered.length) {
            wrap.innerHTML = '<div class="text-center text-muted py-5">No matching orders found.</div>';
            return;
        }

        wrap.innerHTML = filtered.map(o => {
            const locked = o.status === 'COMPLETED' || o.status === 'CANCELLED';
            return `
                <div class="border rounded-3 p-3 mb-3 bg-white">
                    <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
                        <div>
                            <h6 class="fw-bold text-success mb-0">${escapeHtml(o.orderNumber)} • ${formatCurrency(o.totalAmount)}</h6>
                            <div class="small text-muted">Customer: <strong>${escapeHtml(o.customerName)}</strong> (${escapeHtml(o.contactPhone)}) • ${formatDateTime(o.createdAt)}</div>
                            <div class="small text-muted">Address: ${escapeHtml(o.shippingAddress)}</div>
                        </div>
                        <div class="d-flex flex-wrap align-items-center gap-2">
                            ${statusBadge(o.status)}
                            ${!locked ? `
                                <button class="btn btn-sc-gold btn-sm open-alloc-btn" data-id="${o.id}">
                                    <i class="bi bi-pie-chart me-1"></i> Allocate Order
                                </button>
                                <select class="form-select form-select-sm order-status-sel" data-id="${o.id}" style="width:185px;">
                                    <option value="NEW_ORDER" ${o.status === 'NEW_ORDER' ? 'selected' : ''}>New Order</option>
                                    <option value="CONFIRMED" ${o.status === 'CONFIRMED' ? 'selected' : ''}>Confirmed</option>
                                    <option value="IN_PRODUCTION" ${o.status === 'IN_PRODUCTION' ? 'selected' : ''}>In Production</option>
                                    <option value="READY_FOR_DELIVERY" ${o.status === 'READY_FOR_DELIVERY' ? 'selected' : ''}>Ready for Delivery</option>
                                    <option value="COMPLETED">Completed</option>
                                    <option value="CANCELLED">Cancelled</option>
                                </select>
                            ` : ''}
                        </div>
                    </div>

                    <div class="mb-2">
                        <div class="d-flex justify-content-between small mb-1">
                            <span>Overall Collaborative Progress (${o.allocatedQuantity}/${o.totalQuantity} allocated)</span>
                            <strong>${o.completedQuantity} / ${o.totalQuantity} units (${o.completionPercentage}%)</strong>
                        </div>
                        <div class="sc-progress"><div class="sc-progress-bar" style="width:${o.completionPercentage}%"></div></div>
                    </div>

                    <div class="row g-3 mt-1">
                        <div class="col-md-6">
                            <div class="small fw-bold text-success mb-1">Order Items</div>
                            ${o.items.map(i => `
                                <div class="small border-bottom py-1 d-flex justify-content-between">
                                    <span>${escapeHtml(i.productName)} (x${i.quantity})</span>
                                    <span class="text-muted">Alloc: ${i.allocatedQuantity}/${i.quantity} • Done: ${i.completedQuantity}</span>
                                </div>
                            `).join('')}
                        </div>
                        <div class="col-md-6">
                            <div class="small fw-bold text-success mb-1">Member Production Split</div>
                            ${o.allocations && o.allocations.length ? o.allocations.map(a => `
                                <div class="small border-bottom py-1 d-flex justify-content-between align-items-center">
                                    <span><strong>${escapeHtml(a.memberName)}</strong> (${escapeHtml(a.productName)}): ${a.completedQuantity}/${a.assignedQuantity}</span>
                                    <span>
                                        ${statusBadge(a.status)}
                                        ${a.completedQuantity === 0 && !locked ? `<button class="btn btn-link btn-sm text-danger p-0 ms-1 del-alloc-btn" data-id="${a.id}" title="Remove">×</button>` : ''}
                                    </span>
                                </div>
                            `).join('') : '<div class="small text-muted">Not split among members yet. Click "Allocate Order" to divide work.</div>'}
                        </div>
                    </div>
                </div>
            `;
        }).join('');

        wrap.querySelectorAll('.order-status-sel').forEach(sel => {
            sel.addEventListener('change', async () => {
                const nextStatus = sel.value;
                if (nextStatus === 'CANCELLED' && !confirm('Cancel this order and restore product stock?')) {
                    await loadOrders();
                    return;
                }
                try {
                    await request(`/api/orders/${sel.dataset.id}/status`, {
                        method: 'PATCH',
                        body: JSON.stringify({ status: nextStatus })
                    });
                    showToast('Order status updated!', 'success');
                    await Promise.all([loadOrders(), loadSummary(), loadEarningsReport()]);
                } catch (err) {
                    showToast(err.message, 'error');
                    await loadOrders();
                }
            });
        });

        wrap.querySelectorAll('.del-alloc-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                if (!confirm('Remove this allocation split?')) return;
                try {
                    await request(`/api/allocations/${btn.dataset.id}`, { method: 'DELETE' });
                    showToast('Allocation removed', 'info');
                    await loadOrders();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        wrap.querySelectorAll('.open-alloc-btn').forEach(btn => {
            btn.addEventListener('click', () => openAllocateModal(Number(btn.dataset.id)));
        });
    }

    function openAllocateModal(orderId) {
        const order = ordersCache.find(o => o.id === orderId);
        if (!order) return;
        if (!approvedMembers.length) {
            showToast('Approve at least one SHG member before allocating an order.', 'warning');
            return;
        }

        document.getElementById('allocOrderId').value = order.id;
        const itemSel = document.getElementById('allocOrderItemSelect');
        itemSel.innerHTML = order.items.map(i => {
            const remaining = Math.max(0, i.quantity - i.allocatedQuantity);
            return `<option value="${i.id}" data-remaining="${remaining}" data-total="${i.quantity}">
                ${escapeHtml(i.productName)} — Ordered: ${i.quantity}, Allocated: ${i.allocatedQuantity}, Remaining: ${remaining}
            </option>`;
        }).join('');

        const container = document.getElementById('allocRowsContainer');
        container.innerHTML = '';

        function updateAllocValidation() {
            const opt = itemSel.selectedOptions[0];
            const remaining = opt ? Number(opt.dataset.remaining) : 0;
            document.getElementById('allocItemHint').textContent = `Remaining units available to allocate: ${remaining}`;
            let sum = 0;
            container.querySelectorAll('.alloc-row-qty').forEach(inp => {
                sum += Number(inp.value || 0);
            });
            const box = document.getElementById('allocValidationStatus');
            const over = sum > remaining;
            box.className = `alert ${over ? 'alert-danger' : 'alert-info'} py-2 small mb-0`;
            box.innerHTML = `Total entered: <strong>${sum}</strong> / ${remaining} remaining units ${over ? '— Exceeds remaining order quantity!' : ''}`;
        }

        function addAllocRow() {
            const row = document.createElement('div');
            row.className = 'row g-2 align-items-center alloc-split-row';
            row.innerHTML = `
                <div class="col-md-5">
                    <select class="form-select form-select-sm alloc-row-member" required>
                        ${approvedMembers.map(m => `<option value="${m.userId}">${escapeHtml(m.fullName)} (Cap: ${m.dailyCapacity}/day)</option>`).join('')}
                    </select>
                </div>
                <div class="col-md-3">
                    <input type="number" min="1" class="form-control form-control-sm alloc-row-qty" placeholder="Qty" required>
                </div>
                <div class="col-md-3">
                    <input type="text" class="form-control form-control-sm alloc-row-notes" placeholder="Notes (optional)">
                </div>
                <div class="col-md-1 text-end">
                    <button type="button" class="btn btn-sm btn-outline-danger remove-row-btn">×</button>
                </div>
            `;
            row.querySelector('.alloc-row-qty').addEventListener('input', updateAllocValidation);
            row.querySelector('.remove-row-btn').addEventListener('click', () => {
                row.remove();
                updateAllocValidation();
            });
            container.appendChild(row);
            updateAllocValidation();
        }

        itemSel.onchange = updateAllocValidation;
        document.getElementById('addAllocRowBtn').onclick = addAllocRow;
        addAllocRow();
        allocModal.show();
    }

    document.getElementById('allocateOrderForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const orderId = document.getElementById('allocOrderId').value;
        const orderItemId = Number(document.getElementById('allocOrderItemSelect').value);
        const allocations = [];
        document.querySelectorAll('.alloc-split-row').forEach(row => {
            allocations.push({
                orderItemId,
                memberId: Number(row.querySelector('.alloc-row-member').value),
                assignedQuantity: Number(row.querySelector('.alloc-row-qty').value),
                notes: row.querySelector('.alloc-row-notes').value.trim()
            });
        });

        try {
            await request(`/api/orders/${orderId}/allocations`, {
                method: 'POST',
                body: JSON.stringify({ allocations })
            });
            showToast('Order collaboratively allocated to members!', 'success');
            allocModal.hide();
            await Promise.all([loadOrders(), loadSummary()]);
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    async function loadOrders() {
        ordersCache = await request('/api/orders/group');
        renderOrders();

        const taskOrderSel = document.getElementById('taskOrderId');
        taskOrderSel.innerHTML = '<option value="">-- General Group Task --</option>' +
            ordersCache.filter(o => o.status !== 'CANCELLED' && o.status !== 'COMPLETED')
                .map(o => `<option value="${o.id}">${escapeHtml(o.orderNumber)} (${escapeHtml(o.customerName)})</option>`).join('');

        renderOrderChart();
    }

    document.getElementById('leadOrderSearch').addEventListener('input', renderOrders);
    document.getElementById('leadOrderFilter').addEventListener('change', renderOrders);

    // Products
    const prodModal = new bootstrap.Modal(document.getElementById('leadProductModal'));
    async function loadCategories() {
        const cats = await request('/api/categories');
        document.getElementById('leadProdCategory').innerHTML = cats.map(c => `<option value="${c.id}">${escapeHtml(c.name)}</option>`).join('');
    }

    function renderProducts() {
        const q = document.getElementById('leadProdSearch').value.trim().toLowerCase();
        const filtered = productsCache.filter(p => !q || p.name.toLowerCase().includes(q) || p.categoryName.toLowerCase().includes(q));
        const grid = document.getElementById('leadProductsGrid');
        grid.innerHTML = filtered.length ? filtered.map(p => `
            <div class="col-md-6 col-lg-4">
                <div class="sc-product-card">
                    <img src="${resolveImageUrl(p.imageUrl)}" class="sc-product-img" onerror="this.src='images/product-placeholder.svg'">
                    <div class="sc-product-body">
                        <div class="d-flex justify-content-between mb-1">
                            <span class="badge badge-sc-soft">${escapeHtml(p.categoryName)}</span>
                            <span class="small ${p.availableQuantity > 0 ? 'text-success' : 'text-danger'} fw-semibold">Stock: ${p.availableQuantity}</span>
                        </div>
                        <h6 class="fw-bold mb-1">${escapeHtml(p.name)}</h6>
                        <p class="small text-muted flex-grow-1 mb-2">${escapeHtml(p.description.slice(0, 80))}</p>
                        <div class="d-flex justify-content-between align-items-center pt-2 border-top">
                            <span class="sc-price">${formatCurrency(p.price)}</span>
                            <div class="d-flex gap-1">
                                <button class="btn btn-sm btn-outline-success edit-lead-prod" data-id="${p.id}">Edit</button>
                                <button class="btn btn-sm btn-outline-danger del-lead-prod" data-id="${p.id}">Delete</button>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        `).join('') : '<div class="col-12 text-center text-muted py-4">No products found.</div>';

        grid.querySelectorAll('.edit-lead-prod').forEach(btn => {
            btn.addEventListener('click', () => {
                const p = productsCache.find(x => x.id === Number(btn.dataset.id));
                if (!p) return;
                document.getElementById('leadProdModalTitle').textContent = 'Edit Product';
                document.getElementById('leadProdId').value = p.id;
                document.getElementById('leadProdName').value = p.name;
                document.getElementById('leadProdCategory').value = p.categoryId;
                document.getElementById('leadProdPrice').value = p.price;
                document.getElementById('leadProdQty').value = p.availableQuantity;
                document.getElementById('leadProdDesc').value = p.description;
                document.getElementById('leadProdImageUrl').value = p.imageUrl || '';
                document.getElementById('leadProdAvailable').checked = !!p.isAvailable;
                prodModal.show();
            });
        });

        grid.querySelectorAll('.del-lead-prod').forEach(btn => {
            btn.addEventListener('click', async () => {
                if (!confirm('Delete this product?')) return;
                try {
                    await request(`/api/products/${btn.dataset.id}`, { method: 'DELETE' });
                    showToast('Product deleted', 'info');
                    await Promise.all([loadProducts(), loadSummary()]);
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    }

    async function loadProducts() {
        productsCache = await request('/api/products/my-group');
        renderProducts();
    }

    document.getElementById('leadProdSearch').addEventListener('input', renderProducts);
    document.getElementById('leadAddProdBtn').addEventListener('click', () => {
        document.getElementById('leadProdModalTitle').textContent = 'Add Product';
        document.getElementById('leadProductForm').reset();
        document.getElementById('leadProdId').value = '';
        document.getElementById('leadProdImageUrl').value = '';
    });

    document.getElementById('leadProductForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            let imageUrl = document.getElementById('leadProdImageUrl').value;
            const fileInput = document.getElementById('leadProdImageFile');
            if (fileInput.files && fileInput.files[0]) {
                const fd = new FormData();
                fd.append('file', fileInput.files[0]);
                const up = await request('/api/products/upload-image', { method: 'POST', body: fd });
                imageUrl = up.imageUrl;
            }
            const id = document.getElementById('leadProdId').value;
            const payload = {
                name: document.getElementById('leadProdName').value.trim(),
                categoryId: Number(document.getElementById('leadProdCategory').value),
                price: Number(document.getElementById('leadProdPrice').value),
                availableQuantity: Number(document.getElementById('leadProdQty').value),
                description: document.getElementById('leadProdDesc').value.trim(),
                imageUrl,
                isAvailable: document.getElementById('leadProdAvailable').checked
            };
            if (id) {
                await request(`/api/products/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
                showToast('Product updated!', 'success');
            } else {
                await request('/api/products', { method: 'POST', body: JSON.stringify(payload) });
                showToast('Product added!', 'success');
            }
            prodModal.hide();
            await Promise.all([loadProducts(), loadSummary()]);
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    // Production Tasks
    async function loadTasks() {
        const tasks = await request('/api/tasks/group');
        document.getElementById('leadTasksList').innerHTML = tasks.length ? tasks.map(t => `
            <div class="border rounded-3 p-3 mb-2 bg-white">
                <div class="d-flex justify-content-between align-items-start">
                    <div>
                        <strong>${escapeHtml(t.title)}</strong>
                        <div class="small text-muted">Assigned to <strong>${escapeHtml(t.assignedToName)}</strong> ${t.orderNumber ? `• Order ${escapeHtml(t.orderNumber)}` : ''}</div>
                        <div class="small text-muted">Progress: ${t.completedQuantity}/${t.targetQuantity} • Due: ${formatDate(t.dueDate)}</div>
                    </div>
                    ${statusBadge(t.status)}
                </div>
            </div>
        `).join('') : '<div class="text-muted text-center py-4">No tasks assigned yet.</div>';
    }

    document.getElementById('leadCreateTaskForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const ordId = document.getElementById('taskOrderId').value;
            await request('/api/tasks', {
                method: 'POST',
                body: JSON.stringify({
                    assignedToId: Number(document.getElementById('taskAssignee').value),
                    orderId: ordId ? Number(ordId) : null,
                    title: document.getElementById('taskTitle').value.trim(),
                    description: document.getElementById('taskDesc').value.trim(),
                    targetQuantity: Number(document.getElementById('taskTargetQty').value),
                    dueDate: document.getElementById('taskDueDate').value || null
                })
            });
            showToast('Task assigned and member notified!', 'success');
            e.target.reset();
            await Promise.all([loadTasks(), loadSummary()]);
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    // Raw Materials
    async function loadMaterials() {
        const [allMats, incoming, outgoing] = await Promise.all([
            request('/api/materials'),
            request('/api/materials/requests/incoming'),
            request('/api/materials/requests/outgoing')
        ]);

        const allEl = document.getElementById('leadAllMaterials');
        allEl.innerHTML = allMats.length ? allMats.map(m => {
            const canReq = m.groupId !== user.groupId && m.listingType === 'SURPLUS' && m.status !== 'FULFILLED' && Number(m.quantity) > 0;
            return `
                <div class="border rounded-3 p-3 mb-2 bg-white">
                    <div class="d-flex justify-content-between">
                        <div>
                            <strong>${escapeHtml(m.name)}</strong> (${m.quantity} ${escapeHtml(m.unit)})
                            <div class="small text-muted">${escapeHtml(m.groupName)} • ${escapeHtml(m.listingType)}</div>
                        </div>
                        ${statusBadge(m.status)}
                    </div>
                    ${canReq ? `
                        <div class="d-flex gap-2 mt-2">
                            <input type="number" step="0.01" min="0.01" max="${m.quantity}" placeholder="Qty" class="form-control form-control-sm" id="leadReqQty-${m.id}" style="width:90px;">
                            <input type="text" placeholder="Note" class="form-control form-control-sm" id="leadReqNote-${m.id}">
                            <button class="btn btn-sc-outline btn-sm lead-req-mat" data-id="${m.id}">Request</button>
                        </div>
                    ` : ''}
                </div>
            `;
        }).join('') : '<div class="text-muted">No raw materials posted.</div>';

        allEl.querySelectorAll('.lead-req-mat').forEach(btn => {
            btn.addEventListener('click', async () => {
                const id = btn.dataset.id;
                const qty = Number(document.getElementById(`leadReqQty-${id}`).value);
                if (!qty || qty <= 0) {
                    showToast('Enter a valid quantity', 'warning');
                    return;
                }
                try {
                    await request('/api/materials/requests', {
                        method: 'POST',
                        body: JSON.stringify({
                            materialId: Number(id),
                            requestedQuantity: qty,
                            notes: document.getElementById(`leadReqNote-${id}`).value.trim()
                        })
                    });
                    showToast('Material request sent!', 'success');
                    await loadMaterials();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        const incEl = document.getElementById('leadIncomingMatReqs');
        incEl.innerHTML = incoming.length ? incoming.map(r => `
            <div class="border rounded-3 p-2 mb-2 bg-white">
                <div class="d-flex justify-content-between align-items-center mb-1">
                    <strong class="small">${escapeHtml(r.materialName)} (${r.requestedQuantity} ${escapeHtml(r.unit)})</strong>
                    ${statusBadge(r.status)}
                </div>
                <div class="small text-muted mb-2">From: ${escapeHtml(r.requestingGroupName)} • ${escapeHtml(r.notes || '')}</div>
                ${r.status === 'REQUESTED' || r.status === 'APPROVED' ? `
                    <div class="d-flex gap-1">
                        ${r.status === 'REQUESTED' ? `<button class="btn btn-sm btn-outline-success mat-resp-btn" data-id="${r.id}" data-status="APPROVED">Approve</button>` : ''}
                        <button class="btn btn-sm btn-success mat-resp-btn" data-id="${r.id}" data-status="FULFILLED">Fulfill</button>
                        <button class="btn btn-sm btn-outline-danger mat-resp-btn" data-id="${r.id}" data-status="REJECTED">Reject</button>
                    </div>
                ` : ''}
            </div>
        `).join('') : '<div class="small text-muted">No incoming requests.</div>';

        incEl.querySelectorAll('.mat-resp-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await request(`/api/materials/requests/${btn.dataset.id}/respond`, {
                        method: 'PATCH',
                        body: JSON.stringify({ status: btn.dataset.status })
                    });
                    showToast(`Request ${btn.dataset.status.toLowerCase()}!`, 'success');
                    await loadMaterials();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        document.getElementById('leadOutgoingMatReqs').innerHTML = outgoing.length ? outgoing.map(r => `
            <div class="border rounded-3 p-2 mb-2 d-flex justify-content-between align-items-center">
                <div class="small"><strong>${escapeHtml(r.materialName)}</strong> (${r.requestedQuantity} ${escapeHtml(r.unit)}) from ${escapeHtml(r.providerGroupName)}</div>
                ${statusBadge(r.status)}
            </div>
        `).join('') : '<div class="small text-muted">No outgoing requests.</div>';
    }

    document.getElementById('leadAddMaterialForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await request('/api/materials', {
                method: 'POST',
                body: JSON.stringify({
                    name: document.getElementById('leadMatName').value.trim(),
                    quantity: Number(document.getElementById('leadMatQty').value),
                    unit: document.getElementById('leadMatUnit').value.trim(),
                    listingType: document.getElementById('leadMatType').value,
                    description: document.getElementById('leadMatDesc').value.trim()
                })
            });
            showToast('Raw material added!', 'success');
            e.target.reset();
            await loadMaterials();
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    // Earnings & Reports + Charts
    async function loadEarningsReport() {
        const start = document.getElementById('repStartDate').value;
        const end = document.getElementById('repEndDate').value;
        const params = new URLSearchParams();
        if (start && end) {
            params.set('startDate', start);
            params.set('endDate', end);
        }
        const rep = await request(`/api/earnings/report?${params.toString()}`);

        document.getElementById('repRevenue').textContent = formatCurrency(rep.totalRevenue);
        document.getElementById('repExpenses').textContent = formatCurrency(rep.totalExpenses);
        document.getElementById('repProfit').textContent = formatCurrency(rep.netProfit);

        document.getElementById('repProductSalesBody').innerHTML = rep.productSales.length
            ? rep.productSales.map(r => `<tr><td>${escapeHtml(r.productName)}</td><td>${r.unitsSold}</td><td>${formatCurrency(r.revenue)}</td></tr>`).join('')
            : '<tr><td colspan="3" class="text-center text-muted">No completed product sales in range.</td></tr>';

        document.getElementById('repMemberContribBody').innerHTML = rep.memberContributions.length
            ? rep.memberContributions.map(m => `<tr><td>${escapeHtml(m.memberName)}</td><td>${m.allocatedUnits}</td><td>${m.completedUnits}</td><td>${m.completedTasks}</td><td>${formatCurrency(m.estimatedShare)}</td></tr>`).join('')
            : '<tr><td colspan="5" class="text-center text-muted">No member contributions recorded.</td></tr>';

        document.getElementById('repEarningsBody').innerHTML = rep.orderEarnings.length
            ? rep.orderEarnings.map(e => `<tr><td>${formatDate(e.recordedDate)}</td><td>${escapeHtml(e.orderNumber || '-')}</td><td>${escapeHtml(e.description)}</td><td>${formatCurrency(e.amount)}</td></tr>`).join('')
            : '<tr><td colspan="4" class="text-center text-muted">No earnings records in range.</td></tr>';

        document.getElementById('repExpensesBody').innerHTML = rep.expenses.length
            ? rep.expenses.map(ex => `<tr><td>${formatDate(ex.expenseDate)}</td><td>${escapeHtml(ex.category)}</td><td>${escapeHtml(ex.description)}</td><td>${formatCurrency(ex.amount)}</td></tr>`).join('')
            : '<tr><td colspan="4" class="text-center text-muted">No expenses in range.</td></tr>';

        renderFinancialChart(rep.monthlySummary);
    }

    function renderFinancialChart(monthly) {
        const ctx = document.getElementById('financialChart');
        if (!ctx || typeof Chart === 'undefined') return;
        if (financialChart) financialChart.destroy();

        const labels = monthly.map(m => m.month);
        financialChart = new Chart(ctx, {
            type: 'bar',
            data: {
                labels: labels.length ? labels : ['No Data'],
                datasets: [
                    { label: 'Revenue', data: monthly.map(m => m.revenue), backgroundColor: '#426b50' },
                    { label: 'Expenses', data: monthly.map(m => m.expenses), backgroundColor: '#c46644' },
                    { label: 'Net Profit', data: monthly.map(m => m.profit), backgroundColor: '#d4a84f' }
                ]
            },
            options: { responsive: true, plugins: { legend: { position: 'bottom' } } }
        });
    }

    function renderOrderChart() {
        const ctx = document.getElementById('orderStatusChart');
        if (!ctx || typeof Chart === 'undefined') return;
        if (orderChart) orderChart.destroy();

        const statuses = ['NEW_ORDER', 'CONFIRMED', 'IN_PRODUCTION', 'READY_FOR_DELIVERY', 'COMPLETED', 'CANCELLED'];
        const counts = statuses.map(s => ordersCache.filter(o => o.status === s).length);
        orderChart = new Chart(ctx, {
            type: 'doughnut',
            data: {
                labels: statuses.map(s => s.replace(/_/g, ' ')),
                datasets: [{
                    data: counts,
                    backgroundColor: ['#0d6efd', '#0dcaf0', '#ffc107', '#198754', '#365b43', '#dc3545']
                }]
            },
            options: { responsive: true, plugins: { legend: { position: 'bottom' } } }
        });
    }

    document.getElementById('repFilterBtn').addEventListener('click', loadEarningsReport);
    document.getElementById('repResetBtn').addEventListener('click', () => {
        document.getElementById('repStartDate').value = '';
        document.getElementById('repEndDate').value = '';
        loadEarningsReport();
    });

    document.getElementById('repCsvBtn').addEventListener('click', () => {
        const start = document.getElementById('repStartDate').value;
        const end = document.getElementById('repEndDate').value;
        const params = new URLSearchParams();
        if (start && end) {
            params.set('startDate', start);
            params.set('endDate', end);
        }
        window.open(`${API_BASE}/api/earnings/export?${params.toString()}`, '_blank');
    });

    document.getElementById('recordExpenseForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await request('/api/expenses', {
                method: 'POST',
                body: JSON.stringify({
                    category: document.getElementById('expCategory').value,
                    description: document.getElementById('expDesc').value.trim(),
                    amount: Number(document.getElementById('expAmount').value),
                    expenseDate: document.getElementById('expDate').value || null
                })
            });
            showToast('Expense recorded!', 'success');
            e.target.reset();
            await Promise.all([loadEarningsReport(), loadSummary()]);
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    // Announcements & Notifications
    async function loadComms() {
        const [anns, notifs] = await Promise.all([
            request('/api/announcements'),
            request('/api/notifications')
        ]);

        document.getElementById('leadAnnouncementsList').innerHTML = anns.length ? anns.map(a => `
            <div class="border rounded-3 p-3 mb-2 bg-white">
                <div class="d-flex justify-content-between">
                    <strong class="text-success">${escapeHtml(a.title)}</strong>
                    <small class="text-muted">${formatDate(a.createdAt)}</small>
                </div>
                <p class="small text-muted mb-0 mt-1">${escapeHtml(a.content)}</p>
            </div>
        `).join('') : '<div class="text-muted">No announcements yet.</div>';

        const notifHtml = notifs.length ? notifs.map(n => `
            <div class="p-3 border rounded-3 mb-2 ${n.isRead ? 'bg-light' : 'bg-white border-success'}">
                <div class="d-flex justify-content-between">
                    <strong>${escapeHtml(n.title)}</strong>
                    <small class="text-muted">${formatDateTime(n.createdAt)}</small>
                </div>
                <p class="small text-muted mb-1">${escapeHtml(n.message)}</p>
                ${!n.isRead ? `<button class="btn btn-link btn-sm p-0 text-success mark-lead-notif" data-id="${n.id}">Mark as read</button>` : ''}
            </div>
        `).join('') : '<div class="text-muted">No notifications.</div>';

        document.getElementById('leadNotifList').innerHTML = notifHtml;
        document.getElementById('overviewNotifList').innerHTML = notifs.slice(0, 5).map(n => `
            <div class="border-bottom py-2 d-flex justify-content-between align-items-center">
                <div class="small"><strong>${escapeHtml(n.title)}:</strong> ${escapeHtml(n.message)}</div>
                <small class="text-muted ms-2">${formatDateTime(n.createdAt)}</small>
            </div>
        `).join('') || '<div class="text-muted">No recent activity.</div>';

        document.querySelectorAll('.mark-lead-notif').forEach(btn => {
            btn.addEventListener('click', async () => {
                await request(`/api/notifications/${btn.dataset.id}/read`, { method: 'PATCH' });
                await loadComms();
            });
        });
    }

    document.getElementById('leadReadAllBtn').addEventListener('click', async () => {
        await request('/api/notifications/read-all', { method: 'PATCH' });
        await loadComms();
        showToast('All notifications marked read', 'success');
    });

    document.getElementById('leadAnnouncementForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await request('/api/announcements', {
                method: 'POST',
                body: JSON.stringify({
                    title: document.getElementById('annTitle').value.trim(),
                    content: document.getElementById('annContent').value.trim()
                })
            });
            showToast('Announcement published to all members!', 'success');
            e.target.reset();
            await loadComms();
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    await Promise.all([
        loadSummary(),
        loadCategories(),
        loadMembers(),
        loadOrders(),
        loadProducts(),
        loadTasks(),
        loadMaterials(),
        loadEarningsReport(),
        loadComms()
    ]);
});
