package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicYear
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
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.data.model.UserRole
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.localization.gradeLabel
import com.example.ui.components.DemoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatSummaryCard
import com.example.ui.shared.CalendarEventCard
import com.example.ui.shared.NoticeCard
import com.example.ui.teacher.MarksEntrySection

@Composable
fun AdminDashboard(
    language: AppLanguage,
    user: AppUser,
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    academicYears: List<AcademicYear>,
    students: List<Student>,
    users: List<AppUser>,
    authorizedAccounts: List<AuthorizedAccount>,
    staffMembers: List<StaffMember>,
    attendanceRecords: List<AttendanceRecord>,
    homeworkList: List<Homework>,
    examinations: List<Examination>,
    results: List<ExamResult>,
    notices: List<Notice>,
    calendarEvents: List<CalendarEvent>,
    leaveRequests: List<LeaveRequest>,
    auditLogs: List<AuditLog>,
    onSeedDemoData: () -> Unit,
    onPreviewRole: (UserRole) -> Unit,
    onSaveClass: (String?, String, String, Long, String, String, String, String) -> Unit,
    onSaveSubject: (String, String, String, String, Long, String, String, Long, Long, Boolean) -> Unit,
    onSaveAcademicYear: (String, String, String, Boolean) -> Unit,
    onSaveStaff: (String, String, String, String) -> Unit,
    onSaveStudent: (String?, String, String, String, String, String, SchoolClass, String, String, List<String>, String, Long) -> Unit,
    onArchiveStudent: (String) -> Unit,
    onLinkParent: (Student, AppUser) -> Unit,
    onCreateAuthorizedAccount: (String, String, UserRole, String, List<String>, List<String>, List<String>, String) -> Unit,
    onUpdateUserAssignments: (String, UserRole, List<String>, List<String>, Boolean) -> Unit,
    onSaveExamination: (String, String, String, SchoolClass, String, String, Boolean) -> Unit,
    onToggleExamPublished: (Examination, Boolean) -> Unit,
    onSaveExamResult: (Examination, Student, Subject, Double, String, String, SchoolSettings, Boolean) -> Unit,
    onPublishNotice: (String, String, String, String, String) -> Unit,
    onSaveCalendarEvent: (String, String, String, String, String) -> Unit,
    onReviewLeave: (String, String, String) -> Unit,
    onUpdateSchoolSettings: (SchoolSettings) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = strings.adminOverview) },
                    label = { Text(strings.tabHome) },
                    modifier = Modifier.testTag("admin_nav_overview")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Group, contentDescription = strings.tabPeople) },
                    label = { Text(strings.tabPeople) },
                    modifier = Modifier.testTag("admin_nav_people")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.School, contentDescription = strings.tabAcademics) },
                    label = { Text(strings.tabExams) },
                    modifier = Modifier.testTag("admin_nav_academics")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Campaign, contentDescription = strings.tabNotices) },
                    label = { Text(strings.tabNotices) },
                    modifier = Modifier.testTag("admin_nav_notices")
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = strings.tabSettings) },
                    label = { Text(strings.tabSettings) },
                    modifier = Modifier.testTag("admin_nav_settings")
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> AdminOverviewTab(
                    language = language,
                    settings = settings,
                    studentsCount = students.size,
                    classesCount = classes.size,
                    teachersCount = users.count { it.resolvedRole() == UserRole.TEACHER },
                    pendingLeavesCount = leaveRequests.count { it.status == "PENDING" },
                    attendanceRecords = attendanceRecords,
                    onSeedDemoData = onSeedDemoData,
                    onPreviewRole = onPreviewRole,
                    onJumpToTab = { selectedTab = it }
                )

                1 -> AdminPeopleAndAccountsTab(
                    language = language,
                    classes = classes,
                    students = students,
                    users = users,
                    authorizedAccounts = authorizedAccounts,
                    staffMembers = staffMembers,
                    onSaveStudent = onSaveStudent,
                    onArchiveStudent = onArchiveStudent,
                    onLinkParent = onLinkParent,
                    onCreateAuthorizedAccount = onCreateAuthorizedAccount,
                    onUpdateUserAssignments = onUpdateUserAssignments,
                    onSaveStaff = onSaveStaff
                )

                2 -> AdminAcademicsAndExamsTab(
                    language = language,
                    settings = settings,
                    classes = classes,
                    subjects = subjects,
                    students = students,
                    examinations = examinations,
                    results = results,
                    homeworkCount = homeworkList.size,
                    onSaveClass = onSaveClass,
                    onSaveSubject = onSaveSubject,
                    onSaveExamination = onSaveExamination,
                    onToggleExamPublished = onToggleExamPublished,
                    onSaveExamResult = onSaveExamResult
                )

                3 -> AdminNoticesCalendarLeavesTab(
                    language = language,
                    user = user,
                    notices = notices,
                    calendarEvents = calendarEvents,
                    leaveRequests = leaveRequests,
                    onPublishNotice = onPublishNotice,
                    onSaveCalendarEvent = onSaveCalendarEvent,
                    onReviewLeave = onReviewLeave
                )

                4 -> AdminReportsAndSettingsTab(
                    language = language,
                    settings = settings,
                    classes = classes,
                    subjects = subjects,
                    students = students,
                    attendance = attendanceRecords,
                    results = results,
                    academicYears = academicYears,
                    auditLogs = auditLogs,
                    onUpdateSchoolSettings = onUpdateSchoolSettings,
                    onSaveAcademicYear = onSaveAcademicYear
                )
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    language: AppLanguage,
    settings: SchoolSettings,
    studentsCount: Int,
    classesCount: Int,
    teachersCount: Int,
    pendingLeavesCount: Int,
    attendanceRecords: List<AttendanceRecord>,
    onSeedDemoData: () -> Unit,
    onPreviewRole: (UserRole) -> Unit,
    onJumpToTab: (Int) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    val present = attendanceRecords.count { it.resolvedStatus() == AttendanceStatus.PRESENT }
    val pct = if (attendanceRecords.isEmpty()) 0 else (present * 100 / attendanceRecords.size)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(settings.schoolNameNe, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${settings.schoolNameEn} • ${settings.currentAcademicYear}", style = MaterialTheme.typography.bodyMedium)
                    if (settings.address.isNotBlank()) {
                        Text(settings.address, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatSummaryCard(strings.studentMgmt, studentsCount.toString(), Icons.Default.People, modifier = Modifier.weight(1f))
                StatSummaryCard(strings.classSectionMgmt, classesCount.toString(), Icons.Default.Class, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatSummaryCard(strings.tabAttendance, "$pct%", Icons.Default.FactCheck, modifier = Modifier.weight(1f))
                StatSummaryCard(strings.leaveRequests, "$pendingLeavesCount ($teachersCount T)", Icons.Default.EventAvailable, modifier = Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isNepali) "परीक्षण / प्रदर्शनका लागि नमूना डेटा (DEMO)"
                            else "Optional Sample School Data (Clearly Marked DEMO)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onSeedDemoData,
                        modifier = Modifier.fillMaxWidth().testTag("seed_demo_data_button")
                    ) {
                        Text(strings.seedDemoData)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Preview, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isNepali) "भूमिका पूर्वावलोकन (Admin Preview)" else "Preview Role Dashboards (Admin Only)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onPreviewRole(UserRole.STUDENT) }, modifier = Modifier.weight(1f)) { Text("Student") }
                        OutlinedButton(onClick = { onPreviewRole(UserRole.PARENT) }, modifier = Modifier.weight(1f)) { Text("Parent") }
                        OutlinedButton(onClick = { onPreviewRole(UserRole.TEACHER) }, modifier = Modifier.weight(1f)) { Text("Teacher") }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { onJumpToTab(1) }, modifier = Modifier.weight(1f)) { Text(strings.tabPeople) }
                Button(onClick = { onJumpToTab(2) }, modifier = Modifier.weight(1f)) { Text(strings.tabExams) }
                Button(onClick = { onJumpToTab(4) }, modifier = Modifier.weight(1f)) { Text(strings.tabReports) }
            }
        }
    }
}

