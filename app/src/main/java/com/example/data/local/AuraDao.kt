package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AuraDao {

    // Monitored Flows Query
    @Query("SELECT * FROM monitored_flows ORDER BY isActive DESC, appName ASC")
    fun getAllLiveFlows(): Flow<List<FlowEntity>>

    @Query("SELECT * FROM monitored_flows WHERE packageName = :packageName LIMIT 1")
    suspend fun getFlowByPackage(packageName: String): FlowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlow(flow: FlowEntity)

    @Update
    suspend fun updateFlow(flow: FlowEntity)

    @Delete
    suspend fun deleteFlow(flow: FlowEntity)

    // Usage Logs Query
    @Query("SELECT * FROM usage_logs ORDER BY timestamp DESC")
    fun getUsageLogs(): Flow<List<UsageLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageLog(log: UsageLogEntity)

    // Habitual Loops Query
    @Query("SELECT * FROM habitual_loops ORDER BY triggerCount DESC")
    fun getHabitualLoops(): Flow<List<LoopEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoop(loop: LoopEntity)

    @Query("SELECT * FROM habitual_loops WHERE id = :id LIMIT 1")
    suspend fun getLoopById(id: String): LoopEntity?

    @Query("UPDATE habitual_loops SET triggerCount = triggerCount + 1, lastTriggered = :timestamp WHERE id = :id")
    suspend fun incrementLoopCount(id: String, timestamp: Long)

    @Delete
    suspend fun deleteLoop(loop: LoopEntity)
}
