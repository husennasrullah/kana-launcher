import { Module } from '@nestjs/common';
import { JwtModule } from '@nestjs/jwt';
import { PassportModule } from '@nestjs/passport';
import { DevicesController } from './devices.controller';
import { DevicesService } from './devices.service';
import { DeviceJwtStrategy } from './strategies/device-jwt.strategy';

@Module({
  imports: [PassportModule, JwtModule.register({})],
  controllers: [DevicesController],
  providers: [DevicesService, DeviceJwtStrategy],
  exports: [DevicesService],
})
export class DevicesModule {}
