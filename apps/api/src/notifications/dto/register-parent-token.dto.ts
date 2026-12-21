import { ApiProperty } from '@nestjs/swagger';
import { IsNotEmpty, IsString } from 'class-validator';

export class RegisterParentTokenDto {
  @ApiProperty({ description: 'FCM token terbaru dari device orang tua' })
  @IsString()
  @IsNotEmpty()
  fcmToken: string;
}
