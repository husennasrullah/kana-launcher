// From apps/api: node -r dotenv/config -r ts-node/register test/promo.integration.cjs
const assert = require('node:assert/strict');
const { randomUUID } = require('node:crypto');
const { execFileSync } = require('node:child_process');
const { PrismaClient } = require('@prisma/client');
const { SubscriptionsService } = require('../src/subscriptions/subscriptions.service');

async function run() {
  const url = new URL(process.env.DATABASE_URL);
  assert(['localhost', '127.0.0.1'].includes(url.hostname));
  const schema = 'promo_test_' + randomUUID().replaceAll('-', '');
  const admin = new PrismaClient();
  url.searchParams.set('schema', schema);
  const db = new PrismaClient({ datasourceUrl: url.href });
  await admin.$executeRawUnsafe(`CREATE SCHEMA "${schema}"`);
  try {
    execFileSync('node_modules/.bin/prisma', ['migrate', 'deploy'], {
      env: { ...process.env, DATABASE_URL: url.href },
      stdio: 'inherit',
    });
    const service = new SubscriptionsService(db, {});
    const user = (n, extra = {}) =>
      db.user.create({ data: { email: `u${n}@example.com`, passwordHash: 'x', name: 'U' + n, ...extra } });
    // SQL seperti di docs/panduan/kode-coba-gratis.md
    await db.$executeRawUnsafe(`INSERT INTO promo_codes (code, quota) VALUES ('KANA-COBA', 2)`);
    await db.$executeRawUnsafe(`INSERT INTO promo_codes (code, quota, "expiresAt") VALUES ('LAMA', 5, now() - interval '1 day')`);

    const [a, b, c, d] = await Promise.all([1, 2, 3, 4].map((n) => user(n)));
    const before = Date.now();
    const r = await service.redeemPromo(a.id, '  kana-coba ');
    assert.equal(r.tier, 'PREMIUM');
    const days = (r.expiresAt.getTime() - before) / 86400000;
    assert(days > 6.99 && days < 7.01, String(days));
    const saved = await db.user.findUniqueOrThrow({ where: { id: a.id } });
    assert.equal(saved.subscriptionTier, 'PREMIUM');

    await assert.rejects(service.redeemPromo(a.id, 'KANA-COBA'), { status: 409 }); // paket sudah aktif
    await db.user.update({ where: { id: a.id }, data: { subscriptionExpiresAt: new Date(0) } });
    await assert.rejects(service.redeemPromo(a.id, 'KANA-COBA'), { status: 409 }); // sekali per akun
    await assert.rejects(service.redeemPromo(b.id, 'TIDAKADA'), { status: 404 });
    await assert.rejects(service.redeemPromo(b.id, 'LAMA'), { status: 400 });

    // Sisa kuota 1, dua akun berebut bersamaan: tepat satu yang berhasil.
    const results = await Promise.allSettled([service.redeemPromo(b.id, 'KANA-COBA'), service.redeemPromo(c.id, 'KANA-COBA')]);
    assert.equal(results.filter((x) => x.status === 'fulfilled').length, 1);
    const lost = results.find((x) => x.status === 'rejected');
    assert.equal(lost.reason.status, 409);
    await assert.rejects(service.redeemPromo(d.id, 'KANA-COBA'), { status: 409 }); // kuota habis
    const row = await db.promoCode.findUniqueOrThrow({ where: { code: 'KANA-COBA' } });
    assert.equal(row.redeemedCount, 2);
    assert.equal(await db.promoRedemption.count(), 2);
    assert.equal((await db.user.findUniqueOrThrow({ where: { id: d.id } })).subscriptionTier, 'FREE');
    console.log('Promo integration OK');
  } finally {
    await db.$disconnect();
    await admin.$executeRawUnsafe(`DROP SCHEMA "${schema}" CASCADE`);
    await admin.$disconnect();
  }
}
run().catch((e) => {
  console.error(e);
  process.exitCode = 1;
});
