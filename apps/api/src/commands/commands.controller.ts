import { Body, Controller, Get, Param, Post, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { CommandsService } from './commands.service';
import { CreateCommandDto } from './dto/create-command.dto';

@ApiTags('Commands')
@ApiBearerAuth('JWT')
@UseGuards(JwtAuthGuard)
@Controller('devices/:deviceId/commands')
export class CommandsController {
  constructor(private readonly commands: CommandsService) {}

  @Post()
  @ApiOperation({ summary: 'Kirim remote command ke device anak (PREMIUM/FAMILY)' })
  send(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') deviceId: string,
    @Body() dto: CreateCommandDto,
  ) {
    return this.commands.sendCommand(user, deviceId, dto);
  }

  @Get()
  @ApiOperation({ summary: 'Riwayat 20 command terakhir beserta statusnya' })
  list(@CurrentUser() user: AuthUser, @Param('deviceId') deviceId: string) {
    return this.commands.listCommands(user.id, deviceId);
  }
}
