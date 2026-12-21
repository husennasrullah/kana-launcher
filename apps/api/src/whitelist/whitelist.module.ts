import { Module } from '@nestjs/common';
import { DevicesModule } from '../devices/devices.module';
import { DeviceWhitelistController } from './device-whitelist.controller';
import { WhitelistController } from './whitelist.controller';
import { WhitelistService } from './whitelist.service';

@Module({
  imports: [DevicesModule],
  controllers: [WhitelistController, DeviceWhitelistController],
  providers: [WhitelistService],
  exports: [WhitelistService],
})
export class WhitelistModule {}
