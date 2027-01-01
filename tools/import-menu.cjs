'use strict';

const {readFile, mkdtemp, writeFile, rename, rm, stat} = require('node:fs/promises');
const {dirname, join, resolve} = require('node:path');
const {validateMenu} = require('../web/app.js');

// Validate the same schema used by the website before replacing the catalog.
async function importMenu(source, destination) {
  if ((await stat(source)).size > 25_000_000) throw new Error('Berkas katalog terlalu besar.');
  const menu = validateMenu(JSON.parse(await readFile(source, 'utf8')));
  const publicItems = menu.map(({id, name, price, active, photo}) => ({id, name, price, active, photo}));
  const staging = await mkdtemp(join(dirname(destination), '.catalog-'));
  try {
    const file = join(staging, 'menu.json');
    await writeFile(file, JSON.stringify(publicItems, null, 2) + '\n', {flag:'wx'});
    await rename(file, destination);
  } finally {
    await rm(staging, {recursive:true, force:true});
  }
  return publicItems.length;
}

if (require.main === module) {
  if (process.argv.length !== 3) {
    console.error('Gunakan: node tools/import-menu.cjs /lokasi/menu.json');
    process.exitCode = 2;
  } else {
    importMenu(process.argv[2], resolve(__dirname, '../web/menu.json')).then(
      count => console.log(`Katalog lokal diperbarui: ${count} menu.`),
      error => { console.error(error.message); process.exitCode = 1; });
  }
}
module.exports = {importMenu};
