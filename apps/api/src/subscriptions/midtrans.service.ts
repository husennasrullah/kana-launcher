import {
  BadGatewayException,
  Injectable,
  Logger,
  ServiceUnavailableException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { isValidMidtransSignature } from './midtrans-signature';

const SNAP_URL_SANDBOX = 'https://app.sandbox.midtrans.com/snap/v1/transactions';
const SNAP_URL_PRODUCTION = 'https://app.midtrans.com/snap/v1/transactions';
const REQUEST_TIMEOUT_MS = 10_000;

export interface SnapTransactionParams {
  orderId: string;
  grossAmount: number;
  itemId: string;
  itemName: string;
  customerName: string;
  customerEmail: string;
}

export interface SnapTransactionResult {
  token: string;
  redirectUrl: string;
}

/**
 * Pembungkus tipis REST API Midtrans Snap. Memakai fetch bawaan Node 20,
 * tanpa SDK, karena hanya satu endpoint yang dipanggil.
 */
@Injectable()
export class MidtransService {
  private readonly logger = new Logger(MidtransService.name);

  constructor(private readonly config: ConfigService) {}

  async createSnapTransaction(params: SnapTransactionParams): Promise<SnapTransactionResult> {
    const serverKey = this.requireServerKey();
    const url =
      this.config.get<string>('MIDTRANS_IS_PRODUCTION') === 'true'
        ? SNAP_URL_PRODUCTION
        : SNAP_URL_SANDBOX;

    let response: Response;
    try {
      response = await fetch(url, {
        method: 'POST',
        headers: {
          'content-type': 'application/json',
          accept: 'application/json',
          authorization: `Basic ${Buffer.from(`${serverKey}:`).toString('base64')}`,
        },
        body: JSON.stringify({
          transaction_details: { order_id: params.orderId, gross_amount: params.grossAmount },
          item_details: [
            { id: params.itemId, price: params.grossAmount, quantity: 1, name: params.itemName },
          ],
          customer_details: { first_name: params.customerName, email: params.customerEmail },
          // Transaksi yang tidak dibayar kedaluwarsa sendiri -> notifikasi "expire"
          expiry: { unit: 'hours', duration: 24 },
        }),
        signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
      });
    } catch (e) {
      this.logger.error(`Midtrans tidak dapat dihubungi: ${String(e)}`);
      throw new BadGatewayException('Layanan pembayaran tidak dapat dihubungi');
    }

    const body = (await response.json().catch(() => null)) as
      | { token?: string; redirect_url?: string; error_messages?: string[] }
      | null;

    if (!response.ok || !body?.token || !body.redirect_url) {
      this.logger.error(
        `Midtrans menolak transaksi (HTTP ${response.status}): ${JSON.stringify(body?.error_messages ?? body)}`,
      );
      throw new BadGatewayException('Gagal membuat transaksi pembayaran');
    }

    return { token: body.token, redirectUrl: body.redirect_url };
  }

  isValidSignature(
    provided: string,
    orderId: string,
    statusCode: string,
    grossAmount: string,
  ): boolean {
    return isValidMidtransSignature(
      provided,
      orderId,
      statusCode,
      grossAmount,
      this.requireServerKey(),
    );
  }

  /** Tidak dicek saat boot agar aplikasi tetap jalan tanpa kunci (mis. dev); gagal saat dipakai. */
  private requireServerKey(): string {
    const key = this.config.get<string>('MIDTRANS_SERVER_KEY');
    if (!key) {
      throw new ServiceUnavailableException('Pembayaran belum dikonfigurasi');
    }
    return key;
  }
}
