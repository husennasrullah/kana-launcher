import { Body, Controller, Delete, Get, Param, Patch, Post, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { FamilyRole } from '@prisma/client';
import { IsEnum, Matches } from 'class-validator';
import { CurrentUser } from '../common/decorators/current-user.decorator';
import { JwtAuthGuard } from '../common/guards/jwt.guard';
import { RateLimit } from '../common/rate-limit/rate-limit.decorator';
import { AuthUser } from '../auth/auth.types';
import { FamilyService } from './family.service';

class RoleDto {
  @IsEnum(FamilyRole) role: FamilyRole;
}
class CodeDto {
  @Matches(/^[a-f0-9]{48}$/) code: string;
}
const limit = { by: 'ip' as const, limit: 30, windowSeconds: 600 };
@ApiTags('Family')
@ApiBearerAuth('JWT')
@UseGuards(JwtAuthGuard)
@Controller()
export class FamilyController {
  constructor(private service: FamilyService) {}
  @Get('family/devices') list(@CurrentUser() u: AuthUser) {
    return this.service.list(u.id);
  }
  @Get('devices/:id/family') detail(@CurrentUser() u: AuthUser, @Param('id') id: string) {
    return this.service.detail(u.id, id);
  }
  @Post('devices/:id/invites') @RateLimit(limit) invite(
    @CurrentUser() u: AuthUser,
    @Param('id') id: string,
    @Body() dto: RoleDto,
  ) {
    return this.service.invite(u.id, id, dto.role);
  }
  @Post('family/invites/preview') @RateLimit(limit) preview(@CurrentUser() u: AuthUser, @Body() dto: CodeDto) {
    return this.service.claim(u.id, dto.code, true);
  }
  @Post('family/invites/claim') @RateLimit(limit) claim(@CurrentUser() u: AuthUser, @Body() dto: CodeDto) {
    return this.service.claim(u.id, dto.code, false);
  }
  @Post('devices/:id/invites/:invite/confirm') confirm(
    @CurrentUser() u: AuthUser,
    @Param('id') id: string,
    @Param('invite') invite: string,
  ) {
    return this.service.confirm(u.id, id, invite);
  }
  @Delete('devices/:id/invites/:invite') cancel(
    @CurrentUser() u: AuthUser,
    @Param('id') id: string,
    @Param('invite') invite: string,
  ) {
    return this.service.cancel(u.id, id, invite);
  }
  @Patch('devices/:id/members/:member') update(
    @CurrentUser() u: AuthUser,
    @Param('id') id: string,
    @Param('member') member: string,
    @Body() dto: RoleDto,
  ) {
    return this.service.manage(u.id, id, member, dto.role);
  }
  @Delete('devices/:id/members/:member') remove(
    @CurrentUser() u: AuthUser,
    @Param('id') id: string,
    @Param('member') member: string,
  ) {
    return this.service.manage(u.id, id, member);
  }
}
