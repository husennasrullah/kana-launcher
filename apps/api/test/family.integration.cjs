// Runs inside the isolated schema created by missions.integration.cjs.
const assert = require('node:assert/strict');
const { FamilyService } = require('../src/family/family.service');
const { DevicesService } = require('../src/devices/devices.service');
const { CommandsService } = require('../src/commands/commands.service');
const { ScreenTimeService } = require('../src/screen-time/screen-time.service');
module.exports = async function familyChecks(db, owner, x, y, missions) {
  const family = new FamilyService(db);
  const devices = new DevicesService(db);
  const rules = new ScreenTimeService(db, devices);
  const messages = [];
  const commands = new CommandsService(db, devices, {
    sendData: async (_, data) => {
      messages.push(data);
      return { ok: true };
    },
  });
  const create = (name) =>
    db.user.create({ data: { name, email: name + '@example.com', passwordHash: 'unused' } });
  const b = await create('second'),
    c = await create('third');
  const device = x.id,
    actor = owner.id;
  await assert.rejects(family.invite(actor, device, 'VIEWER'), { status: 403 });
  await db.user.update({
    where: { id: actor },
    data: { subscriptionTier: 'FAMILY', subscriptionExpiresAt: new Date(Date.now() + 3600000) },
  });
  const invite = async (id, who, role) => {
    const ticket = await family.invite(actor, id, role);
    assert.deepEqual(await family.claim(who, ticket.code, true), { role });
    await family.claim(who, ticket.code, false);
    await assert.rejects(family.claim(c.id, ticket.code, false), { status: 400 });
    await assert.rejects(family.detail(who, id), { status: 404 });
    return (await family.detail(actor, id)).invites[0].id;
  };
  const a = await invite(device, b.id, 'VIEWER');
  await family.confirm(actor, device, a);
  const member = (await family.detail(actor, device)).members[0];
  assert.equal((await family.list(b.id)).length, 1);
  await assert.rejects(rules.getRules(b.id, y.id), { status: 404 });
  await rules.getRules(b.id, device);
  await assert.rejects(devices.removeDevice(b.id, device), { status: 404 });
  const edit = () =>
    rules.upsertRule(b.id, device, 2, { allowedFrom: '08:00', allowedUntil: '17:00', totalDailyLimitMinutes: 60 });
  await assert.rejects(edit(), { status: 403 });
  await assert.rejects(
    missions.board(b.id, device, { kind: 'create', input: { title: 'X', days: [], minutes: 0 } }),
    { status: 403 },
  );
  const other = await invite(y.id, c.id, 'CAREGIVER');
  await assert.rejects(family.confirm(actor, y.id, other), { status: 409 });
  await family.manage(actor, device, member.id, 'CAREGIVER');
  await assert.rejects(edit(), { status: 403 });
  await commands.getPendingCommands(device, true);
  await edit();
  assert.equal((await rules.getRules(actor, device)).find((r) => r.dayOfWeek === 2).totalDailyLimitMinutes, 60);
  await db.childDevice.update({ where: { id: device }, data: { fcmToken: 'mock' } });
  await commands.sendCommand(b, device, { commandType: 'LOCK_NOW' });
  assert.deepEqual(messages, [{ event: 'COMMAND_AVAILABLE', deviceId: device }]);
  assert.equal((await commands.getPendingCommands(device, true)).length, 1);
  await family.manage(actor, device, member.id);
  assert.equal((await commands.getPendingCommands(device, true)).length, 0);
  await assert.rejects(edit(), { status: 404 });
  const again = await invite(device, b.id, 'CAREGIVER');
  const races = await Promise.allSettled([
    family.confirm(actor, device, again),
    family.confirm(actor, y.id, other),
  ]);
  assert.equal(races.filter((r) => r.status === 'fulfilled').length, 1);
  await db.user.update({ where: { id: actor }, data: { subscriptionExpiresAt: new Date(0) } });
  assert.deepEqual(await family.list(b.id), []);
  assert.deepEqual(await family.list(c.id), []);
  console.log('Family access, tier, races, commands and revoke OK');
};
