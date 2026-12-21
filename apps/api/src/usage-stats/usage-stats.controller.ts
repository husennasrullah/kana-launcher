import { Body, Controller, Get, HttpCode, HttpStatus, Param, Post, Query, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { DeviceUser } from '../devices/devices.types';
import { GetUsageQueryDto } from './dto/get-usage-query.dto';
import { SyncUsageDto } from './dto/sync-usage.dto';
import { UsageStatsService } from './usage-stats.service';

@ApiTags('Usage Stats')
@ApiBearerAuth('JWT')
@Controller('usage')
export class UsageStatsController {
  constructor(private readonly usage: UsageStatsService) {}

  @Post()
  @HttpCode(HttpStatus.OK)
  @UseGuards(DeviceAuthGuard)
  @ApiOperation({ summary: 'Kids Launcher: sync batch event penggunaan (device token)' })
  sync(@CurrentUser() device: DeviceUser, @Body() dto: SyncUsageDto) {
    return this.usage.syncUsage(device.deviceId, dto);
  }

  @Get(':deviceId')
  @UseGuards(JwtAuthGuard)
  @ApiOperation({
    summary: 'Parent App: laporan penggunaan per hari dan per app (riwayat dibatasi tier)',
  })
  getSummary(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') deviceId: string,
    @Query() query: GetUsageQueryDto,
  ) {
    return this.usage.getUsageSummary(user, deviceId, query);
  }
}
