import { ApiProperty, ApiPropertyOptional } from '@nestjs/swagger';
import { Type } from 'class-transformer';
import {
  ArrayMaxSize,
  ArrayMinSize,
  IsArray,
  IsEnum,
  IsInt,
  IsOptional,
  IsISO8601,
  Matches,
  Max,
  MaxLength,
  Min,
  ValidateNested,
} from 'class-validator';
import { UsageEventType } from '@prisma/client';
import { ANDROID_PACKAGE_REGEX } from '../../whitelist/dto/add-app.dto';

/** Batas event per request agar satu batch tidak membebani server. */
export const MAX_EVENTS_PER_SYNC = 500;

export class UsageEventItemDto {
  @ApiPropertyOptional({ example: '1798000000000:123' })
  @IsOptional()
  @Matches(/^-?\d{1,19}:\d{1,19}$/)
  eventId?: string;

  @ApiProperty({ example: 'com.google.android.youtube' })
  @MaxLength(255)
  @Matches(ANDROID_PACKAGE_REGEX, { message: 'packageName tidak valid' })
  packageName: string;

  @ApiProperty({
    example: 300,
    description: 'Lama sesi dalam detik. Hanya event APP_CLOSE yang dihitung ke laporan.',
  })
  @IsInt()
  @Min(0)
  @Max(86400)
  durationSeconds: number;

  @ApiProperty({ enum: UsageEventType })
  @IsEnum(UsageEventType)
  eventType: UsageEventType;

  @ApiProperty({ example: '2026-11-03T08:00:00.000Z', description: 'Waktu event terjadi (ISO 8601)' })
  @IsISO8601({ strict: true })
  timestamp: string;
}

export class SyncUsageDto {
  @ApiProperty({ type: [UsageEventItemDto] })
  @IsArray()
  @ArrayMinSize(1)
  @ArrayMaxSize(MAX_EVENTS_PER_SYNC)
  @ValidateNested({ each: true })
  @Type(() => UsageEventItemDto)
  events: UsageEventItemDto[];
}
