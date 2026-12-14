import {
  apiRequest,
  clearAuthSession,
  continueOracleStream,
  getStoredUser,
  getToken,
  invokeOracleStream,
  saveAuthSession,
  setUnauthorizedHandler
} from '/js/api.js';
import { buildCardFrontSvg, renderTarotCardElement } from '/js/tarot-card-art.js';

const THEME_STORAGE_KEY = 'arcana_theme_v2';

const GALLERY_ITEMS = [
  {
    view: 'single',
    num: '01',
    title: '每日单牌',
    sub: 'DAILY CARD',
    leftCaption: '传统伟特 · 典籍',
    rightTag: '免登录查牌义',
    desc: '抽取此刻一牌，查看正逆位象义',
    card: { code: 'major_00_fool', cardNumber: 0, arcanaType: 'MAJOR', suit: 'NONE', nameZh: '愚者', nameEn: 'The Fool' }
  },
  {
    view: 'reading',
    num: '02',
    title: '多牌占卜',
    sub: 'TAROT READING',
    leftCaption: '五大牌阵 · 推演',
    rightTag: '人工智能解读',
    desc: '完整牌阵排布与多轮 AI 追问',
    card: { code: 'major_02_high_priestess', cardNumber: 2, arcanaType: 'MAJOR', suit: 'NONE', nameZh: '女祭司', nameEn: 'The High Priestess' }
  },
  {
    view: 'library',
    num: '03',
    title: '七八典籍',
    sub: 'ARCANA ACADEMY',
    leftCaption: '牌义 · 占星体系',
    rightTag: 'RAG 语义检索',
    desc: '七十八张牌意象与正逆位全书',
    card: { code: 'major_17_star', cardNumber: 17, arcanaType: 'MAJOR', suit: 'NONE', nameZh: '星星', nameEn: 'The Star' }
  },
  {
    view: 'history',
    num: '04',
    title: '占卜档案',
    sub: 'SESSION ARCHIVE',
    leftCaption: '复盘 · 会话记忆',
    rightTag: '个人历史记录',
    desc: '回溯过往每一次牌阵与问答',
    card: { code: 'major_21_world', cardNumber: 21, arcanaType: 'MAJOR', suit: 'NONE', nameZh: '世界', nameEn: 'The World' }
  }
];

const state = {
  user: getStoredUser(),
  cards: [],
  spreads: [],
  selectedSpreadCode: 'three_card_time',
  currentSessionId: null,
  drawerCardCode: null,
  drawerDoc: null,
  drawerReversed: false,
  deckFilter: 'ALL',
  activeGalleryIdx: 0,
  theme: localStorage.getItem(THEME_STORAGE_KEY) || 'light'
};

