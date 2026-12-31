import { Headers, Body, Controller, Get, HttpCode, HttpStatus, Param, Patch, Post, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { DeviceUser } from '../devices/devices.types';
import { AckCommandDto } from './dto/ack-command.dto';
import { LocalUnlockDto } from './dto/local-unlock.dto';
import { CommandsService } from './commands.service';

/** Endpoint untuk Kana Launcher (device token). */
@ApiTags('Commands')
@ApiBearerAuth('JWT')
@UseGuards(DeviceAuthGuard)
@Controller('device/commands')
export class DeviceCommandsController {
  constructor(private readonly commands: CommandsService) {}

  @Get('pending')
  @ApiOperation({ summary: 'Kana Launcher: ambil command yang belum dieksekusi (fallback FCM)' })
  pending(@CurrentUser() device: DeviceUser, @Headers('x-kana-commands') version?: string) {
    return this.commands.getPendingCommands(device.deviceId, version === 'fetch-v1', device.fetchCommands);
  }

  @Post('local-unlock')
  @HttpCode(HttpStatus.OK)
  @ApiOperation({ summary: 'Kana Launcher: lapor kunci jarak jauh dibuka dengan PIN di HP anak' })
  async localUnlock(@CurrentUser() device: DeviceUser, @Body() dto: LocalUnlockDto) {
    await this.commands.recordLocalUnlock(device.deviceId, dto.lockSequence);
    return null;
  }

  @Patch(':commandId/ack')
  @HttpCode(HttpStatus.OK)
  @ApiOperation({ summary: 'Kana Launcher: laporkan hasil perintah' })
  async ack(@CurrentUser() device: DeviceUser, @Param('commandId') commandId: string, @Body() ack: AckCommandDto) {
    await this.commands.acknowledgeCommand(device.deviceId, commandId, ack);
    return null;
  }
}
