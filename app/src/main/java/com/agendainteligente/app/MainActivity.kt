package com.agendainteligente.app

import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.CalendarContract
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.util.Calendar
import java.util.TimeZone

class MainActivity : Activity() {
private lateinit var agendaText: TextView
    private lateinit var titleInput: EditText
    private lateinit var dateButton: Button
    private lateinit var timeButton: Button
    private lateinit var reminderButton: Button
    private val eventDate = Calendar.getInstance()
    
private val reminders = listOf(
    "Na hora",
    "5 minutos antes",
    "15 minutos antes",
    "30 minutos antes",
    "1 hora antes",
    "1 dia antes"
)

private val reminderValues = listOf(
    0, 5, 15, 30, 60, 1440
)

// Lembrete padrão: 15 minutos
private val selectedReminderMinutes = mutableSetOf(15)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createScreen()
    }

    
private fun createScreen() {
    val scroll = ScrollView(this)
    val layout = LinearLayout(this)

    layout.orientation = LinearLayout.VERTICAL
    layout.setPadding(28, 35, 28, 30)
    layout.setBackgroundColor(Color.rgb(245, 247, 251))

    scroll.addView(layout)

    val heading = TextView(this)
    heading.text = "Agenda Inteligente"
    heading.textSize = 27f
    heading.setTextColor(Color.rgb(25, 48, 78))
    heading.gravity = Gravity.CENTER
    layout.addView(heading)

    val subtitle = TextView(this)
    subtitle.text = "Organize seus compromissos"
    subtitle.textSize = 16f
    subtitle.gravity = Gravity.CENTER
    subtitle.setPadding(0, 8, 0, 25)
    layout.addView(subtitle)

    titleInput = EditText(this)
    titleInput.hint = "O que você precisa agendar?"
    titleInput.textSize = 17f
    titleInput.setSingleLine(true)
    titleInput.setPadding(15, 15, 15, 15)
    layout.addView(titleInput, params())

    val voiceButton = makeButton("🎤 Falar compromisso")
    voiceButton.setOnClickListener { startVoice() }
    layout.addView(voiceButton, params())

    dateButton = makeButton("")
    updateDateText()
    dateButton.setOnClickListener { chooseDate() }
    layout.addView(dateButton, params())

    timeButton = makeButton("")
    updateTimeText()
    timeButton.setOnClickListener { chooseTime() }
    layout.addView(timeButton, params())

    reminderButton = makeButton("")
    updateReminderText()
    reminderButton.setOnClickListener {
        chooseReminder()
    }
    layout.addView(reminderButton, params())

    val saveButton = makeButton("SALVAR NO CALENDÁRIO")
    saveButton.setBackgroundColor(Color.rgb(32, 91, 160))
    saveButton.setTextColor(Color.WHITE)
    saveButton.setOnClickListener { saveEvent() }
    layout.addView(saveButton, params())

    val agendaHeading = TextView(this)
    agendaHeading.text = "📅 Próximos compromissos"
    agendaHeading.textSize = 21f
    agendaHeading.setTextColor(Color.rgb(25, 48, 78))
    agendaHeading.setPadding(0, 25, 0, 15)
    layout.addView(agendaHeading)

    agendaText = TextView(this)
    agendaText.textSize = 16f
    agendaText.setTextColor(Color.DKGRAY)
    agendaText.setPadding(12, 12, 12, 12)
    layout.addView(agendaText, params())
    setContentView(scroll)
    loadAgenda()
}

private fun updateReminderText() {

    val selected = reminderValues.filter {
        it in selectedReminderMinutes
    }

    val description = if (selected.isEmpty()) {
        "Sem lembrete"
    } else {
        selected.mapNotNull { value ->
            reminders.getOrNull(reminderValues.indexOf(value))
        }.joinToString(", ")
    }

    reminderButton.text = "🔔 Lembretes: $description"
}
    setContentView(scroll)
    loadAgenda()
}

