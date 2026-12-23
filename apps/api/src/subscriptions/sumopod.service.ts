import {
  BadGatewayException,
  Injectable,
  Logger,
  ServiceUnavailableException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { isValidSumopodSignature, WebhookHeaders } from './sumopod-signature';

const API_SANDBOX = 'https://api-pay-sandbox.sumopod.com';
const API_LIVE = 'https://api-pay.sumopod.com';
const REQUEST_TIMEOUT_MS = 10_000;
const EXPIRES_IN_HOURS = 24; // batas maksimum SumoPod

/**
 * Ditangkap WebView Parent App untuk menutup halaman bayar; bukan bukti pembayaran. API SumoPod menolak
 * skema app (`myapp://`) walau docs membolehkan. `.invalid` tidak bisa didaftarkan siapa pun (RFC 2606).
 */
const RETURN_URL = 'https://kidslaunch-parent.invalid/payment';

export interface SumopodPayment {
  paymentId: string;
  paymentUrl: string;
}

/** Pembungkus tipis SumoPod Managed Payment. Hanya ada satu endpoint, jadi cukup fetch bawaan Node. */
@Injectable()
export class SumopodService {
  private readonly logger = new Logger(SumopodService.name);

  constructor(private readonly config: ConfigService) {}

  /** Nama dan email orang tua sengaja tidak dikirim; SumoPod tidak memintanya. */
  async createPayment(orderId: string, amount: number): Promise<SumopodPayment> {
    const apiKey = this.require('SUMOPOD_API_KEY');
    const base = this.config.get<string>('SUMOPOD_IS_PRODUCTION') === 'true' ? API_LIVE : API_SANDBOX;

    let response: Response;
    try {
      response = await fetch(`${base}/api/v1/payments`, {
        method: 'POST',
        headers: { 'content-type': 'application/json', 'x-api-key': apiKey },
        body: JSON.stringify({
          order_id: orderId,
          amount,
          currency: 'IDR',
          expires_in_hours: EXPIRES_IN_HOURS,
          success_return_url: `${RETURN_URL}/success`,
          cancel_return_url: `${RETURN_URL}/cancel`,
          payment_method_type_code: this.config.get<string>('SUMOPOD_PAYMENT_METHOD') || 'QRIS',
        }),
        signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
      });
    } catch (e) {
      this.logger.error(`SumoPod tidak dapat dihubungi: ${String(e)}`);
      throw new BadGatewayException('Layanan pembayaran tidak dapat dihubungi');
    }

    const body = (await response.json().catch(() => null)) as {
      payment_id?: string;
      payment_link_url?: string;
      message?: string;
      error?: string;
      details?: string;
    } | null;

    if (!response.ok || !body?.payment_id || !body.payment_link_url) {
      this.logger.error(
        `SumoPod menolak pembayaran (HTTP ${response.status}): ${body?.message ?? body?.error ?? 'respons tidak lengkap'} ${body?.details ?? ''}`,
      );
      throw new BadGatewayException('Gagal membuat transaksi pembayaran');
    }
    return { paymentId: body.payment_id, paymentUrl: body.payment_link_url };
  }

  isValidWebhook(headers: WebhookHeaders, rawBody: Buffer): boolean {
    return isValidSumopodSignature(this.require('SUMOPOD_WEBHOOK_SECRET'), headers, rawBody);
  }

  /** Tidak dicek saat boot agar aplikasi tetap jalan tanpa kunci (mis. dev); gagal saat dipakai. */
  private require(name: string): string {
    const value = this.config.get<string>(name);
    if (!value) {
      this.logger.error(`${name} belum diisi`);
      throw new ServiceUnavailableException('Pembayaran belum dikonfigurasi');
    }
    return value;
  }
}
