/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities
 * File: TestNotificationUtil.kt
 * Description: Realistic test notification generator for Dynamic Island preview with rich apps and actions.
 */

package com.sameerasw.essentials.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.domain.model.NotificationActionItem
import androidx.annotation.StringRes
import pl.nes0x.nesland.R

object TestNotificationUtil {

    private data class Message(@StringRes val sender: Int, @StringRes val title: Int, @StringRes val body: Int)

    private data class AppPreset(
        @StringRes val appName: Int,
        val packageName: String,
        val color: Int,
        val iconLetter: String,
        val messages: List<Message>,
        val sampleActions: List<List<NotificationActionItem>>
    )

    private fun apps(context: Context) = listOf(
        AppPreset(
            appName = R.string.sample_whatsapp,
            packageName = "com.whatsapp",
            color = 0xFF25D366.toInt(),
            iconLetter = "W",
            messages = listOf(
                Message(R.string.sample_whatsapp_1_sender, R.string.sample_whatsapp_1_sender, R.string.sample_whatsapp_1_body),
                Message(R.string.sample_whatsapp_2_sender, R.string.sample_whatsapp_2_sender, R.string.sample_whatsapp_2_body),
                Message(R.string.sample_whatsapp_3_sender, R.string.sample_whatsapp_3_sender, R.string.sample_whatsapp_3_body),
            ),
            sampleActions = listOf(
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_reply), isQuickReply = true, actionKey = "wa_reply"),
                    NotificationActionItem(title = context.getString(R.string.sample_mark_read), isQuickReply = false, actionKey = "wa_read")
                ),
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_reply), isQuickReply = true, actionKey = "wa_reply"),
                    NotificationActionItem(title = context.getString(R.string.sample_mute), isQuickReply = false, actionKey = "wa_mute")
                )
            )
        ),
        AppPreset(
            appName = R.string.sample_telegram,
            packageName = "org.telegram.messenger",
            color = 0xFF24A1DE.toInt(),
            iconLetter = "T",
            messages = listOf(
                Message(R.string.sample_telegram_1_sender, R.string.sample_telegram_1_sender, R.string.sample_telegram_1_body),
                Message(R.string.sample_telegram_2_sender, R.string.sample_telegram_2_sender, R.string.sample_telegram_2_body),
            ),
            sampleActions = listOf(
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_reply), isQuickReply = true, actionKey = "tg_reply"),
                    NotificationActionItem(title = context.getString(R.string.sample_mark_read), isQuickReply = false, actionKey = "tg_read")
                )
            )
        ),
        AppPreset(
            appName = R.string.sample_gmail,
            packageName = "com.google.android.gm",
            color = 0xFFEA4335.toInt(),
            iconLetter = "M",
            messages = listOf(
                Message(R.string.sample_gmail_1_sender, R.string.sample_gmail_1_title, R.string.sample_gmail_1_body),
                Message(R.string.sample_gmail_2_sender, R.string.sample_gmail_2_title, R.string.sample_gmail_2_body),
            ),
            sampleActions = listOf(
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_archive), isQuickReply = false, actionKey = "gm_archive"),
                    NotificationActionItem(title = context.getString(R.string.sample_reply), isQuickReply = true, actionKey = "gm_reply")
                ),
                listOf(
                    NotificationActionItem(title = context.getString(R.string.action_delete), isQuickReply = false, actionKey = "gm_delete"),
                    NotificationActionItem(title = context.getString(R.string.sample_mark_read), isQuickReply = false, actionKey = "gm_read")
                )
            )
        ),
        AppPreset(
            appName = R.string.sample_github,
            packageName = "com.github.android",
            color = 0xFF24292E.toInt(),
            iconLetter = "G",
            messages = listOf(
                Message(R.string.sample_github, R.string.sample_github_1_title, R.string.sample_github_1_body),
                Message(R.string.sample_github, R.string.sample_github_2_title, R.string.sample_github_2_body),
            ),
            sampleActions = listOf(
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_changes), isQuickReply = false, actionKey = "gh_view"),
                    NotificationActionItem(title = context.getString(R.string.sample_approve), isQuickReply = false, actionKey = "gh_approve")
                ),
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_reply), isQuickReply = true, actionKey = "gh_reply")
                )
            )
        ),
        AppPreset(
            appName = R.string.sample_messages,
            packageName = "com.google.android.apps.messaging",
            color = 0xFF1A73E8.toInt(),
            iconLetter = "SMS",
            messages = listOf(
                Message(R.string.sample_messages_1_sender, R.string.sample_messages_1_sender, R.string.sample_messages_1_body),
                Message(R.string.sample_messages_2_sender, R.string.sample_messages_2_sender, R.string.sample_messages_2_body),
            ),
            sampleActions = listOf(
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_reply), isQuickReply = true, actionKey = "msg_reply"),
                    NotificationActionItem(title = context.getString(R.string.island_otp_copy), isQuickReply = false, actionKey = "msg_copy")
                ),
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_mark_read), isQuickReply = false, actionKey = "msg_read")
                )
            )
        ),
        AppPreset(
            appName = R.string.sample_slack,
            packageName = "com.Slack",
            color = 0xFF4A154B.toInt(),
            iconLetter = "S",
            messages = listOf(
                Message(R.string.sample_whatsapp_3_sender, R.string.sample_whatsapp_3_sender, R.string.sample_slack_1_body),
                Message(R.string.sample_slack_2_sender, R.string.sample_slack_2_sender, R.string.sample_slack_2_body),
            ),
            sampleActions = listOf(
                listOf(
                    NotificationActionItem(title = context.getString(R.string.sample_reply), isQuickReply = true, actionKey = "slack_reply"),
                    NotificationActionItem(title = context.getString(R.string.sample_channel), isQuickReply = false, actionKey = "slack_open")
                )
            )
        )
    )

    private fun generateAppBitmap(letter: String, bgColor: Int): Bitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(rect, 24f, 24f, paint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (letter.length > 1) 32f else 46f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val fontMetrics = textPaint.fontMetrics
        val yPos = (size / 2f) - ((fontMetrics.descent + fontMetrics.ascent) / 2f)
        canvas.drawText(letter, size / 2f, yPos, textPaint)

        return bitmap
    }

    /**
     * Generates a realistic test notification alert for Island preview
     */
    fun generateRandomNotification(context: Context): ActiveNotificationAlert {
        val preset = apps(context).random()
        val message = preset.messages.random()
        val actions = preset.sampleActions.randomOrNull() ?: emptyList()
        val mockIcon = generateAppBitmap(preset.iconLetter, preset.color)

        return ActiveNotificationAlert(
            key = "simulated_${preset.packageName}_${System.currentTimeMillis()}",
            packageName = preset.packageName,
            title = context.getString(message.title),
            text = context.getString(message.body),
            icon = mockIcon,
            contentIntent = null,
            timestamp = System.currentTimeMillis(),
            appColor = preset.color,
            senderName = context.getString(message.sender),
            appName = context.getString(preset.appName),
            appIcon = mockIcon,
            actions = actions
        )
    }
}
