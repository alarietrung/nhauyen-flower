function getCookie(name) {
  const match = document.cookie
    .split('; ')
    .find((row) => row.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.split('=').slice(1).join('=')) : '';
}

async function ensureCsrfToken() {
  let token = getCookie('XSRF-TOKEN');
  if (token) {
    return { headerName: 'X-XSRF-TOKEN', token };
  }
  const res = await fetch('/api/auth/csrf', { credentials: 'same-origin' });
  if (res.ok) {
    const data = await res.json();
    const cookieToken = getCookie('XSRF-TOKEN');
    return {
      headerName: data.headerName || 'X-XSRF-TOKEN',
      token: cookieToken || data.token || '',
    };
  }
  return { headerName: 'X-XSRF-TOKEN', token: '' };
}

export async function apiRequest(url, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const headers = new Headers(options.headers || {});
  const isMutation = !['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method);

  if (isMutation) {
    const csrf = await ensureCsrfToken();
    if (csrf.token) {
      headers.set(csrf.headerName, csrf.token);
    }
  }

  let body = options.body;
  if (body && !(body instanceof FormData) && typeof body === 'object') {
    if (!headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }
    body = JSON.stringify(body);
  }

  const response = await fetch(url, {
    ...options,
    method,
    headers,
    body,
    credentials: 'same-origin',
  });

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!response.ok) {
    const err = new Error(data?.error || data?.message || `Yêu cầu thất bại (${response.status})`);
    err.status = response.status;
    err.data = data;
    throw err;
  }

  return data;
}
