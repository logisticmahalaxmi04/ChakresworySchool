package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.AuditLog
import com.example.data.model.CalendarEvent
import com.example.data.model.ExamResult
import com.example.data.model.Examination
import com.example.data.model.GradingRule
import com.example.data.model.LeaveRequest
import com.example.data.model.Notice
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.QuizQuestion
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudyMaterial
import com.example.data.model.Subject
import com.example.data.model.TeacherFeedback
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

class LearningAndExamRepository(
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
        return combine(classIds.distinct().map(observeForClass)) { arrays -> arrays.flatMap { it } }
    }

    fun observeStudyMaterials(): Flow<List<StudyMaterial>> =
        db.collection("studyMaterials").snapshots().map { snap ->
            snap.toObjects(StudyMaterial::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<StudyMaterial> { it.gradeLevel }.thenBy { it.subjectName })
        }

    fun observeQuizzes(): Flow<List<Quiz>> =
        db.collection("quizzes").snapshots().map { snap ->
            snap.toObjects(Quiz::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<Quiz> { it.gradeLevel }.thenBy { it.subjectName })
        }

    fun observeQuizAttempts(user: AppUser): Flow<List<QuizAttempt>> {
        val uid = user.userId
        if (uid.isBlank()) return flowOf(emptyList())
        val query = when (user.resolvedRole()) {
            UserRole.ADMIN, UserRole.TEACHER -> db.collection("quizAttempts")
            else -> db.collection("quizAttempts").whereEqualTo("studentUid", uid)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(QuizAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeExaminations(): Flow<List<Examination>> =
        db.collection("examinations").snapshots().map { snap ->
            snap.toObjects(Examination::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeResults(user: AppUser): Flow<List<ExamResult>> {
        val uid = user.userId
        if (uid.isBlank()) return flowOf(emptyList())
        return when (user.resolvedRole()) {
            UserRole.ADMIN -> db.collection("results").snapshots().map { snap ->
                snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            UserRole.TEACHER -> combineClassFlows(user.assignedClassIds) { classId ->
                db.collection("results").whereEqualTo("classId", classId).snapshots().map { snap ->
                    snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }.map { it.distinctBy { res -> res.id } }
            UserRole.PARENT -> db.collection("results")
                .whereEqualTo("published", true)
                .whereArrayContains("parentUids", uid)
                .snapshots().map { snap ->
                    snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            UserRole.STUDENT -> db.collection("results")
                .whereEqualTo("published", true)
                .whereEqualTo("studentUid", uid)
                .snapshots().map { snap ->
                    snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }
    }

    fun observeNotices(): Flow<List<Notice>> =
        db.collection("notices").snapshots().map { snap ->
            snap.toObjects(Notice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeCalendarEvents(): Flow<List<CalendarEvent>> =
        db.collection("calendarEvents").snapshots().map { snap ->
            snap.toObjects(CalendarEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.dateAd }
        }

    fun observeLeaveRequests(user: AppUser): Flow<List<LeaveRequest>> {
        val uid = user.userId
        if (uid.isBlank()) return flowOf(emptyList())
        return when (user.resolvedRole()) {
            UserRole.ADMIN -> db.collection("leaveRequests").snapshots().map { snap ->
                snap.toObjects(LeaveRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            UserRole.TEACHER -> combineClassFlows(user.assignedClassIds) { classId ->
                db.collection("leaveRequests").whereEqualTo("classId", classId).snapshots().map { snap ->
                    snap.toObjects(LeaveRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }.map { list -> list.distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L } }
            UserRole.PARENT -> db.collection("leaveRequests")
                .whereEqualTo("parentUid", uid)
                .snapshots().map { snap ->
                    snap.toObjects(LeaveRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            UserRole.STUDENT -> flowOf(emptyList())
        }
    }

    fun observeTeacherFeedback(user: AppUser): Flow<List<TeacherFeedback>> {
        val uid = user.userId
        if (uid.isBlank()) return flowOf(emptyList())
        return when (user.resolvedRole()) {
            UserRole.ADMIN -> db.collection("teacherFeedback").snapshots().map { snap ->
                snap.toObjects(TeacherFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            UserRole.TEACHER -> combineClassFlows(user.assignedClassIds) { classId ->
                db.collection("teacherFeedback").whereEqualTo("classId", classId).snapshots().map { snap ->
                    snap.toObjects(TeacherFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }.map { list -> list.distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L } }
            UserRole.PARENT -> db.collection("teacherFeedback")
                .whereArrayContains("parentUids", uid)
                .snapshots().map { snap ->
                    snap.toObjects(TeacherFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            UserRole.STUDENT -> db.collection("teacherFeedback")
                .whereEqualTo("studentUid", uid)
                .snapshots().map { snap ->
                    snap.toObjects(TeacherFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }
    }

    fun observeNotifications(user: AppUser): Flow<List<AppNotification>> {
        val uid = user.userId
        if (uid.isBlank()) return flowOf(emptyList())
        if (user.resolvedRole() == UserRole.ADMIN) {
            return db.collection("notifications").snapshots().map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }
        val fAll = db.collection("notifications").whereEqualTo("targetRole", "ALL").snapshots().map {
            it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        val fRole = db.collection("notifications").whereEqualTo("targetRole", user.role).snapshots().map {
            it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        val fUser = db.collection("notifications").whereEqualTo("targetUid", uid).snapshots().map {
            it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        return combine(fAll, fRole, fUser) { a, b, c ->
            (a + b + c).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeAuditLogs(user: AppUser): Flow<List<AuditLog>> {
        if (user.resolvedRole() != UserRole.ADMIN) return flowOf(emptyList())
        return db.collection("auditLogs").snapshots().map { snap ->
            snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun saveStudyMaterial(
        title: String,
        description: String,
        gradeLevel: Long,
        subjectName: String,
        chapterName: String,
        resourceType: String,
        contentBody: String,
        resourceUrl: String,
        fileSizeLabel: String,
        teacherName: String
    ): Result<Unit> {
        val docRef = db.collection("studyMaterials").document()
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && contentBody.isNotBlank()) { "Title and content required" }
            docRef.set(
                mapOf(
                    "title" to title.trim().take(180),
                    "description" to description.ifBlank { title }.trim().take(600),
                    "gradeLevel" to gradeLevel.coerceIn(0L, 10L),
                    "subjectName" to subjectName.trim().take(100),
                    "chapterName" to chapterName.trim().take(150),
                    "resourceType" to resourceType,
                    "contentBody" to contentBody.trim().take(8000),
                    "resourceUrl" to resourceUrl.trim().take(600),
                    "fileSizeLabel" to fileSizeLabel.ifBlank { "12 KB" }.trim().take(40),
                    "teacherUid" to uid,
                    "teacherName" to teacherName.trim().take(120),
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

    suspend fun saveQuiz(
        title: String,
        gradeLevel: Long,
        subjectName: String,
        chapterName: String,
        timeLimitMinutes: Long,
        questions: List<QuizQuestion>
    ): Result<Unit> {
        val docRef = db.collection("quizzes").document()
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && questions.isNotEmpty()) { "Quiz title and at least one question required" }
            docRef.set(
                mapOf(
                    "title" to title.trim().take(180),
                    "gradeLevel" to gradeLevel.coerceIn(0L, 10L),
                    "subjectName" to subjectName.trim().take(100),
                    "chapterName" to chapterName.trim().take(150),
                    "timeLimitMinutes" to timeLimitMinutes.coerceIn(1L, 180L),
                    "questions" to questions.take(30).map { it.toMap() },
                    "teacherUid" to uid,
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

    suspend fun markNotificationRead(notif: AppNotification): Result<Unit> {
        val docRef = db.collection("notifications").document(notif.id)
        return try {
            val uid = requireUserId()
            if (uid in notif.readByUids) return Result.success(Unit)
            docRef.update(
                mapOf(
                    "readByUids" to (notif.readByUids + uid).distinct().take(500),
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

    suspend fun submitQuizAttempt(
        quiz: Quiz,
        studentName: String,
        selectedAnswers: List<Int>
    ): Result<Int> {
        val docRef = db.collection("quizAttempts").document()
        return try {
            val uid = requireUserId()
            var score = 0
            quiz.questions.forEachIndexed { idx, q ->
                if (selectedAnswers.getOrNull(idx)?.toLong() == q.correctIndex) score++
            }
            docRef.set(
                mapOf(
                    "quizId" to quiz.id,
                    "quizTitle" to quiz.title.take(180),
                    "subjectName" to quiz.subjectName.take(100),
                    "gradeLevel" to quiz.gradeLevel,
                    "studentUid" to uid,
                    "studentName" to studentName.take(120),
                    "score" to score.toLong(),
                    "totalQuestions" to quiz.questions.size.toLong().coerceAtLeast(1L),
                    "selectedAnswers" to selectedAnswers.map { it.toLong() },
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(score)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveExamination(
        nameNe: String,
        nameEn: String,
        academicYear: String,
        schoolClass: SchoolClass,
        examDateRange: String,
        routineSummary: String,
        published: Boolean
    ): Result<Unit> {
        val docRef = db.collection("examinations").document()
        return try {
            requireUserId()
            require(nameEn.isNotBlank() && routineSummary.isNotBlank()) { "Exam name and routine required" }
            docRef.set(
                mapOf(
                    "nameNe" to nameNe.ifBlank { nameEn }.trim().take(150),
                    "nameEn" to nameEn.trim().take(150),
                    "academicYear" to academicYear.trim().take(40),
                    "classId" to schoolClass.id,
                    "className" to "${schoolClass.nameEn} (${schoolClass.section})",
                    "gradeLevel" to schoolClass.gradeLevel,
                    "examDateRange" to examDateRange.trim().take(100),
                    "routineSummary" to routineSummary.trim().take(2000),
                    "published" to published,
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("notifications").document().set(
                mapOf(
                    "title" to "Exam Schedule / परीक्षा तालिका",
                    "message" to "$nameEn ($examDateRange) - ${schoolClass.nameEn}",
                    "category" to "EXAM",
                    "targetRole" to "ALL",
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

    suspend fun toggleExamPublished(exam: Examination, published: Boolean): Result<Unit> {
        val docRef = db.collection("examinations").document(exam.id)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Also publish/unpublish all results belonging to this exam
            val resSnaps = db.collection("results").whereEqualTo("examId", exam.id).get().await()
            for (doc in resSnaps.documents) {
                doc.reference.update(
                    mapOf(
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (published) {
                db.collection("notifications").document().set(
                    mapOf(
                        "title" to "Results Published / परीक्षा नतिजा प्रकाशित",
                        "message" to "${exam.nameNe} / ${exam.nameEn} results are now available.",
                        "category" to "RESULT",
                        "targetRole" to "ALL",
                        "targetUid" to "",
                        "readByUids" to emptyList<String>(),
                        "demo" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveExamResult(
        exam: Examination,
        student: Student,
        subject: Subject,
        obtainedMarks: Double,
        descriptiveAssessment: String,
        remarks: String,
        gradingRules: List<GradingRule>,
        published: Boolean
    ): Result<Unit> {
        val docId = "${exam.id}_${student.id}_${subject.id}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(128)
        val docRef = db.collection("results").document(docId)
        return try {
            val uid = requireUserId()
            val clampedMarks = obtainedMarks.coerceIn(0.0, subject.fullMarks.toDouble())
            val percent = if (subject.fullMarks > 0) (clampedMarks / subject.fullMarks) * 100.0 else 0.0
            val matchedRule = gradingRules.firstOrNull { percent >= it.minPercent && percent <= it.maxPercent }
                ?: gradingRules.lastOrNull()
            val finalGrade = if (subject.descriptiveOnly) "ECD" else (matchedRule?.grade ?: "C")
            val finalGp = if (subject.descriptiveOnly) 4.0 else (matchedRule?.gradePoint ?: 2.0)

            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "examId" to exam.id,
                "examName" to exam.nameEn,
                "academicYear" to exam.academicYear,
                "classId" to student.classId,
                "className" to student.className,
                "studentId" to student.id,
                "studentName" to student.fullNameEn,
                "studentUid" to student.userUid,
                "parentUids" to student.parentUids.take(5),
                "subjectId" to subject.id,
                "subjectName" to subject.nameEn,
                "fullMarks" to subject.fullMarks,
                "passMarks" to subject.passMarks,
                "obtainedMarks" to clampedMarks,
                "grade" to finalGrade,
                "gradePoint" to finalGp,
                "descriptiveAssessment" to descriptiveAssessment.trim().take(500),
                "remarks" to remarks.trim().take(300),
                "published" to published,
                "enteredByUid" to uid,
                "demo" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishNotice(
        title: String,
        body: String,
        targetAudience: String,
        priority: String,
        authorName: String
    ): Result<Unit> {
        val docRef = db.collection("notices").document()
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && body.isNotBlank()) { "Notice title and message required" }
            docRef.set(
                mapOf(
                    "title" to title.trim().take(180),
                    "body" to body.trim().take(2500),
                    "targetAudience" to targetAudience,
                    "targetClassId" to "",
                    "priority" to priority,
                    "authorUid" to uid,
                    "authorName" to authorName.trim().take(120),
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val notifRole = when (targetAudience) {
                "STUDENTS" -> "STUDENT"
                "PARENTS" -> "PARENT"
                "TEACHERS" -> "TEACHER"
                else -> "ALL"
            }
            db.collection("notifications").document().set(
                mapOf(
                    "title" to title.trim().take(150),
                    "message" to body.trim().take(500),
                    "category" to "NOTICE",
                    "targetRole" to notifRole,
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

    suspend fun saveCalendarEvent(
        title: String,
        description: String,
        dateBs: String,
        dateAd: String,
        category: String
    ): Result<Unit> {
        val docRef = db.collection("calendarEvents").document()
        return try {
            requireUserId()
            require(title.isNotBlank() && dateBs.isNotBlank()) { "Event title and date required" }
            docRef.set(
                mapOf(
                    "title" to title.trim().take(150),
                    "description" to description.trim().take(500),
                    "dateBs" to dateBs.trim().take(40),
                    "dateAd" to dateAd.ifBlank { dateBs }.trim().take(40),
                    "category" to category,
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

    suspend fun submitLeaveRequest(
        student: Student,
        parentName: String,
        fromDate: String,
        toDate: String,
        reason: String
    ): Result<Unit> {
        val docRef = db.collection("leaveRequests").document()
        return try {
            val uid = requireUserId()
            require(fromDate.isNotBlank() && reason.isNotBlank()) { "Leave dates and reason required" }
            docRef.set(
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.fullNameEn,
                    "classId" to student.classId,
                    "className" to student.className,
                    "parentUid" to uid,
                    "parentName" to parentName.trim().take(120),
                    "fromDate" to fromDate.trim().take(40),
                    "toDate" to toDate.ifBlank { fromDate }.trim().take(40),
                    "reason" to reason.trim().take(600),
                    "status" to "PENDING",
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

    suspend fun reviewLeaveRequest(requestId: String, newStatus: String, reviewNote: String): Result<Unit> {
        val docRef = db.collection("leaveRequests").document(requestId)
        return try {
            val uid = requireUserId()
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "reviewedByUid" to uid,
                    "reviewNote" to reviewNote.trim().take(300),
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

    suspend fun sendFeedbackOrInquiry(
        student: Student,
        teacherName: String,
        category: String,
        message: String
    ): Result<Unit> {
        val docRef = db.collection("teacherFeedback").document()
        return try {
            val uid = requireUserId()
            require(message.isNotBlank()) { "Message required" }
            docRef.set(
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.fullNameEn,
                    "classId" to student.classId,
                    "parentUids" to student.parentUids.take(5),
                    "studentUid" to student.userUid,
                    "teacherUid" to uid,
                    "teacherName" to teacherName.trim().take(120),
                    "category" to category,
                    "message" to message.trim().take(1000),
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

    suspend fun seedDemoSchoolData(adminUser: AppUser): Result<Unit> {
        return try {
            val uid = requireUserId()
            val classSpecs = listOf(
                Triple("demo_ecd_a", "बालविकास (ECD)", "ECD") to 0L,
                Triple("demo_grade_1_a", "कक्षा १", "Grade 1") to 1L,
                Triple("demo_grade_5_a", "कक्षा ५", "Grade 5") to 5L,
                Triple("demo_grade_8_a", "कक्षा ८", "Grade 8") to 8L,
                Triple("demo_grade_10_a", "कक्षा १० (SEE)", "Grade 10") to 10L
            )
            for ((triple, grade) in classSpecs) {
                val (id, ne, en) = triple
                db.collection("classes").document(id).set(
                    mapOf(
                        "nameNe" to "[DEMO] $ne",
                        "nameEn" to "[DEMO] $en",
                        "gradeLevel" to grade,
                        "section" to "A",
                        "classTeacherUid" to uid,
                        "classTeacherName" to adminUser.displayName,
                        "academicYear" to "2083 BS",
                        "demo" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Subjects
            val subjects = listOf(
                mapOf(
                    "id" to "demo_sub_ecd_play",
                    "nameNe" to "रङ्ग र अक्षर परिचय",
                    "nameEn" to "Colors & Alphabet Fun",
                    "code" to "ECD-01",
                    "classId" to "demo_ecd_a",
                    "gradeLevel" to 0L,
                    "fullMarks" to 50L,
                    "passMarks" to 20L,
                    "descriptiveOnly" to true
                ),
                mapOf(
                    "id" to "demo_sub_5_math",
                    "nameNe" to "गणित",
                    "nameEn" to "Mathematics",
                    "code" to "MATH-5",
                    "classId" to "demo_grade_5_a",
                    "gradeLevel" to 5L,
                    "fullMarks" to 100L,
                    "passMarks" to 40L,
                    "descriptiveOnly" to false
                ),
                mapOf(
                    "id" to "demo_sub_10_sci",
                    "nameNe" to "विज्ञान तथा प्रविधि",
                    "nameEn" to "Science & Technology",
                    "code" to "SCI-10",
                    "classId" to "demo_grade_10_a",
                    "gradeLevel" to 10L,
                    "fullMarks" to 100L,
                    "passMarks" to 40L,
                    "descriptiveOnly" to false
                )
            )
            for (sub in subjects) {
                val subId = sub["id"] as String
                db.collection("subjects").document(subId).set(
                    mapOf(
                        "nameNe" to sub["nameNe"]!!,
                        "nameEn" to sub["nameEn"]!!,
                        "code" to sub["code"]!!,
                        "classId" to sub["classId"]!!,
                        "gradeLevel" to sub["gradeLevel"]!!,
                        "teacherUid" to uid,
                        "teacherName" to adminUser.displayName,
                        "fullMarks" to sub["fullMarks"]!!,
                        "passMarks" to sub["passMarks"]!!,
                        "descriptiveOnly" to sub["descriptiveOnly"]!!,
                        "demo" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Demo Students
            val demoStudents = listOf(
                mapOf(
                    "id" to "demo_stu_ecd",
                    "roll" to "1",
                    "adm" to "DEMO-ECD-01",
                    "ne" to "[DEMO] आरुषी तामाङ",
                    "en" to "[DEMO] Aarushi Tamang",
                    "classId" to "demo_ecd_a",
                    "className" to "[DEMO] ECD (A)",
                    "grade" to 0L,
                    "guardian" to "Maya Tamang",
                    "schName" to "ECD Nutrition Support",
                    "schAmt" to 2500L
                ),
                mapOf(
                    "id" to "demo_stu_5",
                    "roll" to "4",
                    "adm" to "DEMO-G5-04",
                    "ne" to "[DEMO] सफल पौडेल",
                    "en" to "[DEMO] Safal Paudel",
                    "classId" to "demo_grade_5_a",
                    "className" to "[DEMO] Grade 5 (A)",
                    "grade" to 5L,
                    "guardian" to "Hari Paudel",
                    "schName" to "Dalit & Janajati Scholarship",
                    "schAmt" to 4000L
                ),
                mapOf(
                    "id" to "demo_stu_10",
                    "roll" to "12",
                    "adm" to "DEMO-G10-12",
                    "ne" to "[DEMO] कृति श्रेष्ठ",
                    "en" to "[DEMO] Kriti Shrestha",
                    "classId" to "demo_grade_10_a",
                    "className" to "[DEMO] Grade 10 (A)",
                    "grade" to 10L,
                    "guardian" to "Suresh Shrestha",
                    "schName" to "Merit Scholarship",
                    "schAmt" to 6000L
                )
            )
            for (s in demoStudents) {
                db.collection("students").document(s["id"] as String).set(
                    mapOf(
                        "userUid" to "",
                        "rollNumber" to s["roll"]!!,
                        "admissionNo" to s["adm"]!!,
                        "fullNameNe" to s["ne"]!!,
                        "fullNameEn" to s["en"]!!,
                        "classId" to s["classId"]!!,
                        "className" to s["className"]!!,
                        "gradeLevel" to s["grade"]!!,
                        "section" to "A",
                        "guardianName" to s["guardian"]!!,
                        "guardianPhone" to "9800000000",
                        "parentUids" to emptyList<String>(),
                        "scholarshipName" to s["schName"]!!,
                        "scholarshipAmount" to s["schAmt"]!!,
                        "status" to "ACTIVE",
                        "demo" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Study Materials (ECD Picture Card, Grade 5 Note, Grade 10 SEE Revision)
            db.collection("studyMaterials").document("demo_mat_ecd").set(
                mapOf(
                    "title" to "[DEMO] क, ख, ग र रङ्गहरू (ECD Picture Card)",
                    "description" to "बालबालिकाका लागि चित्र सहितको नेपाली वर्णमाला र रङ्ग पहिचान अभ्यास।",
                    "gradeLevel" to 0L,
                    "subjectName" to "Colors & Alphabet Fun",
                    "chapterName" to "एकाइ १: वर्णमाला",
                    "resourceType" to "PICTURE_CARD",
                    "contentBody" to "क - कमल (Lotus) 🌸\nख - खरायो (Rabbit) 🐇\nग - गाई (Cow) 🐄\n\nरङ्ग अभ्यास:\n• रातो (Red) ❤️\n• नीलो (Blue) 💙\n• पहेँलो (Yellow) 💛\n\nअभिभावकका लागि सुझाव: बालबालिकालाई घर वरिपरिका वस्तुहरू देखाउँदै नाम उच्चारण गर्न लगाउनुहोस्।",
                    "resourceUrl" to "",
                    "fileSizeLabel" to "8 KB",
                    "teacherUid" to uid,
                    "teacherName" to adminUser.displayName,
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("studyMaterials").document("demo_mat_10").set(
                mapOf(
                    "title" to "[DEMO] SEE Science: Force, Pressure & Energy Notes",
                    "description" to "Grade 10 revision summary with formulas and board exam tips.",
                    "gradeLevel" to 10L,
                    "subjectName" to "Science & Technology",
                    "chapterName" to "Chapter 2: Force & Motion",
                    "resourceType" to "NOTE",
                    "contentBody" to "१. न्यूटनको गुरुत्वाकर्षण नियम (Newton's Law of Gravitation):\nF = G * (m1 * m2) / d²\nजहाँ G = 6.67 × 10⁻¹¹ N m²/kg²\n\n२. गुरुत्व प्रवेग (Acceleration due to gravity):\ng = GM / R² (पृथ्वीको सतहमा औसत मान 9.8 m/s²)\n\n३. चाप (Pressure): P = F / A (एकाइ: Pascal)\nपास्कलको नियम (Pascal's Law): बन्द भाँडोमा रहेको तरल पदार्थमा दिइएको चाप सबै दिशामा बराबर फैलिन्छ।\n\nSEE अभ्यास प्रश्न:\n• चन्द्रमामा गुरुत्व प्रवेग पृथ्वीको १/६ किन हुन्छ?",
                    "resourceUrl" to "",
                    "fileSizeLabel" to "14 KB",
                    "teacherUid" to uid,
                    "teacherName" to adminUser.displayName,
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Practice Quiz
            db.collection("quizzes").document("demo_quiz_10_sci").set(
                mapOf(
                    "title" to "[DEMO] कक्षा १० विज्ञान अभ्यास प्रश्नोत्तरी",
                    "gradeLevel" to 10L,
                    "subjectName" to "Science & Technology",
                    "chapterName" to "Chapter 2: Force & Motion",
                    "timeLimitMinutes" to 10L,
                    "questions" to listOf(
                        QuizQuestion(
                            prompt = "SI प्रणालीमा बल (Force) को एकाइ के हो?",
                            options = listOf("Joule", "Newton", "Pascal", "Watt"),
                            correctIndex = 1L,
                            explanation = "बल (Force = m × a) को SI एकाइ Newton (N) हो।"
                        ).toMap(),
                        QuizQuestion(
                            prompt = "पृथ्वीको सतहमा गुरुत्व प्रवेग (g) को औसत मान कति हुन्छ?",
                            options = listOf("6.67 m/s²", "9.8 m/s²", "1.62 m/s²", "12.0 m/s²"),
                            correctIndex = 1L,
                            explanation = "पृथ्वीको सतहमा गुरुत्व प्रवेग g को औसत मान 9.8 m/s² हुन्छ।"
                        ).toMap(),
                        QuizQuestion(
                            prompt = "हाइड्रोलिक प्रेस कुन वैज्ञानिक नियममा आधारित छ?",
                            options = listOf("Archimedes Principle", "Pascal's Law", "Ohm's Law", "Boyle's Law"),
                            correctIndex = 1L,
                            explanation = "हाइड्रोलिक प्रेस पास्कलको तरल चाप सम्बन्धी नियममा आधारित छ।"
                        ).toMap()
                    ),
                    "teacherUid" to uid,
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Timetable & Homework & Notice & Calendar & Exam
            db.collection("timetable").document("demo_tt_1").set(
                mapOf(
                    "classId" to "demo_grade_5_a",
                    "className" to "[DEMO] Grade 5 (A)",
                    "dayOfWeek" to "SUN",
                    "periodNumber" to 1L,
                    "timeRange" to "10:15 - 11:00 AM",
                    "subjectName" to "Mathematics / गणित",
                    "teacherName" to adminUser.displayName,
                    "teacherUid" to uid,
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("homework").document("demo_hw_1").set(
                mapOf(
                    "classId" to "demo_grade_5_a",
                    "className" to "[DEMO] Grade 5 (A)",
                    "subjectName" to "Mathematics",
                    "title" to "[DEMO] अभ्यास ३.२ का प्रश्न १ देखि ५ सम्म",
                    "description" to "पाठ्यपुस्तकको पृष्ठ ४२ मा रहेका भिन्न (Fraction) सम्बन्धी अभ्यास कापीमा सफा अक्षरमा गर्नुहोस्।",
                    "dueDate" to "2083-08-26",
                    "teacherUid" to uid,
                    "teacherName" to adminUser.displayName,
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("notices").document("demo_notice_1").set(
                mapOf(
                    "title" to "[DEMO] अभिभावक-शिक्षक बैठक तथा प्रथम त्रैमासिक समीक्षा",
                    "body" to "श्री चक्रेश्वरी माध्यमिक विद्यालयका सम्पूर्ण अभिभावकज्यूहरूमा आगामी शुक्रबार बिहान ११:०० बजे अभिभावक-शिक्षक बैठक आयोजना गरिएको जानकारी गराइन्छ।",
                    "targetAudience" to "ALL",
                    "targetClassId" to "",
                    "priority" to "URGENT",
                    "authorUid" to uid,
                    "authorName" to adminUser.displayName,
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("calendarEvents").document("demo_cal_ptm").set(
                mapOf(
                    "title" to "[DEMO] अभिभावक-शिक्षक बैठक (PTM)",
                    "description" to "ECD देखि कक्षा १० सम्मका विद्यार्थीहरूको सिकाइ प्रगति छलफल।",
                    "dateBs" to "2083-08-28",
                    "dateAd" to "2026-12-13",
                    "category" to "PTM",
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("examinations").document("demo_exam_1").set(
                mapOf(
                    "nameNe" to "[DEMO] प्रथम त्रैमासिक परीक्षा २०८३",
                    "nameEn" to "[DEMO] First Terminal Exam 2083",
                    "academicYear" to "2083 BS",
                    "classId" to "demo_grade_5_a",
                    "className" to "[DEMO] Grade 5 (A)",
                    "gradeLevel" to 5L,
                    "examDateRange" to "2083-09-05 to 2083-09-12",
                    "routineSummary" to "10:30 AM - 1:30 PM\nDay 1: Nepali\nDay 2: English\nDay 3: Mathematics\nDay 4: Science\nDay 5: Social Studies",
                    "published" to true,
                    "demo" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedDemoSchoolData")
            Result.failure(e)
        }
    }
}
