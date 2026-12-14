/**
 * 纯 JS + SVG + CSS 78 张伟特塔罗牌面与星盘牌背构造引擎。
 * 无任何外部图片依赖，前台占卜台、78 牌典籍与类 Halo 后台抽屉共同复用。
 */

let svgSeq = 0;

const ROMAN_NUMERALS = [
  '0', 'I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X',
  'XI', 'XII', 'XIII', 'XIV', 'XV', 'XVI', 'XVII', 'XVIII', 'XIX', 'XX', 'XXI'
];

const SUIT_PALETTES = {
  MAJOR: {
    top: '#181c2f',
    bottom: '#0b0d17',
    accent: '#e2bf77',
    secondary: '#93a8d8',
    label: 'MAJOR ARCANA'
  },
  WANDS: {
    top: '#2b1615',
    bottom: '#120a0b',
    accent: '#f09c5a',
    secondary: '#f6d186',
    label: 'WANDS · 火'
  },
  CUPS: {
    top: '#132434',
    bottom: '#09111a',
    accent: '#7ec8e3',
    secondary: '#e5c985',
    label: 'CUPS · 水'
  },
  SWORDS: {
    top: '#1c2233',
    bottom: '#0c0f18',
    accent: '#c5d4ec',
    secondary: '#94a7c8',
    label: 'SWORDS · 风'
  },
  PENTACLES: {
    top: '#17251d',
    bottom: '#0b120e',
    accent: '#d8b765',
    secondary: '#86b58f',
    label: 'PENTACLES · 土'
  }
};

const COURT_TITLES = {
  11: { zh: '侍从', en: 'PAGE' },
  12: { zh: '骑士', en: 'KNIGHT' },
  13: { zh: '王后', en: 'QUEEN' },
  14: { zh: '国王', en: 'KING' }
};

function escapeXml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function parseCardMeta(card) {
  const code = card.code || '';
  const number = Number.isFinite(card.cardNumber) ? card.cardNumber
    : (Number.isFinite(card.number) ? card.number : 0);
  let arcanaType = card.arcanaType || '';
  let suit = card.suit || '';
  let suitRank = Number.isFinite(card.suitRank) ? card.suitRank : 0;

  if (!arcanaType || !suit || !suitRank) {
    if (code.startsWith('major_')) {
      arcanaType = arcanaType || 'MAJOR';
      suit = suit || 'NONE';
      const m = code.match(/^major_(\d+)_/);
      suitRank = suitRank || (m ? parseInt(m[1], 10) : number);
    } else if (code.startsWith('minor_')) {
      arcanaType = arcanaType || 'MINOR';
      const m = code.match(/^minor_([a-z]+)_(\d+)_/);
      if (m) {
        suit = suit || m[1].toUpperCase();
        suitRank = suitRank || parseInt(m[2], 10);
      }
    } else if (number >= 0 && number <= 21) {
      arcanaType = arcanaType || 'MAJOR';
      suit = suit || 'NONE';
      suitRank = suitRank || number;
    } else {
      arcanaType = arcanaType || 'MINOR';
      const idx = Math.max(0, number - 22);
      const suits = ['WANDS', 'CUPS', 'SWORDS', 'PENTACLES'];
      suit = suit || suits[Math.floor(idx / 14)] || 'WANDS';
      suitRank = suitRank || (idx % 14) + 1;
    }
  }

  return {
    code,
    number,
    arcanaType,
    suit: suit || 'NONE',
    suitRank,
    nameZh: card.nameZh || card.name || '塔罗牌',
    nameEn: card.nameEn || card.englishName || '',
    reversed: Boolean(card.reversed),
    keywords: card.keywords || card.keywordsSnapshot || ''
  };
}

/**
 * 构建统一星盘几何塔罗牌背 SVG。
 */
