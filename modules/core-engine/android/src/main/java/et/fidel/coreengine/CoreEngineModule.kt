package et.fidel.coreengine

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import expo.modules.kotlin.Promise
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import et.fidel.engine.BahireHasab
import et.fidel.engine.EthiopianCalendar
import et.fidel.engine.EthiopianDate
import et.fidel.engine.EthiopianDateFormat
import et.fidel.engine.EthiopianDateFormatter
import et.fidel.engine.GregorianDate
import et.fidel.engine.Holiday
import et.fidel.engine.HolidayCalendar
import et.fidel.engine.Lexicon
import et.fidel.engine.Transliterator
import et.fidel.keyboard.AmharicWords
import et.fidel.keyboard.ClipboardHistory
import et.fidel.keyboard.CloudBackend
import et.fidel.keyboard.EncryptedStore
import et.fidel.keyboard.EventRecord
import et.fidel.keyboard.KeyboardPrefs
import et.fidel.keyboard.KeyboardSettings
import et.fidel.keyboard.LegacyCloudCleanup
import et.fidel.keyboard.MemoryRecord
import et.fidel.keyboard.RecentItems
import et.fidel.keyboard.ReminderScheduler
import et.fidel.keyboard.StickerSync

/**
 * Bridges the pure Kotlin engine, the encrypted store, and keyboard settings to
 * React Native. The keyboard and the app use the same instances of the engine,
 * lexicon and SQLite database, so there is no second source of truth.
 */
class CoreEngineModule : Module() {
    private val engine by lazy { Transliterator(Lexicon.loadDefault(), wordList = AmharicWords::get) }
    private val englishLexicon by lazy { Lexicon.loadEnglishDefault() }
    private var exportPromise: Promise? = null

    private val context: Context
        get() = appContext.reactContext ?: throw Exceptions.ReactContextLost()

    private val store: EncryptedStore
        get() = EncryptedStore.getInstance(context)

    private val keyboardSettings: KeyboardSettings
        get() = KeyboardSettings(context)

