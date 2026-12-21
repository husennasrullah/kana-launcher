import { ApiProperty } from '@nestjs/swagger';
import { IsIn } from 'class-validator';
import { PaidTier } from '../subscription-logic';

export class CreateSubscriptionDto {
  @ApiProperty({ enum: ['PREMIUM', 'FAMILY'], example: 'PREMIUM' })
  @IsIn(['PREMIUM', 'FAMILY'])
  plan: PaidTier;
}
