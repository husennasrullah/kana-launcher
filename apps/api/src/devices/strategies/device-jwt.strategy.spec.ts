import { UnauthorizedException } from '@nestjs/common';
import { DEVICE_REMOVED, DeviceJwtStrategy } from './device-jwt.strategy';

describe('DeviceJwtStrategy.validate', () => {
  const findUnique = jest.fn();
  const findRemoved = jest.fn().mockResolvedValue(null);
  const strategy = new DeviceJwtStrategy(
    { getOrThrow: () => 'secret' } as never,
    { childDevice: { findUnique }, removedDevice: { findUnique: findRemoved } } as never,
  );
  const codeOf = async (payload: unknown) => {
    const error = await strategy.validate(payload as never).catch((e: UnauthorizedException) => e);
    expect(error).toBeInstanceOf(UnauthorizedException);
    return ((error as UnauthorizedException).getResponse() as { code?: string }).code;
  };

  it('device aktif diterima', async () => {
    findUnique.mockResolvedValue({ id: 'd1', parentUserId: 'u1', isActive: true });
    await expect(strategy.validate({ sub: 'd1', type: 'device' })).resolves.toEqual({
      deviceId: 'd1',
      parentUserId: 'u1',
    });
  });

  it('hanya device yang dihapus orang tua yang mendapat DEVICE_REMOVED', async () => {
    findUnique.mockResolvedValue({ id: 'd1', parentUserId: 'u1', isActive: false });
    expect(await codeOf({ sub: 'd1', type: 'device' })).toBe(DEVICE_REMOVED);

    findUnique.mockResolvedValue(null);
    expect(await codeOf({ sub: 'd1', type: 'device' })).toBeUndefined();
    expect(await codeOf({ sub: 'd1', type: 'user' })).toBeUndefined();
  });

  it('device yang terhapus bersama akun orang tua juga mendapat DEVICE_REMOVED', async () => {
    findUnique.mockResolvedValue(null);
    findRemoved.mockResolvedValueOnce({ id: 'd1' });
    expect(await codeOf({ sub: 'd1', type: 'device' })).toBe(DEVICE_REMOVED);
  });
});
