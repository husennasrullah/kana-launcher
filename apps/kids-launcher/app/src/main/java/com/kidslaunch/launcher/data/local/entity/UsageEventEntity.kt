package com.kidslaunch.launcher.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.kidslaunch.shared.UsageEventType

/** Event penggunaan yang menunggu di-sync ke `POST /usage`. */
@Entity(
    tableName = "usage_events",
    indices = [Index("occurredAtMillis"), Index("synced")],
)
data class UsageEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val durationSeconds: Int,
    val eventType: UsageEventType,
    /** Epoch millis saat event terjadi */
    val occurredAtMillis: Long,
    val synced: Boolean = false,
)
