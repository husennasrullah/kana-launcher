import { Injectable, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import * as admin from 'firebase-admin';

export interface FcmSendResult {
  /** true jika FCM menerima pesan. */
  ok: boolean;
  /** true jika token sudah tidak berlaku dan sebaiknya dibuang dari DB. */
  tokenInvalid?: boolean;
}

const INVALID_TOKEN_CODES = new Set([
  'messaging/registration-token-not-registered',
  'messaging/invalid-registration-token',
]);

@Injectable()
export class FcmService {
  private readonly logger = new Logger(FcmService.name);
  private messaging: admin.messaging.Messaging | null = null;
  private initAttempted = false;

  constructor(private readonly config: ConfigService) {}

  /**
   * Kirim pesan data-only ke satu device. Prioritas tinggi supaya sampai
   * walau HP dalam mode doze. Tidak pernah melempar: kegagalan FCM dikembalikan
   * sebagai hasil, karena command sudah tersimpan dan bisa diambil lewat polling.
   */
  async sendData(token: string, data: Record<string, string>): Promise<FcmSendResult> {
    return this.send({ token, data, android: { priority: 'high' } });
  }

  /** Kirim notifikasi tampilan ke device orang tua. */
  async sendNotification(
    token: string,
    title: string,
    body: string,
    data: Record<string, string> = {},
  ): Promise<FcmSendResult> {
    return this.send({
      token,
      notification: { title, body },
      data,
      android: { priority: 'high' },
    });
  }

  private async send(message: admin.messaging.Message): Promise<FcmSendResult> {
    const messaging = this.getMessaging();
    if (!messaging) return { ok: false };

    try {
      await messaging.send(message);
      return { ok: true };
    } catch (e) {
      const code = (e as { code?: string }).code;
      if (code && INVALID_TOKEN_CODES.has(code)) {
        return { ok: false, tokenInvalid: true };
      }
      this.logger.warn(`Gagal mengirim FCM: ${code ?? (e as Error).message}`);
      return { ok: false };
    }
  }

  /** Inisialisasi sekali saja; null jika kredensial tidak ada/rusak. */
  private getMessaging(): admin.messaging.Messaging | null {
    if (this.messaging) return this.messaging;
    if (this.initAttempted) return null;
    this.initAttempted = true;

    const raw = this.config.get<string>('FIREBASE_SERVICE_ACCOUNT_JSON');
    if (!raw) {
      this.logger.warn('FIREBASE_SERVICE_ACCOUNT_JSON kosong; pengiriman FCM dinonaktifkan');
      return null;
    }

    try {
      const credential = admin.credential.cert(JSON.parse(raw));
      const app = admin.apps.length ? admin.app() : admin.initializeApp({ credential });
      this.messaging = app.messaging();
      return this.messaging;
    } catch (e) {
      this.logger.error(
        `Kredensial Firebase tidak valid; pengiriman FCM dinonaktifkan: ${(e as Error).message}`,
      );
      return null;
    }
  }
}