export function buildCardBackSvg() {
  const id = ++svgSeq;
  return `
  <svg viewBox="0 0 200 300" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
    <defs>
      <radialGradient id="backBg-${id}" cx="50%" cy="46%" r="65%">
        <stop offset="0%" stop-color="#1e243a"/>
        <stop offset="65%" stop-color="#111524"/>
        <stop offset="100%" stop-color="#090b12"/>
      </radialGradient>
      <linearGradient id="gold-${id}" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="#f5dfb0"/>
        <stop offset="50%" stop-color="#d4af6a"/>
        <stop offset="100%" stop-color="#9e7a3c"/>
      </linearGradient>
    </defs>
    <rect width="200" height="300" fill="url(#backBg-${id})"/>
    <rect x="10" y="10" width="180" height="280" rx="10" fill="none" stroke="url(#gold-${id})" stroke-width="1.3" stroke-opacity="0.75"/>
    <rect x="16" y="16" width="168" height="268" rx="7" fill="none" stroke="#d4af6a" stroke-width="0.7" stroke-opacity="0.45" stroke-dasharray="3 3"/>
    <path d="M16 36 C28 36 36 28 36 16 M184 36 C172 36 164 28 164 16 M16 264 C28 264 36 272 36 284 M184 264 C172 264 164 272 164 284"
          fill="none" stroke="#e6c88a" stroke-width="1.1" stroke-opacity="0.65"/>
    <g stroke="#d4af6a" fill="none" stroke-opacity="0.55">
      <circle cx="100" cy="150" r="64" stroke-width="1"/>
      <circle cx="100" cy="150" r="52" stroke-width="0.7" stroke-dasharray="2 3"/>
      <circle cx="100" cy="150" r="34" stroke-width="0.9"/>
      <polygon points="100,90 152,150 100,210 48,150" stroke-width="0.85"/>
      <polygon points="100,104 140,174 60,174" stroke-width="0.8"/>
      <polygon points="100,196 140,126 60,126" stroke-width="0.8"/>
    </g>
    <path d="M100 104 L106 144 L146 150 L106 156 L100 196 L94 156 L54 150 L94 144 Z" fill="url(#gold-${id})" fill-opacity="0.88"/>
    <circle cx="100" cy="150" r="8" fill="#111524" stroke="#f5dfb0" stroke-width="1.3"/>
    <circle cx="100" cy="150" r="2.6" fill="#f5dfb0"/>
    <g fill="#f3dfb6" fill-opacity="0.8">
      <circle cx="100" cy="48" r="2.2"/>
      <circle cx="100" cy="252" r="2.2"/>
      <path d="M95 58 A9 9 0 0 0 105 58 A7 7 0 0 1 95 58 Z"/>
      <path d="M95 242 A9 9 0 0 1 105 242 A7 7 0 0 0 95 242 Z"/>
    </g>
  </svg>`;
}

function drawSuitSymbol(suit, x, y, size, color) {
  const s = size / 24;
  const tx = `translate(${x},${y}) scale(${s})`;
  switch (suit) {
    case 'WANDS':
      return `<g transform="${tx}" stroke="${color}" stroke-width="1.5" stroke-linecap="round" fill="none">
        <path d="M-1.8 18 L1.8 -14" stroke="#c88d4b" stroke-width="3.2"/>
        <path d="M-1.8 18 L1.8 -14" stroke="${color}" stroke-width="1.2"/>
        <path d="M0 -18 C-4 -13 -3 -8 0 -6 C3 -8 4 -13 0 -18 Z" fill="${color}" stroke="none"/>
        <path d="M1 -4 Q7 -7 6 -11 Q2 -9 1 -4 Z" fill="#81b983" stroke="none"/>
        <path d="M-1 6 Q-7 3 -6 -1 Q-2 1 -1 6 Z" fill="#81b983" stroke="none"/>
      </g>`;
    case 'CUPS':
      return `<g transform="${tx}" fill="none" stroke="${color}" stroke-width="1.4">
        <path d="M-10 -12 H10 C10 -1 5 3 0 3 C-5 3 -10 -1 -10 -12 Z" fill="${color}" fill-opacity="0.22"/>
        <path d="M0 3 V13 M-7 14 H7 C9 14 9 16 0 16 C-9 16 -9 14 -7 14 Z" fill="${color}" fill-opacity="0.45"/>
        <path d="M-6 -15 Q0 -19 6 -15" stroke-opacity="0.7"/>
      </g>`;
    case 'SWORDS':
      return `<g transform="${tx}" fill="none" stroke="${color}" stroke-width="1.4" stroke-linecap="round">
        <path d="M0 -19 L3.5 -10 L2.5 8 H-2.5 L-3.5 -10 Z" fill="${color}" fill-opacity="0.25"/>
        <line x1="0" y1="-18" x2="0" y2="8" stroke-opacity="0.8"/>
        <path d="M-9 8 Q0 11 9 8" stroke="#e5c57f" stroke-width="2.2"/>
        <line x1="0" y1="8" x2="0" y2="16" stroke="#e5c57f" stroke-width="2.4"/>
        <circle cx="0" cy="17.5" r="2.2" fill="#e5c57f" stroke="none"/>
      </g>`;
    case 'PENTACLES':
    default:
      return `<g transform="${tx}">
        <circle cx="0" cy="0" r="13" fill="${color}" fill-opacity="0.18" stroke="${color}" stroke-width="1.6"/>
        <circle cx="0" cy="0" r="10.2" fill="none" stroke="${color}" stroke-width="0.7" stroke-opacity="0.65"/>
        <polygon points="0,-9.5 2.5,-3 9.2,-3 3.8,1.2 5.8,8 0,3.8 -5.8,8 -3.8,1.2 -9.2,-3 -2.5,-3"
                 fill="none" stroke="${color}" stroke-width="1.35" stroke-linejoin="round"/>
      </g>`;
  }
}