function escapeHtml(raw) {
  return String(raw ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderMarkdown(md) {
  const safe = escapeHtml(md || '');
  const lines = safe.split('\n');
  const html = [];
  let inList = false;

  const formatInline = (text) => text
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/`([^`]+)`/g, '<code>$1</code>');

  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line) {
      if (inList) { html.push('</ul>'); inList = false; }
      continue;
    }
    if (line.startsWith('### ')) {
      if (inList) { html.push('</ul>'); inList = false; }
      html.push(`<h4>${formatInline(line.slice(4))}</h4>`);
    } else if (line.startsWith('## ')) {
      if (inList) { html.push('</ul>'); inList = false; }
      html.push(`<h3>${formatInline(line.slice(3))}</h3>`);
    } else if (line.startsWith('# ')) {
      if (inList) { html.push('</ul>'); inList = false; }
      html.push(`<h2>${formatInline(line.slice(2))}</h2>`);
    } else if (/^[-*•]\s+/.test(line) || /^\d+\.\s+/.test(line)) {
      if (!inList) { html.push('<ul>'); inList = true; }
      html.push(`<li>${formatInline(line.replace(/^([-*•]|\d+\.)\s+/, ''))}</li>`);
    } else {
      if (inList) { html.push('</ul>'); inList = false; }
      html.push(`<p>${formatInline(line)}</p>`);
    }
  }
  if (inList) html.push('</ul>');
  return html.join('');
}

function toast(msg, type = 'info') {
  const box = document.getElementById('toastBox');
  const el = document.createElement('div');
  el.className = `toast ${type === 'error' ? 'is-error' : type === 'success' ? 'is-success' : ''}`;
  el.textContent = msg;
  box.appendChild(el);
  setTimeout(() => el.remove(), 3400);
}

function applyTheme(theme) {
  state.theme = theme === 'dark' ? 'dark' : 'light';
  document.documentElement.setAttribute('data-theme', state.theme);
  localStorage.setItem(THEME_STORAGE_KEY, state.theme);
}

function switchView(viewName) {
  document.body.classList.toggle('is-home', viewName === 'home');
  document.querySelectorAll('.view-section').forEach((sec) => {
    sec.classList.toggle('is-active', sec.id === `view-${viewName}`);
  });
  document.querySelectorAll('.nav-btn').forEach((btn) => {
    btn.classList.toggle('is-active', btn.dataset.view === viewName);
  });
  if (viewName !== 'home') {
    window.scrollTo({ top: 0, behavior: 'instant' });
  }
  if (viewName === 'history') {
    loadHistory();
  } else if (viewName === 'single') {
    loadDailySingleStatus();
  }
}

function updateAuthUi() {
  const loggedIn = Boolean(getToken() && state.user);
  const badge = document.getElementById('userBadge');
  const logoutBtn = document.getElementById('logoutBtn');
  const openAuthBtn = document.getElementById('openAuthBtn');
  const adminBtn = document.getElementById('adminPortalBtn');
  const tip = document.getElementById('readingAuthTip');
  const aiInvokeBtn = document.getElementById('aiInvokeBtn');

  if (loggedIn) {
    badge.style.display = 'inline-flex';
    badge.textContent = `${state.user.nickname || state.user.username}`;
    logoutBtn.style.display = 'inline-flex';
    openAuthBtn.style.display = 'none';
    adminBtn.style.display = state.user.role === 'ADMIN' ? 'inline-flex' : 'none';
    tip.textContent = '已登录 · 全牌阵与 AI 解读已解锁';
    tip.className = 'status-note is-ok';
    aiInvokeBtn.textContent = '开始占卜 · 查看解读';
  } else {
    badge.style.display = 'none';
    logoutBtn.style.display = 'none';
    openAuthBtn.style.display = 'inline-flex';
    adminBtn.style.display = 'none';
    tip.textContent = 'AI 解牌与多牌阵需登录后使用';
    tip.className = 'status-note';
    aiInvokeBtn.textContent = '登录后开启 AI 解牌';
  }
  renderSpreadSelector();
  loadDailySingleStatus();
}

/* ===========================
   首页竖向画廊与滚动吸附联动
   =========================== */
function setActiveGalleryIndex(index) {
  const item = GALLERY_ITEMS[index];
  if (!item) return;

  document.querySelectorAll('.gallery-card').forEach((card, i) => {
    card.classList.toggle('is-active', i === index);
  });
  document.querySelectorAll('#galleryRail .rail-item').forEach((btn, i) => {
    btn.classList.toggle('is-active', i === index);
  });

  if (state.activeGalleryIdx !== index) {
    state.activeGalleryIdx = index;
    const leftEl = document.getElementById('galleryLeftCaption');
    const rightWrap = leftEl.nextElementSibling;
    leftEl.classList.add('is-changing');
    rightWrap.classList.add('is-changing');
    setTimeout(() => {
      leftEl.textContent = item.leftCaption;
      document.getElementById('galleryRightTag').textContent = item.rightTag;
      document.getElementById('galleryRightNum').textContent = item.num;
      leftEl.classList.remove('is-changing');
      rightWrap.classList.remove('is-changing');
    }, 130);
  }
}

function initHomeGallery() {
  const track = document.getElementById('galleryTrack');
  track.innerHTML = '';

  GALLERY_ITEMS.forEach((item, idx) => {
    const card = document.createElement('div');
    card.className = `gallery-card ${idx === 0 ? 'is-active' : ''}`;
    card.dataset.index = String(idx);
    card.dataset.view = item.view;
    card.innerHTML = `
      <div class="gallery-card-art">${buildCardFrontSvg(item.card)}</div>
      <div class="gallery-card-veil">
        <div class="gallery-card-veil-title">${escapeHtml(item.title)}</div>
        <div class="gallery-card-veil-sub">${escapeHtml(item.sub)}</div>
        <div class="gallery-card-veil-desc">${escapeHtml(item.desc)}</div>
      </div>
    `;
    card.addEventListener('click', () => {
      if (state.activeGalleryIdx === idx) {
        switchView(item.view);
      } else {
        card.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
    });
    track.appendChild(card);
  });

  document.querySelectorAll('#galleryRail .rail-item').forEach((btn) => {
    btn.addEventListener('click', () => {
      const idx = Number(btn.dataset.index);
      const targetCard = track.querySelector(`.gallery-card[data-index="${idx}"]`);
      if (!targetCard) return;
      if (state.activeGalleryIdx === idx) {
        switchView(GALLERY_ITEMS[idx].view);
      } else {
        targetCard.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
    });
  });

  const observer = new IntersectionObserver((entries) => {
    let best = null;
    for (const entry of entries) {
      if (entry.isIntersecting && (!best || entry.intersectionRatio > best.intersectionRatio)) {
        best = entry;
      }
    }
    if (best) {
      setActiveGalleryIndex(Number(best.target.dataset.index));
    }
  }, {
    root: track,
    rootMargin: '-28% 0px -28% 0px',
    threshold: [0.2, 0.5, 0.8]
  });

  track.querySelectorAll('.gallery-card').forEach((c) => observer.observe(c));
}

/* ===========================
   RAG 牌义统一渲染器
   =========================== */
async function renderRagCardsPanel(cards, panelId, gridId) {
  const panel = document.getElementById(panelId);
  const grid = document.getElementById(gridId);
  grid.innerHTML = '<div class="quiet-meta">正在加载 RAG 正逆位牌义...</div>';
  panel.style.display = 'block';

  const docs = await Promise.all(
    cards.map(async (c) => {
      if (!c.code) return { card: c, doc: null };
      try {
        const doc = await apiRequest(`/api/tarot/knowledge/cards/${encodeURIComponent(c.code)}`, { auth: false });
        return { card: c, doc };
      } catch {
        return { card: c, doc: null };
      }
    })
  );

  grid.innerHTML = '';
  docs.forEach(({ card, doc }, idx) => {
    const wrap = document.createElement('div');
    wrap.className = 'rag-card-item';
    const orientText = card.reversed ? '逆位' : '正位';
    const titlePrefix = card.positionName ? `${card.positionName} · ` : '';

    let sectionsHtml = '';
    if (doc?.sections?.length) {
      const ordered = [...doc.sections];
      if (card.reversed) {
        ordered.sort((a, b) => (a.title.includes('逆位') ? -1 : b.title.includes('逆位') ? 1 : 0));
      }
      sectionsHtml = ordered.map((s) => `
        <div>
          <div class="rag-sec-title">${escapeHtml(s.title)}</div>
          <div class="rag-sec-text">${escapeHtml(s.content)}</div>
        </div>
      `).join('');
    }

    wrap.innerHTML = `
      <div class="rag-card-head">
        <div>
          <strong>${escapeHtml(titlePrefix + (card.name || doc?.nameZh || ''))}</strong>
          <span class="quiet-meta" style="margin-left:8px;">${escapeHtml(card.englishName || doc?.nameEn || '')}</span>
        </div>
        <div style="display:flex;align-items:center;gap:8px;">
          <span class="quiet-meta">${escapeHtml(card.keywords || '')}</span>
          <span class="rag-orient-badge">${orientText}</span>
        </div>
      </div>
      <div class="rag-card-body" style="${idx === 0 ? '' : 'display:none;'}">
        ${doc?.astrology ? `<div class="quiet-meta">占星 / 元素：${escapeHtml(doc.astrology)}</div>` : ''}
        ${sectionsHtml || '<div class="rag-sec-text">暂无详细文档</div>'}
      </div>
    `;
    wrap.querySelector('.rag-card-head').addEventListener('click', () => {
      const body = wrap.querySelector('.rag-card-body');
      body.style.display = body.style.display === 'none' ? 'grid' : 'none';
    });
    grid.appendChild(wrap);
  });
}

/* ===========================
   每日单牌（每日限抽一次）
   =========================== */
async function renderSingleCardResult(card, animateFlip = true) {
  const enriched = [{ ...card, positionIndex: 1, positionName: '当下指引' }];
  const arena = document.getElementById('singleCardArena');
  arena.innerHTML = '';
  const shell = renderTarotCardElement(enriched[0], {
    size: 'lg',
    flipped: !animateFlip,
    interactive: true,
    showPosition: true,
    onClick: (cardData, el) => {
      if (!el.classList.contains('is-flipped')) {
        el.classList.add('is-flipped');
      } else if (cardData.code) {
        openCardDrawer(cardData.code, Boolean(cardData.reversed));
      }
    }
  });
  arena.appendChild(shell);
  if (animateFlip) {
    setTimeout(() => shell.classList.add('is-flipped'), 260);
  }
  await renderRagCardsPanel(enriched, 'singleRagPanel', 'singleRagCardsGrid');
}

function applyDailySingleLockedState(dateStr) {
  const btn = document.getElementById('guestSingleDrawBtn');
  const rule = document.getElementById('singleQuietRule');
  if (btn) {
    btn.disabled = true;
    btn.textContent = '今日已抽取（明日 00:00 重置）';
  }
  if (rule) {
    const suffix = dateStr ? `（${dateStr}）` : '';
    rule.textContent = `今日单牌已抽取${suffix} · 每天仅可抽取一次，点击牌面可查阅完整典籍`;
  }
}

function resetDailySingleUnlockedState() {
  const btn = document.getElementById('guestSingleDrawBtn');
  const rule = document.getElementById('singleQuietRule');
  if (btn) {
    btn.disabled = false;
    btn.textContent = '抽取今日单牌';
  }
  if (rule) {
    rule.textContent = '诚意一念 · 每日限抽一张，无需登录即查正逆位典籍';
  }
}

async function loadDailySingleStatus() {
  try {
    const status = await apiRequest('/api/tarot/draw/daily', { auth: Boolean(getToken()) });
    if (status?.drawnToday && status?.card) {
      await renderSingleCardResult(status.card, false);
      applyDailySingleLockedState(status.date);
    } else if (status?.drawnToday) {
      applyDailySingleLockedState(status.date);
    } else {
      resetDailySingleUnlockedState();
    }
  } catch {
    // 静默回退，由点击抽牌时后端最终校验兜底
  }
}

async function handleGuestSingleDraw() {
  const btn = document.getElementById('guestSingleDrawBtn');
  btn.disabled = true;
  let lockedToday = false;
  try {
    const cards = await apiRequest('/api/tarot/draw?count=1&scope=FULL_78', { auth: Boolean(getToken()) });
    await renderSingleCardResult(cards[0], true);
    applyDailySingleLockedState(new Date().toISOString().slice(0, 10));
    lockedToday = true;
    toast('今日单牌已抽出（每日仅限一次）', 'success');
  } catch (err) {
    toast(err.message, 'error');
    if (err.status === 429) {
      lockedToday = true;
      await loadDailySingleStatus();
    }
  } finally {
    if (!lockedToday) {
      btn.disabled = false;
    }
  }
}

/* ===========================
   多牌占卜（登录 AI 解读）
   =========================== */
function renderSpreadSelector() {
  const container = document.getElementById('spreadSelectorList');
  if (!container) return;
  const loggedIn = Boolean(getToken() && state.user);
  container.innerHTML = '';

  state.spreads.forEach((spread) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = `spread-option ${state.selectedSpreadCode === spread.code ? 'is-selected' : ''}`;
    btn.innerHTML = `
      <div class="spread-option-top">
        <span>${escapeHtml(spread.name)}</span>
        <span class="spread-tag">${loggedIn ? `${spread.cardCount} 张` : `登录 · ${spread.cardCount} 张`}</span>
      </div>
      <div class="spread-option-desc">${escapeHtml(spread.description)}</div>
    `;
    btn.addEventListener('click', () => {
      state.selectedSpreadCode = spread.code;
      renderSpreadSelector();
    });
    container.appendChild(btn);
  });
}

function renderArenaCards(cards) {
  const arena = document.getElementById('cardsArena');
  arena.innerHTML = '';
  const cardSize = cards.length >= 5 ? 'md' : 'lg';
  const shells = [];

  cards.forEach((c) => {
    const el = renderTarotCardElement(c, {
      size: cardSize,
      flipped: false,
      interactive: true,
      showPosition: true,
      onClick: (cardData, shell) => {
        if (!shell.classList.contains('is-flipped')) {
          shell.classList.add('is-flipped');
        } else if (cardData.code) {
          openCardDrawer(cardData.code, Boolean(cardData.reversed));
        }
      }
    });
    shells.push(el);
    arena.appendChild(el);
  });

  const flipAllBtn = document.getElementById('flipAllBtn');
  if (shells.length > 0) {
    flipAllBtn.style.display = 'inline-flex';
    flipAllBtn.onclick = () => {
      shells.forEach((sh, idx) => setTimeout(() => sh.classList.add('is-flipped'), idx * 140));
      flipAllBtn.style.display = 'none';
    };
    setTimeout(() => {
      shells.forEach((sh, idx) => setTimeout(() => sh.classList.add('is-flipped'), idx * 160));
      flipAllBtn.style.display = 'none';
    }, 340);
  }
}

function createStreamMarkdownRenderer(containerEl) {
  let rawText = '';
  let rafScheduled = false;

  const paint = (withCursor) => {
    const html = renderMarkdown(rawText || '');
    const cursor = withCursor ? '<span class="streaming-cursor" aria-hidden="true"></span>' : '';
    containerEl.innerHTML = html ? `${html}${cursor}` : cursor;
  };

  paint(true);
  return {
    append(delta) {
      if (!delta) return;
      rawText += delta;
      if (!rafScheduled) {
        rafScheduled = true;
        requestAnimationFrame(() => {
          rafScheduled = false;
          paint(true);
        });
      }
    },
    finish(finalText) {
      if (finalText) rawText = finalText;
      paint(false);
    }
  };
}

async function handleAiInvoke() {
  if (!getToken() || !state.user) {
    toast('请先登录后使用多牌阵与 AI 解读', 'error');
    openAuthModal('login');
    return;
  }
  const question = document.getElementById('questionInput').value.trim();
  if (!question) {
    toast('请先输入你的占卜问题', 'error');
    document.getElementById('questionInput').focus();
    return;
  }
  const btn = document.getElementById('aiInvokeBtn');
  btn.disabled = true;
  btn.textContent = '推演解读中...';

  try {
    const spread = state.spreads.find((s) => s.code === state.selectedSpreadCode);
    const bodyEl = document.getElementById('aiInterpretationBody');
    let streamRenderer = null;
    let ragPromise = null;

    await invokeOracleStream(
      {
        question,
        spreadType: state.selectedSpreadCode,
        cardCount: spread?.cardCount || null
      },
      {
        onMeta: (meta) => {
          state.currentSessionId = meta.sessionId;
          const positionedCards = (meta.cards || []).map((c, idx) => ({
            ...c,
            positionIndex: idx + 1,
            positionName: spread?.positions?.[idx]?.positionName || `第 ${idx + 1} 张`,
            positionMeaning: spread?.positions?.[idx]?.positionMeaning || ''
          }));
          document.getElementById('readingResultStage').style.display = 'block';
          document.getElementById('activeSpreadTitle').textContent = meta.spreadType || spread?.name || '占卜结果';
          document.getElementById('activeSpreadMeta').textContent = `${positionedCards.length} 张牌`;
          renderArenaCards(positionedCards);

          document.getElementById('aiResultPanel').style.display = 'block';
          document.getElementById('sessionIdBadge').textContent = `会话 ${meta.sessionId.slice(0, 8)}`;
          document.getElementById('chatFollowupBox').style.display = 'none';
          document.getElementById('chatThread').innerHTML = '';
          streamRenderer = createStreamMarkdownRenderer(bodyEl);
          ragPromise = renderRagCardsPanel(positionedCards, 'ragCardsPanel', 'ragCardsGrid');
          document.getElementById('readingResultStage').scrollIntoView({ behavior: 'smooth', block: 'start' });
        },
        onDelta: (payload) => {
          streamRenderer?.append(payload?.delta || '');
        },
        onDone: (done) => {
          streamRenderer?.finish(done?.interpretation || '');
          document.getElementById('chatFollowupBox').style.display = 'flex';
        }
      }
    );

    if (ragPromise) {
      await ragPromise;
    }
    toast('AI 解读已完成', 'success');
  } catch (err) {
    toast(err.message, 'error');
  } finally {
    btn.disabled = false;
    updateAuthUi();
  }
}

async function handleChatSend() {
  if (!state.currentSessionId) return;
  const input = document.getElementById('chatInput');
  const message = input.value.trim();
  if (!message) return;

  const btn = document.getElementById('chatSendBtn');
  btn.disabled = true;
  const thread = document.getElementById('chatThread');

  const userBubble = document.createElement('div');
  userBubble.className = 'chat-bubble is-user';
  userBubble.textContent = message;
  thread.appendChild(userBubble);
  input.value = '';

  const aiBubble = document.createElement('div');
  aiBubble.className = 'chat-bubble is-assistant markdown-body';
  thread.appendChild(aiBubble);
  const streamRenderer = createStreamMarkdownRenderer(aiBubble);

  try {
    await continueOracleStream(
      { sessionId: state.currentSessionId, message },
      {
        onDelta: (payload) => streamRenderer.append(payload?.delta || ''),
        onDone: (done) => streamRenderer.finish(done?.reply || '')
      }
    );
  } catch (err) {
    if (!aiBubble.textContent.trim()) {
      aiBubble.remove();
    } else {
      streamRenderer.finish();
    }
    toast(err.message, 'error');
  } finally {
    btn.disabled = false;
  }
}

/* ===========================
   七八典籍与 RAG 搜索抽屉
   =========================== */
function renderDeckGrid() {
  const grid = document.getElementById('deckGrid');
  grid.innerHTML = '';
  const filtered = state.cards.filter((c) => {
    if (state.deckFilter === 'ALL') return true;
    if (state.deckFilter === 'MAJOR') return c.arcanaType === 'MAJOR';
    return c.suit === state.deckFilter;
  });
  document.getElementById('deckCountBadge').textContent = `共 ${filtered.length} 张`;

  filtered.forEach((card) => {
    grid.appendChild(renderTarotCardElement(card, {
      size: 'md',
      flipped: true,
      interactive: true,
      showPosition: false,
      onClick: () => openCardDrawer(card.code, false)
    }));
  });
}

async function handleRagSearch() {
  const query = document.getElementById('ragSearchInput').value.trim();
  if (!query) {
    toast('请输入检索关键词', 'error');
    return;
  }
  try {
    const hits = await apiRequest(`/api/tarot/knowledge/search?query=${encodeURIComponent(query)}&limit=6`, { auth: false });
    const wrap = document.getElementById('ragSearchResultsWrap');
    const box = document.getElementById('ragSearchResults');
    wrap.style.display = 'block';
    if (!hits.length) {
      box.innerHTML = '<div class="quiet-meta">未找到匹配的典籍片段</div>';
      return;
    }
    box.innerHTML = '';
    hits.forEach((hit) => {
      const card = document.createElement('div');
      card.className = 'rag-hit-card';
      card.innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
          <strong>${escapeHtml(hit.title)}</strong>
          <span class="quiet-meta">${(hit.score * 100).toFixed(0)}%</span>
        </div>
        <div class="quiet-meta" style="margin-bottom:6px;">${escapeHtml(hit.section)}</div>
        <div style="font-size:13px;color:var(--ink-secondary);">${escapeHtml(hit.content.slice(0, 120))}${hit.content.length > 120 ? '...' : ''}</div>
      `;
      card.addEventListener('click', () => openCardDrawer(hit.code || hit.ragDocKey, false));
      box.appendChild(card);
    });
  } catch (err) {
    toast(err.message, 'error');
  }
}

