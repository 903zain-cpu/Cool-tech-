package com.example.licensing

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Offline-first licence gate.
 *
 * First activation requires internet so the activation date is trusted. After activation,
 * the cached plan and server activation timestamp enforce subscription expiry locally,
 * even while offline. Server-side revocation is learned on the next successful connection.
 *
 * Local expiry uses the device wall clock; a determined user may tamper with device time.
 * The installation ID is an app-installation token, not a hardware fingerprint.
 */
@Composable
fun LicenseGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var checking by remember { mutableStateOf(true) }
    var activated by remember { mutableStateOf(false) }
    var hasLocalActivation by remember { mutableStateOf(false) }
    var configured by remember { mutableStateOf(true) }
    var licenseCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val refreshInFlight = remember { AtomicBoolean(false) }

    // Enforce the purchased term from the activation data saved on this installation.
    // This runs locally and does not need Firebase or an internet connection.
    fun enforceCachedTerm(): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val plan = prefs.getString("cached_plan_type", null) ?: return true
        if (plan == "lifetime" || plan == "free" && prefs.getLong("cached_duration_days", -1L) < 0L) return true
        val durationDays = prefs.getLong("cached_duration_days", -1L)
        val activatedAt = prefs.getLong("cached_activated_at_ms", 0L)
        if (durationDays <= 0L || activatedAt <= 0L) return true
        val expiryMillis = activatedAt + durationDays * 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        val lastSeen = prefs.getLong("last_seen_device_time_ms", 0L)
        if (lastSeen > 0L && now < lastSeen) {
            activated = false
            hasLocalActivation = false
            message = "This licence has expired or is no longer active. Contact the Cool Tech owner."
            prefs.edit().remove(KEY_LOCAL_ACTIVE).apply()
            return false
        }
        prefs.edit().putLong("last_seen_device_time_ms", maxOf(now, lastSeen)).apply()
        if (now >= expiryMillis) {
            activated = false
            hasLocalActivation = false
            message = "This licence has expired or is no longer active. Contact the Cool Tech owner."
            prefs.edit().remove(KEY_LOCAL_ACTIVE).apply()
            return false
        }
        return true
    }

    fun isWithinTerm(snapshot: DocumentSnapshot): Boolean {
        val plan = snapshot.getString("planType") ?: return false
        if (plan == "lifetime") return true
        val durationDays = snapshot.getLong("durationDays")
        if (plan == "free" && durationDays == null) return true
        val activatedAt = snapshot.getTimestamp("activatedAt") ?: return false
        if (durationDays == null || durationDays <= 0L) return false
        val expiryMillis = activatedAt.toDate().time + durationDays * 24L * 60L * 60L * 1000L
        return System.currentTimeMillis() < expiryMillis
    }

    fun verifyExisting(userId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val documentId = prefs.getString(KEY_LICENSE_ID, null)
        if (documentId.isNullOrBlank()) {
            checking = false
            return
        }
        if (!enforceCachedTerm()) {
            checking = false
            return
        }
        if (!refreshInFlight.compareAndSet(false, true)) return

        FirebaseFirestore.getInstance().collection("licenses").document(documentId)
            .get()
            .addOnSuccessListener { snapshot ->
                refreshInFlight.set(false)
                val deviceId = installationId(context)
                val valid = snapshot.exists() &&
                    snapshot.getString("status") == "active" &&
                    snapshot.getString("activatedUid") == userId &&
                    snapshot.getString("deviceId") == deviceId &&
                    isWithinTerm(snapshot)
                checking = false
                if (valid) {
                    hasLocalActivation = true
                    activated = true
                    message = ""
                    prefs.edit().putLong(KEY_LAST_ONLINE_CHECK, System.currentTimeMillis()).apply()
                } else {
                    hasLocalActivation = false
                    activated = false
                    prefs.edit().remove(KEY_LOCAL_ACTIVE).apply()
                    message = "This licence has expired or is no longer active. Contact the Cool Tech owner."
                }
            }
            .addOnFailureListener {
                refreshInFlight.set(false)
                checking = false
                // A previously activated installation remains usable when the server
                // cannot be reached. Do not turn a temporary outage into a lockout.
                if (!hasLocalActivation) {
                    message = "Connect to the internet to activate or verify your Cool Tech licence."
                }
            }
    }

    fun refreshFromServer() {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val documentId = prefs.getString(KEY_LICENSE_ID, null)
        if (documentId.isNullOrBlank()) {
            checking = false
            return
        }
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivity.activeNetwork
        val capabilities = network?.let(connectivity::getNetworkCapabilities)
        val online = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        if (!online) {
            enforceCachedTerm()
            checking = false
            return
        }

        val app = FirebaseApp.initializeApp(context)
        if (app == null) {
            configured = false
            checking = false
            if (!hasLocalActivation) {
                message = "Cool Tech licensing is not configured. Please contact the app provider."
            }
            return
        }
        configured = true
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
        if (currentUser != null) {
            verifyExisting(currentUser.uid)
        } else {
            auth.signInAnonymously()
                .addOnSuccessListener { result ->
                    val uid = result.user?.uid
                    if (!uid.isNullOrBlank()) verifyExisting(uid)
                    else {
                        checking = false
                        if (!hasLocalActivation) message = "Connect to the internet and try again."
                    }
                }
                .addOnFailureListener {
                    checking = false
                    if (!hasLocalActivation) message = "Connect to the internet to activate your licence."
                }
        }
    }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedId = prefs.getString(KEY_LICENSE_ID, null)
        // Older app builds persisted the licence document ID only after successful online activation.
        // Treat that existing record as a valid local activation during this upgrade.
        val locallyActivated = !savedId.isNullOrBlank() && enforceCachedTerm()
        hasLocalActivation = locallyActivated
        activated = locallyActivated
        checking = !locallyActivated

        // A cached successful activation opens the app immediately, without waiting
        // for Firebase or blocking offline use.
        refreshFromServer()
    }

    DisposableEffect(context, lifecycleOwner) {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                refreshFromServer()
            }
        }
        try {
            connectivity.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
            // The app still checks again whenever it returns to the foreground.
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshFromServer()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            try {
                connectivity.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
                // Callback may not have been registered.
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (activated) {
        content()
        return
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = androidx.compose.ui.graphics.Color(0xFF070B19)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand header follows the Cool Tech owner portal visual language.
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(
                                    androidx.compose.ui.graphics.Color(0xFF08BCEB),
                                    androidx.compose.ui.graphics.Color(0xFF8050E8)
                                )
                            ),
                            androidx.compose.foundation.shape.RoundedCornerShape(15.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✦", color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.headlineMedium)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "COOL TECH",
                        color = androidx.compose.ui.graphics.Color(0xFFEDF5FF),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                    )
                    Text(
                        "HOME SERVICES",
                        color = androidx.compose.ui.graphics.Color(0xFF8DA8D5),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 2.sp
                    )
                }
            }

            // Activation/login is deliberately placed first, above the plans.
            NeonPanel(borderColor = androidx.compose.ui.graphics.Color(0xFF377FEA)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🔐", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Already have an activation code?",
                            color = androidx.compose.ui.graphics.Color(0xFFF2F6FF),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Text(
                            "Paste your code to unlock the app",
                            color = androidx.compose.ui.graphics.Color(0xFF9FC8F4),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (checking || busy) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = androidx.compose.ui.graphics.Color(0xFF47EAFF)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (busy) "Activating your licence…" else "Checking licence…",
                        color = androidx.compose.ui.graphics.Color(0xFFB9C9E8)
                    )
                } else {
                    OutlinedTextField(
                        value = licenseCode,
                        onValueChange = {
                            licenseCode = it.uppercase()
                                .filter { c -> c.isLetterOrDigit() || c == '-' }
                                .take(32)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Activation code") },
                        placeholder = { Text("Paste your activation code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters
                        ),
                        enabled = configured,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedTextColor = androidx.compose.ui.graphics.Color(0xFFEDF5FF),
                            unfocusedTextColor = androidx.compose.ui.graphics.Color(0xFFEDF5FF),
                            focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF47EAFF),
                            unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF405D91),
                            focusedLabelColor = androidx.compose.ui.graphics.Color(0xFF47EAFF),
                            unfocusedLabelColor = androidx.compose.ui.graphics.Color(0xFF91A9D1),
                            cursorColor = androidx.compose.ui.graphics.Color(0xFF47EAFF),
                            focusedContainerColor = androidx.compose.ui.graphics.Color(0xFF0A142C),
                            unfocusedContainerColor = androidx.compose.ui.graphics.Color(0xFF0A142C)
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val code = licenseCode.trim().uppercase()
                            if (code.length < 12) {
                                message = "Enter the complete activation code."
                                return@Button
                            }
                            busy = true
                            message = ""
                            val app = FirebaseApp.initializeApp(context)
                            if (app == null) {
                                configured = false
                                busy = false
                                message = "Connect to the internet and contact the Cool Tech owner if this continues."
                                return@Button
                            }
                            val auth = FirebaseAuth.getInstance()
                            val activate: (String) -> Unit = { uid ->
                                val id = sha256(code)
                                val ref = FirebaseFirestore.getInstance().collection("licenses").document(id)
                                val deviceId = installationId(context)
                                FirebaseFirestore.getInstance().runTransaction { transaction ->
                                    val snapshot = transaction.get(ref)
                                    if (!snapshot.exists() || snapshot.getString("status") != "available") {
                                        throw IllegalStateException("This code is invalid, already used, or revoked.")
                                    }
                                    val plan = snapshot.getString("planType")
                                    val days = snapshot.getLong("durationDays")
                                    val validPlan = plan == "lifetime" ||
                                        plan == "monthly" && days == 30L ||
                                        plan == "yearly" && days == 365L ||
                                        plan == "free" && (days == null || days in 1L..36500L)
                                    if (!validPlan) throw IllegalStateException("This licence plan is invalid. Contact the Cool Tech owner.")
                                    transaction.update(
                                        ref,
                                        mapOf(
                                            "status" to "active",
                                            "activatedUid" to uid,
                                            "deviceId" to deviceId,
                                            "activatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    true
                                }.addOnSuccessListener {
                                    val licencePrefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                    licencePrefs.edit()
                                        .putString(KEY_LICENSE_ID, id)
                                        .putBoolean(KEY_LOCAL_ACTIVE, true)
                                        .putLong(KEY_LAST_ONLINE_CHECK, System.currentTimeMillis())
                                        .apply()
                                    ref.get().addOnSuccessListener { activeSnapshot ->
                                        val plan = activeSnapshot.getString("planType")
                                        val activatedAt = activeSnapshot.getTimestamp("activatedAt")?.toDate()?.time
                                        if (!plan.isNullOrBlank() && activatedAt != null) {
                                            licencePrefs.edit()
                                                .putString("cached_plan_type", plan)
                                                .putLong("cached_duration_days", activeSnapshot.getLong("durationDays") ?: -1L)
                                                .putLong("cached_activated_at_ms", activatedAt)
                                                .apply()
                                        }
                                    }
                                    hasLocalActivation = true
                                    busy = false
                                    activated = true
                                    checking = false
                                }.addOnFailureListener { error ->
                                    busy = false
                                    checking = false
                                    message = error.localizedMessage
                                        ?: "Activation failed. Check your internet connection and try again."
                                }
                            }
                            val user = auth.currentUser
                            if (user != null) activate(user.uid)
                            else auth.signInAnonymously()
                                .addOnSuccessListener { result ->
                                    val uid = result.user?.uid
                                    if (!uid.isNullOrBlank()) activate(uid)
                                    else {
                                        busy = false
                                        message = "Could not verify your account. Please try again online."
                                    }
                                }
                                .addOnFailureListener {
                                    busy = false
                                    message = "Connect to the internet to activate your licence."
                                }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = configured && !busy && licenseCode.isNotBlank(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.ui.graphics.Color(0xFF087FB8),
                            contentColor = androidx.compose.ui.graphics.Color.White,
                            disabledContainerColor = androidx.compose.ui.graphics.Color(0xFF233452)
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp)
                    ) {
                        Text(
                            "⚡  ACTIVATE & CONTINUE",
                            modifier = Modifier.padding(vertical = 5.dp),
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        message,
                        color = androidx.compose.ui.graphics.Color(0xFFFF9DAF),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            NeonPanel(borderColor = androidx.compose.ui.graphics.Color(0xFF168DBD)) {
                Text(
                    "WELCOME TO COOL TECH",
                    color = androidx.compose.ui.graphics.Color(0xFF47EAFF),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Professional services.\nMade simple.",
                    color = androidx.compose.ui.graphics.Color(0xFFF0F5FF),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                )
                Text(
                    "Manage your home-service work in one place.",
                    color = androidx.compose.ui.graphics.Color(0xFFA9C8EC),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "CHOOSE YOUR ACCESS PLAN",
                color = androidx.compose.ui.graphics.Color(0xFFF0F5FF),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            PlanPurchaseOption(
                title = "MONTHLY",
                price = "Rs. 500",
                description = "30 days from first activation",
                borderColor = androidx.compose.ui.graphics.Color(0xFF12BCEB),
                onBuy = { openCoolTechWhatsApp(context, "Hello Cool Tech, I want to buy the Monthly plan (Rs. 500). Please guide me with payment and activation.") }
            )
            PlanPurchaseOption(
                title = "YEARLY",
                price = "Rs. 2,500",
                description = "365 days from first activation · Popular",
                borderColor = androidx.compose.ui.graphics.Color(0xFF9B55F4),
                onBuy = { openCoolTechWhatsApp(context, "Hello Cool Tech, I want to buy the Yearly plan (Rs. 2,500). Please guide me with payment and activation.") }
            )
            PlanPurchaseOption(
                title = "LIFETIME",
                price = "Rs. 6,000",
                description = "One-time payment · Never expires",
                borderColor = androidx.compose.ui.graphics.Color(0xFF12BCEB),
                onBuy = { openCoolTechWhatsApp(context, "Hello Cool Tech, I want to buy the Lifetime plan (Rs. 6,000). Please guide me with payment and activation.") }
            )

            Spacer(Modifier.height(14.dp))
            NeonPanel(borderColor = androidx.compose.ui.graphics.Color(0xFF12C98B)) {
                Text(
                    "PAYMENT OPTIONS",
                    color = androidx.compose.ui.graphics.Color(0xFF7CECC4),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
                Spacer(Modifier.height(7.dp))
                Text("Easypaisa   03433676056", color = androidx.compose.ui.graphics.Color(0xFFE4EDFF))
                Text("JazzCash     03072644658", color = androidx.compose.ui.graphics.Color(0xFFE4EDFF))
                Text("WhatsApp    03433676056", color = androidx.compose.ui.graphics.Color(0xFFE4EDFF))
                Spacer(Modifier.height(8.dp))
                Text(
                    "After payment, your activation code is issued once we confirm the payment in our account.",
                    color = androidx.compose.ui.graphics.Color(0xFF9BAFD0),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        openCoolTechWhatsApp(
                            context,
                            "Hello Cool Tech, I would like information about the app and subscription plans."
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.ui.graphics.Color(0xFF087F72)
                    )
                ) { Text("Contact Cool Tech on WhatsApp") }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Your subscription starts on first activation. After activation, the app works offline. Expiry and revocation are checked when internet is available again. One code works on one app installation.",
                color = androidx.compose.ui.graphics.Color(0xFF8295B8),
                style = MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

private const val PREFS = "cool_tech_licensing"
private const val KEY_LICENSE_ID = "license_document_id"
private const val KEY_LOCAL_ACTIVE = "locally_activated"
private const val KEY_LAST_ONLINE_CHECK = "last_online_licence_check"

private fun installationId(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val existing = prefs.getString("installation_id", null)
    if (!existing.isNullOrBlank()) return existing
    val created = UUID.randomUUID().toString()
    prefs.edit().putString("installation_id", created).apply()
    return created
}

private fun sha256(value: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

@Composable
private fun NeonPanel(
    borderColor: androidx.compose.ui.graphics.Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = androidx.compose.ui.graphics.Color(0xFF101A35),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.72f)),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(17.dp),
            content = content
        )
    }
}

@Composable
private fun PlanPurchaseOption(
    title: String,
    price: String,
    description: String,
    borderColor: androidx.compose.ui.graphics.Color,
    onBuy: () -> Unit
) {
    NeonPanel(borderColor = borderColor) {
        Text(
            title,
            color = borderColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
        )
        Text(
            price,
            color = androidx.compose.ui.graphics.Color(0xFFF1F6FF),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        )
        Text(
            description,
            color = androidx.compose.ui.graphics.Color(0xFFA9C8EC),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onBuy,
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = borderColor.copy(alpha = 0.88f),
                contentColor = androidx.compose.ui.graphics.Color(0xFF07101F)
            ),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
        ) {
            Text("Choose $title plan · WhatsApp", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
    Spacer(Modifier.height(10.dp))
}

private fun openCoolTechWhatsApp(context: Context, message: String) {
    val url = "https://wa.me/923433676056?text=" + Uri.encode(message)
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}
