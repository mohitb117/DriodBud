package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BuddyMode
import com.example.model.BuddyReminder
import com.example.model.BuddySettings
import com.example.model.ReminderCategory
import com.example.model.WebhookEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val SETTINGS_DOC_ID = "desk_config"

class BuddyRepository(private val db: FirebaseFirestore) : BuddyDataSource {

    override val isPreviewMode: Boolean = false

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun observeReminders(): Flow<List<BuddyReminder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/reminders"
        emitAll(
            db.collection("users").document(uid).collection("reminders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BuddyReminder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeWebhooks(): Flow<List<WebhookEvent>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/webhooks"
        emitAll(
            db.collection("users").document(uid).collection("webhooks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WebhookEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeSettings(): Flow<BuddySettings?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/settings/$SETTINGS_DOC_ID"
        emitAll(
            db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BuddySettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureDefaultSettings(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "buddyName" to "Android Buddy",
                    "activeMode" to BuddyMode.CHILL.name,
                    "autoDetectMedia" to true,
                    "keepScreenAwake" to true,
                    "breakIntervalMinutes" to 45L,
                    "focusDurationMinutes" to 25L,
                    "webhookPort" to 8765L,
                    "webhookSecret" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateActiveMode(mode: BuddyMode): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "buddyName" to "Android Buddy",
                    "activeMode" to mode.name,
                    "autoDetectMedia" to true,
                    "keepScreenAwake" to true,
                    "breakIntervalMinutes" to 45L,
                    "focusDurationMinutes" to 25L,
                    "webhookPort" to 8765L,
                    "webhookSecret" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "activeMode" to mode.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveSettings(
        buddyName: String,
        activeMode: BuddyMode,
        autoDetectMedia: Boolean,
        keepScreenAwake: Boolean,
        breakIntervalMinutes: Long,
        focusDurationMinutes: Long,
        webhookPort: Long,
        webhookSecret: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val cleanName = buddyName.trim().ifBlank { "Android Buddy" }.take(30)
            val cleanBreak = breakIntervalMinutes.coerceIn(10L, 180L)
            val cleanFocus = focusDurationMinutes.coerceIn(5L, 120L)
            val cleanPort = webhookPort.coerceIn(1024L, 65535L)
            val cleanSecret = webhookSecret.trim().take(64)

            val ref = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "buddyName" to cleanName,
                        "activeMode" to activeMode.name,
                        "autoDetectMedia" to autoDetectMedia,
                        "keepScreenAwake" to keepScreenAwake,
                        "breakIntervalMinutes" to cleanBreak,
                        "focusDurationMinutes" to cleanFocus,
                        "webhookPort" to cleanPort,
                        "webhookSecret" to cleanSecret,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "buddyName" to cleanName,
                        "activeMode" to activeMode.name,
                        "autoDetectMedia" to autoDetectMedia,
                        "keepScreenAwake" to keepScreenAwake,
                        "breakIntervalMinutes" to cleanBreak,
                        "focusDurationMinutes" to cleanFocus,
                        "webhookPort" to cleanPort,
                        "webhookSecret" to cleanSecret,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addReminder(
        title: String,
        category: ReminderCategory,
        scheduledTimeText: String,
        intervalMinutes: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Reminder title cannot be empty" }
            val cleanTime = scheduledTimeText.trim().ifBlank { "Today" }.take(40)
            val cleanInterval = intervalMinutes.coerceIn(0L, 1440L)

            val docRef = db.collection("users").document(uid).collection("reminders").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "category" to category.name,
                    "scheduledTimeText" to cleanTime,
                    "completed" to false,
                    "intervalMinutes" to cleanInterval,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("reminders").document(reminderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("reminders").document(reminderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addWebhookEvent(
        source: String,
        message: String,
        mode: BuddyMode
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/webhooks"
        return try {
            val uid = requireUserId()
            val cleanSource = source.trim().ifBlank { "Webhook" }.take(60)
            val cleanMessage = message.trim().take(400)
            require(cleanMessage.isNotEmpty()) { "Webhook message cannot be empty" }

            val docRef = db.collection("users").document(uid).collection("webhooks").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "source" to cleanSource,
                    "message" to cleanMessage,
                    "mode" to mode.name,
                    "acknowledged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun acknowledgeWebhook(webhookId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/webhooks/$webhookId"
        return try {
            val uid = requireUserId()
            require(webhookId.isNotBlank()) { "Webhook ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("webhooks").document(webhookId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "acknowledged" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWebhook(webhookId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/webhooks/$webhookId"
        return try {
            val uid = requireUserId()
            require(webhookId.isNotBlank()) { "Webhook ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("webhooks").document(webhookId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
