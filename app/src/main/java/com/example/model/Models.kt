package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class TimeRange(
    val start: String = "",
    val end: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "start" to start,
        "end" to end
    )
}

@Keep
@IgnoreExtraProperties
data class UserModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "user",
    val online: Boolean = false,
    val lastLogin: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val uid: String get() = userId.ifBlank { id }
    val isSupervisor: Boolean get() = normalizeRole(role) == "supervisor"
    val isAdmin: Boolean get() = normalizeRole(role) in listOf("supervisor", "admin")

    companion object {
        const val SUPERVISOR_EMAIL = "kenjirobenji@gmail.com"

        fun isSupervisorEmail(email: String?): Boolean {
            return email?.trim()?.equals(SUPERVISOR_EMAIL, ignoreCase = true) == true
        }

        fun normalizeRole(raw: String?): String {
            return when (raw?.trim()?.lowercase(Locale.ROOT)) {
                "supervisor" -> "supervisor"
                "admin" -> "admin"
                "doctor" -> "doctor"
                "patient", "user" -> "user"
                else -> "user"
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DoctorModel(
    @DocumentId val id: String = "",
    val name: String = "",
    val specialty: String = "",
    val phone: String = "",
    val bio: String = "",
    val experienceYears: Int = 0,
    val avatarUrl: String = "",
    val clinicAddress: String = "",
    val active: Boolean = true,
    val slotDurationMin: Int = 30,
    val schedule: Map<String, List<TimeRange>> = defaultSchedule(),
    val daysOff: List<String> = emptyList(),
    val timezone: String = "Africa/Tunis",
    val consultationFeeMinor: Int = 0,
    val currency: String = "TND",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "specialty" to specialty.trim(),
        "phone" to phone.trim(),
        "bio" to bio.trim(),
        "experienceYears" to experienceYears.coerceIn(0, 80),
        "avatarUrl" to avatarUrl.trim(),
        "clinicAddress" to clinicAddress.trim(),
        "active" to active,
        "slotDurationMin" to slotDurationMin.coerceIn(5, 240),
        "schedule" to schedule.mapValues { (_, ranges) -> ranges.map { it.toMap() } },
        "daysOff" to daysOff,
        "timezone" to timezone.ifBlank { "Africa/Tunis" },
        "consultationFeeMinor" to consultationFeeMinor.coerceAtLeast(0),
        "currency" to currency.ifBlank { "TND" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        val SPECIALTIES = listOf(
            "All",
            "Cardiology",
            "Dermatology",
            "Neurology",
            "Pediatrics",
            "Orthopedics",
            "General Medicine"
        )

        fun defaultSchedule(): Map<String, List<TimeRange>> = mapOf(
            "mon" to listOf(TimeRange("09:00", "12:00"), TimeRange("14:00", "17:00")),
            "tue" to listOf(TimeRange("09:00", "12:00"), TimeRange("14:00", "17:00")),
            "wed" to listOf(TimeRange("09:00", "12:00"), TimeRange("14:00", "17:00")),
            "thu" to listOf(TimeRange("09:00", "12:00"), TimeRange("14:00", "17:00")),
            "fri" to listOf(TimeRange("09:00", "12:00"), TimeRange("14:00", "17:00")),
            "sat" to listOf(TimeRange("09:00", "12:00")),
            "sun" to emptyList()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AppointmentModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientName: String = "",
    val patientEmail: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val specialty: String = "General",
    val date: Timestamp? = null,
    val durationMin: Int = 30,
    val endAt: Timestamp? = null,
    val status: String = "confirmed",
    val reason: String = "",
    val lockId: String = "",
    val amountMinor: Int = 0,
    val currency: String = "TND",
    val cancelledBy: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val dateMillis: Long get() = date?.toDate()?.time ?: 0L
    val endMillis: Long get() = endAt?.toDate()?.time ?: (dateMillis + durationMin * 60_000L)
    val hasValidDate: Boolean get() = dateMillis > 0L

    private val normalizedStatus: String get() = normalizeStatus(status)
    val isCancelled: Boolean get() = normalizedStatus == "cancelled" || status.lowercase(Locale.ROOT).startsWith("cancelled")
    val isConfirmed: Boolean get() = normalizedStatus == "confirmed"
    val isCompleted: Boolean get() = normalizedStatus == "completed"
    val isNoShow: Boolean get() = normalizedStatus == "no_show"

    companion object {
        val ADMIN_STATUS_FILTERS = listOf("All", "Confirmed", "Completed", "Cancelled", "No_show")

        fun normalizeStatus(raw: String?): String {
            return when (raw?.trim()?.lowercase(Locale.ROOT)) {
                null, "", "booked", "pending" -> "confirmed"
                "cancelled", "canceled" -> "cancelled"
                "completed" -> "completed"
                "no_show", "no-show" -> "no_show"
                "confirmed" -> "confirmed"
                else -> "confirmed"
            }
        }

        fun formatSlotKey(epochMillis: Long): String {
            val fmt = SimpleDateFormat("yyyyMMddHHmm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return fmt.format(Date(epochMillis))
        }
    }
}
