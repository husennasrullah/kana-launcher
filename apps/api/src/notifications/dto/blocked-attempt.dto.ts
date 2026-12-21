import { ApiProperty } from '@nestjs/swagger';
import { Matches, MaxLength } from 'class-validator';
import { ANDROID_PACKAGE_REGEX } from '../../whitelist/dto/add-app.dto';

export class BlockedAttemptDto {
  @ApiProperty({ example: 'com.example.game' })
  @MaxLength(255)
  @Matches(ANDROID_PACKAGE_REGEX, { message: 'packageName tidak valid' })
  packageName: string;
}
