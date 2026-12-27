package com.luxoranexus.wallet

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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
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
import retrofit2.http.POST
import retrofit2.http.Path
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Obsidian = Color(0xFF050816)
private val DeepNavy = Color(0xFF08102A)
private val ElectricBlue = Color(0xFF2979FF)
private val Cyan = Color(0xFF00E5FF)
private val Violet = Color(0xFF8B5CF6)
private val White = Color(0xFFF8FAFC)
private val Muted = Color(0xFF94A3B8)
private val OkGreen = Color(0xFF10B981)
private val WarnAmber = Color(0xFFF59E0B)
private val ErrRed = Color(0xFFFB7185)

private const val DEFAULT_RENDER_URL = "https://luxora-nexus-2.onrender.com"

data class HealthRes(val status: String? = null, val service: String? = null, val database: String? = null, val mode: String? = null)
data class LoginReq(val username: String, val password: String)
data class LoginRes(val ok: Boolean = false, val token: String? = null, val mustChangePassword: Boolean = false, val error: String? = null)
data class UserDto(
    val uid: String = "",
    val full_name: String = "",
    val account_status: String = "",
    val balance_paise: String = "0",
    val reward_balance_paise: String = "0",
    val referral_code: String = ""
)
data class TxDto(
    val transaction_id: String = "",
    val type: String = "",
    val amount_paise: String = "0",
    val status: String = "",
    val description: String = "",
    val payment_rail: String = ""
)
data class UserLookupRes(val ok: Boolean = false, val user: UserDto? = null, val transactions: List<TxDto> = emptyList(), val error: String? = null)
data class LeaderboardRowDto(val rank: Int = 0, val uidMasked: String = "", val displayName: String = "", val totalPaise: String = "0")
data class LeaderboardRes(val ok: Boolean = false, val sandbox: Boolean = true, val entries: List<LeaderboardRowDto> = emptyList(), val note: String? = null)

interface WalletApi {
    @GET("health")
    suspend fun health(): Response<HealthRes>

    @GET("api/v1/leaderboard/top10")
    suspend fun topTenLeaderboard(): Response<LeaderboardRes>

    @POST("api/v1/wallet/auth/login")
    suspend fun login(@Body req: LoginReq): Response<LoginRes>

    @GET("api/v1/wallet/users/{uid}")
    suspend fun lookupUser(@Header("Authorization") bearer: String, @Path("uid") uid: String): Response<UserLookupRes>
}

private fun createApi(baseUrl: String): WalletApi {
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
        .create(WalletApi::class.java)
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
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Obsidian, surface = DeepNavy)) {
                WalletApp()
            }
        }
    }
}

@Composable
private fun WalletApp() {
    val scope = rememberCoroutineScope()
    var baseUrl by rememberSaveable { mutableStateOf(DEFAULT_RENDER_URL) }
    var token by rememberSaveable { mutableStateOf<String?>(null) }
    var operatorName by rememberSaveable { mutableStateOf("") }
    var mustChangePw by rememberSaveable { mutableStateOf(false) }
    var healthText by rememberSaveable { mutableStateOf<String?>(null) }
    var healthOk by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Obsidian, DeepNavy, Color(0xFF040814))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (token == null) {
            OperatorLoginScreen(
                baseUrl = baseUrl,
                onBaseUrlChange = { baseUrl = it },
                healthText = healthText,
                healthOk = healthOk,
                busy = busy,
                onCheckHealth = {
                    scope.launch {
                        busy = true
                        val result = withContext(Dispatchers.IO) {
                            runCatching { createApi(baseUrl).health() }
                        }
                        busy = false
                        result.onSuccess { res ->
                            val body = res.body()
                            healthOk = res.isSuccessful && body?.status == "ok"
                            healthText = "HTTP ${res.code()} • db=${body?.database ?: "unknown"} • mode=${body?.mode ?: "sandbox"}"
                        }.onFailure { err ->
                            healthOk = false
                            healthText = "Unreachable: ${err.localizedMessage ?: "Network error"}"
                        }
                    }
                },
                onLogin = { username, password, onError ->
                    scope.launch {
                        busy = true
                        val result = withContext(Dispatchers.IO) {
                            runCatching { createApi(baseUrl).login(LoginReq(username.trim(), password)) }
                        }
                        busy = false
                        result.onSuccess { res ->
                            val body = res.body()
                            if (res.isSuccessful && body?.ok == true && !body.token.isNullOrBlank()) {
                                token = body.token
                                operatorName = username.trim()
                                mustChangePw = body.mustChangePassword
                            } else {
                                onError(body?.error ?: "Login failed (HTTP ${res.code()}). Ensure operator account & DATABASE_URL exist on Render.")
                            }
                        }.onFailure { err ->
                            onError("Network error: ${err.localizedMessage ?: "Check HTTPS URL"}")
                        }
                    }
                }
            )
        } else {
            OperatorDashboardScreen(
                baseUrl = baseUrl,
                token = token!!,
                operatorName = operatorName,
                mustChangePw = mustChangePw,
                onLogout = { token = null; operatorName = "" }
            )
        }
    }
}

