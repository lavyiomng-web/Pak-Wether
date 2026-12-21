package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.model.PakistanCity
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindUnit
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

class CloudSyncRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun sanitizeDocId(rawId: String): String {
        val trimmed = rawId.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= 128 && VALID_DOC_ID_REGEX.matches(trimmed)) {
            "Invalid document identifier: $rawId"
        }
        return trimmed
    }

    fun observeUserPreferences(userId: String): Flow<CloudUserPreferences?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CloudUserPreferences::class.java,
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
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePinnedCities(userId: String): Flow<List<CloudPinnedCity>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/pinnedCities"
        emitAll(
            db.collection("users").document(userId).collection("pinnedCities")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudPinnedCity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserPreferences(
        selectedCityId: String,
        tempUnit: TemperatureUnit,
        windUnit: WindUnit
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeCityId = sanitizeDocId(selectedCityId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val displayName = auth.currentUser?.displayName?.take(80)?.takeIf { it.isNotBlank() }
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "selectedCityId" to safeCityId,
                    "temperatureUnit" to tempUnit.name,
                    "windUnit" to windUnit.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        selectedCityId: String? = null,
        temperatureUnit: TemperatureUnit? = null,
        windUnit: WindUnit? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val displayName = auth.currentUser?.displayName?.take(80)?.takeIf { it.isNotBlank() }
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "selectedCityId" to sanitizeDocId(selectedCityId ?: "islamabad"),
                    "temperatureUnit" to (temperatureUnit ?: TemperatureUnit.CELSIUS).name,
                    "windUnit" to (windUnit ?: WindUnit.KMH).name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                selectedCityId?.let { updates["selectedCityId"] = sanitizeDocId(it) }
                temperatureUnit?.let { updates["temperatureUnit"] = it.name }
                windUnit?.let { updates["windUnit"] = it.name }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pinCity(city: PakistanCity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pinnedCities/${city.id}"
        return try {
            val uid = requireUserId()
            val safeCityId = sanitizeDocId(city.id)
            require(city.name.isNotBlank() && city.name.length <= 80) { "Invalid city name" }
            require(city.province.isNotBlank() && city.province.length <= 60) { "Invalid province" }
            require(city.latitude in -90.0..90.0 && city.longitude in -180.0..180.0) { "Invalid coordinates" }

            val docRef = db.collection("users").document(uid)
                .collection("pinnedCities").document(safeCityId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "cityName" to city.name.take(80),
                    "urduName" to city.urduName.take(80).takeIf { it.isNotBlank() },
                    "province" to city.province.take(60),
                    "latitude" to city.latitude,
                    "longitude" to city.longitude,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any?>(
                    "cityName" to city.name.take(80),
                    "urduName" to city.urduName.take(80).takeIf { it.isNotBlank() },
                    "province" to city.province.take(60),
                    "latitude" to city.latitude,
                    "longitude" to city.longitude,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unpinCity(cityId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pinnedCities/$cityId"
        return try {
            val uid = requireUserId()
            val safeCityId = sanitizeDocId(cityId)
            val docRef = db.collection("users").document(uid)
                .collection("pinnedCities").document(safeCityId)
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
