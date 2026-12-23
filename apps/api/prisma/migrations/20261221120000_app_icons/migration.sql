-- CreateTable
CREATE TABLE "app_icons" (
    "childDeviceId" TEXT NOT NULL,
    "packageName" TEXT NOT NULL,
    "data" TEXT NOT NULL,

    CONSTRAINT "app_icons_pkey" PRIMARY KEY ("childDeviceId","packageName")
);

-- AddForeignKey
ALTER TABLE "app_icons" ADD CONSTRAINT "app_icons_childDeviceId_fkey" FOREIGN KEY ("childDeviceId") REFERENCES "child_devices"("id") ON DELETE CASCADE ON UPDATE CASCADE;
