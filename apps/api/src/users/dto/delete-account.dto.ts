import { ApiProperty } from '@nestjs/swagger';
import { IsNotEmpty, IsString } from 'class-validator';

export class DeleteAccountDto {
  @ApiProperty({ description: 'Password saat ini, sebagai konfirmasi' })
  @IsString()
  @IsNotEmpty()
  password: string;
}
