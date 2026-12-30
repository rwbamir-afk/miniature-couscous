package ir.reminder.medicine

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private val pad get() = (16 * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
        buildScreen()
        ReminderScheduler.scheduleAll(this)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(0xFFF7F8FC.toInt())
        }
        val title = TextView(this).apply {
            text = "یادآور دارو"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(0xFF183153.toInt())
            setPadding(0, pad, 0, pad)
        }
        val subtitle = TextView(this).apply {
            text = "داروها و ساعت یادآوری را ثبت کنید"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(0xFF536579.toInt())
            setPadding(0, 0, 0, pad)
        }
        val add = Button(this).apply {
            text = "＋ افزودن داروی جدید"
            textSize = 19f
            setOnClickListener { showAddDialog() }
        }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(title)
        root.addView(subtitle)
        root.addView(add, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad })
        val scroll = android.widget.ScrollView(this)
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        renderList()
    }

    private fun renderList() {
        list.removeAllViews()
        val items = MedicineStore.all(this)
        if (items.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "هنوز دارویی ثبت نشده است.\nبرای شروع، دکمه افزودن دارو را بزنید."
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(0xFF536579.toInt())
                setPadding(pad, pad * 2, pad, pad * 2)
            })
        }
        items.forEach { medicine ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(pad, pad, pad, pad)
                setBackgroundColor(0xFFFFFFFF.toInt())
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val name = TextView(this).apply {
                text = medicine.name
                textSize = 22f
                setTextColor(0xFF183153.toInt())
            }
            val time = TextView(this).apply {
                text = String.format(Locale.US, "%02d:%02d — هر روز", medicine.hour, medicine.minute)
                textSize = 18f
                setTextColor(0xFF536579.toInt())
                setPadding(0, 6, 0, 8)
            }
            val remove = Button(this).apply {
                text = "حذف یادآوری"
                setOnClickListener {
                    ReminderScheduler.cancel(this@MainActivity, medicine)
                    MedicineStore.remove(this@MainActivity, medicine.id)
                    renderList()
                }
            }
            card.addView(name)
            card.addView(time)
            card.addView(remove)
            val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad }
            list.addView(card, lp)
        }
    }

    private fun showAddDialog() {
        val input = EditText(this).apply {
            hint = "نام دارو"
            textSize = 20f
            setSingleLine(true)
        }
        var hour = 8
        var minute = 0
        val timeButton = Button(this).apply {
            text = "انتخاب ساعت: 08:00"
            setOnClickListener {
                TimePickerDialog(this@MainActivity, { _, h, m ->
                    hour = h; minute = m
                    text = String.format(Locale.US, "ساعت انتخاب‌شده: %02d:%02d", h, m)
                }, hour, minute, true).show()
            }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, 0)
            addView(input)
            addView(timeButton)
        }
        AlertDialog.Builder(this)
            .setTitle("افزودن دارو")
            .setView(layout)
            .setPositiveButton("ذخیره") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    val id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
                    val medicine = Medicine(id, name, hour, minute)
                    MedicineStore.add(this, medicine)
                    ReminderScheduler.schedule(this, medicine)
                    renderList()
                    askExactAlarmIfNeeded()
                }
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun askExactAlarmIfNeeded() {
        if (Build.VERSION.SDK_INT >= 31) {
            val alarm = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!alarm.canScheduleExactAlarms()) {
                AlertDialog.Builder(this)
                    .setTitle("اجازه یادآوری دقیق")
                    .setMessage("برای دقیق‌تر بودن ساعت هشدار، اجازه آلارم را در تنظیمات فعال کنید. اگر فعال نکنید، ممکن است هشدار کمی دیرتر برسد.")
                    .setPositiveButton("باز کردن تنظیمات") { _, _ ->
                        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:$packageName")))
                    }
                    .setNegativeButton("بعداً", null)
                    .show()
            }
        }
    }
}
