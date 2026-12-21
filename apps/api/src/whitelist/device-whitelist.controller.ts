import { Controller, Get, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { DeviceUser } from '../devices/devices.types';
import { WhitelistService } from './whitelist.service';

/**
 * Endpoint baca untuk Kids Launcher (device token).
 * Sengaja di path `/device/...` agar tidak bentrok dengan `/devices/:deviceId/...`.
 */
@ApiTags('Whitelist')
@ApiBearerAuth('JWT')
@UseGuards(DeviceAuthGuard)
@Controller('device/apps')
export class DeviceWhitelistController {
  constructor(private readonly whitelist: WhitelistService) {}

  @Get()
  @ApiOperation({ summary: 'Kids Launcher: ambil whitelist device ini' })
  getApps(@CurrentUser() device: DeviceUser) {
    return this.whitelist.listApps(device.deviceId);
  }
}
