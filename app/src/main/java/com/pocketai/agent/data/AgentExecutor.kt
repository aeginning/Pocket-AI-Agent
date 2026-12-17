package com.pocketai.agent.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

object AgentExecutor {
    fun execute(context: Context, action: AgentAction): String {
        return when (action.type) {
            "open_url" -> {
                val uri = Uri.parse(action.value.trim())
                require(uri.scheme == "https" || uri.scheme == "http") { "仅允许打开 HTTP/HTTPS 网页地址。" }
                val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                "已交给系统浏览器打开"
            }
            "save_note" -> {
                AppPrefs.addNote(context, action.value)
                "已保存到本机便笺"
            }
            "copy_text" -> {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("AI 智能体文本", action.value))
                "已复制到剪贴板"
            }
            else -> throw IllegalArgumentException("不支持的动作类型：${action.type}")
        }
    }
}