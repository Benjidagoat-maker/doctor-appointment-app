package com.example.util

import com.example.model.AppointmentModel
import com.example.model.DoctorModel
import java.util.Calendar
import java.util.Locale

object SlotGenerator {

    fun weekdayKey(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "mon"
        Calendar.TUESDAY -> "tue"
        Calendar.WEDNESDAY -> "wed"
        Calendar.THURSDAY -> "thu"
        Calendar.FRIDAY -> "fri"
        Calendar.SATURDAY -> "sat"
        Calendar.SUNDAY -> "sun"
        else -> "mon"
    }

    fun formatDayString(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)
    }

    fun formatDayString(calendar: Calendar): String {
        return formatDayString(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun isSelectableDay(doctor: DoctorModel, dayMillis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = dayMillis }
        val dayStr = formatDayString(cal)
        if (doctor.daysOff.contains(dayStr)) return false
        val key = weekdayKey(cal.get(Calendar.DAY_OF_WEEK))
        return doctor.schedule[key].orEmpty().isNotEmpty()
    }

    fun slotsFor(
        doctor: DoctorModel,
        dayMillis: Long,
        bookedSlotKeys: Set<String>,
        currentTimeMillis: Long = System.currentTimeMillis(),
        minLeadTimeMillis: Long = 60 * 60_000L
    ): List<Long> {
        if (!doctor.active) return emptyList()

        val dayCal = Calendar.getInstance().apply {
            timeInMillis = dayMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dayStr = formatDayString(dayCal)
        if (doctor.daysOff.contains(dayStr)) return emptyList()

        val key = weekdayKey(dayCal.get(Calendar.DAY_OF_WEEK))
        val ranges = doctor.schedule[key].orEmpty()
        if (ranges.isEmpty()) return emptyList()

        val cutoffMillis = currentTimeMillis + minLeadTimeMillis
        val stepMin = if (doctor.slotDurationMin > 0) doctor.slotDurationMin else 30
        val stepMillis = stepMin * 60_000L

        val availableSlots = mutableListOf<Long>()

        for (range in ranges) {
            if (range.start.isBlank() || range.end.isBlank()) continue
            val startParts = range.start.split(":")
            val endParts = range.end.split(":")
            if (startParts.size < 2 || endParts.size < 2) continue

            val startHour = startParts[0].toIntOrNull() ?: continue
            val startMin = startParts[1].toIntOrNull() ?: continue
            val endHour = endParts[0].toIntOrNull() ?: continue
            val endMin = endParts[1].toIntOrNull() ?: continue

            val currentCal = (dayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, startHour)
                set(Calendar.MINUTE, startMin)
            }
            val endCal = (dayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, endHour)
                set(Calendar.MINUTE, endMin)
            }

            var currentMillis = currentCal.timeInMillis
            val endMillis = endCal.timeInMillis

            while (currentMillis + stepMillis <= endMillis) {
                if (currentMillis > cutoffMillis) {
                    val slotKey = AppointmentModel.formatSlotKey(currentMillis)
                    if (!bookedSlotKeys.contains(slotKey)) {
                        availableSlots.add(currentMillis)
                    }
                }
                currentMillis += stepMillis
            }
        }

        return availableSlots.sorted()
    }
}
