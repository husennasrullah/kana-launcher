CREATE TABLE "removed_devices" (
    "id" TEXT NOT NULL,
    "removedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "removed_devices_pkey" PRIMARY KEY ("id")
);
