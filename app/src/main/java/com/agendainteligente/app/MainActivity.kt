
package com.agendainteligente.app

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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import android.content.ContentUris

class MainActivity : Activity() {

    private lateinit var dashboardContainer: LinearLayout
private val completedEvents = mutableSetOf<String>()
    private lateinit var titleInput: EditText
    private var editingEventId: Long? = null
    private lateinit var dateButton: Button
    private lateinit var timeButton: Button
    private lateinit var reminderButton: Button

    private val eventDate = Calendar.getInstance()
// Configurações do calendário visual
private var calendarViewMode = "MÊS"

private val displayedDate = Calendar.getInstance()

private lateinit var calendarContainer: LinearLayout
private lateinit var calendarTitle: TextView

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

    val savedEvents = getSharedPreferences(
        "agenda_inteligente",
        MODE_PRIVATE
    ).getStringSet("concluidos", emptySet())

    completedEvents.addAll(savedEvents ?: emptySet())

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

// Área do calendário visual
val calendarHeading = TextView(this)
calendarHeading.text = "📅 Meu calendário"
calendarHeading.textSize = 21f
calendarHeading.setTextColor(Color.rgb(25, 48, 78))
calendarHeading.setPadding(0, 15, 0, 12)
layout.addView(calendarHeading)

calendarContainer = LinearLayout(this)
calendarContainer.orientation = LinearLayout.VERTICAL
calendarContainer.setPadding(12, 12, 12, 12)
calendarContainer.setBackgroundColor(Color.WHITE)

layout.addView(calendarContainer, params())

createCalendarView()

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
        reminderButton.setOnClickListener { chooseReminder() }
        layout.addView(reminderButton, params())

        val saveButton = makeButton("SALVAR NO CALENDÁRIO")
        saveButton.setBackgroundColor(Color.rgb(32, 91, 160))
        saveButton.setTextColor(Color.WHITE)
        saveButton.setOnClickListener { saveEvent() }
        layout.addView(saveButton, params())

              dashboardContainer = LinearLayout(this)
dashboardContainer.orientation = LinearLayout.VERTICAL
dashboardContainer.setPadding(12, 12, 12, 12)
dashboardContainer.setBackgroundColor(Color.WHITE)

layout.addView(dashboardContainer, params())

        setContentView(scroll)
loadDashboard()
    }

private fun createCalendarView() {

    calendarContainer.removeAllViews()

    val navigation = LinearLayout(this)
    navigation.orientation = LinearLayout.HORIZONTAL
    navigation.gravity = Gravity.CENTER_VERTICAL

    val previousButton = makeButton("◀")
    previousButton.setOnClickListener {
        navigateCalendar(-1)
    }

    calendarTitle = TextView(this)
    calendarTitle.textSize = 18f
    calendarTitle.setTextColor(Color.rgb(25, 48, 78))
    calendarTitle.gravity = Gravity.CENTER
    calendarTitle.layoutParams = LinearLayout.LayoutParams(
        0,
        ViewGroup.LayoutParams.WRAP_CONTENT,
        1f
    )

    val nextButton = makeButton("▶")
    nextButton.setOnClickListener {
        navigateCalendar(1)
    }

    navigation.addView(previousButton)
    navigation.addView(calendarTitle)
    navigation.addView(nextButton)

    calendarContainer.addView(navigation, params())

   
renderCalendarDates()
renderCalendarEvents()
}

