(async () => {
  const local = location.protocol === 'file:' || ['localhost', '127.0.0.1'].includes(location.hostname);
  const api = local ? 'http://127.0.0.1:3999' : location.hostname === 'kanakids.senlabs.web.id' ? location.origin : 'https://api.kidslaunch.id';
  try {
    const response = await fetch(api + '/subscription/prices', { cache: 'no-store' });
    if (!response.ok) return;
    const { data } = await response.json();
    const json = document.querySelector('script[type="application/ld+json"]');
    const schema = JSON.parse(json.textContent);
    const app = schema['@graph'].find(entry => entry['@type'] === 'SoftwareApplication');
    const rupiah = new Intl.NumberFormat('id-ID');
    for (const row of document.querySelectorAll('.plan-price[data-plan]')) {
      const amount = data?.[row.dataset.plan];
      if (!Number.isSafeInteger(amount) || amount <= 0) continue;
      const price = document.createElement('strong');
      price.textContent = 'Rp' + rupiah.format(amount);
      const period = document.createElement('span');
      period.textContent = '/ 30 hari';
      row.replaceChildren(price, ' ', period);
      const name = row.closest('.plan').querySelector('h3').textContent;
      app.offers.push({ '@type': 'Offer', name: name + ' (30 hari)', price: String(amount), priceCurrency: 'IDR' });
    }
    json.textContent = JSON.stringify(schema);
  } catch {
    // Keep the prices written in index.html when offline.
  }
})();
