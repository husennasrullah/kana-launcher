import { ApiProperty } from '@nestjs/swagger';
import { IsInt, Matches, Max, Min } from 'class-validator';

/** Format 24 jam HH:mm, contoh "08:00". */
export const TIME_HHMM_REGEX = /^([01]\d|2[0-3]):[0-5]\d$/;

export class UpsertScreenTimeRuleDto {
  @ApiProperty({ example: '08:00', description: 'Jam mulai boleh dipakai (HH:mm)' })
  @Matches(TIME_HHMM_REGEX, { message: 'allowedFrom harus berformat HH:mm' })
  allowedFrom: string;

  @ApiProperty({ example: '20:00', description: 'Jam batas akhir boleh dipakai (HH:mm)' })
  @Matches(TIME_HHMM_REGEX, { message: 'allowedUntil harus berformat HH:mm' })
  allowedUntil: string;

  @ApiProperty({ example: 60, description: 'Total menit per hari' })
  @IsInt()
  @Min(1)
  @Max(1440)
  totalDailyLimitMinutes: number;
}
