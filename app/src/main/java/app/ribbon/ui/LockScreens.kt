package app.ribbon.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.ribbon.AppViewModel
import app.ribbon.crypto.KeyVault

@Composable
fun LockScreen(vm: AppViewModel) {
    val t = LocalTheme.current
    var answer by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf(false) }
    val submit = {
        if (!vm.busy) { if (recovery) vm.unlockWithRecovery(answer) else vm.unlockWithAnswer(answer) }
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(bottom = 36.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Ribbon(20.dp, 64.dp)
            Text("Ribbon", style = serif(22, t.muted, FontWeight.Light), modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(
            if (recovery) "Enter your recovery key" else vm.questions.getOrElse(vm.questionIndex) { "" },
            style = serif(32, t.ink, FontWeight.SemiBold, 1.2f)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            if (recovery) "The 64-character key shown once at setup." else "Answer any one question to open your journal.",
            style = chrome(14, t.muted)
        )
        Spacer(Modifier.height(26.dp))
        Field(answer, { answer = it }, if (recovery) "Recovery key" else "Your answer", Modifier.height(56.dp), onDone = { submit() })
        vm.error?.let { Text(it, style = chrome(14, t.danger), modifier = Modifier.padding(top = 10.dp)) }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(if (vm.busy) "Unlocking" else "Unlock", Modifier.fillMaxWidth().height(56.dp), enabled = !vm.busy) { submit() }
        Column(Modifier.padding(top = 30.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!recovery) LinkText("Try a different question") { vm.nextQuestion(); answer = "" }
            LinkText(if (recovery) "Back to questions" else "Use recovery key") { recovery = !recovery; answer = "" }
        }
    }
}

private val SUGGESTED = listOf(
    "What was the name of your first school?",
    "In which town did you grow up?",
    "What was the name of your first pet?"
)

@Composable
fun SetupScreen(vm: AppViewModel) {
    val t = LocalTheme.current
    val questions = remember { SUGGESTED.map { mutableStateOf(it) } }
    val answers = remember { SUGGESTED.map { mutableStateOf("") } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Ribbon(20.dp, 56.dp)
        Text("Set up your lock", style = serif(30, t.ink, FontWeight.SemiBold, 1.25f))
        Text(
            "Answer all three. Any one answer opens your journal later. Question text is stored unencrypted next to the database.",
            style = chrome(14, t.muted)
        )
        questions.indices.forEach { i ->
            Text("Question ${i + 1}", style = chrome(13, t.muted, FontWeight.SemiBold))
            Field(questions[i].value, { questions[i].value = it }, "Question")
            Field(answers[i].value, { answers[i].value = it }, "Answer")
            if (answers[i].value.isNotBlank())
                Text("Your answer will be read as: ${KeyVault.normalize(answers[i].value)}", style = chrome(12, t.muted))
        }
        Text(
            "Security answers are guessable. Long custom answers are stronger. Answers cannot be recovered; keep the recovery key shown next.",
            style = chrome(13, t.muted)
        )
        vm.error?.let { Text(it, style = chrome(14, t.danger)) }
        PrimaryButton(if (vm.busy) "Creating lock" else "Create lock", Modifier.fillMaxWidth(), enabled = !vm.busy) {
            vm.setup(questions.indices.map { questions[it].value to answers[it].value })
        }
    }
}

@Composable
fun RecoveryScreen(vm: AppViewModel, key: String) {
    val t = LocalTheme.current
    val clipboard = LocalClipboardManager.current
    val groups = key.split("-")
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    val ok = first.trim().equals(groups.first(), true) && last.trim().equals(groups.last(), true)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Ribbon(20.dp, 56.dp)
        Text("Your recovery key", style = serif(30, t.ink, FontWeight.SemiBold, 1.25f))
        Text("Shown once. If you forget every answer, this is the only way back in. Write it down.", style = chrome(14, t.muted))
        groups.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { Text(it, style = chrome(18, t.ink, FontWeight.SemiBold)) }
            }
        }
        LinkText("Copy key") { clipboard.setText(AnnotatedString(key)) }
        Text("To continue, type the first and last group.", style = chrome(14, t.muted))
        Field(first, { first = it }, "First group")
        Field(last, { last = it }, "Last group")
        PrimaryButton("Continue", Modifier.fillMaxWidth(), enabled = ok) { vm.confirmRecoveryKeySaved() }
    }
}
