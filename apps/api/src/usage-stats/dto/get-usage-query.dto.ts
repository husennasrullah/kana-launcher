import { ApiProperty } from '@nestjs/swagger';
import { IsOptional, Matches } from 'class-validator';

const DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;

export class GetUsageQueryDto {
  @ApiProperty({ required: false, example: '2026-11-01', description: 'Tanggal awal (WIB), default = to' })
  @IsOptional()
  @Matches(DATE_REGEX, { message: 'from harus berformat YYYY-MM-DD' })
  from?: string;

  @ApiProperty({ required: false, example: '2026-11-03', description: 'Tanggal akhir (WIB), default = hari ini' })
  @IsOptional()
  @Matches(DATE_REGEX, { message: 'to harus berformat YYYY-MM-DD' })
  to?: string;
}
