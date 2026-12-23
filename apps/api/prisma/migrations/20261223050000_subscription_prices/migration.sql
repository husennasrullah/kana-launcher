BEGIN;
CREATE TABLE "subscription_prices" (
    "plan" "SubscriptionTier" PRIMARY KEY CHECK ("plan" IN ('PREMIUM', 'FAMILY')),
    "price" INTEGER NOT NULL CHECK ("price" > 0)
);
INSERT INTO "subscription_prices" ("plan", "price") VALUES ('PREMIUM', 29000), ('FAMILY', 49000);

-- Orders created before this migration used the fixed prices above.
ALTER TABLE "subscriptions" ADD COLUMN "amount" INTEGER;
UPDATE "subscriptions" s SET "amount" = p."price" FROM "subscription_prices" p WHERE s."plan" = p."plan";
ALTER TABLE "subscriptions" ALTER COLUMN "amount" SET NOT NULL,
    ADD CONSTRAINT "subscriptions_amount_positive" CHECK ("amount" > 0);
COMMIT;
