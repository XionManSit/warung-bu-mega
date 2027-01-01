'use strict';

const rupiah = new Intl.NumberFormat('id-ID', {style:'currency', currency:'IDR', maximumFractionDigits:0});
const whatsapp = 'https://wa.me/6285161685851';

function validateMenu(value) {
  if (!Array.isArray(value) || value.length > 100) throw new Error('Menu tidak valid');
  const seen = new Set();
  for (const item of value) {
    if (!item || typeof item.id !== 'string' || !/^[a-z0-9-]{1,60}$/.test(item.id)
        || seen.has(item.id) || typeof item.name !== 'string' || !item.name.trim()
        || item.name.length > 100 || typeof item.active !== 'boolean'
        || (item.price !== null && (!Number.isInteger(item.price) || item.price < 1 || item.price > 1e9))
        || (item.photo !== undefined && (typeof item.photo !== 'string'
            || item.photo.length > 240023 || !/^data:image\/jpeg;base64,[A-Za-z0-9+/]+={0,2}$/.test(item.photo)))
        || (item.active && item.price === null)) throw new Error('Data menu tidak valid');
    seen.add(item.id);
  }
  return value;
}

function orderDraft(menu, cart) {
  const lines = menu.filter(item => item.active && cart.has(item.id)).map(item => {
    const quantity = cart.get(item.id);
    if (!Number.isInteger(quantity) || quantity < 1 || quantity > 99) throw new Error('Jumlah tidak valid');
    return {name:item.name, quantity, subtotal:item.price * quantity};
  });
  if (lines.length !== cart.size) throw new Error('Menu pesanan berubah');
  const total = lines.reduce((sum, item) => sum + item.subtotal, 0);
  const text = ['Halo Warung Bu Mega, saya ingin pesan:',
    ...lines.map(item => `${item.name} × ${item.quantity} — ${rupiah.format(item.subtotal)}`),
    `Perkiraan total ${rupiah.format(total)}. Mohon konfirmasi ketersediaan.`].join('\n');
  return {lines, total, url: lines.length ? `${whatsapp}?text=${encodeURIComponent(text)}` : null};
}

function firebaseItems(value) {
  if (!value || !Number.isInteger(value.count)) throw new Error('Katalog belum tersedia');
  const items = value.items ?? [];
  if (!Array.isArray(items) || items.length !== value.count) throw new Error('Katalog tidak lengkap');
  return validateMenu(items);
}

async function readCatalog() {
  if (new URLSearchParams(location.search).get('katalog') !== 'firebase') {
    const response = await fetch('./menu.json', {cache:'no-cache'});
    if (!response.ok) throw new Error('Menu tidak tersedia');
    return validateMenu(await response.json());
  }
  const url = 'https://bumega-230d6-default-rtdb.asia-southeast1.firebasedatabase.app/catalog.json';
  const cache = await caches.open('warung-firebase-public-v1');
  let response;
  try {
    response = await fetch(url, {credentials:'omit', cache:'no-cache'});
  } catch (error) {
    const saved = await cache.match(url);
    if (!saved) throw error;
    return firebaseItems(await saved.json());
  }
  if (!response.ok) throw new Error('Katalog tidak dapat dibaca');
  const items = firebaseItems(await response.clone().json());
  await cache.put(url, response);
  return items;
}

async function start() {
  const status = document.querySelector('#status');
  const menuElement = document.querySelector('#menu');
  const cartElement = document.querySelector('#cart');
  const totalElement = document.querySelector('#total');
  const order = document.querySelector('#order');
  const cart = new Map();
  let menu = [];
  let loading = false;
  const search = document.querySelector('#search');
  function filterRows() {
    const query = search.value.trim().toLocaleLowerCase('id');
    let count = 0;
    for (const row of menuElement.children) {
      row.hidden = !row.dataset.name.includes(query);
      if (!row.hidden) count++;
    }
    document.querySelector('#empty').hidden = count > 0 || !query;
  }
  search.addEventListener('input', filterRows);

  function button(label, action) {
    const node = document.createElement('button');
    node.type = 'button';
    node.textContent = label;
    node.addEventListener('click', action);
    return node;
  }

  function update(id, delta) {
    const amount = Math.min(99, (cart.get(id) ?? 0) + delta);
    if (amount > 0) cart.set(id, amount);
    else cart.delete(id);
    render();
  }

  function render() {
    const draft = orderDraft(menu, cart);
    cartElement.replaceChildren(...menu.filter(item => cart.has(item.id)).map(item => {
      const row = document.createElement('li');
      row.textContent = `${item.name} × ${cart.get(item.id)}`;
      row.append(button('Kurangi', () => update(item.id, -1)));
      return row;
    }));
    totalElement.textContent = draft.lines.length ? `Perkiraan total ${rupiah.format(draft.total)}` : 'Keranjang kosong.';
    order.hidden = !draft.url || !navigator.onLine;
    if (order.hidden) order.removeAttribute('href');
    else order.href = draft.url;
    status.textContent = !navigator.onLine ? 'Offline. Pesanan bisa disiapkan, lalu dibuka di WhatsApp saat online.'
      : menu.some(item => item.active) ? ''
      : 'Harga dan ketersediaan dikonfirmasi langsung oleh warung.';
  }

  async function refresh() {
    if (loading) return;
    loading = true;
    try {
      const latest = await readCatalog();
      const changed = [...cart.keys()].filter(id => {
        const before = menu.find(item => item.id === id);
        const after = latest.find(item => item.id === id);
        return !after?.active || before.price !== after.price || before.name !== after.name;
      });
      changed.forEach(id => cart.delete(id));
      menu = latest;
      menuElement.replaceChildren(...menu.map(item => {
        const row = document.createElement('li');
        const info = document.createElement('div');
        info.className = 'menu-item-info';
        row.dataset.name = item.name.toLocaleLowerCase('id');
        if (item.photo) {
          const image = document.createElement('img');
          image.src = item.photo;
          image.alt = '';
          image.loading = 'lazy';
          image.width = 80;
          image.height = 80;
          info.append(image);
        }
        else {
          const illustration = document.createElement('div');
          illustration.className = /teh|jeruk|kopi|susu/i.test(item.name) ? 'drink' : 'curry';
          illustration.setAttribute('aria-hidden', 'true');
          info.append(illustration);
        }
        const label = document.createElement('strong');
        label.textContent = item.name;
        info.append(label);
        const price = document.createElement('span');
        price.textContent = item.price === null ? 'Tanya harga' : rupiah.format(item.price);
        info.append(price);
        row.append(info);
        if (item.active) row.append(button('Tambah', () => update(item.id, 1)));
        else if (item.price !== null) row.append('Habis');
        return row;
      }));
      filterRows();
      render();
      if (changed.length) status.textContent = 'Menu berubah. Pilih ulang item yang dihapus dari keranjang.';
    } catch {
      status.textContent = 'Pembaruan gagal. Periksa koneksi atau hubungi warung.';
    } finally {
      loading = false;
    }
  }
  window.addEventListener('online', refresh);
  window.addEventListener('offline', render);
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible' && navigator.onLine) refresh();
  });
  document.querySelector('#refresh').addEventListener('click', refresh);
  await refresh();
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('./sw.js').catch(() => {});
}

if (typeof document !== 'undefined') start();
if (typeof module !== 'undefined') module.exports = {validateMenu, orderDraft, firebaseItems};
