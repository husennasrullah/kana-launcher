import { Injectable } from '@nestjs/common';
import { AuthGuard } from '@nestjs/passport';

/** Untuk endpoint yang dipanggil Kana Launcher: @UseGuards(DeviceAuthGuard) */
@Injectable()
export class DeviceAuthGuard extends AuthGuard('device-jwt') {}
