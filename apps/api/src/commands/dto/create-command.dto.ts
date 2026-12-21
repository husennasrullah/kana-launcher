import { ApiProperty } from '@nestjs/swagger';
import { CommandType } from '@prisma/client';
import { IsEnum, IsObject, IsOptional } from 'class-validator';

export class CreateCommandDto {
  @ApiProperty({ enum: CommandType })
  @IsEnum(CommandType)
  commandType: CommandType;

  @ApiProperty({
    required: false,
    description:
      'SEND_MESSAGE: {message}. EXTEND_TIME: {minutes}. BLOCK_APP: {packageName}. LOCK_NOW/UNLOCK: tanpa payload.',
    example: { message: 'Makan dulu ya!' },
  })
  @IsOptional()
  @IsObject()
  payload?: Record<string, unknown>;
}
