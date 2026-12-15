package ir.modemdoctor

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var host: EditText
    private lateinit var username: EditText
    private lateinit var password: EditText
    private lateinit var output: TextView
    private lateinit var runButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(11, 18, 32)
        window.navigationBarColor = Color.rgb(11, 18, 32)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(11, 18, 32))
        }
        fun field(hintText: String, value: String = "", type: Int = InputType.TYPE_CLASS_TEXT): EditText {
            return EditText(this).apply {
                hint = hintText
                setText(value)
                inputType = type
                setTextColor(Color.WHITE)
                setHintTextColor(Color.LTGRAY)
                setPadding(18, 12, 18, 12)
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(70, 95, 125))
            }
        }
        val title = TextView(this).apply {
            text = "Modem Doctor"
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "پایش و بررسی مودم D-Link DSL-2700U"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        host = field("آدرس مودم", "http://192.168.1.1")
        username = field("نام کاربری", "admin")
        password = field("رمز عبور", "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        runButton = Button(this).apply {
            text = "بررسی اتصال و اطلاعات مودم"
            setOnClickListener { inspectModem() }
        }
        output = TextView(this).apply {
            text = "برای شروع، به Wi-Fi مودم متصل شو و اطلاعات ورود را وارد کن."
            textSize = 14f
            setTextColor(Color.rgb(220, 230, 242))
            setPadding(8, 18, 8, 8)
        }
        layout.addView(title)
        layout.addView(subtitle)
        addSpace(layout, 18)
        layout.addView(host)
        layout.addView(username)
        layout.addView(password)
        layout.addView(runButton)
        val scroll = ScrollView(this)
        scroll.addView(output)
        layout.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(layout)
    }

    private fun addSpace(parent: LinearLayout, h: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, h))
    }

    private fun inspectModem() {
        val base = host.text.toString().trim().trimEnd('/')
        val user = username.text.toString()
        val pass = password.text.toString()
        if (!base.startsWith("http://") && !base.startsWith("https://")) {
            output.text = "آدرس باید با http:// یا https:// شروع شود."
            return
        }
        val urlHost = try { URL(base).host } catch (_: Exception) { "" }
        if (!(urlHost == "192.168.1.1" || urlHost.startsWith("192.168.") ||
                    urlHost.startsWith("10.") || urlHost.startsWith("172.16.") ||
                    urlHost.startsWith("172.17.") || urlHost.startsWith("172.18.") ||
                    urlHost.startsWith("172.19.") || urlHost.startsWith("172.2") ||
                    urlHost.startsWith("172.30.") || urlHost.startsWith("172.31."))) {
            output.text = "برای امنیت، فقط آدرس خصوصی شبکه محلی مجاز است."
            return
        }
        runButton.isEnabled = false
        output.text = "در حال اتصال به مودم..."
        thread {
            val result = buildString {
                appendLine("آدرس: $base")
                appendLine()
                val info = fetch("$base/info.html", user, pass)
                appendLine("صفحه وضعیت (info.html):")
                appendLine(if (info.first) "دریافت موفق؛ ${info.second.length} نویسه" else "خطا: ${info.second}")
                if (info.first) {
                    appendLine()
                    appendLine(extractSignals(info.second))
                }
                val stats = fetch("$base/statsifcwan.html", user, pass)
                appendLine()
                appendLine("صفحه آمار (statsifcwan.html):")
                appendLine(if (stats.first) "دریافت موفق؛ ${stats.second.length} نویسه" else "خطا: ${stats.second}")
                if (stats.first) {
                    appendLine()
                    appendLine(extractSignals(stats.second))
                }
                appendLine()
                appendLine("توجه: این نسخه فقط اطلاعات را می‌خواند و هیچ تنظیمی را تغییر نمی‌دهد.")
            }
            runOnUiThread {
                output.text = result
                runButton.isEnabled = true
            }
        }
    }

    private fun fetch(address: String, user: String, pass: String): Pair<Boolean, String> {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                requestMethod = "GET"
                setRequestProperty("Authorization",
                    "Basic " + Base64.getEncoder().encodeToString("$user:$pass".toByteArray(Charsets.UTF_8)))
                setRequestProperty("Connection", "close")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                Pair(true, connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            } else {
                Pair(false, "HTTP $code")
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: e.javaClass.simpleName)
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractSignals(html: String): String {
        val plain = html.replace(Regex("(?is)<script.*?</script>"), " ")
            .replace(Regex("(?is)<style.*?</style>"), " ")
            .replace(Regex("(?is)<[^>]+>"), " ")
            .replace("&nbsp;", " ").replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
        val keys = listOf("ADSL", "SNR", "Attenuation", "Downstream", "Upstream",
            "Showtime", "Link", "Rate", "Error", "HEC", "RS")
        val found = keys.mapNotNull { key ->
            val idx = plain.indexOf(key, ignoreCase = true)
            if (idx >= 0) plain.substring(maxOf(0, idx - 35), minOf(plain.length, idx + 110)) else null
        }.distinct().take(12)
        return if (found.isEmpty()) "صفحه دریافت شد؛ استخراج شاخص‌ها نیازمند تطبیق دقیق‌تر با قالب firmware است."
        else found.joinToString("\n")
    }
}
