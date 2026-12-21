import { Injectable } from '@nestjs/common';
import { AuthGuard } from '@nestjs/passport';

/** Pakai di controller: @UseGuards(JwtAuthGuard) */
@Injectable()
export class JwtAuthGuard extends AuthGuard('jwt') {}
