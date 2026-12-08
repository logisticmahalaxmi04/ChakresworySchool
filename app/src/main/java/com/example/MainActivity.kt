package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.NetworkMonitor
import com.example.data.local.PreferencesAndOfflineStore
import com.example.data.model.UserRole
import com.example.data.remote.AcademicRepository
import com.example.data.remote.AccountSessionState
import com.example.data.remote.AuthProfileRepository
import com.example.data.remote.LearningAndExamRepository
import com.example.localization.AppLanguage
import com.example.ui.admin.AdminDashboard
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.FirstAdminSetupScreen
import com.example.ui.auth.PendingAuthorizationScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.ConnectivitySyncBanner
import com.example.ui.components.SchoolTopBar
import com.example.ui.parent.ParentDashboard
import com.example.ui.shared.NotificationsScreen
import com.example.ui.student.StudentDashboard
import com.example.ui.teacher.TeacherDashboard
import com.example.ui.theme.ChakresworySchoolTheme
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.OnGoldContainer
import com.example.viewmodel.SchoolViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChakresworySchoolTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val prefsStore = remember(context) { PreferencesAndOfflineStore(context.applicationContext) }
    val networkMonitor = remember(context) { NetworkMonitor(context.applicationContext) }
    val language by prefsStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.NE)
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()
    val offlineMaterials by prefsStore.offlineMaterialsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    DisposableEffect(Unit) {
        onDispose { networkMonitor.unregister() }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = language,
            isOnline = isOnline,
            offlineMaterials = offlineMaterials,
            onToggleLanguage = {
                scope.launch {
                    prefsStore.setLanguage(
                        if (language == AppLanguage.NE) AppLanguage.EN else AppLanguage.NE
                    )
                }
            },
            onAuthSuccess = {
                currentUser = auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val schoolViewModel: SchoolViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        SchoolViewModel(
                            currentUserId = uid,
                            authRepo = AuthProfileRepository(db),
                            academicRepo = AcademicRepository(db),
                            learningRepo = LearningAndExamRepository(db),
                            prefsStore = PreferencesAndOfflineStore(app),
                            networkMonitor = NetworkMonitor(app)
                        )
                    }
                }
            )
            AuthenticatedSchoolApp(
                uid = uid,
                viewModel = schoolViewModel
            )
        }
    }
}

