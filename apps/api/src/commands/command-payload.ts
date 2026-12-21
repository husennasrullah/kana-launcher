import { CommandType } from '@prisma/client';
import { ANDROID_PACKAGE_REGEX } from '../whitelist/dto/add-app.dto';

export const MAX_MESSAGE_LENGTH = 200;
export const MAX_EXTEND_MINUTES = 240;

export type CommandPayload = Record<string, string | number> | null;

/**
 * Memvalidasi dan menormalkan payload sesuai tipe command.
 * Mengembalikan payload bersih (hanya field yang dikenal) atau string pesan error.
 * Fungsi murni, tanpa dependensi framework, supaya mudah diuji.
 */
export function validateCommandPayload(
  type: CommandType,
  raw: unknown,
): { ok: true; payload: CommandPayload } | { ok: false; error: string } {
  const obj = isPlainObject(raw) ? raw : undefined;

  switch (type) {
    case CommandType.LOCK_NOW:
    case CommandType.UNLOCK:
      return { ok: true, payload: null };

    case CommandType.SEND_MESSAGE: {
      const message = typeof obj?.message === 'string' ? obj.message.trim() : '';
      if (!message) return { ok: false, error: 'payload.message wajib diisi' };
      if (message.length > MAX_MESSAGE_LENGTH) {
        return { ok: false, error: `payload.message maksimal ${MAX_MESSAGE_LENGTH} karakter` };
      }
      return { ok: true, payload: { message } };
    }

    case CommandType.EXTEND_TIME: {
      const minutes = obj?.minutes;
      if (
        typeof minutes !== 'number' ||
        !Number.isInteger(minutes) ||
        minutes < 1 ||
        minutes > MAX_EXTEND_MINUTES
      ) {
        return {
          ok: false,
          error: `payload.minutes harus bilangan bulat 1-${MAX_EXTEND_MINUTES}`,
        };
      }
      return { ok: true, payload: { minutes } };
    }

    case CommandType.BLOCK_APP: {
      const packageName = obj?.packageName;
      if (typeof packageName !== 'string' || !ANDROID_PACKAGE_REGEX.test(packageName)) {
        return { ok: false, error: 'payload.packageName tidak valid' };
      }
      return { ok: true, payload: { packageName } };
    }

    default:
      return { ok: false, error: 'commandType tidak dikenal' };
  }
}

function isPlainObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}
