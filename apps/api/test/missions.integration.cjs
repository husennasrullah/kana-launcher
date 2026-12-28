// From apps/api: node -r dotenv/config -r ts-node/register test/missions.integration.cjs
const assert = require('node:assert/strict');
const { randomUUID } = require('node:crypto');
const { execFileSync } = require('node:child_process');
const { PrismaClient } = require('@prisma/client');
const { MissionsService } = require('../src/missions/missions.service');
const { localDayOfWeek } = require('../src/common/utils/local-time');

async function httpChecks(db, user, device) {
  const { Test } = require('@nestjs/testing');
  const { ValidationPipe } = require('@nestjs/common');
  const { ConfigService } = require('@nestjs/config');
  const { JwtService } = require('@nestjs/jwt');
  const request = require('supertest');
  const { PrismaService } = require('../src/common/prisma/prisma.service');
  const { JwtStrategy } = require('../src/auth/strategies/jwt.strategy');
  const { DeviceJwtStrategy } = require('../src/devices/strategies/device-jwt.strategy');
  const { ResponseInterceptor } = require('../src/common/interceptors/response.interceptor');
  const { NotificationsService } = require('../src/notifications/notifications.service');
  const { MissionsController, ChildMissionsController } = require('../src/missions/missions.controller');
  const keys = { JWT_SECRET: randomUUID(), JWT_DEVICE_SECRET: randomUUID() };
  const test = await Test.createTestingModule({
    controllers: [MissionsController, ChildMissionsController],
    providers: [
      MissionsService,
      JwtStrategy,
      DeviceJwtStrategy,
      { provide: PrismaService, useValue: db },
      { provide: ConfigService, useValue: { getOrThrow: (key) => keys[key] } },
      { provide: NotificationsService, useValue: { notifyMission: async () => {} } },
    ],
  }).compile();
  const app = test.createNestApplication();
  app.useGlobalPipes(
    new ValidationPipe({
      whitelist: true,
      forbidNonWhitelisted: true,
      transform: true,
      transformOptions: { enableImplicitConversion: true },
    }),
  );
  app.useGlobalInterceptors(new ResponseInterceptor());
  await app.init();
  try {
    const client = request(app.getHttpServer());
    const jwt = new JwtService();
    const parent = 'Bearer ' + jwt.sign({ sub: user.id }, { secret: keys.JWT_SECRET });
    const child =
      'Bearer ' + jwt.sign({ sub: device.id, type: 'device' }, { secret: keys.JWT_DEVICE_SECRET });
    const path = '/devices/' + device.id + '/missions';
    await client.get(path).set('Authorization', child).expect(401);
    await client.get('/device/missions/today').set('Authorization', parent).expect(401);
    await client
      .post(path)
      .set('Authorization', parent)
      .send({ title: '  ', days: [8], minutes: 20 })
      .expect(400);
    const created = await client
      .post(path)
      .set('Authorization', parent)
      .send({ title: 'Baca buku', days: [0, 1, 2, 3, 4, 5, 6], minutes: 0 })
      .expect(201);
    const item = created.body.data.items[0];
    const list = await client.get('/device/missions/today').set('Authorization', child).expect(200);
    assert.equal(list.body.data.items[0].id, item.id);
    const submit = '/device/missions/' + item.id + '/submit';
    await client.post(submit).set('Authorization', child).send({ revision: 0, bonus: 15 }).expect(400);
    await client.post(submit).set('Authorization', child).send({ revision: 0 }).expect(201);
    const result = await client
      .post(path + '/' + item.id + '/decision')
      .set('Authorization', parent)
      .send({ revision: 1, action: 'APPROVE' })
      .expect(201);
    assert.equal(result.body.data.stars, 1);
    await client
      .delete(path + '/' + item.missionId)
      .set('Authorization', parent)
      .expect(200);
    console.log('Mission HTTP OK');
  } finally {
    await app.close();
  }
}

async function run() {
  const url = new URL(process.env.DATABASE_URL);
  assert(['localhost', '127.0.0.1'].includes(url.hostname));
  const schema = 'mission_test_' + randomUUID().replaceAll('-', '');
  const admin = new PrismaClient();
  url.searchParams.set('schema', schema);
  const db = new PrismaClient({ datasourceUrl: url.href });
  await admin.$executeRawUnsafe(`CREATE SCHEMA "${schema}"`);
  try {
    execFileSync('node_modules/.bin/prisma', ['migrate', 'deploy'], {
      env: { ...process.env, DATABASE_URL: url.href },
      stdio: 'inherit',
    });
    const user = await db.user.create({
      data: {
        email: 'parent@example.com',
        passwordHash: 'unused',
        name: 'Test',
      },
    });
    const device = await db.childDevice.create({ data: { parentUserId: user.id, deviceName: 'Test' } });
    let notifications = 0;
    const service = new MissionsService(db, { notifyMission: async () => notifications++ });
    const board = (change) => service.board(user.id, device.id, change);
    const create = (title) => board({ kind: 'create', input: { title, minutes: 15, days: [] } });
    assert.equal((await board()).enabled, false);
    await assert.rejects(create('Free'), { status: 403 });
    await assert.rejects(service.board('other', device.id), { status: 404 });
    await db.user.update({
      where: { id: user.id },
      data: {
        subscriptionTier: 'PREMIUM',
        subscriptionExpiresAt: new Date(Date.now() + 86400000),
      },
    });
    const httpDevice = await db.childDevice.create({ data: { parentUserId: user.id, deviceName: 'HTTP' } });
    await httpChecks(db, user, httpDevice);
    await assert.rejects(create('No rule'), { status: 400 });
    await db.screenTimeRule.create({
      data: {
        childDeviceId: device.id,
        dayOfWeek: localDayOfWeek(new Date()),
        totalDailyLimitMinutes: 60,
        allowedFrom: '00:00',
        allowedUntil: '23:59',
      },
    });
    for (let i = 0; i < 5; i++) await create('Task ' + i);
    await assert.rejects(create('Overflow'), { status: 400 });
    const [first, second, third] = (await board()).items;
    const submit = (revision) => board({ kind: 'submit', id: first.id, revision });
    await Promise.all([submit(0), submit(0)]);
    assert.equal(notifications, 1);
    const decide = (id, revision, action = 'APPROVE') =>
      board({ kind: 'decide', id, input: { revision, action } });
    await decide(first.id, 1, 'RETRY');
    await assert.rejects(submit(0), { status: 409 });
    await submit(2);
    await Promise.all([decide(first.id, 3), decide(first.id, 3), decide(second.id, 0), decide(third.id, 0)]);
    const result = await board();
    assert.equal(result.stars, 3);
    assert.equal(result.bonus, result.timeAvailable ? 30 : 0);
    assert.equal(result.history.length, 3);
    await board({ kind: 'archive', id: first.missionId });
    assert.equal((await board()).stars, 3);
    await assert.rejects(create('Archived overflow'), { status: 400 });
    await db.missionDay.update({ where: { id: first.id }, data: { date: '2000-01-01' } });
    await assert.rejects(decide(first.id, 4), { status: 404 });
    assert.equal((await board()).stars, 3);
    await db.user.update({ where: { id: user.id }, data: { subscriptionExpiresAt: new Date(0) } });
    assert.equal((await board()).enabled, false);
    await assert.rejects(submit(1), { status: 403 });
    console.log('Mission integration OK');
    await require('./family.integration.cjs')(db,user,device,httpDevice,service);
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