@Composable
private fun AuthenticatedSchoolApp(
    uid: String,
    viewModel: SchoolViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val lastSync by viewModel.lastSyncEpochMs.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val adminPreviewRole by viewModel.adminPreviewRole.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    val performSignOut = {
        signOutUser(credentialManager, scope)
    }

    when (val state = sessionState) {
        AccountSessionState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        AccountSessionState.NeedsFirstAdminSetup -> {
            FirstAdminSetupScreen(
                language = language,
                isBusy = isBusy,
                errorMessage = actionMessage,
                onCompleteSetup = { ne, en, addr, ph, em, est, yr ->
                    viewModel.completeFirstAdminSetup(ne, en, addr, ph, em, est, yr)
                },
                onSignOut = performSignOut
            )
        }

        is AccountSessionState.PendingAuthorization -> {
            PendingAuthorizationScreen(
                language = language,
                email = state.email,
                displayName = state.displayName,
                isBusy = isBusy,
                onRefresh = { viewModel.bootstrapAccount() },
                onSignOut = performSignOut
            )
        }

        is AccountSessionState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { viewModel.bootstrapAccount() }) { Text("Retry") }
                    TextButton(onClick = performSignOut) { Text("Sign Out") }
                }
            }
        }

        is AccountSessionState.Authorized -> {
            val user = state.user
            val settings = state.settings
            val actualRole = user.resolvedRole()
            val effectiveRole = if (actualRole == UserRole.ADMIN && adminPreviewRole != null) {
                adminPreviewRole!!
            } else {
                actualRole
            }

            val classes by viewModel.classes.collectAsStateWithLifecycle()
            val subjects by viewModel.subjects.collectAsStateWithLifecycle()
            val academicYears by viewModel.academicYears.collectAsStateWithLifecycle()
            val staffMembers by viewModel.staffMembers.collectAsStateWithLifecycle()
            val authorizedAccounts by viewModel.authorizedAccounts.collectAsStateWithLifecycle()
            val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
            val students by viewModel.students.collectAsStateWithLifecycle()
            val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
            val homework by viewModel.homeworkList.collectAsStateWithLifecycle()
            val timetable by viewModel.timetableEntries.collectAsStateWithLifecycle()
            val studyMaterials by viewModel.studyMaterials.collectAsStateWithLifecycle()
            val offlineMaterials by viewModel.offlineMaterials.collectAsStateWithLifecycle()
            val quizzes by viewModel.quizzes.collectAsStateWithLifecycle()
            val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
            val examinations by viewModel.examinations.collectAsStateWithLifecycle()
            val results by viewModel.examResults.collectAsStateWithLifecycle()
            val notices by viewModel.notices.collectAsStateWithLifecycle()
            val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
            val leaveRequests by viewModel.leaveRequests.collectAsStateWithLifecycle()
            val feedbackList by viewModel.teacherFeedback.collectAsStateWithLifecycle()
            val notifications by viewModel.notifications.collectAsStateWithLifecycle()
            val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

            var showNotifications by remember { mutableStateOf(false) }
            val unreadCount = notifications.count { uid !in it.readByUids }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        SchoolTopBar(
                            language = language,
                            user = user,
                            activeRole = effectiveRole,
                            unreadNotificationCount = unreadCount,
                            canGoBack = showNotifications,
                            onBack = { showNotifications = false },
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onOpenNotifications = { showNotifications = !showNotifications },
                            onSignOut = performSignOut
                        )
                        ConnectivitySyncBanner(
                            isOnline = isOnline,
                            lastSyncEpochMs = lastSync,
                            language = language
                        )
                        if (actualRole == UserRole.ADMIN && adminPreviewRole != null) {
                            BackHandler { viewModel.setAdminPreviewRole(null) }
                            Surface(color = GoldSoftContainer, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "ADMIN PREVIEW: ${adminPreviewRole!!.labelEn}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnGoldContainer
                                    )
                                    TextButton(onClick = { viewModel.setAdminPreviewRole(null) }) {
                                        Text("Exit Preview")
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (showNotifications) {
                        NotificationsScreen(
                            language = language,
                            currentUid = uid,
                            notifications = notifications,
                            onMarkRead = { viewModel.markNotificationRead(it) },
                            onBack = { showNotifications = false }
                        )
                    } else {
                        when (effectiveRole) {
                            UserRole.STUDENT -> StudentDashboard(
                                language = language,
                                isOnline = isOnline,
                                user = user,
                                studentProfile = students.firstOrNull { it.userUid == uid || it.id == user.studentDocId } ?: students.firstOrNull(),
                                classes = classes,
                                timetable = timetable,
                                homework = homework,
                                studyMaterials = studyMaterials,
                                offlineMaterials = offlineMaterials,
                                quizzes = quizzes,
                                quizAttempts = quizAttempts,
                                examinations = examinations,
                                results = results,
                                attendance = attendance,
                                notices = notices,
                                calendarEvents = calendarEvents,
                                feedbackList = feedbackList,
                                onDownloadOffline = { viewModel.downloadMaterialOffline(it) },
                                onRemoveOffline = { viewModel.removeMaterialOffline(it) },
                                onSubmitQuizAttempt = { q, name, ans, cb -> viewModel.submitQuizAttempt(q, name, ans, cb) }
                            )

                            UserRole.PARENT -> ParentDashboard(
                                language = language,
                                user = user,
                                settings = settings,
                                linkedChildren = students,
                                attendance = attendance,
                                results = results,
                                homework = homework,
                                feedbackList = feedbackList,
                                leaveRequests = leaveRequests,
                                notices = notices,
                                calendarEvents = calendarEvents,
                                onSubmitLeaveRequest = { stu, pName, from, to, reason ->
                                    viewModel.submitLeaveRequest(stu, pName, from, to, reason)
                                },
                                onSendParentInquiry = { stu, pName, cat, msg ->
                                    viewModel.sendFeedbackOrInquiry(stu, pName, cat, msg)
                                }
                            )

                            UserRole.TEACHER -> TeacherDashboard(
                                language = language,
                                user = user,
                                settings = settings,
                                classes = classes,
                                subjects = subjects,
                                students = students,
                                attendanceRecords = attendance,
                                homeworkList = homework,
                                timetable = timetable,
                                examinations = examinations,
                                results = results,
                                leaveRequests = leaveRequests,
                                feedbackList = feedbackList,
                                notices = notices,
                                calendarEvents = calendarEvents,
                                onConfirmAttendance = { sc, date, entries ->
                                    viewModel.submitAttendance(sc, date, entries, user.displayName, user.role)
                                },
                                onSaveHomework = { sc, sub, title, desc, due, tName ->
                                    viewModel.saveHomework(sc, sub, title, desc, due, tName)
                                },
                                onSaveStudyMaterial = { t, d, g, sub, ch, rt, body, url, sz, tName ->
                                    viewModel.saveStudyMaterial(t, d, g, sub, ch, rt, body, url, sz, tName)
                                },
                                onSaveQuiz = { t, g, sub, ch, mins, qs ->
                                    viewModel.saveQuiz(t, g, sub, ch, mins, qs)
                                },
                                onSaveExamResult = { ex, stu, sub, marks, desc, rem, cfg, pub ->
                                    viewModel.saveExamResult(ex, stu, sub, marks, desc, rem, cfg, pub)
                                },
                                onReviewLeave = { id, status, note ->
                                    viewModel.reviewLeaveRequest(id, status, note)
                                },
                                onSendFeedback = { stu, tName, cat, msg ->
                                    viewModel.sendFeedbackOrInquiry(stu, tName, cat, msg)
                                },
                                onPublishNotice = { t, b, aud, pri, aName ->
                                    viewModel.publishNotice(t, b, aud, pri, aName)
                                }
                            )

                            UserRole.ADMIN -> AdminDashboard(
                                language = language,
                                user = user,
                                settings = settings,
                                classes = classes,
                                subjects = subjects,
                                academicYears = academicYears,
                                students = students,
                                users = allUsers,
                                authorizedAccounts = authorizedAccounts,
                                staffMembers = staffMembers,
                                attendanceRecords = attendance,
                                homeworkList = homework,
                                examinations = examinations,
                                results = results,
                                notices = notices,
                                calendarEvents = calendarEvents,
                                leaveRequests = leaveRequests,
                                auditLogs = auditLogs,
                                onSeedDemoData = { viewModel.seedDemoData(user) },
                                onPreviewRole = { viewModel.setAdminPreviewRole(it) },
                                onSaveClass = { id, ne, en, g, sec, tUid, tName, yr ->
                                    viewModel.saveClass(id, ne, en, g, sec, tUid, tName, yr)
                                },
                                onSaveSubject = { ne, en, code, cId, g, tUid, tName, full, pass, desc ->
                                    viewModel.saveSubject(ne, en, code, cId, g, tUid, tName, full, pass, desc)
                                },
                                onSaveAcademicYear = { n, s, e, a -> viewModel.saveAcademicYear(n, s, e, a) },
                                onSaveStaff = { n, d, dep, ph -> viewModel.saveStaff(n, d, dep, ph) },
                                onSaveStudent = { id, uUid, roll, adm, ne, en, sc, gName, gPh, pUids, schN, schA ->
                                    viewModel.saveStudent(id, uUid, roll, adm, ne, en, sc, gName, gPh, pUids, schN, schA)
                                },
                                onArchiveStudent = { viewModel.archiveStudent(it) },
                                onLinkParent = { stu, par -> viewModel.linkParentToStudent(stu, par) },
                                onCreateAuthorizedAccount = { em, name, r, lid, cIds, subs, sIds, sDoc ->
                                    viewModel.createAuthorizedAccount(em, name, r, lid, cIds, subs, sIds, sDoc)
                                },
                                onUpdateUserAssignments = { tUid, r, cIds, subs, act ->
                                    viewModel.updateUserAssignments(tUid, r, cIds, subs, act)
                                },
                                onSaveExamination = { ne, en, yr, sc, dr, rt, pub ->
                                    viewModel.saveExamination(ne, en, yr, sc, dr, rt, pub)
                                },
                                onToggleExamPublished = { ex, pub -> viewModel.toggleExamPublished(ex, pub) },
                                onSaveExamResult = { ex, stu, sub, marks, desc, rem, cfg, pub ->
                                    viewModel.saveExamResult(ex, stu, sub, marks, desc, rem, cfg, pub)
                                },
                                onPublishNotice = { t, b, aud, pri, aName ->
                                    viewModel.publishNotice(t, b, aud, pri, aName)
                                },
                                onSaveCalendarEvent = { t, d, bs, ad, cat ->
                                    viewModel.saveCalendarEvent(t, d, bs, ad, cat)
                                },
                                onReviewLeave = { id, st, note -> viewModel.reviewLeaveRequest(id, st, note) },
                                onUpdateSchoolSettings = { viewModel.updateSchoolSettings(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}
