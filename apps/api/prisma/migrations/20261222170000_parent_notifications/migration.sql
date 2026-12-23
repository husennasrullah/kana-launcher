CREATE TABLE "parent_notifications" (
    "id" TEXT PRIMARY KEY,
    "childDeviceId" TEXT NOT NULL REFERENCES "child_devices"("id") ON DELETE CASCADE ON UPDATE CASCADE,
    "type" TEXT NOT NULL,
    "title" TEXT NOT NULL,
    "body" TEXT NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX "parent_notifications_childDeviceId_createdAt_idx"
    ON "parent_notifications"("childDeviceId", "createdAt");
