(function () {
    const { request, showToast, getDashboardUrl, escapeHtml } = window.SthreeAPI;

    let currentUser = null;

    async function fetchCurrentUser() {
        try {
            currentUser = await request('/api/auth/me');
            return currentUser;
        } catch (err) {
            currentUser = null;
            return null;
        }
    }

    async function requireRole(allowedRoles) {
        const user = await fetchCurrentUser();
        if (!user) {
            window.location.href = `login.html?next=${encodeURIComponent(window.location.pathname.split('/').pop())}`;
            return null;
        }
        if (allowedRoles && !allowedRoles.includes(user.role)) {
            showToast('You are not authorized for this dashboard. Redirecting to yours.', 'warning');
            setTimeout(() => {
                window.location.href = getDashboardUrl(user.role);
            }, 900);
            return null;
        }
        return user;
    }

    async function logout() {
        try {
            await request('/api/auth/logout', { method: 'POST' });
        } catch (e) {
            // ignore
        }
        window.location.href = 'login.html';
    }

    async function renderNavbar(activeKey = '') {
        const mount = document.getElementById('navbarMount');
        if (!mount) return;

        const user = await fetchCurrentUser();
        let cartCount = 0;
        if (user && user.role === 'CUSTOMER') {
            try {
                const cart = await request('/api/cart');
                cartCount = cart.totalItems || 0;
            } catch (e) {
                cartCount = 0;
            }
        }

        const isHome = activeKey === 'home';
        const authHtml = user
            ? `
                <div class="d-flex align-items-center gap-2 flex-wrap">
                    ${user.role === 'CUSTOMER' ? `
                        <a href="cart.html" class="btn btn-sc-outline btn-sm position-relative">
                            <i class="bi bi-bag"></i> Cart
                            <span id="navCartBadge" class="badge bg-warning text-dark ms-1">${cartCount}</span>
                        </a>
                    ` : ''}
                    <a href="${getDashboardUrl(user.role)}" class="btn btn-sc-primary btn-sm">
                        <i class="bi bi-speedometer2 me-1"></i> Dashboard
                    </a>
                    <button id="navLogoutBtn" class="btn btn-outline-secondary btn-sm">
                        <i class="bi bi-box-arrow-right"></i> Logout
                    </button>
                </div>
            `
            : `
                <div class="d-flex align-items-center gap-2">
                    <a href="login.html" class="btn btn-sc-outline btn-sm">Login</a>
                    <a href="register.html" class="btn btn-sc-primary btn-sm">Register</a>
                </div>
            `;

        mount.innerHTML = `
            <nav class="navbar navbar-expand-lg sc-navbar sticky-top">
                <div class="container">
                    <a class="sc-brand" href="index.html">
                        <span class="sc-brand-mark">S</span>
                        <span>
                            <span class="sc-brand-text">SthreeConnect</span>
                            <span class="sc-tagline-mini">Together We Grow. Together We Succeed.</span>
                        </span>
                    </a>
                    <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#scNavMenu" aria-label="Toggle navigation">
                        <span class="navbar-toggler-icon"></span>
                    </button>
                    <div class="collapse navbar-collapse" id="scNavMenu">
                        <ul class="navbar-nav mx-auto mb-2 mb-lg-0 gap-lg-1">
                            <li class="nav-item"><a class="nav-link ${activeKey === 'home' ? 'active' : ''}" href="index.html">Home</a></li>
                            <li class="nav-item"><a class="nav-link" href="${isHome ? '#about' : 'index.html#about'}">About</a></li>
                            <li class="nav-item"><a class="nav-link" href="${isHome ? '#features' : 'index.html#features'}">Features</a></li>
                            <li class="nav-item"><a class="nav-link ${activeKey === 'marketplace' ? 'active' : ''}" href="marketplace.html">Marketplace</a></li>
                            <li class="nav-item"><a class="nav-link" href="${isHome ? '#contact' : 'index.html#contact'}">Contact</a></li>
                        </ul>
                        ${authHtml}
                    </div>
                </div>
            </nav>
        `;

        const logoutBtn = document.getElementById('navLogoutBtn');
        if (logoutBtn) {
            logoutBtn.addEventListener('click', logout);
        }
    }

    function renderFooter() {
        const mount = document.getElementById('footerMount');
        if (!mount) return;
        mount.innerHTML = `
            <footer class="sc-footer" id="contact">
                <div class="container">
                    <div class="row g-4">
                        <div class="col-md-5">
                            <h4 class="fw-bold text-white mb-2">SthreeConnect</h4>
                            <p class="mb-2 text-warning fw-semibold">Together We Grow. Together We Succeed.</p>
                            <p class="small mb-0 opacity-75">
                                A collaborative digital platform connecting Women Self-Help Groups to share resources,
                                coordinate production, fulfill bulk orders together, and track fair earnings.
                            </p>
                        </div>
                        <div class="col-md-3">
                            <h6 class="fw-bold text-white mb-2">Quick Links</h6>
                            <ul class="list-unstyled small mb-0 d-grid gap-1">
                                <li><a href="index.html">Home</a></li>
                                <li><a href="marketplace.html">Marketplace</a></li>
                                <li><a href="register.html">Join an SHG</a></li>
                                <li><a href="login.html">Portal Login</a></li>
                            </ul>
                        </div>
                        <div class="col-md-4">
                            <h6 class="fw-bold text-white mb-2">Contact & Support</h6>
                            <p class="small mb-1"><i class="bi bi-envelope me-2"></i>support@sthreeconnect.demo</p>
                            <p class="small mb-1"><i class="bi bi-telephone me-2"></i>+91 80 4123 7890</p>
                            <p class="small mb-0"><i class="bi bi-geo-alt me-2"></i>Women Entrepreneurship Innovation Cell, Bengaluru</p>
                        </div>
                    </div>
                    <hr class="border-light opacity-25 my-4">
                    <div class="d-flex flex-wrap justify-content-between align-items-center small opacity-75">
                        <span>© 2026 SthreeConnect. All Rights Reserved.</span>
                        <span>Empowering Women Self-Help Groups Through Digital Collaboration</span>
                    </div>
                </div>
            </footer>
        `;
    }

    window.SthreeAuth = {
        fetchCurrentUser,
        requireRole,
        logout,
        renderNavbar,
        renderFooter,
        getCurrentUser: () => currentUser
    };
})();