async function openCardDrawer(codeOrKey, reversed = false) {
  try {
    const rawKey = String(codeOrKey || '');
    const endpoint = rawKey.includes('/')
      ? `/api/tarot/knowledge/doc?key=${encodeURIComponent(rawKey)}`
      : `/api/tarot/knowledge/cards/${encodeURIComponent(rawKey)}`;
    const doc = await apiRequest(endpoint, { auth: false });
    state.drawerCardCode = doc.code || doc.ragDocKey;
    state.drawerDoc = doc;
    state.drawerReversed = reversed;
    renderDrawerDoc(doc);
    document.getElementById('cardDrawerBackdrop').classList.add('is-open');
  } catch (err) {
    toast(err.message, 'error');
  }
}

function renderDrawerDoc(doc) {
  document.getElementById('drawerCardTitle').textContent = `${doc.nameZh || doc.ragDocKey}${doc.nameEn ? ` · ${doc.nameEn}` : ''}`;
  const body = document.getElementById('drawerCardBody');
  body.innerHTML = '';

  if (doc.code) {
    const heroRow = document.createElement('div');
    heroRow.style.cssText = 'display:flex;gap:22px;align-items:flex-start;flex-wrap:wrap;margin-bottom:24px;padding-bottom:20px;border-bottom:1px solid var(--line);';
    heroRow.appendChild(renderTarotCardElement({
      ...doc,
      reversed: state.drawerReversed
    }, {
      size: 'md',
      flipped: true,
      interactive: false,
      showPosition: false
    }));

    const metaCol = document.createElement('div');
    metaCol.style.cssText = 'flex:1;min-width:210px;display:grid;gap:10px;font-size:13.5px;';
    metaCol.innerHTML = `
      <div><span class="rag-orient-badge">${state.drawerReversed ? '逆位 (Reversed)' : '正位 (Upright)'}</span></div>
      <div class="quiet-meta">${escapeHtml(doc.element || '-')} · ${escapeHtml(doc.arcanaType || 'GUIDE')}</div>
      ${doc.astrology ? `<div><strong>占星对应：</strong><span style="color:var(--ink-secondary);">${escapeHtml(doc.astrology)}</span></div>` : ''}
      <div><strong>正位关键词：</strong><span style="color:var(--ink-secondary);">${escapeHtml(doc.uprightKeywords || '-')}</span></div>
      <div><strong>逆位关键词：</strong><span style="color:var(--ink-secondary);">${escapeHtml(doc.reversedKeywords || '-')}</span></div>
    `;
    heroRow.appendChild(metaCol);
    body.appendChild(heroRow);
  }

  const sections = [...(doc.sections || [])];
  if (state.drawerReversed) {
    sections.sort((a, b) => (a.title.includes('逆位') ? -1 : b.title.includes('逆位') ? 1 : 0));
  }
  sections.forEach((sec) => {
    const block = document.createElement('div');
    block.style.cssText = 'padding:14px 0;border-bottom:1px solid var(--line);';
    block.innerHTML = `
      <div class="rag-sec-title">${escapeHtml(sec.title)}</div>
      <div class="rag-sec-text">${escapeHtml(sec.content)}</div>
    `;
    body.appendChild(block);
  });
}

