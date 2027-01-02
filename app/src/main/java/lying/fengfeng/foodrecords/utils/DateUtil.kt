package lying.fengfeng.foodrecords.utils

import lying.fengfeng.foodrecords.entities.FoodInfo
import lying.fengfeng.foodrecords.repository.AppRepo
import java.text.ParseException
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Calendar
import java.util.Locale

object DateUtil {

    val oneDayMillis = 24 * 3600 * 1000

    fun dateWithFormat(date: Long, format: String): String {
        if (date == 0L) return ""
        val dateFormatter = SimpleDateFormat(format, Locale.getDefault())
        return dateFormatter.format(date)
    }

    fun dateTimeStamp(dateString: String): Long {
        val dateFormatter = SimpleDateFormat(AppRepo.getDateFormat(), Locale.getDefault())
        return dateFormatter.parse(dateString)?.time ?: 0
    }

    fun todayMillis(): Long {
        val localDate = LocalDate.now()
        val startTime = LocalDateTime.of(localDate, LocalTime.MIDNIGHT)
        val startInstant = startTime.toInstant(ZoneOffset.UTC)
        val startTimestamp = startInstant.toEpochMilli()
        return startTimestamp
    }

    private fun parseDateMillisOrZero(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "0") return 0L
        trimmed.toLongOrNull()?.let { return it }
        for (pattern in listOf(AppRepo.getDateFormat(), "yyyy-MM-dd", "yyyy/MM/dd")) {
            try {
                SimpleDateFormat(pattern, Locale.getDefault()).parse(trimmed)?.time?.let { return it }
            } catch (_: ParseException) {
            }
        }
        return 0L
    }

    fun getRemainingDays(foodInfo: FoodInfo): Pair<Int, Boolean> {
        val productionDate = foodInfo.productionDate
        val shelfLife = foodInfo.shelfLife
        val expirationDate = foodInfo.expirationDate
        val todayBeginningMillis = getBeginningMillis(System.currentTimeMillis())
        // 加1是因爲保質期當天不算過期
        val expirationTimeMillis = if (expirationDate.trim().isEmpty() || expirationDate.trim() == "0") {
            val prodMillis = parseDateMillisOrZero(productionDate)
            val shelfDays = shelfLife.trim().toLongOrNull() ?: 0L
            getBeginningMillis(prodMillis) + shelfDays * oneDayMillis
        } else {
            getBeginningMillis(parseDateMillisOrZero(expirationDate))
        }
        val result = ((expirationTimeMillis - todayBeginningMillis) / oneDayMillis).toInt() + 1
        return if (result > 0) Pair(result, false) else Pair(-result, true)
    }

    fun getExpirationDate(foodInfo: FoodInfo): String {
        val productionDate = foodInfo.productionDate
        val shelfLife = foodInfo.shelfLife
        val expirationDate = foodInfo.expirationDate
        val dateFormatter = SimpleDateFormat(AppRepo.getDateFormat(), Locale.getDefault())
        val expirationTimeMillis = if (expirationDate.trim().isEmpty() || expirationDate.trim() == "0") {
            val prodMillis = parseDateMillisOrZero(productionDate)
            val shelfDays = shelfLife.trim().toLongOrNull() ?: 0L
            prodMillis + shelfDays * 24 * 60 * 60 * 1000
        } else {
            parseDateMillisOrZero(expirationDate)
        }
        return if (expirationTimeMillis == 0L) "" else dateFormatter.format(expirationTimeMillis)
    }

    fun validateDateFormat(date: String): String {
        val parsed = parseDateMillisOrZero(date)
        return parsed.toString()
    }

    fun millisFromNowTo(hour: Int): Long {
        val currentTime = Calendar.getInstance()
        val notificationTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        if (currentTime.after(notificationTime)) {
            notificationTime.add(Calendar.DAY_OF_YEAR, 1)
        }
        return notificationTime.timeInMillis - currentTime.timeInMillis
    }

    private fun getBeginningMillis(ts: Long): Long {
        return (ts - (ts % oneDayMillis))
    }
}