    override fun definition() = ModuleDefinition {
        Name("CoreEngine")

        // Published builds have no server, and then no internet permission either.
        Constant("hasServer") { CloudBackend.isConfigured }

        // ---- Language ---------------------------------------------------
        AsyncFunction("transliterate") { text: String, previous: String?, limit: Int? ->
            engine.candidates(text, previous, limit = limit ?: 3)
        }

        AsyncFunction("suggestions") { previous: String?, limit: Int? ->
            engine.suggestions(previous, limit ?: 3)
        }

        AsyncFunction("completeEnglish") { prefix: String, previous: String?, limit: Int? ->
            englishLexicon.complete(
                prefix,
                previous?.lowercase(),
                limit = limit ?: 3,
                caseSensitive = false,
            )
        }

        AsyncFunction("englishPredictions") { previous: String?, limit: Int? ->
            val predicted = if (previous.isNullOrBlank()) {
                emptyList()
            } else {
                englishLexicon.predictNext(previous.lowercase(), 4)
            }
            (predicted + englishLexicon.commonPhrases(4)).distinct().take(limit ?: 3)
        }

        // ---- Keyboard settings -----------------------------------------
        Function("getSettings") { settingsMap(keyboardSettings.snapshot()) }

        Function("setSetting") { key: String, value: Any? ->
            keyboardSettings.set(key, value ?: "")
            // Turning the clipboard off forgets everything it kept, right away.
            if (key == "clipboard") {
                val history = ClipboardHistory.getInstance(context)
                Handler(Looper.getMainLooper()).post { history.settingChanged() }
            }
            true
        }

        Function("openKeyboardSettings") {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }

        Function("showKeyboardPicker") {
            val activity = appContext.currentActivity
            if (activity == null) {
                false
            } else {
                activity.runOnUiThread {
                    val inputMethodManager =
                        activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    inputMethodManager.showInputMethodPicker()
                }
                true
            }
        }

        Function("keyboardStatus") {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_INPUT_METHODS,
            ).orEmpty()
            val selected = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD,
            ).orEmpty()
            mapOf(
                "enabled" to enabled.contains("FidelInputMethodService"),
                "selected" to selected.contains("FidelInputMethodService"),
                "enabledIds" to enabled,
                "selectedId" to selected,
            )
        }

        // ---- Calendar ---------------------------------------------------
        Function("today") {
            val ethiopian = EthiopianCalendar.today()
            val gregorian = EthiopianCalendar.todayGregorian()
            todayMap(ethiopian, gregorian)
        }

        Function("toEthiopian") { year: Int, month: Int, day: Int ->
            ethiopianMap(EthiopianCalendar.toEthiopian(GregorianDate(year, month, day)))
        }

        Function("toGregorian") { year: Int, month: Int, day: Int ->
            gregorianMap(EthiopianCalendar.toGregorian(EthiopianDate(year, month, day)))
        }

        Function("formatDate") { year: Int, month: Int, day: Int, style: String?, weekday: Boolean? ->
            val date = EthiopianDate(year, month, day)
            EthiopianDateFormatter.format(date, styleOf(style), weekday == true)
        }

        Function("ethiopianTime") { hour24: Int, minute: Int ->
            mapOf(
                "hour" to EthiopianCalendar.ethiopianHour(hour24),
                "minute" to minute,
                "period" to EthiopianCalendar.timeOfDayName(hour24),
                "text" to EthiopianCalendar.formatEthiopianTime(hour24, minute),
            )
        }

        Function("month") { year: Int, month: Int ->
            val allHolidays = HolidayCalendar.forYear(year)
            val first = EthiopianDate(year, month, 1)
            val days = (1..EthiopianCalendar.monthLength(year, month)).map { day ->
                val date = EthiopianDate(year, month, day)
                val gregorian = EthiopianCalendar.toGregorian(date)
                mapOf(
                    "day" to day,
                    "gregorian" to gregorian.toString(),
                    "weekday" to date.weekdayIndex(),
                    "weekdayName" to date.weekdayName(),
                    "holidays" to allHolidays.filter { it.date == date }.map { holidayMap(it) },
                )
            }
            mapOf(
                "year" to year,
                "month" to month,
                "monthName" to first.monthName(),
                "days" to days,
            )
        }

        Function("holidays") { year: Int ->
            HolidayCalendar.forYear(year).map { holidayMap(it) }
        }

        @Suppress("unused")
        Function("bahireHasab") { year: Int ->
            val hasab = BahireHasab.forYear(year)
            mapOf(
                "ameteAlem" to hasab.ameteAlem,
                "medeb" to hasab.medeb,
                "wenber" to hasab.wenber,
                "abekte" to hasab.abekte,
                "metqi" to hasab.metqi,
                "bealeMetqi" to ethiopianMap(hasab.bealeMetqi),
                "nineveh" to ethiopianMap(hasab.nineveh),
                "fasika" to ethiopianMap(hasab.fasika()),
            )
        }

        OnCreate {
            LegacyCloudCleanup.purge(context)
            StickerSync.schedule(context)
            AmharicWords.preload()
        }

        // ---- Personal memory -------------------------------------------
        AsyncFunction("listMemory") {
            store.allMemory(limit = 100_000).map { memoryMap(it) }
        }

        AsyncFunction("addMemory") { latin: String, fidel: String, count: Int?, language: String? ->
            memoryMap(
                store.upsertMemory(
                    latin.trim(),
                    fidel.trim(),
                    count ?: 1,
                    language ?: "am",
                ),
            ).also { keyboardSettings.bumpMemoryGeneration() }
        }

        AsyncFunction("updateMemory") {
                id: Long, latin: String, fidel: String, count: Int, language: String?,
            ->
            val existing = store.allMemory(limit = 100_000).firstOrNull { it.id == id }
                ?: error("Memory record $id does not exist")
            val updated = existing.copy(
                latin = latin.trim(),
                fidel = fidel.trim(),
                count = count.coerceAtLeast(1),
                language = language ?: existing.language,
            )
            store.replaceMemory(updated)
            keyboardSettings.bumpMemoryGeneration()
            memoryMap(updated)
        }

        AsyncFunction("deleteMemory") { id: Long ->
            store.deleteMemory(id)
            keyboardSettings.bumpMemoryGeneration()
            true
        }

        AsyncFunction("clearMemory") {
            store.clearMemory()
            RecentItems(context).clear()
            keyboardSettings.bumpMemoryGeneration()
            true
        }

        AsyncFunction("exportMemory") { promise: Promise ->
            val activity = appContext.currentActivity
            if (activity == null) {
                promise.reject("E_NO_ACTIVITY", "No foreground activity is available", null)
                return@AsyncFunction
            }
            if (exportPromise != null) {
                promise.reject("E_EXPORT_BUSY", "A memory export is already in progress", null)
                return@AsyncFunction
            }
            exportPromise = promise
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "fidel-memory-backup.json")
            }
            activity.startActivityForResult(intent, REQUEST_EXPORT_MEMORY)
        }

        // ---- Local reminders --------------------------------------------
        AsyncFunction("scheduleReminder") {
                eventId: String, title: String, body: String, triggerAtMillis: Double,
            ->
            ReminderScheduler.schedule(
                context,
                eventId,
                title,
                body,
                triggerAtMillis.toLong(),
            )
            true
        }

        AsyncFunction("cancelReminder") { eventId: String ->
            ReminderScheduler.cancel(context, eventId)
            true
        }

        Function("areNotificationsEnabled") {
            ReminderScheduler.areNotificationsEnabled(context)
        }

        // ---- Personal events -------------------------------------------
        AsyncFunction("listEvents") {
            store.allEvents().map { eventMap(it) }
        }

        AsyncFunction("saveEvent") {
                id: String?,
                title: String,
                year: Int,
                month: Int,
                day: Int,
                repeatYearly: Boolean,
                reminderHour: Int?,
                reminderMinute: Int?,
            ->
            require(title.isNotBlank()) { "Event title must not be empty" }
            EthiopianDate(year, month, day) // validates month/day
            val saved = store.upsertEvent(
                EventRecord(
                    id = id.orEmpty(),
                    title = title.trim(),
                    year = year,
                    month = month,
                    day = day,
                    repeatYearly = repeatYearly,
                    reminderHour = reminderHour,
                    reminderMinute = reminderMinute,
                ),
            )
            eventMap(saved)
        }

        AsyncFunction("deleteEvent") { id: String ->
            store.deleteEvent(id)
            true
        }

        AsyncFunction("nextOccurrence") { year: Int, month: Int, day: Int, repeatYearly: Boolean ->
            nextOccurrence(year, month, day, repeatYearly)
        }

        OnActivityResult { activity, payload ->
            if (payload.requestCode != REQUEST_EXPORT_MEMORY) return@OnActivityResult
            val promise = exportPromise
            exportPromise = null
            if (promise == null) return@OnActivityResult
            if (payload.resultCode != Activity.RESULT_OK || payload.data?.data == null) {
                promise.resolve(false)
                return@OnActivityResult
            }
            runCatching {
                activity.contentResolver.openOutputStream(payload.data!!.data!!)?.use { output ->
                    output.write(store.exportMemoryJson().toByteArray(Charsets.UTF_8))
                } ?: error("Could not open the selected file")
            }.onSuccess {
                promise.resolve(true)
            }.onFailure {
                promise.reject("E_EXPORT_FAILED", it.message ?: "Could not write the export", it)
            }
        }
    }

    private fun nextOccurrence(year: Int, month: Int, day: Int, repeatYearly: Boolean): Map<String, Any?>? {
        val today = EthiopianCalendar.today()
        if (!repeatYearly) {
            val date = runCatching { EthiopianDate(year, month, day) }.getOrNull() ?: return null
            return if (date.toJdn() >= today.toJdn()) {
                mapOf(
                    "ethiopian" to ethiopianMap(date),
                    "gregorian" to gregorianMap(EthiopianCalendar.toGregorian(date)),
                )
            } else {
                null
            }
        }
        var candidateYear = maxOf(year, today.year)
        repeat(8) {
            val date = runCatching { EthiopianDate(candidateYear, month, day) }.getOrNull()
            if (date != null && date.toJdn() >= today.toJdn()) {
                return mapOf(
                    "ethiopian" to ethiopianMap(date),
                    "gregorian" to gregorianMap(EthiopianCalendar.toGregorian(date)),
                )
            }
            candidateYear++
        }
        return null
    }

    private fun todayMap(ethiopian: EthiopianDate, gregorian: GregorianDate): Map<String, Any?> = mapOf(
        "ethiopian" to ethiopianMap(ethiopian),
        "gregorian" to gregorianMap(gregorian),
        "weekdayName" to ethiopian.weekdayName(),
        "formattedGeez" to EthiopianDateFormatter.format(ethiopian, EthiopianDateFormat.GEEZ_NUMERALS),
        "formattedArabic" to EthiopianDateFormatter.format(ethiopian, EthiopianDateFormat.ARABIC_NUMERALS),
        "formattedWords" to EthiopianDateFormatter.format(ethiopian, EthiopianDateFormat.AMHARIC_WORDS),
        "holidays" to HolidayCalendar.forYear(ethiopian.year)
            .filter { it.date == ethiopian }.map { holidayMap(it) },
    )

    private fun ethiopianMap(date: EthiopianDate): Map<String, Any?> = mapOf(
        "year" to date.year,
        "month" to date.month,
        "day" to date.day,
        "monthName" to date.monthName(),
        "weekday" to date.weekdayIndex(),
        "weekdayName" to date.weekdayName(),
    )

    private fun gregorianMap(date: GregorianDate): Map<String, Any?> = mapOf(
        "year" to date.year,
        "month" to date.month,
        "day" to date.day,
        "iso" to date.toString(),
    )

    private fun holidayMap(holiday: Holiday): Map<String, Any?> = mapOf(
        "nameAm" to holiday.nameAm,
        "nameEn" to holiday.nameEn,
        "date" to ethiopianMap(holiday.date),
        "category" to holiday.category.name,
        "approximate" to holiday.approximate,
        "note" to holiday.note,
    )

    private fun memoryMap(record: MemoryRecord): Map<String, Any?> = mapOf(
        "id" to record.id.toDouble(),
        "latin" to record.latin,
        "fidel" to record.fidel,
        "count" to record.count,
        "language" to record.language,
        "updatedAt" to record.updatedAt.toDouble(),
    )

    private fun eventMap(record: EventRecord): Map<String, Any?> = mapOf(
        "id" to record.id,
        "title" to record.title,
        "year" to record.year,
        "month" to record.month,
        "day" to record.day,
        "repeatYearly" to record.repeatYearly,
        "reminderHour" to record.reminderHour,
        "reminderMinute" to record.reminderMinute,
    )

    private fun settingsMap(prefs: KeyboardPrefs): Map<String, Any?> = mapOf(
        "theme" to prefs.theme,
        "keyHeightDp" to prefs.keyHeightDp,
        "sound" to prefs.sound,
        "vibration" to prefs.vibration,
        "learning" to prefs.learning,
        "suggestions" to prefs.suggestions,
        "autocorrect" to prefs.autocorrect,
        "commaToFidel" to prefs.commaToFidel,
        "appLanguage" to prefs.appLanguage,
        "onboardingDone" to prefs.onboardingDone,
        "keyboardStyle" to prefs.keyboardStyle,
        "languages" to prefs.languages,
        "clipboard" to prefs.clipboard,
    )

    private fun styleOf(value: String?): EthiopianDateFormat = when (value) {
        "words" -> EthiopianDateFormat.AMHARIC_WORDS
        "geez" -> EthiopianDateFormat.GEEZ_NUMERALS
        else -> EthiopianDateFormat.ARABIC_NUMERALS
    }

    companion object {
        private const val REQUEST_EXPORT_MEMORY = 43017
    }
}