function drawMajorScene(num, p) {
  const c = p.accent;
  const s = p.secondary;
  switch (num) {
    case 0: // 愚者
      return `
        <circle cx="145" cy="60" r="22" fill="#f7e3a8" fill-opacity="0.85"/>
        <g stroke="#f7e3a8" stroke-width="1.2" stroke-opacity="0.7">
          <line x1="145" y1="28" x2="145" y2="18"/><line x1="176" y1="60" x2="184" y2="60"/>
          <line x1="167" y1="38" x2="174" y2="31"/><line x1="167" y1="82" x2="174" y2="89"/>
        </g>
        <path d="M22 190 L64 132 L102 188 L138 142 L178 192" fill="none" stroke="${s}" stroke-width="1.4" stroke-opacity="0.5"/>
        <path d="M22 212 L84 212 L70 250 H22 Z" fill="#2c3046" stroke="${c}" stroke-width="1.2"/>
        <line x1="74" y1="196" x2="132" y2="108" stroke="#f0d192" stroke-width="2.2"/>
        <circle cx="132" cy="108" r="10" fill="none" stroke="#fff6de" stroke-width="1.4"/>
        <circle cx="60" cy="138" r="11" fill="#fff9ea" fill-opacity="0.9"/>
        <circle cx="60" cy="138" r="5" fill="#d4af6a"/>`;
    case 1: // 魔术师
      return `
        <path d="M74 62 C74 52 94 52 100 62 C106 72 126 72 126 62 C126 52 106 52 100 62 C94 72 74 72 74 62 Z"
              fill="none" stroke="#f6dfa8" stroke-width="2"/>
        <line x1="100" y1="84" x2="100" y2="152" stroke="${c}" stroke-width="2.6"/>
        <circle cx="100" cy="84" r="6" fill="#fff0c2"/>
        <rect x="44" y="166" width="112" height="10" rx="3" fill="#322b23" stroke="${c}" stroke-width="1.2"/>
        ${drawSuitSymbol('WANDS', 60, 148, 18, '#f09c5a')}
        ${drawSuitSymbol('CUPS', 86, 150, 18, '#7ec8e3')}
        ${drawSuitSymbol('SWORDS', 114, 148, 18, '#d4e2f7')}
        ${drawSuitSymbol('PENTACLES', 140, 150, 16, '#e5c573')}
        <path d="M52 214 Q100 184 148 214" fill="none" stroke="#8ab58e" stroke-width="1.6"/>`;
    case 2: // 女祭司
      return `
        <rect x="34" y="64" width="22" height="156" fill="#181b28" stroke="${s}" stroke-width="1.3"/>
        <rect x="144" y="64" width="22" height="156" fill="#e7e2d5" fill-opacity="0.88" stroke="${c}" stroke-width="1.2"/>
        <text x="45" y="148" text-anchor="middle" fill="#b7c3db" font-size="13" font-family="serif">B</text>
        <text x="155" y="148" text-anchor="middle" fill="#1a1d2a" font-size="13" font-family="serif">J</text>
        <circle cx="100" cy="96" r="14" fill="#f5e2b5"/>
        <path d="M74 96 A18 18 0 0 1 86 82 M126 96 A18 18 0 0 0 114 82" fill="none" stroke="${c}" stroke-width="2"/>
        <rect x="86" y="128" width="28" height="38" rx="4" fill="#232c45" stroke="${c}" stroke-width="1.2"/>
        <text x="100" y="151" text-anchor="middle" fill="#f2deb0" font-size="8.5" letter-spacing="1">TORA</text>
        <path d="M72 204 A28 18 0 0 0 128 204 A24 14 0 0 1 72 204 Z" fill="#f2deb0"/>`;
    case 3: // 皇后
      return `
        <path d="M62 84 Q100 58 138 84" fill="none" stroke="${c}" stroke-width="1.4"/>
        <g fill="#f7e5b4">
          <circle cx="72" cy="70" r="2.2"/><circle cx="85" cy="62" r="2.4"/><circle cx="100" cy="58" r="2.8"/>
          <circle cx="115" cy="62" r="2.4"/><circle cx="128" cy="70" r="2.2"/>
        </g>
        <circle cx="100" cy="126" r="26" fill="#3a2f1d" fill-opacity="0.55" stroke="${c}" stroke-width="1.8"/>
        <circle cx="100" cy="118" r="9" fill="none" stroke="#f7e5b4" stroke-width="1.8"/>
        <path d="M100 127 V141 M93 135 H107" stroke="#f7e5b4" stroke-width="1.8"/>
        <path d="M36 218 Q72 190 100 206 Q128 222 164 196" fill="none" stroke="#7ec8e3" stroke-width="2" stroke-opacity="0.7"/>
        <g stroke="#e6c478" stroke-width="1.4" fill="none">
          <path d="M52 214 L46 178"/><path d="M62 214 L60 174"/><path d="M140 214 L144 176"/><path d="M150 214 L156 180"/>
        </g>`;
    case 4: // 皇帝
      return `
        <path d="M40 198 L72 146 L104 188 L138 136 L166 198" fill="none" stroke="#c96b59" stroke-width="1.6" stroke-opacity="0.65"/>
        <rect x="64" y="88" width="72" height="106" rx="6" fill="#381d1d" fill-opacity="0.55" stroke="${c}" stroke-width="1.6"/>
        <circle cx="100" cy="116" r="14" fill="none" stroke="#f7dfb0" stroke-width="2"/>
        <path d="M100 130 V168 M86 144 H114" stroke="#f7dfb0" stroke-width="2.2"/>
        <circle cx="72" cy="96" r="5" fill="${c}"/><circle cx="128" cy="96" r="5" fill="${c}"/>
        <circle cx="100" cy="190" r="12" fill="#d4af6a" fill-opacity="0.85"/>`;
    case 5: // 教皇
      return `
        <rect x="38" y="64" width="16" height="154" fill="#25293b" stroke="${s}" stroke-width="1.1"/>
        <rect x="146" y="64" width="16" height="154" fill="#25293b" stroke="${s}" stroke-width="1.1"/>
        <path d="M84 96 H116 L112 72 H88 Z" fill="#d4af6a" fill-opacity="0.75" stroke="#f7e5b4"/>
        <circle cx="100" cy="64" r="5" fill="#f7e5b4"/>
        <line x1="100" y1="106" x2="100" y2="178" stroke="#f7e5b4" stroke-width="2.2"/>
        <line x1="88" y1="118" x2="112" y2="118" stroke="#f7e5b4" stroke-width="1.6"/>
        <line x1="84" y1="130" x2="116" y2="130" stroke="#f7e5b4" stroke-width="1.6"/>
        <g stroke-width="2" fill="none">
          <line x1="76" y1="198" x2="124" y2="164" stroke="#d4af6a"/>
          <line x1="124" y1="198" x2="76" y2="164" stroke="#c7d5ec"/>
          <circle cx="76" cy="198" r="7" stroke="#d4af6a"/>
          <circle cx="124" cy="198" r="7" stroke="#c7d5ec"/>
        </g>`;
    case 6: // 恋人
      return `
        <circle cx="100" cy="76" r="24" fill="#f6c77a" fill-opacity="0.85"/>
        <path d="M56 84 Q100 54 144 84" fill="none" stroke="#f8e5ba" stroke-width="1.6"/>
        <path d="M100 100 L68 158 L132 158 Z" fill="none" stroke="${c}" stroke-width="1.2" stroke-opacity="0.7"/>
        <circle cx="70" cy="176" r="18" fill="#e67d65" fill-opacity="0.28" stroke="#e69e7a" stroke-width="1.4"/>
        <circle cx="130" cy="176" r="18" fill="#7ec8e3" fill-opacity="0.28" stroke="#9ad7ec" stroke-width="1.4"/>
        <path d="M88 176 H112" stroke="#f7e5b4" stroke-width="1.5" stroke-dasharray="2 2"/>`;
    case 7: // 战车
      return `
        <path d="M46 72 H154 V92 H46 Z" fill="#1b2a4a" stroke="${c}" stroke-width="1.2"/>
        <g fill="#f8e6b9"><circle cx="66" cy="82" r="2"/><circle cx="100" cy="82" r="2.6"/><circle cx="134" cy="82" r="2"/></g>
        <rect x="64" y="106" width="72" height="68" rx="6" fill="#252c44" stroke="${c}" stroke-width="1.6"/>
        <circle cx="100" cy="140" r="14" fill="none" stroke="#f5dc9e" stroke-width="1.6"/>
        <path d="M74 140 Q100 124 126 140" fill="none" stroke="#7ec8e3" stroke-width="1.6"/>
        <circle cx="58" cy="194" r="16" fill="#10121a" stroke="${s}" stroke-width="1.4"/>
        <circle cx="142" cy="194" r="16" fill="#e8e2d2" fill-opacity="0.9" stroke="${c}" stroke-width="1.4"/>`;
    case 8: // 力量
      return `
        <path d="M78 66 C78 58 94 58 100 66 C106 74 122 74 122 66 C122 58 106 58 100 66 C94 74 78 74 78 66 Z"
              fill="none" stroke="#f7e2aa" stroke-width="2"/>
        <circle cx="100" cy="144" r="40" fill="#a84c32" fill-opacity="0.24" stroke="#e8a164" stroke-width="1.8"/>
        <circle cx="100" cy="144" r="26" fill="none" stroke="#f5d48e" stroke-width="1.4" stroke-dasharray="4 3"/>
        <path d="M84 138 Q100 122 116 138 Q112 162 100 166 Q88 162 84 138 Z" fill="#f0b668" fill-opacity="0.72"/>
        <path d="M62 198 Q100 176 138 198" fill="none" stroke="#85be8d" stroke-width="2.2"/>`;
    case 9: // 隐士
      return `
        <path d="M24 218 L76 154 L104 176 L132 146 L176 218 Z" fill="#1a2136" stroke="${s}" stroke-width="1.3"/>
        <line x1="76" y1="90" x2="76" y2="210" stroke="#c8a86b" stroke-width="2.2"/>
        <circle cx="124" cy="108" r="24" fill="#f7df9d" fill-opacity="0.22"/>
        <polygon points="124,90 138,116 110,116" fill="none" stroke="#fbe8b4" stroke-width="1.5"/>
        <polygon points="124,124 138,98 110,98" fill="none" stroke="#fbe8b4" stroke-width="1.5"/>
        <circle cx="124" cy="107" r="3" fill="#fff6d6"/>`;
    case 10: // 命运之轮
      return `
        <circle cx="100" cy="140" r="52" fill="#1e2238" stroke="${c}" stroke-width="2"/>
        <circle cx="100" cy="140" r="38" fill="none" stroke="${c}" stroke-width="1.2"/>
        <circle cx="100" cy="140" r="14" fill="none" stroke="#f8e5b4" stroke-width="1.5"/>
        <g stroke="${c}" stroke-width="1.2">
          <line x1="100" y1="88" x2="100" y2="192"/><line x1="48" y1="140" x2="152" y2="140"/>
          <line x1="63" y1="103" x2="137" y2="177"/><line x1="137" y1="103" x2="63" y2="177"/>
        </g>
        <g fill="#f3dfb0" font-size="9" text-anchor="middle" font-family="serif">
          <text x="100" y="101">T</text><text x="139" y="143">A</text>
          <text x="100" y="185">R</text><text x="61" y="143">O</text>
        </g>
        <g stroke="${s}" stroke-width="1" fill="none">
          <circle cx="44" cy="72" r="8"/><circle cx="156" cy="72" r="8"/>
          <circle cx="44" cy="208" r="8"/><circle cx="156" cy="208" r="8"/>
        </g>`;
    case 11: // 正义
      return `
        <rect x="34" y="64" width="16" height="154" fill="#3b1b24" stroke="${c}" stroke-width="1.1"/>
        <rect x="150" y="64" width="16" height="154" fill="#3b1b24" stroke="${c}" stroke-width="1.1"/>
        <line x1="100" y1="68" x2="100" y2="206" stroke="#dce7f9" stroke-width="3"/>
        <polygon points="100,56 105,72 95,72" fill="#dce7f9"/>
        <line x1="56" y1="118" x2="144" y2="118" stroke="${c}" stroke-width="2.2"/>
        <path d="M56 118 L46 154 H66 Z M144 118 L134 154 H154 Z" fill="none" stroke="${c}" stroke-width="1.3"/>
        <path d="M44 154 A12 8 0 0 0 68 154 Z M132 154 A12 8 0 0 0 156 154 Z" fill="${c}" fill-opacity="0.7"/>`;
    case 12: // 倒吊人
      return `
        <line x1="46" y1="76" x2="154" y2="76" stroke="#7d5d3b" stroke-width="5" stroke-linecap="round"/>
        <line x1="100" y1="76" x2="100" y2="188" stroke="#a68a5c" stroke-width="3"/>
        <path d="M52 76 Q44 64 58 60 M148 76 Q156 64 142 60" fill="none" stroke="#78b382" stroke-width="2"/>
        <circle cx="100" cy="186" r="24" fill="#f7df9d" fill-opacity="0.22" stroke="#f7e2a8" stroke-width="1.6" stroke-dasharray="3 3"/>
        <circle cx="100" cy="186" r="10" fill="#f7e2a8"/>`;
    case 13: // 死神
      return `
        <path d="M24 198 H176" stroke="${s}" stroke-width="1.2" stroke-opacity="0.5"/>
        <rect x="64" y="138" width="18" height="60" fill="#181c2c" stroke="${s}"/>
        <rect x="118" y="138" width="18" height="60" fill="#181c2c" stroke="${s}"/>
        <path d="M82 198 A18 18 0 0 1 118 198 Z" fill="#f6c770"/>
        <circle cx="100" cy="100" r="26" fill="none" stroke="#e4e7f2" stroke-width="1.6"/>
        <path d="M100 76 C108 90 124 92 114 106 C122 120 104 122 100 112 C96 122 78 120 86 106 C76 92 92 90 100 76 Z"
              fill="#eceff7" fill-opacity="0.88"/>
        <circle cx="100" cy="100" r="5" fill="#181c2c"/>`;
    case 14: // 节制
      return `
        <path d="M36 206 Q100 180 164 206" fill="none" stroke="#7ec8e3" stroke-width="2.2"/>
        <path d="M100 202 L126 154" stroke="#f5cb78" stroke-width="1.4" stroke-dasharray="3 2"/>
        ${drawSuitSymbol('CUPS', 64, 118, 28, '#e6c88a')}
        ${drawSuitSymbol('CUPS', 136, 158, 28, '#e6c88a')}
        <path d="M68 122 C88 124 114 138 134 152" fill="none" stroke="#7ec8e3" stroke-width="3" stroke-linecap="round"/>
        <polygon points="100,82 112,102 88,102" fill="none" stroke="#f5cb78" stroke-width="1.8"/>`;
    case 15: // 恶魔
      return `
        <polygon points="100,146 72,88 128,88" fill="none" stroke="#d95f59" stroke-width="1.8"/>
        <circle cx="100" cy="112" r="34" fill="none" stroke="#b94b45" stroke-width="1.3"/>
        <polygon points="100,142 82,98 118,124 82,124 118,98" fill="none" stroke="#e87a74" stroke-width="1.4"/>
        <rect x="54" y="164" width="92" height="24" rx="4" fill="#171219" stroke="#7d4045"/>
        <circle cx="72" cy="196" r="10" fill="none" stroke="${c}" stroke-width="2"/>
        <circle cx="128" cy="196" r="10" fill="none" stroke="${c}" stroke-width="2"/>`;
    case 16: // 高塔
      return `
        <polygon points="74,212 82,108 118,108 126,212" fill="#2c242b" stroke="${s}" stroke-width="1.5"/>
        <path d="M80 104 L100 84 L120 104 L112 94 L100 100 L88 94 Z" fill="${c}" transform="rotate(24 118 88)"/>
        <polyline points="154,50 112,88 126,94 88,136" fill="none" stroke="#ffe18c" stroke-width="3.2" stroke-linejoin="round"/>
        <path d="M92 134 Q100 118 108 134 Q100 150 92 134 Z" fill="#f0724a"/>
        <circle cx="62" cy="166" r="3" fill="#f7c873"/><circle cx="144" cy="154" r="3" fill="#f7c873"/>`;
    case 17: // 星星
      return `
        <path d="M100 72 L106 100 L134 106 L106 112 L100 140 L94 112 L66 106 L94 100 Z" fill="#fae5ad"/>
        <g fill="#d6e7ff" fill-opacity="0.85">
          <circle cx="52" cy="82" r="2.6"/><circle cx="148" cy="82" r="2.6"/>
          <circle cx="46" cy="118" r="2"/><circle cx="154" cy="118" r="2"/>
          <circle cx="68" cy="64" r="2.2"/><circle cx="132" cy="64" r="2.2"/><circle cx="100" cy="54" r="2"/>
        </g>
        <path d="M30 200 Q100 182 170 200" fill="none" stroke="#7ec8e3" stroke-width="2.2"/>
        <path d="M74 156 Q86 178 72 198 M126 156 Q114 178 128 198" fill="none" stroke="#7ec8e3" stroke-width="2"/>`;
    case 18: // 月亮
      return `
        <circle cx="100" cy="88" r="26" fill="#f6e6b8" fill-opacity="0.9"/>
        <circle cx="108" cy="84" r="20" fill="#171b2d"/>
        <g stroke="#f6e6b8" stroke-width="1" stroke-opacity="0.6">
          <line x1="100" y1="48" x2="100" y2="56"/><line x1="60" y1="88" x2="68" y2="88"/><line x1="132" y1="88" x2="140" y2="88"/>
        </g>
        <rect x="38" y="138" width="22" height="58" fill="#24293d" stroke="${s}" stroke-width="1.2"/>
        <rect x="140" y="138" width="22" height="58" fill="#24293d" stroke="${s}" stroke-width="1.2"/>
        <path d="M100 218 C82 194 118 176 96 152" fill="none" stroke="#d4af6a" stroke-width="2"/>
        <path d="M32 208 Q100 198 168 208" fill="none" stroke="#7ec8e3" stroke-width="1.8"/>`;
    case 19: // 太阳
      return `
        <circle cx="100" cy="108" r="30" fill="#f9cf6b"/>
        <circle cx="100" cy="108" r="22" fill="none" stroke="#fff4cc" stroke-width="1.2"/>
        <g stroke="#f9cf6b" stroke-width="1.8" stroke-linecap="round">
          <line x1="100" y1="58" x2="100" y2="70"/><line x1="100" y1="146" x2="100" y2="158"/>
          <line x1="50" y1="108" x2="62" y2="108"/><line x1="138" y1="108" x2="150" y2="108"/>
          <line x1="64" y1="72" x2="73" y2="81"/><line x1="127" y1="135" x2="136" y2="144"/>
          <line x1="136" y1="72" x2="127" y2="81"/><line x1="73" y1="135" x2="64" y2="144"/>
        </g>
        <rect x="34" y="176" width="132" height="28" fill="#3a3228" stroke="${c}" stroke-width="1.2"/>
        <circle cx="58" cy="172" r="9" fill="#f0b643"/><circle cx="142" cy="172" r="9" fill="#f0b643"/>`;
    case 20: // 审判
      return `
        <path d="M44 82 Q74 64 100 78 Q126 64 156 82" fill="none" stroke="#e4eaf7" stroke-width="1.6"/>
        <polygon points="100,72 90,126 110,126" fill="${c}" fill-opacity="0.82"/>
        <line x1="100" y1="126" x2="100" y2="152" stroke="#f7e2a8" stroke-width="1.6"/>
        <line x1="88" y1="138" x2="112" y2="138" stroke="#f7e2a8" stroke-width="1.6"/>
        <path d="M30 198 Q100 176 170 198" fill="none" stroke="${s}" stroke-width="1.6"/>
        <path d="M84 196 L100 166 L116 196" fill="none" stroke="#f7e2a8" stroke-width="1.8"/>`;
    case 21: // 世界
    default:
      return `
        <ellipse cx="100" cy="138" rx="46" ry="64" fill="none" stroke="#7fb987" stroke-width="5" stroke-dasharray="6 3"/>
        <ellipse cx="100" cy="138" rx="46" ry="64" fill="none" stroke="${c}" stroke-width="1.2"/>
        <path d="M90 70 C84 62 116 62 110 70 M90 206 C84 214 116 214 110 206" fill="none" stroke="#e27a68" stroke-width="2"/>
        <path d="M100 106 L105 134 L126 140 L105 144 L100 172 L95 144 L74 140 L95 134 Z" fill="#fae5ad"/>
        <g stroke="${c}" stroke-width="1" fill="none">
          <circle cx="42" cy="70" r="8"/><circle cx="158" cy="70" r="8"/>
          <circle cx="42" cy="206" r="8"/><circle cx="158" cy="206" r="8"/>
        </g>`;
  }
}

