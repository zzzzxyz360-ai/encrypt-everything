package com.voicecontrol.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.voicecontrol.app.db.AppDatabase
import com.voicecontrol.app.db.VoiceMacro
import com.voicecontrol.app.service.VoiceControlService
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var statusTextView: TextView
    private lateinit var database: AppDatabase
    private val accessibilityManager by lazy {
        getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(createMainLayout())

        initializeDatabase()
        checkAndRequestPermissions()
        updateServiceStatus()
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
    }

    private fun createMainLayout(): LinearLayout {
        return LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.background_light))
            setPadding(20, 20, 20, 20)

            val scrollView = ScrollView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            }

            val contentLayout = LinearLayout(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                orientation = LinearLayout.VERTICAL
                setPadding(10, 10, 10, 10)

                addView(createTitleTextView())
                addView(createStatusSection())
                addView(createAccessibilitySection())
                addView(createSetupGuideSection())
                addView(createDebugSection())
            }

            scrollView.addView(contentLayout)
            addView(scrollView)
            addView(createButtonContainer())
        }
    }

    private fun createTitleTextView(): TextView {
        return TextView(this).apply {
            text = getString(R.string.welcome_title)
            textSize = 28f
            setTextColor(getColor(R.color.text_primary))
            setPadding(0, 0, 0, 20)
        }
    }

    private fun createStatusSection(): LinearLayout {
        return LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.background_white))
            setPadding(15, 15, 15, 15)

            val label = TextView(this@MainActivity).apply {
                text = "Service Status"
                textSize = 18f
                setTextColor(getColor(R.color.text_primary))
            }

            statusTextView = TextView(this@MainActivity).apply {
                text = getString(R.string.status_disabled)
                textSize = 16f
                setTextColor(getColor(R.color.error_red))
                setPadding(0, 10, 0, 0)
            }

            addView(label)
            addView(statusTextView)

            (layoutParams as LinearLayout.LayoutParams).bottomMargin = 15
        }
    }

    private fun createAccessibilitySection(): LinearLayout {
        return LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.background_white))
            setPadding(15, 15, 15, 15)

            val label = TextView(this@MainActivity).apply {
                text = "Accessibility Service"
                textSize = 18f
                setTextColor(getColor(R.color.text_primary))
            }

            val description = TextView(this@MainActivity).apply {
                text = "Enable the Accessibility Service to use voice commands. This allows the app to execute actions on your behalf."
                textSize = 14f
                setTextColor(getColor(R.color.text_secondary))
                setPadding(0, 10, 0, 10)
            }

            val enableBtn = Button(this@MainActivity).apply {
                text = getString(R.string.enable_accessibility)
                setTextColor(getColor(R.color.text_white))
                setBackgroundColor(getColor(R.color.primary_color))
                setPadding(20, 15, 20, 15)
                setOnClickListener { openAccessibilitySettings() }
            }

            addView(label)
            addView(description)
            addView(enableBtn)

            (layoutParams as LinearLayout.LayoutParams).bottomMargin = 15
        }
    }

    private fun createSetupGuideSection(): LinearLayout {
        return LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.background_white))
            setPadding(15, 15, 15, 15)

            val label = TextView(this@MainActivity).apply {
                text = "Setup Guide"
                textSize = 18f
                setTextColor(getColor(R.color.text_primary))
            }

            val step1 = createStepTextView("1. Go to Settings > Accessibility > Services")
            val step2 = createStepTextView("2. Find and enable 'Voice Control Service'")
            val step3 = createStepTextView("3. Grant required permissions when prompted")
            val step4 = createStepTextView("4. Return to this app to configure voice commands")
            val step5 = createStepTextView("5. For wireless debugging: Enable Developer Mode on your PC")

            addView(label)
            addView(step1)
            addView(step2)
            addView(step3)
            addView(step4)
            addView(step5)

            (layoutParams as LinearLayout.LayoutParams).bottomMargin = 15
        }
    }

    private fun createStepTextView(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(getColor(R.color.text_secondary))
            setPadding(0, 8, 0, 8)
        }
    }

    private fun createDebugSection(): LinearLayout {
        return LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.background_white))
            setPadding(15, 15, 15, 15)

            val label = TextView(this@MainActivity).apply {
                text = "Wireless Debugging Setup"
                textSize = 18f
                setTextColor(getColor(R.color.text_primary))
            }

            val debugInfo = TextView(this@MainActivity).apply {
                text = "To enable wireless debugging from your PC:\n" +
                        "1. Enable Developer Mode (Settings > About Phone, tap Build Number 7 times)\n" +
                        "2. Enable 'Wireless debugging' in Developer Options\n" +
                        "3. Select 'Pair using QR code' or 'Pair using pairing code'\n" +
                        "4. Run: adb pair <device-ip>:port <code>\n" +
                        "5. Run: adb connect <device-ip>:port"
                textSize = 13f
                setTextColor(getColor(R.color.text_secondary))
                setPadding(0, 10, 0, 0)
            }

            addView(label)
            addView(debugInfo)
        }
    }

    private fun createButtonContainer(): LinearLayout {
        return LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.HORIZONTAL
            setPadding(10, 10, 10, 10)

            val viewLogsBtn = Button(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "View Logs"
                setTextColor(getColor(R.color.text_white))
                setBackgroundColor(getColor(R.color.primary_color))
                setPadding(20, 15, 20, 15)
                setOnClickListener { showActionLogs() }
                (layoutParams as LinearLayout.LayoutParams).marginEnd = 10
            }

            val settingsBtn = Button(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "Settings"
                setTextColor(getColor(R.color.text_white))
                setBackgroundColor(getColor(R.color.primary_dark_color))
                setPadding(20, 15, 20, 15)
                setOnClickListener { openSettings() }
            }

            addView(viewLogsBtn)
            addView(settingsBtn)
        }
    }

    private fun initializeDatabase() {
        database = Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        ).build()

        lifecycleScope.launch {
            try {
                val existingMacros = database.voiceMacroDao().getAllEnabledMacros()
                if (existingMacros.isEmpty()) {
                    createDefaultMacros()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private suspend fun createDefaultMacros() {
        val defaultMacros = listOf(
            VoiceMacro(
                voiceCommand = "open whatsapp",
                actionType = "OPEN_APP",
                targetApp = "com.whatsapp"
            ),
            VoiceMacro(
                voiceCommand = "open messenger",
                actionType = "OPEN_APP",
                targetApp = "com.facebook.orca"
            ),
            VoiceMacro(
                voiceCommand = "open gmail",
                actionType = "OPEN_APP",
                targetApp = "com.google.android.gm"
            ),
            VoiceMacro(
                voiceCommand = "open contacts",
                actionType = "OPEN_CONTACTS",
                targetApp = ""
            )
        )

        defaultMacros.forEach { macro ->
            database.voiceMacroDao().insertMacro(macro)
        }
    }

    private fun checkAndRequestPermissions() {
        val permissions = listOf(
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.READ_CONTACTS,
            android.Manifest.permission.WRITE_CONTACTS,
            android.Manifest.permission.INTERNET
        )

        val missingPermissions = permissions.filter {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                false
            }
        }

        if (missingPermissions.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(missingPermissions.toTypedArray(), 100)
        }
    }

    private fun updateServiceStatus() {
        val isServiceEnabled = isAccessibilityServiceEnabled()
        val statusText = if (isServiceEnabled) {
            getString(R.string.status_enabled)
        } else {
            getString(R.string.status_disabled)
        }
        statusTextView.text = statusText
        statusTextView.setTextColor(
            if (isServiceEnabled) getColor(R.color.success_green) else getColor(R.color.error_red)
        )
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""

        return enabledServices.contains(packageName + "/" + VoiceControlService::class.java.name)
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
    }

    private fun showActionLogs() {
        lifecycleScope.launch {
            try {
                val actions = database.actionHistoryDao().getRecentActions()
                val logText = if (actions.isEmpty()) {
                    "No action logs yet"
                } else {
                    actions.take(10).joinToString("\n") { action ->
                        "${action.voiceCommand} - ${action.status}"
                    }
                }

                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Recent Actions")
                    .setMessage(logText)
                    .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                    .show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun openSettings() {
        AlertDialog.Builder(this)
            .setTitle("Settings")
            .setMessage("Voice command settings panel.\nFeature coming soon.")
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}