@Composable
private fun AdminAcademicsAndExamsTab(
    language: AppLanguage,
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    students: List<Student>,
    examinations: List<Examination>,
    results: List<ExamResult>,
    homeworkCount: Int,
    onSaveClass: (String?, String, String, Long, String, String, String, String) -> Unit,
    onSaveSubject: (String, String, String, String, Long, String, String, Long, Long, Boolean) -> Unit,
    onSaveExamination: (String, String, String, SchoolClass, String, String, Boolean) -> Unit,
    onToggleExamPublished: (Examination, Boolean) -> Unit,
    onSaveExamResult: (Examination, Student, Subject, Double, String, String, SchoolSettings, Boolean) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var gradeLevel by remember { mutableLongStateOf(0L) }
    var classNameNe by remember { mutableStateOf("बालविकास (ECD)") }
    var classNameEn by remember { mutableStateOf("ECD") }
    var section by remember { mutableStateOf("A") }

    var selectedClass by remember(classes) { mutableStateOf(classes.firstOrNull()) }
    var subNameNe by remember { mutableStateOf("") }
    var subNameEn by remember { mutableStateOf("") }
    var subCode by remember { mutableStateOf("") }
    var subFullMarks by remember { mutableStateOf("100") }
    var subPassMarks by remember { mutableStateOf("40") }
    var subDescriptive by remember { mutableStateOf(false) }

    var examNameNe by remember { mutableStateOf("") }
    var examNameEn by remember { mutableStateOf("") }
    var examDateRange by remember { mutableStateOf("") }
    var examRoutine by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.classSectionMgmt)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((0L..10L).toList()) { g ->
                            FilterChip(
                                selected = gradeLevel == g,
                                onClick = {
                                    gradeLevel = g
                                    classNameNe = if (g == 0L) "बालविकास (ECD)" else "कक्षा $g"
                                    classNameEn = if (g == 0L) "ECD" else "Grade $g"
                                },
                                label = { Text(gradeLabel(g, isNepali)) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = classNameNe, onValueChange = { classNameNe = it }, label = { Text("Class (NE)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = classNameEn, onValueChange = { classNameEn = it }, label = { Text("Class (EN)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Sec") }, modifier = Modifier.width(72.dp), singleLine = true)
                    }
                    Button(
                        onClick = { onSaveClass(null, classNameNe, classNameEn, gradeLevel, section, "", "", settings.currentAcademicYear) },
                        modifier = Modifier.fillMaxWidth().testTag("save_class_button")
                    ) { Text(strings.save) }
                    Text("Configured Classes: ${classes.size} • Homework items: $homeworkCount", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.subjectMgmt)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(classes, key = { it.id }) { sc ->
                            FilterChip(selected = selectedClass?.id == sc.id, onClick = { selectedClass = sc }, label = { Text(sc.displayName(isNepali)) })
                        }
                    }
                    OutlinedTextField(value = subNameNe, onValueChange = { subNameNe = it }, label = { Text("Subject Name (NE)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = subNameEn, onValueChange = { subNameEn = it }, label = { Text("Subject Name (EN)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subCode, onValueChange = { subCode = it }, label = { Text("Code") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = subFullMarks, onValueChange = { subFullMarks = it }, label = { Text("Full") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = subPassMarks, onValueChange = { subPassMarks = it }, label = { Text("Pass") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Descriptive Assessment (ECD/Early Grades)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = subDescriptive, onCheckedChange = { subDescriptive = it })
                    }
                    Button(
                        onClick = {
                            val sc = selectedClass ?: return@Button
                            onSaveSubject(
                                subNameNe, subNameEn, subCode, sc.id, sc.gradeLevel, "", "",
                                subFullMarks.toLongOrNull() ?: 100L, subPassMarks.toLongOrNull() ?: 40L, subDescriptive
                            )
                            subNameNe = ""; subNameEn = ""; subCode = ""
                        },
                        enabled = selectedClass != null && subNameEn.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.save) }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.examMgmt)
                    OutlinedTextField(value = examNameNe, onValueChange = { examNameNe = it }, label = { Text("Exam Name (NE)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = examNameEn, onValueChange = { examNameEn = it }, label = { Text("Exam Name (EN)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = examDateRange, onValueChange = { examDateRange = it }, label = { Text("Date Range") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = examRoutine, onValueChange = { examRoutine = it }, label = { Text("Routine Summary") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Button(
                        onClick = {
                            val sc = selectedClass ?: return@Button
                            onSaveExamination(examNameNe, examNameEn, settings.currentAcademicYear, sc, examDateRange, examRoutine, false)
                            examNameNe = ""; examNameEn = ""; examDateRange = ""; examRoutine = ""
                        },
                        enabled = selectedClass != null && examNameEn.isNotBlank() && examRoutine.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.save) }
                }
            }
        }

        items(examinations, key = { it.id }) { ex ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(ex.displayName(isNepali), fontWeight = FontWeight.Bold)
                            DemoBadge(ex.demo)
                        }
                        Text("${ex.className} • ${ex.examDateRange}", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onToggleExamPublished(ex, !ex.published) }) {
                        Text(if (ex.published) "Unpublish" else "Publish")
                    }
                }
            }
        }

        item {
            MarksEntrySection(
                language = language,
                settings = settings,
                classes = classes,
                subjects = subjects,
                examinations = examinations,
                students = students,
                onSaveExamResult = onSaveExamResult
            )
            Text("Total Result Rows: ${results.size}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun AdminNoticesCalendarLeavesTab(
    language: AppLanguage,
    user: AppUser,
    notices: List<Notice>,
    calendarEvents: List<CalendarEvent>,
    leaveRequests: List<LeaveRequest>,
    onPublishNotice: (String, String, String, String, String) -> Unit,
    onSaveCalendarEvent: (String, String, String, String, String) -> Unit,
    onReviewLeave: (String, String, String) -> Unit
) {
    val strings = AppStrings.get(language)
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }
    var noticeAudience by remember { mutableStateOf("ALL") }
    var noticePriority by remember { mutableStateOf("NORMAL") }

    var evTitle by remember { mutableStateOf("") }
    var evDesc by remember { mutableStateOf("") }
    var evBs by remember { mutableStateOf("") }
    var evCat by remember { mutableStateOf("EVENT") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.noticeMgmt)
                    OutlinedTextField(value = noticeTitle, onValueChange = { noticeTitle = it }, label = { Text("Notice Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = noticeBody, onValueChange = { noticeBody = it }, label = { Text("Notice Body") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("ALL", "STUDENTS", "PARENTS", "TEACHERS")) { aud ->
                            FilterChip(selected = noticeAudience == aud, onClick = { noticeAudience = aud }, label = { Text(aud) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NORMAL", "URGENT").forEach { p ->
                            FilterChip(selected = noticePriority == p, onClick = { noticePriority = p }, label = { Text(p) })
                        }
                    }
                    Button(
                        onClick = {
                            onPublishNotice(noticeTitle, noticeBody, noticeAudience, noticePriority, user.displayName)
                            noticeTitle = ""; noticeBody = ""
                        },
                        enabled = noticeTitle.isNotBlank() && noticeBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("publish_notice_button")
                    ) { Text(strings.submit) }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.calendarMgmt)
                    OutlinedTextField(value = evTitle, onValueChange = { evTitle = it }, label = { Text("Event Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = evDesc, onValueChange = { evDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = evBs, onValueChange = { evBs = it }, label = { Text("Nepali Date (BS e.g. 2083-09-01)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("EVENT", "HOLIDAY", "EXAM", "PTM")) { c ->
                            FilterChip(selected = evCat == c, onClick = { evCat = c }, label = { Text(c) })
                        }
                    }
                    Button(
                        onClick = {
                            onSaveCalendarEvent(evTitle, evDesc, evBs, evBs, evCat)
                            evTitle = ""; evDesc = ""; evBs = ""
                        },
                        enabled = evTitle.isNotBlank() && evBs.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.add) }
                }
            }
        }

        item { SectionHeader(title = strings.leaveRequests) }
        items(leaveRequests, key = { it.id }) { req ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${req.studentName} (${req.className}) • ${req.status}", fontWeight = FontWeight.Bold)
                    Text("${req.fromDate} - ${req.toDate}: ${req.reason}", style = MaterialTheme.typography.bodySmall)
                    if (req.status == "PENDING") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onReviewLeave(req.id, "APPROVED", "Approved by Admin") }, modifier = Modifier.weight(1f)) { Text("Approve") }
                            OutlinedButton(onClick = { onReviewLeave(req.id, "REJECTED", "Rejected by Admin") }, modifier = Modifier.weight(1f)) { Text("Reject") }
                        }
                    }
                }
            }
        }

        items(notices, key = { it.id }) { NoticeCard(it) }
        items(calendarEvents, key = { it.id }) { CalendarEventCard(it) }
    }
}
