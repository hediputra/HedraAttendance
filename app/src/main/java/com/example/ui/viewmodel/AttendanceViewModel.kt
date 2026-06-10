package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.*

class AttendanceViewModel(
    application: Application,
    private val repository: AppRepository
) : AndroidViewModel(application) {

    // --- MAIN EXPOSED DATA FLOWS ---
    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttendanceLogs: StateFlow<List<AttendanceLog>> = repository.allAttendanceLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLeaveRequests: StateFlow<List<LeaveRequest>> = repository.allLeaveRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGeofences: StateFlow<List<GeofenceZone>> = repository.allGeofences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shiftSetting: StateFlow<ShiftSetting> = repository.shiftSetting
        .map { it ?: ShiftSetting() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShiftSetting())

    // --- ACTIVE USER SESSION STATE ---
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // --- SECURITY & DEVICE SIMULATION ---
    val simulatedDeviceId = "DEVICE_SIM_001" // Current device's hardcoded ID for simulation
    
    private val _isDeviceRooted = MutableStateFlow(false)
    val isDeviceRooted: StateFlow<Boolean> = _isDeviceRooted.asStateFlow()

    private val _isMockLocationEnabled = MutableStateFlow(false)
    val isMockLocationEnabled: StateFlow<Boolean> = _isMockLocationEnabled.asStateFlow()

    // --- SIMULATED GPS POSITION ---
    // Default to Bandung, Indonesia (-6.9175, 107.6191) which matches Kantor Desa
    private val _simulatedLatitude = MutableStateFlow(-6.9175)
    val simulatedLatitude: StateFlow<Double> = _simulatedLatitude.asStateFlow()

    private val _simulatedLongitude = MutableStateFlow(107.6191)
    val simulatedLongitude: StateFlow<Double> = _simulatedLongitude.asStateFlow()

    private val _selectedLocationName = MutableStateFlow("Kantor Desa (Pusat)")
    val selectedLocationName: StateFlow<String> = _selectedLocationName.asStateFlow()

    // --- REAL DEVICE GPS TRACKING ---
    private val _isRealGpsActive = MutableStateFlow(false)
    val isRealGpsActive: StateFlow<Boolean> = _isRealGpsActive.asStateFlow()

    private val _isGpsRetrieving = MutableStateFlow(false)
    val isGpsRetrieving: StateFlow<Boolean> = _isGpsRetrieving.asStateFlow()

    // --- FACE REGISTER STATE ---
    private val _faceRegisterStep = MutableStateFlow(0) // 0: Not started, 1: Front, 2: Left, 3: Right, 4: Top, 5: Bottom, 6: Success
    val faceRegisterStep: StateFlow<Int> = _faceRegisterStep.asStateFlow()

    // --- LIVENESS PROMPT STATE ---
    private val _activeLivenessAction = MutableStateFlow("") // "Berkedip", "Senyum", "Menoleh Kiri", "Menoleh Kanan"
    val activeLivenessAction: StateFlow<String> = _activeLivenessAction.asStateFlow()

    private val _livenessSucceeded = MutableStateFlow(false)
    val livenessSucceeded: StateFlow<Boolean> = _livenessSucceeded.asStateFlow()

    // --- SIGNATURE DRAW STATE ---
    private val _kepalaDesaSignature = MutableStateFlow<String?>(null) // base64 or drawn status
    val kepalaDesaSignature: StateFlow<String?> = _kepalaDesaSignature.asStateFlow()

    // --- UI ALERTS & PUSH NOTIFICATIONS ---
    private val _notifications = MutableStateFlow<List<String>>(
        listOf(
            "Sistem: Selamat datang di HEDRA Attendance v1.0",
            "Lintas info: Jam kerja saat ini diatur 08:00 - 16:00 WIB",
            "Siti Marina (Kasi Kesejahteraan) mengajukan surat sakit baru."
        )
    )
    val notifications: StateFlow<List<String>> = _notifications.asStateFlow()

    // --- STATE OF PENDING ATTACHMENT SHIELD (Base64 simulated camera snapshot) ---
    private val _capturedPhotoBase64 = MutableStateFlow<String?>(null)
    val capturedPhotoBase64: StateFlow<String?> = _capturedPhotoBase64.asStateFlow()

    init {
        // Start any periodic check or updates if necessary
    }

    // --- SESSION METHODS ---
    fun setSimulatedLocation(name: String, lat: Double, lng: Double) {
        _selectedLocationName.value = name
        _simulatedLatitude.value = lat
        _simulatedLongitude.value = lng
    }

    fun setRealGpsActive(active: Boolean) {
        _isRealGpsActive.value = active
    }

    /**
     * Verifies if the user is within the specific allowable radius of the main village office coordinates.
     * Uses Android's Geolocation API / FusedLocationProviderClient to obtain absolute coordinates.
     */
    fun verifyLocationWithAndroidGeolocationApi(
        context: android.content.Context,
        onVerificationResult: (isWithinRadius: Boolean, currentLat: Double, currentLng: Double, distanceMeters: Double, matchedZoneName: String, message: String) -> Unit
    ) {
        // Check permission
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            onVerificationResult(false, 0.0, 0.0, 0.0, "", "Izin akses lokasi (GPS) belum diizinkan oleh perangkat.")
            return
        }

        _isGpsRetrieving.value = true
        try {
            val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location: android.location.Location? ->
                    if (location != null) {
                        val currentLat = location.latitude
                        val currentLng = location.longitude

                        // Detect mock location
                        val isMock = location.isFromMockProvider
                        if (isMock) {
                            _isGpsRetrieving.value = false
                            onVerificationResult(false, currentLat, currentLng, 0.0, "", "Geofence Block: Fake GPS / Mock Location Terdeteksi di koordinat riil!")
                            return@addOnSuccessListener
                        }

                        // Run geofence zone verification
                        viewModelScope.launch {
                            val zones = repository.allGeofences.first()
                            var matchedZone: GeofenceZone? = null
                            var minDistance = Double.MAX_VALUE

                            zones.forEach { zone ->
                                val distance = calculateDistanceInMeters(
                                    currentLat, currentLng,
                                    zone.latitude, zone.longitude
                                )
                                if (distance <= zone.radiusMeters && distance < minDistance) {
                                    minDistance = distance
                                    matchedZone = zone
                                }
                            }

                            _isGpsRetrieving.value = false
                            if (matchedZone != null) {
                                // Match found, within radius
                                _simulatedLatitude.value = currentLat
                                _simulatedLongitude.value = currentLng
                                _selectedLocationName.value = matchedZone!!.name
                                onVerificationResult(
                                    true,
                                    currentLat,
                                    currentLng,
                                    minDistance,
                                    matchedZone!!.name,
                                    "Terverifikasi: Berada di dalam radius Zona ${matchedZone!!.name} (${"%.1f".format(minDistance)} meter)."
                                )
                            } else {
                                // Gagal, tapi kita tetapkan koordinat aslinya agar user tahu posisinya
                                _simulatedLatitude.value = currentLat
                                _simulatedLongitude.value = currentLng
                                _selectedLocationName.value = "Di Luar Jangkauan Kantor Desa"

                                val officeZone = zones.find { it.name.contains("Pusat") || it.name.contains("Kantor") } ?: zones.firstOrNull()
                                val distanceToOffice = if (officeZone != null) {
                                    calculateDistanceInMeters(
                                        currentLat, currentLng,
                                        officeZone.latitude, officeZone.longitude
                                    )
                                } else 0.0

                                val officeName = officeZone?.name ?: "Kantor Desa"
                                onVerificationResult(
                                    false,
                                    currentLat,
                                    currentLng,
                                    distanceToOffice,
                                    officeName,
                                    "Gagal Verifikasi: Anda berada di luar radius $officeName. Jarak Anda: ${"%.1f".format(distanceToOffice)}m (Radius Max: ${officeZone?.radiusMeters?.toInt() ?: 100}m)."
                                )
                            }
                        }
                    } else {
                        _isGpsRetrieving.value = false
                        onVerificationResult(false, 0.0, 0.0, 0.0, "", "Gagal membaca sinyal GPS aktual. Gunakan simulasi di emulator jika sensor real tidak tersedia.")
                    }
                }
                .addOnFailureListener { exception ->
                    _isGpsRetrieving.value = false
                    onVerificationResult(false, 0.0, 0.0, 0.0, "", "Kesalahan Sensor GPS: ${exception.localizedMessage}")
                }
        } catch (e: SecurityException) {
            _isGpsRetrieving.value = false
            onVerificationResult(false, 0.0, 0.0, 0.0, "", "Keamanan GPS: Izin lokasi dibatalkan sistem.")
        }
    }

    fun loginWithNip(nip: String, onResult: (Boolean, String) -> Unit) {
        loginWithNipAndPassword(nip, "123456", onResult)
    }

    fun loginWithNipAndPassword(nip: String, passwordEntered: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            if (_isDeviceRooted.value) {
                onResult(false, "Keamanan Terganggu: Perangkat Terdeteksi ROOT! Aplikasi tidak dapat berjalan.")
                return@launch
            }

            val user = repository.getUserByNip(nip)
            if (user != null) {
                if (user.password != passwordEntered) {
                    onResult(false, "Sandi Salah: Password salah untuk Employee ID / NIP $nip.")
                    return@launch
                }
                // Device Binding Check
                if (user.deviceId.isNotEmpty() && user.deviceId != simulatedDeviceId) {
                    onResult(false, "Device Binding Error: Akun Anda terikat pada perangkat lain (UID: ${user.deviceId}). Silakan lakukan unbind / hubungi admin desa.")
                } else {
                    val updated = user.copy(isLoggedIn = true, deviceId = simulatedDeviceId)
                    repository.updateUser(updated)
                    _currentUser.value = updated
                    addNotification("Sistem: Login berhasil sebagai ${user.name} (${user.role})")
                    onResult(true, "Selamat datang, ${user.name}!")
                }
            } else {
                onResult(false, "NIP / Employee ID tidak terdaftar. Periksa kembali atau hubungi Sekretaris Desa.")
            }
        }
    }

    fun activateAccountAndBindDevice(nip: String, passwordEntered: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            if (_isDeviceRooted.value) {
                onResult(false, "Keamanan Terganggu: Perangkat Terdeteksi ROOT! Aktivasi dibatalkan.")
                return@launch
            }

            val user = repository.getUserByNip(nip)
            if (user != null) {
                if (user.password != passwordEntered) {
                    onResult(false, "Sandi Salah: Password salah.")
                    return@launch
                }
                
                // Bind to local simulated active device, overriding previous binding
                val updated = user.copy(deviceId = simulatedDeviceId)
                repository.updateUser(updated)
                addNotification("Sistem: Akun ${user.name} berhasil diaktivasi pada perangkat ini (${simulatedDeviceId})")
                onResult(true, "Aktivasi Berhasil! Akun ${user.name} kini terikat pada perangkat ini (${simulatedDeviceId}). Silakan login.")
            } else {
                onResult(false, "NIP / Employee ID tidak ditemukan.")
            }
        }
    }

    fun registerNewUserWithFace(
        name: String,
        nip: String,
        role: String,
        passwordEntered: String,
        deviceId: String,
        faceTemplatePath: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            if (_isDeviceRooted.value) {
                onResult(false, "Keamanan Terganggu: Perangkat Terdeteksi ROOT! Registrasi dibatalkan.")
                return@launch
            }
            
            val existing = repository.getUserByNip(nip)
            if (existing != null) {
                onResult(false, "Error: NIP / Employee ID $nip sudah digunakan oleh pengguna lain!")
                return@launch
            }
            
            val newUser = User(
                name = name,
                nip = nip,
                role = role,
                password = passwordEntered,
                deviceId = deviceId,
                faceRegistered = true,
                faceTemplatePath = faceTemplatePath,
                isLoggedIn = true,
                score = 100
            )
            repository.insertUser(newUser)
            _currentUser.value = newUser
            addNotification("Sistem: Akun ${name} berhasil dibuat & terikat pada perangkat ini (${deviceId}) dengan Face ID.")
            onResult(true, "Registrasi Berhasil! Selamat datang, ${name}!")
        }
    }

    fun logout() {
        val user = _currentUser.value
        if (user != null) {
            viewModelScope.launch {
                val updated = user.copy(isLoggedIn = false)
                repository.updateUser(updated)
                _currentUser.value = null
                _capturedPhotoBase64.value = null
                _livenessSucceeded.value = false
                _activeLivenessAction.value = ""
                addNotification("Sistem: ${user.name} keluar dari akun.")
            }
        }
    }

    fun toggleRootDetection(enabled: Boolean) {
        _isDeviceRooted.value = enabled
        if (enabled && _currentUser.value != null) {
            // Force logout if rooted
            logout()
            addNotification("Keamanan: Sinyal ROOT terdeteksi! Sesi dimatikan.")
        }
    }

    fun toggleMockLocation(enabled: Boolean) {
        _isMockLocationEnabled.value = enabled
        addNotification("Sistem GPS: " + if (enabled) "Fake GPS Terdeteksi!" else "Mode GPS murni.")
    }

    // --- FACE REGISTRATION FLOW ---
    fun startFaceRegistration() {
        _faceRegisterStep.value = 1
    }

    fun advanceFaceRegistrationStep() {
        val currentStep = _faceRegisterStep.value
        if (currentStep in 1..5) {
            _faceRegisterStep.value = currentStep + 1
            if (_faceRegisterStep.value == 6) {
                // Complete registration in DB
                viewModelScope.launch {
                    val user = _currentUser.value
                    if (user != null) {
                        val updated = user.copy(faceRegistered = true, faceTemplatePath = "TEMPLATE_MEMBER_${user.id}")
                        repository.updateUser(updated)
                        _currentUser.value = updated
                        addNotification("AI Face Recognition: Template wajah ${user.name} berhasil dibuat.")
                    }
                }
            }
        }
    }

    fun resetFaceRegistration() {
        _faceRegisterStep.value = 0
    }

    // --- LIVENESS FLOW ---
    fun generateRandomLivenessAction() {
        val actions = listOf("Berkedip", "Senyum", "Menoleh Kiri", "Menoleh Kanan")
        _activeLivenessAction.value = actions.random()
        _livenessSucceeded.value = false
    }

    fun triggerLivenessSuccess() {
        _livenessSucceeded.value = true
        addNotification("AI Liveness: Sensor wajah mendeteksi obyek hidup (${_activeLivenessAction.value} ✅ TRUE)")
    }

    fun resetLiveness() {
        _activeLivenessAction.value = ""
        _livenessSucceeded.value = false
    }

    // --- ATTENDANCE ACTIONS ---
    fun performAttendance(
        type: String, // "Masuk" or "Pulang"
        isTugasLap: Boolean = false,
        lapNotes: String = "",
        photoBase64: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = _currentUser.value ?: run {
            onResult(false, "Sesi tidak ditemukan atau kedaluwarsa.")
            return
        }

        if (_isDeviceRooted.value) {
            onResult(false, "Perangkat ROOT terdeteksi. Akses ditolak!")
            return
        }

        if (_isMockLocationEnabled.value) {
            onResult(false, "Geofence Block: Fake GPS / Mock Location Terdeteksi! Matikan Fake-GPS Anda.")
            return
        }

        // Liveness & Face check
        if (!isTugasLap) {
            if (!user.faceRegistered) {
                onResult(false, "Wajah Belum Terdaftar. Lakukan Registrasi Wajah di menu profil Anda terlebih dahulu.")
                return
            }
            if (!_livenessSucceeded.value) {
                onResult(false, "Verifikasi gagal: Silakan lakukan Liveness Detection (Ambil foto dan ikuti instruksi AI).")
                return
            }
        }

        viewModelScope.launch {
            // Geofence Validation
            val currentLat = _simulatedLatitude.value
            val currentLng = _simulatedLongitude.value
            
            var matchedZone: GeofenceZone? = null
            var minDistance = Double.MAX_VALUE

            // Measure distances to all zones
            repository.allGeofences.first().forEach { zone ->
                val distance = calculateDistanceInMeters(
                    currentLat, currentLng,
                    zone.latitude, zone.longitude
                )
                if (distance <= zone.radiusMeters && distance < minDistance) {
                    minDistance = distance
                    matchedZone = zone
                }
            }

            val status: String
            val locationName: String

            if (isTugasLap) {
                status = "Tugas Lapangan"
                locationName = "Tugas: ${_selectedLocationName.value} (Lat:${"%.4f".format(currentLat)}, Lng:${"%.4f".format(currentLng)})"
            } else {
                if (matchedZone == null) {
                    onResult(false, "Berada di luar jangkauan Geofence Kantor/Balai Desa. Radius maksimal adalah 50 - 200 meter.")
                    return@launch
                }
                
                locationName = matchedZone!!.name
                
                // Early/Late check
                val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                val currentMinute = java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)
                val limitHour = 8 // threshold for late (from shiftSetting, typically 08:00)
                
                status = if (type == "Masuk") {
                    if (currentHour > limitHour || (currentHour == limitHour && currentMinute > 15)) {
                        "Terlambat"
                    } else {
                        "Hadir"
                    }
                } else {
                    "Hadir"
                }
            }

            val log = AttendanceLog(
                userId = user.id,
                userName = user.name,
                userRole = user.role,
                type = type,
                status = status,
                timestamp = System.currentTimeMillis(),
                latitude = currentLat,
                longitude = currentLng,
                locationName = locationName,
                photoBytes = photoBase64 ?: _capturedPhotoBase64.value,
                livenessActions = if (isTugasLap) null else _activeLivenessAction.value,
                notes = if (isTugasLap) lapNotes else "Absensi $type normal via GPS & Face ID"
            )

            repository.insertAttendanceLog(log)
            addNotification("Kehadiran: ${user.name} berhasil mengisi Absen $type (${status}) @ $locationName")
            
            // Clean liveness temp keys
            _livenessSucceeded.value = false
            _activeLivenessAction.value = ""
            _capturedPhotoBase64.value = null

            onResult(true, "Absensi $type Berhasil! Status Kehadiran: $status")
        }
    }

    // --- LEAVE ACTIONS ---
    fun submitLeaveRequest(
        type: String,
        startDate: String,
        endDate: String,
        reason: String,
        attachmentPath: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = _currentUser.value ?: run {
            onResult(false, "Sesi tidak ditemukan.")
            return
        }

        viewModelScope.launch {
            val req = LeaveRequest(
                userId = user.id,
                userName = user.name,
                userRole = user.role,
                type = type,
                startDate = startDate,
                endDate = endDate,
                reason = reason,
                attachmentPath = attachmentPath,
                status = "Pending"
            )
            repository.insertLeaveRequest(req)
            addNotification("Sistem Izin: Pengajuan ${type} dari ${user.name} berhasil diajukan.")
            onResult(true, "Pengajuan $type berhasil disampaikan! Menunggu persetujuan Sekretaris Desa.")
        }
    }

    // --- SECRETARY / KEPALA DESA / ADMIN METRIC ACTIONS ---
    fun approveLeaveRequest(request: LeaveRequest, approved: Boolean) {
        viewModelScope.launch {
            val newStatus = if (approved) "Disetujui" else "Ditolak"
            val updated = request.copy(status = newStatus)
            repository.updateLeaveRequest(updated)
            
            // If approved, insert mock attendance logs for those dates to keep records complete
            if (approved) {
                val log = AttendanceLog(
                    userId = request.userId,
                    userName = request.userName,
                    userRole = request.userRole,
                    type = "Izin",
                    status = request.type, // "Sakit", "Izin", "Cuti"
                    timestamp = System.currentTimeMillis(),
                    latitude = 0.0,
                    longitude = 0.0,
                    locationName = "Disetujui: " + request.reason,
                    photoBytes = null,
                    livenessActions = null,
                    notes = "Izin ${request.type} dari ${request.startDate} s/d ${request.endDate}"
                )
                repository.insertAttendanceLog(log)
            }
            
            addNotification("Sistem: Izin ${request.type} ${request.userName} telah ${newStatus} oleh Sekretaris Desa.")
        }
    }

    fun applyShiftSettings(checkIn: String, checkOut: String) {
        viewModelScope.launch {
            repository.setShiftSetting(ShiftSetting(id = 1, checkInTime = checkIn, checkOutTime = checkOut))
            addNotification("Konfigurasi: Jadwal kerja diubah menjadi $checkIn s/d $checkOut WIB.")
        }
    }

    fun addGeofence(name: String, lat: Double, lng: Double, radius: Double) {
        viewModelScope.launch {
            val zone = GeofenceZone(name = name, latitude = lat, longitude = lng, radiusMeters = radius)
            repository.insertGeofence(zone)
            addNotification("Konfigurasi: Menambahkan lokasi Geofence baru: $name")
        }
    }

    fun removeGeofence(zone: GeofenceZone) {
        viewModelScope.launch {
            repository.deleteGeofence(zone)
            addNotification("Konfigurasi: Menghapus lokasi Geofence: ${zone.name}")
        }
    }

    fun resetDeviceBinding(user: User) {
        viewModelScope.launch {
            val updated = user.copy(deviceId = "")
            repository.updateUser(updated)
            addNotification("Operator: Reset device binding untuk ${user.name} berhasil.")
        }
    }

    fun addVillageUser(name: String, nip: String, role: String, deviceId: String) {
        viewModelScope.launch {
            val user = User(name = name, nip = nip, role = role, deviceId = deviceId)
            repository.insertUser(user)
            addNotification("Sistem: Berhasil mendaftarkan perangkat desa baru: $name.")
        }
    }

    fun removeVillageUser(user: User) {
        viewModelScope.launch {
            repository.deleteUser(user)
            addNotification("Sistem: Menghapus data perangkat desa: ${user.name}.")
        }
    }

    fun setKepalaDesaSignature(signature: String?) {
        _kepalaDesaSignature.value = signature
        if (signature != null) {
            addNotification("Kepala Desa: Menandatangani rekap kehadiran desa hari ini.")
        }
    }

    fun addNotification(message: String) {
        val currentList = _notifications.value.toMutableList()
        currentList.add(0, "[${getFormattedTime()}] $message")
        if (currentList.size > 20) currentList.removeLast()
        _notifications.value = currentList
    }

    fun setCapturedPhoto(photo: String?) {
        _capturedPhotoBase64.value = photo
    }

    // --- MATH HELPERS ---
    private fun calculateDistanceInMeters(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val earthRadius = 6371000.0 // meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }

    private fun getFormattedTime(): String {
        val cal = java.util.Calendar.getInstance()
        return "%02d:%02d".format(cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
    }
}

class AttendanceViewModelFactory(
    private val application: Application,
    private val repository: AppRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AttendanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AttendanceViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