private fun renderCalendarDates() {

    val dateFormat = when (calendarViewMode) {
        "DIA" -> "dd 'de' MMMM 'de' yyyy"
        "SEMANA" -> "'Semana de' dd/MM/yyyy"
        else -> "MMMM 'de' yyyy"
    }

    calendarTitle.text = SimpleDateFormat(
        dateFormat,
        Locale("pt", "BR")
    ).format(displayedDate.time)

    val calendar = displayedDate.clone() as Calendar

    if (calendarViewMode == "DIA") {

        val day = TextView(this)
        day.text = SimpleDateFormat(
            "EEEE, dd 'de' MMMM",
            Locale("pt", "BR")
        ).format(calendar.time)

        day.textSize = 20f
        day.gravity = Gravity.CENTER
        day.setTextColor(Color.rgb(32, 91, 160))
        day.setPadding(10, 25, 10, 25)

        calendarContainer.addView(day)

    } else {

        if (calendarViewMode == "SEMANA") {

    calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)

} else {

    calendar.set(Calendar.DAY_OF_MONTH, 1)

    val firstDay = calendar.firstDayOfWeek

    val offset = (
        calendar.get(Calendar.DAY_OF_WEEK) - firstDay + 7
    ) % 7

    calendar.add(Calendar.DAY_OF_MONTH, -offset)
}

        val grid = GridLayout(this)
        grid.columnCount = 7

        val weekDays = listOf("D", "S", "T", "Q", "Q", "S", "S")

        weekDays.forEach { name ->
            val label = TextView(this)
            label.text = name
            label.gravity = Gravity.CENTER
            label.textSize = 13f
            label.setTextColor(Color.DKGRAY)

            grid.addView(label, GridLayout.LayoutParams().apply {
                width = 0
                height = 48
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }

        val totalDays = if (calendarViewMode == "SEMANA") 7 else 42

        
repeat(totalDays) {

    val date = calendar.clone() as Calendar

    val dayNumber = calendar.get(Calendar.DAY_OF_MONTH)

    val sameMonth =
        calendar.get(Calendar.MONTH) ==
        displayedDate.get(Calendar.MONTH)

    val isToday =
        calendar.get(Calendar.YEAR) == Calendar.getInstance().get(Calendar.YEAR) &&
        calendar.get(Calendar.DAY_OF_YEAR) == Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

    val isSelected =
        calendar.get(Calendar.YEAR) == displayedDate.get(Calendar.YEAR) &&
        calendar.get(Calendar.DAY_OF_YEAR) == displayedDate.get(Calendar.DAY_OF_YEAR)

    val dayButton = object : TextView(this) {
        override fun onMeasure(
            widthMeasureSpec: Int,
            heightMeasureSpec: Int
        ) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            setMeasuredDimension(measuredWidth, measuredWidth)
        }
    }

    dayButton.text = dayNumber.toString()
    dayButton.textSize = 15f
    dayButton.gravity = Gravity.CENTER
    dayButton.includeFontPadding = false
    dayButton.setPadding(2, 2, 2, 2)

    dayButton.alpha = if (
        calendarViewMode == "MÊS" && !sameMonth
    ) 0.35f else 1f

    dayButton.setTextColor(
        if (isToday || isSelected) Color.WHITE
        else Color.rgb(25, 48, 78)
    )

    val background = android.graphics.drawable.GradientDrawable()

    background.shape =
        android.graphics.drawable.GradientDrawable.RECTANGLE

    background.cornerRadius = 10f

    background.setColor(
        when {
            isToday -> Color.rgb(32, 91, 160)
            isSelected -> Color.rgb(90, 145, 205)
            else -> Color.rgb(240, 244, 250)
        }
    )

    dayButton.background = background

    dayButton.setOnClickListener {
    displayedDate.timeInMillis = date.timeInMillis
    createCalendarView()
}

    grid.addView(
        dayButton,
        GridLayout.LayoutParams().apply {
            width = 0
            height = 48
            columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED,
                1f
            )
            setMargins(3, 3, 3, 3)
        }
    )

    calendar.add(Calendar.DAY_OF_MONTH, 1)
}

        calendarContainer.addView(grid)
    }
}

