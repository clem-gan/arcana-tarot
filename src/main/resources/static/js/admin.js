import { apiRequest, clearAuthSession, getStoredUser, getToken, saveAuthSession } from '/js/api.js';
import { renderTarotCardElement } from '/js/tarot-card-art.js';

const state = {
  user: getStoredUser(),
  activeSec: 'dashboard',
  sessionsPage: 1,
  logsPage: 1,
  aiPage: 1,
  blacklistPage: 1,
  crawlerPage: 1,
  usersPage: 1
};

function esc(raw) {
  return String(raw ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function fmtTime(val) {
  return val ? String(val).replace('T', ' ').slice(0, 19) : '-';
}

function toast(msg, isErr = false) {
  const stack = document.getElementById('adminToastStack');
  const el = document.createElement('div');
  el.className = `admin-toast ${isErr ? 'is-err' : ''}`;
  el.textContent = msg;
  stack.appendChild(el);
  setTimeout(() => el.remove(), 3500);
}

function setLoggedOutView() {
  document.getElementById('adminLoginGate').style.display = 'grid';
  document.getElementById('adminShell').style.display = 'none';
}

function setLoggedInView() {
  document.getElementById('adminLoginGate').style.display = 'none';
  document.getElementById('adminShell').style.display = 'flex';
  document.getElementById('adminOperatorInfo').textContent =
    `${state.user.nickname || state.user.username} · ${state.user.role}`;
}

async function ensureAdminSession() {
  if (!getToken()) {
    setLoggedOutView();
    return false;
  }
  try {
    const me = await apiRequest('/api/auth/me');
    if (me.role !== 'ADMIN') {
      clearAuthSession();
      setLoggedOutView();
      toast('当前账号无管理员权限，请使用管理员账号登录', true);
      return false;
    }
    state.user = me;
    saveAuthSession({ user: me });
    setLoggedInView();
    return true;
  } catch {
    clearAuthSession();
    setLoggedOutView();
    return false;
  }
}

function switchSection(sec) {
  state.activeSec = sec;
  const titles = {
    dashboard: '仪表盘 · 网站运营与 AI 防护总览',
    sessions: '占卜问答记录 · 用户提问与 AI 回答审计',
    analytics: '网站访问统计 · 实时访客流水与性能监控',
    'ai-guard': 'AI 防护与 Token · 频控拦截与消耗监控',
    'anti-crawler': '爬虫与黑名单 · 异常扫描拦截及 IP/设备封禁',
    knowledge: 'RAG 知识库 · 文档统计与向量索引维护',
    users: '用户与权限 · 账号状态与角色管理'
  };
  document.getElementById('topbarTitle').textContent = titles[sec] || '控制台';
  document.querySelectorAll('.side-btn').forEach((b) => {
    b.classList.toggle('is-active', b.dataset.sec === sec);
  });
  document.querySelectorAll('.admin-section').forEach((s) => {
    s.classList.toggle('is-active', s.id === `sec-${sec}`);
  });
  loadSection(sec);
}

async function loadSection(sec) {
  if (sec === 'dashboard') await loadDashboard();
  else if (sec === 'sessions') await loadSessions();
  else if (sec === 'analytics') await loadAccessLogs();
  else if (sec === 'ai-guard') await loadAiUsageLogs();
  else if (sec === 'anti-crawler') await loadSecuritySection();
  else if (sec === 'knowledge') await loadKnowledgeSection();
  else if (sec === 'users') await loadUsers();
}

function buildTrendSvg(points) {
  if (!points?.length) return '<div style="color:var(--halo-muted);">暂无趋势数据</div>';
  const w = 620;
  const h = 210;
  const padL = 36;
  const padR = 16;
  const padT = 18;
  const padB = 28;
  const innerW = w - padL - padR;
  const innerH = h - padT - padB;
  const maxVal = Math.max(1, ...points.flatMap((p) => [p.pv, p.uv, p.readings]));
  const stepX = points.length > 1 ? innerW / (points.length - 1) : innerW;

  const polyline = (key, color) => {
    const coords = points.map((pt, i) => {
      const x = padL + i * stepX;
      const y = padT + innerH - (pt[key] / maxVal) * innerH;
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    }).join(' ');
    return `<polyline fill="none" stroke="${color}" stroke-width="2.2" points="${coords}"/>`;
  };

  const dots = (key, color) => points.map((pt, i) => {
    const x = padL + i * stepX;
    const y = padT + innerH - (pt[key] / maxVal) * innerH;
    return `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="3.2" fill="${color}"><title>${pt.date} ${key}=${pt[key]}</title></circle>`;
  }).join('');

  const labels = points.map((pt, i) => {
    if (points.length > 10 && i % 2 === 1 && i !== points.length - 1) return '';
    const x = padL + i * stepX;
    return `<text x="${x.toFixed(1)}" y="${h - 6}" text-anchor="middle" font-size="10" fill="#64748b">${pt.date.slice(5)}</text>`;
  }).join('');

  return `
    <div style="display:flex;gap:14px;font-size:12px;margin-bottom:6px;color:var(--halo-muted);">
      <span><span style="color:#2563eb;">●</span> 访问 PV</span>
      <span><span style="color:#10b981;">●</span> 独立 UV</span>
      <span><span style="color:#f59e0b;">●</span> 占卜次数</span>
    </div>
    <svg viewBox="0 0 ${w} ${h}" style="width:100%;height:auto;display:block;">
      <line x1="${padL}" y1="${padT}" x2="${padL}" y2="${h - padB}" stroke="#e4e7ec"/>
      <line x1="${padL}" y1="${h - padB}" x2="${w - padR}" y2="${h - padB}" stroke="#e4e7ec"/>
      <text x="${padL - 6}" y="${padT + 8}" text-anchor="end" font-size="10" fill="#94a3b8">${maxVal}</text>
      <text x="${padL - 6}" y="${h - padB}" text-anchor="end" font-size="10" fill="#94a3b8">0</text>
      ${polyline('pv', '#2563eb')}
      ${polyline('uv', '#10b981')}
      ${polyline('readings', '#f59e0b')}
      ${dots('pv', '#2563eb')}
      ${dots('uv', '#10b981')}
      ${dots('readings', '#f59e0b')}
      ${labels}
    </svg>`;
}

async function loadDashboard() {
  const days = document.getElementById('trendDaysSelect').value;
  try {
    const [overview, recentSessions] = await Promise.all([
      apiRequest(`/api/admin/analytics/overview?days=${days}`),
      apiRequest('/api/admin/sessions?page=1&size=6')
    ]);

    document.getElementById('dashboardKpis').innerHTML = `
      <div class="halo-card"><div class="kpi-label">今日访问 PV / UV</div><div class="kpi-value">${overview.todayPv} / ${overview.todayUv}</div><div class="kpi-sub">累计 ${overview.totalPv} PV · ${overview.totalUv} UV</div></div>
      <div class="halo-card"><div class="kpi-label">占卜会话 / 对话总数</div><div class="kpi-value">${overview.totalSessions} / ${overview.totalMessages}</div><div class="kpi-sub">注册用户 ${overview.totalUsers} 人</div></div>
      <div class="halo-card"><div class="kpi-label">今日 AI 调用 / Token</div><div class="kpi-value">${overview.todayAiCalls} 次</div><div class="kpi-sub">今日消耗 ${overview.todayAiTokens} tokens</div></div>
      <div class="halo-card"><div class="kpi-label">AI 安全拦截累计</div><div class="kpi-value" style="color:${overview.blockedAiCalls > 0 ? 'var(--halo-danger)' : 'var(--halo-ok)'};">${overview.blockedAiCalls}</div><div class="kpi-sub">已开启隐匿路由与频控告警</div></div>
    `;

    document.getElementById('trendChartBox').innerHTML = buildTrendSvg(overview.dailyTrends);

    const maxSpread = Math.max(1, ...(overview.spreadStats || []).map((s) => s.count));
    const spreadBars = (overview.spreadStats || []).slice(0, 5).map((s) => `
      <div class="bar-row">
        <span style="width:110px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${esc(s.spreadName)}</span>
        <div class="bar-track"><div class="bar-fill" style="width:${(s.count / maxSpread * 100).toFixed(0)}%;"></div></div>
        <span style="width:32px;text-align:right;font-weight:600;">${s.count}</span>
      </div>
    `).join('') || '<div style="color:var(--halo-muted);font-size:12.5px;">暂无牌阵统计</div>';

    const pathList = (overview.topPaths || []).slice(0, 5).map((p) => `
      <div style="display:flex;justify-content:space-between;font-size:12.5px;padding:4px 0;border-bottom:1px dashed #eef2f6;">
        <code style="color:#334155;">${esc(p.path)}</code>
        <strong>${p.count}</strong>
      </div>
    `).join('');

    document.getElementById('spreadAndPathsBox').innerHTML = `
      <div style="margin-bottom:14px;">${spreadBars}</div>
      <div style="font-size:12px;font-weight:600;color:var(--halo-muted);margin-bottom:6px;">热门访问接口</div>
      ${pathList}
    `;

    renderSessionsTable(document.getElementById('recentSessionsTable'), recentSessions.records || []);
  } catch (err) {
    toast('加载仪表盘失败：' + err.message, true);
  }
}

function renderSessionsTable(container, rows) {
  if (!rows.length) {
    container.innerHTML = '<div style="color:var(--halo-muted);padding:18px;">暂无占卜问答记录</div>';
    return;
  }
  container.innerHTML = `
    <table class="halo-table">
      <thead>
        <tr>
          <th>用户</th>
          <th>提问内容</th>
          <th>牌阵</th>
          <th>AI 回答摘要</th>
          <th>时间</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        ${rows.map((r) => `
          <tr>
            <td><span class="halo-badge ${r.userId ? 'is-blue' : ''}">${esc(r.username || '游客')}</span></td>
            <td style="max-width:240px;">${esc(r.question)}</td>
            <td><span class="halo-badge">${esc(r.spreadName || r.spreadCode || '-')}</span></td>
            <td style="max-width:280px;color:var(--halo-muted);">${esc((r.summary || '').slice(0, 70))}${(r.summary || '').length > 70 ? '...' : ''}</td>
            <td style="white-space:nowrap;color:var(--halo-muted);">${fmtTime(r.createdAt)}</td>
            <td style="white-space:nowrap;">
              <button class="halo-btn halo-btn-sm" data-open-sid="${esc(r.sessionId)}">查看问答</button>
              <button class="halo-btn halo-btn-sm halo-btn-danger" data-del-sid="${esc(r.sessionId)}">删除</button>
            </td>
          </tr>
        `).join('')}
      </tbody>
    </table>`;

  container.querySelectorAll('[data-open-sid]').forEach((btn) => {
    btn.addEventListener('click', () => openSessionDrawer(btn.dataset.openSid));
  });
  container.querySelectorAll('[data-del-sid]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      if (!confirm('确认删除该占卜记录？')) return;
      try {
        await apiRequest(`/api/admin/sessions/${encodeURIComponent(btn.dataset.delSid)}`, { method: 'DELETE' });
        toast('已删除会话记录');
        loadSection(state.activeSec);
      } catch (err) {
        toast('删除会话失败：' + err.message, true);
      }
    });
  });
}

