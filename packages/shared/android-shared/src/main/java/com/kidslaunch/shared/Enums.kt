package com.kidslaunch.shared

/** Cermin enum di `apps/api/prisma/schema.prisma`. Nilai harus identik dengan yang dikirim/diterima API. */

enum class SubscriptionTier { FREE, PREMIUM, FAMILY }

enum class CommandType { LOCK_NOW, UNLOCK, SEND_MESSAGE, EXTEND_TIME, BLOCK_APP }

enum class CommandStatus { PENDING, DELIVERED, EXECUTED, FAILED;
    val finished get() = this == EXECUTED || this == FAILED
}

enum class UsageEventType { APP_OPEN, APP_CLOSE, DEVICE_LOCK, DEVICE_UNLOCK }
