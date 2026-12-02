package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object ExternalDispatchers {

    fun normalizeIndonesianWaNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun launchWhatsAppDirect(context: Context, phone: String, message: String): Boolean {
        val normalized = normalizeIndonesianWaNumber(phone)
        if (normalized.isBlank()) return false
        val encoded = Uri.encode(message)
        val url = "https://wa.me/$normalized?text=$encoded"
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            copyToClipboard(context, "Pesan WhatsApp", message)
            Toast.makeText(
                context,
                "WhatsApp tidak terpasang. Pesan disalin ke clipboard.",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    fun launchWhatsAppGroup(context: Context, groupUrl: String, message: String): Boolean {
        copyToClipboard(context, "Pesan Grup WhatsApp", message)
        val trimmedUrl = groupUrl.trim()
        return try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(sendIntent)
            true
        } catch (_: Exception) {
            try {
                if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmedUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(viewIntent)
                    Toast.makeText(
                        context,
                        "Pesan telah disalin! Tinggal tempel (paste) di Grup WhatsApp.",
                        Toast.LENGTH_LONG
                    ).show()
                    true
                } else {
                    val chooser = Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, message)
                        },
                        "Kirim ke Grup WhatsApp"
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    true
                }
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "Pesan grup disalin ke clipboard.",
                    Toast.LENGTH_SHORT
                ).show()
                false
            }
        }
    }

    fun launchEmailToGaHead(
        context: Context,
        emailAddress: String,
        subject: String,
        body: String
    ): Boolean {
        val cleanEmail = emailAddress.trim().ifBlank { "kepala.ga@sekolahsmart.sch.id" }
        return try {
            val mailtoUri = Uri.parse(
                "mailto:${Uri.encode(cleanEmail)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
            )
            val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            copyToClipboard(context, "Laporan Email GA", "Kepada: $cleanEmail\nSubjek: $subject\n\n$body")
            Toast.makeText(
                context,
                "Aplikasi email tidak ditemukan. Isi laporan disalin ke clipboard.",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }
}
