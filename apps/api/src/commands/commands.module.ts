import { Module } from '@nestjs/common';
import { DevicesModule } from '../devices/devices.module';
import { NotificationsModule } from '../notifications/notifications.module';
import { CommandsController } from './commands.controller';
import { CommandsService } from './commands.service';
import { DeviceCommandsController } from './device-commands.controller';

@Module({
  imports: [DevicesModule, NotificationsModule],
  controllers: [CommandsController, DeviceCommandsController],
  providers: [CommandsService],
  exports: [CommandsService],
})
export class CommandsModule {}
