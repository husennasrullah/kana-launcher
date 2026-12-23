import { Module } from '@nestjs/common';
import { DeleteAccountPageController } from './delete-account-page.controller';
import { UsersController } from './users.controller';
import { UsersService } from './users.service';

@Module({
  controllers: [UsersController, DeleteAccountPageController],
  providers: [UsersService],
})
export class UsersModule {}
