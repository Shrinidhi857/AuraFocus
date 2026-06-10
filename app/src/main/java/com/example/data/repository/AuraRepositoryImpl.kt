package com.example.data.repository

import com.example.data.local.AuraDao
import com.example.data.local.FlowEntity
import com.example.data.local.LoopEntity
import com.example.data.local.UsageLogEntity
import com.example.domain.repository.AuraRepository
import kotlinx.coroutines.flow.Flow

class AuraRepositoryImpl(private val auraDao: AuraDao) : AuraRepository {

    override fun getMonitoredFlows(): Flow<List<FlowEntity>> {
        return auraDao.getAllLiveFlows()
    }

    override fun getHabitualLoops(): Flow<List<LoopEntity>> {
        return auraDao.getHabitualLoops()
    }

    override fun getUsageLogs(): Flow<List<UsageLogEntity>> {
        return auraDao.getUsageLogs()
    }

    override suspend fun addFlow(packageName: String, appName: String, limitMinutes: Int) {
        val existing = auraDao.getFlowByPackage(packageName)
        if (existing != null) {
            auraDao.updateFlow(existing.copy(limitMinutes = limitMinutes, isActive = true))
        } else {
            auraDao.insertFlow(FlowEntity(packageName, appName, limitMinutes))
        }
    }

    override suspend fun updateFlow(flow: FlowEntity) {
        auraDao.updateFlow(flow)
    }

    override suspend fun toggleFlow(flow: FlowEntity) {
        auraDao.updateFlow(flow.copy(isActive = !flow.isActive))
    }

    override suspend fun deleteFlow(flow: FlowEntity) {
        auraDao.deleteFlow(flow)
    }

    override suspend fun trackAppSwitch(sourceApp: String, targetApp: String) {
        val loopId = "$sourceApp->$targetApp"
        val timestamp = System.currentTimeMillis()
        // Check if this loop already exists; if so, just increment the counter.
        val existingLoop = auraDao.getLoopById(loopId)
        if (existingLoop != null) {
            auraDao.incrementLoopCount(loopId, timestamp)
        } else {
            auraDao.insertLoop(LoopEntity(loopId, sourceApp, targetApp, 1, timestamp))
        }
    }

    override suspend fun logUsage(packageName: String, appName: String, durationSeconds: Long) {
        auraDao.insertUsageLog(UsageLogEntity(timestamp = System.currentTimeMillis(), packageName = packageName, appName = appName, durationSeconds = durationSeconds))
    }

    override suspend fun deleteLoop(loop: LoopEntity) {
        auraDao.deleteLoop(loop)
    }
}
