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
