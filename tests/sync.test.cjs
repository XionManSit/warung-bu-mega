const test = require('node:test');
const assert = require('node:assert/strict');
const {mkdtemp,rm} = require('node:fs/promises');
const {tmpdir} = require('node:os');
const {join} = require('node:path');
const {randomBytes} = require('node:crypto');
const {createCatalogServer} = require('../backend/catalog.cjs');

test('authorized catalog sync, retries, stale revisions and persistence', async t => {
  const root = await mkdtemp(join(tmpdir(), 'catalog-'));
  const key = randomBytes(32).toString('hex');
  let server, base;
  async function start() {
    server = createCatalogServer(root, key);
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    base = 'http://127.0.0.1:' + server.address().port;
  }
  t.after(async () => {
    server.close();
    await rm(root, {recursive:true, force:true});
  });
  await start();
  const item = {id:'seed-0', name:'Kare', price:15000, active:true};
  const put = (data, tag) => fetch(base + '/api/catalog', {
    method:'PUT', body:JSON.stringify(data), headers:{
      Authorization:'Bearer ' + key, 'Content-Type':'application/json',
      ...(tag ? {'If-Match':tag} : {'If-None-Match':'*'})
    }
  });
  assert.equal((await fetch(base + '/api/catalog', {method:'PUT'})).status, 401);
  assert.equal((await fetch(base + '/.catalog/catalog.json')).status, 404);
  const first = await put([{...item, stock:12}]);
  assert.equal(first.status, 200);
  const tag = first.headers.get('etag');
  assert.equal((await put([item])).headers.get('etag'), tag);
  assert.deepEqual(await (await fetch(base + '/menu.json')).json(), [item]);
  assert.equal((await put([{...item, price:null}], tag)).status, 400);
  const updated = [{...item, name:'Kare Sapi'}];
  assert.equal((await put(updated, tag)).status, 200);
  assert.equal((await put([], tag)).status, 412);
  await new Promise(resolve => server.close(resolve));
  await start();
  assert.deepEqual(await (await fetch(base + '/menu.json')).json(), updated);
});
