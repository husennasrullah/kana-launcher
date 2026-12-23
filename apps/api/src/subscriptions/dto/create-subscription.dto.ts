import { ApiProperty } from '@nestjs/swagger';
import { IsIn, IsInt, IsOptional, Min } from 'class-validator';
import { PaidTier } from '../subscription-logic';

export class CreateSubscriptionDto {
  @ApiProperty({ enum: ['PREMIUM', 'FAMILY'], example: 'PREMIUM' })
  @IsIn(['PREMIUM', 'FAMILY'])
  plan: PaidTier;

  @ApiProperty({ required: false, description: 'Harga yang ditampilkan saat memilih paket' })
  @IsOptional()
  @IsInt()
  @Min(1)
  expectedPrice?: number;
}