async function loadSessions() {
  const kw = document.getElementById('sessionKeywordInput').value.trim();
  const uid = document.getElementById('sessionUserIdInput').value.trim();
  const params = new URLSearchParams({ page: String(state.sessionsPage), size: '12' });
  if (kw) params.set('keyword', kw);
  if (uid) params.set('userId', uid);

  const page = await apiRequest(`/api/admin/sessions?${params.toString()}`);
  renderSessionsTable(document.getElementById('sessionsTableBox'), page.records || []);
  renderPager(document.getElementById('sessionsPager'), page, (p) => {
    state.sessionsPage = p;
    loadSessions();
  });
}

async function openSessionDrawer(sessionId) {
  try {
    const detail = await apiRequest(`/api/admin/sessions/${encodeURIComponent(sessionId)}`);
    document.getElementById('drawerTitle').textContent = `问答档案 · ${detail.spreadName || ''} (${sessionId.slice(0, 8)})`;
    const box = document.getElementById('adminDrawerContent');
    box.innerHTML = `
      <div style="margin-bottom:14px;">
        <div style="font-size:12px;color:var(--halo-muted);">提问时间：${fmtTime(detail.createdAt)}</div>
        <h3 style="margin:6px 0 12px;">问题：${esc(detail.question)}</h3>
      </div>
      <div id="drawerCardsRow" style="display:flex;flex-wrap:wrap;gap:10px;margin-bottom:18px;"></div>
      <div id="drawerMsgsCol"></div>
    `;

    const cardsRow = document.getElementById('drawerCardsRow');
    (detail.cards || []).forEach((c) => {
      cardsRow.appendChild(renderTarotCardElement(c, {
        size: 'sm',
        flipped: true,
        interactive: false,
        showPosition: true
      }));
    });

    const msgsCol = document.getElementById('drawerMsgsCol');
    (detail.messages || []).forEach((m, idx) => {
      const card = document.createElement('div');
      card.className = `qa-card ${m.role === 'ASSISTANT' ? 'is-ai' : ''}`;
      if (m.role === 'USER' && idx === 0 && m.content.includes('【参考牌面深度解析知识库】')) {
        card.innerHTML = `
          <div class="qa-meta">用户第 ${m.roundNo} 轮提问 · ${fmtTime(m.createdAt)}</div>
          <div class="qa-text">${esc(detail.question)}</div>
          <details style="margin-top:8px;font-size:12px;color:var(--halo-muted);">
            <summary style="cursor:pointer;">展开系统 RAG 注入上下文</summary>
            <pre style="white-space:pre-wrap;margin-top:6px;">${esc(m.content)}</pre>
          </details>
        `;
      } else {
        card.innerHTML = `
          <div class="qa-meta">${m.role === 'USER' ? '用户第 ' + m.roundNo + ' 轮追问' : 'AI 第 ' + m.roundNo + ' 轮回答'} · ${fmtTime(m.createdAt)}</div>
          <div class="qa-text">${esc(m.content)}</div>
        `;
      }
      msgsCol.appendChild(card);
    });

    document.getElementById('sessionDrawerMask').classList.add('is-open');
  } catch (err) {
    toast('加载会话详情失败：' + err.message, true);
  }
}

