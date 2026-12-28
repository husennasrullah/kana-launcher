import { Body, Controller, Delete, Get, Param, Post, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { DeviceAuthGuard } from '../common/guards/device-auth.guard';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { DeviceUser } from '../devices/devices.types';
import { CreateMissionDto, DecisionDto, RevisionDto } from './missions.dto';
import { MissionsService } from './missions.service';

@ApiTags('Missions')
@ApiBearerAuth('JWT')
@UseGuards(JwtAuthGuard)
@Controller('devices/:deviceId/missions')
export class MissionsController {
  constructor(private missions: MissionsService) {}

  @Get()
  list(@CurrentUser() user: AuthUser, @Param('deviceId') id: string) {
    return this.missions.board(user.id, id);
  }

  @Post()
  create(@CurrentUser() user: AuthUser, @Param('deviceId') id: string, @Body() input: CreateMissionDto) {
    return this.missions.board(user.id, id, { kind: 'create', input });
  }

  @Delete(':id')
  archive(@CurrentUser() user: AuthUser, @Param('deviceId') device: string, @Param('id') id: string) {
    return this.missions.board(user.id, device, { kind: 'archive', id });
  }

  @Post(':id/decision')
  decide(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') device: string,
    @Param('id') id: string,
    @Body() input: DecisionDto,
  ) {
    return this.missions.board(user.id, device, { kind: 'decide', id, input });
  }
}

@ApiTags('Missions')
@ApiBearerAuth('JWT')
@UseGuards(DeviceAuthGuard)
@Controller('device/missions')
export class ChildMissionsController {
  constructor(private missions: MissionsService) {}

  @Get('today')
  today(@CurrentUser() device: DeviceUser) {
    return this.missions.board(device.parentUserId, device.deviceId);
  }

  @Post(':id/submit')
  submit(@CurrentUser() device: DeviceUser, @Param('id') id: string, @Body() input: RevisionDto) {
    return this.missions.board(device.parentUserId, device.deviceId, {
      kind: 'submit',
      id,
      revision: input.revision,
    });
  }
}
