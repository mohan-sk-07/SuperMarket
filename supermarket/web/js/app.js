'use strict';
/* FreshMart front end: talks to the Java REST API under /api. No frameworks needed. */

const $ = (s, el = document) => el.querySelector(s);
const view = $('#view'), dlg = $('#dlg');
const money = n => '₹' + Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const r2 = v => Math.round(v * 100) / 100;
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmtTime = iso => new Date(iso.replace(/(\.\d{3})\d+/, '$1'))
  .toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' });

async function api(path, method = 'GET', body) {
  const res = await fetch('/api/' + path, {
    method, headers: { 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Request failed');
  return data;
}

let toastTimer;
function toast(msg, bad = false) {
  const t = $('#toast');
  t.textContent = msg; t.className = 'show' + (bad ? ' bad' : '');
  clearTimeout(toastTimer); toastTimer = setTimeout(() => t.className = '', 3200);
}

/* ---------------------------------------------------------------- state */
const state = { products: [], categories: [], counters: [], counter: null, carts: {}, cat: 'All', q: '' };
const inv = { q: '', cat: '' };
const prod = id => state.products.find(p => p.id === id);
const cart = () => (state.carts[state.counter] ||= { items: [], customer: '', pay: 'Cash' });

async function loadData() {
  const [products, categories, counters] = await Promise.all([api('products'), api('categories'), api('counters')]);
  Object.assign(state, { products, categories, counters });
  if (!counters.find(c => c.id === state.counter)) state.counter = counters.length ? counters[0].id : null;
}

/* Same discount rules as the Java classes, used only to preview the bill.
   The server recalculates everything when the sale is completed. */
const bulkPct = q => (q >= 20 ? 5 : q >= 10 ? 3 : 0);
const slabPct = a => (a >= 6000 ? 8 : a >= 3000 ? 5 : a >= 1000 ? 2 : 0);

function calc(c) {
  let gross = 0, disc = 0, gst = 0, total = 0; const lines = [];
  for (const l of c.items) {
    const p = prod(l.id); if (!p) continue;
    const pct = Math.min(90, p.effectiveDiscount + bulkPct(l.qty));
    const g = r2(p.price * l.qty), d = r2(g * pct / 100), tax = r2((g - d) * p.gstPercent / 100), t = r2(g - d + tax);
    lines.push({ p, qty: l.qty, pct, total: t });
    gross += g; disc += d; gst += tax; total += t;
  }
  const billPct = slabPct(total), billDisc = r2(total * billPct / 100);
  return { lines, gross: r2(gross), disc: r2(disc), gst: r2(gst), billPct, billDisc, payable: r2(total - billDisc) };
}

/* -------------------------------------------------------------- dialogs */
function openDialog(html) { dlg.innerHTML = html; dlg.showModal(); }

function receiptHTML(b) {
  return `<div class="print-area"><div class="receipt">
    <h3>FreshMart</h3>
    <div class="sub">Bill ${esc(b.id)}<br>${esc(b.counterName)}, cashier ${esc(b.cashier)}<br>${fmtTime(b.time)}</div>
    <div>Customer: ${esc(b.customer)}</div><hr>
    ${b.items.map(i => `<div class="rline"><span class="nm">${esc(i.name)}</span><span class="amt">${money(i.total)}</span>
      <span class="meta">${money(i.unitPrice)} × ${i.quantity}${i.discountPercent ? ', ' + i.discountPercent + '% off' : ''}</span></div>`).join('')}
    <hr><div class="totals">
      <div><span>Subtotal</span><span>${money(b.subtotal)}</span></div>
      <div><span>Item discounts</span><span>-${money(b.itemDiscount)}</span></div>
      <div><span>GST</span><span>${money(b.gst)}</span></div>
      <div><span>Basket discount (${b.billDiscountPercent}%)</span><span>-${money(b.billDiscount)}</span></div>
      <div class="grand"><span>Total</span><span>${money(b.total)}</span></div>
      <div><span>Paid by</span><span>${esc(b.paymentMode)}</span></div></div>
    <hr><div class="sub">Thank you for shopping with us</div></div></div>
    <div class="form-actions"><button class="btn" data-close>Close</button><button class="btn primary" onclick="window.print()">Print bill</button></div>`;
}

/* ------------------------------------------------------------------ pages */
const pages = {};

pages.billing = async () => {
  await loadData();
  view.innerHTML = `<div class="head"><div><h1>Billing</h1><p>Each counter keeps its own open bill, so you can switch tabs between customers.</p></div></div>
    <div class="pos"><section>
      <input id="q" type="search" placeholder="Search products by name or ID" aria-label="Search products" value="${esc(state.q)}">
      <div class="chips" id="chips"></div><div class="grid" id="grid"></div></section>
      <aside class="receipt-wrap"><div class="tabs" id="tabs"></div><div class="receipt" id="receipt"></div></aside></div>`;
  $('#q').oninput = e => { state.q = e.target.value; drawGrid(); };
  drawChips(); drawGrid(); drawTabs(); drawReceipt();
};

function drawChips() {
  $('#chips').innerHTML = ['All', ...state.categories.map(c => c.name)]
    .map(n => `<button class="chip ${state.cat === n ? 'on' : ''}" data-act="chip" data-name="${esc(n)}">${esc(n)}</button>`).join('');
}

function drawGrid() {
  const q = state.q.toLowerCase();
  const list = state.products.filter(p => (state.cat === 'All' || p.category === state.cat) &&
    (p.name.toLowerCase().includes(q) || p.id.toLowerCase().includes(q)));
  $('#grid').innerHTML = list.length ? list.map(p => `<button class="item" data-act="add" data-id="${p.id}" ${p.stock < 1 ? 'disabled' : ''}>
      <b>${esc(p.name)}</b>
      <small class="${p.lowStock ? 'low' : ''}">${p.stock < 1 ? 'Out of stock' : p.stock + ' in stock'}</small>
      ${p.effectiveDiscount > 0 ? `<span class="badge tag">${p.effectiveDiscount}% off${p.daysToExpiry <= 2 ? ', expires soon' : ''}</span>` : ''}
      <span class="price">${money(p.price)}</span></button>`).join('') : '<div class="empty">No products match your search.</div>';
}

function drawTabs() {
  $('#tabs').innerHTML = state.counters.map(c => {
    const n = (state.carts[c.id]?.items || []).length;
    return `<button class="tab ${c.id === state.counter ? 'on' : ''}" data-act="tab" data-id="${c.id}">${esc(c.name)}${n ? `<i>${n}</i>` : ''}</button>`;
  }).join('');
}

function drawReceipt() {
  const c = cart(), t = calc(c), counter = state.counters.find(x => x.id === state.counter);
  $('#receipt').innerHTML = `<h3>FreshMart</h3>
    <div class="sub">${esc(counter?.name)}<br>Cashier ${esc(counter?.cashier)}</div>
    <input id="cust" placeholder="Customer name (optional)" value="${esc(c.customer)}" style="font-family:Figtree,sans-serif"><hr>
    ${t.lines.length ? t.lines.map(l => `<div class="rline"><span class="nm">${esc(l.p.name)}</span><span class="amt">${money(l.total)}</span>
      <span class="meta">${money(l.p.price)} × ${l.qty}${l.pct ? ', ' + l.pct + '% off' : ''}</span>
      <span class="step"><button data-act="dec" data-id="${l.p.id}" aria-label="Decrease quantity">−</button><span>${l.qty}</span>
      <button data-act="inc" data-id="${l.p.id}" aria-label="Increase quantity">+</button>
      <button data-act="rm" data-id="${l.p.id}" aria-label="Remove item">×</button></span></div>`).join('')
      : '<div class="empty">Tap a product to start this bill.</div>'}
    <hr><div class="totals">
      <div><span>Subtotal</span><span>${money(t.gross)}</span></div>
      <div><span>Item discounts</span><span>-${money(t.disc)}</span></div>
      <div><span>GST</span><span>${money(t.gst)}</span></div>
      <div><span>Basket discount (${t.billPct}%)</span><span>-${money(t.billDisc)}</span></div>
      <div class="grand"><span>Total</span><span>${money(t.payable)}</span></div></div>
    <div class="seg">${['Cash', 'Card', 'UPI'].map(m => `<button class="${c.pay === m ? 'on' : ''}" data-act="pay" data-mode="${m}">${m}</button>`).join('')}</div>
    <div class="actions"><button class="btn" data-act="clear">Clear</button>
      <button class="btn primary" data-act="checkout" ${t.lines.length ? '' : 'disabled'}>Complete sale</button></div>`;
  $('#cust').oninput = e => { c.customer = e.target.value; };
}

function changeQty(id, delta) {
  const c = cart(), p = prod(id), l = c.items.find(x => x.id === id), next = (l ? l.qty : 0) + delta;
  if (next <= 0) c.items = c.items.filter(x => x.id !== id);
  else if (next > p.stock) return toast(`Only ${p.stock} of ${p.name} in stock`, true);
  else if (l) l.qty = next; else c.items.push({ id, qty: next });
  drawReceipt(); drawTabs();
}

async function checkout() {
  const c = cart();
  try {
    const bill = await api('bills', 'POST', {
      counterId: state.counter, customer: c.customer, paymentMode: c.pay,
      items: c.items.map(l => ({ productId: l.id, quantity: l.qty }))
    });
    delete state.carts[state.counter];
    await loadData();
    openDialog(receiptHTML(bill));
    toast('Sale completed: ' + bill.id);
  } catch (e) { toast(e.message, true); await loadData(); }
  drawGrid(); drawTabs(); drawReceipt();
}

/* ---- inventory ---- */
pages.inventory = async () => {
  await loadData();
  view.innerHTML = `<div class="head"><div><h1>Inventory</h1><p>Manage products, categories and stock levels.</p></div>
    <div class="row"><button class="btn" data-act="newCat">New category</button><button class="btn primary" data-act="newProduct">Add product</button></div></div>
    <div class="panel"><div class="row" style="margin-bottom:12px">
      <input class="grow" id="iq" type="search" placeholder="Search products" aria-label="Search products" value="${esc(inv.q)}">
      <select id="ic" style="width:220px" aria-label="Filter by category"><option value="">All categories</option>
        ${state.categories.map(c => `<option ${inv.cat === c.name ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}</select></div>
      <div class="scroll"><table class="tbl"><thead><tr><th>Product</th><th>Category</th><th class="num">Price</th><th class="num">Discount</th>
      <th class="num">GST</th><th class="num">Stock</th><th>Expiry</th><th></th></tr></thead><tbody id="rows"></tbody></table></div></div>`;
  $('#iq').oninput = e => { inv.q = e.target.value; drawInventory(); };
  $('#ic').onchange = e => { inv.cat = e.target.value; drawInventory(); };
  drawInventory();
};

function drawInventory() {
  const q = inv.q.toLowerCase();
  const list = state.products.filter(p => (!inv.cat || p.category === inv.cat) && (p.name.toLowerCase().includes(q) || p.id.toLowerCase().includes(q)));
  $('#rows').innerHTML = list.length ? list.map(p => `<tr><td><b>${esc(p.name)}</b><br><span class="id">${p.id}, ${p.type}</span></td>
    <td>${esc(p.category)}</td><td class="num">${money(p.price)}</td>
    <td class="num">${p.effectiveDiscount}%</td><td class="num">${p.gstPercent}%</td>
    <td class="num">${p.stock} ${p.lowStock ? '<span class="badge warn">Low</span>' : ''}</td>
    <td>${p.expiryDate ? esc(p.expiryDate) + (p.daysToExpiry <= 2 ? ' <span class="badge warn">Soon</span>' : '') : '<span class="muted">None</span>'}</td>
    <td style="white-space:nowrap"><button class="btn sm" data-act="stock" data-id="${p.id}">Add stock</button>
      <button class="btn sm" data-act="edit" data-id="${p.id}">Edit</button>
      <button class="btn sm danger" data-act="del" data-id="${p.id}">Delete</button></td></tr>`).join('')
    : '<tr><td colspan="8" class="empty">No products found. Use "Add product" to create one.</td></tr>';
}

function productForm(p) {
  const v = p || { name: '', category: state.categories[0]?.name, price: '', discountPercent: 0, reorderLevel: 10 };
  openDialog(`<h2>${p ? 'Edit product' : 'Add product'}</h2><form id="f" class="form">
    <div class="full"><label for="n">Product name</label><input id="n" name="name" required value="${esc(v.name)}"></div>
    <div><label for="c">Category</label><select id="c" name="category">${state.categories.map(c => `<option ${c.name === v.category ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}</select>
      <div class="hint">GST comes from the category.</div></div>
    <div><label for="pr">Price (₹)</label><input id="pr" name="price" type="number" min="0" step="0.01" required value="${v.price}"></div>
    <div><label for="d">Discount %</label><input id="d" name="discountPercent" type="number" min="0" max="90" step="0.5" value="${v.discountPercent}"></div>
    <div><label for="r">Reorder level</label><input id="r" name="reorderLevel" type="number" min="0" value="${v.reorderLevel}"></div>
    ${p ? '' : '<div><label for="s">Opening stock</label><input id="s" name="stock" type="number" min="0" value="0"></div>'}
    <div><label for="e">Expiry date</label><input id="e" name="expiryDate" type="date" value="${p?.expiryDate || ''}">
      <div class="hint">Leave empty for packaged items.</div></div>
    <div class="form-actions"><button type="button" class="btn" data-close>Cancel</button><button class="btn primary">${p ? 'Save changes' : 'Add product'}</button></div></form>`);
  $('#f').onsubmit = async e => {
    e.preventDefault();
    try {
      await api(p ? 'products/' + p.id : 'products', p ? 'PUT' : 'POST', Object.fromEntries(new FormData(e.target)));
      dlg.close(); toast(p ? 'Product updated' : 'Product added'); await pages.inventory();
    } catch (err) { toast(err.message, true); }
  };
}

/* ---- dashboard ---- */
const hbars = (rows, label, value, fmt) => {
  const max = Math.max(1, ...rows.map(value));
  return rows.length ? rows.map(r => `<div class="hbar"><div class="top"><span>${esc(label(r))}</span><b>${fmt(value(r))}</b></div>
    <div class="track"><i style="width:${value(r) / max * 100}%"></i></div></div>`).join('') : '<div class="empty">No sales yet. Complete a bill to see numbers here.</div>';
};

pages.dashboard = async () => {
  const s = await api('reports');
  const max = Math.max(1, ...s.daily.map(d => d.sales));
  view.innerHTML = `<div class="head"><div><h1>Dashboard</h1><p>Sales, counters and stock at a glance.</p></div></div>
    <div class="tiles">
      <div class="tile key"><span>Sales today</span><b>${money(s.todaySales)}</b></div>
      <div class="tile"><span>Bills today</span><b>${s.todayBills}</b></div>
      <div class="tile"><span>Total sales</span><b>${money(s.totalSales)}</b></div>
      <div class="tile"><span>Items sold</span><b>${s.itemsSold}</b></div>
      <div class="tile"><span>Discounts given</span><b>${money(s.discountsGiven)}</b></div>
      <div class="tile"><span>Stock value</span><b>${money(s.stockValue)}</b></div></div>
    <div class="cols">
      <div class="panel"><h2>Last 7 days</h2><div class="bars">${s.daily.map(d => `<div><span>${Math.round(d.sales)}</span>
        <i style="height:${d.sales / max * 72}%"></i><span>${new Date(d.date + 'T00:00').toLocaleDateString('en-IN', { weekday: 'short' })}</span></div>`).join('')}</div></div>
      <div class="panel"><h2>Sales by counter</h2>${hbars(s.counters, c => c.name + ' (' + c.cashier + ')', c => c.sales, money)}</div>
      <div class="panel"><h2>Sales by category</h2>${hbars(s.categories, c => c.name, c => c.sales, money)}</div>
      <div class="panel"><h2>Top selling products</h2>${s.topProducts.length ? `<ul class="list">${s.topProducts.map(t => `<li><span>${esc(t.name)}</span><b>${t.quantity} sold</b></li>`).join('')}</ul>` : '<div class="empty">Nothing sold yet.</div>'}</div>
      <div class="panel"><h2>Needs restocking</h2>${s.lowStock.length ? `<ul class="list">${s.lowStock.map(p => `<li><span>${esc(p.name)}</span><span class="badge warn">${p.stock} left</span></li>`).join('')}</ul>` : '<div class="empty">All products are above their reorder level.</div>'}</div>
    </div>`;
};

/* ---- sales history ---- */
const sales = { bills: [], counter: '', q: '' };
const salesFiltered = () => sales.bills.filter(b => (!sales.counter || String(b.counterId) === sales.counter) &&
  (b.id.toLowerCase().includes(sales.q) || b.customer.toLowerCase().includes(sales.q)));

pages.sales = async () => {
  const [bills, counters] = await Promise.all([api('bills'), api('counters')]);
  sales.bills = bills;
  view.innerHTML = `<div class="head"><div><h1>Sales history</h1><p>Every completed bill from every counter. Select a row to see the receipt.</p></div>
    <button class="btn" data-act="csv">Export CSV</button></div><div class="panel"><div class="row" style="margin-bottom:12px">
      <input class="grow" id="sq" type="search" placeholder="Search by bill ID or customer" aria-label="Search bills">
      <select id="sc" style="width:200px" aria-label="Filter by counter"><option value="">All counters</option>
        ${counters.map(c => `<option value="${c.id}">${esc(c.name)}</option>`).join('')}</select></div>
      <div class="scroll"><table class="tbl"><thead><tr><th>Bill</th><th>Time</th><th>Counter</th><th>Customer</th><th>Payment</th><th class="num">Total</th></tr></thead>
      <tbody id="brows"></tbody></table></div></div>`;
  sales.q = ''; sales.counter = '';
  $('#sq').oninput = e => { sales.q = e.target.value.toLowerCase(); drawBills(); };
  $('#sc').onchange = e => { sales.counter = e.target.value; drawBills(); };
  drawBills();
};

function drawBills() {
  const list = salesFiltered();
  $('#brows').innerHTML = list.length ? list.map(b => `<tr class="click" data-act="bill" data-id="${b.id}"><td class="id">${b.id}</td><td>${fmtTime(b.time)}</td>
    <td>${esc(b.counterName)}</td><td>${esc(b.customer)}</td><td>${esc(b.paymentMode)}</td><td class="num">${money(b.total)}</td></tr>`).join('')
    : '<tr><td colspan="6" class="empty">No bills yet. Completed sales will appear here.</td></tr>';
}

function exportCsv() {
  const rows = [['Bill', 'Time', 'Counter', 'Cashier', 'Customer', 'Payment', 'Items', 'Subtotal', 'Discounts', 'GST', 'Total']];
  salesFiltered().forEach(b => rows.push([b.id, b.time, b.counterName, b.cashier, b.customer, b.paymentMode,
    b.items.reduce((n, i) => n + i.quantity, 0), b.subtotal, r2(b.itemDiscount + b.billDiscount), b.gst, b.total]));
  const csv = rows.map(r => r.map(x => '"' + String(x).replace(/"/g, '""') + '"').join(',')).join('\n');
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv' }));
  a.download = 'sales-report.csv'; a.click();
}

/* ---- counters ---- */
pages.counters = async () => {
  const s = await api('reports');
  view.innerHTML = `<div class="head"><div><h1>Counters</h1><p>Billing counters and their cashiers. Add a counter when the store gets busy.</p></div>
    <button class="btn primary" data-act="newCounter">Add counter</button></div>
    <div class="ccards">${s.counters.map(c => `<div class="panel"><h2>${esc(c.name)}</h2><p class="muted" style="margin:4px 0 14px">Cashier ${esc(c.cashier)}</p>
      <b>${money(c.sales)}</b><p class="muted" style="margin:2px 0 14px">${c.bills} bill(s)</p>
      <button class="btn sm" data-act="openCounter" data-id="${c.id}">Open billing</button></div>`).join('')}</div>`;
};

/* ----------------------------------------------------------- click router */
const actions = {
  chip: d => { state.cat = d.name; drawChips(); drawGrid(); },
  add: d => changeQty(d.id, 1), inc: d => changeQty(d.id, 1), dec: d => changeQty(d.id, -1),
  rm: d => { const c = cart(); c.items = c.items.filter(x => x.id !== d.id); drawReceipt(); drawTabs(); },
  tab: d => { state.counter = +d.id; drawTabs(); drawReceipt(); },
  pay: d => { cart().pay = d.mode; drawReceipt(); },
  clear: () => { delete state.carts[state.counter]; drawReceipt(); drawTabs(); },
  checkout,
  newProduct: () => productForm(null),
  edit: d => productForm(prod(d.id)),
  del: async d => {
    if (!confirm('Delete ' + prod(d.id).name + ' from inventory?')) return;
    try { await api('products/' + d.id, 'DELETE'); toast('Product deleted'); await pages.inventory(); } catch (e) { toast(e.message, true); }
  },
  stock: d => {
    openDialog(`<h2>Add stock</h2><p class="muted" style="margin-top:-8px">${esc(prod(d.id).name)}: ${prod(d.id).stock} in stock</p>
      <form id="f" class="form"><div class="full"><label for="qty">Units received</label><input id="qty" name="quantity" type="number" min="1" required autofocus></div>
      <div class="form-actions"><button type="button" class="btn" data-close>Cancel</button><button class="btn primary">Add stock</button></div></form>`);
    $('#f').onsubmit = async e => {
      e.preventDefault();
      try { await api(`products/${d.id}/stock`, 'POST', { quantity: +$('#qty').value }); dlg.close(); toast('Stock updated'); await pages.inventory(); }
      catch (err) { toast(err.message, true); }
    };
  },
  newCat: () => {
    openDialog(`<h2>New category</h2><form id="f" class="form"><div class="full"><label for="cn">Category name</label><input id="cn" name="name" required></div>
      <div class="full"><label for="cg">GST %</label><input id="cg" name="gstPercent" type="number" min="0" max="28" step="0.5" value="5"></div>
      <div class="form-actions"><button type="button" class="btn" data-close>Cancel</button><button class="btn primary">Add category</button></div></form>`);
    $('#f').onsubmit = async e => {
      e.preventDefault();
      try { await api('categories', 'POST', Object.fromEntries(new FormData(e.target))); dlg.close(); toast('Category added'); await pages.inventory(); }
      catch (err) { toast(err.message, true); }
    };
  },
  bill: async d => { try { openDialog(receiptHTML(await api('bills/' + d.id))); } catch (e) { toast(e.message, true); } },
  csv: exportCsv,
  openCounter: d => { state.counter = +d.id; location.hash = 'billing'; },
  newCounter: () => {
    openDialog(`<h2>Add counter</h2><form id="f" class="form"><div class="full"><label for="cnm">Counter name</label><input id="cnm" name="name" placeholder="Counter 4"></div>
      <div class="full"><label for="ccs">Cashier name</label><input id="ccs" name="cashier" required></div>
      <div class="form-actions"><button type="button" class="btn" data-close>Cancel</button><button class="btn primary">Add counter</button></div></form>`);
    $('#f').onsubmit = async e => {
      e.preventDefault();
      try { await api('counters', 'POST', Object.fromEntries(new FormData(e.target))); dlg.close(); toast('Counter added'); await pages.counters(); }
      catch (err) { toast(err.message, true); }
    };
  }
};

function onClick(e) {
  if (e.target.closest('[data-close]')) return dlg.close();
  const el = e.target.closest('[data-act]');
  if (el && actions[el.dataset.act]) actions[el.dataset.act](el.dataset);
}
view.addEventListener('click', onClick);
dlg.addEventListener('click', onClick);

/* ------------------------------------------------------------------ router */
async function route() {
  const name = Object.prototype.hasOwnProperty.call(pages, location.hash.slice(1)) ? location.hash.slice(1) : 'billing';
  document.querySelectorAll('#nav a').forEach(a => a.classList.toggle('on', a.dataset.page === name));
  try { await pages[name](); }
  catch (e) {
    view.innerHTML = `<div class="panel empty">Cannot reach the server. Make sure the Java backend is running, then refresh.<br><span class="id">${esc(e.message)}</span></div>`;
  }
}
window.addEventListener('hashchange', route);
route();
