package com.example.ui.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUser
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CalendarEvent
import com.example.data.model.ExamResult
import com.example.data.model.Examination
import com.example.data.model.Homework
import com.example.data.model.Notice
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudyMaterial
import com.example.data.model.TeacherFeedback
import com.example.data.model.TimetableEntry
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.localization.gradeLabel
import com.example.ui.components.DemoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ModuleTileCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatSummaryCard
import com.example.ui.shared.NoticesAndCalendarView
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

enum class StudentSubScreen {
    NONE, PROFILE, TIMETABLE, HOMEWORK, EXAMS, RESULTS, ATTENDANCE, PROGRESS_AND_ACHIEVEMENTS
}

@Composable
fun StudentDashboard(
    language: AppLanguage,
    isOnline: Boolean,
    user: AppUser,
    studentProfile: Student?,
    classes: List<SchoolClass>,
    timetable: List<TimetableEntry>,
    homework: List<Homework>,
    studyMaterials: List<StudyMaterial>,
    offlineMaterials: List<StudyMaterial>,
    quizzes: List<Quiz>,
    quizAttempts: List<QuizAttempt>,
    examinations: List<Examination>,
    results: List<ExamResult>,
    attendance: List<AttendanceRecord>,
    notices: List<Notice>,
    calendarEvents: List<CalendarEvent>,
    feedbackList: List<TeacherFeedback>,
    onDownloadOffline: (StudyMaterial) -> Unit,
    onRemoveOffline: (String) -> Unit,
    onSubmitQuizAttempt: (Quiz, String, List<Int>, (Int) -> Unit) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedTab by remember { mutableIntStateOf(0) }
    var subScreen by remember { mutableStateOf(StudentSubScreen.NONE) }

    val myClass = classes.firstOrNull { it.id == studentProfile?.classId }
    val myHomework = remember(homework, studentProfile) {
        if (studentProfile == null) homework else homework.filter { it.classId == studentProfile.classId }
    }
    val myTimetable = remember(timetable, studentProfile) {
        if (studentProfile == null) timetable else timetable.filter { it.classId == studentProfile.classId }
    }
    val presentCount = attendance.count { it.resolvedStatus() == AttendanceStatus.PRESENT }
    val attendancePct = if (attendance.isEmpty()) 0 else (presentCount * 100 / attendance.size)

    if (subScreen != StudentSubScreen.NONE) {
        BackHandler { subScreen = StudentSubScreen.NONE }
        StudentSubScreenHost(
            subScreen = subScreen,
            language = language,
            user = user,
            student = studentProfile,
            schoolClass = myClass,
            timetable = myTimetable,
            homework = myHomework,
            examinations = examinations,
            results = results,
            attendance = attendance,
            quizAttempts = quizAttempts,
            feedbackList = feedbackList
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = strings.tabHome) },
                    label = { Text(strings.tabHome) },
                    modifier = Modifier.testTag("student_nav_home")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.School, contentDescription = strings.tabAcademics) },
                    label = { Text(strings.tabAcademics) },
                    modifier = Modifier.testTag("student_nav_academics")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.AutoStories, contentDescription = strings.tabLibrary) },
                    label = { Text(strings.tabLibrary) },
                    modifier = Modifier.testTag("student_nav_library")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Campaign, contentDescription = strings.tabNotices) },
                    label = { Text(strings.tabNotices) },
                    modifier = Modifier.testTag("student_nav_notices")
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = studentProfile?.displayName(isNepali) ?: user.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = studentProfile?.let { "${it.className} • Roll ${it.rollNumber} • ${it.admissionNo}" }
                                    ?: "${strings.myClass} (${user.loginId})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatSummaryCard(
                            title = strings.attendanceHistory,
                            value = "$attendancePct%",
                            icon = Icons.Default.FactCheck,
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            title = strings.homework,
                            value = myHomework.size.toString(),
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item { SectionHeader(title = if (isNepali) "विद्यार्थी सेवाहरू" else "Student Modules") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModuleTileCard(strings.studentProfile, strings.myClass, Icons.Default.Badge, { subScreen = StudentSubScreen.PROFILE }, "stu_mod_profile")
                        ModuleTileCard(strings.dailyTimetable, "${myTimetable.size} periods", Icons.Default.Schedule, { subScreen = StudentSubScreen.TIMETABLE }, "stu_mod_timetable")
                        ModuleTileCard(strings.homework, "${myHomework.size} active", Icons.AutoMirrored.Filled.Assignment, { subScreen = StudentSubScreen.HOMEWORK }, "stu_mod_homework")
                        ModuleTileCard(strings.examRoutine, "${examinations.size} exams", Icons.Default.CalendarToday, { subScreen = StudentSubScreen.EXAMS }, "stu_mod_exams")
                        ModuleTileCard(strings.examResults, "${results.size} published", Icons.Default.Grading, { subScreen = StudentSubScreen.RESULTS }, "stu_mod_results")
                        ModuleTileCard(strings.attendanceHistory, "$presentCount/${attendance.size} present", Icons.Default.FactCheck, { subScreen = StudentSubScreen.ATTENDANCE }, "stu_mod_attendance")
                        ModuleTileCard("${strings.learningProgress} & ${strings.studentAchievements}", "${quizAttempts.size} quizzes • ${feedbackList.size} remarks", Icons.Default.EmojiEvents, { subScreen = StudentSubScreen.PROGRESS_AND_ACHIEVEMENTS }, "stu_mod_progress")
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { SectionHeader(title = strings.homework) }
                if (myHomework.isEmpty()) {
                    item { EmptyStateCard(Icons.AutoMirrored.Filled.Assignment, strings.noData) }
                } else {
                    items(myHomework, key = { it.id }) { hw -> HomeworkCard(hw) }
                }
                item { SectionHeader(title = strings.examResults) }
                if (results.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.Grading, strings.noData) }
                } else {
                    items(results, key = { it.id }) { res -> ExamResultCard(res) }
                }
            }

            2 -> Column(modifier = Modifier.padding(innerPadding)) {
                StudyLibraryScreen(
                    language = language,
                    isOnline = isOnline,
                    onlineMaterials = studyMaterials,
                    offlineMaterials = offlineMaterials,
                    quizzes = quizzes,
                    quizAttempts = quizAttempts,
                    currentUser = user,
                    onDownloadOffline = onDownloadOffline,
                    onRemoveOffline = onRemoveOffline,
                    onSubmitQuizAttempt = onSubmitQuizAttempt
                )
            }

            3 -> Column(modifier = Modifier.padding(innerPadding)) {
                NoticesAndCalendarView(
                    language = language,
                    notices = notices,
                    calendarEvents = calendarEvents
                )
            }
        }
    }
}

