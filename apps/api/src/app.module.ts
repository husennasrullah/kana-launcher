import { BetaController } from './beta/beta.controller';
import { FamilyController } from './family/family.controller';
import { FamilyService } from './family/family.service';
import { MissionsController, ChildMissionsController } from './missions/missions.controller';
import { MissionsService } from './missions/missions.service';
import { InstalledAppsModule } from './installed-apps/installed-apps.module';
import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { ScheduleModule } from '@nestjs/schedule';
import { PrismaModule } from './common/prisma/prisma.module';
import { RedisModule } from './common/redis/redis.module';
import { AuthModule } from './auth/auth.module';
import { DevicesModule } from './devices/devices.module';
import { WhitelistModule } from './whitelist/whitelist.module';
import { ScreenTimeModule } from './screen-time/screen-time.module';
import { UsageStatsModule } from './usage-stats/usage-stats.module';
import { NotificationsModule } from './notifications/notifications.module';
import { CommandsModule } from './commands/commands.module';
import { SubscriptionsModule } from './subscriptions/subscriptions.module';
import { UsersModule } from './users/users.module';

@Module({
  controllers: [BetaController, FamilyController, MissionsController, ChildMissionsController],
  providers: [FamilyService, MissionsService],
  imports: [
    // Config: baca .env, tersedia global di seluruh aplikasi
    ConfigModule.forRoot({
      isGlobal: true,
      envFilePath: '.env',
    }),

    // Scheduler: untuk cron job (downgrade subscription expired)
    ScheduleModule.forRoot(),

    // Global modules: tersedia di semua modul tanpa perlu import ulang
    PrismaModule,
    RedisModule,

    // Feature modules
    AuthModule,
    DevicesModule,
    WhitelistModule,
    InstalledAppsModule,
    ScreenTimeModule,
    UsageStatsModule,
    NotificationsModule,
    CommandsModule,
    SubscriptionsModule,
    UsersModule,
  ],
})
export class AppModule {}
