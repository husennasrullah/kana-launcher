import { PrismaClient, SubscriptionTier } from '@prisma/client';
import * as bcrypt from 'bcrypt';

const prisma = new PrismaClient();

async function main() {
  console.log('🌱 Seeding database...');

  // ── 1. Buat user orang tua ────────────────────────────────
  const passwordHash = await bcrypt.hash('password123', 10);

  const parent = await prisma.user.upsert({
    where: { email: 'ayah@demo.com' },
    update: {},
    create: {
      email: 'ayah@demo.com',
      name: 'Budi Santoso',
      passwordHash,
      subscriptionTier: SubscriptionTier.PREMIUM,
    },
  });

  console.log(`✅ User: ${parent.email}`);

  // ── 2. Buat child device ──────────────────────────────────
  const device = await prisma.childDevice.upsert({
    where: { id: 'seed-device-001' },
    update: {},
    create: {
      id: 'seed-device-001',
      parentUserId: parent.id,
      deviceName: 'Tablet Dika',
      isActive: true,
    },
  });

  console.log(`✅ Device: ${device.deviceName}`);

  // ── 3. Buat whitelist apps ────────────────────────────────
  const apps = [
    {
      packageName: 'com.google.android.youtube',
      appName: 'YouTube Kids',
      dailyLimitMinutes: 60,
    },
    {
      packageName: 'com.duolingo',
      appName: 'Duolingo',
      dailyLimitMinutes: 30,
    },
    {
      packageName: 'com.miniclip.8ballpool',
      appName: 'Puzzle',
      dailyLimitMinutes: 45,
    },
    {
      packageName: 'com.google.android.apps.tachyon',
      appName: 'Video Call',
      dailyLimitMinutes: null,
    },
    {
      packageName: 'com.spotify.music',
      appName: 'Musik',
      dailyLimitMinutes: null,
    },
  ];

  for (const app of apps) {
    await prisma.whitelistedApp.upsert({
      where: {
        childDeviceId_packageName: {
          childDeviceId: device.id,
          packageName: app.packageName,
        },
      },
      update: {},
      create: {
        childDeviceId: device.id,
        ...app,
      },
    });
  }

  console.log(`✅ Whitelist: ${apps.length} apps`);

  // ── 4. Buat screen time rules ─────────────────────────────
  const weekdayRule = {
    allowedFrom: '07:00',
    allowedUntil: '20:00',
    totalDailyLimitMinutes: 60,
  };
  const weekendRule = {
    allowedFrom: '08:00',
    allowedUntil: '21:00',
    totalDailyLimitMinutes: 120,
  };

  for (let day = 0; day <= 6; day++) {
    const rule = day === 0 || day === 6 ? weekendRule : weekdayRule;
    await prisma.screenTimeRule.upsert({
      where: {
        childDeviceId_dayOfWeek: {
          childDeviceId: device.id,
          dayOfWeek: day,
        },
      },
      update: {},
      create: {
        childDeviceId: device.id,
        dayOfWeek: day,
        ...rule,
      },
    });
  }

  console.log(`✅ Screen time rules: 7 hari`);

  console.log('\n✨ Seeding selesai!');
  console.log('────────────────────────────────');
  console.log('Login dengan:');
  console.log('  Email   : ayah@demo.com');
  console.log('  Password: password123');
  console.log('────────────────────────────────');
}

main()
  .catch((e) => {
    console.error(e);
    process.exit(1);
  })
  .finally(async () => {
    await prisma.$disconnect();
  });
