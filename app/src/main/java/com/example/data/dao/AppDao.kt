package com.example.data.dao

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- USER QUERIES ---
    @Query("SELECT * FROM users ORDER BY name ASC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Int): User?

    @Query("SELECT * FROM users WHERE nip = :nip LIMIT 1")
    suspend fun getUserByNip(nip: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long

    @Update
    suspend fun updateUser(user: User)

    @Delete
    suspend fun deleteUser(user: User)

    // --- ATTENDANCE QUERIES ---
    @Query("SELECT * FROM attendance_logs ORDER BY timestamp DESC")
    fun getAllAttendanceLogs(): Flow<List<AttendanceLog>>

    @Query("SELECT * FROM attendance_logs WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAttendanceLogsByUser(userId: Int): Flow<List<AttendanceLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceLog(log: AttendanceLog): Long

    // --- LEAVE QUERIES ---
    @Query("SELECT * FROM leave_requests ORDER BY timestamp DESC")
    fun getAllLeaveRequests(): Flow<List<LeaveRequest>>

    @Query("SELECT * FROM leave_requests WHERE userId = :userId ORDER BY timestamp DESC")
    fun getLeaveRequestsByUser(userId: Int): Flow<List<LeaveRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequest(request: LeaveRequest): Long

    @Update
    suspend fun updateLeaveRequest(request: LeaveRequest)

    // --- GEOFENCE QUERIES ---
    @Query("SELECT * FROM geofence_zones ORDER BY name ASC")
    fun getAllGeofences(): Flow<List<GeofenceZone>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeofence(zone: GeofenceZone): Long

    @Delete
    suspend fun deleteGeofence(zone: GeofenceZone)

    // --- SHIFT QUERIES ---
    @Query("SELECT * FROM shift_settings WHERE id = 1 LIMIT 1")
    fun getShiftSetting(): Flow<ShiftSetting?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShiftSetting(setting: ShiftSetting)
}