private fun updateReminderText() {

    val selected = reminderValues.filter {
        it in selectedReminderMinutes
    }

    val description = if (selected.isEmpty()) {
        "Sem lembrete"
    } else {
        selected.mapNotNull { value ->
            reminders.getOrNull(reminderValues.indexOf(value))
        }.joinToString(", ")
    }

    reminderButton.text = "🔔 Lembretes: $description"
}


    private fun params(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 16
        }
    }

    private fun makeButton(label: String): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.rgb(25, 48, 78))
        }
    }

    private fun updateDateText() {
        dateButton.text = String.format(
            "📅 Data: %02d/%02d/%04d",
            eventDate.get(Calendar.DAY_OF_MONTH),
            eventDate.get(Calendar.MONTH) + 1,
            eventDate.get(Calendar.YEAR)
        )
    }

    private fun updateTimeText() {
        timeButton.text = String.format(
            "🕒 Horário: %02d:%02d",
            eventDate.get(Calendar.HOUR_OF_DAY),
            eventDate.get(Calendar.MINUTE)
        )
    }

    
private fun updateReminderText() {

    val selected = reminderValues.filter {
        it in selectedReminderMinutes
    }

    val description = if (selected.isEmpty()) {
        "Sem lembrete"
    } else {
        selected.mapNotNull { value ->
            reminders.getOrNull(reminderValues.indexOf(value))
        }.joinToString(", ")
    }

    reminderButton.text = "🔔 Lembretes: $description"
}


    private fun chooseDate() {
        DatePickerDialog(
            this,
            { _, year, month, day ->
                eventDate.set(year, month, day)
                updateDateText()
            },
            eventDate.get(Calendar.YEAR),
            eventDate.get(Calendar.MONTH),
            eventDate.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun chooseTime() {
        TimePickerDialog(
            this,
            { _, hour, minute ->
                eventDate.set(Calendar.HOUR_OF_DAY, hour)
                eventDate.set(Calendar.MINUTE, minute)
                eventDate.set(Calendar.SECOND, 0)
                updateTimeText()
            },
            eventDate.get(Calendar.HOUR_OF_DAY),
            eventDate.get(Calendar.MINUTE),
            true
        ).show()
    }

    
private fun chooseReminder() {

    val checked = BooleanArray(reminderValues.size) {
        selectedReminderMinutes.contains(reminderValues[it])
    }

    val temporarySelection = selectedReminderMinutes.toMutableSet()

    AlertDialog.Builder(this)
        .setTitle("Escolha seus lembretes")

        .setMultiChoiceItems(
            reminders.toTypedArray(),
            checked
        ) { _, which, isChecked ->

            val value = reminderValues[which]

            if (isChecked) {
                temporarySelection.add(value)
            } else {
                temporarySelection.remove(value)
            }
        }

        .setPositiveButton("Confirmar") { _, _ ->

            selectedReminderMinutes.clear()
            selectedReminderMinutes.addAll(temporarySelection)

            updateReminderText()
        }

        .setNegativeButton("Cancelar", null)

        .setNeutralButton("Sem lembrete") { _, _ ->

            selectedReminderMinutes.clear()
            updateReminderText()
        }

        .show()
}


    private fun startVoice() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                101
            )
            return
        }

        try {
            val intent = Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            ).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    "pt-BR"
                )
                putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    "Fale o nome do compromisso"
                )
            }

            startActivityForResult(intent, 102)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Reconhecimento de voz indisponível.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @Deprecated("Compatibilidade com reconhecimento de voz")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 102 && resultCode == RESULT_OK) {
            val results = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            if (!results.isNullOrEmpty()) {
                titleInput.setText(results[0])
            }
        }
    }

    private fun saveEvent() {
        val title = titleInput.text.toString().trim()

        if (title.isEmpty()) {
            titleInput.error = "Digite ou fale o compromisso"
            return
        }

        if (eventDate.timeInMillis <= System.currentTimeMillis()) {
            Toast.makeText(
                this,
                "Escolha uma data e horário futuros.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val permissions = arrayOf(
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR
        )

        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), 103)
            return
        }

        try {
            insertCalendarEvent(title)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Não foi possível salvar: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun insertCalendarEvent(title: String) {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.IS_PRIMARY
        )

        val cursor = contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            null,
            null,
            null
        )

        var calendarId: Long? = null

        cursor?.use {
            val idColumn = it.getColumnIndex(
                CalendarContract.Calendars._ID
            )
            val accessColumn = it.getColumnIndex(
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
            )
            val visibleColumn = it.getColumnIndex(
                CalendarContract.Calendars.VISIBLE
            )
            val primaryColumn = it.getColumnIndex(
                CalendarContract.Calendars.IS_PRIMARY
            )

            while (it.moveToNext()) {
                val access = it.getInt(accessColumn)
                val visible = it.getInt(visibleColumn) == 1

                if (
                    visible &&
                    access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR
                ) {
                    val id = it.getLong(idColumn)
                    val primary = it.getInt(primaryColumn) == 1

                    if (calendarId == null || primary) {
                        calendarId = id
                    }

                    if (primary) break
                }
            }
        }

        if (calendarId == null) {
            Toast.makeText(
                this,
                "Nenhum calendário disponível para gravação.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val start = eventDate.timeInMillis
        val end = start + 60 * 60 * 1000L

        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.DTEND, end)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.CALENDAR_ID, calendarId!!)
            put(
                CalendarContract.Events.EVENT_TIMEZONE,
                TimeZone.getDefault().id
            )

