package com.nakibul.hassan.habitbuilder.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nakibul.hassan.habitbuilder.data.AppSettings
import com.nakibul.hassan.habitbuilder.data.Backup
import com.nakibul.hassan.habitbuilder.data.BackupCodec
import com.nakibul.hassan.habitbuilder.data.BackupException
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

data class SettingsState(val settings: AppSettings, val habits: List<HabitHistory>)

/** A short result message. A new object each time, so the same text can show twice. */
class Notice(val text: String, val error: Boolean = false)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val repository: HabitRepository,
    private val time: TimeSource,
) : ViewModel() {
    val state: StateFlow<SettingsState?> = combine(settings.settings, repository.habits) { s, h -> SettingsState(s, h) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    /** A backup the user picked, waiting for them to confirm. */
    private val _pending = MutableStateFlow<Backup?>(null)
    val pending: StateFlow<Backup?> = _pending.asStateFlow()

    fun change(edit: AppSettings.() -> AppSettings) = viewModelScope.launch { settings.update(edit) }

    fun setReminders(habitId: Long, on: Boolean) = viewModelScope.launch { repository.setRemindersOn(habitId, on) }

    fun restore(habitId: Long) = viewModelScope.launch { repository.setArchived(habitId, false) }

    fun delete(habitId: Long) = viewModelScope.launch { repository.delete(habitId) }

    fun backupName() = "habit-builder-${time.today()}.json"

    fun export(to: Uri) = tryTo("Couldn’t save the backup.") {
        val text = BackupCodec.write(repository.records(), settings.current(), time.today())
        withContext(Dispatchers.IO) {
            val out = context.contentResolver.openOutputStream(to, "wt") ?: throw IOException()
            out.use { it.write(text.toByteArray()) }
        }
        _notice.value = Notice("Backup saved")
    }

    fun open(from: Uri) = tryTo("Couldn’t open that file.") {
        _pending.value = withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(from) ?: throw IOException()
            val bytes = input.use { it.readAtMost(BackupCodec.MAX_BYTES + 1) }
            if (bytes.size > BackupCodec.MAX_BYTES) throw BackupException("This isn’t a Habit Builder backup.")
            BackupCodec.read(bytes.decodeToString())
        }
    }

    fun confirmImport() {
        val backup = _pending.value ?: return
        _pending.value = null
        tryTo("Couldn’t restore. Your habits haven’t changed.") {
            repository.replaceAll(backup.habits)
            backup.settings?.let { s -> settings.update { s } }
            _notice.value = Notice("${habitCount(backup.habits.size)} restored")
        }
    }

    fun cancelImport() { _pending.value = null }

    fun deleteEverything() = tryTo("Couldn’t delete your data.") {
        repository.deleteAll()
        settings.update { AppSettings() }
        settings.setMissed(null)
        _notice.value = Notice("All data deleted")
    }

    fun dismissNotice() { _notice.value = null }

    private fun tryTo(failure: String, work: suspend () -> Unit) = viewModelScope.launch {
        try {
            work()
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackupException) {
            _notice.value = Notice(e.message ?: failure, error = true)
        } catch (e: Exception) {
            _notice.value = Notice(failure, error = true)
        }
    }
}

private fun java.io.InputStream.readAtMost(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (out.size() < max) {
        val n = read(buffer, 0, minOf(buffer.size, max - out.size()))
        if (n < 0) break
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

fun habitCount(n: Int) = if (n == 1) "1 habit" else "$n habits"
