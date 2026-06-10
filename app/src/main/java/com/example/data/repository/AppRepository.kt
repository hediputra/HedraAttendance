package com.example.data.repository

import com.example.data.dao.AppDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class AppRepository(private val appDao: AppDao) {

    // --- USERS ---
    val allUsers: Flow<List<User>> = appDao.getAllUsers()

    suspend fun getUserById(id: Int): User? = appDao.getUserById(id)
    
    suspend fun getUserByNip(nip: String): User? = appDao.getUserByNip(nip)
    
    suspend fun insertUser(user: User): Long = appDao.insertUser(user)
    
    suspend fun updateUser(user: User) = appDao.updateUser(user)
    
    suspend fun deleteUser(user: User) = appDao.deleteUser(user)

    // --- ATTENDANCE ---
    val allAttendanceLogs: Flow<List<AttendanceLog>> = appDao.getAllAttendanceLogs()

    fun getAttendanceLogsByUser(userId: Int): Flow<List<AttendanceLog>> = 
        appDao.getAttendanceLogsByUser(userId)

    suspend fun insertAttendanceLog(log: AttendanceLog): Long = 
        appDao.insertAttendanceLog(log)

    // --- LEAVE ---
    val allLeaveRequests: Flow<List<LeaveRequest>> = appDao.getAllLeaveRequests()

    fun getLeaveRequestsByUser(userId: Int): Flow<List<LeaveRequest>> = 
        appDao.getLeaveRequestsByUser(userId)

    suspend fun insertLeaveRequest(request: LeaveRequest): Long = 
        appDao.insertLeaveRequest(request)

    suspend fun updateLeaveRequest(request: LeaveRequest) = 
        appDao.updateLeaveRequest(request)

    // --- GEOFENCE ---
    val allGeofences: Flow<List<GeofenceZone>> = appDao.getAllGeofences()

    suspend fun insertGeofence(zone: GeofenceZone): Long = 
        appDao.insertGeofence(zone)

    suspend fun deleteGeofence(zone: GeofenceZone) = 
        appDao.deleteGeofence(zone)

    // --- SHIFT ---
    val shiftSetting: Flow<ShiftSetting?> = appDao.getShiftSetting()

    suspend fun setShiftSetting(setting: ShiftSetting) = 
        appDao.insertShiftSetting(setting)
}
