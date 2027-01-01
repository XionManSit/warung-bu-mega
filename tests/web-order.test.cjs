const assert = require('node:assert/strict');
const test = require('node:test');
const {validateMenu, orderDraft} = require('../web/app.js');
const seeded = require('../web/menu.json');

test('unpriced seeded menu remains visible without an order link', () => {
  assert.equal(validateMenu(seeded).length, 8);
  assert.equal(orderDraft(seeded, new Map()).url, null);
  assert.throws(() => orderDraft(seeded, new Map([['nasi-sapi', 1]])));
});
test('priced entries form a WhatsApp draft without sending', () => {
  const item = {id:'sample', name:'Kare & nasi', price:15000, active:true};
  const order = orderDraft(validateMenu([item]), new Map([['sample', 2]]));
  assert.equal(order.total, 30000);
  const url = new URL(order.url);
  assert.equal(url.pathname, '/6285161685851');
  assert.match(url.searchParams.get('text'), /Kare & nasi × 2/);
});
test('rejects duplicate IDs, active unpriced entries and oversized quantity', () => {
  assert.throws(() => validateMenu([seeded[0], seeded[0]]));
  assert.throws(() => validateMenu([{...seeded[0], active:true}]));
  const item = {...seeded[0], active:true, price:15000};
  assert.throws(() => orderDraft([item], new Map([[item.id, 100]])));
});
test('catalog accepts exported JPEG and rejects untrusted image sources', () => {
  const item = {...seeded[0], photo:'data:image/jpeg;base64,/9j/2Q=='};
  assert.equal(validateMenu([item])[0].photo, item.photo);
  for (const photo of ['javascript:alert(1)', 'data:image/svg+xml;base64,PHN2Zz4=', 'https://example.com/photo.jpg']) {
    assert.throws(() => validateMenu([{...item, photo}]));
  }
});