function getPipPositions(rank) {
  switch (rank) {
    case 1: return [[100, 140, 56]];
    case 2: return [[68, 140, 32], [132, 140, 32]];
    case 3: return [[100, 96, 28], [66, 174, 28], [134, 174, 28]];
    case 4: return [[66, 102, 26], [134, 102, 26], [66, 174, 26], [134, 174, 26]];
    case 5: return [[64, 96, 24], [136, 96, 24], [100, 138, 24], [64, 180, 24], [136, 180, 24]];
    case 6: return [[66, 90, 22], [134, 90, 22], [66, 138, 22], [134, 138, 22], [66, 186, 22], [134, 186, 22]];
    case 7: return [[66, 88, 21], [134, 88, 21], [100, 114, 21], [66, 144, 21], [134, 144, 21], [66, 188, 21], [134, 188, 21]];
    case 8: return [[66, 80, 20], [134, 80, 20], [66, 118, 20], [134, 118, 20], [66, 156, 20], [134, 156, 20], [66, 194, 20], [134, 194, 20]];
    case 9: return [[64, 80, 19], [136, 80, 19], [64, 118, 19], [136, 118, 19], [100, 138, 19], [64, 158, 19], [136, 158, 19], [64, 194, 19], [136, 194, 19]];
    case 10:
    default:
      return [
        [100, 74, 18], [64, 100, 18], [136, 100, 18], [64, 136, 18], [136, 136, 18],
        [100, 140, 18], [64, 172, 18], [136, 172, 18], [100, 198, 18], [100, 106, 18]
      ];
  }
}

