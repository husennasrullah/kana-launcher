import { ApiProperty } from '@nestjs/swagger';
import { Transform } from 'class-transformer';
import { IsNotEmpty, IsString, Length, MaxLength } from 'class-validator';

export class PairDeviceDto {
  @ApiProperty({ example: 'AB3X72', description: 'Kode 6 karakter dari Parent App' })
  @Transform(({ value }) => (typeof value === 'string' ? value.trim().toUpperCase() : value))
  @IsString()
  @Length(6, 6)
  code: string;

  @ApiProperty({ description: 'FCM token device anak, untuk menerima remote command' })
  @IsString()
  @IsNotEmpty()
  fcmToken: string;

  @ApiProperty({ example: 'Tablet Dika' })
  @IsString()
  @IsNotEmpty()
  @MaxLength(100)
  deviceName: string;
}
