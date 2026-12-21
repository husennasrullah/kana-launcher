import { Body, Controller, Get, HttpCode, HttpStatus, Post, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { CreateSubscriptionDto } from './dto/create-subscription.dto';
import { SubscriptionsService } from './subscriptions.service';

@ApiTags('Subscriptions')
@Controller('subscription')
export class SubscriptionsController {
  constructor(private readonly subscriptions: SubscriptionsService) {}

  @Get()
  @ApiBearerAuth('JWT')
  @UseGuards(JwtAuthGuard)
  @ApiOperation({ summary: 'Status paket aktif' })
  get(@CurrentUser() user: AuthUser) {
    return this.subscriptions.getActiveSubscription(user.id);
  }

  @Post('create')
  @ApiBearerAuth('JWT')
  @UseGuards(JwtAuthGuard)
  @ApiOperation({ summary: 'Buat transaksi Midtrans Snap; buka redirectUrl/snapToken di WebView' })
  create(@CurrentUser() user: AuthUser, @Body() dto: CreateSubscriptionDto) {
    return this.subscriptions.createTransaction(user, dto.plan);
  }

  /**
   * Dipanggil Midtrans. Tanpa JWT; keasliannya dijamin signature_key.
   * Body diterima apa adanya (bukan DTO) karena Midtrans mengirim banyak field yang bisa berubah,
   * dan ValidationPipe global memakai forbidNonWhitelisted.
   */
  @Post('webhook')
  @HttpCode(HttpStatus.OK)
  @ApiOperation({ summary: 'Notifikasi pembayaran Midtrans (tanpa auth, diverifikasi signature)' })
  webhook(@Body() body: Record<string, unknown>) {
    return this.subscriptions.handleWebhook(body);
  }
}