function drawMinorScene(suit, rank, palette) {
  if (rank >= 11) {
    const court = COURT_TITLES[rank] || COURT_TITLES[11];
    const crownPath = rank === 14
      ? 'M68 82 L76 62 L90 74 L100 56 L110 74 L124 62 L132 82 Z'
      : rank === 13
        ? 'M72 82 L82 64 L100 72 L118 64 L128 82 Z'
        : rank === 12
          ? 'M78 82 Q100 54 122 82 Z'
          : 'M84 82 L100 62 L116 82 Z';
    return `
      <path d="M50 206 V104 A50 50 0 0 1 150 104 V206 Z" fill="#ffffff" fill-opacity="0.03" stroke="${palette.accent}" stroke-width="1.2" stroke-opacity="0.6"/>
      <path d="${crownPath}" fill="${palette.secondary}" fill-opacity="0.88" stroke="${palette.accent}" stroke-width="1.1"/>
      ${drawSuitSymbol(suit, 100, 144, 52, palette.accent)}
      <text x="100" y="196" text-anchor="middle" fill="${palette.secondary}" font-size="10.5" letter-spacing="2.2" font-family="serif">${court.en}</text>`;
  }

  const pips = getPipPositions(rank);
  const halo = rank === 1
    ? `<circle cx="100" cy="140" r="46" fill="${palette.accent}" fill-opacity="0.08" stroke="${palette.accent}" stroke-width="1" stroke-dasharray="3 3"/>`
    : '';
  return halo + pips.map(([x, y, size]) => drawSuitSymbol(suit, x, y, size, palette.accent)).join('');
}

