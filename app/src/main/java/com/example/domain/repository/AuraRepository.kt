package com.example.domain.repository

import com.example.data.local.FlowEntity
import com.example.data.local.LoopEntity
import com.example.data.local.UsageLogEntity
import kotlinx.coroutines.flow.Flow

interface AuraRepository {
    fun getMonitoredFlows(): Flow<List<FlowEntity>>
    fun getHabitualLoops(): Flow<List<LoopEntity>>
    fun getUsageLogs(): Flow<List<UsageLogEntity>>

    suspend fun addFlow(packageName: String, appName: String, limitMinutes: Int)
    suspend fun updateFlow(flow: FlowEntity)
    suspend fun toggleFlow(flow: FlowEntity)
    suspend fun deleteFlow(flow: FlowEntity)
    suspend fun trackAppSwitch(sourceApp: String, targetApp: String)
    suspend fun logUsage(packageName: String, appName: String, durationSeconds: Long)
    suspend fun deleteLoop(loop: LoopEntity)
}