/* ===========================
   占卜档案
   =========================== */
async function loadHistory() {
  const container = document.getElementById('historyContent');
  if (!getToken() || !state.user) {
    container.innerHTML = `
      <div class="history-empty">
        <p style="margin:0 0 16px;">登录后可查看过往全部牌阵排布、AI 解析与多轮追问记录。</p>
        <button class="btn-solid" id="historyLoginBtn" type="button">登录账号</button>
      </div>`;
    document.getElementById('historyLoginBtn').addEventListener('click', () => openAuthModal('login'));
    return;
  }

  try {
    const page = await apiRequest('/api/tarot/sessions?page=1&size=20');
    if (!page.records?.length) {
      container.innerHTML = '<div class="history-empty">暂无占卜记录</div>';
      return;
    }
    const list = document.createElement('div');
    list.className = 'history-list';
    page.records.forEach((item) => {
      const row = document.createElement('div');
      row.className = 'history-item';
      row.innerHTML = `
        <div style="flex:1;min-width:240px;">
          <div class="history-item-title">${escapeHtml(item.question)}</div>
          <div class="history-item-summary">${escapeHtml(item.summary || '')}</div>
          <div class="history-item-meta">${escapeHtml(item.spreadName || item.spreadCode || '占卜')} · ${escapeHtml((item.createdAt || '').replace('T', ' '))}</div>
        </div>
        <div style="display:flex;gap:8px;">
          <button class="btn-outline btn-sm" data-action="detail" type="button">查看</button>
          <button class="btn-outline btn-sm" data-action="delete" type="button">删除</button>
        </div>
      `;
      row.querySelector('[data-action="detail"]').addEventListener('click', () => openSessionDetailModal(item.sessionId));
      row.querySelector('[data-action="delete"]').addEventListener('click', async () => {
        if (!confirm('确认删除该条占卜档案？')) return;
        try {
          await apiRequest(`/api/tarot/sessions/${encodeURIComponent(item.sessionId)}`, { method: 'DELETE' });
          toast('已删除记录', 'success');
          loadHistory();
        } catch (err) {
          toast(err.message, 'error');
        }
      });
      list.appendChild(row);
    });
    container.innerHTML = '';
    container.appendChild(list);
  } catch (err) {
    toast(err.message, 'error');
  }
}

