import { ApiProperty } from '@nestjs/swagger';
import { IsNotEmpty, IsString } from 'class-validator';

export class RefreshTokenDto {
  @ApiProperty({ description: 'Refresh token yang didapat saat login/register' })
  @IsString()
  @IsNotEmpty()
  refreshToken: string;
}
