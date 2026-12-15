package ir.modemdoctor

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(11, 18, 32))
        }

        val title = TextView(this).apply {
            text = "Modem Doctor"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "بررسی مودم D-Link DSL-2700U"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }

        root.addView(subtitle)

        status = TextView(this).apply {
            text = "برای شروع، به Wi-Fi مودم وصل شو."
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(8, 24, 8, 24)
        }

        val scroll = ScrollView(this)
        scroll.addView(status)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val check = Button(this).apply {
            text = "بررسی اتصال مودم"
            setOnClickListener { checkRouter() }
        }

        root.addView(check)

        setContentView(root)
    }

    private fun checkRouter() {
        status.text = "در حال بررسی..."

        thread {
            val result = try {
                val connection =
                    URL("http://192.168.1.1/").openConnection()
                            as HttpURLConnection

                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                val code = connection.responseCode
                connection.disconnect()

                if (code == 200 || code == 401 || code == 403) {
                    "مودم در دسترس است.\nکد پاسخ: $code"
                } else {
                    "مودم پاسخ داد.\nکد پاسخ: $code"
                }

            } catch (e: Exception) {
                "ارتباط برقرار نشد.\nبه Wi-Fi مودم وصل شو."
            }

            runOnUiThread {
                status.text = result
            }
        }
    }
}