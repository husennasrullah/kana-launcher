import { UsageStatsService } from './usage-stats.service';

describe('Parent usage summary', () => {
  afterEach(() => jest.useRealTimers());

  it('counts confirmed extensions within the WIB day, independently of the command list limit', async () => {
    jest.useFakeTimers().setSystemTime(new Date('2026-12-22T17:00:01Z'));
    const findMany = jest.fn().mockResolvedValue([
      ...Array.from({ length: 21 }, () => ({ payload: { minutes: 15 } })),
      { payload: null },
      { payload: { minutes: -30 } },
    ]);
    const prisma = {
      $queryRaw: jest.fn().mockResolvedValue([{ day: '2026-12-23', packageName: 'example.reader', seconds: 60 }]),
      remoteCommand: { findMany },
      missionDay: { aggregate: jest.fn().mockResolvedValue({ _sum: { bonus: 5 } }) },
      whitelistedApp: { findMany: jest.fn().mockResolvedValue([]) },
      appIcon: { findMany: jest.fn().mockResolvedValue([{ packageName: 'example.reader', data: 'icon' }]) },
    };
    const devices = { readable: jest.fn().mockResolvedValue({tier:'FREE'}) };
    const service = new UsageStatsService(prisma as never, devices as never, {} as never);
    const report = await service.getUsageSummary(
      { id: 'parent', email: 'parent@example.com', name: 'Parent', subscriptionTier: 'FREE' },
      'child',
      {},
    );
    expect(findMany).toHaveBeenCalledWith({
      where: {
        childDeviceId: 'child',
        commandType: 'EXTEND_TIME',
        status: 'EXECUTED',
        executedAt: { gte: new Date('2026-12-22T17:00:00Z'), lt: new Date('2026-12-23T17:00:00Z') },
      },
      select: { payload: true },
    });
    expect(report.extraMinutesToday).toBe(320);
    expect(report.icons).toEqual({ 'example.reader': 'icon' });
  });
});

it('confirms a retry even when all usage events were already stored', async () => {
  const createMany = jest.fn().mockResolvedValue({ count: 0 });
  const prisma = { usageEvent: { createMany }, screenTimeRule: { findUnique: jest.fn() } };
  const service = new UsageStatsService(prisma as never, { touchLastSeen: jest.fn() } as never, {} as never);
  const result = await service.syncUsage('child', { events: [{
    eventId: '100:1', packageName: 'example.reader', durationSeconds: 5,
    eventType: 'APP_CLOSE', timestamp: '2025-01-01T00:00:00Z',
  }] });
  expect(createMany).toHaveBeenCalledWith({
    data: [expect.objectContaining({ childDeviceId: 'child', eventId: '100:1' })],
    skipDuplicates: true,
  });
  expect(result.accepted).toBe(1);
});
