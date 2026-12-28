BEGIN;
ALTER TABLE "usage_events" ADD COLUMN "eventId" TEXT;
CREATE UNIQUE INDEX "usage_events_childDeviceId_eventId_key" ON "usage_events"("childDeviceId", "eventId");

ALTER TABLE "remote_commands" ADD COLUMN "sequence" INTEGER;
CREATE SEQUENCE "remote_commands_sequence_seq" OWNED BY "remote_commands"."sequence";
WITH ordered AS (
  SELECT id, row_number() OVER (ORDER BY "createdAt", id) AS position
  FROM "remote_commands"
)
UPDATE "remote_commands" AS c SET "sequence" = ordered.position FROM ordered WHERE c.id = ordered.id;
SELECT setval('remote_commands_sequence_seq', COALESCE(MAX("sequence"), 0) + 1, false) FROM "remote_commands";
ALTER TABLE "remote_commands"
  ALTER COLUMN "sequence" SET NOT NULL,
  ALTER COLUMN "sequence" SET DEFAULT nextval('remote_commands_sequence_seq');
CREATE UNIQUE INDEX "remote_commands_sequence_key" ON "remote_commands"("sequence");
COMMIT;
