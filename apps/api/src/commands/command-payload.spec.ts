import { CommandType } from '@prisma/client';
import { MAX_EXTEND_MINUTES, MAX_MESSAGE_LENGTH, validateCommandPayload } from './command-payload';

describe('validateCommandPayload', () => {
  it.each([CommandType.LOCK_NOW, CommandType.UNLOCK])('%s tidak butuh payload', (type) => {
    expect(validateCommandPayload(type, undefined)).toEqual({ ok: true, payload: null });
    expect(validateCommandPayload(type, { junk: 1 })).toEqual({ ok: true, payload: null });
  });

  describe('SEND_MESSAGE', () => {
    it('menerima pesan dan men-trim', () => {
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, { message: '  Makan dulu  ' })).toEqual({
        ok: true,
        payload: { message: 'Makan dulu' },
      });
    });

    it('menolak pesan kosong, bukan string, atau payload hilang', () => {
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, { message: '   ' }).ok).toBe(false);
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, { message: 5 }).ok).toBe(false);
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, undefined).ok).toBe(false);
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, []).ok).toBe(false);
    });

    it('menolak pesan lebih dari batas, menerima tepat di batas', () => {
      const max = 'a'.repeat(MAX_MESSAGE_LENGTH);
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, { message: max }).ok).toBe(true);
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, { message: max + 'a' }).ok).toBe(false);
    });

    it('membuang field yang tidak dikenal', () => {
      expect(validateCommandPayload(CommandType.SEND_MESSAGE, { message: 'hi', extra: 'x' })).toEqual({
        ok: true,
        payload: { message: 'hi' },
      });
    });
  });

  describe('EXTEND_TIME', () => {
    it('menerima bilangan bulat 1..batas', () => {
      expect(validateCommandPayload(CommandType.EXTEND_TIME, { minutes: 1 }).ok).toBe(true);
      expect(validateCommandPayload(CommandType.EXTEND_TIME, { minutes: MAX_EXTEND_MINUTES }).ok).toBe(true);
    });

    it.each([0, -5, MAX_EXTEND_MINUTES + 1, 1.5, '30', null, NaN])('menolak minutes = %p', (minutes) => {
      expect(validateCommandPayload(CommandType.EXTEND_TIME, { minutes }).ok).toBe(false);
    });

    it('menolak payload hilang', () => {
      expect(validateCommandPayload(CommandType.EXTEND_TIME, undefined).ok).toBe(false);
    });
  });

  describe('BLOCK_APP', () => {
    it('menerima package name yang valid', () => {
      expect(validateCommandPayload(CommandType.BLOCK_APP, { packageName: 'com.google.android.youtube' })).toEqual({
        ok: true,
        payload: { packageName: 'com.google.android.youtube' },
      });
    });

    it.each(['', 'youtube', 'com..youtube', 'com.you tube', 123, undefined])(
      'menolak packageName = %p',
      (packageName) => {
        expect(validateCommandPayload(CommandType.BLOCK_APP, { packageName }).ok).toBe(false);
      },
    );
  });

  it('menolak tipe command yang tidak dikenal', () => {
    expect(validateCommandPayload('NOPE' as CommandType, {}).ok).toBe(false);
  });
});