@Composable
private fun OperatorLoginScreen(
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
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(ElectricBlue, Cyan)))
                .border(2.dp, White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = "Wallet Icon", tint = Obsidian, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("LUXORA NEXUS", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = White, letterSpacing = 2.sp)
        Text("WALLET OPERATOR CONSOLE", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Cyan, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DeepNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, Cyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Operator Sign In", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = White)
                Text("Username & password only. No registration, Google login, or OTP.", fontSize = 12.sp, color = Muted)

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorMsg = null },
                    label = { Text("Operator Username") },
                    leadingIcon = { Icon(Icons.Rounded.Person, null, tint = Cyan) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan, unfocusedBorderColor = White.copy(alpha = 0.2f),
                        focusedTextColor = White, unfocusedTextColor = White, focusedLabelColor = Cyan
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = Cyan) },
                    trailingIcon = {
                        IconButton(onClick = { pwVisible = !pwVisible }) {
                            Icon(if (pwVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Toggle password", tint = Muted)
                        }
                    },
                    visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan, unfocusedBorderColor = White.copy(alpha = 0.2f),
                        focusedTextColor = White, unfocusedTextColor = White, focusedLabelColor = Cyan
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = onBaseUrlChange,
                    label = { Text("Backend HTTPS URL") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Violet, unfocusedBorderColor = White.copy(alpha = 0.16f),
                        focusedTextColor = White, unfocusedTextColor = Muted, focusedLabelColor = Violet
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = ErrRed, fontSize = 13.sp)
                }

                if (busy) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Cyan, modifier = Modifier.size(28.dp))
                    }
                } else {
                    Button(
                        onClick = {
                            if (username.isBlank() || password.isBlank()) errorMsg = "Enter username and password."
                            else onLogin(username, password) { errorMsg = it }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Obsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Sign In as Operator", fontWeight = FontWeight.Bold)
                    }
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
                if (!healthText.isNullOrBlank()) {
                    Text(healthText, color = if (healthOk) OkGreen else WarnAmber, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun OperatorDashboardScreen(
    baseUrl: String,
    token: String,
    operatorName: String,
    mustChangePw: Boolean,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var searchUid by rememberSaveable { mutableStateOf("") }
    var lookup by remember { mutableStateOf<UserLookupRes?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var topTen by remember { mutableStateOf<List<LeaderboardRowDto>>(emptyList()) }
    var boardNote by remember { mutableStateOf<String?>("Auto-updates every 1 hr • Sandbox") }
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

    LaunchedEffect(baseUrl) {
        while (true) {
            loadTopTen()
            delay(60L * 60L * 1000L) // 1 hour
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Wallet Operator", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = White)
                    Text("Signed in: $operatorName (Read-Only)", fontSize = 12.sp, color = Cyan)
                }
                IconButton(onClick = onLogout) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, "Logout", tint = ErrRed)
                }
            }
        }
        if (mustChangePw) {
            item {
                Surface(shape = RoundedCornerShape(12.dp), color = WarnAmber.copy(alpha = 0.16f), border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, null, tint = WarnAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Temporary password active — rotate credentials.", color = WarnAmber, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = DeepNavy.copy(alpha = 0.85f), border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = WarnAmber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Top 10 Leaderboard", fontWeight = FontWeight.Bold, color = White, fontSize = 15.sp)
                                Text(boardNote ?: "", color = Cyan, fontSize = 11.sp)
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
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("#${row.rank}  ${row.displayName} (${row.uidMasked})", color = White, fontSize = 13.sp)
                                Text(formatInr(row.totalPaise), color = OkGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = DeepNavy.copy(alpha = 0.85f), border = BorderStroke(1.dp, Cyan.copy(alpha = 0.35f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Search User by 10-Digit UID", fontWeight = FontWeight.SemiBold, color = White)
                    OutlinedTextField(
                        value = searchUid,
                        onValueChange = { searchUid = it.filter(Char::isDigit).take(10) },
                        label = { Text("10-digit UID") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Cyan) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = White.copy(alpha = 0.2f), focusedTextColor = White, unfocusedTextColor = White),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = searchUid.length == 10 && !loading,
                        onClick = {
                            scope.launch {
                                loading = true
                                statusMsg = null
                                val r = withContext(Dispatchers.IO) {
                                    runCatching { createApi(baseUrl).lookupUser("Bearer $token", searchUid) }
                                }
                                loading = false
                                r.onSuccess { res ->
                                    if (res.isSuccessful && res.body()?.ok == true) lookup = res.body()
                                    else statusMsg = res.body()?.error ?: "User not found (HTTP ${res.code()})"
                                }.onFailure { statusMsg = "Error: ${it.localizedMessage}" }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (loading) "Searching..." else "Inspect Account Ledger", fontWeight = FontWeight.Bold)
                    }
                    if (!statusMsg.isNullOrBlank()) Text(statusMsg!!, color = ErrRed, fontSize = 12.sp)
                }
            }
        }
        val u = lookup?.user
        if (u != null) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFF0D1838), border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(u.full_name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = White)
                        Text("UID: ${u.uid} • Status: ${u.account_status}", color = Cyan, fontSize = 12.sp)
                        Text("Sandbox Balance: ${formatInr(u.balance_paise)}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = OkGreen)
                        Text("Promotional Rewards: ${formatInr(u.reward_balance_paise)} • Ref: ${u.referral_code}", color = Muted, fontSize = 12.sp)
                        Text("Operators cannot directly edit financial balances.", color = WarnAmber, fontSize = 11.sp)
                    }
                }
            }
            items(lookup?.transactions.orEmpty(), key = { it.transaction_id }) { tx ->
                Surface(shape = RoundedCornerShape(14.dp), color = DeepNavy.copy(alpha = 0.8f), border = BorderStroke(1.dp, White.copy(alpha = 0.12f)), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tx.description, color = White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${tx.type} • ${tx.payment_rail} • ${tx.status}", color = Muted, fontSize = 11.sp)
                        }
                        Text(formatInr(tx.amount_paise), color = Cyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
