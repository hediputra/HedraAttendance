package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AppDao
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        User::class,
        AttendanceLog::class,
        LeaveRequest::class,
        GeofenceZone::class,
        ShiftSetting::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hedra_attendance_db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    val dao = database.appDao()
                    
                    // 1. Prepopulate users
                    val users = listOf(
                        User(nip = "19780512001", name = "HEDRA PRANATA", role = "Kepala Desa", deviceId = "DEVICE_SIM_001", faceRegistered = true, score = 99),
                        User(nip = "19830415002", name = "FITRI AMALIA", role = "Sekretaris Desa", deviceId = "DEVICE_SIM_002", faceRegistered = true, score = 95),
                        User(nip = "19880112003", name = "ANDI KUSUMA", role = "Kaur Keuangan", deviceId = "DEVICE_SIM_003", faceRegistered = true, score = 92),
                        User(nip = "19900918004", name = "RINA SETIAWATI", role = "Kaur Tata Usaha dan Umum", deviceId = "DEVICE_SIM_004", faceRegistered = true, score = 88),
                        User(nip = "19921105005", name = "BUDI HARTONO", role = "Kaur Perencanaan", deviceId = "DEVICE_SIM_005", faceRegistered = true, score = 94),
                        User(nip = "19850720006", name = "DEDI SURYADI", role = "Kasi Pemerintahan", deviceId = "DEVICE_SIM_006", faceRegistered = false, score = 91),
                        User(nip = "19890425007", name = "SITI MARINA", role = "Kasi Kesejahteraan", deviceId = "DEVICE_SIM_007", faceRegistered = false, score = 90),
                        User(nip = "19940810008", name = "EKO PRASETYO", role = "Kasi Pelayanan", deviceId = "DEVICE_SIM_008", faceRegistered = false, score = 87),
                        User(nip = "19811212009", name = "JAJANG SUHERMAN", role = "Kepala Dusun", deviceId = "DEVICE_SIM_009", faceRegistered = true, score = 93),
                        User(nip = "19951010010", name = "AHMAD RIZAL", role = "Staf Desa", deviceId = "DEVICE_SIM_010", faceRegistered = true, score = 85),
                        User(nip = "19980202011", name = "MEI CHANDRA", role = "Operator Desa", deviceId = "DEVICE_SIM_011", faceRegistered = true, score = 96),
                        User(nip = "19750303012", name = "DADANG SUTISNA", role = "Linmas Desa", deviceId = "DEVICE_SIM_012", faceRegistered = true, score = 97),
                        User(nip = "19800606013", name = "UJAN WARINGAT", role = "Mantri Tani Desa", deviceId = "DEVICE_SIM_013", faceRegistered = true, score = 89)
                    )
                    users.forEach { dao.insertUser(it) }

                    // 2. Prepopulate Geofences
                    val geofences = listOf(
                        GeofenceZone(name = "Kantor Desa (Pusat)", latitude = -6.9175, longitude = 107.6191, radiusMeters = 100.0),
                        GeofenceZone(name = "Balai Desa", latitude = -6.9185, longitude = 107.6185, radiusMeters = 80.0),
                        GeofenceZone(name = "Aula Desa", latitude = -6.9165, longitude = 107.6201, radiusMeters = 75.0),
                        GeofenceZone(name = "Gudang Logistik", latitude = -6.9190, longitude = 107.6175, radiusMeters = 120.0),
                        GeofenceZone(name = "Kawasan Proyek Dusun", latitude = -6.9212, longitude = 107.6234, radiusMeters = 150.0)
                    )
                    geofences.forEach { dao.insertGeofence(it) }

                    // 3. Prepopulate Shift Setting
                    dao.insertShiftSetting(ShiftSetting(id = 1, checkInTime = "08:00", checkOutTime = "16:00"))

                    // 4. Prepopulate initial Attendance logs
                    val logs = listOf(
                        AttendanceLog(
                            userId = 2,
                            userName = "FITRI AMALIA",
                            userRole = "Sekretaris Desa",
                            type = "Masuk",
                            status = "Hadir",
                            timestamp = System.currentTimeMillis() - 4 * 60 * 60 * 1000, // 4 hours ago
                            latitude = -6.9174,
                            longitude = 107.6191,
                            locationName = "Kantor Desa (Pusat)",
                            photoBytes = null,
                            livenessActions = "Berkedip, Senyum",
                            notes = "Presensi pagi lancar."
                        ),
                        AttendanceLog(
                            userId = 3,
                            userName = "ANDI KUSUMA",
                            userRole = "Kaur Keuangan",
                            type = "Masuk",
                            status = "Hadir",
                            timestamp = System.currentTimeMillis() - 3 * 60 * 60 * 1000, // 3 hours ago
                            latitude = -6.91749,
                            longitude = 107.61912,
                            locationName = "Kantor Desa (Pusat)",
                            photoBytes = null,
                            livenessActions = "Menoleh kiri, Berkedip",
                            notes = "Menyiapkan berkas pencairan ADD."
                        ),
                        AttendanceLog(
                            userId = 12,
                            userName = "DADANG SUTISNA",
                            userRole = "Linmas Desa",
                            type = "Masuk",
                            status = "Hadir",
                            timestamp = System.currentTimeMillis() - 2 * 60 * 60 * 1000 - 45 * 60000, // 2h45m ago
                            latitude = -6.91842,
                            longitude = 107.61848,
                            locationName = "Balai Desa",
                            photoBytes = null,
                            livenessActions = "Senyum, Menoleh kanan",
                            notes = "Penjagaan ketat pagi hari."
                        ),
                        AttendanceLog(
                            userId = 9,
                            userName = "JAJANG SUHERMAN",
                            userRole = "Kepala Dusun",
                            type = "Masuk",
                            status = "Tugas Lapangan",
                            timestamp = System.currentTimeMillis() - 2 * 60 * 60 * 1000, // 2 hours ago
                            latitude = -6.9212,
                            longitude = 107.6234,
                            locationName = "Dusun Cibodas",
                            photoBytes = null,
                            livenessActions = null,
                            notes = "Monitoring saluran irigasi Dusun Cibodas"
                        ),
                        AttendanceLog(
                            userId = 4,
                            userName = "RINA SETIAWATI",
                            userRole = "Kaur Tata Usaha dan Umum",
                            type = "Masuk",
                            status = "Terlambat",
                            timestamp = System.currentTimeMillis() - 1 * 60 * 60 * 1000, // 1 hour ago
                            latitude = -6.91752,
                            longitude = 107.61908,
                            locationName = "Kantor Desa (Pusat)",
                            photoBytes = null,
                            livenessActions = "Senyum, Berkedip",
                            notes = "Ban bocor di jalan, izin terlambat 15 menit."
                        )
                    )
                    logs.forEach { dao.insertAttendanceLog(it) }

                    // 5. Prepopulate initial leave request
                    val leave = LeaveRequest(
                        userId = 7,
                        userName = "SITI MARINA",
                        userRole = "Kasi Kesejahteraan",
                        type = "Sakit",
                        startDate = "2026-06-10",
                        endDate = "2026-06-11",
                        reason = "Sakit flu berat, disarankan dokter istirahat total.",
                        attachmentPath = "SURAT_DOKTER_STUB",
                        status = "Pending"
                    )
                    dao.insertLeaveRequest(leave)
                }
            }
        }
    }
}
