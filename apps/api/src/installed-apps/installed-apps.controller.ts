import { Body, Controller, Get, Param, Put, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { DeviceUser } from '../devices/devices.types';
import { SyncAppIconsDto, SyncInstalledAppsDto } from './installed-apps.dto';
import { InstalledAppsService } from './installed-apps.service';

@ApiTags('Installed Apps')
@ApiBearerAuth('JWT')
@Controller('device/installed-apps')
@UseGuards(DeviceAuthGuard)
export class DeviceInstalledAppsController {
  constructor(private readonly installed: InstalledAppsService) {}
  @Put()
  @ApiOperation({ summary: 'Device: replace launchable app inventory' })
  sync(@CurrentUser() device: DeviceUser, @Body() dto: SyncInstalledAppsDto) {
    return this.installed.sync(device.deviceId, dto);
  }

  @Put('icons')
  @ApiOperation({ summary: 'Device: upload icons listed in missingIcons' })
  syncIcons(@CurrentUser() device: DeviceUser, @Body() dto: SyncAppIconsDto) {
    return this.installed.syncIcons(device.deviceId, dto);
  }
}

@ApiTags('Installed Apps')
@ApiBearerAuth('JWT')
@Controller('devices/:deviceId/installed-apps')
@UseGuards(JwtAuthGuard)
export class InstalledAppsController {
  constructor(private readonly installed: InstalledAppsService) {}
  @Get()
  @ApiOperation({ summary: 'Parent: latest launchable apps from own child device' })
  list(@CurrentUser() user: AuthUser, @Param('deviceId') deviceId: string) {
    return this.installed.list(user.id, deviceId);
  }
}
