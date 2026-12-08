package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AcademicYear
import com.example.data.model.AppUser
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuthorizedAccount
import com.example.data.model.Homework
import com.example.data.model.SchoolClass
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.data.model.TimetableEntry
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AcademicRepository(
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

    private fun <T> combineClassFlows(
        classIds: List<String>,
        observeForClass: (String) -> Flow<List<T>>
    ): Flow<List<T>> {
        if (classIds.isEmpty()) return flowOf(emptyList())
        val flows = classIds.distinct().map { observeForClass(it) }
        return combine(flows) { arrays -> arrays.flatMap { it } }
    }

    fun observeAcademicYears(): Flow<List<AcademicYear>> =
        db.collection("academicYears").snapshots().map { snap ->
            snap.toObjects(AcademicYear::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.active }
        }

    fun observeClasses(): Flow<List<SchoolClass>> =
        db.collection("classes").snapshots().map { snap ->
            snap.toObjects(SchoolClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<SchoolClass> { it.gradeLevel }.thenBy { it.section })
        }

    fun observeSubjects(): Flow<List<Subject>> =
        db.collection("subjects").snapshots().map { snap ->
            snap.toObjects(Subject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<Subject> { it.gradeLevel }.thenBy { it.nameEn })
        }

    fun observeStaff(user: AppUser): Flow<List<StaffMember>> {
        val role = user.resolvedRole()
        if (role != UserRole.ADMIN && role != UserRole.TEACHER) return flowOf(emptyList())
        return db.collection("staff").snapshots().map { snap ->
            snap.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.fullName }
        }
    }

    fun observeAuthorizedAccounts(user: AppUser): Flow<List<AuthorizedAccount>> {
        if (user.resolvedRole() != UserRole.ADMIN) return flowOf(emptyList())
        return db.collection("authorizedAccounts").snapshots().map { snap ->
            snap.toObjects(AuthorizedAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.displayName }
        }
    }

    fun observeAllUsers(user: AppUser): Flow<List<AppUser>> {
        if (user.resolvedRole() != UserRole.ADMIN) return flowOf(emptyList())
        return db.collection("users").snapshots().map { snap ->
            snap.toObjects(AppUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.displayName }
        }
    }

    fun observeStudents(user: AppUser): Flow<List<Student>> {
        val uid = user.userId
        if (uid.isBlank()) return flowOf(emptyList())
        return when (user.resolvedRole()) {
            UserRole.ADMIN -> db.collection("students").snapshots().map { snap ->
                snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<Student> { it.gradeLevel }.thenBy { it.rollNumber.toIntOrNull() ?: 999 })
            }
            UserRole.TEACHER -> combineClassFlows(user.assignedClassIds) { classId ->
                db.collection("students").whereEqualTo("classId", classId).snapshots().map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }.map { list -> list.distinctBy { it.id }.sortedBy { it.rollNumber.toIntOrNull() ?: 999 } }
            UserRole.PARENT -> db.collection("students")
                .whereArrayContains("parentUids", uid)
                .snapshots().map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            UserRole.STUDENT -> db.collection("students")
                .whereEqualTo("userUid", uid)
                .snapshots().map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }
    }

    fun observeAttendance(user: AppUser): Flow<List<AttendanceRecord>> {
        val uid = user.userId
        if (uid.isBlank()) return flowOf(emptyList())
        return when (user.resolvedRole()) {
            UserRole.ADMIN -> db.collection("attendance").snapshots().map { snap ->
                snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateKey }
            }
            UserRole.TEACHER -> combineClassFlows(user.assignedClassIds) { classId ->
                db.collection("attendance").whereEqualTo("classId", classId).snapshots().map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }.map { list -> list.distinctBy { it.id }.sortedByDescending { it.dateKey } }
            UserRole.PARENT -> db.collection("attendance")
                .whereArrayContains("parentUids", uid)
                .snapshots().map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
            UserRole.STUDENT -> db.collection("attendance")
                .whereEqualTo("studentUid", uid)
                .snapshots().map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
        }
    }

    fun observeHomework(): Flow<List<Homework>> =
        db.collection("homework").snapshots().map { snap ->
            snap.toObjects(Homework::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeTimetable(): Flow<List<TimetableEntry>> =
        db.collection("timetable").snapshots().map { snap ->
            snap.toObjects(TimetableEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<TimetableEntry> { it.dayOfWeek }.thenBy { it.periodNumber })
        }

    suspend fun saveAcademicYear(name: String, startDate: String, endDate: String, active: Boolean): Result<Unit> {
        val docRef = db.collection("academicYears").document()
        return try {
            requireUserId()
            require(name.trim().isNotEmpty()) { "Academic year name required" }
            docRef.set(
                mapOf(
                    "name" to name.trim().take(40),
                    "startDate" to startDate.trim().take(30),
                    "endDate" to endDate.trim().take(30),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveClass(
        existingId: String?,
        nameNe: String,
        nameEn: String,
        gradeLevel: Long,
        section: String,
        classTeacherUid: String,
        classTeacherName: String,
        academicYear: String
    ): Result<Unit> {
        val isCreate = existingId.isNullOrBlank()
        val docRef = if (existingId.isNullOrBlank()) db.collection("classes").document()
        else db.collection("classes").document(existingId)
        return try {
            requireUserId()
            require(nameNe.isNotBlank() && nameEn.isNotBlank()) { "Class names required" }
            val payload = mutableMapOf<String, Any>(
                "nameNe" to nameNe.trim().take(80),
                "nameEn" to nameEn.trim().take(80),
                "gradeLevel" to gradeLevel.coerceIn(0L, 10L),
                "section" to section.trim().ifBlank { "A" }.take(20),
                "classTeacherUid" to classTeacherUid.trim().take(128),
                "classTeacherName" to classTeacherName.trim().take(120),
                "academicYear" to academicYear.trim().ifBlank { "2083 BS" }.take(40),
                "demo" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSubject(
        nameNe: String,
        nameEn: String,
        code: String,
        classId: String,
        gradeLevel: Long,
        teacherUid: String,
        teacherName: String,
        fullMarks: Long,
        passMarks: Long,
        descriptiveOnly: Boolean
    ): Result<Unit> {
        val docRef = db.collection("subjects").document()
        return try {
            requireUserId()
            require(nameEn.isNotBlank() && classId.isNotBlank()) { "Subject name and class required" }
            docRef.set(
                mapOf(
                    "nameNe" to nameNe.ifBlank { nameEn }.trim().take(100),
                    "nameEn" to nameEn.trim().take(100),
                    "code" to code.trim().take(30),
                    "classId" to classId,
                    "gradeLevel" to gradeLevel.coerceIn(0L, 10L),
                    "teacherUid" to teacherUid.trim().take(128),
                    "teacherName" to teacherName.trim().take(120),
                    "fullMarks" to fullMarks.coerceIn(1L, 200L),
                    "passMarks" to passMarks.coerceIn(0L, fullMarks.coerceIn(1L, 200L)),
                    "descriptiveOnly" to descriptiveOnly,
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveStaff(fullName: String, designation: String, department: String, phone: String): Result<Unit> {
        val docRef = db.collection("staff").document()
        return try {
            requireUserId()
            require(fullName.isNotBlank() && designation.isNotBlank()) { "Name and designation required" }
            docRef.set(
                mapOf(
                    "fullName" to fullName.trim().take(120),
                    "designation" to designation.trim().take(100),
                    "department" to department.ifBlank { "Administration" }.trim().take(100),
                    "phone" to phone.trim().take(40),
                    "active" to true,
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveStudent(
        existingId: String?,
        userUid: String,
        rollNumber: String,
        admissionNo: String,
        fullNameNe: String,
        fullNameEn: String,
        schoolClass: SchoolClass,
        guardianName: String,
        guardianPhone: String,
        parentUids: List<String>,
        scholarshipName: String,
        scholarshipAmount: Long,
        status: String = "ACTIVE"
    ): Result<Unit> {
        val isCreate = existingId.isNullOrBlank()
        val docRef = if (existingId.isNullOrBlank()) db.collection("students").document()
        else db.collection("students").document(existingId)
        return try {
            requireUserId()
            require(fullNameEn.isNotBlank() && rollNumber.isNotBlank() && admissionNo.isNotBlank()) {
                "Student name, roll number, and admission number required"
            }
            val payload = mutableMapOf<String, Any>(
                "userUid" to userUid.trim().take(128),
                "rollNumber" to rollNumber.trim().take(30),
                "admissionNo" to admissionNo.trim().take(40),
                "fullNameNe" to fullNameNe.ifBlank { fullNameEn }.trim().take(120),
                "fullNameEn" to fullNameEn.trim().take(120),
                "classId" to schoolClass.id,
                "className" to "${schoolClass.nameEn} (${schoolClass.section})",
                "gradeLevel" to schoolClass.gradeLevel,
                "section" to schoolClass.section,
                "guardianName" to guardianName.trim().take(120),
                "guardianPhone" to guardianPhone.trim().take(40),
                "parentUids" to parentUids.distinct().take(5),
                "scholarshipName" to scholarshipName.trim().take(120),
                "scholarshipAmount" to scholarshipAmount.coerceIn(0L, 1000000L),
                "status" to if (status == "ARCHIVED") "ARCHIVED" else "ACTIVE",
                "demo" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun archiveStudent(studentId: String): Result<Unit> {
        val docRef = db.collection("students").document(studentId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "status" to "ARCHIVED",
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

    suspend fun linkParentToStudent(student: Student, parentUser: AppUser): Result<Unit> {
        val stuRef = db.collection("students").document(student.id)
        val userRef = db.collection("users").document(parentUser.userId)
        return try {
            requireUserId()
            val updatedParents = (student.parentUids + parentUser.userId).distinct().take(5)
            val updatedChildren = (parentUser.linkedStudentIds + student.id).distinct().take(10)
            stuRef.update(
                mapOf(
                    "parentUids" to updatedParents,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userRef.update(
                mapOf(
                    "linkedStudentIds" to updatedChildren,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, stuRef.path)
            Result.failure(e)
        }
    }

    suspend fun createAuthorizedAccount(
        email: String,
        displayName: String,
        role: UserRole,
        loginId: String,
        assignedClassIds: List<String>,
        assignedSubjects: List<String>,
        linkedStudentIds: List<String>,
        studentDocId: String
    ): Result<Unit> {
        val docRef = db.collection("authorizedAccounts").document()
        return try {
            val adminUid = requireUserId()
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.contains("@") && displayName.isNotBlank() && loginId.isNotBlank()) {
                "Valid email, name, and Login ID required"
            }
            docRef.set(
                mapOf(
                    "email" to cleanEmail.take(150),
                    "role" to role.name,
                    "displayName" to displayName.trim().take(120),
                    "loginId" to loginId.trim().take(60),
                    "linkedStudentIds" to linkedStudentIds.take(10),
                    "assignedClassIds" to assignedClassIds.take(20),
                    "assignedSubjects" to assignedSubjects.take(20),
                    "studentDocId" to studentDocId.trim().take(128),
                    "status" to "PENDING",
                    "createdByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserAssignments(
        targetUid: String,
        role: UserRole,
        assignedClassIds: List<String>,
        assignedSubjects: List<String>,
        active: Boolean
    ): Result<Unit> {
        val docRef = db.collection("users").document(targetUid)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "role" to role.name,
                    "assignedClassIds" to assignedClassIds.take(20),
                    "assignedSubjects" to assignedSubjects.take(20),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (role == UserRole.ADMIN) {
                val adminRef = db.collection("admins").document(targetUid)
                if (!adminRef.get().await().exists()) {
                    val targetSnap = docRef.get().await()
                    val email = targetSnap.getString("email") ?: ""
                    val displayName = targetSnap.getString("displayName") ?: "Admin"
                    adminRef.set(
                        mapOf(
                            "userId" to targetUid,
                            "email" to email,
                            "displayName" to displayName,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitAttendanceBatch(
        schoolClass: SchoolClass,
        dateKey: String,
        entries: List<Pair<Student, AttendanceStatus>>,
        markedByName: String,
        actorRole: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanDate = dateKey.trim().take(20)
            require(cleanDate.length >= 8) { "Valid date required" }

            for ((student, status) in entries) {
                val docId = "${schoolClass.id}_${cleanDate}_${student.id}"
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .take(128)
                val docRef = db.collection("attendance").document(docId)
                val existingSnap = docRef.get().await()
                if (existingSnap.exists()) {
                    docRef.update(
                        mapOf(
                            "status" to status.name,
                            "markedByUid" to uid,
                            "markedByName" to markedByName.take(120),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "classId" to schoolClass.id,
                            "className" to "${schoolClass.nameEn} (${schoolClass.section})",
                            "dateKey" to cleanDate,
                            "studentId" to student.id,
                            "studentName" to student.fullNameEn,
                            "rollNumber" to student.rollNumber,
                            "status" to status.name,
                            "remarks" to "",
                            "parentUids" to student.parentUids.take(5),
                            "studentUid" to student.userUid,
                            "markedByUid" to uid,
                            "markedByName" to markedByName.take(120),
                            "demo" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Attendance confirmation notification
            db.collection("notifications").document().set(
                mapOf(
                    "title" to "Attendance Confirmed / हाजिरी प्रमाणित",
                    "message" to "${schoolClass.nameEn} (${schoolClass.section}) attendance for $cleanDate confirmed by $markedByName.",
                    "category" to "ATTENDANCE",
                    "targetRole" to "PARENT",
                    "targetUid" to "",
                    "readByUids" to emptyList<String>(),
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Audit record
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorName" to markedByName.take(120),
                    "actorRole" to if (actorRole == "ADMIN") "ADMIN" else "TEACHER",
                    "action" to "ATTENDANCE_CONFIRMED",
                    "targetCollection" to "attendance",
                    "targetId" to "${schoolClass.id}_$cleanDate",
                    "summary" to "Confirmed attendance for ${schoolClass.nameEn} (${schoolClass.section}) on $cleanDate (${entries.size} students)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "attendance/${schoolClass.id}_$dateKey")
            Result.failure(e)
        }
    }

    suspend fun saveHomework(
        schoolClass: SchoolClass,
        subjectName: String,
        title: String,
        description: String,
        dueDate: String,
        teacherName: String
    ): Result<Unit> {
        val docRef = db.collection("homework").document()
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && description.isNotBlank()) { "Homework title and details required" }
            docRef.set(
                mapOf(
                    "classId" to schoolClass.id,
                    "className" to "${schoolClass.nameEn} (${schoolClass.section})",
                    "subjectName" to subjectName.trim().take(100),
                    "title" to title.trim().take(150),
                    "description" to description.trim().take(1500),
                    "dueDate" to dueDate.trim().take(40),
                    "teacherUid" to uid,
                    "teacherName" to teacherName.trim().take(120),
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("notifications").document().set(
                mapOf(
                    "title" to "New Homework / नयाँ गृहकार्य: $subjectName",
                    "message" to "$title (${schoolClass.nameEn} - Due: $dueDate)",
                    "category" to "HOMEWORK",
                    "targetRole" to "STUDENT",
                    "targetUid" to "",
                    "readByUids" to emptyList<String>(),
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveTimetableEntry(
        schoolClass: SchoolClass,
        dayOfWeek: String,
        periodNumber: Long,
        timeRange: String,
        subjectName: String,
        teacherName: String
    ): Result<Unit> {
        val docRef = db.collection("timetable").document()
        return try {
            requireUserId()
            docRef.set(
                mapOf(
                    "classId" to schoolClass.id,
                    "className" to "${schoolClass.nameEn} (${schoolClass.section})",
                    "dayOfWeek" to dayOfWeek,
                    "periodNumber" to periodNumber.coerceIn(1L, 10L),
                    "timeRange" to timeRange.trim().take(50),
                    "subjectName" to subjectName.trim().take(100),
                    "teacherName" to teacherName.trim().take(120),
                    "teacherUid" to "",
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
