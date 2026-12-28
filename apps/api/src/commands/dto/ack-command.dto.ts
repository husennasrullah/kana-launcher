import { ApiPropertyOptional } from '@nestjs/swagger';
import { IsIn, IsISO8601, IsOptional, Matches } from 'class-validator';

export class AckCommandDto {
  @ApiPropertyOptional({ enum: ['EXECUTED', 'FAILED'] })
  @IsOptional()
  @IsIn(['EXECUTED', 'FAILED'])
  status?: 'EXECUTED' | 'FAILED';

  @ApiPropertyOptional({ description: 'Waktu pertama dijalankan di HP anak (UTC)' })
  @IsOptional()
  @IsISO8601({ strict: true })
  @Matches(/Z$/)
  executedAt?: string;
}
