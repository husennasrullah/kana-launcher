import { createHash, timingSafeEqual } from 'crypto';

/** signature_key Midtrans = SHA512(order_id + status_code + gross_amount + serverKey), hex. */
export function computeMidtransSignature(
  orderId: string,
  statusCode: string,
  grossAmount: string,
  serverKey: string,
): string {
  return createHash('sha512').update(orderId + statusCode + grossAmount + serverKey).digest('hex');
}

/** Perbandingan waktu-konstan. Panjang berbeda langsung dianggap tidak valid. */
export function isValidMidtransSignature(
  provided: string,
  orderId: string,
  statusCode: string,
  grossAmount: string,
  serverKey: string,
): boolean {
  const expected = Buffer.from(computeMidtransSignature(orderId, statusCode, grossAmount, serverKey));
  const actual = Buffer.from(provided);
  return expected.length === actual.length && timingSafeEqual(expected, actual);
}
