package com.gymlog

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ContentValues
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowInsets
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var db: Database
    private var workoutId: Long? = null
    private lateinit var content: LinearLayout
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Database(this)
        workoutId = savedInstanceState?.getLong("workoutId", -1)?.takeIf { it != -1L }
        showScreen()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("workoutId", workoutId ?: -1)
    }
    override fun onDestroy() { db.close(); super.onDestroy() }
    @Deprecated("Deprecated in Android")
    override fun onBackPressed() { if (workoutId != null) { workoutId = null; showScreen() } else super.onBackPressed() }
    private fun values(vararg pairs: Pair<String, Any>): ContentValues = ContentValues().apply {
        pairs.forEach { (key, value) -> when (value) { is String -> put(key, value); is Long -> put(key, value); is Int -> put(key, value); is Double -> put(key, value) } }
    }
    private val ink = Color.rgb(27, 34, 31)
    private val muted = Color.rgb(102, 116, 108)
    private val green = Color.rgb(31, 83, 61)
    private val backgroundColor = Color.rgb(245, 247, 242)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun rounded(color: Int, radius: Int = 16): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun text(s: String, size: Float = 16f): TextView = TextView(this).apply {
        text = s; textSize = size; setTextColor(ink); setPadding(0, dp(4), 0, dp(4))
    }
    private fun subtitle(s: String): TextView = text(s, 14f).apply { setTextColor(muted) }
    private fun title(s: String, size: Float = 28f): TextView = text(s, size).apply { setTypeface(typeface, Typeface.BOLD) }
    private fun button(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label; isAllCaps = false; textSize = 15f; setTypeface(typeface, Typeface.BOLD)
        setTextColor(green); background = rounded(Color.rgb(229, 237, 229), 14)
        minHeight = dp(50); elevation = 0f
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        setOnClickListener { action() }
    }
    private fun primary(label: String, action: () -> Unit): Button = button(label, action).apply {
        setTextColor(Color.WHITE); background = rounded(green, 14)
    }
    private fun field(hintText: String, value: String = ""): EditText = EditText(this).apply { hint = hintText; setText(value); setSingleLine() }
    private fun layout(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(20)) }
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(14), dp(18), dp(16)); background = rounded(Color.WHITE, 18)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
    }
    private fun showScreen() {
        content = layout()
        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(backgroundColor); addView(content) }
        scroll.setOnApplyWindowInsetsListener { view, insets ->
            val bars = if (android.os.Build.VERSION.SDK_INT >= 30) insets.getInsets(WindowInsets.Type.systemBars()) else null
            @Suppress("DEPRECATION")
            val top = bars?.top ?: insets.systemWindowInsetTop
            @Suppress("DEPRECATION")
            val bottom = bars?.bottom ?: insets.systemWindowInsetBottom
            view.setPadding(0, top, 0, bottom); insets
        }
        window.statusBarColor = backgroundColor; window.navigationBarColor = backgroundColor
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(scroll)
        val id = workoutId
        if (id == null) showHistory() else showWorkout(id)
    }
    private fun showHistory() {
        content.addView(text("GYMLOG", 12f).apply { setTextColor(green); letterSpacing = 0.16f; setTypeface(typeface, Typeface.BOLD) })
        content.addView(title("Тренировки", 30f))
        content.addView(subtitle("Ваш дневник тренировок"))
        content.addView(primary("+  Новая тренировка") { workoutDialog(null) })
        content.addView(text("ИСТОРИЯ", 12f).apply { setTextColor(muted); letterSpacing = 0.1f; setPadding(0, dp(28), 0, dp(4)); setTypeface(typeface, Typeface.BOLD) })
        db.readableDatabase.rawQuery("SELECT id, name, date FROM workouts ORDER BY date DESC, id DESC", null).use { c ->
            if (c.count == 0) {
                val empty = card().apply { setPadding(dp(20), dp(26), dp(20), dp(26)) }
                empty.addView(title("Пока тренировок нет", 18f))
                empty.addView(subtitle("Создайте первую тренировку, чтобы записать упражнения и подходы."))
                content.addView(empty)
            }
            while (c.moveToNext()) {
                val id = c.getLong(0); val name = c.getString(1); val date = c.getString(2)
                val item = card(); item.addView(title(name, 19f)); item.addView(subtitle("$date   ·   Открыть →"))
                item.isClickable = true; item.isFocusable = true; item.setOnClickListener { workoutId = id; showScreen() }; content.addView(item)
            }
        }
    }
    private fun workoutDialog(id: Long?) {
        var oldName = ""; var oldDate = dateFormat.format(Calendar.getInstance().time)
        if (id != null) db.readableDatabase.rawQuery("SELECT name, date FROM workouts WHERE id=?", arrayOf(id.toString())).use { if (it.moveToFirst()) { oldName = it.getString(0); oldDate = it.getString(1) } }
        val form = layout(); val name = field("Название тренировки", oldName); val date = field("Дата", oldDate)
        date.isFocusable = false
        date.setOnClickListener {
            val cal = Calendar.getInstance(); dateFormat.parse(date.text.toString())?.let { cal.time = it }
            DatePickerDialog(this, { _, y, m, d -> date.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)) }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }
        form.addView(name); form.addView(date)
        val dialog = AlertDialog.Builder(this).setTitle(if (id == null) "Новая тренировка" else "Изменить тренировку").setView(form).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val n = name.text.toString().trim()
            if (n.isEmpty()) { name.error = "Введите название"; return@setOnClickListener }
            val v = values("name" to n, "date" to date.text.toString())
            if (id == null) workoutId = db.insert("workouts", v) else db.update("workouts", id, v)
            dialog.dismiss(); showScreen()
        } }; dialog.show()
    }
    private fun confirm(message: String, action: () -> Unit) { AlertDialog.Builder(this).setMessage(message).setNegativeButton("Отмена", null).setPositiveButton("Удалить") { _, _ -> action() }.show() }
    private fun showWorkout(id: Long) {
        var name = ""; var date = ""
        db.readableDatabase.rawQuery("SELECT name, date FROM workouts WHERE id=?", arrayOf(id.toString())).use { if (it.moveToFirst()) { name = it.getString(0); date = it.getString(1) } else { workoutId = null; showScreen(); return } }
        content.addView(button("←  К тренировкам") { workoutId = null; showScreen() })
        content.addView(title(name, 28f).apply { setPadding(0, dp(22), 0, 0) })
        content.addView(subtitle(date))
        content.addView(button("Изменить название и дату") { workoutDialog(id) })
        content.addView(text("УПРАЖНЕНИЯ", 12f).apply { setTextColor(muted); letterSpacing = 0.1f; setPadding(0, dp(28), 0, dp(4)); setTypeface(typeface, Typeface.BOLD) })
        content.addView(primary("+  Добавить упражнение") { exerciseDialog(id) })
        db.readableDatabase.rawQuery("SELECT id, name FROM exercises WHERE workout_id=? ORDER BY id", arrayOf(id.toString())).use { c ->
            if (c.count == 0) content.addView(card().apply { addView(subtitle("Добавьте упражнение, чтобы записать подходы.")) })
            while (c.moveToNext()) {
                val exerciseId = c.getLong(0); val exerciseName = c.getString(1); val section = card()
                section.addView(title(exerciseName, 20f))
                db.readableDatabase.rawQuery("SELECT id, weight, reps FROM sets WHERE exercise_id=? ORDER BY id", arrayOf(exerciseId.toString())).use { sets ->
                    var number = 0
                    if (sets.count == 0) section.addView(subtitle("Подходов пока нет"))
                    while (sets.moveToNext()) {
                        val setId = sets.getLong(0); val weight = sets.getDouble(1); val reps = sets.getInt(2); number++
                        section.addView(button("Подход $number   ·   $weight кг × $reps     ›") { setDialog(exerciseId, setId, weight, reps) })
                    }
                }
                section.addView(button("+  Добавить подход") { setDialog(exerciseId) })
                section.addView(button("Удалить упражнение") { confirm("Удалить упражнение и его подходы?") { db.delete("exercises", exerciseId); showScreen() } }.apply { setTextColor(Color.rgb(153, 72, 65)); background = rounded(Color.rgb(250, 241, 238)) })
                content.addView(section)
            }
        }
        content.addView(button("Удалить тренировку") { confirm("Удалить тренировку со всеми упражнениями и подходами?") { db.delete("workouts", id); workoutId = null; showScreen() } }.apply { setTextColor(Color.rgb(153, 72, 65)); background = rounded(Color.rgb(250, 241, 238)); (layoutParams as LinearLayout.LayoutParams).topMargin = dp(28) })
    }
    private fun exerciseDialog(workout: Long) {
        val form = layout(); val name = AutoCompleteTextView(this).apply { hint = "Название упражнения"; setSingleLine(); threshold = 1 }
        val names = mutableListOf<String>()
        db.readableDatabase.rawQuery("SELECT DISTINCT name FROM exercises ORDER BY name", null).use { while (it.moveToNext()) names.add(it.getString(0)) }
        name.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, names)); form.addView(name)
        val dialog = AlertDialog.Builder(this).setTitle("Добавить упражнение").setView(form).setNegativeButton("Отмена", null).setPositiveButton("Добавить", null).create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val n = name.text.toString().trim(); if (n.isEmpty()) { name.error = "Введите название"; return@setOnClickListener }
            db.insert("exercises", values("workout_id" to workout, "name" to n)); dialog.dismiss(); showScreen()
        } }; dialog.show()
    }
    private fun setDialog(exercise: Long, id: Long? = null, oldWeight: Double = 0.0, oldReps: Int = 0) {
        val form = layout(); val weight = field("Вес, кг", if (id == null) "" else oldWeight.toString()); val reps = field("Повторения", if (id == null) "" else oldReps.toString())
        weight.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; reps.inputType = InputType.TYPE_CLASS_NUMBER
        form.addView(weight); form.addView(reps)
        val builder = AlertDialog.Builder(this).setTitle(if (id == null) "Новый подход" else "Изменить подход").setView(form).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null)
        if (id != null) builder.setNeutralButton("Удалить") { _, _ -> confirm("Удалить подход?") { db.delete("sets", id); showScreen() } }
        val dialog = builder.create(); dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val w = weight.text.toString().replace(',', '.').toDoubleOrNull(); val r = reps.text.toString().toIntOrNull()
            if (w == null || !w.isFinite() || w < 0) { weight.error = "Введите вес от 0"; return@setOnClickListener }
            if (r == null || r <= 0) { reps.error = "Введите число больше 0"; return@setOnClickListener }
            val v = values("exercise_id" to exercise, "weight" to w, "reps" to r)
            if (id == null) db.insert("sets", v) else db.update("sets", id, v)
            dialog.dismiss(); showScreen()
        } }; dialog.show()
    }
}
