package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.viewmodel.AttendanceViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(viewModel: AttendanceViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allLogs by viewModel.allAttendanceLogs.collectAsStateWithLifecycle()
    val allLeaves by viewModel.allLeaveRequests.collectAsStateWithLifecycle()
    val allGeofences by viewModel.allGeofences.collectAsStateWithLifecycle()
    val shiftSetting by viewModel.shiftSetting.collectAsStateWithLifecycle()

    val isRooted by viewModel.isDeviceRooted.collectAsStateWithLifecycle()
    val isMockLocation by viewModel.isMockLocationEnabled.collectAsStateWithLifecycle()

    val simulatedLat by viewModel.simulatedLatitude.collectAsStateWithLifecycle()
    val simulatedLng by viewModel.simulatedLongitude.collectAsStateWithLifecycle()
    val simulatedLocName by viewModel.selectedLocationName.collectAsStateWithLifecycle()

    val faceRegisterStep by viewModel.faceRegisterStep.collectAsStateWithLifecycle()
    val activeLivenessAction by viewModel.activeLivenessAction.collectAsStateWithLifecycle()
    val livenessSucceeded by viewModel.livenessSucceeded.collectAsStateWithLifecycle()
    val signature by viewModel.kepalaDesaSignature.collectAsStateWithLifecycle()

    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    // Screen State: 0: Clock, 1: History & Leaves, 2: Admins/Dashboards, 3: Ecosystem & Leaderboard
    var selectedTab by remember { mutableStateOf(0) }
    var showRegisterScreen by remember { mutableStateOf(false) }

    // Navigation Shell
    if (currentUser == null) {
        if (showRegisterScreen) {
            RegisterScreen(
                viewModel = viewModel,
                onRegisterSuccess = { msg ->
                    showRegisterScreen = false
                    selectedTab = 0
                },
                onRegisterFailed = { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                },
                onBackToLogin = {
                    showRegisterScreen = false
                }
            )
        } else {
            LoginScreen(
                viewModel = viewModel,
                allUsers = allUsers,
                isRooted = isRooted,
                isMockLocation = isMockLocation,
                onLoginSuccess = { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    selectedTab = 0
                },
                onLoginFailed = { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                },
                onNavigateToRegister = {
                    showRegisterScreen = true
                }
            )
        }
    } else {
        val user = currentUser!!
        val isLinmasOrTaniOrDusun = user.role == "Linmas Desa" || user.role == "Mantri Tani Desa" || user.role == "Kepala Dusun"

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "H",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    fontFamily = FontFamily.SansSerif
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    "HEDRA Attendance",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Desa Cibodas".uppercase(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.addNotification("Sistem: Sinkronisasi data ke cloud server desa berhasil.") }) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = "Sync Data",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.logout()
                                Toast.makeText(context, "Sesi keluar berhasil", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Logout,
                                contentDescription = "Logout",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.shadow(1.dp)
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Presensi", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                        icon = { Icon(Icons.Filled.Camera, contentDescription = "Presensi") },
                        modifier = Modifier.testTag("nav_tab_presensi")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Riwayat", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                        icon = { Icon(Icons.Filled.HistoryToggleOff, contentDescription = "Riwayat") },
                        modifier = Modifier.testTag("nav_tab_riwayat")
                    )
                    
                    // Show Dashboard context only if Kades, Sekdes, or Admin
                    val needsDashboardTab = user.role == "Kepala Desa" || user.role == "Sekretaris Desa" || user.role == "Operator Desa"
                    if (needsDashboardTab) {
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            label = { Text("Dashboard", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                            icon = { Icon(Icons.Filled.Dashboard, contentDescription = "Dashboard") },
                            modifier = Modifier.testTag("nav_tab_dashboard")
                        )
                    }

                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        label = { Text("Kinerja", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                        icon = { Icon(Icons.Filled.WorkspacePremium, contentDescription = "Kinerja") },
                        modifier = Modifier.testTag("nav_tab_leaderboard")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when (selectedTab) {
                    0 -> AttendanceTab(
                        viewModel = viewModel,
                        user = user,
                        isMockLocation = isMockLocation,
                        simulatedLat = simulatedLat,
                        simulatedLng = simulatedLng,
                        simulatedLocName = simulatedLocName,
                        allGeofences = allGeofences,
                        activeLivenessAction = activeLivenessAction,
                        livenessSucceeded = livenessSucceeded,
                        faceRegisterStep = faceRegisterStep
                    )
                    1 -> PersonalHistoryTab(
                        viewModel = viewModel,
                        user = user,
                        allLogs = allLogs,
                        allLeaves = allLeaves
                    )
                    2 -> ExtendedAdminTab(
                        viewModel = viewModel,
                        user = user,
                        allUsers = allUsers,
                        allLogs = allLogs,
                        allLeaves = allLeaves,
                        allGeofences = allGeofences,
                        shiftSetting = shiftSetting,
                        signature = signature
                    )
                    3 -> LeaderboardTab(
                        viewModel = viewModel,
                        allUsers = allUsers
                    )
                }
            }
        }
    }
}

// ============================================
// LOGIN SCREEN & SIMULATORS
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AttendanceViewModel,
    allUsers: List<User>,
    isRooted: Boolean,
    isMockLocation: Boolean,
    onLoginSuccess: (String) -> Unit,
    onLoginFailed: (String) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var nipInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var showNipPicker by remember { mutableStateOf(false) }
    var showActivationDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A), // Slate-900 / PolishBgDark
                        Color(0xFF1E293B)  // Slate-800 / PolishSurfaceDark
                    )
                )
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(28.dp))
        
        // App Identity Header (Polished Circular Indigo Logo wrapper)
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Color(0xFF4F46E5)) // Polish Indigo
                .border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Fingerprint,
                contentDescription = "HEDRA Fingerprint",
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "HEDRA Attendance",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            letterSpacing = 1.sp
        )
        Text(
            "Smart Attendance System Desa Terintegrasi",
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // LOGIN FORM CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "AUTENTIKASI SSO DESA",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF818CF8), // Soft Indigo Accent
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = nipInput,
                    onValueChange = { nipInput = it },
                    label = { Text("Employee ID / NIP", color = Color(0xFF94A3B8)) },
                    placeholder = { Text("Contoh: 19780512001", color = Color(0xFF64748B)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF818CF8),
                        unfocusedBorderColor = Color(0xFF475569)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nip_input_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Password Akun", color = Color(0xFF94A3B8)) },
                    placeholder = { Text("Masukkan sandi", color = Color(0xFF64748B)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Password UI Icon",
                            tint = Color(0xFF94A3B8)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = "Tampilkan Sandi",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    },
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF818CF8),
                        unfocusedBorderColor = Color(0xFF475569)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_input_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Suggest Quick Login Profiles
                Button(
                    onClick = { showNipPicker = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_picker_trigger")
                ) {
                    Icon(Icons.Filled.SupervisedUserCircle, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih Profil Jabatan (Simulasi)", color = Color.White, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (nipInput.isEmpty()) {
                            onLoginFailed("NIP/Employee ID wajib diisi.")
                        } else {
                            viewModel.loginWithNipAndPassword(nipInput, passwordInput) { success, msg ->
                                if (success) onLoginSuccess(msg) else onLoginFailed(msg)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_login_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), // Polish Accent Emerald
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("MASUK SISTEM", fontWeight = FontWeight.Bold, color = Color.White)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Belum ikat perangkat?",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            "Aktivasi / Ikat Akun",
                            color = Color(0xFF818CF8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { showActivationDialog = true }
                                .testTag("activate_account_link")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Belum punya akun?",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            "Daftar & Rekam Wajah",
                            color = Color(0xFF34D399), // Emerald Color accent
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onNavigateToRegister() }
                                .testTag("register_account_link")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ADVANCED SECURITY LAB / SIMULATOR CONTROL PANEL
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2230)),
            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Icon(
                        Icons.Filled.CrisisAlert,
                        contentDescription = "Threat Simulation",
                        tint = Color(0xFFEF4444)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Laboratorium Keamanan AI & GPS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFFF1F5F9)
                    )
                }
                
                Text(
                    "Simulasi ini memungkinkan pengujian proteksi manipulasi device binding, fake GPS spoofing, dan root security",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Rooted Simulator Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rooted Device Signal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Simulasikan status Android ROOT (Sistem Blokir)", fontSize = 10.sp, color = Color(0xFF64748B))
                    }
                    Switch(
                        checked = isRooted,
                        onCheckedChange = { viewModel.toggleRootDetection(it) },
                        modifier = Modifier.testTag("root_toggle_simulation")
                    )
                }

                Divider(color = Color(0xFF334155), modifier = Modifier.padding(vertical = 10.dp))

                // GPS Spoof Detector Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fake GPS Spoofing Active", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Aktifkan sinyal modul Mock Location (Kades memantau)", fontSize = 10.sp, color = Color(0xFF64748B))
                    }
                    Switch(
                        checked = isMockLocation,
                        onCheckedChange = { viewModel.toggleMockLocation(it) },
                        modifier = Modifier.testTag("gps_mock_toggle")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }

    // Role NIP dialog pop-up picker for seamless simulator UI exploration
    if (showNipPicker) {
        Dialog(onDismissRequest = { showNipPicker = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Daftar Perangkat Desa Seeded",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Text(
                        "Tap pada salah satu data untuk langsung mengisi NIP log masuk:",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allUsers) { profile ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        nipInput = profile.nip
                                        passwordInput = "123456"
                                        showNipPicker = false
                                        viewModel.addNotification("Sistem: Profil ${profile.name} dimuat ke form.")
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF334155))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4F46E5)), // Polish Indigo
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            profile.name.take(1),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(profile.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(profile.role, color = Color(0xFF94A3B8), fontSize = 11.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("NIP: ${profile.nip}", color = Color(0xFF818CF8), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(
                        onClick = { showNipPicker = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("TUTUP", color = Color(0xFFEF4444))
                    }
                }
            }
        }
    }

    if (showActivationDialog) {
        Dialog(onDismissRequest = { showActivationDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Smartphone,
                            contentDescription = "Device Binding Activation",
                            tint = Color(0xFF818CF8),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        "Aktivasi & Ikat Perangkat",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "Gunakan fitur ini untuk mendaftarkan dan mengikat perangkat aktif Anda (UID: ${viewModel.simulatedDeviceId}) ke akun perangkat desa Anda.",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    var actNip by remember { mutableStateOf("") }
                    var actPassword by remember { mutableStateOf("") }
                    var actPassVisible by remember { mutableStateOf(false) }

                    OutlinedTextField(
                        value = actNip,
                        onValueChange = { actNip = it },
                        label = { Text("Employee ID / NIP", color = Color(0xFF94A3B8)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF818CF8),
                            unfocusedBorderColor = Color(0xFF475569)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("activation_nip_field"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = actPassword,
                        onValueChange = { actPassword = it },
                        label = { Text("Password Akun", color = Color(0xFF94A3B8)) },
                        singleLine = true,
                        visualTransformation = if (actPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { actPassVisible = !actPassVisible }) {
                                Icon(
                                    imageVector = if (actPassVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = "Toggle Password Visibility",
                                    tint = Color(0xFF94A3B8)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF818CF8),
                            unfocusedBorderColor = Color(0xFF475569)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("activation_password_field"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (actNip.isEmpty() || actPassword.isEmpty()) {
                                onLoginFailed("Employee ID dan Password wajib diisi untuk melakukan aktivasi binding.")
                            } else {
                                viewModel.activateAccountAndBindDevice(actNip, actPassword) { success, msg ->
                                    if (success) {
                                        onLoginSuccess(msg)
                                        showActivationDialog = false
                                        nipInput = actNip
                                        passwordInput = actPassword
                                    } else {
                                        onLoginFailed(msg)
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_activation_button")
                    ) {
                        Text("IKAT & AKTIFKAN PERANGKAT", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(onClick = { showActivationDialog = false }) {
                        Text("BATAL", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ============================================
// REGISTRATION FLOW SCREEN (5-ANGLE WAJAH SCAN)
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: AttendanceViewModel,
    onRegisterSuccess: (String) -> Unit,
    onRegisterFailed: (String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var nipInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("Staf Desa") }
    
    var currentPhase by remember { mutableStateOf(0) } // 0: Form, 1: Face Scan, 2: Success
    var faceStep by remember { mutableStateOf(1) } // 1: Front, 2: Left, 3: Right, 4: Top, 5: Bottom
    
    val roles = listOf(
        "Sekretaris Desa",
        "Kaur Keuangan",
        "Kaur Tata Usaha dan Umum",
        "Kaur Perencanaan",
        "Kasi Pemerintahan",
        "Kasi Kesejahteraan",
        "Kasi Pelayanan",
        "Kepala Dusun",
        "Staf Desa",
        "Operator Desa",
        "Linmas Desa",
        "Mantri Tani Desa"
    )
    var showRolePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A), // Slate-900
                        Color(0xFF1E293B)  // Slate-800
                    )
                )
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(28.dp))

        // HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    if (currentPhase == 1) {
                        currentPhase = 0
                    } else if (currentPhase == 2) {
                        currentPhase = 1
                    } else {
                        onBackToLogin()
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .testTag("register_back_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White
                )
            }

            Text(
                text = "REGISTRASI AKUN MUKTI",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 0.5.sp
            )

            Box(modifier = Modifier.size(48.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // PROGRESS STEPPERS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepIndicator(label = "Akun", isActive = currentPhase >= 0, isCompleted = currentPhase > 0)
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.width(40.dp).height(2.dp).background(if (currentPhase > 0) Color(0xFF10B981) else Color(0xFF475569)))
            Spacer(modifier = Modifier.width(12.dp))
            StepIndicator(label = "Wajah", isActive = currentPhase >= 1, isCompleted = currentPhase > 1)
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.width(40.dp).height(2.dp).background(if (currentPhase > 1) Color(0xFF10B981) else Color(0xFF475569)))
            Spacer(modifier = Modifier.width(12.dp))
            StepIndicator(label = "Selesai", isActive = currentPhase >= 2, isCompleted = currentPhase >= 2)
        }

        Spacer(modifier = Modifier.height(32.dp))

        when (currentPhase) {
            0 -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "DATA PERANGKAT DESA",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        Text(
                            "Lengkapi identitas jabatan dan password Anda",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                        )

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.uppercase() },
                            label = { Text("Nama Lengkap (Sesuai SK)", color = Color(0xFF94A3B8)) },
                            placeholder = { Text("Contoh: HEDRA PRANATA", color = Color(0xFF64748B)) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF94A3B8))
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF818CF8),
                                unfocusedBorderColor = Color(0xFF475569)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("register_name_field"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = nipInput,
                            onValueChange = { nipInput = it },
                            label = { Text("NIP / Employee ID", color = Color(0xFF94A3B8)) },
                            placeholder = { Text("Contoh: 19780512001", color = Color(0xFF64748B)) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Filled.Badge, contentDescription = null, tint = Color(0xFF94A3B8))
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF818CF8),
                                unfocusedBorderColor = Color(0xFF475569)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("register_nip_field"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFF475569), RoundedCornerShape(12.dp))
                                .background(Color.Transparent)
                                .clickable { showRolePicker = true }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Work, contentDescription = null, tint = Color(0xFF94A3B8))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Jabatan / Peran", fontSize = 9.sp, color = Color(0xFF94A3B8))
                                        Text(selectedRole, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = Color(0xFF94A3B8))
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("Password Akun", color = Color(0xFF94A3B8)) },
                            placeholder = { Text("Masukkan sandi", color = Color(0xFF64748B)) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF94A3B8))
                            },
                            trailingIcon = {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = "Tampilkan Sandi",
                                        tint = Color(0xFF94A3B8)
                                    )
                                }
                            },
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF818CF8),
                                unfocusedBorderColor = Color(0xFF475569)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("register_password_field"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(26.dp))

                        Button(
                            onClick = {
                                if (nameInput.trim().isEmpty() || nipInput.trim().isEmpty() || passwordInput.trim().isEmpty()) {
                                    onRegisterFailed("Mohon lengkapi seluruh field data sebelum lanjut.")
                                } else if (passwordInput.length < 6) {
                                    onRegisterFailed("Sandi minimal harus terdiri dari 6 karakter.")
                                } else {
                                    currentPhase = 1
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("continue_to_scan_button")
                        ) {
                            Text("LANJUT KE SCANNER WAJAH", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
            1 -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "PEMINDAIAN WAJAH AI",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        Text(
                            "Daftarkan 5 arah sudut pandang untuk enkripsi Face Template",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 20.dp)
                        ) {
                            for (i in 1..5) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (faceStep == i) Color(0xFF34D399)
                                            else if (faceStep > i) Color(0xFF10B981)
                                            else Color(0xFF475569)
                                        )
                                )
                            }
                        }

                        val angleSpec = when (faceStep) {
                            1 -> Triple("FOTO HADAP DEPAN (1/5)", "Posisikan wajah lurus tegak ke depan kamera.", Icons.Filled.Face)
                            2 -> Triple("MENGHADAP KIRI (2/5)", "Putar wajah sedikit ke sisi kiri Anda.", Icons.Filled.DirectionsRun)
                            3 -> Triple("MENGHADAP KANAN (3/5)", "Putar wajah sedikit ke sisi kanan Anda.", Icons.Filled.DirectionsRun)
                            4 -> Triple("MENGHADAP ATAS (4/5)", "Tengadahkan wajah sedikit ke arah atas.", Icons.Filled.FlightTakeoff)
                            else -> Triple("MENGHADAP BAWAH (5/5)", "Undukkan wajah sedikit ke arah bawah.", Icons.Filled.FlightLand)
                        }

                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0F172A))
                                .border(3.dp, Color(0xFF34D399), CircleShape)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFF34D399).copy(alpha = 0.15f),
                                    radius = size.minDimension / 2f,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                drawCircle(
                                    color = Color(0xFF34D399).copy(alpha = 0.08f),
                                    radius = size.minDimension / 2.8f,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                
                                val sweepY = size.height * (0.15f + 0.7f * ((System.currentTimeMillis() % 2000) / 2000f))
                                drawLine(
                                    color = Color(0xFF34D399).copy(alpha = 0.6f),
                                    start = Offset(0f, sweepY),
                                    end = Offset(size.width, sweepY),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1E293B)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = angleSpec.third,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = angleSpec.first,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF34D399),
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = angleSpec.second,
                            fontSize = 13.sp,
                            color = Color(0xFFE2E8F0),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Gunakan lingkungan yang cukup terang untuk hasil optimal.",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(28.dp))

                        Button(
                            onClick = {
                                if (faceStep < 5) {
                                    faceStep += 1
                                } else {
                                    currentPhase = 2
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("capture_face_step_button")
                        ) {
                            Text("AMBIL FOTO SUDUT INI", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
            2 -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981).copy(alpha = 0.2f))
                                .border(2.dp, Color(0xFF10B981), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Success",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            "REGISTRASI BERHASIL",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        Text(
                            "Sandi Face Template Anda berhasil diolah dan dienkripsi local ke SQLite database.",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0F172A))
                                .padding(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Nama Lengkap:", fontSize = 11.sp, color = Color(0xFF64748B))
                                    Text(nameInput, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1E293B)))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("NIP Perangkat:", fontSize = 11.sp, color = Color(0xFF64748B))
                                    Text(nipInput, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1E293B)))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Peran Jabatan:", fontSize = 11.sp, color = Color(0xFF64748B))
                                    Text(selectedRole, fontSize = 11.sp, color = Color(0xFF818CF8), fontWeight = FontWeight.Bold)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1E293B)))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("UID Perangkat (Terikat):", fontSize = 11.sp, color = Color(0xFF64748B))
                                    Text(viewModel.simulatedDeviceId, fontSize = 10.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        Button(
                            onClick = {
                                viewModel.registerNewUserWithFace(
                                    name = nameInput,
                                    nip = nipInput,
                                    role = selectedRole,
                                    passwordEntered = passwordInput,
                                    deviceId = viewModel.simulatedDeviceId,
                                    faceTemplatePath = "face_template_${System.currentTimeMillis() % 100000}.bin"
                                ) { success, msg ->
                                    if (success) {
                                        onRegisterSuccess(msg)
                                    } else {
                                        onRegisterFailed(msg)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("confirm_registration_submit_button")
                        ) {
                            Text("AKTIFKAN & MASUK SISTEM", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showRolePicker) {
        Dialog(onDismissRequest = { showRolePicker = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        "Pilih Jabatan Desa",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(roles) { role ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedRole = role
                                        showRolePicker = false
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selectedRole == role) Color(0xFF4F46E5) else Color(0xFF334155)
                                )
                            ) {
                                Text(
                                    text = role,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = { showRolePicker = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("BATAL", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StepIndicator(label: String, isActive: Boolean, isCompleted: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (isCompleted) Color(0xFF10B981)
                    else if (isActive) Color(0xFF4F46E5)
                    else Color(0xFF475569)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            } else {
                Text(
                    text = if (label == "Akun") "1" else if (label == "Wajah") "2" else "3",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            color = if (isActive) Color.White else Color(0xFF64748B),
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}

// ============================================
// TAB 1: ATTENDANCE & ENGINE VIEW
// ============================================
@Composable
fun AttendanceTab(
    viewModel: AttendanceViewModel,
    user: User,
    isMockLocation: Boolean,
    simulatedLat: Double,
    simulatedLng: Double,
    simulatedLocName: String,
    allGeofences: List<GeofenceZone>,
    activeLivenessAction: String,
    livenessSucceeded: Boolean,
    faceRegisterStep: Int
) {
    val context = LocalContext.current
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val allLogs by viewModel.allAttendanceLogs.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val isRealGpsActive by viewModel.isRealGpsActive.collectAsStateWithLifecycle()

    val isGpsRetrieving by viewModel.isGpsRetrieving.collectAsStateWithLifecycle()
    var showOutsideRadiusModal by remember { mutableStateOf(false) }
    var outsideRadiusErrorMessage by remember { mutableStateOf("") }
    var showFaceVerificationFailedModal by remember { mutableStateOf(false) }
    var faceVerificationErrorMessage by remember { mutableStateOf("") }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            viewModel.setRealGpsActive(true)
            viewModel.verifyLocationWithAndroidGeolocationApi(context) { isWithin, lat, lng, dist, name, msg ->
                if (!isWithin) {
                    outsideRadiusErrorMessage = msg
                    showOutsideRadiusModal = true
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        } else {
            Toast.makeText(context, "Izin lokasi dibutuhkan untuk Mode GPS Riil.", Toast.LENGTH_SHORT).show()
            viewModel.setRealGpsActive(false)
        }
    }
    
    var isTugasLapanganMode by remember { mutableStateOf(false) }
    var notesInput by remember { mutableStateOf("") }
    
    // Check if within bounds
    var selectedZone: GeofenceZone? = null
    var minDistance = Double.MAX_VALUE
    allGeofences.forEach { zone ->
        val distance = calculateDistanceMeters(
            simulatedLat, simulatedLng,
            zone.latitude, zone.longitude
        )
        if (distance <= zone.radiusMeters && distance < minDistance) {
            minDistance = distance
            selectedZone = zone
        }
    }

    var cameraImageBase64 by remember { mutableStateOf<String?>(null) }
    var showFaceScanDialog by remember { mutableStateOf(false) }

    // Real-Time Running monospaced Clock
    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            currentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now)
            currentDate = SimpleDateFormat("EEEE, d MMMM YYYY", Locale("id", "ID")).format(now)
            kotlinx.coroutines.delay(1000)
        }
    }

    // Live State calculation from DB
    val personalLogsToday = remember(allLogs) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        allLogs.filter { log ->
            log.userId == user.id &&
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(log.timestamp)) == todayStr
        }
    }
    val hasMasuk = personalLogsToday.any { it.type == "Masuk" }
    val hasPulang = personalLogsToday.any { it.type == "Pulang" }
    val todayStatusString = when {
        hasPulang -> "Sudah Pulang"
        hasMasuk -> "Sudah Absen Masuk"
        else -> "Belum Hadir"
    }

    // Live Staff metrics calculation
    val todayLogs = remember(allLogs) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        allLogs.filter { log ->
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(log.timestamp)) == todayStr
        }
    }
    val checkedInTodayUids = todayLogs.filter { it.type == "Masuk" }.map { it.userId }.distinct()
    val totalStaff = allUsers.size
    val staffPresent = checkedInTodayUids.size
    val fieldDutyCount = todayLogs.filter { it.status == "Tugas Lapangan" }.map { it.userId }.distinct().size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming Greetings Profile Text Block (Eliminating plain gray design container!)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    "Selamat Pagi,",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    user.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 28.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        user.role,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "NIP: ${user.nip}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // DESIGN HERO CARD (Material 3 State Card / Rounded 32.dp)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color(0xFFC7D2FE)), // soft lavender border
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFEEF2FF) // Indigo-50 replacement for Light, fits beautifully
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            // Subtly drawing a decorative gradient circle on the top right
                            drawCircle(
                                color = Color(0xFF818CF8).copy(alpha = 0.1f),
                                radius = size.minDimension / 3f,
                                center = Offset(size.width - size.minDimension / 10f, 10f)
                            )
                        }
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(30.dp))
                                        .background(Color.White.copy(alpha = 0.8f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        "STATUS HARI INI",
                                        color = Color(0xFF4F46E5),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp,
                                        letterSpacing = 1.sp
                                    )
                                }
                                Text(
                                    todayStatusString,
                                    color = Color(0xFF312E81), // deep indigo text
                                    fontWeight = FontWeight.Black,
                                    fontSize = 28.sp,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    currentTime.ifEmpty { "00:00:00" },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF312E81)
                                )
                                Text(
                                    currentDate.ifEmpty { "Hari Ini" },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4F46E5),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (selectedZone != null) Icons.Filled.LocationOn else Icons.Filled.LocationOff,
                                contentDescription = null,
                                tint = if (selectedZone != null) Color(0xFF4F46E5) else Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (selectedZone != null) 
                                    "Terdeteksi Kantor: Dusun ${selectedZone?.name} (${minDistance.toInt()}m)" 
                                else "Di Luar Radius Kantor Desa (Akses Terkunci)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedZone != null) Color(0xFF4F46E5).copy(alpha = 0.8f) else Color(0xFFEF4444),
                                style = androidx.compose.ui.text.TextStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                            )
                        }
                    }
                }
            }
        }

        // QUICK STATS GRID FROM DESIGN HTML (Hadir Hari Ini & Tugas Lapangan)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Present Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE6F4EA)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.People,
                                contentDescription = null,
                                tint = Color(0xFF137333),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Hadir Hari Ini",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                "$staffPresent/$totalStaff",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                " Staf",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
                
                // Field Duty Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFEF7E0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsRun,
                                contentDescription = null,
                                tint = Color(0xFFB06000),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Tugas Lapangan",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                "$fieldDutyCount",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                " Staf",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Feed Checklist Face Status
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "AI Face Recognition & Liveness",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (user.faceRegistered) Icons.Filled.CheckCircle else Icons.Filled.Error,
                            contentDescription = null,
                            tint = if (user.faceRegistered) Color(0xFF10B981) else Color(0xFFF59E0B),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (user.faceRegistered) "Biometrik Wajah Terdaftar (ID: MBR-${user.id})" else "Wajah Belum Terdaftar",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        if (!user.faceRegistered) {
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
                                onClick = { viewModel.startFaceRegistration() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Registrasi", fontSize = 11.sp)
                            }
                        }
                    }

                    if (user.faceRegistered) {
                        Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Liveness Verification", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (livenessSucceeded) "Terverifikasi AI (HIDUP ✅)" else "Memerlukan deteksi biometrik",
                                    fontSize = 10.sp,
                                    color = if (livenessSucceeded) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.generateRandomLivenessAction()
                                    showFaceScanDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (livenessSucceeded) Color(0xFF10B981) else MaterialTheme.colorScheme.secondary
                                )
                            ) {
                                Icon(
                                    imageVector = if (livenessSucceeded) Icons.Filled.FaceRetouchingNatural else Icons.Filled.Face, 
                                    contentDescription = null, 
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (livenessSucceeded) "Siap Kirim" else "Mulai Scan", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // GPS simulator panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Geofence & Lokasi GPS",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp
                        )
                        // Live indicator badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selectedZone != null) Color(0xFF10B981).copy(alpha = 0.15f)
                                    else Color(0xFFEF4444).copy(alpha = 0.15f)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                if (selectedZone != null) "DI DALAM RADIUS" else "DI LUAR RADIUS",
                                color = if (selectedZone != null) Color(0xFF10B981) else Color(0xFFEF4444),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        if (isRealGpsActive) "Posisi GPS Hardware (Geolocation API): $simulatedLocName" else "Simulasi Posisi GPS: $simulatedLocName",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Koordinat: lat $simulatedLat, lng $simulatedLng",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Mode Deteksi Lokasi:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.setRealGpsActive(false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isRealGpsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Text("Simulasi", fontSize = 11.sp, color = if (!isRealGpsActive) Color.White else MaterialTheme.colorScheme.onSurface)
                        }

                        Button(
                            onClick = {
                                gpsPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRealGpsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Text("Real GPS API", fontSize = 11.sp, color = if (isRealGpsActive) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    if (isRealGpsActive) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.verifyLocationWithAndroidGeolocationApi(context) { isWithin, lat, lng, dist, name, msg ->
                                    if (!isWithin) {
                                        outsideRadiusErrorMessage = msg
                                        showOutsideRadiusModal = true
                                    } else {
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isGpsRetrieving,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isGpsRetrieving) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mengambil Lokasi Hardware...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pindai Koordinat Geolocation API", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        // Location switcher mock map buttons
                        Text("Pilih Titik Lokasi Perangkat (Simulator)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        allGeofences.forEach { zone ->
                            val isSelected = simulatedLocName == zone.name
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        viewModel.setSimulatedLocation(zone.name, zone.latitude, zone.longitude)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column {
                                    Text(
                                        zone.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Radius ${zone.radiusMeters.toInt()}m",
                                        fontSize = 9.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }

                        // Add outside location option
                        val isOutside = simulatedLocName == "Tengah Sawah (Luar Radius)"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isOutside) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    viewModel.setSimulatedLocation("Tengah Sawah (Luar Radius)", -6.9295, 107.6105)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    "Alun-alun / Sawah",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isOutside) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Di Luar Kantor (>1km)",
                                    fontSize = 9.sp,
                                    color = if (isOutside) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        // TUGAS LAPANGAN & GENERAL TRIGGER BUTTONS
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ElectricBike, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mode Tugas Lapangan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Switch(
                            checked = isTugasLapanganMode,
                            onCheckedChange = { 
                                isTugasLapanganMode = it 
                                if (it) {
                                    viewModel.addNotification("Sistem: Mode Tugas Lapangan Aktif. Unggah foto & ketik laporan.")
                                }
                            }
                        )
                    }

                    if (isTugasLapanganMode) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Berlaku khusus untuk Linmas, Mantri Tani, atau Kepala Dusun dengan mengisi laporan kegiatan:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            placeholder = { Text("Contoh: Patroli jembatan irigasi Dusun Cibodas", fontSize = 12.sp) },
                            singleLine = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // Fake Camera snapshot for Field Duty Report
                        Button(
                            onClick = {
                                cameraImageBase64 = "FOTO_BUKTI_TUGAS"
                                Toast.makeText(context, "Kamera: Laporan foto dijepret ✅", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (cameraImageBase64 != null) "Foto Terlampir (FOTO_BUKTI_TUGAS.JPG)" else "Lampirkan Foto Kegiatan",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // BIG PRESENSI CLOCK IN OUT BUTTONS
        item {
            val onAttendanceResult: (Boolean, String) -> Unit = { success, resultMsg ->
                if (success) {
                    Toast.makeText(context, resultMsg, Toast.LENGTH_LONG).show()
                    notesInput = ""
                    cameraImageBase64 = null
                } else {
                    if (resultMsg.contains("jangkauan") || resultMsg.contains("Geofence")) {
                        outsideRadiusErrorMessage = resultMsg
                        showOutsideRadiusModal = true
                    } else if (resultMsg.contains("Verifikasi") || resultMsg.contains("Wajah") || resultMsg.contains("Liveness") || resultMsg.contains("biometrik")) {
                        faceVerificationErrorMessage = resultMsg
                        showFaceVerificationFailedModal = true
                    } else {
                        Toast.makeText(context, resultMsg, Toast.LENGTH_LONG).show()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (isRealGpsActive) {
                            viewModel.verifyLocationWithAndroidGeolocationApi(context) { isWithin, lat, lng, dist, name, msg ->
                                if (isWithin || isTugasLapanganMode) {
                                    viewModel.performAttendance(
                                        type = "Masuk",
                                        isTugasLap = isTugasLapanganMode,
                                        lapNotes = notesInput,
                                        photoBase64 = cameraImageBase64,
                                        onResult = onAttendanceResult
                                    )
                                } else {
                                    outsideRadiusErrorMessage = msg
                                    showOutsideRadiusModal = true
                                }
                            }
                        } else {
                            viewModel.performAttendance(
                                type = "Masuk",
                                isTugasLap = isTugasLapanganMode,
                                lapNotes = notesInput,
                                photoBase64 = cameraImageBase64,
                                onResult = onAttendanceResult
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("hadir_masuk_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ABSEN MASUK", fontWeight = FontWeight.Bold, color = Color.White)
                }

                Button(
                    onClick = {
                        if (isRealGpsActive) {
                            viewModel.verifyLocationWithAndroidGeolocationApi(context) { isWithin, lat, lng, dist, name, msg ->
                                if (isWithin || isTugasLapanganMode) {
                                    viewModel.performAttendance(
                                        type = "Pulang",
                                        isTugasLap = isTugasLapanganMode,
                                        lapNotes = notesInput,
                                        photoBase64 = cameraImageBase64,
                                        onResult = onAttendanceResult
                                    )
                                } else {
                                    outsideRadiusErrorMessage = msg
                                    showOutsideRadiusModal = true
                                }
                            }
                        } else {
                            viewModel.performAttendance(
                                type = "Pulang",
                                isTugasLap = isTugasLapanganMode,
                                lapNotes = notesInput,
                                photoBase64 = cameraImageBase64,
                                onResult = onAttendanceResult
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("absen_pulang_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.DirectionsRun, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ABSEN PULANG", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // Unified Notification Feed
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Notifikasi Terkini & Info Desa",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        notifications.take(3).forEach { doc ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Filled.Message, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    doc,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // New Interactive Map View for live GPS validation confirmation
        item {
            MiniMapView(
                currentLat = simulatedLat,
                currentLng = simulatedLng,
                allGeofences = allGeofences
            )
        }

        // New Daily Records feed showing detailed logs
        item {
            DailyAttendanceRecordsList(
                personalLogsToday = personalLogsToday,
                allGeofences = allGeofences
            )
        }
    }

    // OUTSIDE RADIUS WARNING ALERT DIALOG
    if (showOutsideRadiusModal) {
        AlertDialog(
            onDismissRequest = { showOutsideRadiusModal = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.WrongLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Di Luar Batas Radius Desa Cibodas",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = outsideRadiusErrorMessage,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { showOutsideRadiusModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Paham", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // FACE VERIFICATION FAILURE / REGISTER NEEDED ALERT DIALOG
    if (showFaceVerificationFailedModal) {
        AlertDialog(
            onDismissRequest = { showFaceVerificationFailedModal = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Portrait,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Akurasi Biometrik Tidak Sesuai",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = faceVerificationErrorMessage,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { showFaceVerificationFailedModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Coba Lagi", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // AI Guided Face Scan Liveness Dialog Simulation
    if (showFaceScanDialog) {
        var scanState by remember { mutableStateOf("INITIALIZING") } // "INITIALIZING", "POSITIONING", "CHALLENGE", "SUCCEEDED"
        var livenessProgress by remember { mutableFloatStateOf(0f) }
        var infoMessage by remember { mutableStateOf("Membuka Sensor Kamera Secure...") }
        var livenessFailureReason by remember { mutableStateOf<String?>(null) }

        // Synchronization with ViewModel state
        LaunchedEffect(showFaceScanDialog) {
            if (showFaceScanDialog) {
                scanState = "INITIALIZING"
                livenessProgress = 0f
                livenessFailureReason = null
                infoMessage = "Mempersiapkan Sensor Kamera AI..."
            }
        }

        LaunchedEffect(livenessSucceeded) {
            if (livenessSucceeded) {
                scanState = "SUCCEEDED"
                livenessProgress = 1.0f
            }
        }

        // Automatic immersive simulation flow
        LaunchedEffect(scanState, activeLivenessAction) {
            when (scanState) {
                "INITIALIZING" -> {
                    livenessProgress = 0f
                    infoMessage = "Membuka modul enkripsi kamera biometrik..."
                    kotlinx.coroutines.delay(1000)
                    scanState = "POSITIONING"
                }
                "POSITIONING" -> {
                    infoMessage = "Posisikan wajah Anda tepat di dalam lingkaran..."
                    var p = 0f
                    while (p < 1.0f) {
                        kotlinx.coroutines.delay(80)
                        p += 0.08f
                        livenessProgress = p.coerceAtMost(1f)
                    }
                    kotlinx.coroutines.delay(200)
                    scanState = "CHALLENGE"
                }
                "CHALLENGE" -> {
                    livenessProgress = 0f
                    val actionName = activeLivenessAction.ifEmpty { "Senyum" }
                    infoMessage = "Liveness Challenge: Mohon lakukan gerakan [$actionName] sekarang..."
                    
                    // Simulate progressive AI facial feature-point tracking as the user interacts
                    var progress = 0f
                    while (progress < 1.0f && scanState == "CHALLENGE") {
                        kotlinx.coroutines.delay(120)
                        progress += 0.04f
                        livenessProgress = progress.coerceAtMost(1f)
                        
                        // Dynamically update the instructions based on mock scanning levels
                        infoMessage = when {
                            progress < 0.25f -> "AI: Mencari kontur pemicu [$actionName]..."
                            progress < 0.60f -> "AI: Menganalisis respon otot wajah & refleksi pupil..."
                            progress < 0.90f -> "AI: Memverifikasi tanda vital anti-spoofing..."
                            else -> "AI: Liveness terdeteksi! Mengenkripsi template..."
                        }
                    }
                    if (scanState == "CHALLENGE") {
                        viewModel.triggerLivenessSuccess()
                        scanState = "SUCCEEDED"
                    }
                }
                "SUCCEEDED" -> {
                    infoMessage = "Liveness Berhasil! Obyek dinyatakan HIDUP & VALID."
                }
            }
        }

        // Local state animation variables
        val infiniteTransition = rememberInfiniteTransition(label = "liveness_scanning")
        val laserSweepY by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "laser_sweep_line"
        )

        val pulsateScale by infiniteTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )

        val angleRotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hud_rotation"
        )

        val hologramAlpha by infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hologram_alpha"
        )

        Dialog(onDismissRequest = { viewModel.resetLiveness(); showFaceScanDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .graphicsLayer(scaleX = pulsateScale, scaleY = pulsateScale),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)), // slate-900 luxurious background
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (scanState) {
                                            "INITIALIZING" -> Color.Yellow
                                            "POSITIONING" -> Color(0xFF0EA5E9)
                                            "CHALLENGE" -> Color(0xFFF59E0B)
                                            else -> Color(0xFF10B981)
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LIVENESS SECURE CAMERA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                                letterSpacing = 1.sp
                            )
                        }

                        // Close button
                        IconButton(
                            onClick = { viewModel.resetLiveness(); showFaceScanDialog = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Tutup",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when (scanState) {
                            "INITIALIZING" -> "Memvalidasi Integrasi Hardware"
                            "POSITIONING" -> "Posisikan Wajah Pada Iris Grid"
                            "CHALLENGE" -> "Ikuti Perintah Liveness AI"
                            else -> "Pencegahan Spoofing Lolos"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Sistem Verifikasi Biometrik Wajah Anti-Foto & Anti-Manipulasi",
                        fontSize = 10.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
                    )

                    // IMMERSIVE CAMERA PREVIEW SIMULATION IRIS GRID
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B))
                            .border(
                                width = 3.dp,
                                brush = Brush.sweepGradient(
                                    colors = when (scanState) {
                                        "INITIALIZING" -> listOf(Color(0xFF64748B), Color(0xFF334155))
                                        "POSITIONING" -> listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8))
                                        "CHALLENGE" -> listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFF59E0B))
                                        else -> listOf(Color(0xFF10B981), Color(0xFF34D399))
                                    }
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        // Drawing Face Nodes & Laser Scanning sweep
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2, size.height / 2)
                            val r = size.minDimension / 2
                            
                            // Cyber hologram dots grid in the background
                            val dotColor = if (scanState == "CHALLENGE") Color(0xFFF59E0B) else Color(0xFF0EA5E9)
                            val spacing = 35f
                            for (dx in -3..3) {
                                for (dy in -3..3) {
                                    if (dx != 0 || dy != 0) {
                                        val px = center.x + dx * spacing
                                        val py = center.y + dy * spacing
                                        val dist = kotlin.math.hypot(px - center.x, py - center.y)
                                        if (dist < r - 35f) {
                                            drawCircle(
                                                color = dotColor.copy(alpha = 0.1f * hologramAlpha),
                                                radius = 1.5.dp.toPx(),
                                                center = Offset(px, py)
                                            )
                                        }
                                    }
                                }
                            }

                            // Drawing scanner reticle arcs/lines
                            drawCircle(
                                color = Color(0xFF475569).copy(alpha = 0.3f),
                                radius = r - 12f,
                                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 15f)))
                            )
                            
                            // Draws custom camera lines
                            drawCircle(
                                color = Color.White.copy(alpha = 0.05f),
                                radius = r - 50f
                            )

                            // Dynamic glowing concentric scanning compass ring
                            rotate(degrees = -angleRotation * 0.7f, pivot = center) {
                                drawCircle(
                                    color = (if (scanState == "CHALLENGE") Color(0xFFF59E0B) else Color(0xFF38BDF8)).copy(alpha = 0.15f),
                                    radius = r - 28f,
                                    style = Stroke(
                                        width = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 25f))
                                    )
                                )
                            }

                            // Draw rotating corner HUD brackets
                            rotate(degrees = angleRotation, pivot = center) {
                                val bracketStroke = 2.dp.toPx()
                                val hudColor = if (scanState == "CHALLENGE") Color(0xFFF59E0B) else Color(0xFF0EA5E9)
                                val distFromCenter = r - 12f
                                
                                drawArc(
                                    color = hudColor,
                                    startAngle = -20f,
                                    sweepAngle = 40f,
                                    useCenter = false,
                                    style = Stroke(width = bracketStroke),
                                    topLeft = Offset(center.x - distFromCenter, center.y - distFromCenter),
                                    size = androidx.compose.ui.geometry.Size(distFromCenter * 2, distFromCenter * 2)
                                )
                                drawArc(
                                    color = hudColor,
                                    startAngle = 160f,
                                    sweepAngle = 40f,
                                    useCenter = false,
                                    style = Stroke(width = bracketStroke),
                                    topLeft = Offset(center.x - distFromCenter, center.y - distFromCenter),
                                    size = androidx.compose.ui.geometry.Size(distFromCenter * 2, distFromCenter * 2)
                                )
                                drawArc(
                                    color = hudColor.copy(alpha = 0.5f),
                                    startAngle = 70f,
                                    sweepAngle = 40f,
                                    useCenter = false,
                                    style = Stroke(width = bracketStroke),
                                    topLeft = Offset(center.x - distFromCenter, center.y - distFromCenter),
                                    size = androidx.compose.ui.geometry.Size(distFromCenter * 2, distFromCenter * 2)
                                )
                                drawArc(
                                    color = hudColor.copy(alpha = 0.5f),
                                    startAngle = 250f,
                                    sweepAngle = 40f,
                                    useCenter = false,
                                    style = Stroke(width = bracketStroke),
                                    topLeft = Offset(center.x - distFromCenter, center.y - distFromCenter),
                                    size = androidx.compose.ui.geometry.Size(distFromCenter * 2, distFromCenter * 2)
                                )
                            }

                            // Static central crosshair
                            val crosshairColor = if (scanState == "CHALLENGE") Color(0xFFF59E0B) else Color(0xFF0EA5E9)
                            drawLine(
                                color = crosshairColor.copy(alpha = 0.35f),
                                start = Offset(center.x - 12f, center.y),
                                end = Offset(center.x + 12f, center.y),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = crosshairColor.copy(alpha = 0.35f),
                                start = Offset(center.x, center.y - 12f),
                                end = Offset(center.x, center.y + 12f),
                                strokeWidth = 1.dp.toPx()
                            )

                            // Dynamic sweep scan line
                            if (scanState != "SUCCEEDED") {
                                val ySweep = size.height * laserSweepY

                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            (if (scanState == "CHALLENGE") Color(0xFFF59E0B) else Color(0xFF0EA5E9)).copy(alpha = 0.12f * hologramAlpha),
                                            Color.Transparent
                                        )
                                    ),
                                    topLeft = Offset(0f, kotlin.math.max(0f, ySweep - 30f)),
                                    size = androidx.compose.ui.geometry.Size(size.width, 30f)
                                )

                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            if (scanState == "CHALLENGE") Color(0xFFF59E0B).copy(alpha = 0.9f) else Color(0xFF0EA5E9).copy(alpha = 0.9f),
                                            Color.Transparent
                                        )
                                    ),
                                    start = Offset(0f, ySweep),
                                    end = Offset(size.width, ySweep),
                                    strokeWidth = 3.5.dp.toPx()
                                )
                            }

                            // Dynamic Face Landmarks / Wireframe rendering based on action!
                            if (scanState == "POSITIONING" || scanState == "CHALLENGE") {
                                val scanGlowColor = if (scanState == "CHALLENGE") Color(0xFFF59E0B) else Color(0xFF0EA5E9)
                                
                                // Face Contour Oval
                                drawOval(
                                    color = scanGlowColor.copy(alpha = 0.25f),
                                    topLeft = Offset(size.width * 0.22f, size.height * 0.18f),
                                    size = size * 0.56f,
                                    style = Stroke(width = 2.dp.toPx())
                                )

                                // Eyebrows line
                                drawLine(
                                    color = scanGlowColor.copy(alpha = 0.4f),
                                    start = Offset(size.width * 0.35f, size.height * 0.38f),
                                    end = Offset(size.width * 0.65f, size.height * 0.38f),
                                    strokeWidth = 1.5.dp.toPx()
                                )

                                // Left/Right Eyes nodes
                                val blinkYFactor = if (scanState == "CHALLENGE" && activeLivenessAction == "Berkedip") {
                                    // Make eyelids pulse open and close
                                    (0.1f + 0.9f * kotlin.math.abs(kotlin.math.sin(System.currentTimeMillis() / 250.0))).toFloat()
                                } else 1.0f

                                drawOval(
                                    color = scanGlowColor,
                                    topLeft = Offset(size.width * 0.38f, size.height * 0.42f - (3.dp.toPx() * blinkYFactor)),
                                    size = androidx.compose.ui.geometry.Size(12.dp.toPx(), 6.dp.toPx() * blinkYFactor),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                                drawOval(
                                    color = scanGlowColor,
                                    topLeft = Offset(size.width * 0.54f, size.height * 0.42f - (3.dp.toPx() * blinkYFactor)),
                                    size = androidx.compose.ui.geometry.Size(12.dp.toPx(), 6.dp.toPx() * blinkYFactor),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )

                                // Eyes focal dots
                                drawCircle(color = scanGlowColor, radius = 2.dp.toPx(), center = Offset(size.width * 0.41f, size.height * 0.42f))
                                drawCircle(color = scanGlowColor, radius = 2.dp.toPx(), center = Offset(size.width * 0.57f, size.height * 0.42f))

                                // Nose bridges nodes
                                drawLine(
                                    color = scanGlowColor.copy(alpha = 0.4f),
                                    start = Offset(size.width * 0.49f, size.height * 0.42f),
                                    end = Offset(size.width * 0.49f, size.height * 0.55f),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawCircle(color = scanGlowColor, radius = 3.dp.toPx(), center = Offset(size.width * 0.49f, size.height * 0.55f))

                                // Mouth nodes (different mouth styling based on Smile Challenge!)
                                val mouthStretchX = if (scanState == "CHALLENGE" && activeLivenessAction == "Senyum") 1.25f else 1.0f
                                val mouthSmileY = if (scanState == "CHALLENGE" && activeLivenessAction == "Senyum") 1.15f else 0.95f
                                
                                val leftMouthEdge = Offset(size.width * (0.50f - 0.11f * mouthStretchX), size.height * 0.65f)
                                val rightMouthEdge = Offset(size.width * (0.50f + 0.11f * mouthStretchX), size.height * 0.65f)
                                val mouthBottomValue = Offset(size.width * 0.50f, size.height * (0.65f + 0.04f * mouthSmileY))

                                val mouthPath = Path().apply {
                                    moveTo(leftMouthEdge.x, leftMouthEdge.y)
                                    quadraticTo(
                                        mouthBottomValue.x, mouthBottomValue.y,
                                        rightMouthEdge.x, rightMouthEdge.y
                                    )
                                }
                                drawPath(
                                    path = mouthPath,
                                    color = scanGlowColor,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                )

                                drawCircle(color = scanGlowColor, radius = 3.dp.toPx(), center = leftMouthEdge)
                                drawCircle(color = scanGlowColor, radius = 3.dp.toPx(), center = rightMouthEdge)
                            }
                        }

                        // Middle overlay message/graphic
                        when (scanState) {
                            "INITIALIZING" -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                        color = Color(0xFF0EA5E9),
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("ENCRYPTING...", color = Color(0xFF0EA5E9), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                            "POSITIONING" -> {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF0EA5E9).copy(alpha = 0.1f))
                                        .padding(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Face,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8).copy(alpha = 0.5f),
                                        modifier = Modifier.size(54.dp)
                                    )
                                }
                            }
                            "CHALLENGE" -> {
                                val prompt = activeLivenessAction.ifEmpty { "Senyum" }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 24.dp)
                                        .clip(RoundedCornerShape(30.dp))
                                        .background(Color(0xFFEF4444))
                                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(30.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Face, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = "AKSI: $prompt",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            "SUCCEEDED" -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.TaskAlt,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "LIVENESS OK",
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // LIVENESS CONFIDENCE AND STATUS DISPLAY
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E293B))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Aktivitas Sensor:", fontSize = 10.sp, color = Color(0xFF64748B))
                                Text(
                                    text = when (scanState) {
                                        "INITIALIZING" -> "Calibrating Sensors..."
                                        "POSITIONING" -> "Seeking Facial Iris..."
                                        "CHALLENGE" -> "Tracking Challenge Active..."
                                        else -> "Secured with Edge Cryptography"
                                    },
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            
                            // Circular/Horizontal Loading Progress bar
                            LinearProgressIndicator(
                                progress = { livenessProgress },
                                color = when (scanState) {
                                    "INITIALIZING" -> Color.Gray
                                    "POSITIONING" -> Color(0xFF0EA5E9)
                                    "CHALLENGE" -> Color(0xFFF59E0B)
                                    else -> Color(0xFF10B981)
                                },
                                trackColor = Color(0xFF334155),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .padding(vertical = 1.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Confidence Level:", fontSize = 10.sp, color = Color(0xFF64748B))
                                Text(
                                    text = when (scanState) {
                                        "INITIALIZING" -> "15.02%"
                                        "POSITIONING" -> "${(45f + livenessProgress * 30f).toInt()}.42%"
                                        "CHALLENGE" -> "${(75f + livenessProgress * 24f).toInt()}.94%"
                                        else -> "99.87% (High Confidence)"
                                    },
                                    fontSize = 10.sp,
                                    color = if (scanState == "SUCCEEDED") Color(0xFF10B981) else Color(0xFFF59E0B),
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = infoMessage,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = when (scanState) {
                            "CHALLENGE" -> Color(0xFFF59E0B)
                            "SUCCEEDED" -> Color(0xFF10B981)
                            else -> Color(0xFFCBD5E1)
                        },
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // ACTIONS ROW (GIVES BOTH IMMERSIVE WAITING FLOW AND QUICK WORKAROUND TRIGGERS)
                    if (scanState != "SUCCEEDED") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    viewModel.triggerLivenessSuccess()
                                    scanState = "SUCCEEDED"
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("simulate_liveness_action_trigger"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sukses", fontSize = 11.sp, maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    viewModel.resetLiveness()
                                    showFaceScanDialog = false
                                    faceVerificationErrorMessage = "Simulasi Gagal: Pergerakan biometrik wajah (kedipan/senyuman) meleset dari instruksi detektor spoofing AI."
                                    showFaceVerificationFailedModal = true
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Gagal", fontSize = 11.sp, maxLines = 1)
                            }

                            Button(
                                onClick = { viewModel.generateRandomLivenessAction() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Acak", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    } else {
                        Button(
                            onClick = { showFaceScanDialog = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dismiss_scan_dialog"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("SIMPAN HASIL BIOMETRIK", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // MULTI-STEP FACE REGISTRATION PANEL DIALOGUE
    if (faceRegisterStep > 0 && faceRegisterStep <= 6) {
        val regTransition = rememberInfiniteTransition(label = "face_reg_animation")
        val regSweepY by regTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "reg_sweep"
        )
        val regRotation by regTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "reg_rot"
        )

        Dialog(onDismissRequest = { viewModel.resetFaceRegistration() }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Pendaftaran Wajah AI",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Text(
                        "Posisikan wajah Anda pada penanda berikut",
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    val angleString = when (faceRegisterStep) {
                        1 -> "FOTO HADAP DEPAN (1/5)"
                        2 -> "HADAP KEPALA KIRI (2/5)"
                        3 -> "HADAP KEPALA KANAN (3/5)"
                        4 -> "HADAP KEPALA ATAS (4/5)"
                        5 -> "HADAP KEPALA BAWAH (5/5)"
                        else -> "DAFTAR SELESAI!"
                    }

                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B))
                            .border(3.dp, Color(0xFF0EA5E9), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2, size.height / 2)
                            val r = size.minDimension / 2

                            // Draw central crosshair
                            drawLine(
                                color = Color(0xFF0EA5E9).copy(alpha = 0.3f),
                                start = Offset(center.x - 10f, center.y),
                                end = Offset(center.x + 10f, center.y),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = Color(0xFF0EA5E9).copy(alpha = 0.3f),
                                start = Offset(center.x, center.y - 10f),
                                end = Offset(center.x, center.y + 10f),
                                strokeWidth = 1.dp.toPx()
                            )

                            // Rotating HUD ring
                            rotate(degrees = regRotation, pivot = center) {
                                drawCircle(
                                    color = Color(0xFF38BDF8).copy(alpha = 0.25f),
                                    radius = r - 12f,
                                    style = Stroke(
                                        width = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 15f))
                                    )
                                )
                                
                                // Brackets
                                val bracketStroke = 1.5.dp.toPx()
                                val dist = r - 6f
                                drawArc(
                                    color = Color(0xFF0EA5E9),
                                    startAngle = -15f,
                                    sweepAngle = 30f,
                                    useCenter = false,
                                    style = Stroke(width = bracketStroke),
                                    topLeft = Offset(center.x - dist, center.y - dist),
                                    size = androidx.compose.ui.geometry.Size(dist * 2, dist * 2)
                                )
                                drawArc(
                                    color = Color(0xFF0EA5E9),
                                    startAngle = 165f,
                                    sweepAngle = 30f,
                                    useCenter = false,
                                    style = Stroke(width = bracketStroke),
                                    topLeft = Offset(center.x - dist, center.y - dist),
                                    size = androidx.compose.ui.geometry.Size(dist * 2, dist * 2)
                                )
                            }

                            // Sweeping laser
                            val ySweep = size.height * regSweepY
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFF0EA5E9).copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                ),
                                topLeft = Offset(0f, kotlin.math.max(0f, ySweep - 20f)),
                                size = androidx.compose.ui.geometry.Size(size.width, 20f)
                            )
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFF0EA5E9).copy(alpha = 0.7f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(0f, ySweep),
                                end = Offset(size.width, ySweep),
                                strokeWidth = 2.dp.toPx()
                            )
                        }

                        Icon(
                            imageVector = Icons.Filled.Biotech,
                            contentDescription = null,
                            tint = Color(0xFF0EA5E9).copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )

                        Text(
                            angleString,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0EA5E9))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        "Daftarkan 5 arah sudut pandang untuk enkripsi Face Template di SQLite.",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = Color(0xFFCBD5E1)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    if (faceRegisterStep <= 5) {
                        Button(
                            onClick = { viewModel.advanceFaceRegistrationStep() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("capture_face_step_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("AMBIL FOTO SUDUT INI", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { viewModel.resetFaceRegistration() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("SELESAI", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// TAB 2: PERSONAL HISTORY & LEAVE FORM
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalHistoryTab(
    viewModel: AttendanceViewModel,
    user: User,
    allLogs: List<AttendanceLog>,
    allLeaves: List<LeaveRequest>
) {
    val context = LocalContext.current
    val personalLogs = allLogs.filter { it.userId == user.id }
    val personalLeaves = allLeaves.filter { it.userId == user.id }

    var leaveType by remember { mutableStateOf("Izin Keperluan") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var leaveReason by remember { mutableStateOf("") }
    var leaveAttachmentName by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // LEAVE FORM SUBMISSION CARD
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Form Pengajuan Izin / Cuti",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Type Picker dropdown mockup via tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("Sakit", "Izin", "Cuti").forEach { item ->
                            val isSelected = leaveType == item
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { leaveType = item }
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    item,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            placeholder = { Text("Mulai (YYYY-MM-DD)", fontSize = 11.sp) },
                            singleLine = true,
                            label = { Text("Tgl Mulai", fontSize = 10.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leave_start_date_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it },
                            placeholder = { Text("Sampai (YYYY-MM-DD)", fontSize = 11.sp) },
                            singleLine = true,
                            label = { Text("Tgl Berakhir", fontSize = 10.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leave_end_date_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = leaveReason,
                        onValueChange = { leaveReason = it },
                        label = { Text("Alasan Pengajuan") },
                        placeholder = { Text("Berikan penjelasan singkat...", fontSize = 12.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .testTag("leave_reason_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Simulated File Attachment Uploader Button
                    Button(
                        onClick = {
                            leaveAttachmentName = "SURAT_KETERANGAN_${leaveType.uppercase()}.pdf"
                            Toast.makeText(context, "Dokumen terunggah: $leaveAttachmentName ✅", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (leaveAttachmentName != null) "Terlampir: $leaveAttachmentName" else "Upload Surat Dokter/Permohonan (.pdf, .jpg)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (startDate.isEmpty() || leaveReason.isEmpty()) {
                                Toast.makeText(context, "Lengkapi tanggal dan alasan pengajuan!", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.submitLeaveRequest(leaveType, startDate, endDate, leaveReason, leaveAttachmentName) { isOk, out ->
                                    Toast.makeText(context, out, Toast.LENGTH_SHORT).show()
                                    if (isOk) {
                                        startDate = ""
                                        endDate = ""
                                        leaveReason = ""
                                        leaveAttachmentName = null
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_leave_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("KIRIM PENGAJUAN IZIN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // LEAVE REQUESTS HISTORY INLINE LIST
        if (personalLeaves.isNotEmpty()) {
            item {
                Text(
                    "Status Pengajuan Izin/Cuti Anda",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp
                )
            }
            items(personalLeaves) { request ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    when (request.status) {
                                        "Disetujui" -> Color(0xFF10B981).copy(alpha = 0.15f)
                                        "Ditolak" -> Color(0xFFEF4444).copy(alpha = 0.15f)
                                        else -> Color(0xFFF59E0B).copy(alpha = 0.15f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (request.status) {
                                    "Disetujui" -> Icons.Filled.CheckCircle
                                    "Ditolak" -> Icons.Filled.Cancel
                                    else -> Icons.Filled.PendingActions
                                },
                                contentDescription = null,
                                tint = when (request.status) {
                                    "Disetujui" -> Color(0xFF10B981)
                                    "Ditolak" -> Color(0xFFEF4444)
                                    else -> Color(0xFFF59E0B)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Izin ${request.type}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${request.startDate} s/d ${request.endDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(request.reason, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    when (request.status) {
                                        "Disetujui" -> Color(0xFF10B981)
                                        "Ditolak" -> Color(0xFFEF4444)
                                        else -> Color(0xFFF59E0B)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(request.status, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // PERSONAL PRESENCE LOGS LIST
        item {
            Text(
                "Riwayat Presensi Personal Anda",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (personalLogs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                ) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("Belum ada riwayat absensi. Silakan lakukan Absen Masuk hari ini.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(personalLogs) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        when (log.status) {
                            "Hadir" -> Color(0xFF10B981).copy(alpha = 0.3f)
                            "Tugas Lapangan" -> Color(0xFF0EA5E9).copy(alpha = 0.3f)
                            else -> Color(0xFFF59E0B).copy(alpha = 0.3f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Presensi ${log.type}", 
                                    fontWeight = FontWeight.Bold, 
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    log.status.uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = when (log.status) {
                                        "Hadir" -> Color(0xFF10B981)
                                        "Tugas Lapangan" -> Color(0xFF0EA5E9)
                                        else -> Color(0xFFF59E0B)
                                    }
                                )
                            }
                            Text(
                                "Lokasi: ${log.locationName}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (log.notes != null) {
                                Text(
                                    "Catatan: ${log.notes}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        
                        // Formatted Time of Presence
                        val formattedTime = SimpleDateFormat("HH:mm WIB", Locale.getDefault()).format(Date(log.timestamp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formattedTime, 
                                fontWeight = FontWeight.Bold, 
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(log.timestamp)),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// TAB 3: EXTENDED ADMIN PANEL (KADES, SEKDES, ADMIN)
// ============================================
@Composable
fun ExtendedAdminTab(
    viewModel: AttendanceViewModel,
    user: User,
    allUsers: List<User>,
    allLogs: List<AttendanceLog>,
    allLeaves: List<LeaveRequest>,
    allGeofences: List<GeofenceZone>,
    shiftSetting: ShiftSetting,
    signature: String?
) {
    val context = LocalContext.current
    var adminViewMode by remember { mutableStateOf(user.role) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Multi-Role Administrator view switcher (Only for Simulator purposes so users can view ALL three dashboards in the single test session!)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Simulator Peran Administratif",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Ganti sub-dashboard di bawah untuk meninjau masing-masing fitur:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val listRoles = listOf("Kepala Desa", "Sekretaris Desa", "Operator Desa")
                    listRoles.forEach { role ->
                        val isSel = adminViewMode == role
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                .clickable { adminViewMode = role }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                role,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // RENDER ACTIVE SUB DASHBOARD
        when (adminViewMode) {
            "Kepala Desa" -> KepalaDesaDashboard(
                viewModel = viewModel,
                allLogs = allLogs,
                allUsers = allUsers,
                signature = signature
            )
            "Sekretaris Desa" -> SekretarisDesaDashboard(
                viewModel = viewModel,
                allUsers = allUsers,
                allLeaves = allLeaves,
                shiftSetting = shiftSetting
            )
            "Operator Desa", "Admin" -> OperatorDesaDashboard(
                viewModel = viewModel,
                allUsers = allUsers,
                allGeofences = allGeofences
            )
        }
    }
}

// --------------------------------------------
// 3A. KEPALA DESA SUB DASHBOARD
// --------------------------------------------
@Composable
fun KepalaDesaDashboard(
    viewModel: AttendanceViewModel,
    allLogs: List<AttendanceLog>,
    allUsers: List<User>,
    signature: String?
) {
    val context = LocalContext.current
    val today = SimpleDateFormat("dd MMM YYYY", Locale.getDefault()).format(Date())

    // Compute Metrics
    // Filter active today logs
    val totalHadir = allLogs.filter { it.status == "Hadir" }.map { it.userId }.distinct().size
    val totalTugasLap = allLogs.filter { it.status == "Tugas Lapangan" }.map { it.userId }.distinct().size
    val totalLate = allLogs.filter { it.status == "Terlambat" }.map { it.userId }.distinct().size
    
    val totalSeededUsersCount = allUsers.size
    val totalBelumPresence = maxOf(0, totalSeededUsersCount - (totalHadir + totalTugasLap + totalLate))

    Text("Dashboard Kepala Desa", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
    Text("Pemantauan disiplin & validasi real-time perangkat desa • $today", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

    // METRICS ROW CARD
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Metric 1: Hadir
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("HADIR (NORMAL)", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                Text("${totalHadir}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF10B981))
            }
        }
        
        // Metric 2: Tugas Lapangan
        Card(
            modifier = Modifier.weight(1.1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("TUGAS LAPANGAN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0EA5E9))
                Text("${totalTugasLap}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF0EA5E9))
            }
        }

        // Metric 3: Terlambat
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("TERLAMBAT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                Text("${totalLate}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFF59E0B))
            }
        }

        // Metric 4: Belum Absen
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("BELUM ABSEN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                Text("${totalBelumPresence}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFEF4444))
            }
        }
    }

    // REAL-TIME ACTIVITY RADAR LIST
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Radar Monitoring Kehadiran (Terbaru)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allLogs.take(5).forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0EA5E9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(log.userName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.userName, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                            Row {
                                Text(log.userRole, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("• ${log.locationName}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(log.timestamp)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    // CUSTOM SKETCH SHEET FOR DIGITAL SIGNATURE
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Sahkan Rekap Gaji / Kehadiran - Tanda Tangan Kades",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Goreskan tanda tangan Anda pada bidang kanvas di bawah ini:",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Drawing canvas paths state
            val paths = remember { mutableStateListOf<List<Offset>>() }
            var currentPath = remember { mutableStateOf<List<Offset>>(emptyList()) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentPath.value = listOf(offset)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentPath.value = currentPath.value + change.position
                            },
                            onDragEnd = {
                                paths.add(currentPath.value)
                                currentPath.value = emptyList()
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Draw historical path strokes
                    paths.forEach { path ->
                        if (path.size > 1) {
                            for (i in 0 until path.size - 1) {
                                drawLine(
                                    color = Color(0xFF1E3A8A),
                                    start = path[i],
                                    end = path[i + 1],
                                    strokeWidth = 6f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                    // Draw active path stroke
                    val currentList = currentPath.value
                    if (currentList.size > 1) {
                        for (i in 0 until currentList.size - 1) {
                            drawLine(
                                color = Color(0xFF1E3A8A),
                                start = currentList[i],
                                end = currentList[i + 1],
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    if (paths.isEmpty() && currentPath.value.isEmpty()) {
                        // Drawing overlay guide
                        drawContext.canvas.nativeCanvas.apply {
                            // Simple text or visual hint
                        }
                    }
                }

                if (paths.isEmpty() && currentPath.value.isEmpty() && signature == null) {
                    Text(
                        "Gunakan jari Anda untuk menggambar tanda tangan di sini...",
                        fontSize = 11.sp,
                        color = Color.LightGray,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        paths.clear()
                        viewModel.setKepalaDesaSignature(null)
                        Toast.makeText(context, "Kanvas dibersihkan", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.onSurface)
                }

                Button(
                    onClick = {
                        paths.add(listOf(Offset(10f, 10f), Offset(100f, 100f))) // Seed path signature simulation
                        viewModel.setKepalaDesaSignature("SIGNED_BY_KADES_HEDRA_HASH")
                        Toast.makeText(context, "Rekap berhasil disahkan & ditandatangani!", Toast.LENGTH_LONG).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.5f),
                    enabled = signature == null
                ) {
                    Icon(Icons.Filled.Draw, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (signature != null) "Tandatangan OK" else "Sahkan Rekap", color = Color.White)
                }
            }
        }
    }
}

// --------------------------------------------
// 3B. SEKRETARIS DESA SUB DASHBOARD
// --------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SekretarisDesaDashboard(
    viewModel: AttendanceViewModel,
    allUsers: List<User>,
    allLeaves: List<LeaveRequest>,
    shiftSetting: ShiftSetting
) {
    val context = LocalContext.current
    var showAddUserDialog by remember { mutableStateOf(false) }
    var inCheckInTime by remember { mutableStateOf(shiftSetting.checkInTime) }
    var inCheckOutTime by remember { mutableStateOf(shiftSetting.checkOutTime) }

    // Add municipal officer state
    var newUserName by remember { mutableStateOf("") }
    var newUserNip by remember { mutableStateOf("") }
    var newUserRole by remember { mutableStateOf("Staf Desa") }

    Text("Dashboard Sekretaris Desa", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
    Text("Manajemen personalia perangkat desa, validasi izin, dan cetak reports", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

    // 1. EDIT WORK TIMINGS
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Pengaturan Jam & Shift Kerja perangkat", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inCheckInTime,
                    onValueChange = { inCheckInTime = it },
                    label = { Text("Jam Masuk") },
                    placeholder = { Text("08:00") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = inCheckOutTime,
                    onValueChange = { inCheckOutTime = it },
                    label = { Text("Jam Pulang") },
                    placeholder = { Text("16:00") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )

                Button(
                    onClick = {
                        viewModel.applyShiftSettings(inCheckInTime, inCheckOutTime)
                        Toast.makeText(context, "Shift kerja diperbarui!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("OK")
                }
            }
        }
    }

    // 2. VERIFY PENDING LEAVE REQUESTS
    val pendingLeaves = allLeaves.filter { it.status == "Pending" }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Verifikasi Pengajuan Izin / Cuti Perangkat (${pendingLeaves.size} tertunda)", 
                fontWeight = FontWeight.Bold, 
                fontSize = 13.sp, 
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            if (pendingLeaves.isEmpty()) {
                Text("Tidak ada pengajuan izin tertunda hari ini.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pendingLeaves.forEach { leave ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(leave.userName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(leave.userRole, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(leave.type, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Alasan: ${leave.reason}", fontSize = 11.sp)
                                Text("Periode: ${leave.startDate} s/d ${leave.endDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                
                                if (leave.attachmentPath != null) {
                                    Text("Attachment: ${leave.attachmentPath} (TERVERIFIKASI)", fontSize = 10.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { viewModel.approveLeaveRequest(leave, false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Tolak", fontSize = 11.sp, color = Color.White)
                                    }

                                    Button(
                                        onClick = { viewModel.approveLeaveRequest(leave, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Setujui", fontSize = 11.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. VILLAGE STAFF DIRECTORY MANAGEMENT
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daftar Perangkat Desa", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = { showAddUserDialog = true }) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Add User", tint = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allUsers.take(6).forEach { staff ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(staff.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(staff.role, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Unbind Device binding trigger
                            if (staff.deviceId.isNotEmpty()) {
                                TextButton(onClick = {
                                    viewModel.resetDeviceBinding(staff)
                                    Toast.makeText(context, "Unbind berhasil!", Toast.LENGTH_SHORT).show()
                                }) {
                                    Text("Reset Device Binding", fontSize = 9.sp, color = Color(0xFFEF4444))
                                }
                            } else {
                                Text("Bebas (Tidak Terikat)", fontSize = 9.sp, color = Color.Gray)
                            }
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // REPORT PRINT / EXCEL PDF GENERATION SIMULATION
            Button(
                onClick = {
                    Toast.makeText(context, "Laporan PDF terunduh: REKAP_PRESENSI_BULANAN.pdf ✅", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))
            ) {
                Icon(Icons.Filled.Print, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CETAK LAPORAN REKAP BULANAN (PDF / EXCEL)", color = Color.White, fontSize = 12.sp)
            }
        }
    }

    // Add village officer Dialog Box
    if (showAddUserDialog) {
        Dialog(onDismissRequest = { showAddUserDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tambah Perangkat Desa", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = newUserName,
                        onValueChange = { newUserName = it },
                        label = { Text("Nama Lengkap") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newUserNip,
                        onValueChange = { newUserNip = it },
                        label = { Text("NIP") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newUserRole,
                        onValueChange = { newUserRole = it },
                        label = { Text("Jabatan") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddUserDialog = false }) {
                            Text("Batal")
                        }
                        Button(onClick = {
                            if (newUserName.isNotEmpty() && newUserNip.isNotEmpty()) {
                                viewModel.addVillageUser(newUserName, newUserNip, newUserRole, "DEVICE_SIM_${(10..99).random()}")
                                showAddUserDialog = false
                                newUserName = ""
                                newUserNip = ""
                                newUserRole = "Staf Desa"
                                Toast.makeText(context, "Perangkat Desa berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }
}

// --------------------------------------------
// 3C. OPERATOR / ADMIN SUB DASHBOARD
// --------------------------------------------
@Composable
fun OperatorDesaDashboard(
    viewModel: AttendanceViewModel,
    allUsers: List<User>,
    allGeofences: List<GeofenceZone>
) {
    val context = LocalContext.current
    var inputZoneName by remember { mutableStateOf("") }
    var inputLat by remember { mutableStateOf("") }
    var inputLng by remember { mutableStateOf("") }
    var inputRadius by remember { mutableStateOf("100") }

    Text("Dashboard Operator & Admin", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
    Text("Atur koordinat Geofence desa dan kelola bindings akun perangkat", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

    // GEOFENCING MULTI-ZONE EDITOR
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tambah Zona Geofence Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)

            OutlinedTextField(
                value = inputZoneName,
                onValueChange = { inputZoneName = it },
                label = { Text("Nama Lokasi (e.g. Balai Pertemuan)", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputLat,
                    onValueChange = { inputLat = it },
                    placeholder = { Text("-6.9175") },
                    label = { Text("Lattitude", fontSize = 10.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = inputLng,
                    onValueChange = { inputLng = it },
                    placeholder = { Text("107.6191") },
                    label = { Text("Longitude", fontSize = 10.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            OutlinedTextField(
                value = inputRadius,
                onValueChange = { inputRadius = it },
                label = { Text("Radius Jangkauan (Meter)", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Button(
                onClick = {
                    val latNum = inputLat.toDoubleOrNull()
                    val lngNum = inputLng.toDoubleOrNull()
                    val radNum = inputRadius.toDoubleOrNull() ?: 100.0

                    if (inputZoneName.isNotEmpty() && latNum != null && lngNum != null) {
                        viewModel.addGeofence(inputZoneName, latNum, lngNum, radNum)
                        inputZoneName = ""
                        inputLat = ""
                        inputLng = ""
                        inputRadius = "100"
                        Toast.makeText(context, "Geofence Kantor Desa ditambahkan!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Lengkapi koordinat Latitude & Longitude valid!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("DAFTARKAN ZONA GEOFENCE DESA")
            }
        }
    }

    // LIST CURRENT ACTIVE GEOFENCES
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Zona Geofence Terpasang", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                allGeofences.forEach { zone ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(zone.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Lat: ${zone.latitude}, Lng: ${zone.longitude} (Radius: ${zone.radiusMeters.toInt()} meter)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        IconButton(onClick = { viewModel.removeGeofence(zone) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Geofence", tint = Color(0xFFEF4444))
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

// ============================================
// TAB 4: LEADERBOARD & HEDRA ECOSYSTEM
// ============================================
@Composable
fun LeaderboardTab(
    viewModel: AttendanceViewModel,
    allUsers: List<User>
) {
    val sortedOfficials = allUsers.sortedByDescending { it.score }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // RANKINGS HEADER CARD
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Ranking Disiplin & Kinerja Perangkat",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Peringkat dihitung otomatis berdasarkan akumulasi kehadiran tepat waktu dan liveness verifikasi AI.",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }

        // INTEGRASI HEDRA SUITE CARD (CMS DESA LINK APPOINTS)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Integrasi Portal Desa HEDRA Ecosystem",
                        color = Color(0xFF0EA5E9),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        "Aplikasi ini terhubung langsung menggunakan Single Sign-On (SSO) modul dengan core administratif desa:",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ecoList = listOf(
                            Pair("Sistem Surat Desa", Icons.Filled.Mail),
                            Pair("Website Desa HEDRA", Icons.Filled.Web),
                            Pair("Portal Kepegawaian", Icons.Filled.Work),
                            Pair("Pelayanan Mandiri", Icons.Filled.SupportAgent)
                        )
                        ecoList.forEach { (title, icon) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1E293B))
                                    .clickable {
                                        viewModel.addNotification("Ecosystem: Dialihkan ke portal $title (SSO Terverifikasi ✅)")
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(icon, contentDescription = null, tint = Color(0xFF0EA5E9), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // THE RANKING LIST ITEMS
        item {
            Text(
                "Papan Peringkat Kehadiran",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(sortedOfficials) { staff ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Position index or crown
                    val index = sortedOfficials.indexOf(staff) + 1
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when (index) {
                                    1 -> Color(0xFFF59E0B) // Gold
                                    2 -> Color(0xFF94A3B8) // Silver
                                    3 -> Color(0xFFB45309) // Bronze
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$index",
                            fontWeight = FontWeight.Bold,
                            color = if (index <= 3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(staff.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(staff.role, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Score Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (staff.score >= 90) Color(0xFF10B981).copy(alpha = 0.15f)
                                else Color(0xFFF59E0B).copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Skor: ${staff.score}",
                            color = if (staff.score >= 90) Color(0xFF10B981) else Color(0xFFF59E0B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

// ============================================
// AUXILIARY DESIGN MATH HELPERS
// ============================================
private fun calculateDistanceMeters(
    lat1: Double, lon1: Double,
    lat2: Double, lon2: Double
): Double {
    val earthRadius = 6371000.0 // meters
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return earthRadius * c
}

// ============================================
// NEW COMPONENT: MINI MAP VIEW USING CANVAS
// ============================================
@Composable
fun MiniMapView(
    currentLat: Double,
    currentLng: Double,
    allGeofences: List<GeofenceZone>
) {
    val centerLat = -6.9185
    val centerLng = 107.6195

    val widthDegrees = 0.012
    val heightDegrees = 0.012

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)), // Slate-900 background
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Verifikasi Peta Lokasi (Mini Map)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF334155))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "SKALA 1:10.000",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    fun getCanvasCoords(lat: Double, lng: Double): Offset {
                        val dLng = lng - centerLng
                        val dLat = lat - centerLat

                        val xNormalized = dLng / widthDegrees
                        val yNormalized = -dLat / heightDegrees 

                        val px = w / 2f + xNormalized.toFloat() * w
                        val py = h / 2f + yNormalized.toFloat() * h
                        return Offset(px, py)
                    }

                    // Grid lines
                    val gridLinesX = 8
                    val gridLinesY = 6
                    for (i in 0..gridLinesX) {
                        val x = w * (i.toFloat() / gridLinesX)
                        drawLine(
                            color = Color(0xFF334155).copy(alpha = 0.4f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1f
                        )
                    }
                    for (i in 0..gridLinesY) {
                        val y = h * (i.toFloat() / gridLinesY)
                        drawLine(
                            color = Color(0xFF334155).copy(alpha = 0.4f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                    }

                    // Draw geofence zones
                    allGeofences.forEach { zone ->
                        val coords = getCanvasCoords(zone.latitude, zone.longitude)
                        val radiusDegrees = zone.radiusMeters / 111000.0
                        val radiusPx = (radiusDegrees / widthDegrees) * w

                        val isInsideThisZone = calculateDistanceMeters(
                            currentLat, currentLng,
                            zone.latitude, zone.longitude
                        ) <= zone.radiusMeters

                        val zoneColor = if (isInsideThisZone) Color(0xFF10B981) else Color(0xFF38BDF8)

                        // Sphere shaded area
                        drawCircle(
                            color = zoneColor.copy(alpha = 0.12f),
                            radius = radiusPx.toFloat(),
                            center = coords
                        )

                        // Dashed outer border
                        drawCircle(
                            color = zoneColor.copy(alpha = 0.5f),
                            radius = radiusPx.toFloat(),
                            center = coords,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                            )
                        )

                        // Center point
                        drawCircle(
                            color = zoneColor,
                            radius = 4.dp.toPx(),
                            center = coords
                        )
                    }

                    // Draw User Dot with Pulse Animation
                    val userCoords = getCanvasCoords(currentLat, currentLng)
                    if (currentLat != 0.0 && currentLng != 0.0) {
                        var isInsideAny = false
                        allGeofences.forEach { zone ->
                            val dist = calculateDistanceMeters(
                                currentLat, currentLng,
                                zone.latitude, zone.longitude
                            )
                            if (dist <= zone.radiusMeters) {
                                isInsideAny = true
                            }
                        }

                        val userMarkerColor = if (isInsideAny) Color(0xFF10B981) else Color(0xFFEF4444)
                        val pulseFactor = (System.currentTimeMillis() % 1500) / 1500f
                        
                        drawCircle(
                            color = userMarkerColor.copy(alpha = 0.35f * (1f - pulseFactor)),
                            radius = (10.dp.toPx() + 18.dp.toPx() * pulseFactor),
                            center = userCoords
                        )

                        drawCircle(
                            color = userMarkerColor,
                            radius = 6.dp.toPx(),
                            center = userCoords
                        )

                        drawCircle(
                            color = Color.White,
                            radius = 6.dp.toPx(),
                            center = userCoords,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF10B981)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Terverifikasi Geofence", fontSize = 9.sp, color = Color(0xFF94A3B8))
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Luar Jangkauan Kantor", fontSize = 9.sp, color = Color(0xFF94A3B8))
                }
                Text("Desa Cibodas", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4F46E5))
            }
        }
    }
}

// ============================================
// NEW COMPONENT: DAILY ATTENDANCE RECORDS LIST
// ============================================
@Composable
fun DailyAttendanceRecordsList(
    personalLogsToday: List<AttendanceLog>,
    allGeofences: List<GeofenceZone>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.ListAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Catatan Presensi Hari Ini",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (personalLogsToday.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada rekaman presensi masuk/pulang untuk hari ini.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    personalLogsToday.forEach { log ->
                        var matchedZone: GeofenceZone? = null
                        var minDistance = Double.MAX_VALUE
                        allGeofences.forEach { zone ->
                            val distance = calculateDistanceMeters(
                                log.latitude, log.longitude,
                                zone.latitude, zone.longitude
                            )
                            if (distance <= zone.radiusMeters && distance < minDistance) {
                                minDistance = distance
                                matchedZone = zone
                            }
                        }

                        val locationVerificationResult = if (matchedZone != null) {
                            "Terverifikasi di ${matchedZone.name} (Jarak ~${minDistance.toInt()}m)"
                        } else {
                            if (log.status == "Tugas Lapangan") {
                                "Lolos (Mode Penugasan Luar Kantor)"
                            } else {
                                "Luar Radius Geoposition Desa Cibodas"
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (log.type == "Masuk") Color(0xFF10B981).copy(alpha = 0.15f)
                                                    else Color(0xFF4F46E5).copy(alpha = 0.15f)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = log.type.uppercase(),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (log.type == "Masuk") Color(0xFF10B981) else Color(0xFF4F46E5)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val timeStr = java.text.SimpleDateFormat("HH:mm:ss WIB", java.util.Locale.getDefault()).format(java.util.Date(log.timestamp))
                                        Text(
                                            text = timeStr,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                when (log.status) {
                                                    "Hadir" -> Color(0xFF10B981).copy(alpha = 0.15f)
                                                    "Tugas Lapangan" -> Color(0xFF0EA5E9).copy(alpha = 0.15f)
                                                    "Terlambat" -> Color(0xFFF59E0B).copy(alpha = 0.15f)
                                                    else -> Color(0xFFE2E8F0)
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = log.status,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (log.status) {
                                                "Hadir" -> Color(0xFF10B981)
                                                "Tugas Lapangan" -> Color(0xFF0EA5E9)
                                                "Terlambat" -> Color(0xFFF59E0B)
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.PinDrop,
                                        contentDescription = null,
                                        tint = if (matchedZone != null || log.status == "Tugas Lapangan") Color(0xFF10B981) else Color(0xFFEF4444),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = locationVerificationResult,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (matchedZone != null || log.status == "Tugas Lapangan") MaterialTheme.colorScheme.onSurface else Color(0xFFEF4444)
                                    )
                                }

                                if (log.livenessActions != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Akurasi Liveness: Aman (${log.livenessActions})",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