async function openSessionDetailModal(sessionId) {
  try {
    const detail = await apiRequest(`/api/tarot/sessions/${encodeURIComponent(sessionId)}`);
    const body = document.getElementById('sessionModalBody');
    body.innerHTML = `
      <div style="margin-bottom:16px;padding-bottom:14px;border-bottom:1px solid var(--line);">
        <div class="quiet-meta">${escapeHtml(detail.spreadName || '塔罗占卜')} · ${escapeHtml((detail.createdAt || '').replace('T', ' '))}</div>
        <h4 style="margin:6px 0 0;font-size:16px;">${escapeHtml(detail.question)}</h4>
      </div>
      <div id="sessionModalCards" style="display:flex;flex-wrap:wrap;gap:12px;margin-bottom:18px;"></div>
      <div id="sessionModalMsgs" class="chat-thread"></div>
    `;
    const cardsBox = document.getElementById('sessionModalCards');
    (detail.cards || []).forEach((c) => {
      cardsBox.appendChild(renderTarotCardElement(c, {
        size: 'sm',
        flipped: true,
        interactive: true,
        showPosition: true,
        onClick: () => c.code && openCardDrawer(c.code, Boolean(c.reversed))
      }));
    });
    const msgsBox = document.getElementById('sessionModalMsgs');
    (detail.messages || []).forEach((m) => {
      const bubble = document.createElement('div');
      bubble.className = `chat-bubble ${m.role === 'USER' ? 'is-user' : 'is-assistant markdown-body'}`;
      if (m.role === 'USER') {
        bubble.textContent = m.content;
      } else {
        bubble.innerHTML = renderMarkdown(m.content);
      }
      msgsBox.appendChild(bubble);
    });
    document.getElementById('sessionModalBackdrop').classList.add('is-open');
  } catch (err) {
    toast(err.message, 'error');
  }
}

