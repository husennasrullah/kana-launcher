import { Module } from '@nestjs/common';
import { DevicesModule } from '../devices/devices.module';
import { DeviceScreenTimeController } from './device-screen-time.controller';
import { ScreenTimeController } from './screen-time.controller';
import { ScreenTimeService } from './screen-time.service';

@Module({
  imports: [DevicesModule],
  controllers: [ScreenTimeController, DeviceScreenTimeController],
  providers: [ScreenTimeService],
  exports: [ScreenTimeService],
})
export class ScreenTimeModule {}
