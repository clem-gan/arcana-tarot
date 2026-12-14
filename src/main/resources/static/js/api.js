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

/**
 * 发起 SSE 流式 POST 请求并逐帧解析 event/data 事件。
 */
async function postSseStream(path, body, extraHeaders = {}, handlers = {}) {
  const { onMeta, onDelta, onDone, onError } = handlers;
  const headers = {
    'X-Visitor-Id': getVisitorId(),
    'X-Device-Id': getDeviceId(),
    'Content-Type': 'application/json',
    'Accept': 'text/event-stream',
    ...extraHeaders
  };
  const token = getToken();
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const res = await fetch(path, {
    method: 'POST',
    headers,
    body: JSON.stringify(body)
  });

  if (!res.ok) {
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }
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

  if (!res.body) {
    throw new Error('浏览器不支持流式响应读取');
  }

  const reader = res.body.getReader();
  const decoder = new TextDecoder('utf-8');
  let buffer = '';
  let donePayload = null;

  const dispatchFrame = (rawFrame) => {
    const lines = rawFrame.split('\n');
    let eventName = 'message';
    const dataLines = [];
    for (const line of lines) {
      if (!line || line.startsWith(':')) continue;
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim();
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).trimStart());
      }
    }
    if (!dataLines.length) return;
    const rawData = dataLines.join('\n');
    let payload = rawData;
    try { payload = JSON.parse(rawData); } catch {}

    if (eventName === 'meta' && typeof onMeta === 'function') {
      onMeta(payload);
    } else if (eventName === 'delta' && typeof onDelta === 'function') {
      onDelta(payload);
    } else if (eventName === 'done') {
      donePayload = payload;
      if (typeof onDone === 'function') onDone(payload);
    } else if (eventName === 'error') {
      const errMsg = (payload && typeof payload === 'object' && payload.error) ? payload.error : String(payload || '流式生成失败');
      if (typeof onError === 'function') onError(payload);
      throw new Error(errMsg);
    }
  };

  while (true) {
    const { done, value } = await reader.read();
    if (value) {
      buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n');
    }
    let sepIdx;
    while ((sepIdx = buffer.indexOf('\n\n')) !== -1) {
      const frame = buffer.slice(0, sepIdx);
      buffer = buffer.slice(sepIdx + 2);
      if (frame.trim()) dispatchFrame(frame);
    }
    if (done) {
      buffer += decoder.decode().replace(/\r\n/g, '\n');
      if (buffer.trim()) dispatchFrame(buffer);
      break;
    }
  }
  return donePayload;
}

/**
 * 先获取单次凭证再流式调用隐匿 AI 占卜接口（SSE）。
 */
export async function invokeOracleStream(payload, handlers = {}) {
  const ticketRes = await apiRequest('/api/v1/arcana/oracle/ticket');
  return postSseStream(
    '/api/v1/arcana/oracle/invoke/stream',
    payload,
    { 'X-Oracle-Ticket': ticketRes.ticket },
    handlers
  );
}

/**
 * 先获取单次凭证再流式调用隐匿 AI 多轮追问接口（SSE）。
 */
export async function continueOracleStream(payload, handlers = {}) {
  const ticketRes = await apiRequest('/api/v1/arcana/oracle/ticket');
  return postSseStream(
    '/api/v1/arcana/oracle/continue/stream',
    payload,
    { 'X-Oracle-Ticket': ticketRes.ticket },
    handlers
  );
}