/* ===========================
   登录 / 注册弹窗
   =========================== */
function openAuthModal(tab = 'login') {
  switchAuthTab(tab);
  document.getElementById('authModalBackdrop').classList.add('is-open');
}

function closeAuthModal() {
  document.getElementById('authModalBackdrop').classList.remove('is-open');
}

function switchAuthTab(tab) {
  document.querySelectorAll('[data-auth-tab]').forEach((b) => {
    b.classList.toggle('is-active', b.dataset.authTab === tab);
  });
  document.getElementById('loginForm').style.display = tab === 'login' ? 'block' : 'none';
  document.getElementById('emailLoginForm').style.display = tab === 'email' ? 'block' : 'none';
  document.getElementById('registerForm').style.display = tab === 'register' ? 'block' : 'none';
}

function startCooldown(btn, seconds = 60) {
  let remain = seconds;
  btn.disabled = true;
  const orig = btn.dataset.origText || btn.textContent;
  btn.dataset.origText = orig;
  const timer = setInterval(() => {
    remain--;
    if (remain <= 0) {
      clearInterval(timer);
      btn.disabled = false;
      btn.textContent = orig;
    } else {
      btn.textContent = `${remain}s`;
    }
  }, 1000);
}

async function initData() {
  initHomeGallery();
  try {
    const [cards, spreads] = await Promise.all([
      apiRequest('/api/tarot/cards', { auth: false }),
      apiRequest('/api/tarot/spreads', { auth: false })
    ]);
    state.cards = cards || [];
    state.spreads = spreads || [];
    renderSpreadSelector();
    renderDeckGrid();
    if (getToken()) {
      try {
        state.user = await apiRequest('/api/auth/me');
        saveAuthSession({ user: state.user });
      } catch {
        clearAuthSession();
        state.user = null;
      }
    }
    updateAuthUi();
  } catch (err) {
    toast('初始化数据失败：' + err.message, 'error');
  }
}

