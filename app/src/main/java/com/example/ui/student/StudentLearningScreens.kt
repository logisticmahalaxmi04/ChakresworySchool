package com.example.ui.student

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppUser
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.StudyMaterial
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.localization.gradeLabel
import com.example.ui.components.DemoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

@Composable
fun StudyLibraryScreen(
    language: AppLanguage,
    isOnline: Boolean,
    onlineMaterials: List<StudyMaterial>,
    offlineMaterials: List<StudyMaterial>,
    quizzes: List<Quiz>,
    quizAttempts: List<QuizAttempt>,
    currentUser: AppUser,
    onDownloadOffline: (StudyMaterial) -> Unit,
    onRemoveOffline: (String) -> Unit,
    onSubmitQuizAttempt: (Quiz, String, List<Int>, (Int) -> Unit) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Library, 1 = Practice Quiz
    var selectedGrade by remember { mutableStateOf<Long?>(null) }
    var activeMaterial by remember { mutableStateOf<StudyMaterial?>(null) }
    var activeQuiz by remember { mutableStateOf<Quiz?>(null) }

    if (activeMaterial != null) {
        BackHandler { activeMaterial = null }
        MaterialReaderView(
            material = activeMaterial!!,
            isNepali = isNepali,
            isDownloaded = offlineMaterials.any { it.id == activeMaterial!!.id },
            onDownload = { onDownloadOffline(activeMaterial!!) },
            onRemove = { onRemoveOffline(activeMaterial!!.id) },
            onBack = { activeMaterial = null }
        )
        return
    }

    if (activeQuiz != null) {
        BackHandler { activeQuiz = null }
        PracticeQuizRunner(
            quiz = activeQuiz!!,
            isNepali = isNepali,
            studentName = currentUser.displayName,
            onSubmit = onSubmitQuizAttempt,
            onBack = { activeQuiz = null }
        )
        return
    }

    val mergedMaterials = remember(onlineMaterials, offlineMaterials, isOnline) {
        if (!isOnline && onlineMaterials.isEmpty()) offlineMaterials
        else (onlineMaterials + offlineMaterials).distinctBy { it.id }
    }

    val filteredMaterials = remember(mergedMaterials, selectedGrade) {
        if (selectedGrade == null) mergedMaterials
        else mergedMaterials.filter { it.gradeLevel == selectedGrade }
    }

    val filteredQuizzes = remember(quizzes, selectedGrade) {
        if (selectedGrade == null) quizzes
        else quizzes.filter { it.gradeLevel == selectedGrade }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_study_library),
                        contentDescription = strings.digitalLibrary,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(MaterialTheme.shapes.small),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.digitalLibrary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (isNepali) "ECD देखि कक्षा १० सम्म विषय र पाठ अनुसार अध्ययन सामग्री र अभ्यास"
                            else "ECD to Grade 10 study notes, ECD picture cards, PDFs & practice quizzes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    label = { Text(strings.digitalLibrary) },
                    leadingIcon = { Icon(Icons.Default.AutoStories, contentDescription = null) },
                    modifier = Modifier.testTag("tab_study_materials")
                )
                FilterChip(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    label = { Text(strings.practiceQuiz) },
                    leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null) },
                    modifier = Modifier.testTag("tab_practice_quiz")
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedGrade == null,
                        onClick = { selectedGrade = null },
                        label = { Text(strings.allGrades) }
                    )
                }
                items((0L..10L).toList()) { grade ->
                    FilterChip(
                        selected = selectedGrade == grade,
                        onClick = { selectedGrade = grade },
                        label = { Text(gradeLabel(grade, isNepali)) }
                    )
                }
            }
        }

        if (selectedSection == 0) {
            if (filteredMaterials.isEmpty()) {
                item { EmptyStateCard(Icons.Default.AutoStories, strings.noData) }
            } else {
                items(filteredMaterials, key = { it.id }) { mat ->
                    val isOffline = offlineMaterials.any { it.id == mat.id }
                    Card(
                        onClick = { activeMaterial = mat },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_material_card_${mat.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(mat.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                DemoBadge(mat.demo)
                            }
                            Text(
                                "${gradeLabel(mat.gradeLevel, isNepali)} • ${mat.subjectName} • ${mat.chapterName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(mat.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssistChip(
                                    onClick = { activeMaterial = mat },
                                    label = {
                                        val type = mat.resolvedType()
                                        Text("${if (isNepali) type.labelNe else type.labelEn} (${mat.fileSizeLabel.ifBlank { "Lite" }})")
                                    }
                                )
                                if (isOffline) {
                                    Surface(color = EmeraldSoft, shape = MaterialTheme.shapes.small) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.OfflinePin, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                            Text(strings.downloadedOffline, style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                        }
                                    }
                                } else {
                                    OutlinedButton(onClick = { onDownloadOffline(mat) }) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.downloadOffline)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item { SectionHeader(title = strings.practiceQuiz) }
            if (filteredQuizzes.isEmpty()) {
                item { EmptyStateCard(Icons.Default.Quiz, strings.noData) }
            } else {
                items(filteredQuizzes, key = { it.id }) { quiz ->
                    Card(
                        onClick = { activeQuiz = quiz },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(quiz.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                DemoBadge(quiz.demo)
                            }
                            Text(
                                "${gradeLabel(quiz.gradeLevel, isNepali)} • ${quiz.subjectName} • ${quiz.questions.size} Qs • ${quiz.timeLimitMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { activeQuiz = quiz }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (isNepali) "अभ्यास सुरु गर्नुहोस्" else "Start Practice Quiz")
                            }
                        }
                    }
                }
            }
            if (quizAttempts.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = if (isNepali) "अघिल्ला अभ्यास नतिजाहरू" else "Previous Practice Attempts"
                    )
                }
                items(quizAttempts, key = { it.id }) { attempt ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attempt.quizTitle, style = MaterialTheme.typography.titleSmall)
                                Text(attempt.subjectName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${attempt.score}/${attempt.totalQuestions}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialReaderView(
    material: StudyMaterial,
    isNepali: Boolean,
    isDownloaded: Boolean,
    onDownload: () -> Unit,
    onRemove: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${gradeLabel(material.gradeLevel, isNepali)} • ${material.subjectName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        DemoBadge(material.demo)
                    }
                    Text(material.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(material.chapterName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = material.contentBody,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    if (material.resourceUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(material.resourceUrl)))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isNepali) "बाह्य PDF / भिडियो खोल्नुहोस्" else "Open Linked PDF / Video")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (isDownloaded) {
                            OutlinedButton(onClick = onRemove, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isNepali) "अफलाइन हटाउनुहोस्" else "Remove Offline")
                            }
                        } else {
                            Button(onClick = onDownload, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isNepali) "अफलाइन सुरक्षित" else "Save Offline")
                            }
                        }
                        OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                            Text(if (isNepali) "फिर्ता जानुहोस्" else "Back")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeQuizRunner(
    quiz: Quiz,
    isNepali: Boolean,
    studentName: String,
    onSubmit: (Quiz, String, List<Int>, (Int) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val selections = remember(quiz.id) {
        mutableStateListOf<Int>().apply { repeat(quiz.questions.size) { add(-1) } }
    }
    var submittedScore by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = quiz.title, subtitle = "${quiz.subjectName} • ${quiz.chapterName}")
        }
        items(quiz.questions.indices.toList()) { idx ->
            val q = quiz.questions[idx]
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${idx + 1}. ${q.prompt}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    q.options.forEachIndexed { optIdx, optionText ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selections[idx] == optIdx,
                                onClick = { if (submittedScore == null) selections[idx] = optIdx }
                            )
                            Text(optionText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (submittedScore != null) {
                        val isCorrect = selections[idx].toLong() == q.correctIndex
                        Surface(
                            color = if (isCorrect) EmeraldSoft else MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (isCorrect) "✓ Correct / सही" else "✗ Correct: ${q.options.getOrNull(q.correctIndex.toInt()).orEmpty()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (q.explanation.isNotBlank()) {
                                    Text(q.explanation, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            if (submittedScore == null) {
                Button(
                    onClick = {
                        onSubmit(quiz, studentName, selections.toList()) { score ->
                            submittedScore = score
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isNepali) "उत्तर पेश गर्नुहोस्" else "Submit Quiz")
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = EmeraldSoft)) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isNepali) "प्राप्ताङ्क: $submittedScore / ${quiz.questions.size}"
                            else "Your Score: $submittedScore / ${quiz.questions.size}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccess
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isNepali) "पुस्तकालयमा फर्कनुहोस्" else "Back to Library")
                        }
                    }
                }
            }
        }
    }
}
