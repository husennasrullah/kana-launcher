import { ApiProperty } from '@nestjs/swagger';
import { IsNotEmpty, IsString } from 'class-validator';

export class UpdateFcmTokenDto {
  @ApiProperty({ description: 'FCM token terbaru dari device anak' })
  @IsString()
  @IsNotEmpty()
  fcmToken: string;
}
