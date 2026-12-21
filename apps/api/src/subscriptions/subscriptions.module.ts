import { Module } from '@nestjs/common';
import { MidtransService } from './midtrans.service';
import { SubscriptionsController } from './subscriptions.controller';
import { SubscriptionsService } from './subscriptions.service';

@Module({
  controllers: [SubscriptionsController],
  providers: [MidtransService, SubscriptionsService],
  exports: [SubscriptionsService],
})
export class SubscriptionsModule {}
