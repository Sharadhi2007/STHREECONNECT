document.addEventListener('DOMContentLoaded', async () => {
    const { request, resolveImageUrl, formatCurrency, formatDate, formatDateTime, statusBadge, escapeHtml, showToast } = window.SthreeAPI;
    const user = await window.SthreeAuth.requireRole(['SHG_MEMBER']);
    if (!user) return;

    await window.SthreeAuth.renderNavbar();

    document.getElementById('memSidebarName').textContent = user.fullName;
    document.getElementById('memSidebarGroup').textContent = user.groupName || 'No Group';

    document.querySelectorAll('.sc-side-link[data-tab]').forEach(btn => {
        btn.addEventListener('click', () => {
            document.querySelectorAll('.sc-side-link[data-tab]').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');
            document.querySelectorAll('.dash-tab').forEach(sec => sec.classList.add('d-none'));
            document.getElementById(btn.dataset.tab).classList.remove('d-none');
        });
    });

    const isApproved = user.membershipStatus === 'APPROVED';
    if (!isApproved) {
        const banner = document.getElementById('pendingBanner');
        banner.classList.remove('d-none');
        banner.innerHTML = `<strong>Membership Status: ${escapeHtml(user.membershipStatus || 'PENDING')}</strong> — Your request to join <strong>${escapeHtml(user.groupName || 'SHG Group')}</strong> is awaiting Group Leader approval. Group collaboration features will unlock once approved.`;
        document.getElementById('memAddProductBtn').disabled = true;
    }

    async function loadSummary() {
        const s = await request('/api/dashboard/member');
        document.getElementById('statAssignedTasks').textContent = s.assignedTasks;
        document.getElementById('statPendingTasks').textContent = s.pendingTasks;
        document.getElementById('statCompletedTasks').textContent = s.completedTasks;
        document.getElementById('statAllocCount').textContent = s.assignedAllocations;
        document.getElementById('statUnitsDone').textContent = s.totalCompletedUnits;
        document.getElementById('statMemberEarnings').textContent = formatCurrency(s.estimatedEarnings);
    }

    async function loadAllocations() {
        const allocs = await request('/api/allocations/my');
        const renderItem = (a) => {
            const pct = a.assignedQuantity > 0 ? Math.round((a.completedQuantity * 100) / a.assignedQuantity) : 0;
            return `
                <div class="border rounded-3 p-3 mb-3 bg-white">
                    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                        <div>
                            <strong>${escapeHtml(a.orderNumber)}</strong> — ${escapeHtml(a.productName)}
                            <div class="small text-muted">Assigned: ${a.assignedQuantity} | Completed: ${a.completedQuantity} | Pending: ${a.pendingQuantity}</div>
                        </div>
                        ${statusBadge(a.status)}
                    </div>
                    <div class="sc-progress mb-2"><div class="sc-progress-bar" style="width:${pct}%"></div></div>
                    <div class="d-flex flex-wrap align-items-center gap-2">
                        <label class="small text-muted">Completed Units:</label>
                        <input type="number" min="0" max="${a.assignedQuantity}" value="${a.completedQuantity}"
                               class="form-control form-control-sm alloc-qty" id="allocQty-${a.id}" style="width:90px;">
                        <button class="btn btn-sc-primary btn-sm update-alloc-btn" data-id="${a.id}">Update Progress</button>
                    </div>
                </div>
            `;
        };

        const emptyHtml = '<div class="text-muted text-center py-4">No collaborative order allocations assigned yet.</div>';
        document.getElementById('memberAllocationsList').innerHTML = allocs.length ? allocs.map(renderItem).join('') : emptyHtml;
        document.getElementById('overviewAllocations').innerHTML = allocs.length ? allocs.slice(0, 3).map(renderItem).join('') : emptyHtml;

        document.querySelectorAll('.update-alloc-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                const id = btn.dataset.id;
                const val = Number(document.getElementById(`allocQty-${id}`).value);
                try {
                    await request(`/api/allocations/${id}/progress`, {
                        method: 'PATCH',
                        body: JSON.stringify({ completedQuantity: val })
                    });
                    showToast('Production progress updated! Group Leader notified.', 'success');
                    await Promise.all([loadAllocations(), loadSummary()]);
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    }

    async function loadTasks() {
        const tasks = await request('/api/tasks/my');
        const wrap = document.getElementById('memberTasksList');
        if (!tasks.length) {
            wrap.innerHTML = '<div class="text-muted text-center py-4">No production tasks assigned yet.</div>';
            return;
        }
        wrap.innerHTML = tasks.map(t => `
            <div class="border rounded-3 p-3 mb-3 bg-white">
                <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
                    <div>
                        <h6 class="fw-bold mb-1">${escapeHtml(t.title)}</h6>
                        <p class="small text-muted mb-1">${escapeHtml(t.description || '')}</p>
                        <div class="small text-muted">Target: ${t.targetQuantity} • Due: ${formatDate(t.dueDate)}</div>
                    </div>
                    ${statusBadge(t.status)}
                </div>
                <div class="d-flex flex-wrap align-items-center gap-2 mt-2">
                    <input type="number" min="0" max="${t.targetQuantity}" value="${t.completedQuantity}"
                           class="form-control form-control-sm" id="taskQty-${t.id}" style="width:90px;">
                    <select class="form-select form-select-sm" id="taskStatus-${t.id}" style="width:155px;">
                        <option value="ASSIGNED" ${t.status === 'ASSIGNED' ? 'selected' : ''}>Assigned</option>
                        <option value="IN_PROGRESS" ${t.status === 'IN_PROGRESS' ? 'selected' : ''}>In Progress</option>
                        <option value="COMPLETED" ${t.status === 'COMPLETED' ? 'selected' : ''}>Completed</option>
                    </select>
                    <button class="btn btn-sc-primary btn-sm update-task-btn" data-id="${t.id}">Save Task</button>
                </div>
            </div>
        `).join('');

        wrap.querySelectorAll('.update-task-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                const id = btn.dataset.id;
                try {
                    await request(`/api/tasks/${id}/progress`, {
                        method: 'PATCH',
                        body: JSON.stringify({
                            completedQuantity: Number(document.getElementById(`taskQty-${id}`).value),
                            status: document.getElementById(`taskStatus-${id}`).value
                        })
                    });
                    showToast('Task updated!', 'success');
                    await Promise.all([loadTasks(), loadSummary()]);
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    }

    let categoriesCache = [];
    const prodModal = new bootstrap.Modal(document.getElementById('memberProductModal'));

    async function loadCategories() {
        categoriesCache = await request('/api/categories');
        document.getElementById('memProdCategory').innerHTML = categoriesCache
            .map(c => `<option value="${c.id}">${escapeHtml(c.name)}</option>`).join('');
    }

    async function loadProducts() {
        const grid = document.getElementById('memberProductsGrid');
        if (!isApproved) {
            grid.innerHTML = '<div class="col-12 text-muted">Available once membership is approved.</div>';
            return;
        }
        const products = await request('/api/products/my-group');
        if (!products.length) {
            grid.innerHTML = '<div class="col-12 text-muted py-4 text-center">No products in your group yet.</div>';
            return;
        }
        grid.innerHTML = products.map(p => {
            const isMine = p.createdById === user.id;
            return `
                <div class="col-md-6 col-lg-4">
                    <div class="sc-product-card">
                        <img src="${resolveImageUrl(p.imageUrl)}" class="sc-product-img" onerror="this.src='images/product-placeholder.svg'">
                        <div class="sc-product-body">
                            <div class="d-flex justify-content-between mb-1">
                                <span class="badge badge-sc-soft">${escapeHtml(p.categoryName)}</span>
                                <small class="text-muted">Stock: ${p.availableQuantity}</small>
                            </div>
                            <h6 class="fw-bold mb-1">${escapeHtml(p.name)}</h6>
                            <div class="small text-muted mb-2">Added by ${escapeHtml(p.createdByName)}</div>
                            <div class="d-flex justify-content-between align-items-center mt-auto pt-2 border-top">
                                <span class="sc-price">${formatCurrency(p.price)}</span>
                                ${isMine ? `
                                    <div class="d-flex gap-1">
                                        <button class="btn btn-sm btn-outline-success edit-mem-prod" data-id="${p.id}">Edit</button>
                                        <button class="btn btn-sm btn-outline-danger del-mem-prod" data-id="${p.id}">Delete</button>
                                    </div>
                                ` : '<span class="small text-muted">Group Product</span>'}
                            </div>
                        </div>
                    </div>
                </div>
            `;
        }).join('');

        grid.querySelectorAll('.edit-mem-prod').forEach(btn => {
            btn.addEventListener('click', () => {
                const prod = products.find(x => x.id === Number(btn.dataset.id));
                if (!prod) return;
                document.getElementById('memProdModalTitle').textContent = 'Edit My Product';
                document.getElementById('memProdId').value = prod.id;
                document.getElementById('memProdName').value = prod.name;
                document.getElementById('memProdCategory').value = prod.categoryId;
                document.getElementById('memProdPrice').value = prod.price;
                document.getElementById('memProdQty').value = prod.availableQuantity;
                document.getElementById('memProdDesc').value = prod.description;
                document.getElementById('memProdImageUrl').value = prod.imageUrl || '';
                document.getElementById('memProdAvailable').checked = !!prod.isAvailable;
                prodModal.show();
            });
        });

        grid.querySelectorAll('.del-mem-prod').forEach(btn => {
            btn.addEventListener('click', async () => {
                if (!confirm('Delete this product?')) return;
                try {
                    await request(`/api/products/${btn.dataset.id}`, { method: 'DELETE' });
                    showToast('Product deleted', 'info');
                    await loadProducts();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    }

    document.getElementById('memAddProductBtn').addEventListener('click', () => {
        document.getElementById('memProdModalTitle').textContent = 'Add Product';
        document.getElementById('memProductForm').reset();
        document.getElementById('memProdId').value = '';
        document.getElementById('memProdImageUrl').value = '';
    });

    document.getElementById('memProductForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            let imageUrl = document.getElementById('memProdImageUrl').value;
            const fileInput = document.getElementById('memProdImageFile');
            if (fileInput.files && fileInput.files[0]) {
                const fd = new FormData();
                fd.append('file', fileInput.files[0]);
                const up = await request('/api/products/upload-image', { method: 'POST', body: fd });
                imageUrl = up.imageUrl;
            }
            const prodId = document.getElementById('memProdId').value;
            const payload = {
                name: document.getElementById('memProdName').value.trim(),
                categoryId: Number(document.getElementById('memProdCategory').value),
                price: Number(document.getElementById('memProdPrice').value),
                availableQuantity: Number(document.getElementById('memProdQty').value),
                description: document.getElementById('memProdDesc').value.trim(),
                imageUrl,
                isAvailable: document.getElementById('memProdAvailable').checked
            };
            if (prodId) {
                await request(`/api/products/${prodId}`, { method: 'PUT', body: JSON.stringify(payload) });
                showToast('Product updated!', 'success');
            } else {
                await request('/api/products', { method: 'POST', body: JSON.stringify(payload) });
                showToast('Product added to marketplace!', 'success');
            }
            prodModal.hide();
            await loadProducts();
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    async function loadMaterials() {
        const allMats = await request('/api/materials');
        const listEl = document.getElementById('memAllMaterialsList');
        listEl.innerHTML = allMats.length ? allMats.map(m => {
            const canReq = isApproved && m.groupId !== user.groupId && m.listingType === 'SURPLUS' && m.status !== 'FULFILLED' && Number(m.quantity) > 0;
            return `
                <div class="border rounded-3 p-3 mb-2 bg-white">
                    <div class="d-flex justify-content-between align-items-start gap-2">
                        <div>
                            <strong>${escapeHtml(m.name)}</strong> (${m.quantity} ${escapeHtml(m.unit)})
                            <div class="small text-muted">${escapeHtml(m.groupName)} • ${escapeHtml(m.listingType)}</div>
                            <div class="small text-muted">${escapeHtml(m.description || '')}</div>
                        </div>
                        ${statusBadge(m.status)}
                    </div>
                    ${canReq ? `
                        <div class="d-flex gap-2 mt-2 align-items-center">
                            <input type="number" step="0.01" min="0.01" max="${m.quantity}" placeholder="Qty"
                                   class="form-control form-control-sm" id="reqQty-${m.id}" style="width:90px;">
                            <input type="text" placeholder="Note for provider SHG"
                                   class="form-control form-control-sm" id="reqNote-${m.id}">
                            <button class="btn btn-sc-outline btn-sm req-mat-btn" data-id="${m.id}">Request</button>
                        </div>
                    ` : ''}
                </div>
            `;
        }).join('') : '<div class="text-muted">No raw materials listed yet.</div>';

        listEl.querySelectorAll('.req-mat-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                const id = btn.dataset.id;
                const qty = Number(document.getElementById(`reqQty-${id}`).value);
                if (!qty || qty <= 0) {
                    showToast('Enter a valid quantity to request', 'warning');
                    return;
                }
                try {
                    await request('/api/materials/requests', {
                        method: 'POST',
                        body: JSON.stringify({
                            materialId: Number(id),
                            requestedQuantity: qty,
                            notes: document.getElementById(`reqNote-${id}`).value.trim()
                        })
                    });
                    showToast('Material request sent!', 'success');
                    await loadMaterials();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        if (isApproved) {
            const outgoing = await request('/api/materials/requests/outgoing');
            document.getElementById('memOutgoingRequestsList').innerHTML = outgoing.length ? outgoing.map(r => `
                <div class="border rounded-3 p-2 mb-2 d-flex justify-content-between align-items-center">
                    <div class="small">
                        <strong>${escapeHtml(r.materialName)}</strong> (${r.requestedQuantity} ${escapeHtml(r.unit)}) from ${escapeHtml(r.providerGroupName)}
                    </div>
                    ${statusBadge(r.status)}
                </div>
            `).join('') : '<div class="small text-muted">No outgoing material requests yet.</div>';
        }
    }

    document.getElementById('memAddMaterialForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await request('/api/materials', {
                method: 'POST',
                body: JSON.stringify({
                    name: document.getElementById('memMatName').value.trim(),
                    quantity: Number(document.getElementById('memMatQty').value),
                    unit: document.getElementById('memMatUnit').value.trim(),
                    listingType: document.getElementById('memMatType').value,
                    description: document.getElementById('memMatDesc').value.trim()
                })
            });
            showToast('Raw material posted!', 'success');
            e.target.reset();
            await loadMaterials();
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    async function loadGroupAndAnnouncements() {
        if (!isApproved) return;
        const [members, announcements] = await Promise.all([
            request('/api/groups/my/members'),
            request('/api/announcements')
        ]);

        document.getElementById('memGroupMembersList').innerHTML = members.length ? members.map(m => `
            <div class="border-bottom py-2 d-flex justify-content-between align-items-center">
                <div>
                    <strong>${escapeHtml(m.fullName)}</strong>
                    <div class="small text-muted">${escapeHtml(m.specialty || 'Member')} • Capacity: ${m.dailyCapacity}/day</div>
                </div>
                <span class="badge badge-sc-soft">${m.completedUnits} units done</span>
            </div>
        `).join('') : '<div class="text-muted">No members found.</div>';

        const annHtml = announcements.length ? announcements.map(a => `
            <div class="border rounded-3 p-3 mb-2 bg-white">
                <div class="d-flex justify-content-between">
                    <strong class="text-success">${escapeHtml(a.title)}</strong>
                    <small class="text-muted">${formatDate(a.createdAt)}</small>
                </div>
                <p class="small text-muted mb-0 mt-1">${escapeHtml(a.content)}</p>
            </div>
        `).join('') : '<div class="text-muted">No announcements yet.</div>';
        document.getElementById('memAnnouncementsList').innerHTML = annHtml;
        document.getElementById('overviewAnnouncements').innerHTML = annHtml;
    }

    async function loadNotifications() {
        const notifs = await request('/api/notifications');
        document.getElementById('memNotificationsList').innerHTML = notifs.length ? notifs.map(n => `
            <div class="p-3 border rounded-3 mb-2 ${n.isRead ? 'bg-light' : 'bg-white border-success'}">
                <div class="d-flex justify-content-between">
                    <strong>${escapeHtml(n.title)}</strong>
                    <small class="text-muted">${formatDateTime(n.createdAt)}</small>
                </div>
                <p class="small text-muted mb-1">${escapeHtml(n.message)}</p>
                ${!n.isRead ? `<button class="btn btn-link btn-sm p-0 text-success mark-mem-notif" data-id="${n.id}">Mark as read</button>` : ''}
            </div>
        `).join('') : '<div class="text-muted text-center py-3">No notifications.</div>';

        document.querySelectorAll('.mark-mem-notif').forEach(btn => {
            btn.addEventListener('click', async () => {
                await request(`/api/notifications/${btn.dataset.id}/read`, { method: 'PATCH' });
                await loadNotifications();
            });
        });
    }

    document.getElementById('memReadAllBtn').addEventListener('click', async () => {
        await request('/api/notifications/read-all', { method: 'PATCH' });
        await loadNotifications();
        showToast('All notifications marked read', 'success');
    });

    await Promise.all([
        loadSummary(),
        loadCategories(),
        loadAllocations(),
        loadTasks(),
        loadProducts(),
        loadMaterials(),
        loadGroupAndAnnouncements(),
        loadNotifications()
    ]);
});
