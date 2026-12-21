import { ApiProperty } from '@nestjs/swagger';
import { IsBoolean, IsInt, IsOptional, Max, Min } from 'class-validator';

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
}
