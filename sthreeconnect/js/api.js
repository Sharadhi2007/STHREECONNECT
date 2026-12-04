(function () {
    const host = window.location.hostname || 'localhost';
    const API_BASE = (window.location.port === '8080')
        ? ''
        : `${window.location.protocol}//${host}:8080`;

    let cachedCsrfToken = null;

    function getCookie(name) {
        const prefix = name + '=';
        const parts = document.cookie ? document.cookie.split(';') : [];
        for (let part of parts) {
            part = part.trim();
            if (part.startsWith(prefix)) {
                return decodeURIComponent(part.substring(prefix.length));
            }
        }
        return null;
    }

    async function ensureCsrfToken(forceRefresh = false) {
        if (!forceRefresh) {
            const fromCookie = getCookie('XSRF-TOKEN');
            if (fromCookie) {
                cachedCsrfToken = fromCookie;
                return cachedCsrfToken;
            }
            if (cachedCsrfToken) return cachedCsrfToken;
        }
        const res = await fetch(`${API_BASE}/api/auth/csrf`, {
            method: 'GET',
            credentials: 'include'
        });
        if (res.ok) {
            const data = await res.json();
            cachedCsrfToken = data.token;
            return cachedCsrfToken;
        }
        return null;
    }

    async function request(path, options = {}, retriedCsrf = false) {
        const method = (options.method || 'GET').toUpperCase();
        const headers = new Headers(options.headers || {});
        const isFormData = options.body instanceof FormData;

        if (!isFormData && options.body !== undefined && !headers.has('Content-Type')) {
            headers.set('Content-Type', 'application/json');
        }

        if (method !== 'GET' && method !== 'HEAD' && method !== 'OPTIONS') {
            const token = await ensureCsrfToken(retriedCsrf);
            if (token) {
                headers.set('X-XSRF-TOKEN', token);
            }
        }

        const res = await fetch(`${API_BASE}${path}`, {
            ...options,
            method,
            headers,
            credentials: 'include'
        });

        if (res.status === 403 && !retriedCsrf && method !== 'GET') {
            cachedCsrfToken = null;
            return request(path, options, true);
        }

        const contentType = res.headers.get('content-type') || '';
        const isJson = contentType.includes('application/json');
        const payload = isJson ? await res.json() : await res.text();

        if (!res.ok) {
            const msg = (isJson && payload && payload.message) ? payload.message : `Request failed (${res.status})`;
            const err = new Error(msg);
            err.status = res.status;
            err.payload = payload;
            throw err;
        }
        return payload;
    }

    function resolveImageUrl(url) {
        if (!url) return 'images/product-placeholder.svg';
        if (url.startsWith('http://') || url.startsWith('https://')) return url;
        if (url.startsWith('/uploads/')) return `${API_BASE}${url}`;
        if (url.startsWith('/')) return url.substring(1);
        return url;
    }

    function formatCurrency(val) {
        const num = Number(val || 0);
        return '₹' + num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    }

    function formatDate(val) {
        if (!val) return '-';
        return new Date(val).toLocaleDateString('en-IN', { year: 'numeric', month: 'short', day: 'numeric' });
    }

    function formatDateTime(val) {
        if (!val) return '-';
        return new Date(val).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' });
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function statusBadge(status) {
        const s = String(status || '').toUpperCase();
        const map = {
            NEW_ORDER: 'bg-primary',
            CONFIRMED: 'bg-info text-dark',
            IN_PRODUCTION: 'bg-warning text-dark',
            READY_FOR_DELIVERY: 'bg-success',
            COMPLETED: 'bg-success',
            CANCELLED: 'bg-danger',
            ASSIGNED: 'bg-secondary',
            IN_PROGRESS: 'bg-warning text-dark',
            PENDING: 'bg-warning text-dark',
            APPROVED: 'bg-success',
            REJECTED: 'bg-danger',
            AVAILABLE: 'bg-success',
            REQUESTED: 'bg-info text-dark',
            FULFILLED: 'bg-dark'
        };
        const cls = map[s] || 'bg-secondary';
        const label = s.replace(/_/g, ' ');
        return `<span class="badge ${cls}">${escapeHtml(label)}</span>`;
    }

    function showToast(message, type = 'success') {
        let container = document.getElementById('scToastContainer');
        if (!container) {
            container = document.createElement('div');
            container.id = 'scToastContainer';
            container.className = 'sc-toast-container';
            document.body.appendChild(container);
        }
        const colors = {
            success: 'text-bg-success',
            error: 'text-bg-danger',
            warning: 'text-bg-warning',
            info: 'text-bg-dark'
        };
        const el = document.createElement('div');
        el.className = `toast align-items-center ${colors[type] || colors.info} border-0 show shadow`;
        el.setAttribute('role', 'alert');
        el.innerHTML = `
            <div class="d-flex">
                <div class="toast-body">${escapeHtml(message)}</div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" aria-label="Close"></button>
            </div>
        `;
        el.querySelector('.btn-close').addEventListener('click', () => el.remove());
        container.appendChild(el);
        setTimeout(() => el.remove(), 4500);
    }

    function getDashboardUrl(role) {
        if (role === 'GROUP_LEADER') return 'leader-dashboard.html';
        if (role === 'SHG_MEMBER') return 'member-dashboard.html';
        return 'customer-dashboard.html';
    }

    window.SthreeAPI = {
        API_BASE,
        request,
        ensureCsrfToken,
        resolveImageUrl,
        formatCurrency,
        formatDate,
        formatDateTime,
        escapeHtml,
        statusBadge,
        showToast,
        getDashboardUrl
    };
})();
