package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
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

class SpiderRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync Spider AI.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun prefsDoc(uid: String) = userDoc(uid).collection("settings").document("preferences")
    private fun messagesCol(uid: String) = userDoc(uid).collection("messages")

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(uid: String): Flow<UserSettings> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/settings/preferences"
        emitAll(
            prefsDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) UserSettings()
                    else snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserSettings()
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(uid: String): Flow<List<ChatMessage>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/messages"
        emitAll(
            messagesCol(uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(
        displayName: String,
        assistantName: String,
        onboardingComplete: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeDisplay = displayName.trim().take(80)
            val safeAssistant = assistantName.trim().ifBlank { "Spider AI" }.take(50)
            val docRef = userDoc(uid)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "displayName" to safeDisplay,
                        "assistantName" to safeAssistant,
                        "onboardingComplete" to onboardingComplete,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeDisplay,
                        "assistantName" to safeAssistant,
                        "onboardingComplete" to onboardingComplete,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(settings: UserSettings): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/settings/preferences"
        return try {
            val payload = mapOf(
                "themeMode" to settings.themeMode.uppercase().takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") }.orEmpty().ifBlank { "DARK" },
                "accentId" to settings.accentId.takeIf { it in setOf("emerald", "teal", "cyan", "violet", "amber", "rose") }.orEmpty().ifBlank { "emerald" },
                "fontScale" to settings.fontScale.coerceIn(0.85, 1.25),
                "animationLevel" to settings.animationLevel.uppercase().takeIf { it in setOf("OFF", "LOW", "FULL") }.orEmpty().ifBlank { "FULL" },
                "hapticsEnabled" to settings.hapticsEnabled,
                "soundEnabled" to settings.soundEnabled,
                "voiceProvider" to settings.voiceProvider.uppercase().takeIf { it in setOf("GEMINI", "ELEVENLABS", "GROK") }.orEmpty().ifBlank { "GEMINI" },
                "voiceGender" to settings.voiceGender.uppercase().takeIf { it in setOf("MALE", "FEMALE") }.orEmpty().ifBlank { "MALE" },
                "selectedVoiceId" to settings.selectedVoiceId.ifBlank { "Charon" }.take(100),
                "elevenLabsVoiceId" to settings.elevenLabsVoiceId.take(100),
                "elevenLabsModelId" to settings.elevenLabsModelId.take(100),
                "grokVoiceName" to settings.grokVoiceName.take(60),
                "hudPreset" to settings.hudPreset.ifBlank { "spider_core" }.take(40),
                "hudBgHex" to settings.hudBgHex.ifBlank { "#060e0c" },
                "hudGlowHex" to settings.hudGlowHex.ifBlank { "#2dd4bf" },
                "hudGlow2Hex" to settings.hudGlow2Hex.ifBlank { "#8b5cf6" },
                "hudRingHex" to settings.hudRingHex.ifBlank { "#c8d2d7" },
                "hudVoiceHex" to settings.hudVoiceHex.ifBlank { "#34d399" },
                "hudParticlesHex" to settings.hudParticlesHex.ifBlank { "#5eead4" },
                "hudTextHex" to settings.hudTextHex.ifBlank { "#fbbf24" },
                "hudSizeDp" to settings.hudSizeDp.coerceIn(24.0, 120.0),
                "hudOpacity" to settings.hudOpacity.coerceIn(0.2, 1.0),
                "hudGlowIntensity" to settings.hudGlowIntensity.coerceIn(0.1, 1.0),
                "hudSpeed" to settings.hudSpeed.coerceIn(0.2, 2.5),
                "hudShowStatusRing" to settings.hudShowStatusRing,
                "hudShowBorder" to settings.hudShowBorder,
                "hudShowOrbitalRings" to settings.hudShowOrbitalRings,
                "hudRingCount" to settings.hudRingCount.coerceIn(1L, 3L),
                "hudRingThickness" to settings.hudRingThickness.coerceIn(0.5, 4.0),
                "hudParticleDensity" to settings.hudParticleDensity.coerceIn(1L, 10L),
                "hudParticleBrightness" to settings.hudParticleBrightness.coerceIn(0.2, 1.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            prefsDoc(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        role: MessageRole,
        content: String,
        provenance: MessageProvenance,
        codeMode: Boolean = false,
        draftMode: Boolean = false,
        errorCode: String? = null
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/messages"
        return try {
            val uid = requireUserId()
            val safeContent = content.trim().ifBlank { " " }.take(24000)
            val docRef = messagesCol(uid).document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "role" to role.name,
                "content" to safeContent,
                "provenance" to provenance.name,
                "codeMode" to codeMode,
                "draftMode" to draftMode,
                "hiddenFlag" to false,
                "errorCode" to errorCode?.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setMessageHidden(messageId: String, hidden: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/messages/$messageId"
        return try {
            require(messageId.isNotBlank())
            messagesCol(uid).document(messageId).update(
                mapOf(
                    "hiddenFlag" to hidden,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/messages/$messageId"
        return try {
            require(messageId.isNotBlank())
            messagesCol(uid).document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
