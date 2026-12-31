import { ApiProperty } from '@nestjs/swagger';
import { IsInt, Min } from 'class-validator';

export class LocalUnlockDto {
  @ApiProperty({ description: 'Nomor urut perintah kunci terakhir yang dijalankan HP anak (0 bila tidak diketahui)' })
  @IsInt()
  @Min(0)
  lockSequence!: number;
}