async function loadAccessLogs() {
  const pathKw = document.getElementById('accessPathInput').value.trim();
  const params = new URLSearchParams({ page: String(state.logsPage), size: '15' });
  if (pathKw) params.set('path', pathKw);
  const page = await apiRequest(`/api/admin/analytics/logs?${params.toString()}`);

  const box = document.getElementById('accessLogsTableBox');
  box.innerHTML = `
    <table class="halo-table">
      <thead>
        <tr>
          <th>时间</th>
          <th>方法 / 路径</th>
          <th>状态码</th>
          <th>用户</th>
          <th>来源 IP / 设备</th>
          <th>耗时</th>
          <th>User-Agent</th>
          <th>快速封禁</th>
        </tr>
      </thead>
      <tbody>
        ${(page.records || []).map((l) => `
          <tr>
            <td style="white-space:nowrap;color:var(--halo-muted);">${fmtTime(l.createdAt)}</td>
            <td><span class="halo-badge">${esc(l.method)}</span> <code>${esc(l.path)}</code></td>
            <td><span class="halo-badge ${l.statusCode < 400 ? 'is-ok' : 'is-danger'}">${l.statusCode}</span></td>
            <td>${esc(l.username)}</td>
            <td>
              <code>${esc(l.ipAddress || '-')}</code>
              <div style="font-size:11px;color:var(--halo-muted);" title="${esc(l.visitorId || '')}">${esc((l.visitorId || '').slice(0, 16))}</div>
            </td>
            <td>${l.durationMs} ms</td>
            <td style="max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;color:var(--halo-muted);" title="${esc(l.userAgent || '')}">${esc(l.userAgent || '-')}</td>
            <td style="white-space:nowrap;">
              ${l.ipAddress ? `<button class="halo-btn halo-btn-sm halo-btn-danger" data-quick-ban-type="IP" data-quick-ban-val="${esc(l.ipAddress)}" data-quick-ban-reason="访问流水异常来源封禁">拉黑 IP</button>` : ''}
              ${l.visitorId ? `<button class="halo-btn halo-btn-sm" data-quick-ban-type="DEVICE" data-quick-ban-val="${esc(l.visitorId)}" data-quick-ban-reason="访问流水异常设备封禁">拉黑设备</button>` : ''}
            </td>
          </tr>
        `).join('')}
      </tbody>
    </table>`;
  bindQuickBanButtons(box);
  renderPager(document.getElementById('accessLogsPager'), page, (p) => {
    state.logsPage = p;
    loadAccessLogs();
  });
}

