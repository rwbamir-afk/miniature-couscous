package ir.reminder.medicine

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var countLabel: TextView
    private val pad get() = dp(18)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
        buildScreen()
        ReminderScheduler.scheduleAll(this)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
    }

    private fun rounded(color: Int, radius: Int, strokeColor: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != null) setStroke(dp(1), strokeColor)
        }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(18), dp(18), dp(18), dp(12))
            setBackgroundColor(Color.rgb(246, 248, 244))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(22))
            background = rounded(Color.rgb(30, 91, 72), 24)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        header.addView(label("یادآور دارو", 27f, Color.WHITE, true))
        header.addView(label("برنامه‌ی داروهای روزانه", 16f, Color.rgb(222, 241, 231)).apply {
            setPadding(0, dp(7), 0, dp(16))
        })
        val summary = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        summary.addView(label("یادآوری‌های ثبت‌شده", 14f, Color.rgb(230, 245, 235)),
            LinearLayout.LayoutParams(0, -2, 1f))
        countLabel = label("۰ دارو", 16f, Color.WHITE, true).apply {
            background = rounded(Color.rgb(53, 119, 93), 30)
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }
        summary.addView(countLabel)
        header.addView(summary)
        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(22) })

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        section.addView(label("داروهای من", 21f, Color.rgb(37, 57, 48), true),
            LinearLayout.LayoutParams(0, -2, 1f))
        section.addView(label("هر روز", 14f, Color.rgb(87, 112, 98)))
        root.addView(section, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(list)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val add = Button(this).apply {
            text = "＋   افزودن داروی جدید"
            textSize = 18f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = rounded(Color.rgb(42, 120, 88), 18)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { showAddDialog() }
        }
        root.addView(add, LinearLayout.LayoutParams(-1, dp(58)).apply {
            topMargin = dp(12)
            bottomMargin = dp(8)
        })
        root.addView(label("برای تغییر ساعت، یادآوری را حذف و دوباره ثبت کنید.", 12f, Color.rgb(112, 126, 116)).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(3), 0, dp(3))
        })
        setContentView(root)
        renderList()
    }

    private fun renderList() {
        list.removeAllViews()
        val items = MedicineStore.all(this)
        countLabel.text = "${items.size} دارو"
        if (items.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(22), dp(30), dp(22), dp(30))
                background = rounded(Color.WHITE, 22, Color.rgb(225, 234, 225))
            }
            empty.addView(label("＋", 34f, Color.rgb(55, 130, 94), true).apply { gravity = Gravity.CENTER })
            empty.addView(label("هنوز دارویی ثبت نشده", 19f, Color.rgb(45, 65, 53), true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(6))
            })
            empty.addView(label("برای شروع، داروی موردنظر را اضافه کنید.", 14f, Color.rgb(105, 119, 108)).apply {
                gravity = Gravity.CENTER
            })
            list.addView(empty)
        }
        items.forEach { medicine ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(16), dp(18), dp(16))
                background = rounded(Color.WHITE, 20, Color.rgb(229, 235, 228))
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            top.addView(label("✚", 20f, Color.rgb(42, 120, 88), true).apply {
                gravity = Gravity.CENTER
                background = rounded(Color.rgb(232, 244, 235), 14)
                setPadding(dp(12), dp(10), dp(12), dp(10))
            })
            top.addView(label(medicine.name, 20f, Color.rgb(37, 57, 48), true),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(12); marginEnd = dp(8) })
            card.addView(top)

            val timeRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(0, dp(14), 0, dp(12))
            }
            timeRow.addView(label("◷", 19f, Color.rgb(42, 120, 88), true))
            timeRow.addView(label(String.format(Locale.US, "%02d:%02d", medicine.hour, medicine.minute), 24f, Color.rgb(36, 75, 57), true).apply {
                setPadding(dp(8), 0, dp(8), 0)
            })
            timeRow.addView(label("هر روز", 14f, Color.rgb(102, 119, 107)))
            card.addView(timeRow)

            val remove = Button(this).apply {
                text = "حذف یادآوری"
                textSize = 14f
                isAllCaps = false
                setTextColor(Color.rgb(160, 72, 65))
                background = rounded(Color.rgb(255, 244, 241), 12)
                setOnClickListener {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("حذف یادآوری")
                        .setMessage("یادآوری «${medicine.name}» حذف شود؟")
                        .setNegativeButton("انصراف", null)
                        .setPositiveButton("حذف") { _, _ ->
                            ReminderScheduler.cancel(this@MainActivity, medicine)
                            MedicineStore.remove(this@MainActivity, medicine.id)
                            renderList()
                        }.show()
                }
            }
            card.addView(remove, LinearLayout.LayoutParams(-1, dp(46)))
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
    }

    private fun showAddDialog() {
        val input = EditText(this).apply {
            hint = "مثلاً: قرص صبح"
            textSize = 18f
            setSingleLine(true)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.rgb(247, 249, 246), 14, Color.rgb(218, 229, 218))
        }
        var hour = 8
        var minute = 0
        val timeButton = Button(this).apply {
            text = "◷   انتخاب ساعت: 08:00"
            textSize = 17f
            isAllCaps = false
            setTextColor(Color.rgb(39, 91, 66))
            background = rounded(Color.rgb(231, 243, 234), 14)
            setOnClickListener {
                TimePickerDialog(this@MainActivity, { _, h, m ->
                    hour = h
                    minute = m
                    text = String.format(Locale.US, "◷   ساعت انتخاب‌شده: %02d:%02d", h, m)
                }, hour, minute, true).show()
            }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(label("نام دارو", 15f, Color.rgb(67, 86, 72), true).apply {
                setPadding(0, 0, 0, dp(7))
            })
            addView(input, LinearLayout.LayoutParams(-1, dp(54)))
            addView(timeButton, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(14) })
        }
        AlertDialog.Builder(this)
            .setTitle("افزودن داروی جدید")
            .setView(layout)
            .setPositiveButton("ذخیره یادآوری") { _, _ ->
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
