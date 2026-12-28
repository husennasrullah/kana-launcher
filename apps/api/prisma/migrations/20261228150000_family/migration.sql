-- CreateEnum
CREATE TYPE "FamilyRole" AS ENUM ('CAREGIVER', 'VIEWER');

-- AlterTable
ALTER TABLE "child_devices" ADD COLUMN     "fetchCommands" BOOLEAN NOT NULL DEFAULT false;

-- AlterTable
ALTER TABLE "remote_commands" ADD COLUMN     "memberId" TEXT;

-- CreateTable
CREATE TABLE "DeviceMember" (
    "id" TEXT NOT NULL,
    "deviceId" TEXT NOT NULL,
    "userId" TEXT NOT NULL,
    "role" "FamilyRole" NOT NULL,
    "validUntil" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "DeviceMember_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "FamilyInvite" (
    "id" TEXT NOT NULL,
    "deviceId" TEXT NOT NULL,
    "role" "FamilyRole" NOT NULL,
    "digest" TEXT NOT NULL,
    "expiresAt" TIMESTAMP(3) NOT NULL,
    "claimantId" TEXT,

    CONSTRAINT "FamilyInvite_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "FamilyActivity" (
    "id" TEXT NOT NULL,
    "deviceId" TEXT NOT NULL,
    "actorId" TEXT,
    "action" TEXT NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "FamilyActivity_pkey" PRIMARY KEY ("id")
);

-- CreateIndex
CREATE INDEX "DeviceMember_userId_idx" ON "DeviceMember"("userId");

-- CreateIndex
CREATE UNIQUE INDEX "DeviceMember_deviceId_userId_key" ON "DeviceMember"("deviceId", "userId");

-- CreateIndex
CREATE UNIQUE INDEX "FamilyInvite_digest_key" ON "FamilyInvite"("digest");

-- CreateIndex
CREATE INDEX "FamilyInvite_deviceId_idx" ON "FamilyInvite"("deviceId");

-- CreateIndex
CREATE INDEX "FamilyActivity_deviceId_createdAt_idx" ON "FamilyActivity"("deviceId", "createdAt");

-- AddForeignKey
ALTER TABLE "DeviceMember" ADD CONSTRAINT "DeviceMember_deviceId_fkey" FOREIGN KEY ("deviceId") REFERENCES "child_devices"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "DeviceMember" ADD CONSTRAINT "DeviceMember_userId_fkey" FOREIGN KEY ("userId") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "FamilyInvite" ADD CONSTRAINT "FamilyInvite_claimantId_fkey" FOREIGN KEY ("claimantId") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "FamilyInvite" ADD CONSTRAINT "FamilyInvite_deviceId_fkey" FOREIGN KEY ("deviceId") REFERENCES "child_devices"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "FamilyActivity" ADD CONSTRAINT "FamilyActivity_deviceId_fkey" FOREIGN KEY ("deviceId") REFERENCES "child_devices"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "FamilyActivity" ADD CONSTRAINT "FamilyActivity_actorId_fkey" FOREIGN KEY ("actorId") REFERENCES "users"("id") ON DELETE SET NULL ON UPDATE CASCADE;
