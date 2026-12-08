package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Examination(
    @DocumentId val id: String = "",
    val nameNe: String = "",
    val nameEn: String = "",
    val academicYear: String = "2083 BS",
    val classId: String = "",
    val className: String = "",
    val gradeLevel: Long = 0L,
    val examDateRange: String = "",
    val routineSummary: String = "",
    val published: Boolean = false,
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(isNepali: Boolean): String =
        if (isNepali && nameNe.isNotBlank()) nameNe else nameEn
}

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examName: String = "",
    val academicYear: String = "2083 BS",
    val classId: String = "",
    val className: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentUid: String = "",
    val parentUids: List<String> = emptyList(),
    val subjectId: String = "",
    val subjectName: String = "",
    val fullMarks: Long = 100L,
    val passMarks: Long = 40L,
    val obtainedMarks: Double = 0.0,
    val grade: String = "",
    val gradePoint: Double = 0.0,
    val descriptiveAssessment: String = "",
    val remarks: String = "",
    val published: Boolean = false,
    val enteredByUid: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Notice(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetAudience: String = "ALL",
    val targetClassId: String = "",
    val priority: String = "NORMAL",
    val authorUid: String = "",
    val authorName: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val dateBs: String = "",
    val dateAd: String = "",
    val category: String = "EVENT",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val className: String = "",
    val parentUid: String = "",
    val parentName: String = "",
    val fromDate: String = "",
    val toDate: String = "",
    val reason: String = "",
    val status: String = "PENDING",
    val reviewedByUid: String = "",
    val reviewNote: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherFeedback(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val parentUids: List<String> = emptyList(),
    val studentUid: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val category: String = "ACADEMIC",
    val message: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "NOTICE",
    val targetRole: String = "ALL",
    val targetUid: String = "",
    val readByUids: List<String> = emptyList(),
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "ADMIN",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
