package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "monitored_flows")
data class FlowEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val limitMinutes: Int,
    val usedMinutesToday: Int = 0,
    val isActive: Boolean = true,
    val isBlocked: Boolean = false
)

@Entity(tableName = "usage_logs")
data class UsageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val packageName: String,
    val appName: String,
    val durationSeconds: Long
)

@Entity(tableName = "habitual_loops")
data class LoopEntity(
    @PrimaryKey val id: String, // e.g. "Slack->Instagram"
    val sourceApp: String,
    val targetApp: String,
    val triggerCount: Int,
    val lastTriggered: Long = System.currentTimeMillis()
)
