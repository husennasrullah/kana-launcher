import { Type } from 'class-transformer';
import { ApiProperty } from '@nestjs/swagger';
import { ArrayMaxSize, ArrayMinSize, ArrayUnique, IsArray, IsNotEmpty, IsString, Matches, MaxLength, ValidateNested } from 'class-validator';
import { ANDROID_PACKAGE_REGEX } from '../whitelist/dto/add-app.dto';

export class InstalledAppDto {
  @ApiProperty()
  @IsString()
  @MaxLength(255)
  @Matches(ANDROID_PACKAGE_REGEX)
  packageName: string;

  @ApiProperty()
  @IsString()
  @IsNotEmpty()
  @MaxLength(100)
  appName: string;
}

export class SyncInstalledAppsDto {
  @ApiProperty({ type: [InstalledAppDto], maxItems: 1000 })
  @IsArray()
  @ArrayMaxSize(1000)
  @ArrayUnique((app: InstalledAppDto) => app?.packageName)
  @ValidateNested({ each: true })
  @Type(() => InstalledAppDto)
  apps: InstalledAppDto[];
}

export const MAX_ICONS_PER_REQUEST = 25;

export class AppIconDto {
  @ApiProperty()
  @IsString()
  @MaxLength(255)
  @Matches(ANDROID_PACKAGE_REGEX)
  packageName: string;

  @ApiProperty({ description: 'WebP dalam base64' })
  @IsString()
  @MaxLength(16_000)
  // "UklGR" = "RIFF" (awal berkas WebP) dalam base64.
  @Matches(/^UklGR[A-Za-z0-9+/]+={0,2}$/)
  data: string;
}

export class SyncAppIconsDto {
  @ApiProperty({ type: [AppIconDto], maxItems: MAX_ICONS_PER_REQUEST })
  @IsArray()
  @ArrayMinSize(1)
  @ArrayMaxSize(MAX_ICONS_PER_REQUEST)
  @ArrayUnique((icon: AppIconDto) => icon?.packageName)
  @ValidateNested({ each: true })
  @Type(() => AppIconDto)
  icons: AppIconDto[];
}
