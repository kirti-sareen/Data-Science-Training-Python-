const BASE = '/api';

export function isDemoMode() {
  return localStorage.getItem('demoMode') === 'true';
}

export function setDemoMode(on) {
  localStorage.setItem('demoMode', on ? 'true' : 'false');
}

function headers() {
  return {
    'Content-Type': 'application/json',
    'X-Demo-Mode': isDemoMode() ? 'true' : 'false',
  };
}

async function request(path, options = {}) {
  const res = await fetch(BASE + path, { headers: headers(), ...options });
  if (res.status === 204) return null;
  if (!res.ok) {
    let message = res.statusText;
    try {
      const body = await res.json();
      message = body.message || Object.values(body).join(', ') || message;
    } catch {
      /* non-JSON error body */
    }
    throw new Error(message);
  }
  return res.json();
}

export const api = {
  get: (path) => request(path),
  post: (path, body) => request(path, { method: 'POST', body: JSON.stringify(body) }),
  put: (path, body) => request(path, { method: 'PUT', body: JSON.stringify(body) }),
  del: (path) => request(path, { method: 'DELETE' }),
};

/** Download a binary endpoint (e.g. .docx export) preserving the demo header. */
export async function downloadFile(path, filename) {
  const res = await fetch(BASE + path, { headers: { 'X-Demo-Mode': isDemoMode() ? 'true' : 'false' } });
  if (!res.ok) throw new Error('Download failed: ' + res.statusText);
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
