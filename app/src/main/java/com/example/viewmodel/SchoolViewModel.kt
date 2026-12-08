package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.NetworkMonitor
import com.example.data.local.PreferencesAndOfflineStore
import com.example.data.model.AcademicYear
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuditLog
import com.example.data.model.AuthorizedAccount
import com.example.data.model.CalendarEvent
import com.example.data.model.ExamResult
import com.example.data.model.Examination
import com.example.data.model.Homework
import com.example.data.model.LeaveRequest
import com.example.data.model.Notice
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.QuizQuestion
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.StudyMaterial
import com.example.data.model.Subject
import com.example.data.model.TeacherFeedback
import com.example.data.model.TimetableEntry
import com.example.data.model.UserRole
import com.example.data.remote.AcademicRepository
import com.example.data.remote.AccountSessionState
import com.example.data.remote.AuthProfileRepository
import com.example.data.remote.LearningAndExamRepository
import com.example.localization.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModel(
    private val currentUserId: String,
    private val authRepo: AuthProfileRepository,
    private val academicRepo: AcademicRepository,
    private val learningRepo: LearningAndExamRepository,
    private val prefsStore: PreferencesAndOfflineStore,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val language: StateFlow<AppLanguage> = prefsStore.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppLanguage.NE)

    val lastSyncEpochMs: StateFlow<Long?> = prefsStore.lastSyncEpochMsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val offlineMaterials: StateFlow<List<StudyMaterial>> = prefsStore.offlineMaterialsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Admin preview mode: lets verified ADMIN preview other role dashboards without modifying DB role
    private val _adminPreviewRole = MutableStateFlow<UserRole?>(null)
    val adminPreviewRole: StateFlow<UserRole?> = _adminPreviewRole.asStateFlow()

    private val _refreshTrigger = MutableStateFlow(0)

    init {
        bootstrapAccount()
    }

    fun bootstrapAccount() {
        viewModelScope.launch {
            _isBusy.value = true
            authRepo.resolveAccountBootstrap()
            _refreshTrigger.value += 1
            _isBusy.value = false
        }
    }

    val sessionState: StateFlow<AccountSessionState> = combine(
        authRepo.observeUserProfile(currentUserId),
        authRepo.observeSchoolSettings(),
        _refreshTrigger
    ) { userDoc, settingsDoc, _ ->
        val firebaseUser = Firebase.auth.currentUser
        val email = firebaseUser?.email?.trim()?.lowercase().orEmpty()
        val displayName = firebaseUser?.displayName ?: email.substringBefore("@")
        when {
            settingsDoc == null -> AccountSessionState.NeedsFirstAdminSetup
            userDoc == null || !userDoc.active -> AccountSessionState.PendingAuthorization(email, displayName)
            else -> {
                prefsStore.recordSuccessfulSync()
                AccountSessionState.Authorized(userDoc, settingsDoc)
            }
        }
    }.catch { error ->
        val firestoreError = unwrapFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing session", root)
        emit(AccountSessionState.Error(root.localizedMessage ?: "Failed to load account session"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AccountSessionState.Loading)

    private val activeUserFlow: Flow<AppUser?> = sessionState.map { state ->
        (state as? AccountSessionState.Authorized)?.user
    }

    private fun <T> Flow<T>.toSafeState(defaultVal: T, label: String): StateFlow<T> =
        this.onEach { prefsStore.recordSuccessfulSync() }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing $label", firestoreError ?: error)
                emit(defaultVal)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), defaultVal)

    private fun <T> activeCollectionFlow(
        defaultVal: T,
        label: String,
        block: (AppUser) -> Flow<T>
    ): StateFlow<T> =
        activeUserFlow.flatMapLatest { user ->
            if (user == null) flowOf(defaultVal) else block(user)
        }.toSafeState(defaultVal, label)

    val classes: StateFlow<List<SchoolClass>> =
        activeCollectionFlow(emptyList(), "classes") { academicRepo.observeClasses() }

    val subjects: StateFlow<List<Subject>> =
        activeCollectionFlow(emptyList(), "subjects") { academicRepo.observeSubjects() }

    val academicYears: StateFlow<List<AcademicYear>> =
        activeCollectionFlow(emptyList(), "academicYears") { academicRepo.observeAcademicYears() }

    val staffMembers: StateFlow<List<StaffMember>> =
        activeCollectionFlow(emptyList(), "staff") { academicRepo.observeStaff(it) }

    val authorizedAccounts: StateFlow<List<AuthorizedAccount>> =
        activeCollectionFlow(emptyList(), "authorizedAccounts") { academicRepo.observeAuthorizedAccounts(it) }

    val allUsers: StateFlow<List<AppUser>> =
        activeCollectionFlow(emptyList(), "allUsers") { academicRepo.observeAllUsers(it) }

    val students: StateFlow<List<Student>> =
        activeCollectionFlow(emptyList(), "students") { academicRepo.observeStudents(it) }

    val attendanceRecords: StateFlow<List<AttendanceRecord>> =
        activeCollectionFlow(emptyList(), "attendance") { academicRepo.observeAttendance(it) }

    val homeworkList: StateFlow<List<Homework>> =
        activeCollectionFlow(emptyList(), "homework") { academicRepo.observeHomework() }

    val timetableEntries: StateFlow<List<TimetableEntry>> =
        activeCollectionFlow(emptyList(), "timetable") { academicRepo.observeTimetable() }

    val studyMaterials: StateFlow<List<StudyMaterial>> =
        activeCollectionFlow(emptyList(), "studyMaterials") { learningRepo.observeStudyMaterials() }

    val quizzes: StateFlow<List<Quiz>> =
        activeCollectionFlow(emptyList(), "quizzes") { learningRepo.observeQuizzes() }

    val quizAttempts: StateFlow<List<QuizAttempt>> =
        activeCollectionFlow(emptyList(), "quizAttempts") { learningRepo.observeQuizAttempts(it) }

    val examinations: StateFlow<List<Examination>> =
        activeCollectionFlow(emptyList(), "examinations") { learningRepo.observeExaminations() }

    val examResults: StateFlow<List<ExamResult>> =
        activeCollectionFlow(emptyList(), "results") { learningRepo.observeResults(it) }

    val notices: StateFlow<List<Notice>> =
        activeCollectionFlow(emptyList(), "notices") { learningRepo.observeNotices() }

    val calendarEvents: StateFlow<List<CalendarEvent>> =
        activeCollectionFlow(emptyList(), "calendarEvents") { learningRepo.observeCalendarEvents() }

    val leaveRequests: StateFlow<List<LeaveRequest>> =
        activeCollectionFlow(emptyList(), "leaveRequests") { learningRepo.observeLeaveRequests(it) }

    val teacherFeedback: StateFlow<List<TeacherFeedback>> =
        activeCollectionFlow(emptyList(), "teacherFeedback") { learningRepo.observeTeacherFeedback(it) }

    val notifications: StateFlow<List<AppNotification>> =
        activeCollectionFlow(emptyList(), "notifications") { learningRepo.observeNotifications(it) }

    val auditLogs: StateFlow<List<AuditLog>> =
        activeCollectionFlow(emptyList(), "auditLogs") { learningRepo.observeAuditLogs(it) }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.NE) AppLanguage.EN else AppLanguage.NE
            prefsStore.setLanguage(next)
            if (sessionState.value is AccountSessionState.Authorized) {
                authRepo.updatePreferredLanguage(next.code)
            }
        }
    }

    fun setAdminPreviewRole(role: UserRole?) {
        val authorized = sessionState.value as? AccountSessionState.Authorized ?: return
        if (authorized.user.resolvedRole() == UserRole.ADMIN) {
            _adminPreviewRole.value = role
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    private fun runOnlineMutation(
        offlineErrorMsg: String,
        successMsg: String,
        action: suspend () -> Result<Unit>
    ) {
        if (!isOnline.value) {
            _actionMessage.value = offlineErrorMsg
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = action()
            _isBusy.value = false
            res.onSuccess {
                prefsStore.recordSuccessfulSync()
                _actionMessage.value = successMsg
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Operation failed"
            }
        }
    }

    fun completeFirstAdminSetup(
        schoolNameNe: String,
        schoolNameEn: String,
        address: String,
        phone: String,
        email: String,
        establishedYear: String,
        academicYear: String
    ) = runOnlineMutation(
        "Internet required for initial setup",
        "School administrator setup completed"
    ) {
        authRepo.completeFirstAdminSetup(
            schoolNameNe, schoolNameEn, address, phone, email, establishedYear, academicYear
        )
    }

    fun updateSchoolSettings(settings: SchoolSettings) = runOnlineMutation(
        "Internet required to update settings",
        "School settings saved"
    ) { authRepo.updateSchoolSettings(settings) }

    fun seedDemoData(user: AppUser) = runOnlineMutation(
        "Internet required to load DEMO data",
        "Sample DEMO school data loaded"
    ) { learningRepo.seedDemoSchoolData(user) }

    fun saveClass(
        existingId: String?,
        nameNe: String,
        nameEn: String,
        gradeLevel: Long,
        section: String,
        teacherUid: String,
        teacherName: String,
        academicYear: String
    ) = runOnlineMutation("Internet required", "Class saved") {
        academicRepo.saveClass(existingId, nameNe, nameEn, gradeLevel, section, teacherUid, teacherName, academicYear)
    }

    fun saveSubject(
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
    ) = runOnlineMutation("Internet required", "Subject saved") {
        academicRepo.saveSubject(nameNe, nameEn, code, classId, gradeLevel, teacherUid, teacherName, fullMarks, passMarks, descriptiveOnly)
    }

    fun saveAcademicYear(name: String, startDate: String, endDate: String, active: Boolean) =
        runOnlineMutation("Internet required", "Academic year saved") {
            academicRepo.saveAcademicYear(name, startDate, endDate, active)
        }

    fun saveStaff(fullName: String, designation: String, department: String, phone: String) =
        runOnlineMutation("Internet required", "Staff saved") {
            academicRepo.saveStaff(fullName, designation, department, phone)
        }

    fun saveStudent(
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
    ) = runOnlineMutation("Internet required", "Student record saved") {
        academicRepo.saveStudent(
            existingId, userUid, rollNumber, admissionNo, fullNameNe, fullNameEn,
            schoolClass, guardianName, guardianPhone, parentUids, scholarshipName, scholarshipAmount, status
        )
    }

    fun archiveStudent(studentId: String) = runOnlineMutation("Internet required", "Student archived") {
        academicRepo.archiveStudent(studentId)
    }

    fun linkParentToStudent(student: Student, parentUser: AppUser) =
        runOnlineMutation("Internet required", "Parent linked to student") {
            academicRepo.linkParentToStudent(student, parentUser)
        }

    fun createAuthorizedAccount(
        email: String,
        displayName: String,
        role: UserRole,
        loginId: String,
        assignedClassIds: List<String>,
        assignedSubjects: List<String>,
        linkedStudentIds: List<String>,
        studentDocId: String
    ) = runOnlineMutation("Internet required", "Authorized account created") {
        academicRepo.createAuthorizedAccount(
            email, displayName, role, loginId, assignedClassIds, assignedSubjects, linkedStudentIds, studentDocId
        )
    }

    fun updateUserAssignments(
        targetUid: String,
        role: UserRole,
        assignedClassIds: List<String>,
        assignedSubjects: List<String>,
        active: Boolean
    ) = runOnlineMutation("Internet required", "User permissions updated") {
        academicRepo.updateUserAssignments(targetUid, role, assignedClassIds, assignedSubjects, active)
    }

    fun submitAttendance(
        schoolClass: SchoolClass,
        dateKey: String,
        entries: List<Pair<Student, AttendanceStatus>>,
        markedByName: String,
        actorRole: String
    ) = runOnlineMutation("Internet required to submit attendance", "Attendance confirmed & saved") {
        academicRepo.submitAttendanceBatch(schoolClass, dateKey, entries, markedByName, actorRole)
    }

    fun saveHomework(
        schoolClass: SchoolClass,
        subjectName: String,
        title: String,
        description: String,
        dueDate: String,
        teacherName: String
    ) = runOnlineMutation("Internet required", "Homework assigned") {
        academicRepo.saveHomework(schoolClass, subjectName, title, description, dueDate, teacherName)
    }

    fun saveTimetableEntry(
        schoolClass: SchoolClass,
        dayOfWeek: String,
        periodNumber: Long,
        timeRange: String,
        subjectName: String,
        teacherName: String
    ) = runOnlineMutation("Internet required", "Timetable updated") {
        academicRepo.saveTimetableEntry(schoolClass, dayOfWeek, periodNumber, timeRange, subjectName, teacherName)
    }

    fun saveStudyMaterial(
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
    ) = runOnlineMutation("Internet required", "Study material published") {
        learningRepo.saveStudyMaterial(
            title, description, gradeLevel, subjectName, chapterName,
            resourceType, contentBody, resourceUrl, fileSizeLabel, teacherName
        )
    }

    fun saveQuiz(
        title: String,
        gradeLevel: Long,
        subjectName: String,
        chapterName: String,
        timeLimitMinutes: Long,
        questions: List<QuizQuestion>
    ) = runOnlineMutation("Internet required", "Practice quiz created") {
        learningRepo.saveQuiz(title, gradeLevel, subjectName, chapterName, timeLimitMinutes, questions)
    }

    fun submitQuizAttempt(quiz: Quiz, studentName: String, selectedAnswers: List<Int>, onResult: (Int) -> Unit) {
        if (!isOnline.value) {
            _actionMessage.value = "Internet required to submit quiz score"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = learningRepo.submitQuizAttempt(quiz, studentName, selectedAnswers)
            _isBusy.value = false
            res.onSuccess { score ->
                _actionMessage.value = "Quiz submitted: $score/${quiz.questions.size}"
                onResult(score)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Quiz submission failed"
            }
        }
    }

    fun saveExamination(
        nameNe: String,
        nameEn: String,
        academicYear: String,
        schoolClass: SchoolClass,
        examDateRange: String,
        routineSummary: String,
        published: Boolean
    ) = runOnlineMutation("Internet required", "Examination saved") {
        learningRepo.saveExamination(nameNe, nameEn, academicYear, schoolClass, examDateRange, routineSummary, published)
    }

    fun toggleExamPublished(exam: Examination, published: Boolean) =
        runOnlineMutation("Internet required", if (published) "Results published" else "Results unpublished") {
            learningRepo.toggleExamPublished(exam, published)
        }

    fun saveExamResult(
        exam: Examination,
        student: Student,
        subject: Subject,
        obtainedMarks: Double,
        descriptiveAssessment: String,
        remarks: String,
        settings: SchoolSettings,
        published: Boolean
    ) = runOnlineMutation("Internet required", "Result saved") {
        learningRepo.saveExamResult(
            exam, student, subject, obtainedMarks, descriptiveAssessment,
            remarks, settings.gradingScale, published
        )
    }

    fun publishNotice(
        title: String,
        body: String,
        targetAudience: String,
        priority: String,
        authorName: String
    ) = runOnlineMutation("Internet required", "Notice published") {
        learningRepo.publishNotice(title, body, targetAudience, priority, authorName)
    }

    fun saveCalendarEvent(
        title: String,
        description: String,
        dateBs: String,
        dateAd: String,
        category: String
    ) = runOnlineMutation("Internet required", "Calendar event added") {
        learningRepo.saveCalendarEvent(title, description, dateBs, dateAd, category)
    }

    fun submitLeaveRequest(
        student: Student,
        parentName: String,
        fromDate: String,
        toDate: String,
        reason: String
    ) = runOnlineMutation("Internet required", "Leave request submitted") {
        learningRepo.submitLeaveRequest(student, parentName, fromDate, toDate, reason)
    }

    fun reviewLeaveRequest(requestId: String, status: String, note: String) =
        runOnlineMutation("Internet required", "Leave request updated") {
            learningRepo.reviewLeaveRequest(requestId, status, note)
        }

    fun sendFeedbackOrInquiry(student: Student, senderName: String, category: String, message: String) =
        runOnlineMutation("Internet required", "Message sent") {
            learningRepo.sendFeedbackOrInquiry(student, senderName, category, message)
        }

    fun markNotificationRead(notif: AppNotification) {
        viewModelScope.launch {
            learningRepo.markNotificationRead(notif)
        }
    }

    fun downloadMaterialOffline(material: StudyMaterial) {
        viewModelScope.launch {
            prefsStore.saveOfflineMaterial(material)
            _actionMessage.value = "Saved for offline reading"
        }
    }

    fun removeMaterialOffline(materialId: String) {
        viewModelScope.launch {
            prefsStore.removeOfflineMaterial(materialId)
            _actionMessage.value = "Removed from offline library"
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "SchoolViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
