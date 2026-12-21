package app.ribbon

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import app.ribbon.crypto.KeyVault
import app.ribbon.data.Entry
import app.ribbon.data.RibbonDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import kotlin.random.Random

sealed interface Stage {
    data object Setup : Stage
    data object Lock : Stage
    data class RecoveryKey(val key: String) : Stage
    data object Unlocked : Stage
}

sealed interface Dest {
    data class Reader(val id: Long) : Dest
    data class Editor(val id: Long?, val date: String?) : Dest
    data object Favorites : Dest
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val vault = KeyVault(app)
    private val prefs = app.getSharedPreferences("ui", Context.MODE_PRIVATE)
    private var db: RibbonDb? = null
    private var collector: Job? = null

    var stage: Stage by mutableStateOf(if (vault.isSetUp) Stage.Lock else Stage.Setup)
        private set
    var questions: List<String> by mutableStateOf(if (vault.isSetUp) vault.questions() else emptyList())
        private set
    var questionIndex by mutableIntStateOf(if (questions.isEmpty()) 0 else Random.nextInt(questions.size))
        private set
    var error: String? by mutableStateOf(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var entries: List<Entry> by mutableStateOf(emptyList())
        private set
    var tab by mutableIntStateOf(0)
    var dest: Dest? by mutableStateOf(null)
        private set
    var continueId by mutableLongStateOf(prefs.getLong("continue_id", -1L))
        private set

    fun open(d: Dest) { dest = d }
    fun back() { dest = null }

    fun markRead(id: Long) {
        continueId = id
        prefs.edit().putLong("continue_id", id).apply()
    }

    fun nextQuestion() {
        if (questions.size > 1) {
            var i = questionIndex
            while (i == questionIndex) i = Random.nextInt(questions.size)
            questionIndex = i
        }
        error = null
    }

    fun validate(pairs: List<Pair<String, String>>): String? = vault.validate(pairs)

    fun setup(pairs: List<Pair<String, String>>) {
        val problem = vault.validate(pairs)
        if (problem != null) { error = problem; return }
        error = null
        busy = true
        viewModelScope.launch {
            try {
                // An unfinished earlier setup has no entries and its database uses a discarded key.
                if (vault.isPending) getApplication<Application>().deleteDatabase("journal.db")
                val r = withContext(Dispatchers.Default) { vault.setup(pairs) }
                questions = vault.questions()
                openDb(r.dek)
                stage = Stage.RecoveryKey(r.recoveryKey)
            } catch (e: Exception) {
                error = "Couldn't create the lock. Try again."
            } finally {
                busy = false
            }
        }
    }

    fun confirmRecoveryKeySaved() {
        vault.confirmSetup()
        stage = Stage.Unlocked
    }

    fun unlockWithAnswer(answer: String) = attempt { vault.unlockWithAnswer(questionIndex, answer) }
    fun unlockWithRecovery(key: String) = attempt { vault.unlockWithRecovery(key) }

    private fun attempt(derive: () -> ByteArray?) {
        val wait = vault.remainingLockMs()
        if (wait > 0) { error = "Too many tries. Wait ${(wait + 999) / 1000} seconds."; return }
        busy = true
        viewModelScope.launch {
            val dek = withContext(Dispatchers.Default) { derive() }
            busy = false
            if (dek == null) {
                val s = vault.recordFailure()
                error = if (s > 0) "Wrong answer. Wait $s seconds before the next try." else "Wrong answer. Try again."
            } else {
                vault.recordSuccess()
                error = null
                openDb(dek)
                stage = Stage.Unlocked
            }
        }
    }

    private fun openDb(dek: ByteArray) {
        System.loadLibrary("sqlcipher")
        val d = Room.databaseBuilder(getApplication<Application>(), RibbonDb::class.java, "journal.db")
            .openHelperFactory(SupportOpenHelperFactory(dek.copyOf()))
            .build()
        db = d
        collector?.cancel()
        collector = viewModelScope.launch { d.dao().observeAll().collect { entries = it } }
        dek.fill(0)
    }

    /** Drops the database handle and everything decrypted from it. */
    fun lock() {
        if (stage != Stage.Unlocked) return
        collector?.cancel()
        db?.close()
        db = null
        entries = emptyList()
        dest = null
        error = null
        stage = Stage.Lock
    }

    suspend fun save(e: Entry): Long = db?.dao()?.upsert(e) ?: -1L

    fun toggleFavorite(e: Entry) {
        viewModelScope.launch { db?.dao()?.upsert(e.copy(favorite = !e.favorite)) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { db?.dao()?.delete(id) }
        dest = null
    }
}
