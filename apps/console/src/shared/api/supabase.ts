const env = (import.meta as any).env || {};
const SUPABASE_URL = env.VITE_SUPABASE_URL || env.SUPABASE_URL || '';
export const API_BASE = env.VITE_API_URL || (SUPABASE_URL ? `${SUPABASE_URL}/functions/v1/api` : '');

let authToken: string | null = null;

export function getAuthToken(): string | null {
  return authToken;
}

export function setAuthToken(token: string) {
  authToken = token;
}

export function clearAuthToken() {
  authToken = null;
}

async function requestApi(path: string, options: RequestInit = {}) {
  const token = getAuthToken();
  const isPublicRequest = [
    '/auth/login',
    '/auth/admin/login',
    '/auth/driver/login',
    '/auth/driver/register',
    '/auth/check-availability',
    '/app/version',
    '/releases/latest',
  ].some((publicPath) => path === publicPath || path.startsWith(`${publicPath}?`));
  if (!API_BASE) throw new Error('Fleet API URL is not configured.');
  if (!isPublicRequest && !token) throw new Error('Sign in before accessing fleet data.');

  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string>),
  };
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const url = `${API_BASE}${path.startsWith('/') ? path : '/' + path}`;
  const res = await fetch(url, { ...options, headers });
  if (!res.ok) {
    const body = await res.text();
    let message = res.statusText || `Request failed with status ${res.status}`;
    if (body) {
      try {
        const parsed = JSON.parse(body);
        message = parsed.message || parsed.error || message;
      } catch {
        message = body;
      }
    }
    if (res.status === 401) clearAuthToken();
    throw new Error(String(message));
  }
  if (res.status === 204) return null;
  const body = await res.text();
  return body ? JSON.parse(body) : null;
}

// 1. Admin Authentication API
export async function loginAdminApi(email: string, pass: string) {
  const data = await requestApi('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password: pass }),
  });
  if (!data?.accessToken || !data?.user) {
    throw new Error('Fleet API returned an incomplete authentication response.');
  }
  setAuthToken(data.accessToken);
  return data;
}

// 2. Live Shipments API
export async function fetchLiveShipments() {
  return requestApi('/shipments');
}

export async function createShipmentApi(payload: any) {
  return requestApi('/shipments', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export async function assignShipmentApi(shipmentId: string, driverId: string, vehiclePlate: string) {
  return requestApi(`/shipments/${encodeURIComponent(shipmentId)}/assign`, {
    method: 'POST',
    body: JSON.stringify({ driverId, vehiclePlate }),
  });
}

// 3. Live Drivers & Vehicles API
export async function fetchLiveDrivers() {
  return requestApi('/admin/drivers');
}

export async function fetchLiveVehicles() {
  return requestApi('/vehicles');
}

export async function fetchPendingApprovalsApi() {
  return requestApi('/admin/drivers/pending');
}

export async function approveDriverApi(driverId: string) {
  return requestApi(`/admin/drivers/${encodeURIComponent(driverId)}/approve`, { method: 'POST' });
}

export async function rejectDriverApi(driverId: string, reason: string) {
  return requestApi(`/admin/drivers/${encodeURIComponent(driverId)}/reject`, {
    method: 'POST',
    body: JSON.stringify({ reason }),
  });
}

// 4. Live Releases & APK Updates
export async function fetchLiveReleases() {
  return requestApi('/admin/releases');
}

export async function publishApkRelease(releasePayload: {
  flavor: string;
  version_code: number;
  version_name: string;
  min_supported_version_code: number;
  apk_url: string;
  sha256_checksum: string;
  file_size_bytes: number;
  release_notes_en: string;
  release_notes_ml: string;
  rollout_percentage: number;
}) {
  return requestApi('/admin/releases', {
    method: 'POST',
    body: JSON.stringify(releasePayload),
  });
}
