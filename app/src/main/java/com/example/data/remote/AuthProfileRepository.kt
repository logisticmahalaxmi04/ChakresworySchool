package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppUser
import com.example.data.model.AuthorizedAccount
import com.example.data.model.SchoolSettings
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

sealed interface AccountSessionState {
    data object Loading : AccountSessionState
    data object NeedsFirstAdminSetup : AccountSessionState
    data class PendingAuthorization(val email: String, val displayName: String) : AccountSessionState
    data class Authorized(val user: AppUser, val settings: SchoolSettings) : AccountSessionState
    data class Error(val message: String) : AccountSessionState
}

class AuthProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeSchoolSettings(): Flow<SchoolSettings?> =
        db.collection("schoolSettings").document("main")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(SchoolSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }

    fun observeUserProfile(uid: String): Flow<AppUser?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AppUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }

    suspend fun resolveAccountBootstrap(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val email = user.email?.trim()?.lowercase().orEmpty()
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@").ifBlank { "User" }

        return try {
            val userDoc = db.collection("users").document(uid).get().await()
            if (userDoc.exists()) {
                return Result.success(Unit)
            }

            // Check if authorized account invite exists for this verified email
            if (email.isNotBlank()) {
                val invites = db.collection("authorizedAccounts")
                    .whereEqualTo("email", email)
                    .get()
                    .await()
                    .toObjects(AuthorizedAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val validInvite = invites.firstOrNull { it.status != "ARCHIVED" }
                if (validInvite != null) {
                    val userPayload = mapOf(
                        "userId" to uid,
                        "email" to email,
                        "displayName" to validInvite.displayName.ifBlank { displayName },
                        "role" to validInvite.role,
                        "loginId" to validInvite.loginId,
                        "preferredLanguage" to "ne",
                        "inviteId" to validInvite.id,
                        "linkedStudentIds" to validInvite.linkedStudentIds,
                        "assignedClassIds" to validInvite.assignedClassIds,
                        "assignedSubjects" to validInvite.assignedSubjects,
                        "studentDocId" to validInvite.studentDocId,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("users").document(uid).set(userPayload).await()
                    if (validInvite.status == "PENDING") {
                        db.collection("authorizedAccounts").document(validInvite.id)
                            .update(
                                mapOf(
                                    "status" to "ACTIVE",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                    // If parent or student, sync UID onto linked student documents if admin already added this UID or email
                    return Result.success(Unit)
                }
            }

            // Bootstrapped admin email check
            if (email == "logisticmahalaxmi04@gmail.com" && user.isEmailVerified) {
                val adminPayload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("admins").document(uid).set(adminPayload).await()
                val userPayload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to UserRole.ADMIN.name,
                    "loginId" to "ADMIN-001",
                    "preferredLanguage" to "ne",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid).set(userPayload).await()
                val settingsSnap = db.collection("schoolSettings").document("main").get().await()
                if (!settingsSnap.exists()) {
                    db.collection("schoolSettings").document("main")
                        .set(SchoolSettings().toWriteMap(uid, isCreate = true))
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun completeFirstAdminSetup(
        schoolNameNe: String,
        schoolNameEn: String,
        address: String,
        phone: String,
        email: String,
        establishedYear: String,
        academicYear: String
    ): Result<Unit> {
        val currentUser = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val userEmail = currentUser.email?.trim()?.lowercase().orEmpty()
        val displayName = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "School Admin"

        return try {
            val adminPayload = mapOf(
                "userId" to uid,
                "email" to userEmail,
                "displayName" to displayName,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(uid).set(adminPayload).await()

            val userPayload = mapOf(
                "userId" to uid,
                "email" to userEmail,
                "displayName" to displayName,
                "role" to UserRole.ADMIN.name,
                "loginId" to "ADMIN-001",
                "preferredLanguage" to "ne",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(userPayload).await()

            val settings = SchoolSettings(
                schoolNameNe = schoolNameNe.ifBlank { "श्री चक्रेश्वरी माध्यमिक विद्यालय" },
                schoolNameEn = schoolNameEn.ifBlank { "Shree Chakreswory Secondary School" },
                address = address,
                phone = phone,
                email = email,
                establishedYear = establishedYear,
                currentAcademicYear = academicYear.ifBlank { "2083 BS" }
            )
            db.collection("schoolSettings").document("main")
                .set(settings.toWriteMap(uid, isCreate = true))
                .await()

            db.collection("academicYears").document("year_active")
                .set(
                    mapOf(
                        "name" to settings.currentAcademicYear,
                        "startDate" to "2083-01-01",
                        "endDate" to "2083-12-30",
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            writeAuditLog(
                actorUid = uid,
                actorName = displayName,
                actorRole = UserRole.ADMIN.name,
                action = "INITIAL_SCHOOL_SETUP",
                targetCollection = "schoolSettings",
                targetId = "main",
                summary = "Initialized school platform for ${settings.schoolNameEn}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "schoolSettings/main")
            Result.failure(e)
        }
    }

    suspend fun updateSchoolSettings(settings: SchoolSettings): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("schoolSettings").document("main")
                .update(settings.toWriteMap(uid, isCreate = false))
                .await()
            writeAuditLog(
                actorUid = uid,
                actorName = auth.currentUser?.displayName ?: "Admin",
                actorRole = UserRole.ADMIN.name,
                action = "UPDATE_SCHOOL_SETTINGS",
                targetCollection = "schoolSettings",
                targetId = "main",
                summary = "Updated school profile & grading settings"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "schoolSettings/main")
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(languageCode: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredLanguage" to languageCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun writeAuditLog(
        actorUid: String,
        actorName: String,
        actorRole: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        try {
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to actorName.take(120),
                    "actorRole" to actorRole,
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(80),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "auditLogs")
        }
    }
}
