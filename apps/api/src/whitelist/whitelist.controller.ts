import {
  Body,
  Controller,
  Delete,
  Get,
  HttpCode,
  HttpStatus,
  Param,
  Patch,
  Post,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AuthUser } from '../auth/auth.types';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { AddAppDto } from './dto/add-app.dto';
import { UpdateAppDto } from './dto/update-app.dto';
import { WhitelistService } from './whitelist.service';

@ApiTags('Whitelist')
@ApiBearerAuth('JWT')
@UseGuards(JwtAuthGuard)
@Controller('devices/:deviceId/apps')
export class WhitelistController {
  constructor(private readonly whitelist: WhitelistService) {}

  @Get()
  @ApiOperation({ summary: 'List app whitelist sebuah device' })
  getApps(@CurrentUser() user: AuthUser, @Param('deviceId') deviceId: string) {
    return this.whitelist.getApps(user.id, deviceId);
  }

  @Post()
  @ApiOperation({ summary: 'Tambah app ke whitelist (FREE maksimal 5 app)' })
  addApp(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') deviceId: string,
    @Body() dto: AddAppDto,
  ) {
    return this.whitelist.addApp(user, deviceId, dto);
  }

  @Patch(':appId')
  @ApiOperation({ summary: 'Aktif/nonaktifkan app atau ubah batas harian' })
  updateApp(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') deviceId: string,
    @Param('appId') appId: string,
    @Body() dto: UpdateAppDto,
  ) {
    return this.whitelist.updateApp(user.id, deviceId, appId, dto);
  }

  @Delete(':appId')
  @HttpCode(HttpStatus.OK)
  @ApiOperation({ summary: 'Hapus app dari whitelist' })
  async removeApp(
    @CurrentUser() user: AuthUser,
    @Param('deviceId') deviceId: string,
    @Param('appId') appId: string,
  ) {
    await this.whitelist.removeApp(user.id, deviceId, appId);
    return null;
  }
}