@Composable
private fun StudentSubScreenHost(
    subScreen: StudentSubScreen,
    language: AppLanguage,
    user: AppUser,
    student: Student?,
    schoolClass: SchoolClass?,
    timetable: List<TimetableEntry>,
    homework: List<Homework>,
    examinations: List<Examination>,
    results: List<ExamResult>,
    attendance: List<AttendanceRecord>,
    quizAttempts: List<QuizAttempt>,
    feedbackList: List<TeacherFeedback>
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedDay by remember { mutableStateOf("SUN") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (subScreen) {
            StudentSubScreen.PROFILE -> {
                item { SectionHeader(title = strings.studentProfile) }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(student?.displayName(isNepali) ?: user.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Login ID: ${user.loginId.ifBlank { user.email }}", style = MaterialTheme.typography.bodyMedium)
                            if (student != null) {
                                Text("Admission No: ${student.admissionNo}", style = MaterialTheme.typography.bodyMedium)
                                Text("Class: ${student.className} (${gradeLabel(student.gradeLevel, isNepali)})", style = MaterialTheme.typography.bodyMedium)
                                Text("Roll Number: ${student.rollNumber}", style = MaterialTheme.typography.bodyMedium)
                                Text("Guardian: ${student.guardianName} (${student.guardianPhone})", style = MaterialTheme.typography.bodyMedium)
                                if (student.scholarshipName.isNotBlank()) {
                                    Text("Scholarship: ${student.scholarshipName} (NPR ${student.scholarshipAmount})", style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                                }
                            }
                            if (schoolClass != null) {
                                Text("Class Teacher: ${schoolClass.classTeacherName}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            StudentSubScreen.TIMETABLE -> {
                item { SectionHeader(title = strings.dailyTimetable) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("SUN", "MON", "TUE", "WED", "THU", "FRI")) { day ->
                            FilterChip(selected = selectedDay == day, onClick = { selectedDay = day }, label = { Text(day) })
                        }
                    }
                }
                val dayEntries = timetable.filter { it.dayOfWeek == selectedDay }
                if (dayEntries.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.Schedule, strings.noData) }
                } else {
                    items(dayEntries, key = { it.id }) { entry ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Period ${entry.periodNumber} • ${entry.subjectName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${entry.timeRange} • ${entry.teacherName}", style = MaterialTheme.typography.bodySmall)
                                }
                                DemoBadge(entry.demo)
                            }
                        }
                    }
                }
            }

            StudentSubScreen.HOMEWORK -> {
                item { SectionHeader(title = strings.homework) }
                if (homework.isEmpty()) item { EmptyStateCard(Icons.AutoMirrored.Filled.Assignment, strings.noData) }
                else items(homework, key = { it.id }) { HomeworkCard(it) }
            }

            StudentSubScreen.EXAMS -> {
                item { SectionHeader(title = strings.examRoutine) }
                if (examinations.isEmpty()) item { EmptyStateCard(Icons.Default.Class, strings.noData) }
                else items(examinations, key = { it.id }) { exam ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(exam.displayName(isNepali), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                DemoBadge(exam.demo)
                            }
                            Text("${exam.className} • ${exam.examDateRange}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(exam.routineSummary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            StudentSubScreen.RESULTS -> {
                item { SectionHeader(title = strings.examResults) }
                if (results.isEmpty()) item { EmptyStateCard(Icons.Default.Grading, strings.noData) }
                else items(results, key = { it.id }) { ExamResultCard(it) }
            }

            StudentSubScreen.ATTENDANCE -> {
                item { SectionHeader(title = strings.attendanceHistory) }
                if (attendance.isEmpty()) item { EmptyStateCard(Icons.Default.FactCheck, strings.noData) }
                else items(attendance, key = { it.id }) { rec -> AttendanceRecordCard(rec, isNepali) }
            }

            StudentSubScreen.PROGRESS_AND_ACHIEVEMENTS -> {
                item { SectionHeader(title = strings.learningProgress) }
                item {
                    val avgScore = if (quizAttempts.isEmpty()) 0f
                    else quizAttempts.map { it.score.toFloat() / it.totalQuestions.coerceAtLeast(1L) }.average().toFloat()
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Quiz Accuracy: ${(avgScore * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(progress = { avgScore }, modifier = Modifier.fillMaxWidth())
                            Text("Total Quizzes Completed: ${quizAttempts.size}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { SectionHeader(title = strings.studentAchievements) }
                if (feedbackList.isEmpty()) item { EmptyStateCard(Icons.Default.EmojiEvents, strings.noData) }
                else items(feedbackList, key = { it.id }) { fb ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${fb.category} • ${fb.teacherName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(fb.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            StudentSubScreen.NONE -> {}
        }
    }
}

@Composable
fun HomeworkCard(hw: Homework) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(hw.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                DemoBadge(hw.demo)
            }
            Text("${hw.subjectName} • ${hw.className}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(hw.description, style = MaterialTheme.typography.bodyMedium)
            Text("Due: ${hw.dueDate} • ${hw.teacherName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ExamResultCard(res: ExamResult) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${res.examName} • ${res.subjectName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Surface(color = EmeraldSoft, shape = MaterialTheme.shapes.small) {
                    Text(
                        "${res.grade} (${res.gradePoint})",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (res.descriptiveAssessment.isNotBlank()) {
                Text("Assessment: ${res.descriptiveAssessment}", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text("Marks: ${res.obtainedMarks} / ${res.fullMarks} (Pass: ${res.passMarks})", style = MaterialTheme.typography.bodyMedium)
            }
            if (res.remarks.isNotBlank()) {
                Text("Remarks: ${res.remarks}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AttendanceRecordCard(rec: AttendanceRecord, isNepali: Boolean) {
    val st = rec.resolvedStatus()
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(rec.dateKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${rec.className} • By ${rec.markedByName}", style = MaterialTheme.typography.bodySmall)
            }
            Surface(
                color = when (st) {
                    AttendanceStatus.PRESENT -> EmeraldSoft
                    AttendanceStatus.ABSENT -> MaterialTheme.colorScheme.errorContainer
                    AttendanceStatus.LEAVE -> MaterialTheme.colorScheme.tertiaryContainer
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = if (isNepali) st.labelNe else st.labelEn,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
