package com.example.licensing

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
import java.util.UUID

/**
 * Online one-installation licence gate.
 *
 * A Firebase project and the matching Firestore security rules must be configured before release.
 * The local installation ID is not a hardware fingerprint; it is an app-installation token.
 */
@Composable
fun LicenseGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var checking by remember { mutableStateOf(true) }
    var activated by remember { mutableStateOf(false) }
    var configured by remember { mutableStateOf(true) }
    var licenseCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun setError(error: Throwable?) {
        busy = false
        checking = false
        message = error?.localizedMessage ?: "The licence could not be verified. Please try again."
    }

    fun verifyExisting(userId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val documentId = prefs.getString(KEY_LICENSE_ID, null)
        if (documentId.isNullOrBlank()) {
            checking = false
            return
        }
        val deviceId = installationId(context)
        FirebaseFirestore.getInstance().collection("licenses").document(documentId)
            .get()
            .addOnSuccessListener { snapshot ->
                checking = false
                activated = snapshot.exists() &&
                    snapshot.getString("status") == "active" &&
                    snapshot.getString("activatedUid") == userId &&
                    snapshot.getString("deviceId") == deviceId
                if (!activated) {
                    message = "This licence is not active on this installation. Contact the Cool Tech owner."
                }
            }
            .addOnFailureListener { setError(it) }
    }

    LaunchedEffect(Unit) {
        val app = FirebaseApp.initializeApp(context)
        if (app == null) {
            configured = false
            checking = false
            message = "Cool Tech licensing is not configured yet. Please contact the app provider."
        } else {
            val auth = FirebaseAuth.getInstance()
            val current = auth.currentUser
            if (current != null) {
                verifyExisting(current.uid)
            } else {
                auth.signInAnonymously()
                    .addOnSuccessListener { result -> verifyExisting(result.user?.uid.orEmpty()) }
                    .addOnFailureListener { setError(it) }
            }
        }
    }

    if (activated) {
        content()
        return
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Cool Tech", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            Text("Activate your purchased licence", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(24.dp))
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
                        val auth = FirebaseAuth.getInstance()
                        val activate = { uid: String ->
                            val ref = FirebaseFirestore.getInstance().collection("licenses").document(sha256(code))
                            val deviceId = installationId(context)
                            FirebaseFirestore.getInstance().runTransaction { transaction ->
                                val snapshot = transaction.get(ref)
                                val status = snapshot.getString("status")
                                if (!snapshot.exists() || status != "available") {
                                    throw IllegalStateException("This code is invalid, already used, or revoked.")
                                }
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
                                    .edit().putString(KEY_LICENSE_ID, sha256(code)).apply()
                                busy = false
                                activated = true
                            }.addOnFailureListener { setError(it) }
                        }
                        val user = auth.currentUser
                        if (user != null) activate(user.uid)
                        else auth.signInAnonymously()
                            .addOnSuccessListener { result -> activate(result.user?.uid.orEmpty()) }
                            .addOnFailureListener { setError(it) }
                    },
                    enabled = configured && !busy && licenseCode.isNotBlank()
                ) {
                    Text("Activate Cool Tech")
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "One activation code can be used on one app installation. If you replace your phone, ask the Cool Tech owner to reset your licence.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private const val PREFS = "cool_tech_licensing"
private const val KEY_LICENSE_ID = "license_document_id"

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
