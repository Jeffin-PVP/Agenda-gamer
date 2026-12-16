// Gera todos os PNGs do ícone. Uso: node branding/build-icons.js (precisa do playwright)
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const { full, fore, back } = require('./mark.js');
const res = path.join(__dirname, '../app/src/main/res');
const legacy = { mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192 };
const adapt = { mdpi: 108, hdpi: 162, xhdpi: 216, xxhdpi: 324, xxxhdpi: 432 };
(async () => {
  const b = await chromium.launch(); const p = await b.newPage();
  async function shot(svg, size, file, transparent) {
    await p.setViewportSize({ width: size, height: size });
    await p.setContent(`<body style="margin:0;background:transparent"><div style="width:${size}px;height:${size}px">${svg.replace(/width="\d+" height="\d+"/, `width="${size}" height="${size}"`)}</div></body>`);
    fs.mkdirSync(path.dirname(file), { recursive: true });
    await p.screenshot({ path: file, omitBackground: transparent, clip: { x: 0, y: 0, width: size, height: size } });
  }
  for (const [d, s] of Object.entries(legacy)) {
    await shot(full('squircle'), s, `${res}/mipmap-${d}/ic_launcher.png`, true);
    await shot(full('round'), s, `${res}/mipmap-${d}/ic_launcher_round.png`, true);
  }
  for (const [d, s] of Object.entries(adapt)) {
    await shot(fore(false), s, `${res}/mipmap-${d}/ic_launcher_foreground.png`, true);
    await shot(fore(true), s, `${res}/mipmap-${d}/ic_launcher_mono.png`, true);
  }
  await shot(full('squircle'), 512, path.join(__dirname, '../desktop/icon.png'), true);
  await shot(full('squircle'), 512, path.join(__dirname, 'icone-512.png'), true);
  fs.writeFileSync(path.join(__dirname, 'icone.svg'), full('squircle'));
  fs.writeFileSync(path.join(__dirname, 'marca.svg'), `<svg xmlns="http://www.w3.org/2000/svg" viewBox="-6 6 112 94">${require('./mark.js').mark('m')}</svg>`);
  await b.close();
})();
