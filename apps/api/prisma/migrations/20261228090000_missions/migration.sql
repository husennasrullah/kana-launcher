CREATE TABLE "missions" (
  "id" TEXT PRIMARY KEY,
  "childDeviceId" TEXT NOT NULL REFERENCES "child_devices"("id") ON DELETE CASCADE ON UPDATE CASCADE,
  "title" TEXT NOT NULL,
  "days" INTEGER[] NOT NULL,
  "startDate" TEXT NOT NULL,
  "minutes" INTEGER NOT NULL CHECK ("minutes" IN (0,5,10,15)),
  "archived" BOOLEAN NOT NULL DEFAULT false,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX "missions_childDeviceId_archived_idx" ON "missions"("childDeviceId","archived");
CREATE TABLE "mission_days" (
  "id" TEXT PRIMARY KEY,
  "missionId" TEXT NOT NULL REFERENCES "missions"("id") ON DELETE CASCADE ON UPDATE CASCADE,
  "date" TEXT NOT NULL,
  "status" TEXT NOT NULL DEFAULT 'OPEN' CHECK ("status" IN ('OPEN','PENDING','RETRY','DONE')),
  "revision" INTEGER NOT NULL DEFAULT 0,
  "bonus" INTEGER NOT NULL DEFAULT 0 CHECK ("bonus" IN (0,5,10,15)),
  "decidedAt" TIMESTAMP(3)
);
CREATE UNIQUE INDEX "mission_days_missionId_date_key" ON "mission_days"("missionId","date");
