import { createHmac, timingSafeEqual } from 'crypto';

export interface WebhookHeaders {
  id?: string;
  timestamp?: string;
  /** Satu atau lebih `v1,<base64>` dipisah spasi; lebih dari satu selama rotasi secret. */
  signature?: string;
}

/** HMAC-SHA256 base64 dari `{id}.{timestamp}.{raw body}`; kunci = isi `whsec_...` yang di-decode base64. */
export function computeSumopodSignature(
  secret: string,
  id: string,
  timestamp: string,
  rawBody: Buffer,
): string {
  const key = Buffer.from(secret.replace(/^whsec_/, ''), 'base64');
  return createHmac('sha256', key).update(`${id}.${timestamp}.`).update(rawBody).digest('base64');
}

/**
 * Umur timestamp sengaja tidak dibatasi: webhook boleh dikirim ulang manual dari dashboard, dan
 * memutar ulang event lama tidak berefek karena satu order hanya bisa aktif sekali.
 */
export function isValidSumopodSignature(
  secret: string,
  headers: WebhookHeaders,
  rawBody: Buffer,
): boolean {
  const { id, timestamp, signature } = headers;
  if (!id || !timestamp || !signature) return false;
  const expected = Buffer.from(computeSumopodSignature(secret, id, timestamp, rawBody));
  return signature.split(' ').some((entry) => {
    const [version, value] = entry.split(',');
    if (version !== 'v1' || !value) return false;
    const actual = Buffer.from(value);
    return actual.length === expected.length && timingSafeEqual(actual, expected);
  });
}
