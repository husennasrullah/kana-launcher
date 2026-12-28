import { ApiProperty } from '@nestjs/swagger';
import { IsString, MaxLength, MinLength } from 'class-validator';

export class RedeemPromoDto {
  @ApiProperty({ example: 'KANA-COBA7', description: 'Kode coba gratis; huruf besar atau kecil sama saja' })
  @IsString()
  @MinLength(4)
  @MaxLength(64)
  code: string;
}