/**
 * 构建单张塔罗牌正面矢量 SVG。
 */
export function buildCardFrontSvg(card) {
  const id = ++svgSeq;
  const meta = parseCardMeta(card);
  const palette = meta.arcanaType === 'MAJOR'
    ? SUIT_PALETTES.MAJOR
    : (SUIT_PALETTES[meta.suit] || SUIT_PALETTES.WANDS);

  const headerTag = meta.arcanaType === 'MAJOR'
    ? (ROMAN_NUMERALS[meta.number] ?? String(meta.number))
    : (meta.suitRank >= 11 ? (COURT_TITLES[meta.suitRank]?.zh || String(meta.suitRank)) : (meta.suitRank === 1 ? 'ACE' : String(meta.suitRank)));

  const scene = meta.arcanaType === 'MAJOR'
    ? drawMajorScene(meta.number, palette)
    : drawMinorScene(meta.suit, meta.suitRank || 1, palette);

  return `
  <svg viewBox="0 0 200 264" xmlns="http://www.w3.org/2000/svg" aria-label="${escapeXml(meta.nameZh)}">
    <defs>
      <linearGradient id="frontBg-${id}" x1="0%" y1="0%" x2="0%" y2="100%">
        <stop offset="0%" stop-color="${palette.top}"/>
        <stop offset="100%" stop-color="${palette.bottom}"/>
      </linearGradient>
      <radialGradient id="halo-${id}" cx="50%" cy="46%" r="55%">
        <stop offset="0%" stop-color="${palette.accent}" stop-opacity="0.22"/>
        <stop offset="100%" stop-color="${palette.accent}" stop-opacity="0"/>
      </radialGradient>
    </defs>
    <rect width="200" height="264" fill="url(#frontBg-${id})"/>
    <circle cx="100" cy="134" r="88" fill="url(#halo-${id})"/>
    <rect x="9" y="9" width="182" height="246" rx="8" fill="none" stroke="${palette.accent}" stroke-width="1.2" stroke-opacity="0.7"/>
    <rect x="14" y="14" width="172" height="236" rx="5" fill="none" stroke="${palette.accent}" stroke-width="0.6" stroke-opacity="0.38"/>
    <path d="M18 32 H182" stroke="${palette.accent}" stroke-width="0.6" stroke-opacity="0.35"/>
    <text x="100" y="25" text-anchor="middle" fill="${palette.secondary}" font-size="10.5" font-weight="600" letter-spacing="2" font-family="Georgia, serif">${escapeXml(headerTag)}</text>
    <text x="100" y="242" text-anchor="middle" fill="${palette.secondary}" fill-opacity="0.72" font-size="8.2" letter-spacing="1.6">${escapeXml(palette.label)}</text>
    ${scene}
  </svg>`;
}

