'use strict';
const {randomBytes} = require('node:crypto');
const path = require('node:path');
const {createCatalogServer} = require('../backend/catalog.cjs');

const folder = path.resolve(__dirname, '../data-local');
const server = createCatalogServer(folder, randomBytes(32).toString('hex'));
server.on('error', error => {
  console.error(error.code === 'EADDRINUSE' ? 'Port 3100 sedang dipakai. Periksa server yang sudah berjalan.' : error.message);
  process.exitCode = 1;
});
server.listen(3100, '127.0.0.1', () => {
  console.log('Buka http://127.0.0.1:3100 di browser komputer ini.');
  console.log('Untuk melihat katalog APK, gunakan menu.json dari ekspor pemilik sesuai panduan.');
  console.log('Tekan Ctrl+C untuk berhenti.');
});
