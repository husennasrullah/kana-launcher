import { ApiProperty } from '@nestjs/swagger';
import { AppCategory } from '@prisma/client';
import { IsBoolean, IsEnum, IsInt, IsOptional, Max, Min, ValidateIf } from 'class-validator';

export class UpdateAppDto {
  @ApiProperty({ required: false, description: 'Aktif/nonaktifkan app tanpa menghapusnya' })
  @IsOptional()
  @IsBoolean()
  isEnabled?: boolean;

  @ApiProperty({
    required: false,
    nullable: true,
    description: 'Batas menit per hari; kirim null untuk menghapus batas',
  })
  @IsOptional() // null dan undefined melewati validasi; null = hapus batas
  @IsInt()
  @Min(1)
  @Max(1440)
  dailyLimitMinutes?: number | null;

  @ApiProperty({ enum: AppCategory, required: false, description: 'AUTO = ditebak Kana Launcher' })
  @ValidateIf((_o, value) => value !== undefined)
  @IsEnum(AppCategory)
  category?: AppCategory;
}
