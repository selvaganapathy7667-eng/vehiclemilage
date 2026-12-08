/**
 * RideIQ Fetch & CSRF API Client
 */
window.RideIQApi = (() => {
  let cachedCsrfToken = null;
  let csrfHeaderName = 'X-XSRF-TOKEN';

  function readCookie(name) {
    const match = document.cookie.match(new RegExp('(?:^|; )' + name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '=([^;]*)'));
    return match ? decodeURIComponent(match[1]) : null;
  }

  async function ensureCsrf(forceRefresh = false) {
    const cookieToken = readCookie('XSRF-TOKEN');
    if (cookieToken && !forceRefresh) {
      cachedCsrfToken = cookieToken;
      return cachedCsrfToken;
    }
    const res = await fetch('/api/auth/csrf', { credentials: 'same-origin' });
    const body = await res.json().catch(() => ({}));
    if (body && body.data && body.data.token) {
      cachedCsrfToken = body.data.token;
      csrfHeaderName = body.data.headerName || 'X-XSRF-TOKEN';
    }
    return readCookie('XSRF-TOKEN') || cachedCsrfToken;
  }

  async function request(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = Object.assign({}, options.headers || {});
    const isMutating = !['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method);

    if (isMutating) {
      const token = await ensureCsrf();
      if (token) {
        headers[csrfHeaderName] = token;
      }
      if (!(options.body instanceof FormData) && !headers['Content-Type']) {
        headers['Content-Type'] = 'application/json';
      }
    }

    const res = await fetch(url, {
      method,
      headers,
      body: options.body,
      credentials: 'same-origin'
    });

    if (res.status === 401 && !options.allowUnauthorized) {
      if (!window.location.pathname.endsWith('/login.html') && !window.location.pathname.endsWith('/login') && !window.location.pathname.endsWith('/register.html')) {
        window.location.href = '/login.html';
      }
      throw new Error('Authentication required.');
    }

    const contentType = res.headers.get('content-type') || '';
    if (!contentType.includes('application/json')) {
      if (!res.ok) {
        throw new Error(`Request failed (${res.status}).`);
      }
      return res;
    }

    const payload = await res.json();
    if (!res.ok || payload.success === false) {
      throw new Error(payload.message || `Request failed (${res.status}).`);
    }
    return payload;
  }

  return {
    ensureCsrf,
    request,
    get: (url, opts) => request(url, Object.assign({}, opts, { method: 'GET' })),
    post: (url, data, opts) => request(url, Object.assign({}, opts, { method: 'POST', body: data instanceof FormData ? data : JSON.stringify(data || {}) })),
    put: (url, data, opts) => request(url, Object.assign({}, opts, { method: 'PUT', body: JSON.stringify(data || {}) })),
    del: (url, data, opts) => request(url, Object.assign({}, opts, { method: 'DELETE', body: data ? JSON.stringify(data) : undefined }))
  };
})();
