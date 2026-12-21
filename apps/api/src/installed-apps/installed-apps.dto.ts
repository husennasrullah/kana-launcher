import { Type } from 'class-transformer';
import { ApiProperty } from '@nestjs/swagger';
import { ArrayMaxSize, ArrayUnique, IsArray, IsNotEmpty, IsString, Matches, MaxLength, ValidateNested } from 'class-validator';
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