async function loadAiUsageLogs() {
  const blockedOnly = document.getElementById('aiBlockedOnlyChk').checked;
  const params = new URLSearchParams({ page: String(state.aiPage), size: '15' });
  if (blockedOnly) params.set('blockedOnly', 'true');
  const page = await apiRequest(`/api/admin/analytics/ai-usage?${params.toString()}`);

  const box = document.getElementById('aiUsageTableBox');
  box.innerHTML = `
    <table class="halo-table">
      <thead>
        <tr>
          <th>时间</th>
          <th>用户</th>
          <th>来源 IP</th>
          <th>调用接口</th>
          <th>输入/输出/总 Token</th>
          <th>耗时</th>
          <th>状态 / 拦截原因</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        ${(page.records || []).map((a) => `
          <tr>
            <td style="white-space:nowrap;color:var(--halo-muted);">${fmtTime(a.createdAt)}</td>
            <td>${esc(a.username || '-')}</td>
            <td><code>${esc(a.ipAddress || '-')}</code></td>
            <td><code>${esc(a.endpoint)}</code></td>
            <td>${a.promptTokens} / ${a.completionTokens} / <strong>${a.totalTokens}</strong></td>
            <td>${a.durationMs} ms</td>
            <td>${a.blocked
              ? `<span class="halo-badge is-danger">已拦截：${esc(a.blockReason || '')}</span>`
              : '<span class="halo-badge is-ok">正常放行</span>'}</td>
            <td style="white-space:nowrap;">
              ${a.ipAddress ? `<button class="halo-btn halo-btn-sm halo-btn-danger" data-quick-ban-type="IP" data-quick-ban-val="${esc(a.ipAddress)}" data-quick-ban-reason="AI 接口异常刷量封禁">拉黑 IP</button>` : '-'}
            </td>
          </tr>
        `).join('')}
      </tbody>
    </table>`;
  bindQuickBanButtons(box);
  renderPager(document.getElementById('aiUsagePager'), page, (p) => {
    state.aiPage = p;
    loadAiUsageLogs();
  });
}

