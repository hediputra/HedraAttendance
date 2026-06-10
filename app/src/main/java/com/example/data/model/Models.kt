package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nip: String,
    val name: String,
    val role: String,
    val deviceId: String,
    val faceRegistered: Boolean = false,
    val faceTemplatePath: String? = null,
    val isLoggedIn: Boolean = false,
    val score: Int = 95, // Pre-populate some performance score for Ranking
    val password: String = "123456"
)

@Entity(tableName = "attendance_logs")
data class AttendanceLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val userName: String,
    val userRole: String,
    val type: String, // "Masuk" or "Pulang"
    val status: String, // "Hadir", "Terlambat", "Tugas Lapangan", "Izin", "Sakit", "Cuti"
    val timestamp: Long = System.currentTimeMillis(),
    val latitude: Double,
    val longitude: Double,
    val locationName: String,
    val photoBytes: String?, // String (Base64) representing capture or sketch
    val livenessActions: String?, // actions done: e.g., "Senyum, Kedip"
    val notes: String? = null
)

@Entity(tableName = "leave_requests")
data class LeaveRequest(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val userName: String,
    val userRole: String,
    val type: String, // "Sakit", "Izin", "Cuti"
    val startDate: String,
    val endDate: String,
    val reason: String,
    val attachmentPath: String? = null, // base64 or placeholder
    val status: String = "Pending", // "Pending", "Disetujui", "Ditolak"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "geofence_zones")
data class GeofenceZone(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double
)

@Entity(tableName = "shift_settings")
data class ShiftSetting(
    @PrimaryKey val id: Int = 1,
    val checkInTime: String = "08:00",
    val checkOutTime: String = "16:00"
)
