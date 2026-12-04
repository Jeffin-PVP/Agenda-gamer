const { app, BrowserWindow, shell } = require('electron');
const path = require('path');
function create() {
  const win = new BrowserWindow({
    width: 1000, height: 780, minWidth: 360, minHeight: 560,
    backgroundColor: '#0b0820', autoHideMenuBar: true, title: 'Agenda Gamer',
    icon: path.join(__dirname, 'icon.png'),
  });
  win.webContents.setWindowOpenHandler(({ url }) => { shell.openExternal(url); return { action: 'deny' }; });
  win.loadFile(path.join(__dirname, 'index.html'));
}
app.whenReady().then(create);
app.on('window-all-closed', () => app.quit());
