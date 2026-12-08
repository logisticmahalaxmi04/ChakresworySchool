package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AttendanceStatus(val labelNe: String, val labelEn: String) {
    PRESENT("उपस्थित", "Present"),
    ABSENT("अनुपस्थित", "Absent"),
    LEAVE("बिदा", "Leave");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class ResourceType(val labelNe: String, val labelEn: String) {
    NOTE("अध्ययन नोट", "Chapter Note"),
    PDF("PDF सामग्री", "PDF Document"),
    IMAGE("चित्र / चार्ट", "Picture / Chart"),
    VIDEO("शैक्षिक भिडियो", "Educational Video"),
    PICTURE_CARD("ECD चित्र कार्ड", "ECD Picture Card");

    companion object {
        fun fromRaw(raw: String?): ResourceType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userUid: String = "",
    val rollNumber: String = "",
    val admissionNo: String = "",
    val fullNameNe: String = "",
    val fullNameEn: String = "",
    val classId: String = "",
    val className: String = "",
    val gradeLevel: Long = 0L,
    val section: String = "A",
    val guardianName: String = "",
    val guardianPhone: String = "",
    val parentUids: List<String> = emptyList(),
    val scholarshipName: String = "",
    val scholarshipAmount: Long = 0L,
    val status: String = "ACTIVE",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(isNepali: Boolean): String =
        if (isNepali && fullNameNe.isNotBlank()) fullNameNe else fullNameEn
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val dateKey: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val remarks: String = "",
    val parentUids: List<String> = emptyList(),
    val studentUid: String = "",
    val markedByUid: String = "",
    val markedByName: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): AttendanceStatus = AttendanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Homework(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val subjectName: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyMaterial(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val gradeLevel: Long = 0L,
    val subjectName: String = "",
    val chapterName: String = "",
    val resourceType: String = ResourceType.NOTE.name,
    val contentBody: String = "",
    val resourceUrl: String = "",
    val fileSizeLabel: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): ResourceType = ResourceType.fromRaw(resourceType)
}

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "prompt" to prompt,
        "options" to options,
        "correctIndex" to correctIndex,
        "explanation" to explanation
    )
}

@Keep
@IgnoreExtraProperties
data class Quiz(
    @DocumentId val id: String = "",
    val title: String = "",
    val gradeLevel: Long = 0L,
    val subjectName: String = "",
    val chapterName: String = "",
    val timeLimitMinutes: Long = 10L,
    val questions: List<QuizQuestion> = emptyList(),
    val teacherUid: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
    @DocumentId val id: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val subjectName: String = "",
    val gradeLevel: Long = 0L,
    val studentUid: String = "",
    val studentName: String = "",
    val score: Long = 0L,
    val totalQuestions: Long = 1L,
    val selectedAnswers: List<Long> = emptyList(),
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableEntry(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val dayOfWeek: String = "SUN",
    val periodNumber: Long = 1L,
    val timeRange: String = "",
    val subjectName: String = "",
    val teacherName: String = "",
    val teacherUid: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
