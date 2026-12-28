import { Transform } from 'class-transformer';
import {
  ArrayMaxSize,
  ArrayUnique,
  IsArray,
  IsIn,
  IsInt,
  IsString,
  Length,
  Matches,
  Min,
} from 'class-validator';

export class CreateMissionDto {
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @Length(1, 60)
  @Matches(/^[^\r\n]+$/)
  title: string;

  @IsInt()
  @IsIn([0, 5, 10, 15])
  minutes: number;

  @IsArray()
  @ArrayMaxSize(7)
  @ArrayUnique()
  @IsIn([0, 1, 2, 3, 4, 5, 6], { each: true })
  days: number[];
}

export class RevisionDto {
  @IsInt()
  @Min(0)
  revision: number;
}

export class DecisionDto extends RevisionDto {
  @IsIn(['APPROVE', 'RETRY'])
  action: 'APPROVE' | 'RETRY';
}
