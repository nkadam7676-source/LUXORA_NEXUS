package com.luxoranexus.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Obsidian = Color(0xFF0A061A)
private val DeepViolet = Color(0xFF130B2E)
private val Violet = Color(0xFF8B5CF6)
private val Purple = Color(0xFFA855F7)
private val Cyan = Color(0xFF00E5FF)
private val White = Color(0xFFF8FAFC)
private val Muted = Color(0xFFA1A1C2)
private val OkGreen = Color(0xFF10B981)
private val WarnAmber = Color(0xFFF59E0B)
private val ErrRed = Color(0xFFFB7185)

private const val DEFAULT_RENDER_URL = "https://luxora-nexus-2.onrender.com"

data class HealthRes(val status: String? = null, val service: String? = null, val database: String? = null, val mode: String? = null)
data class AdminLoginReq(val username: String, val password: String)
data class AdminLoginRes(val ok: Boolean = false, val token: String? = null, val mustChangePassword: Boolean = false, val error: String? = null)
data class UsersStats(val total: String = "0", val active: String = "0", val suspended: String = "0")
data class TxStats(val total: String = "0", val pending: String = "0", val completed: String = "0", val test_deposits_paise: String = "0")
data class AuditDto(val id: String = "", val actor_role: String = "", val action: String = "", val target_entity: String = "")
data class DashboardRes(val ok: Boolean = false, val users: UsersStats? = null, val transactions: TxStats? = null, val auditLogs: List<AuditDto> = emptyList(), val error: String? = null)
data class StatusReq(val status: String)
data class StatusRes(val ok: Boolean = false, val uid: String? = null, val status: String? = null, val error: String? = null)
data class UserDto(val uid: String = "", val full_name: String = "", val account_status: String = "", val balance_paise: String = "0")
data class LookupRes(val ok: Boolean = false, val user: UserDto? = null, val error: String? = null)
data class LeaderboardRowDto(val rank: Int = 0, val uidMasked: String = "", val displayName: String = "", val totalPaise: String = "0")
data class LeaderboardRes(val ok: Boolean = false, val sandbox: Boolean = true, val entries: List<LeaderboardRowDto> = emptyList(), val note: String? = null)

interface AdminApi {
    @GET("health")
    suspend fun health(): Response<HealthRes>

    @GET("api/v1/leaderboard/top10")
    suspend fun topTenLeaderboard(): Response<LeaderboardRes>

    @POST("api/v1/admin/auth/login")
    suspend fun login(@Body req: AdminLoginReq): Response<AdminLoginRes>

    @GET("api/v1/admin/dashboard")
    suspend fun dashboard(@Header("Authorization") bearer: String): Response<DashboardRes>

    @GET("api/v1/wallet/users/{uid}")
    suspend fun lookupUser(@Header("Authorization") bearer: String, @Path("uid") uid: String): Response<LookupRes>

    @PATCH("api/v1/admin/users/{uid}/status")
    suspend fun updateUserStatus(@Header("Authorization") bearer: String, @Path("uid") uid: String, @Body req: StatusReq): Response<StatusRes>
}

private fun createApi(baseUrl: String): AdminApi {
    val normalized = baseUrl.trim().trimEnd('/').ifBlank { DEFAULT_RENDER_URL } + "/"
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
    return Retrofit.Builder()
        .baseUrl(normalized)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AdminApi::class.java)
}

private fun formatInr(paiseStr: String): String {
    val paise = paiseStr.toLongOrNull() ?: 0L
    val india = Locale.Builder().setLanguage("en").setRegion("IN").build()
    return NumberFormat.getCurrencyInstance(india).format(paise / 100.0)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Obsidian, surface = DeepViolet)) {
                AdminApp()
            }
        }
    }
}

