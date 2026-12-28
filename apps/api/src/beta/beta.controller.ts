import { Body, Controller, Get, Header, NotFoundException, Param, Post, Res, UnauthorizedException } from '@nestjs/common';
import { ApiTags } from '@nestjs/swagger';
import { IsString, MaxLength } from 'class-validator';
import { createHash, timingSafeEqual } from 'crypto';
import { Response } from 'express';
import { readFile } from 'fs/promises';
import { join } from 'path';
import { RateLimit } from '../common/rate-limit/rate-limit.decorator';

class DownloadDto {
  @IsString()
  @MaxLength(128)
  code: string;
}

function directory() {
  const path = process.env.KANA_BETA_DIR;
  if (!path) throw new NotFoundException();
  return path;
}

@ApiTags('Beta')
@Controller('download')
export class BetaController {
  @Get('version')
  @Header('Cache-Control', 'no-store')
  async version() {
    return JSON.parse(await readFile(join(directory(), 'version.json'), 'utf8'));
  }

  @Post(':file')
  @RateLimit({ by: 'ip', limit: 60, windowSeconds: 600 })
  async download(@Param('file') file: string, @Body() input: DownloadDto, @Res() response: Response) {
    if (!['kana-parent.apk', 'kana-launcher.apk'].includes(file)) throw new NotFoundException();
    const root = directory();
    const digest = (await readFile(join(root, 'access.sha'), 'utf8')).trim();
    const actual = createHash('sha256').update(input.code.trim()).digest();
    if (!/^[0-9a-f]{64}$/.test(digest) || !timingSafeEqual(actual, Buffer.from(digest, 'hex'))) {
      throw new UnauthorizedException('Kode beta tidak cocok.');
    }
    response.status(200).set({
      'Cache-Control': 'private, no-store',
      'X-Content-Type-Options': 'nosniff',
      'Content-Disposition': 'attachment; filename="' + file + '"',
      'Content-Type': 'application/vnd.android.package-archive',
    });
    response.sendFile(join(root, 'apks', file));
  }
}
