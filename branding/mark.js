// Marca do Agenda Gamer: calendário branco + check em degradê + estrela de XP.
// Coordenadas em um quadro de 100x100.
const uid = (s) => s;
function mark(id, mono) {
  if (mono) return `
  <g fill="#000">
    <path fill-rule="evenodd" d="M14 24h72a8 8 0 0 1 8 8v48a8 8 0 0 1-8 8H14a8 8 0 0 1-8-8V32a8 8 0 0 1 8-8zm4 18v36h64V42z"/>
    <rect x="26" y="12" width="9" height="20" rx="4.5"/><rect x="65" y="12" width="9" height="20" rx="4.5"/>
    <path d="M27 63l8-8 10 10 21-22 8 8-29 30z"/>
    <path d="M86 56l4.2 9.3 9.8 1.2-7.3 6.6 2 9.9-8.7-5-8.7 5 2-9.9-7.3-6.6 9.8-1.2z"/>
  </g>`;
  return `
  <defs>
    <linearGradient id="${id}c" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#7c3aed"/><stop offset="1" stop-color="#2563eb"/></linearGradient>
    <linearGradient id="${id}s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fde68a"/><stop offset="1" stop-color="#f59e0b"/></linearGradient>
    <filter id="${id}sh" x="-20%" y="-20%" width="140%" height="150%"><feDropShadow dx="0" dy="3" stdDeviation="3" flood-color="#0b0820" flood-opacity=".45"/></filter>
  </defs>
  <g filter="url(#${id}sh)">
    <rect x="6" y="24" width="88" height="68" rx="14" fill="#ffffff"/>
    <path d="M6 38a14 14 0 0 1 14-14h60a14 14 0 0 1 14 14v6H6z" fill="#1e1b4b"/>
    <rect x="26" y="12" width="9" height="20" rx="4.5" fill="#ffffff" stroke="#1e1b4b" stroke-width="3"/>
    <rect x="65" y="12" width="9" height="20" rx="4.5" fill="#ffffff" stroke="#1e1b4b" stroke-width="3"/>
    <path d="M25 67l13 13 28-30" fill="none" stroke="url(#${id}c)" stroke-width="11" stroke-linecap="round" stroke-linejoin="round"/>
  </g>
  <g filter="url(#${id}sh)">
    <path d="M86 52l5.2 11.3 12.3 1.5-9.1 8.3 2.5 12.2L86 79l-10.9 6.3 2.5-12.2-9.1-8.3 12.3-1.5z" fill="url(#${id}s)" stroke="#ffffff" stroke-width="3" stroke-linejoin="round"/>
  </g>`;
}
function bg(id, shape) { // shape: 'square' | 'round' | 'squircle'
  const r = shape === 'round' ? 256 : shape === 'squircle' ? 112 : 0;
  return `<defs><linearGradient id="${id}b" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8b5cf6"/><stop offset=".55" stop-color="#4f46e5"/><stop offset="1" stop-color="#1d4ed8"/></linearGradient>
    <radialGradient id="${id}g" cx=".25" cy=".15" r=".8"><stop offset="0" stop-color="#ffffff" stop-opacity=".28"/><stop offset="1" stop-color="#ffffff" stop-opacity="0"/></radialGradient></defs>
    <rect width="512" height="512" rx="${r}" fill="url(#${id}b)"/><rect width="512" height="512" rx="${r}" fill="url(#${id}g)"/>`;
}
// ícone completo (legado / Windows): marca ocupa ~64% do quadro
function full(shape) {
  const k = 3.3; const off = (512 - 100 * k) / 2 - 6;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">${bg('f', shape)}<g transform="translate(${off + 6} ${off + 10}) scale(${k})">${mark('f')}</g></svg>`;
}
// camada de frente do ícone adaptativo (108dp), marca dentro da zona segura
function fore(mono) {
  const k = 0.5; const off = (108 - 100 * k) / 2;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="108" height="108"><g transform="translate(${off + 1} ${off + 2}) scale(${k})">${mark('a' + (mono ? 'm' : ''), mono)}</g></svg>`;
}
function back() { return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="108" height="108">${bg('k', 'square')}</svg>`; }
module.exports = { full, fore, back, mark };
