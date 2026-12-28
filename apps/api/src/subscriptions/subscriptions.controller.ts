import {
  BadRequestException,
  Body,
  Controller,
  Get,
  Header,
  Headers,
  HttpCode,
  HttpStatus,
  Post,
  RawBodyRequest,
  Req,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { Request } from 'express';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { RateLimit } from '../common/rate-limit/rate-limit.decorator';
import { CreateSubscriptionDto } from './dto/create-subscription.dto';
import { RedeemPromoDto } from './dto/redeem-promo.dto';
import { SubscriptionsService } from './subscriptions.service';

@ApiTags('Subscriptions')
@Controller('subscription')
export class SubscriptionsController {
  constructor(private readonly subscriptions: SubscriptionsService) {}

  @Get('prices')
  @Header('Cache-Control', 'no-store')
  @ApiOperation({ summary: 'Harga paket 30 hari dalam rupiah' })
  prices() {
    return this.subscriptions.getPrices();
  }

  @Get()
  @Header('Cache-Control', 'no-store')
  @ApiBearerAuth('JWT')
  @UseGuards(JwtAuthGuard)
  @ApiOperation({ summary: 'Status paket aktif' })
  get(@CurrentUser() user: AuthUser) {
    return this.subscriptions.getActiveSubscription(user.id);
  }

  @Post('create')
  @ApiBearerAuth('JWT')
  @UseGuards(JwtAuthGuard)
  @ApiOperation({ summary: 'Buat pembayaran QRIS SumoPod; buka redirectUrl di WebView' })
  create(@CurrentUser() user: AuthUser, @Body() dto: CreateSubscriptionDto) {
    return this.subscriptions.createTransaction(user, dto.plan, dto.expectedPrice);
  }

  @Post('redeem')
  @RateLimit({ by: 'ip', limit: 10, windowSeconds: 600 })
  @ApiBearerAuth('JWT')
  @UseGuards(JwtAuthGuard)
  @ApiOperation({ summary: 'Tukar kode coba gratis Premium (7 hari, sekali per akun)' })
  redeem(@CurrentUser() user: AuthUser, @Body() dto: RedeemPromoDto) {
    return this.subscriptions.redeemPromo(user.id, dto.code);
  }

  /**
   * Dipanggil SumoPod. Tanpa JWT; keasliannya dijamin signature atas body mentah.
   * Body bukan DTO karena field-nya bisa bertambah dan ValidationPipe global memakai forbidNonWhitelisted.
   */
  @Post('webhook')
  @HttpCode(HttpStatus.OK)
  @ApiOperation({ summary: 'Webhook pembayaran SumoPod (tanpa auth, diverifikasi signature)' })
  webhook(
    @Req() request: RawBodyRequest<Request>,
    @Headers('svix-id') id: string | undefined,
    @Headers('svix-timestamp') timestamp: string | undefined,
    @Headers('svix-signature') signature: string | undefined,
    @Body() body: Record<string, unknown>,
  ) {
    if (!request.rawBody) throw new BadRequestException('Body kosong');
    return this.subscriptions.handleWebhook({ id, timestamp, signature }, request.rawBody, body);
  }
}
