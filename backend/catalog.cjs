'use strict';

const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const {createHash, timingSafeEqual, randomUUID} = require('node:crypto');
const {validateMenu} = require('../web/app.js');

const web = path.resolve(__dirname, '../web');
const files = new Map([
  ['/index.html', 'text/html; charset=utf-8'], ['/style.css', 'text/css'],
  ['/sw.js', 'text/javascript'], ['/app.js', 'text/javascript'],
  ['/manifest.webmanifest', 'application/manifest+json'], ['/icon.svg', 'image/svg+xml']
]);

function revision(data) {
  return '"' + createHash('sha256').update(data).digest('hex') + '"';
}

function createCatalogServer(directory, ownerKey) {
  if (!/^[a-f0-9]{64}$/.test(ownerKey || '')) throw new Error('Kode pemilik belum dikonfigurasi');
  const root = path.resolve(directory);
  if (root === web || root.startsWith(web + path.sep)) throw new Error('Gunakan folder data privat');
  fs.mkdirSync(root, {recursive:true, mode:0o700});
  const file = path.join(root, 'catalog.json');
  const expected = Buffer.from('Bearer ' + ownerKey);
  let published = fs.existsSync(file) ? fs.readFileSync(file) : null;
  if (published) validateMenu(JSON.parse(published));
  return http.createServer(async (req, res) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Cache-Control', 'no-cache');
    const route = req.url.split('?')[0];
    try {
      if (req.method === 'GET') {
        if (route === '/menu.json') {
          const data = published ?? fs.readFileSync(path.join(web, 'menu.json'));
          const tag = revision(data);
          res.setHeader('ETag', tag);
          if (req.headers['if-none-match'] === tag) return res.writeHead(304).end();
          return res.writeHead(200, {'Content-Type':'application/json'}).end(data);
        }
        const name = route === '/' ? '/index.html' : route;
        if (!files.has(name)) return res.writeHead(404).end();
        const data = fs.readFileSync(path.join(web, name));
        return res.writeHead(200, {'Content-Type':files.get(name)}).end(data);
      }
      if (route !== '/api/catalog' || req.method !== 'PUT') return res.writeHead(404).end();
      const provided = Buffer.from(req.headers.authorization || '');
      if (provided.length !== expected.length || !timingSafeEqual(provided, expected)) {
        return res.writeHead(401).end();
      }
      if (req.headers['content-type']?.split(';')[0] !== 'application/json') return res.writeHead(415).end();
      const chunks = [];
      let size = 0;
      for await (const chunk of req) {
        size += chunk.length;
        if (size > 25000000) return res.writeHead(413).end();
        chunks.push(chunk);
      }
      let data;
      try {
        const menu = validateMenu(JSON.parse(Buffer.concat(chunks)));
        data = Buffer.from(JSON.stringify(menu.map(({id,name,price,active,photo}) =>
          ({id,name,price,active,photo}))));
      } catch {
        return res.writeHead(400).end();
      }
      const tag = revision(data);
      if (published === null || !published.equals(data)) {
        const allowed = published === null ? req.headers['if-none-match'] === '*'
          : req.headers['if-match'] === revision(published);
        if (!allowed) return res.writeHead(412).end();
        // One process owns the catalog. No await between revision check and rename.
        const temporary = file + '.' + randomUUID();
        try {
          fs.writeFileSync(temporary, data, {mode:0o600, flag:'wx'});
          fs.renameSync(temporary, file);
        } finally {
          fs.rmSync(temporary, {force:true});
        }
        published = data;
      }
      return res.writeHead(200, {ETag:tag}).end();
    } catch {
      if (!res.headersSent) res.writeHead(500);
      res.end();
    }
  });
}

if (require.main === module) {
  createCatalogServer(process.env.CATALOG_DIR || path.join(__dirname, '.catalog'),
    process.env.CATALOG_OWNER_KEY).listen(3100, '127.0.0.1');
}
module.exports = {createCatalogServer};
