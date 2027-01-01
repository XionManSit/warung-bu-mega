const test = require('node:test');
const assert = require('node:assert/strict');
const {firebaseItems} = require('../web/app.js');

test('Firebase empty arrays may be absent', () => {
  assert.deepEqual(firebaseItems({count:0}), []);
  assert.throws(() => firebaseItems(null));
  assert.throws(() => firebaseItems({count:1}));
});

test('Firebase menu rejects inconsistent or malformed rows', () => {
  const sample = {id:'seed-1',name:'Kare',price:15000,active:true};
  assert.deepEqual(firebaseItems({count:1,items:[sample]}), [sample]);
  assert.throws(() => firebaseItems({count:2,items:[sample]}));
  assert.throws(() => firebaseItems({count:1,items:[{...sample,photo:'https://invalid'}]}));
});
