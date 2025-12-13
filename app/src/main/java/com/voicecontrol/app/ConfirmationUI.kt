package com.voicecontrol.app

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class ConfirmationUI(private val context: Context) {

    private var dialog: Dialog? = null
    private var confirmCallback: (() -> Unit)? = null
    private var cancelCallback: (() -> Unit)? = null

    fun showConfirmation(
        title: String,
        message: String,
        onConfirm: () -> Unit,
        onCancel: () -> Unit = {}
    ) {
        dismissIfShowing()

        confirmCallback = onConfirm
        cancelCallback = onCancel

        dialog = Dialog(context).apply {
            setContentView(createConfirmationLayout())
            window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setLayout(
                    (context.resources.displayMetrics.widthPixels * 0.85).toInt(),
                    WindowManager.LayoutParams.WRAP_CONTENT
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                } else {
                    @Suppress("DEPRECATION")
                    setType(WindowManager.LayoutParams.TYPE_PHONE)
                }
                addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            setOnDismissListener { resetCallbacks() }

            findViewById<TextView>(R.id.confirmation_title)?.text = title
            findViewById<TextView>(R.id.confirmation_message)?.text = message

            setCancelable(true)
            setCanceledOnTouchOutside(false)
        }

        dialog?.show()
    }

    fun showActionConfirmation(
        actionType: String,
        targetApp: String,
        onConfirm: () -> Unit = {},
        onCancel: () -> Unit = {}
    ) {
        val title = context.getString(R.string.confirm_action_title)
        val message = when (actionType) {
            "OPEN_APP" -> context.getString(R.string.opening_app, targetApp)
            "SEND_MESSAGE" -> context.getString(R.string.sending_message, targetApp)
            else -> "$actionType: $targetApp"
        }

        showConfirmation(title, message, onConfirm, onCancel)
    }

    fun dismissIfShowing() {
        dialog?.let {
            if (it.isShowing) {
                it.dismiss()
            }
        }
        dialog = null
    }

    private fun createConfirmationLayout(): LinearLayout {
        return LinearLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(40, 30, 40, 30)

            addView(createTitleTextView())
            addView(createMessageTextView())
            addView(createButtonContainer())
        }
    }

    private fun createTitleTextView(): TextView {
        return TextView(context).apply {
            id = R.id.confirmation_title
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            textSize = 20f
            setTextColor(Color.BLACK)
            (layoutParams as LinearLayout.LayoutParams).bottomMargin = 16
        }
    }

    private fun createMessageTextView(): TextView {
        return TextView(context).apply {
            id = R.id.confirmation_message
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            textSize = 16f
            setTextColor(Color.GRAY)
            (layoutParams as LinearLayout.LayoutParams).bottomMargin = 24
        }
    }

    private fun createButtonContainer(): LinearLayout {
        return LinearLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.HORIZONTAL

            val confirmBtn = Button(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
                text = context.getString(R.string.button_confirm)
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#4CAF50"))
                setOnClickListener {
                    confirmCallback?.invoke()
                    dismissIfShowing()
                }
                (layoutParams as LinearLayout.LayoutParams).marginEnd = 8
            }

            val cancelBtn = Button(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
                text = context.getString(R.string.button_cancel)
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#F44336"))
                setOnClickListener {
                    cancelCallback?.invoke()
                    dismissIfShowing()
                }
                (layoutParams as LinearLayout.LayoutParams).marginStart = 8
            }

            addView(confirmBtn)
            addView(cancelBtn)
        }
    }

    private fun resetCallbacks() {
        confirmCallback = null
        cancelCallback = null
    }
}
