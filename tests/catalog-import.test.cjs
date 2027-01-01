const assert = require('node:assert/strict');
const {mkdtemp, readFile, writeFile, rm} = require('node:fs/promises');
const {tmpdir} = require('node:os');
const {join} = require('node:path');
const test = require('node:test');
const {importMenu} = require('../tools/import-menu.cjs');

test('imports only public fields and leaves the old catalog on invalid input', async () => {
  const folder = await mkdtemp(join(tmpdir(), 'bu-mega-menu-'));
  try {
    const source = join(folder, 'export.json');
    const destination = join(folder, 'menu.json');
    const photo = 'data:image/jpeg;base64,/9j/2Q==';
    const item = {id:'seed-0', name:'Kare Baru', price:17000, active:true, photo};
    await writeFile(source, JSON.stringify([{...item, stock:2, privateNote:'internal'}]));
    assert.equal(await importMenu(source, destination), 1);
    assert.deepEqual(JSON.parse(await readFile(destination, 'utf8')), [item]);
    await writeFile(source, JSON.stringify([{...item, price:null}]));
    await assert.rejects(importMenu(source, destination));
    assert.deepEqual(JSON.parse(await readFile(destination, 'utf8')), [item]);
  } finally {
    await rm(folder, {recursive:true, force:true});
  }
});
