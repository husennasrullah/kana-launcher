import { ApiProperty } from '@nestjs/swagger';
import { IsNotEmpty, IsString, MaxLength } from 'class-validator';

export class UpdateDeviceDto {
  @ApiProperty({ example: 'Tablet Dika' })
  @IsString()
  @IsNotEmpty()
  @MaxLength(100)
  deviceName: string;
}
