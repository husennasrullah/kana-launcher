import { Module } from '@nestjs/common';
import { SumopodService } from './sumopod.service';
import { SubscriptionsController } from './subscriptions.controller';
import { SubscriptionsService } from './subscriptions.service';

@Module({
  controllers: [SubscriptionsController],
  providers: [SumopodService, SubscriptionsService],
  exports: [SubscriptionsService],
})
export class SubscriptionsModule {}