@Composable
private fun AdminApp() {
    val scope = rememberCoroutineScope()
    var baseUrl by rememberSaveable { mutableStateOf(DEFAULT_RENDER_URL) }
    var token by rememberSaveable { mutableStateOf<String?>(null) }
    var adminName by rememberSaveable { mutableStateOf("") }
    var healthText by rememberSaveable { mutableStateOf<String?>(null) }
    var healthOk by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Obsidian, DeepViolet, Color(0xFF070412))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (token == null) {
            AdminLoginScreen(
                baseUrl = baseUrl,
                onBaseUrlChange = { baseUrl = it },
                healthText = healthText,
                healthOk = healthOk,
                busy = busy,
                onCheckHealth = {
                    scope.launch {
                        busy = true
                        val r = withContext(Dispatchers.IO) { runCatching { createApi(baseUrl).health() } }
                        busy = false
                        r.onSuccess { res ->
                            val b = res.body()
                            healthOk = res.isSuccessful && b?.status == "ok"
                            healthText = "HTTP ${res.code()} • db=${b?.database ?: "unknown"} • mode=${b?.mode ?: "sandbox"}"
                        }.onFailure { err ->
                            healthOk = false
                            healthText = "Unreachable: ${err.localizedMessage ?: "Network error"}"
                        }
                    }
                },
                onLogin = { username, password, onError ->
                    scope.launch {
                        busy = true
                        val r = withContext(Dispatchers.IO) { runCatching { createApi(baseUrl).login(AdminLoginReq(username.trim(), password)) } }
                        busy = false
                        r.onSuccess { res ->
                            val b = res.body()
                            if (res.isSuccessful && b?.ok == true && !b.token.isNullOrBlank()) {
                                token = b.token
                                adminName = username.trim()
                            } else {
                                onError(b?.error ?: "Admin login failed (HTTP ${res.code()}). Run bootstrap-admin on Render DB first.")
                            }
                        }.onFailure { err -> onError("Network error: ${err.localizedMessage}") }
                    }
                }
            )
        } else {
            AdminControlCenter(baseUrl = baseUrl, token = token!!, adminName = adminName, onLogout = { token = null; adminName = "" })
        }
    }
}

