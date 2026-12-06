package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ActionStatus
import com.example.data.model.AgeRatingPreference
import com.example.data.model.AiChatRecord
import com.example.data.model.LibraryEntry
import com.example.data.model.NotificationCategory
import com.example.data.model.PacingPreference
import com.example.data.model.RealismPreference
import com.example.data.model.SmartNotification
import com.example.data.model.TwistPreference
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class VeyraFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapılmalıdır.")
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid) { "Kullanıcı kimliği uyuşmuyor." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.GET, docRef.path)
                    }
                    throw root
                }
        )
    }

    suspend fun ensureProfileInitialized(
        uid: String,
        displayName: String,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Yetkisiz profil erişimi." }
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val initial = UserProfile(
                    userId = uid,
                    displayName = displayName.ifBlank { "VEYRA İzleyicisi" },
                    email = email,
                    photoUrl = photoUrl,
                    onboardingCompleted = false
                )
                docRef.set(initial.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(
        uid: String,
        movieGenres: List<String>,
        seriesGenres: List<String>,
        twistPreference: TwistPreference,
        realismPreference: RealismPreference,
        pacingPreference: PacingPreference,
        favoriteActors: List<String>,
        favoriteDirectors: List<String>,
        ageRatingPreference: AgeRatingPreference,
        selectedPlatforms: List<String>,
        onboardingCompleted: Boolean = true
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Yetkisiz güncelleme." }
            docRef.update(
                mapOf(
                    "movieGenres" to movieGenres.distinct().take(20),
                    "seriesGenres" to seriesGenres.distinct().take(20),
                    "twistPreference" to twistPreference.name,
                    "realismPreference" to realismPreference.name,
                    "pacingPreference" to pacingPreference.name,
                    "favoriteActors" to favoriteActors.distinct().take(30),
                    "favoriteDirectors" to favoriteDirectors.distinct().take(30),
                    "ageRatingPreference" to ageRatingPreference.name,
                    "selectedPlatforms" to selectedPlatforms.distinct().take(20),
                    "onboardingCompleted" to onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addRejectionReason(uid: String, reasonEntry: String): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val current = docRef.get().await().toObject(UserProfile::class.java)
            val updatedReasons = ((current?.rejectionReasons ?: emptyList()) + reasonEntry.take(120))
                .distinct()
                .takeLast(40)
            docRef.update(
                mapOf(
                    "rejectionReasons" to updatedReasons,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateSelectedPlatforms(uid: String, platforms: List<String>): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            docRef.update(
                mapOf(
                    "selectedPlatforms" to platforms.distinct().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationSettings(
        uid: String,
        enabled: Boolean,
        dailyPick: Boolean,
        newSeason: Boolean
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            docRef.update(
                mapOf(
                    "notificationsEnabled" to enabled,
                    "dailyPickNotifications" to dailyPick,
                    "newSeasonNotifications" to newSeason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeLibrary(uid: String): Flow<List<LibraryEntry>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val colRef = db.collection("users").document(uid).collection("library")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LibraryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, colRef.path)
                    }
                    throw root
                }
        )
    }

    suspend fun upsertLibraryEntry(uid: String, entry: LibraryEntry): Result<Unit> {
        val key = entry.resolvedKey
        val docRef = db.collection("users").document(uid).collection("library").document(key)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val scoped = entry.copy(userId = uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(scoped.toUpdateMap()).await()
            } else {
                docRef.set(scoped.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryEntry(uid: String, mediaKey: String): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("library").document(mediaKey)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeChatMessages(uid: String): Flow<List<AiChatRecord>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val colRef = db.collection("users").document(uid).collection("ai_chats")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AiChatRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, colRef.path)
                    }
                    throw root
                }
        )
    }

    suspend fun addChatMessage(uid: String, record: AiChatRecord): Result<String> {
        val colRef = db.collection("users").document(uid).collection("ai_chats")
        val docRef = colRef.document()
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val scoped = record.copy(userId = uid)
            docRef.set(scoped.toCreateMap()).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateChatActionStatus(
        uid: String,
        messageId: String,
        status: ActionStatus
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("ai_chats").document(messageId)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            docRef.update(
                mapOf(
                    "actionStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(uid: String): Result<Unit> {
        val colRef = db.collection("users").document(uid).collection("ai_chats")
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val snaps = colRef.get().await()
            val batch = db.batch()
            snaps.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colRef.path)
            Result.failure(e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<SmartNotification>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val colRef = db.collection("users").document(uid).collection("notifications")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SmartNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, colRef.path)
                    }
                    throw root
                }
        )
    }

    suspend fun createNotification(
        uid: String,
        title: String,
        body: String,
        category: NotificationCategory,
        mediaId: String? = null,
        mediaType: String? = null
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("notifications").document()
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val notification = SmartNotification(
                userId = uid,
                title = title,
                body = body,
                category = category.name,
                mediaId = mediaId,
                mediaType = mediaType,
                read = false
            )
            docRef.set(notification.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> {
        val docRef = db.collection("users").document(uid)
            .collection("notifications").document(notificationId)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
