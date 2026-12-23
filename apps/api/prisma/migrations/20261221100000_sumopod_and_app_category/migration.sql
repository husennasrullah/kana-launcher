-- Payment gateway pindah dari Midtrans ke SumoPod. Riwayat order dipertahankan; token Snap tidak dipakai lagi.
ALTER TABLE "subscriptions" RENAME COLUMN "midtransOrderId" TO "orderId";
ALTER INDEX "subscriptions_midtransOrderId_key" RENAME TO "subscriptions_orderId_key";
ALTER TABLE "subscriptions" DROP COLUMN "snapToken";
ALTER TABLE "subscriptions" ADD COLUMN "paymentId" TEXT;

-- Kategori app pilihan orang tua
CREATE TYPE "AppCategory" AS ENUM ('AUTO', 'BELAJAR', 'GAME', 'VIDEO', 'MUSIK', 'KREATIVITAS', 'BACA', 'LAINNYA');
ALTER TABLE "whitelisted_apps" ADD COLUMN "category" "AppCategory" NOT NULL DEFAULT 'AUTO';