private fun renderCalendarEvents() {

    val startCalendar = displayedDate.clone() as Calendar
    val endCalendar = displayedDate.clone() as Calendar

    startCalendar.set(Calendar.HOUR_OF_DAY, 0)
startCalendar.set(Calendar.MINUTE, 0)
startCalendar.set(Calendar.SECOND, 0)
startCalendar.set(Calendar.MILLISECOND, 0)

endCalendar.timeInMillis = startCalendar.timeInMillis
endCalendar.add(Calendar.DAY_OF_MONTH, 1)
       if (checkSelfPermission(Manifest.permission.READ_CALENDAR)
        != PackageManager.PERMISSION_GRANTED
    ) {
        val message = TextView(this)
        message.text = "Autorize o calendário para visualizar os compromissos."
        calendarContainer.addView(message)
        return
    }

    val uri = CalendarContract.Instances.CONTENT_URI
        .buildUpon()
        .appendPath(startCalendar.timeInMillis.toString())
        .appendPath(endCalendar.timeInMillis.toString())
        .build()

    val projection = arrayOf(
    CalendarContract.Instances.TITLE,
    CalendarContract.Instances.BEGIN,
    CalendarContract.Instances.EVENT_ID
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

    var count = 0

    cursor?.use {
        val titleColumn = it.getColumnIndex(
            CalendarContract.Instances.TITLE
        )

        val beginColumn = it.getColumnIndex(
            CalendarContract.Instances.BEGIN
        )

        val eventIdColumn = it.getColumnIndex(
    CalendarContract.Instances.EVENT_ID
        )

        while (it.moveToNext()) {

            val title = it.getString(titleColumn)
            val begin = it.getLong(beginColumn)
            val eventId = it.getLong(eventIdColumn)

           
val eventCard = LinearLayout(this)
eventCard.orientation = LinearLayout.VERTICAL
eventCard.setPadding(20, 16, 20, 16)

val cardBackground = android.graphics.drawable.GradientDrawable()
cardBackground.setColor(Color.WHITE)
cardBackground.cornerRadius = 18f
cardBackground.setStroke(1, Color.rgb(225, 232, 242))

eventCard.background = cardBackground

var touchStartX = 0f
var touchStartY = 0f

eventCard.setOnTouchListener { view, event ->

    when (event.action) {

        android.view.MotionEvent.ACTION_DOWN -> {
            touchStartX = event.x
            touchStartY = event.y
            true
        }

        android.view.MotionEvent.ACTION_UP -> {

            val deltaX = event.x - touchStartX
            val deltaY = event.y - touchStartY

            if (deltaX > 100 && kotlin.math.abs(deltaX) > kotlin.math.abs(deltaY) * 1.5f) {
                editCalendarEvent(eventId)
            }

            true
        }

        android.view.MotionEvent.ACTION_CANCEL -> true

        else -> true
    }
}

val eventTitle = TextView(this)
eventTitle.text = "📅 $title"
eventTitle.textSize = 16f
eventTitle.setTextColor(Color.rgb(25, 48, 78))
eventTitle.setTypeface(null, android.graphics.Typeface.BOLD)

val eventTime = TextView(this)
eventTime.text = "🕒 ${formatter.format(Date(begin))}"
eventTime.textSize = 14f
eventTime.setTextColor(Color.rgb(32, 91, 160))
eventTime.setPadding(0, 8, 0, 0)

eventCard.addView(eventTitle)
eventCard.addView(eventTime)

val cardParams = LinearLayout.LayoutParams(
    ViewGroup.LayoutParams.MATCH_PARENT,
    ViewGroup.LayoutParams.WRAP_CONTENT
)
cardParams.setMargins(8, 8, 8, 8)

calendarContainer.addView(eventCard, cardParams)

count++

        }
    }

    if (count == 0) {
        val empty = TextView(this)
        empty.text = "Nenhum compromisso neste período."
        empty.textSize = 14f
        empty.setPadding(8, 15, 8, 15)
        calendarContainer.addView(empty)
    }
}

private fun navigateCalendar(direction: Int) {

    when (calendarViewMode) {

        "DIA" -> {
            displayedDate.add(Calendar.DAY_OF_MONTH, direction)
        }

        "SEMANA" -> {
            displayedDate.add(Calendar.WEEK_OF_YEAR, direction)
        }

        "MÊS" -> {
            displayedDate.add(Calendar.MONTH, direction)
        }
    }

    createCalendarView()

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
            if (editingEventId != null) {
                updateCalendarEvent(editingEventId!!, title)
            } else {
                insertCalendarEvent(title)
            }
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
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.MINUTES, minutes)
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
        loadDashboard()
createCalendarView()
    }

    