@Composable
private fun AdminLoginScreen(
    baseUrl: String,
    onBaseUrlChange: (String) -> Unit,
    healthText: String?,
    healthOk: Boolean,
    busy: Boolean,
    onCheckHealth: () -> Unit,
    onLogin: (String, String, (String) -> Unit) -> Unit
) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var pwVisible by rememberSaveable { mutableStateOf(false) }
    var errText by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(68.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet, Purple, Cyan))).border(2.dp, White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.AdminPanelSettings, "Admin Icon", tint = Obsidian, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("LUXORA NEXUS", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = White, letterSpacing = 2.sp)
        Text("SUPER ADMIN CONTROL CENTER", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Purple, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(20.dp))

        Surface(shape = RoundedCornerShape(22.dp), color = DeepViolet.copy(alpha = 0.85f), border = BorderStroke(1.dp, Purple.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Administrator Login", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = White)
                Text("Strict SUPER_ADMIN authentication. No public signup or OTP.", fontSize = 12.sp, color = Muted)

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errText = null },
                    label = { Text("Admin Username") },
                    leadingIcon = { Icon(Icons.Rounded.Person, null, tint = Purple) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Purple, unfocusedBorderColor = White.copy(alpha = 0.2f), focusedTextColor = White, unfocusedTextColor = White),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errText = null },
                    label = { Text("Admin Password") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = Purple) },
                    trailingIcon = {
                        IconButton(onClick = { pwVisible = !pwVisible }) {
                            Icon(if (pwVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Toggle password", tint = Muted)
                        }
                    },
                    visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Purple, unfocusedBorderColor = White.copy(alpha = 0.2f), focusedTextColor = White, unfocusedTextColor = White),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = onBaseUrlChange,
                    label = { Text("Backend HTTPS URL") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = White.copy(alpha = 0.16f), focusedTextColor = White, unfocusedTextColor = Muted),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errText.isNullOrBlank()) Text(errText!!, color = ErrRed, fontSize = 13.sp)

                if (busy) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Purple, modifier = Modifier.size(28.dp)) }
                } else {
                    Button(
                        onClick = {
                            if (username.isBlank() || password.isBlank()) errText = "Enter username and password."
                            else onLogin(username, password) { errText = it }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("Sign In as Super Admin", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = onCheckHealth,
                        border = BorderStroke(1.dp, Cyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(if (healthOk) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff, null, tint = if (healthOk) OkGreen else Cyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Test Live /health", color = White)
                    }
                }
                if (!healthText.isNullOrBlank()) Text(healthText, color = if (healthOk) OkGreen else WarnAmber, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AdminControlCenter(baseUrl: String, token: String, adminName: String, onLogout: () -> Unit) {
    val scope = rememberCoroutineScope()
    var dashboard by remember { mutableStateOf<DashboardRes?>(null) }
    var searchUid by rememberSaveable { mutableStateOf("") }
    var foundUser by remember { mutableStateOf<UserDto?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var topTen by remember { mutableStateOf<List<LeaderboardRowDto>>(emptyList()) }
    var boardNote by remember { mutableStateOf("Auto-updates every 1 hr • Sandbox") }
    var boardLoading by remember { mutableStateOf(false) }

    fun loadTopTen() {
        scope.launch {
            boardLoading = true
            val r = withContext(Dispatchers.IO) { runCatching { createApi(baseUrl).topTenLeaderboard() } }
            boardLoading = false
            r.onSuccess { res ->
                val b = res.body()
                if (res.isSuccessful && b?.ok == true) {
                    topTen = b.entries
                    boardNote = b.note ?: "Live • Auto-updates every 1 hr (${if (b.sandbox) "Sandbox" else "Live"})"
                }
            }.onFailure {
                boardNote = "Could not load leaderboard (check /health)"
            }
        }
    }

    fun refreshDashboard() {
        scope.launch {
            loading = true
            val r = withContext(Dispatchers.IO) { runCatching { createApi(baseUrl).dashboard("Bearer $token") } }
            loading = false
            r.onSuccess { res ->
                if (res.isSuccessful) dashboard = res.body()
                else infoMsg = "Dashboard error HTTP ${res.code()}"
            }.onFailure { infoMsg = "Error: ${it.localizedMessage}" }
        }
    }

    LaunchedEffect(Unit) { refreshDashboard() }
    LaunchedEffect(baseUrl) {
        while (true) {
            loadTopTen()
            delay(60L * 60L * 1000L) // 1 hour auto-update
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Control Center", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = White)
                    Text("Admin: $adminName", fontSize = 12.sp, color = Purple)
                }
                Row {
                    IconButton(onClick = { refreshDashboard() }) { Icon(Icons.Rounded.Refresh, "Refresh", tint = Cyan) }
                    IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Rounded.Logout, "Logout", tint = ErrRed) }
                }
            }
        }
        val uStats = dashboard?.users
        val tStats = dashboard?.transactions
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetric("Total Users", uStats?.total ?: "-", Cyan, Modifier.weight(1f))
                AdminMetric("Active", uStats?.active ?: "-", OkGreen, Modifier.weight(1f))
                AdminMetric("Suspended", uStats?.suspended ?: "-", ErrRed, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetric("Pending TXN", tStats?.pending ?: "-", WarnAmber, Modifier.weight(1f))
                AdminMetric("Completed TXN", tStats?.completed ?: "-", OkGreen, Modifier.weight(1f))
                AdminMetric("Test Deposits", formatInr(tStats?.test_deposits_paise ?: "0"), Purple, Modifier.weight(1f))
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = DeepViolet.copy(alpha = 0.85f), border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = WarnAmber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Top 10 Leaderboard", fontWeight = FontWeight.Bold, color = White, fontSize = 15.sp)
                                Text(boardNote, color = Cyan, fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = { loadTopTen() }, enabled = !boardLoading) {
                            Icon(Icons.Rounded.Refresh, "Refresh leaderboard", tint = Cyan)
                        }
                    }
                    if (topTen.isEmpty()) {
                        Text("No ranked accounts yet. Connect Render PostgreSQL to display live Top 10 totals.", color = Muted, fontSize = 12.sp)
                    } else {
                        topTen.take(10).forEach { row ->
                            val rankColor = when (row.rank) {
                                1 -> WarnAmber
                                2 -> Color(0xFFE2E8F0)
                                3 -> Color(0xFFFB923C)
                                else -> Purple
                            }
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("#${row.rank}  ${row.displayName} (${row.uidMasked})", color = if (row.rank <= 3) rankColor else White, fontWeight = if (row.rank <= 3) FontWeight.SemiBold else FontWeight.Normal, fontSize = 13.sp)
                                Text(formatInr(row.totalPaise), color = OkGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = DeepViolet.copy(alpha = 0.85f), border = BorderStroke(1.dp, Purple.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("User Management (Suspend / Reactivate)", fontWeight = FontWeight.SemiBold, color = White)
                    OutlinedTextField(
                        value = searchUid,
                        onValueChange = { searchUid = it.filter(Char::isDigit).take(10) },
                        label = { Text("10-digit UID") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Purple) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Purple, unfocusedBorderColor = White.copy(alpha = 0.2f), focusedTextColor = White, unfocusedTextColor = White),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = searchUid.length == 10 && !loading,
                        onClick = {
                            scope.launch {
                                loading = true
                                infoMsg = null
                                val r = withContext(Dispatchers.IO) { runCatching { createApi(baseUrl).lookupUser("Bearer $token", searchUid) } }
                                loading = false
                                r.onSuccess { res -> foundUser = res.body()?.user; if (foundUser == null) infoMsg = "User not found" }
                                    .onFailure { infoMsg = "Error: ${it.localizedMessage}" }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Find User", fontWeight = FontWeight.Bold) }
                    val f = foundUser
                    if (f != null) {
                        Text("${f.full_name} • ${f.account_status} • ${formatInr(f.balance_paise)}", color = Cyan, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { runCatching { createApi(baseUrl).updateUserStatus("Bearer $token", f.uid, StatusReq("SUSPENDED")) } }
                                        r.onSuccess { infoMsg = "Account ${f.uid} SUSPENDED"; refreshDashboard() }
                                    }
                                },
                                border = BorderStroke(1.dp, ErrRed),
                                modifier = Modifier.weight(1f)
                            ) { Text("Suspend", color = ErrRed) }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { runCatching { createApi(baseUrl).updateUserStatus("Bearer $token", f.uid, StatusReq("ACTIVE")) } }
                                        r.onSuccess { infoMsg = "Account ${f.uid} ACTIVE"; refreshDashboard() }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OkGreen, contentColor = Obsidian),
                                modifier = Modifier.weight(1f)
                            ) { Text("Reactivate") }
                        }
                    }
                    if (!infoMsg.isNullOrBlank()) Text(infoMsg!!, color = Cyan, fontSize = 12.sp)
                }
            }
        }
        item { Text("Immutable Audit Logs", fontWeight = FontWeight.SemiBold, color = White) }
        items(dashboard?.auditLogs.orEmpty(), key = { it.id }) { log ->
            Surface(shape = RoundedCornerShape(12.dp), color = DeepViolet.copy(alpha = 0.7f), border = BorderStroke(1.dp, White.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(log.action, color = White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("${log.actor_role} • ${log.target_entity}", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AdminMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = DeepViolet.copy(alpha = 0.85f), border = BorderStroke(1.dp, color.copy(alpha = 0.4f)), modifier = modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(label, color = Muted, fontSize = 11.sp)
        }
    }
}
