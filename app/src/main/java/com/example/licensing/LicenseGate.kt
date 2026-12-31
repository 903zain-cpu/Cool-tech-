package com.example.licensing

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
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
 * The first activation requires a live Firebase connection. Once activated, a local
 * activation record lets the app open offline. Firebase status and subscription expiry
 * are enforced on the next successful online check. Consequently, expiry and revocation
 * cannot be enforced while the device remains offline.
 *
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
        val locallyActivated = !savedId.isNullOrBlank()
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

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text("Cool Tech", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            Text("Welcome! Choose a plan to get started.", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))

            Text("Choose your plan", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            PlanPurchaseOption(
                title = "Monthly",
                price = "Rs. 500",
                description = "30 days from first activation",
                onBuy = { openCoolTechWhatsApp(context, "Hello Cool Tech, I want to buy the Monthly plan (Rs. 500). Please guide me with payment and activation.") }
            )
            PlanPurchaseOption(
                title = "Yearly",
                price = "Rs. 2,500",
                description = "365 days from first activation",
                onBuy = { openCoolTechWhatsApp(context, "Hello Cool Tech, I want to buy the Yearly plan (Rs. 2,500). Please guide me with payment and activation.") }
            )
            PlanPurchaseOption(
                title = "Lifetime",
                price = "Rs. 6,000",
                description = "One-time payment; no expiry",
                onBuy = { openCoolTechWhatsApp(context, "Hello Cool Tech, I want to buy the Lifetime plan (Rs. 6,000). Please guide me with payment and activation.") }
            )

            Spacer(Modifier.height(12.dp))
            Text("Payment methods", style = MaterialTheme.typography.titleMedium)
            Text("Easypaisa: 03433676056", style = MaterialTheme.typography.bodyLarge)
            Text("JazzCash: 03072644658", style = MaterialTheme.typography.bodyLarge)
            Text("WhatsApp: 03433676056", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "After choosing a plan, message us on WhatsApp. Pay using Easypaisa or JazzCash, then send your payment confirmation. Your licence code will be issued after we confirm the payment in our account.",
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { openCoolTechWhatsApp(context, "Hello Cool Tech, I would like information about the app and subscription plans.") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Contact Cool Tech on WhatsApp") }

            Spacer(Modifier.height(20.dp))
            Text("Already purchased? Activate your licence", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            if (checking || busy) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Checking licence…")
            } else {
                OutlinedTextField(
                    value = licenseCode,
                    onValueChange = { licenseCode = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' }.take(32) },
                    label = { Text("Activation code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    enabled = configured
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
                                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                    .edit()
                                    .putString(KEY_LICENSE_ID, id)
                                    .putBoolean(KEY_LOCAL_ACTIVE, true)
                                    .putLong(KEY_LAST_ONLINE_CHECK, System.currentTimeMillis())
                                    .apply()
                                hasLocalActivation = true
                                busy = false
                                activated = true
                                checking = false
                            }.addOnFailureListener { error ->
                                busy = false
                                checking = false
                                message = error.localizedMessage ?: "Activation failed. Check your internet connection and try again."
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
                    enabled = configured && !busy && licenseCode.isNotBlank()
                ) { Text("Activate Cool Tech") }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "Your subscription starts on first activation. After activation, the app works offline. Expiry and revocation are checked when internet is available again. One code works on one app installation.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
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
private fun PlanPurchaseOption(
    title: String,
    price: String,
    description: String,
    onBuy: () -> Unit
) {
    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(price, style = MaterialTheme.typography.headlineSmall)
            Text(description, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) {
                Text("Buy this plan on WhatsApp")
            }
        }
    }
}

private fun openCoolTechWhatsApp(context: Context, message: String) {
    val url = "https://wa.me/923433676056?text=" + Uri.encode(message)
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}