put(
    CalendarContract.Events.HAS_ALARM,
    if (selectedReminderMinutes.isNotEmpty()) 1 else 0
)
        }

        val eventUri = contentResolver.insert(
            CalendarContract.Events.CONTENT_URI,
            values
        ) ?: throw Exception("Falha ao criar o compromisso")

        val eventId = eventUri.lastPathSegment?.toLong()
            ?: throw Exception("Não foi possível identificar o evento")

        
selectedReminderMinutes.sorted().forEach { minutes ->

    val reminder = ContentValues().apply {

        put(
            CalendarContract.Reminders.EVENT_ID,
            eventId
        )

        put(
            CalendarContract.Reminders.MINUTES,
            minutes
        )

        put(
            CalendarContract.Reminders.METHOD,
            CalendarContract.Reminders.METHOD_ALERT
        )
    }

    contentResolver.insert(
        CalendarContract.Reminders.CONTENT_URI,
        reminder
    )
}


        Toast.makeText(
            this,
            "Compromisso salvo no calendário!",
            Toast.LENGTH_LONG
        ).show()

        titleInput.text.clear()
loadAgenda()
    }

private fun loadAgenda() {

    if (checkSelfPermission(Manifest.permission.READ_CALENDAR)
        != PackageManager.PERMISSION_GRANTED
    ) {
        agendaText.text = "Autorize o acesso ao calendário para visualizar seus compromissos."
        return
    }

    val start = System.currentTimeMillis()
    val end = start + 90L * 24 * 60 * 60 * 1000

    val uri = CalendarContract.Instances.CONTENT_URI
        .buildUpon()
        .appendPath(start.toString())
        .appendPath(end.toString())
        .build()

    val projection = arrayOf(
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN
    )

    val cursor = contentResolver.query(
        uri,
        projection,
        null,
        null,
        "${CalendarContract.Instances.BEGIN} ASC"
    )

    val formatter = SimpleDateFormat(
        "dd/MM/yyyy 'às' HH:mm",
        Locale("pt", "BR")
    )

    val result = StringBuilder()

    cursor?.use {
        val titleColumn = it.getColumnIndex(
            CalendarContract.Instances.TITLE
        )

        val beginColumn = it.getColumnIndex(
            CalendarContract.Instances.BEGIN
        )

        while (it.moveToNext()) {
            val title = it.getString(titleColumn)
            val begin = it.getLong(beginColumn)

            result.append("• ")
            result.append(title)
            result.append("\n")
            result.append(formatter.format(Date(begin)))
            result.append("\n\n")
        }
    }

    agendaText.text = if (result.isEmpty()) {
        "Nenhum compromisso nos próximos 90 dias."
    } else {
        result.toString()
    }
}
}
