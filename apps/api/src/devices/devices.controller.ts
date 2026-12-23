import {
  Body,
  Controller,
  Delete,
  Get,
  HttpCode,
  HttpStatus,
  Param,
  Patch,
  Post,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { RateLimit } from '../common/rate-limit/rate-limit.decorator';
import { DevicesService } from './devices.service';
import { DeviceUser } from './devices.types';
import { PairDeviceDto } from './dto/pair-device.dto';
import { UpdateDeviceDto } from './dto/update-device.dto';
import { UpdateFcmTokenDto } from './dto/update-fcm-token.dto';

@ApiTags('Devices')
@Controller('devices')
export class DevicesController {
  constructor(private readonly devices: DevicesService) {}

  // ── Dipanggil Parent App (JWT orang tua) ──────────────────

  @Post('generate-pairing-code')
  @HttpCode(HttpStatus.OK)
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth('JWT')
  @ApiOperation({ summary: 'Buat kode pairing 6 karakter (berlaku 10 menit)' })
  generatePairingCode(@CurrentUser() user: AuthUser) {
    return this.devices.generatePairingCode(user.id);
  }

  @Get()
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth('JWT')
  @ApiOperation({ summary: 'List device anak milik orang tua' })
  getDevices(@CurrentUser() user: AuthUser) {
    return this.devices.getDevices(user.id);
  }

  @Patch(':id')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth('JWT')
  @ApiOperation({ summary: 'Ubah nama device' })
  updateDevice(
    @CurrentUser() user: AuthUser,
    @Param('id') id: string,
    @Body() dto: UpdateDeviceDto,
  ) {
    return this.devices.updateDevice(user.id, id, dto.deviceName);
  }

  @Delete(':id')
  @HttpCode(HttpStatus.OK)
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth('JWT')
  @ApiOperation({ summary: 'Hapus device (soft delete)' })
  async removeDevice(@CurrentUser() user: AuthUser, @Param('id') id: string) {
    await this.devices.removeDevice(user.id, id);
    return null;
  }

  // ── Dipanggil Kana Launcher ───────────────────────────────

  @Post('pair')
  @RateLimit({ limit: 30, windowSeconds: 10 * 60, by: 'ip' })
  @HttpCode(HttpStatus.OK)
  @ApiOperation({
    summary: 'Pairing device anak dengan kode; mengembalikan deviceId + deviceToken',
  })
  pair(@Body() dto: PairDeviceDto) {
    return this.devices.pairDevice(dto);
  }

  @Patch('me/fcm-token')
  @HttpCode(HttpStatus.OK)
  @UseGuards(DeviceAuthGuard)
  @ApiBearerAuth('JWT')
  @ApiOperation({ summary: 'Update FCM token device (pakai deviceToken)' })
  async updateFcmToken(
    @CurrentUser() device: DeviceUser,
    @Body() dto: UpdateFcmTokenDto,
  ) {
    await this.devices.updateFcmToken(device.deviceId, dto.fcmToken);
    return null;
  }
}
