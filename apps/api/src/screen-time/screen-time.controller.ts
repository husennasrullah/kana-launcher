import {
  Body,
  Controller,
  Delete,
  Get,
  HttpCode,
  HttpStatus,
  Param,
  ParseIntPipe,
  Put,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { UpsertScreenTimeRuleDto } from './dto/upsert-screen-time-rule.dto';
import { ScreenTimeService } from './screen-time.service';

@ApiTags('Screen Time')
@ApiBearerAuth('JWT')
@UseGuards(JwtAuthGuard)
@Controller('devices/:deviceId/screen-time')
export class ScreenTimeController {
  constructor(private readonly screenTime: ScreenTimeService) {}

  @Get()
  @ApiOperation({ summary: 'Semua aturan screen time device (0=Minggu ... 6=Sabtu)' })
  getRules(@CurrentUser() user: AuthUser, @Param('deviceId') deviceId: string) {
    return this.screenTime.getRules(user.id, deviceId);
  }

  @Put(':day')
  @ApiOperation({ summary: 'Buat/ubah aturan untuk satu hari (0=Minggu ... 6=Sabtu)' })
  upsertRule(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') deviceId: string,
    @Param('day', ParseIntPipe) day: number,
    @Body() dto: UpsertScreenTimeRuleDto,
  ) {
    return this.screenTime.upsertRule(user.id, deviceId, day, dto);
  }

  @Delete(':day')
  @HttpCode(HttpStatus.OK)
  @ApiOperation({ summary: 'Hapus aturan satu hari' })
  async deleteRule(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') deviceId: string,
    @Param('day', ParseIntPipe) day: number,
  ) {
    await this.screenTime.deleteRule(user.id, deviceId, day);
    return null;
  }
}
