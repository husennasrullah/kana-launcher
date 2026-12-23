import { Controller, Get, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { DeviceUser } from '../devices/devices.types';
import { ScreenTimeService } from './screen-time.service';

/** Endpoint baca untuk Kana Launcher (device token). */
@ApiTags('Screen Time')
@ApiBearerAuth('JWT')
@UseGuards(DeviceAuthGuard)
@Controller('device/screen-time')
export class DeviceScreenTimeController {
  constructor(private readonly screenTime: ScreenTimeService) {}

  @Get()
  @ApiOperation({ summary: 'Kana Launcher: ambil aturan screen time device ini' })
  getRules(@CurrentUser() device: DeviceUser) {
    return this.screenTime.listRules(device.deviceId);
  }
}
