package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val labelNe: String, val labelEn: String) {
    STUDENT("विद्यार्थी", "Student"),
    PARENT("अभिभावक", "Parent"),
    TEACHER("शिक्षक", "Teacher"),
    ADMIN("विद्यालय प्रशासक", "School Admin");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class AccountStatus {
    PENDING, ACTIVE, ARCHIVED;

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class GradingRule(
    val minPercent: Double = 0.0,
    val maxPercent: Double = 100.0,
    val grade: String = "",
    val gradePoint: Double = 0.0,
    val remarks: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "minPercent" to minPercent,
        "maxPercent" to maxPercent,
        "grade" to grade,
        "gradePoint" to gradePoint,
        "remarks" to remarks
    )
}

@Keep
@IgnoreExtraProperties
data class SchoolSettings(
    @DocumentId val id: String = "",
    val schoolNameNe: String = "श्री चक्रेश्वरी माध्यमिक विद्यालय",
    val schoolNameEn: String = "Shree Chakreswory Secondary School",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val establishedYear: String = "",
    val currentAcademicYear: String = "2083 BS",
    val gradingScale: List<GradingRule> = defaultNepalGradingScale(),
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(uid: String, isCreate: Boolean): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "schoolNameNe" to schoolNameNe.trim(),
            "schoolNameEn" to schoolNameEn.trim(),
            "address" to address.trim(),
            "phone" to phone.trim(),
            "email" to email.trim(),
            "establishedYear" to establishedYear.trim(),
            "currentAcademicYear" to currentAcademicYear.trim(),
            "gradingScale" to gradingScale.map { it.toMap() },
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) base["createdAt"] = FieldValue.serverTimestamp()
        return base
    }

    companion object {
        fun defaultNepalGradingScale(): List<GradingRule> = listOf(
            GradingRule(90.0, 100.0, "A+", 4.0, "Outstanding / सर्वोत्कृष्ट"),
            GradingRule(80.0, 89.99, "A", 3.6, "Excellent / अति उत्तम"),
            GradingRule(70.0, 79.99, "B+", 3.2, "Very Good / उत्तम"),
            GradingRule(60.0, 69.99, "B", 2.8, "Good / राम्रो"),
            GradingRule(50.0, 59.99, "C+", 2.4, "Satisfactory / सन्तोषजनक"),
            GradingRule(40.0, 49.99, "C", 2.0, "Acceptable / ग्राह्य"),
            GradingRule(35.0, 39.99, "D", 1.6, "Basic / आधारभूत"),
            GradingRule(0.0, 34.99, "NG", 0.0, "Not Graded / अवर्गीकृत")
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AppUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.STUDENT.name,
    val loginId: String = "",
    val phone: String = "",
    val preferredLanguage: String = "ne",
    val inviteId: String = "",
    val linkedStudentIds: List<String> = emptyList(),
    val assignedClassIds: List<String> = emptyList(),
    val assignedSubjects: List<String> = emptyList(),
    val studentDocId: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class AuthorizedAccount(
    @DocumentId val id: String = "",
    val email: String = "",
    val role: String = UserRole.STUDENT.name,
    val displayName: String = "",
    val loginId: String = "",
    val linkedStudentIds: List<String> = emptyList(),
    val assignedClassIds: List<String> = emptyList(),
    val assignedSubjects: List<String> = emptyList(),
    val studentDocId: String = "",
    val status: String = AccountStatus.PENDING.name,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromRaw(role)
    fun resolvedStatus(): AccountStatus = AccountStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AcademicYear(
    @DocumentId val id: String = "",
    val name: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val nameNe: String = "",
    val nameEn: String = "",
    val gradeLevel: Long = 0L,
    val section: String = "A",
    val classTeacherUid: String = "",
    val classTeacherName: String = "",
    val academicYear: String = "2083 BS",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(isNepali: Boolean): String =
        if (isNepali && nameNe.isNotBlank()) "$nameNe ($section)" else "$nameEn ($section)"
}

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val nameNe: String = "",
    val nameEn: String = "",
    val code: String = "",
    val classId: String = "",
    val gradeLevel: Long = 0L,
    val teacherUid: String = "",
    val teacherName: String = "",
    val fullMarks: Long = 100L,
    val passMarks: Long = 40L,
    val descriptiveOnly: Boolean = false,
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(isNepali: Boolean): String =
        if (isNepali && nameNe.isNotBlank()) nameNe else nameEn
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val designation: String = "",
    val department: String = "",
    val phone: String = "",
    val active: Boolean = true,
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