async function quickBanTarget(targetType, targetValue, defaultReason) {
  if (!confirm(`确认将 ${targetType}「${targetValue}」加入黑名单（默认永久封禁，可在黑名单面板解除）？`)) return;
  try {
    await apiRequest('/api/admin/security/blacklist', {
      method: 'POST',
      body: {
        targetType,
        targetValue,
        reason: defaultReason || '管理员快速拉黑',
        durationMinutes: 0
      }
    });
    toast(`已加入黑名单：${targetValue}`);
    if (state.activeSec === 'anti-crawler') {
      await loadSecuritySection();
    }
  } catch (err) {
    toast('加入黑名单失败：' + err.message, true);
  }
}

function bindQuickBanButtons(container) {
  container.querySelectorAll('[data-quick-ban-val]').forEach((btn) => {
    btn.addEventListener('click', () => {
      quickBanTarget(btn.dataset.quickBanType, btn.dataset.quickBanVal, btn.dataset.quickBanReason);
    });
  });
}

async function loadSecuritySection() {
  try {
    const typeFilter = document.getElementById('blacklistTypeFilter').value;
    const blKw = document.getElementById('blacklistKeywordInput').value.trim();
    const blParams = new URLSearchParams({ page: String(state.blacklistPage), size: '10' });
    if (typeFilter) blParams.set('targetType', typeFilter);
    if (blKw) blParams.set('keyword', blKw);

    const actionFilter = document.getElementById('crawlerActionFilter').value;
    const crKw = document.getElementById('crawlerKeywordInput').value.trim();
    const crParams = new URLSearchParams({ page: String(state.crawlerPage), size: '12' });
    if (actionFilter) crParams.set('action', actionFilter);
    if (crKw) crParams.set('keyword', crKw);

    const [summary, blacklistPage, crawlerPage] = await Promise.all([
      apiRequest('/api/admin/security/summary'),
      apiRequest(`/api/admin/security/blacklist?${blParams.toString()}`),
      apiRequest(`/api/admin/security/crawlers?${crParams.toString()}`)
    ]);

    document.getElementById('securitySummaryKpis').innerHTML = `
      <div class="halo-card"><div class="kpi-label">生效中 IP 黑名单</div><div class="kpi-value">${summary.activeIpBans}</div><div class="kpi-sub">管理员与自动封禁合计</div></div>
      <div class="halo-card"><div class="kpi-label">生效中设备黑名单</div><div class="kpi-value">${summary.activeDeviceBans}</div><div class="kpi-sub">支持 Device / Visitor / 指纹</div></div>
      <div class="halo-card"><div class="kpi-label">今日爬虫与黑名单拦截</div><div class="kpi-value" style="color:${summary.todayCrawlerBlocks > 0 ? 'var(--halo-danger)' : 'var(--halo-ok)'};">${summary.todayCrawlerBlocks}</div><div class="kpi-sub">命中后直接返回 403</div></div>
      <div class="halo-card"><div class="kpi-label">累计自动封禁触发</div><div class="kpi-value">${summary.totalAutoBans}</div><div class="kpi-sub">10 分钟违规达阈值自动封禁</div></div>
    `;

    const blBox = document.getElementById('blacklistTableBox');
    blBox.innerHTML = (blacklistPage.records || []).length ? `
      <table class="halo-table">
        <thead>
          <tr>
            <th>类型</th>
            <th>封禁目标</th>
            <th>来源</th>
            <th>封禁原因</th>
            <th>命中次数</th>
            <th>到期时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          ${(blacklistPage.records || []).map((b) => `
            <tr>
              <td><span class="halo-badge ${b.targetType === 'IP' ? 'is-danger' : 'is-warn'}">${esc(b.targetType)}</span></td>
              <td><code>${esc(b.targetValue)}</code></td>
              <td><span class="halo-badge">${esc(b.source)}</span></td>
              <td style="max-width:240px;">${esc(b.reason || '-')}</td>
              <td>${b.hitCount}</td>
              <td style="white-space:nowrap;color:var(--halo-muted);">${b.expiresAt ? fmtTime(b.expiresAt) : '永久'}</td>
              <td><button class="halo-btn halo-btn-sm" data-remove-ban="${b.id}">解除拉黑</button></td>
            </tr>
          `).join('')}
        </tbody>
      </table>` : '<div style="color:var(--halo-muted);padding:16px;">当前暂无黑名单记录</div>';

    blBox.querySelectorAll('[data-remove-ban]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        try {
          await apiRequest(`/api/admin/security/blacklist/${btn.dataset.removeBan}`, { method: 'DELETE' });
          toast('已解除该黑名单封禁');
          loadSecuritySection();
        } catch (err) {
          toast('解除失败：' + err.message, true);
        }
      });
    });
    renderPager(document.getElementById('blacklistPager'), blacklistPage, (p) => {
      state.blacklistPage = p;
      loadSecuritySection();
    });

    const crBox = document.getElementById('crawlerLogsTableBox');
    crBox.innerHTML = (crawlerPage.records || []).length ? `
      <table class="halo-table">
        <thead>
          <tr>
            <th>时间</th>
            <th>来源 IP / 设备</th>
            <th>请求接口</th>
            <th>动作 / 风险分</th>
            <th>拦截原因 / User-Agent</th>
            <th>快速拉黑</th>
          </tr>
        </thead>
        <tbody>
          ${(crawlerPage.records || []).map((c) => `
            <tr>
              <td style="white-space:nowrap;color:var(--halo-muted);">${fmtTime(c.createdAt)}</td>
              <td>
                <code>${esc(c.ipAddress || '-')}</code>
                <div style="font-size:11px;color:var(--halo-muted);" title="${esc(c.deviceId || '')}">${esc((c.deviceId || '').slice(0, 18))}</div>
              </td>
              <td><span class="halo-badge">${esc(c.method)}</span> <code>${esc(c.path)}</code></td>
              <td>
                <span class="halo-badge is-danger">${esc(c.action)}</span>
                <div style="font-size:11px;color:var(--halo-muted);">评分 ${c.riskScore}</div>
              </td>
              <td style="max-width:260px;">
                <div>${esc(c.reason)}</div>
                <div style="font-size:11px;color:var(--halo-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;" title="${esc(c.userAgent || '')}">${esc(c.userAgent || '-')}</div>
              </td>
              <td style="white-space:nowrap;">
                ${c.ipAddress ? `<button class="halo-btn halo-btn-sm halo-btn-danger" data-quick-ban-type="IP" data-quick-ban-val="${esc(c.ipAddress)}" data-quick-ban-reason="${esc(c.reason)}">拉黑 IP</button>` : ''}
                ${c.deviceId ? `<button class="halo-btn halo-btn-sm" data-quick-ban-type="DEVICE" data-quick-ban-val="${esc(c.deviceId)}" data-quick-ban-reason="${esc(c.reason)}">拉黑设备</button>` : ''}
              </td>
            </tr>
          `).join('')}
        </tbody>
      </table>` : '<div style="color:var(--halo-muted);padding:16px;">暂无爬虫检测拦截日志</div>';

    bindQuickBanButtons(crBox);
    renderPager(document.getElementById('crawlerLogsPager'), crawlerPage, (p) => {
      state.crawlerPage = p;
      loadSecuritySection();
    });
  } catch (err) {
    toast('加载反爬虫与黑名单数据失败：' + err.message, true);
  }
}

