
package ir.modemdoctor

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.util.Base64
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var username: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    private lateinit var prefs: android.content.SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val masterKey = MasterKey.Builder(this)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = EncryptedSharedPreferences.create(
            this,
            "modem_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(11, 18, 32))
        }

        fun label(value: String): TextView {
            return TextView(this).apply {
                text = value
                textSize = 16f
                setTextColor(Color.WHITE)
                setPadding(0, 12, 0, 6)
            }
        }

        root.addView(TextView(this).apply {
            text = "Modem Doctor"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        })

        root.addView(label("ورود به مودم D-Link DSL-2700U"))

        username = EditText(this).apply {
            hint = "نام کاربری"
            setSingleLine()
            setText(prefs.getString("username", "admin"))
        }
        root.addView(username)

        password = EditText(this).apply {
            hint = "رمز عبور مودم"
            setSingleLine()
            inputType = 129
            setText(prefs.getString("password", ""))
        }
        root.addView(password)

        val login = Button(this).apply {
            text = "ورود و بررسی مودم"
            setOnClickListener { connectToModem() }
        }
        root.addView(login)

        val clear = Button(this).apply {
            text = "پاک کردن اطلاعات ذخیره‌شده"
            setOnClickListener {
                prefs.edit().clear().apply()
                username.setText("admin")
                password.text.clear()
                status.text = "اطلاعات ورود پاک شد."
            }
        }
        root.addView(clear)

        status = TextView(this).apply {
            text = "برای اتصال، رمز مودم را وارد کن."
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 24, 0, 12)
        }

        val scroll = ScrollView(this)
        scroll.addView(status)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
    }

    private fun connectToModem() {
        val user = username.text.toString().trim()
        val pass = password.text.toString()

        if (user.isBlank() || pass.isBlank()) {
            status.text = "نام کاربری و رمز عبور را وارد کن."
            return
        }

        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(password.windowToken, 0)

        status.text = "در حال اتصال و دریافت اطلاعات مودم..."

        thread {
            val result = try {
                val credentials = Base64.encodeToString(
                    "$user:$pass".toByteArray(Charsets.UTF_8),
                    Base64.NO_WRAP
                )

                val connection = (URL(
                    "http://192.168.1.1/info.html"
                ).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = false
                    setRequestProperty(
                        "Authorization",
                        "Basic $credentials"
                    )
                }

                val code = connection.responseCode

                if (code == 200) {
                    val html = connection.inputStream
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }

                    prefs.edit()
                        .putString("username", user)
                        .putString("password", pass)
                        .apply()

                    val readable = html
                        .replace(
                            Regex("(?is)<script.*?</script>"),
                            ""
                        )
                        .replace(
                            Regex("(?is)<style.*?</style>"),
                            ""
                        )
                        .replace(Regex("<[^>]*>"), " ")
                        .replace("&nbsp;", " ")
                        .replace("&amp;", "&")
                        .replace(Regex("\\s+"), " ")
                        .trim()

                    connection.disconnect()

                    if (readable.isBlank()) {
                        "ورود موفق بود، اما صفحه اطلاعات خالی است."
                    } else {
                        "ورود موفق بود.\n\nاطلاعات دریافتی:\n$readable"
                    }

                } else {
                    connection.disconnect()

                    when (code) {
                        401, 403 -> "نام کاربری یا رمز عبور پذیرفته نشد. کد: $code"
                        404 -> "صفحه info.html پیدا نشد. کد: 404"
                        else -> "پاسخ مودم: HTTP $code"
                    }
                }

            } catch (e: Exception) {
                "خطا در اتصال: ${e.javaClass.simpleName}\n${e.message ?: ""}"
            }

            runOnUiThread {
                status.text = result
            }
        }
    }
}