/**
 * 构造完整的可交互塔罗牌 DOM 节点（含 3D 牌背、牌面 SVG、正逆位标识与牌位标签）。
 *
 * @param {object} card 牌面数据
 * @param {object} options { size: 'sm'|'md'|'lg', flipped: boolean, interactive: boolean, showPosition: boolean, onClick: fn }
 * @returns {HTMLElement}
 */
export function renderTarotCardElement(card, options = {}) {
  const {
    size = 'md',
    flipped = true,
    interactive = true,
    showPosition = true,
    onClick = null
  } = options;

  const meta = parseCardMeta(card);
  const shell = document.createElement('div');
  shell.className = [
    'tarot-card-shell',
    `tarot-card--${size}`,
    flipped ? 'is-flipped' : '',
    meta.reversed ? 'is-reversed' : '',
    interactive ? 'is-interactive' : ''
  ].filter(Boolean).join(' ');

  const posHtml = showPosition && card.positionName
    ? `<div class="tarot-position-chip" title="${escapeXml(card.positionMeaning || '')}">${escapeXml(card.positionIndex ? card.positionIndex + '·' + card.positionName : card.positionName)}</div>`
    : '';
  const orientationHtml = `<div class="tarot-orientation-pill ${meta.reversed ? 'is-reversed' : 'is-upright'}">${meta.reversed ? '逆位' : '正位'}</div>`;

  shell.innerHTML = `
    <div class="tarot-card-inner">
      <div class="tarot-card-face tarot-card-face--back">
        ${buildCardBackSvg()}
        ${interactive && !flipped ? '<div class="tarot-back-hint">轻触翻牌</div>' : ''}
      </div>
      <div class="tarot-card-face tarot-card-face--front">
        ${posHtml}
        ${orientationHtml}
        <div class="tarot-art-canvas">
          ${buildCardFrontSvg(meta)}
          <div class="tarot-art-shimmer"></div>
        </div>
        <div class="tarot-card-footer">
          <div class="tarot-card-title">${escapeXml(meta.nameZh)}</div>
          <div class="tarot-card-sub">${escapeXml(meta.nameEn)}</div>
        </div>
      </div>
    </div>`;

  if (interactive) {
    shell.addEventListener('click', () => {
      if (onClick) {
        onClick(card, shell);
      } else {
        shell.classList.toggle('is-flipped');
      }
    });
  }
  return shell;
}