async function loadKnowledgeSection() {
  const stats = await apiRequest('/api/admin/knowledge/stats');
  document.getElementById('ragStatsKpis').innerHTML = `
    <div class="halo-card"><div class="kpi-label">知识文档总数</div><div class="kpi-value">${stats.documentCount}</div><div class="kpi-sub">牌面 ${stats.cardDocumentCount} 篇 · 指南 ${stats.guideDocumentCount} 篇</div></div>
    <div class="halo-card"><div class="kpi-label">向量语义分片数</div><div class="kpi-value">${stats.chunkCount}</div><div class="kpi-sub">维度 ${stats.dimensions}</div></div>
    <div class="halo-card"><div class="kpi-label">嵌入模型</div><div class="kpi-value" style="font-size:18px;">${esc(stats.embeddingModel)}</div><div class="kpi-sub">存储后端：${esc(stats.storeType)}</div></div>
  `;
}

async function loadUsers() {
  const kw = document.getElementById('userKeywordInput').value.trim();
  const role = document.getElementById('userRoleSelect').value;
  const status = document.getElementById('userStatusSelect').value;
  const params = new URLSearchParams({ page: String(state.usersPage), size: '12' });
  if (kw) params.set('keyword', kw);
  if (role) params.set('role', role);
  if (status) params.set('status', status);

  const page = await apiRequest(`/api/admin/users?${params.toString()}`);
  const box = document.getElementById('usersTableBox');
  box.innerHTML = `
    <table class="halo-table">
      <thead>
        <tr>
          <th>ID</th>
          <th>用户名 / 昵称</th>
          <th>邮箱</th>
          <th>角色</th>
          <th>状态</th>
          <th>最近登录</th>
          <th>管理操作</th>
        </tr>
      </thead>
      <tbody>
        ${(page.records || []).map((u) => `
          <tr>
            <td>${u.id}</td>
            <td><strong>${esc(u.username)}</strong><div style="font-size:12px;color:var(--halo-muted);">${esc(u.nickname || '')}</div></td>
            <td>${esc(u.email || '-')}</td>
            <td><span class="halo-badge ${u.role === 'ADMIN' ? 'is-blue' : ''}">${u.role}</span></td>
            <td><span class="halo-badge ${u.status === 'ACTIVE' ? 'is-ok' : 'is-danger'}">${u.status}</span></td>
            <td style="color:var(--halo-muted);">${fmtTime(u.lastLoginAt)}</td>
            <td style="white-space:nowrap;">
              <button class="halo-btn halo-btn-sm" data-toggle-status="${u.id}" data-next="${u.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'}">
                ${u.status === 'ACTIVE' ? '禁用踢下线' : '恢复启用'}
              </button>
              <button class="halo-btn halo-btn-sm" data-toggle-role="${u.id}" data-next="${u.role === 'ADMIN' ? 'USER' : 'ADMIN'}">
                ${u.role === 'ADMIN' ? '降为普通用户' : '设为管理员'}
              </button>
            </td>
          </tr>
        `).join('')}
      </tbody>
    </table>`;

  box.querySelectorAll('[data-toggle-status]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await apiRequest(`/api/admin/users/${btn.dataset.toggleStatus}/status`, {
          method: 'PATCH',
          body: { status: btn.dataset.next }
        });
        toast('用户状态已更新');
        loadUsers();
      } catch (err) { toast(err.message, true); }
    });
  });

  box.querySelectorAll('[data-toggle-role]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await apiRequest(`/api/admin/users/${btn.dataset.toggleRole}/role`, {
          method: 'PATCH',
          body: { role: btn.dataset.next }
        });
        toast('用户角色已更新');
        loadUsers();
      } catch (err) { toast(err.message, true); }
    });
  });

  renderPager(document.getElementById('usersPager'), page, (p) => {
    state.usersPage = p;
    loadUsers();
  });
}

