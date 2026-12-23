import { ApiProperty } from '@nestjs/swagger';
import { AppCategory } from '@prisma/client';
import {
  IsEnum,
  IsInt,
  IsNotEmpty,
  IsOptional,
  IsString,
  IsUrl,
  Matches,
  Max,
  MaxLength,
  Min,
  ValidateIf,
} from 'class-validator';

/** Contoh valid: com.google.android.youtube */
export const ANDROID_PACKAGE_REGEX = /^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$/;

export class AddAppDto {
  @ApiProperty({ example: 'com.google.android.youtube' })
  @IsString()
  @MaxLength(255)
  @Matches(ANDROID_PACKAGE_REGEX, { message: 'packageName tidak valid' })
  packageName: string;

  @ApiProperty({ example: 'YouTube Kids' })
  @IsString()
  @IsNotEmpty()
  @MaxLength(100)
  appName: string;

  @ApiProperty({ required: false })
  @IsOptional()
  @IsUrl({ protocols: ['http', 'https'], require_protocol: true })
  @MaxLength(500)
  appIconUrl?: string;

  @ApiProperty({ required: false, description: 'Batas menit per hari untuk app ini' })
  @IsOptional()
  @IsInt()
  @Min(1)
  @Max(1440)
  dailyLimitMinutes?: number;

  @ApiProperty({ enum: AppCategory, required: false, description: 'AUTO = ditebak Kana Launcher' })
  @ValidateIf((_o, value) => value !== undefined)
  @IsEnum(AppCategory)
  category?: AppCategory;
}
