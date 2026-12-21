import { Module } from '@nestjs/common';
import { DevicesModule } from '../devices/devices.module';
import { InstalledAppsService } from './installed-apps.service';
import { DeviceInstalledAppsController, InstalledAppsController } from './installed-apps.controller';

@Module({
  imports: [DevicesModule],
  controllers: [DeviceInstalledAppsController, InstalledAppsController],
  providers: [InstalledAppsService],
})
export class InstalledAppsModule {}