private fun updateCalendarEvent(eventId: Long, title: String) {

    val start = eventDate.timeInMillis
    val end = start + 60 * 60 * 1000L

    val values = ContentValues().apply {
        put(CalendarContract.Events.TITLE, title)
        put(CalendarContract.Events.DTSTART, start)
        put(CalendarContract.Events.DTEND, end)
        put(
            CalendarContract.Events.EVENT_TIMEZONE,
            TimeZone.getDefault().id
        )
        put(
            CalendarContract.Events.HAS_ALARM,
            if (selectedReminderMinutes.isNotEmpty()) 1 else 0
        )
    }

    val eventUri = ContentUris.withAppendedId(
        CalendarContract.Events.CONTENT_URI,
        eventId
    )

    val updated = contentResolver.update(
        eventUri,
        values,
        null,
        null
    )

    if (updated == 0) {
        throw Exception("Não foi possível atualizar o compromisso")
    }

    contentResolver.delete(
        CalendarContract.Reminders.CONTENT_URI,
        "${CalendarContract.Reminders.EVENT_ID} = ?",
        arrayOf(eventId.toString())
    )

    selectedReminderMinutes.sorted().forEach { minutes ->

        val reminder = ContentValues().apply {
            put(CalendarContract.Reminders.EVENT_ID, eventId)
            put(CalendarContract.Reminders.MINUTES, minutes)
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

    editingEventId = null

    Toast.makeText(
        this,
        "Compromisso atualizado com sucesso!",
        Toast.LENGTH_LONG
    ).show()

    titleInput.text.clear()
    loadDashboard()
    createCalendarView()
}


private fun saveCompletedEvents() {
    getSharedPreferences(
        "agenda_inteligente",
        MODE_PRIVATE
    ).edit()
        .putStringSet("concluidos", completedEvents.toSet())
        .apply()
}


private fun editCalendarEvent(eventId: Long) {

    val uri = ContentUris.withAppendedId(
        CalendarContract.Events.CONTENT_URI,
        eventId
    )

    val cursor = contentResolver.query(
        uri,
        arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND
        ),
        null,
        null,
        null
    )

    cursor?.use {
        if (it.moveToFirst()) {

            val title = it.getString(0) ?: ""
            val start = it.getLong(1)
            val end = it.getLong(2)

            titleInput.setText(title)

            eventDate.timeInMillis = start

            editingEventId = eventId

selectedReminderMinutes.clear()

val reminderCursor = contentResolver.query(
    CalendarContract.Reminders.CONTENT_URI,
    arrayOf(CalendarContract.Reminders.MINUTES),
    "${CalendarContract.Reminders.EVENT_ID} = ?",
    arrayOf(eventId.toString()),
    null
)

reminderCursor?.use {
    while (it.moveToNext()) {
        selectedReminderMinutes.add(it.getInt(0))
    }
}

updateReminderText()

            Toast.makeText(
                this,
                "Compromisso carregado para edição. Altere os dados e salve.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}



private fun loadDashboard() {

    dashboardContainer.removeAllViews()

    if (checkSelfPermission(Manifest.permission.READ_CALENDAR)
        != PackageManager.PERMISSION_GRANTED
    ) {
        val message = TextView(this)
        message.text = "Autorize o acesso ao calendário para visualizar o painel."
        message.textSize = 16f
        dashboardContainer.addView(message)
        return
    }

    val now = System.currentTimeMillis()

    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val tomorrow = Calendar.getInstance().apply {
        timeInMillis = todayStart
        add(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis

    val start = now - 365L * 24 * 60 * 60 * 1000
    val end = now + 7L * 24 * 60 * 60 * 1000

    val uri = CalendarContract.Instances.CONTENT_URI
        .buildUpon()
        .appendPath(start.toString())
        .appendPath(end.toString())
        .build()

    val projection = arrayOf(
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.EVENT_ID
    )

    val cursor = contentResolver.query(
        uri,
        projection,
        null,
        null,
        "${CalendarContract.Instances.BEGIN} ASC"
    )

    val todayEvents = mutableListOf<Triple<String, Long, String>>()
    val upcomingEvents = mutableListOf<Triple<String, Long, String>>()
    val finishedEvents = mutableListOf<Triple<String, Long, String>>()

    cursor?.use {

        val titleColumn = it.getColumnIndex(CalendarContract.Instances.TITLE)
        val beginColumn = it.getColumnIndex(CalendarContract.Instances.BEGIN)
        val endColumn = it.getColumnIndex(CalendarContract.Instances.END)
        val idColumn = it.getColumnIndex(CalendarContract.Instances.EVENT_ID)

        while (it.moveToNext()) {

            val title = it.getString(titleColumn) ?: "Sem título"
            val begin = it.getLong(beginColumn)
            val finish = it.getLong(endColumn)
            val eventId = it.getLong(idColumn)

            val key = "$eventId-$begin"

            val event = Triple(title, begin, key)

            // Mostrar compromissos já concluídos
            if (key in completedEvents) {
                finishedEvents.add(event)
                continue
            }

            // Ignorar compromissos encerrados
            if (finish <= now) {
                continue
            }

            if (begin >= todayStart && begin < tomorrow) {
                todayEvents.add(event)
            } else if (begin > now) {
                upcomingEvents.add(event)
            }
        }
    }

    addDashboardSection(
        "📅 COMPROMISSOS DE HOJE",
        todayEvents,
        false
    )

    addDashboardSection(
        "⏳ PRÓXIMOS COMPROMISSOS",
        upcomingEvents,
        false
    )
    
val ultimoConcluido = getSharedPreferences(
    "agenda_inteligente",
    MODE_PRIVATE
).getString("ultimo_concluido", null)

val ultimoConcluidoList = finishedEvents.filter {
    it.third == ultimoConcluido
}

    addDashboardSection(
        "✅ COMPROMISSOS CONCLUÍDOS",
        ultimoConcluidoList,
        true
    )
}
private fun addDashboardSection(
    sectionTitle: String,
    events: List<Triple<String, Long, String>>,
    isCompletedSection: Boolean
) {

    val heading = TextView(this)
    heading.text = "$sectionTitle (${events.size})"
    heading.textSize = 19f
    heading.setTextColor(Color.rgb(25, 48, 78))
    heading.setPadding(0, 22, 0, 12)

    dashboardContainer.addView(heading)

    if (events.isEmpty()) {
        val empty = TextView(this)
        empty.text = "Nenhum compromisso nesta categoria."
        empty.textSize = 14f
        empty.setTextColor(Color.GRAY)
        empty.setPadding(8, 8, 8, 12)

        dashboardContainer.addView(empty)
        return
    }

    val formatter = SimpleDateFormat(
        "dd/MM/yyyy 'às' HH:mm",
        Locale("pt", "BR")
    )

    events.forEach { event ->

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(16, 14, 16, 14)
        card.setBackgroundColor(Color.rgb(245, 247, 251))

        val title = TextView(this)
        title.text = "📌 ${event.first}"
        title.textSize = 17f
        title.setTextColor(Color.rgb(25, 48, 78))

        card.addView(title)

        val date = TextView(this)
        date.text = "🕒 ${formatter.format(Date(event.second))}"
        date.textSize = 14f
        date.setTextColor(Color.DKGRAY)

        card.addView(date)

        val actionButton = Button(this)

        if (isCompletedSection) {
            actionButton.text = "↩ Desmarcar conclusão"
        } else {
            actionButton.text = "✓ Marcar como concluído"
        }

        actionButton.setOnClickListener {

               if (isCompletedSection) {
    completedEvents.remove(event.third)

    getSharedPreferences("agenda_inteligente", MODE_PRIVATE)
        .edit()
        .remove("ultimo_concluido")
        .apply()

} else {
    completedEvents.add(event.third)

    getSharedPreferences("agenda_inteligente", MODE_PRIVATE)
        .edit()
        .putString("ultimo_concluido", event.third)
        .apply()
}

            saveCompletedEvents()
            loadDashboard()
        }

        card.addView(actionButton)

        val cardParams = params()
        cardParams.bottomMargin = 10

        dashboardContainer.addView(card, cardParams)
    }
}
}