function renderPager(container, page, onJump) {
  const totalPages = Math.max(1, Math.ceil((page.total || 0) / (page.size || 20)));
  container.innerHTML = `
    <span>共 ${page.total || 0} 条 · 第 ${page.page || 1} / ${totalPages} 页</span>
    <button class="halo-btn halo-btn-sm" ${page.page <= 1 ? 'disabled' : ''} data-prev>上一页</button>
    <button class="halo-btn halo-btn-sm" ${page.page >= totalPages ? 'disabled' : ''} data-next>下一页</button>
  `;
  container.querySelector('[data-prev]')?.addEventListener('click', () => onJump(page.page - 1));
  container.querySelector('[data-next]')?.addEventListener('click', () => onJump(page.page + 1));
}

function bindEvents() {
  document.getElementById('adminLoginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const res = await apiRequest('/api/auth/login', {
        method: 'POST',
        auth: false,
        body: {
          username: document.getElementById('adminUsername').value.trim(),
          password: document.getElementById('adminPassword').value
        }
      });
      if (res.user.role !== 'ADMIN') {
        toast('该账号非管理员角色，无法进入后台', true);
        return;
      }
      saveAuthSession(res);
      state.user = res.user;
      setLoggedInView();
      loadDashboard();
    } catch (err) {
      toast(err.message, true);
    }
  });

  document.getElementById('adminLogoutBtn').addEventListener('click', async () => {
    try { await apiRequest('/api/auth/logout', { method: 'POST' }); } catch {}
    clearAuthSession();
    setLoggedOutView();
  });

  document.querySelectorAll('.side-btn').forEach((btn) => {
    btn.addEventListener('click', () => switchSection(btn.dataset.sec));
  });

  document.getElementById('trendDaysSelect').addEventListener('change', loadDashboard);
  document.getElementById('globalRefreshBtn').addEventListener('click', () => loadSection(state.activeSec));
  document.getElementById('jumpSessionsBtn').addEventListener('click', () => switchSection('sessions'));
  document.getElementById('sessionFilterBtn').addEventListener('click', () => { state.sessionsPage = 1; loadSessions(); });
  document.getElementById('accessFilterBtn').addEventListener('click', () => { state.logsPage = 1; loadAccessLogs(); });
  document.getElementById('aiLogsRefreshBtn').addEventListener('click', () => { state.aiPage = 1; loadAiUsageLogs(); });
  document.getElementById('blacklistRefreshBtn').addEventListener('click', () => { state.blacklistPage = 1; loadSecuritySection(); });
  document.getElementById('crawlerRefreshBtn').addEventListener('click', () => { state.crawlerPage = 1; loadSecuritySection(); });
  document.getElementById('blacklistCreateForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await apiRequest('/api/admin/security/blacklist', {
        method: 'POST',
        body: {
          targetType: document.getElementById('banTargetType').value,
          targetValue: document.getElementById('banTargetValue').value.trim(),
          reason: document.getElementById('banReason').value.trim() || null,
          durationMinutes: Number(document.getElementById('banDurationMinutes').value || 0)
        }
      });
      document.getElementById('banTargetValue').value = '';
      document.getElementById('banReason').value = '';
      toast('已添加到安全黑名单');
      state.blacklistPage = 1;
      loadSecuritySection();
    } catch (err) {
      toast('添加黑名单失败：' + err.message, true);
    }
  });
  document.getElementById('userFilterBtn').addEventListener('click', () => { state.usersPage = 1; loadUsers(); });

  document.getElementById('reindexBtn').addEventListener('click', async () => {
    try {
      const res = await apiRequest('/api/admin/knowledge/reindex', { method: 'POST' });
      toast(`索引重建完成：${res.documentCount} 篇文档 / ${res.chunkCount} 分片`);
      loadKnowledgeSection();
    } catch (err) {
      toast('索引重建失败：' + err.message, true);
    }
  });

  document.getElementById('adminRagSearchBtn').addEventListener('click', async () => {
    const q = document.getElementById('adminRagQueryInput').value.trim();
    if (!q) return;
    try {
      const hits = await apiRequest(`/api/tarot/knowledge/search?query=${encodeURIComponent(q)}&limit=5`);
      document.getElementById('adminRagHitsBox').innerHTML = hits.map((h) => `
        <div class="qa-card">
          <div class="qa-meta">${esc(h.title)} · ${esc(h.section)} · 相关度 ${(h.score * 100).toFixed(1)}%</div>
          <div class="qa-text">${esc(h.content)}</div>
        </div>
      `).join('') || '<div style="color:var(--halo-muted);">无命中结果</div>';
    } catch (err) {
      toast('检索失败：' + err.message, true);
    }
  });

  document.getElementById('closeAdminDrawerBtn').addEventListener('click', () => {
    document.getElementById('sessionDrawerMask').classList.remove('is-open');
  });
  document.getElementById('sessionDrawerMask').addEventListener('click', (e) => {
    if (e.target.id === 'sessionDrawerMask') e.currentTarget.classList.remove('is-open');
  });
}

bindEvents();
ensureAdminSession().then((ok) => {
  if (ok) loadDashboard();
});