function bindEvents() {
  applyTheme(state.theme);
  setUnauthorizedHandler(() => {
    state.user = null;
    updateAuthUi();
    toast('登录已过期，请重新登录', 'error');
  });

  document.getElementById('brandHome').addEventListener('click', () => switchView('home'));
  document.querySelectorAll('.nav-btn').forEach((btn) => {
    btn.addEventListener('click', () => switchView(btn.dataset.view));
  });
  document.getElementById('themeToggleBtn').addEventListener('click', () => {
    applyTheme(state.theme === 'dark' ? 'light' : 'dark');
  });

  document.getElementById('guestSingleDrawBtn').addEventListener('click', handleGuestSingleDraw);
  document.getElementById('goMultiReadingLink').addEventListener('click', () => switchView('reading'));

  document.querySelectorAll('.prompt-chips .chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      document.getElementById('questionInput').value = chip.dataset.q;
    });
  });

  document.getElementById('aiInvokeBtn').addEventListener('click', handleAiInvoke);
  document.getElementById('chatSendBtn').addEventListener('click', handleChatSend);
  document.getElementById('chatInput').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') handleChatSend();
  });

  document.querySelectorAll('#libraryFilterTabs [data-filter]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.deckFilter = btn.dataset.filter;
      document.querySelectorAll('#libraryFilterTabs [data-filter]').forEach((b) => {
        b.classList.toggle('is-active', b === btn);
      });
      renderDeckGrid();
    });
  });

  document.getElementById('ragSearchBtn').addEventListener('click', handleRagSearch);
  document.getElementById('ragSearchInput').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') handleRagSearch();
  });
  document.getElementById('clearRagSearchBtn').addEventListener('click', () => {
    document.getElementById('ragSearchResultsWrap').style.display = 'none';
    document.getElementById('ragSearchInput').value = '';
  });

  document.getElementById('refreshHistoryBtn').addEventListener('click', loadHistory);
  document.getElementById('closeDrawerBtn').addEventListener('click', () => {
    document.getElementById('cardDrawerBackdrop').classList.remove('is-open');
  });
  document.getElementById('cardDrawerBackdrop').addEventListener('click', (e) => {
    if (e.target.id === 'cardDrawerBackdrop') e.currentTarget.classList.remove('is-open');
  });
  document.getElementById('drawerOrientationBtn').addEventListener('click', () => {
    if (state.drawerDoc) {
      state.drawerReversed = !state.drawerReversed;
      renderDrawerDoc(state.drawerDoc);
    } else if (state.drawerCardCode) {
      openCardDrawer(state.drawerCardCode, !state.drawerReversed);
    }
  });
  document.getElementById('closeSessionModalBtn').addEventListener('click', () => {
    document.getElementById('sessionModalBackdrop').classList.remove('is-open');
  });

  document.getElementById('openAuthBtn').addEventListener('click', () => openAuthModal('login'));
  document.getElementById('closeAuthModalBtn').addEventListener('click', closeAuthModal);
  document.querySelectorAll('[data-auth-tab]').forEach((btn) => {
    btn.addEventListener('click', () => switchAuthTab(btn.dataset.authTab));
  });

  document.getElementById('logoutBtn').addEventListener('click', async () => {
    try { await apiRequest('/api/auth/logout', { method: 'POST' }); } catch {}
    clearAuthSession();
    state.user = null;
    updateAuthUi();
    toast('已退出登录');
  });

  document.getElementById('loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const res = await apiRequest('/api/auth/login', {
        method: 'POST',
        auth: false,
        body: {
          username: document.getElementById('loginAccount').value.trim(),
          password: document.getElementById('loginPassword').value
        }
      });
      saveAuthSession(res);
      state.user = res.user;
      updateAuthUi();
      closeAuthModal();
      toast(`欢迎回来，${res.user.nickname || res.user.username}`, 'success');
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  document.getElementById('sendLoginCodeBtn').addEventListener('click', async (e) => {
    const email = document.getElementById('emailLoginAddress').value.trim();
    if (!email) return toast('请先输入邮箱地址', 'error');
    try {
      const res = await apiRequest('/api/auth/email/code', {
        method: 'POST',
        auth: false,
        body: { email, purpose: 'LOGIN' }
      });
      startCooldown(e.currentTarget, 60);
      toast(res.devCode ? `验证码（调试）：${res.devCode}` : '验证码已发送至邮箱', 'success');
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  document.getElementById('emailLoginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const res = await apiRequest('/api/auth/login/email', {
        method: 'POST',
        auth: false,
        body: {
          email: document.getElementById('emailLoginAddress').value.trim(),
          code: document.getElementById('emailLoginCode').value.trim()
        }
      });
      saveAuthSession(res);
      state.user = res.user;
      updateAuthUi();
      closeAuthModal();
      toast('登录成功', 'success');
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  document.getElementById('sendRegCodeBtn').addEventListener('click', async (e) => {
    const target = document.getElementById('regEmail').value.trim() || document.getElementById('regUsername').value.trim();
    if (!target) return toast('请先填写邮箱或用户名', 'error');
    try {
      const res = await apiRequest('/api/auth/register/code', {
        method: 'POST',
        auth: false,
        body: { target }
      });
      startCooldown(e.currentTarget, 60);
      toast(res.devCode ? `注册验证码（调试）：${res.devCode}` : '验证码已发送至邮箱', 'success');
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  document.getElementById('registerForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const res = await apiRequest('/api/auth/register', {
        method: 'POST',
        auth: false,
        body: {
          username: document.getElementById('regUsername').value.trim(),
          nickname: document.getElementById('regNickname').value.trim() || null,
          email: document.getElementById('regEmail').value.trim() || null,
          verifyCode: document.getElementById('regVerifyCode').value.trim() || null,
          password: document.getElementById('regPassword').value
        }
      });
      saveAuthSession(res);
      state.user = res.user;
      updateAuthUi();
      closeAuthModal();
      toast('注册并登录成功', 'success');
    } catch (err) {
      toast(err.message, 'error');
    }
  });
}

bindEvents();
initData();
