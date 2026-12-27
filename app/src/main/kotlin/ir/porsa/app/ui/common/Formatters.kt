package ir.porsa.app.ui.common

import androidx.annotation.DrawableRes
import ir.porsa.app.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(PERSIAN_DIGITS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun Int.toPersianDigits(): String = toString().toPersianDigits()

fun formatTimerSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs).toPersianDigits()
}

fun formatPersianDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US)
    return sdf.format(Date(millis)).toPersianDigits()
}

@DrawableRes
fun resolveTestCoverRes(coverRes: String): Int = when (coverRes) {
    "cover_mbti" -> R.drawable.cover_mbti
    "cover_raven_apm" -> R.drawable.cover_raven_apm
    "cover_bdi_ii" -> R.drawable.cover_bdi_ii
    "cover_holland" -> R.drawable.cover_holland
    "cover_gardner_mii" -> R.drawable.cover_gardner_mii
    "cover_neo_pir" -> R.drawable.cover_neo_pir
    "cover_baron_eq" -> R.drawable.cover_baron_eq
    "cover_raven_spm" -> R.drawable.cover_raven_spm
    "cover_sain_spin" -> R.drawable.cover_sain_spin
    "cover_pfs" -> R.drawable.cover_pfs
    else -> R.drawable.cover_mbti
}
