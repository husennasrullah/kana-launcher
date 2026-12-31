import { CommandsService } from './commands.service';

describe('Command acknowledgement', () => {
  const updateMany = jest.fn().mockResolvedValue({ count: 1 });
  const service = new CommandsService(
    { remoteCommand: { updateMany } } as never,
    { touchLastSeen: jest.fn() } as never,
    {} as never,
  );

  it('retains the execution day even when confirmation arrives later', async () => {
    const executedAt = '2025-12-23T16:59:59Z';
    await service.acknowledgeCommand('child', 'id', { status: 'EXECUTED', executedAt });
    expect(updateMany).toHaveBeenLastCalledWith({
      where: { childDeviceId: 'child', id: 'id', status: { in: ['PENDING', 'DELIVERED'] } },
      data: { status: 'EXECUTED', executedAt: new Date(executedAt) },
    });
  });

  it('does not count rejected commands as executed', async () => {
    await service.acknowledgeCommand('child', 'id', { status: 'FAILED' });
    expect(updateMany).toHaveBeenLastCalledWith(expect.objectContaining({
      data: { status: 'FAILED', executedAt: null },
    }));
  });
});

describe('Local unlock report', () => {
  const build = (newer: unknown) => {
    const findFirst = jest.fn().mockResolvedValue(newer);
    const create = jest.fn().mockResolvedValue({});
    const service = new CommandsService(
      { remoteCommand: { findFirst, create } } as never,
      { touchLastSeen: jest.fn() } as never,
      {} as never,
    );
    return { service, findFirst, create };
  };

  it('records an executed UNLOCK when no newer lock command exists', async () => {
    const { service, findFirst, create } = build(null);
    await service.recordLocalUnlock('child', 7);
    expect(findFirst).toHaveBeenCalledWith(expect.objectContaining({
      where: { childDeviceId: 'child', commandType: { in: ['LOCK_NOW', 'UNLOCK'] }, sequence: { gt: 7 } },
    }));
    expect(create).toHaveBeenCalledWith({
      data: expect.objectContaining({
        childDeviceId: 'child', commandType: 'UNLOCK', status: 'EXECUTED', payload: { source: 'DEVICE_PIN' },
      }),
    });
  });

  it('ignores a late report when the parent already sent a newer lock or unlock', async () => {
    const { service, create } = build({ id: 'newer' });
    await service.recordLocalUnlock('child', 7);
    expect(create).not.toHaveBeenCalled();
  });
});
