/**
 * 统一 API 客户端，自动附加 Bearer Token、匿名访客 ID（X-Visitor-Id），
 * 并在调用隐匿 AI 接口前自动获取一次性调用凭证（X-Oracle-Ticket）。
 */

const TOKEN_KEY = 'arcana_auth_token';
const USER_KEY = 'arcana_auth_user';
const VISITOR_KEY = 'arcana_visitor_id';
const DEVICE_KEY = 'arcana_device_id';

export function getDeviceId() {
  let did = localStorage.getItem(DEVICE_KEY);
  if (!did) {
    did = 'dev_' + (crypto.randomUUID ? crypto.randomUUID().replace(/-/g, '') : (Date.now().toString(36) + Math.random().toString(36).slice(2, 10)));
    localStorage.setItem(DEVICE_KEY, did);
  }
  return did;
}

export function getVisitorId() {
  let vid = localStorage.getItem(VISITOR_KEY);
  if (!vid) {
    vid = 'v_' + (crypto.randomUUID ? crypto.randomUUID().replace(/-/g, '') : (Date.now().toString(36) + Math.random().toString(36).slice(2, 10)));
    localStorage.setItem(VISITOR_KEY, vid);
  }
  return vid;
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function getStoredUser() {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveAuthSession(authResponse) {
  if (authResponse?.token) {
    localStorage.setItem(TOKEN_KEY, authResponse.token);
  }
  if (authResponse?.user) {
    localStorage.setItem(USER_KEY, JSON.stringify(authResponse.user));
  }
}

export function clearAuthSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

let onUnauthorizedHandler = null;
export function setUnauthorizedHandler(fn) {
  onUnauthorizedHandler = fn;
}

export async function apiRequest(path, options = {}) {
  const {
    method = 'GET',
    body = null,
    headers = {},
    auth = true
  } = options;

  const finalHeaders = {
    'X-Visitor-Id': getVisitorId(),
    'X-Device-Id': getDeviceId(),
    ...headers
  };
  if (body !== null && !finalHeaders['Content-Type']) {
    finalHeaders['Content-Type'] = 'application/json';
  }
  const token = getToken();
  if (auth && token) {
    finalHeaders['Authorization'] = `Bearer ${token}`;
  }

  const res = await fetch(path, {
    method,
    headers: finalHeaders,
    body: body !== null ? JSON.stringify(body) : undefined
  });

  const text = await res.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = text;
  }

  if (!res.ok) {
    if (res.status === 401 && token && typeof onUnauthorizedHandler === 'function') {
      clearAuthSession();
      onUnauthorizedHandler();
    }
    const msg = (data && typeof data === 'object' && (data.error || data.message))
      ? (data.error || data.message)
      : `请求失败 (HTTP ${res.status})`;
    const err = new Error(msg);
    err.status = res.status;
    err.data = data;
    throw err;
  }
  return data;
}

/**
 * 先获取单次凭证再调用隐匿 AI 占卜接口。
 */
export async function invokeOracle(payload) {
  const ticketRes = await apiRequest('/api/v1/arcana/oracle/ticket');
  return apiRequest('/api/v1/arcana/oracle/invoke', {
    method: 'POST',
    body: payload,
    headers: { 'X-Oracle-Ticket': ticketRes.ticket }
  });
}

/**
 * 先获取单次凭证再调用隐匿 AI 多轮追问接口。
 */
export async function continueOracle(payload) {
  const ticketRes = await apiRequest('/api/v1/arcana/oracle/ticket');
  return apiRequest('/api/v1/arcana/oracle/continue', {
    method: 'POST',
    body: payload,
    headers: { 'X-Oracle-Ticket': ticketRes.ticket }
  });
}
