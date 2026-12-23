import { Body, Controller, Get, HttpCode, HttpStatus, Patch, Post, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { DeviceUser } from '../devices/devices.types';
import { BlockedAttemptDto } from './dto/blocked-attempt.dto';
import { RegisterParentTokenDto } from './dto/register-parent-token.dto';
import { NotificationsService } from './notifications.service';

@ApiTags('Notifications')
@ApiBearerAuth('JWT')
@Controller()
export class NotificationsController {
  constructor(private readonly notifications: NotificationsService) {}

  @Get('users/me/notifications')
  @UseGuards(JwtAuthGuard)
  list(@CurrentUser() user: AuthUser) {
    return this.notifications.list(user.id);
  }

  @Patch('users/me/fcm-token')
  @HttpCode(HttpStatus.OK)
  @UseGuards(JwtAuthGuard)
  @ApiOperation({ summary: 'Parent App: daftarkan FCM token untuk menerima notifikasi' })
  async registerParentToken(@CurrentUser() user: AuthUser, @Body() dto: RegisterParentTokenDto) {
    await this.notifications.registerParentToken(user.id, dto.fcmToken);
    return null;
  }

  @Post('device/blocked-attempt')
  @HttpCode(HttpStatus.OK)
  @UseGuards(DeviceAuthGuard)
  @ApiOperation({ summary: 'Kana Launcher: lapor percobaan membuka app yang diblokir' })
  async blockedAttempt(@CurrentUser() device: DeviceUser, @Body() dto: BlockedAttemptDto) {
    await this.notifications.notifyBlockedAppAttempt(device.deviceId, dto.packageName);
    return null;
  }

  @Post('device/request-time')
  @HttpCode(HttpStatus.OK)
  @UseGuards(DeviceAuthGuard)
  @ApiOperation({ summary: 'Kana Launcher: anak meminta tambahan waktu ke orang tua' })
  async requestTime(@CurrentUser() device: DeviceUser) {
    await this.notifications.notifyTimeRequest(device.deviceId);
    return null;
  }
}
