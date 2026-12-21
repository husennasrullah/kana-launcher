import { Module } from '@nestjs/common';
import { DevicesModule } from '../devices/devices.module';
import { NotificationsModule } from '../notifications/notifications.module';
import { UsageStatsController } from './usage-stats.controller';
import { UsageStatsService } from './usage-stats.service';

@Module({
  imports: [DevicesModule, NotificationsModule],
  controllers: [UsageStatsController],
  providers: [UsageStatsService],
  exports: [UsageStatsService],
})
export class UsageStatsModule {}
