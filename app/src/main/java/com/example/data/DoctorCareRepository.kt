package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppointmentModel
import com.example.model.DoctorModel
import com.example.model.UserModel
import com.example.util.AppException
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class DoctorCareRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // =====================================================================
    // DOCTORS
    // =====================================================================

    fun observeDoctors(): Flow<List<DoctorModel>> = flow {
        val uid = requireUserId()
        val path = "doctors"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DoctorModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDoctorBookedSlots(doctorId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        if (doctorId.isBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "doctors/$doctorId/bookedSlots"
        emitAll(
            db.collection("doctors").document(doctorId).collection("bookedSlots")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addDoctor(doctor: DoctorModel): Result<Unit> {
        val docRef = db.collection("doctors").document()
        return try {
            requireUserId()
            require(doctor.name.isNotBlank()) { "Doctor name is required." }
            require(doctor.specialty.isNotBlank()) { "Specialty is required." }
            docRef.set(doctor.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setDoctorAvailability(doctorId: String, active: Boolean): Result<Unit> {
        val path = "doctors/$doctorId"
        return try {
            requireUserId()
            require(doctorId.isNotBlank()) { "Doctor ID is required." }
            db.collection("doctors").document(doctorId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDoctor(doctorId: String): Result<Unit> {
        val path = "doctors/$doctorId"
        return try {
            requireUserId()
            require(doctorId.isNotBlank()) { "Doctor ID is required." }
            db.collection("doctors").document(doctorId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // =====================================================================
    // USERS & ADMINS (ADMIN MONITOR)
    // =====================================================================

    fun observeAllUsers(): Flow<List<UserModel>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<UserModel> { it.online }
                            .thenBy { it.name.lowercase() }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdminIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "admins"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun requireSupervisorUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("User must be signed in with Google.")
        if (!UserModel.isSupervisorEmail(user.email) || !user.isEmailVerified) {
            throw AppException("Only the supervisor (${UserModel.SUPERVISOR_EMAIL}) can manage admin access.")
        }
        return user.uid
    }

    suspend fun grantAdmin(targetUser: UserModel): Result<Unit> {
        val targetUid = targetUser.uid
        val path = "admins/$targetUid"
        return try {
            val supervisorUid = requireSupervisorUid()
            if (targetUid.isBlank()) {
                throw AppException("Invalid user ID.")
            }
            if (UserModel.isSupervisorEmail(targetUser.email)) {
                throw AppException("${UserModel.SUPERVISOR_EMAIL} is already the supervisor.")
            }
            val cleanEmail = targetUser.email.trim().take(200)
            if (cleanEmail.length < 3) {
                throw AppException("A valid email address is required to grant admin access.")
            }
            db.collection("admins").document(targetUid).set(
                mapOf(
                    "userId" to targetUid,
                    "email" to cleanEmail,
                    "grantedBy" to supervisorUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun grantAdminByEmail(email: String): Result<UserModel> {
        val cleanEmail = email.trim()
        val path = "admins"
        return try {
            requireSupervisorUid()
            if (cleanEmail.length < 3 || !cleanEmail.contains("@")) {
                throw AppException("Enter a valid email address.")
            }
            if (UserModel.isSupervisorEmail(cleanEmail)) {
                throw AppException("${UserModel.SUPERVISOR_EMAIL} is already the supervisor.")
            }

            // Query registered users and match case-insensitively so any capitalization works
            val exactMatch = db.collection("users")
                .whereEqualTo("email", cleanEmail)
                .limit(1)
                .get()
                .await()
                .toObjects(UserModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull()

            val targetUser = exactMatch ?: db.collection("users")
                .get()
                .await()
                .toObjects(UserModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull { it.email.trim().equals(cleanEmail, ignoreCase = true) }
                ?: throw AppException(
                    "No registered user found for $cleanEmail. Ask them to sign in with Google once first."
                )

            grantAdmin(targetUser).getOrThrow()
            Result.success(targetUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeAdmin(targetUser: UserModel): Result<Unit> {
        val targetUid = targetUser.uid
        val path = "admins/$targetUid"
        return try {
            val supervisorUid = requireSupervisorUid()
            if (targetUid.isBlank()) {
                throw AppException("Invalid user ID.")
            }
            if (targetUid == supervisorUid || UserModel.isSupervisorEmail(targetUser.email)) {
                throw AppException("Supervisor privileges cannot be revoked.")
            }
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // =====================================================================
    // APPOINTMENTS
    // =====================================================================

    fun observeUserAppointments(userId: String): Flow<List<AppointmentModel>> = flow {
        val uid = requireUserId()
        if (uid != userId) {
            throw IllegalStateException("Refusing to observe another user's appointments.")
        }
        val path = "appointments"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppointmentModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.hasValidDate }
                        .sortedByDescending { it.dateMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllAppointments(): Flow<List<AppointmentModel>> = flow {
        val uid = requireUserId()
        val path = "appointments"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppointmentModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.hasValidDate }
                        .sortedByDescending { it.dateMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun bookAppointment(
        doctor: DoctorModel,
        slotMillis: Long,
        reason: String
    ): Result<String> {
        val apptRef = db.collection("appointments").document()
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Please sign in to book.")
            val uid = user.uid

            if (!doctor.active) {
                throw AppException("This doctor is currently unavailable.")
            }
            val now = System.currentTimeMillis()
            if (slotMillis < now + 15 * 60_000L) {
                throw AppException("Choose an appointment at least 15 minutes from now.")
            }
            if (slotMillis > now + 60L * 24 * 60 * 60_000L) {
                throw AppException("Appointments can only be booked up to 60 days ahead.")
            }
            val trimmedReason = reason.trim()
            if (trimmedReason.length > 500) {
                throw AppException("The appointment reason must be 500 characters or fewer.")
            }

            // Client pre-check for max 3 upcoming active appointments & no overlap
            val existingMine = db.collection("appointments")
                .whereEqualTo("userId", uid)
                .get()
                .await()
                .toObjects(AppointmentModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val activeUpcoming = existingMine.filter {
                !it.isCancelled && !it.isCompleted && it.dateMillis > now
            }
            if (activeUpcoming.size >= 3) {
                throw AppException("Maximum of 3 upcoming active appointments reached.")
            }

            val prelimDurationMin = doctor.slotDurationMin.coerceIn(5, 240)
            val prelimEndMillis = slotMillis + prelimDurationMin * 60_000L
            val hasOverlap = activeUpcoming.any { existing ->
                slotMillis < existing.endMillis && prelimEndMillis > existing.dateMillis
            }
            if (hasOverlap) {
                throw AppException("You already have an appointment during this time.")
            }

            val lockId = AppointmentModel.formatSlotKey(slotMillis)
            val slotLockRef = db.collection("doctors").document(doctor.id)
                .collection("bookedSlots").document(lockId)
            val doctorRef = db.collection("doctors").document(doctor.id)
            val userRef = db.collection("users").document(uid)

            db.runTransaction { transaction ->
                val doctorSnap = transaction.get(doctorRef)
                val userSnap = transaction.get(userRef)
                val slotSnap = transaction.get(slotLockRef)

                if (!doctorSnap.exists() || doctorSnap.getBoolean("active") != true) {
                    throw AppException("Doctor unavailable.")
                }
                if (slotSnap.exists()) {
                    throw AppException("This appointment time was just taken.")
                }

                // Read canonical doctor fields so server-side rules cross-check passes cleanly
                val canonicalDoctorName = doctorSnap.getString("name")?.takeIf { it.isNotBlank() }
                    ?: doctor.name
                val canonicalSpecialty = doctorSnap.getString("specialty")?.takeIf { it.isNotBlank() }
                    ?: doctor.specialty.ifBlank { "General" }
                val canonicalDurationMin = (doctorSnap.getLong("slotDurationMin")?.toInt()
                    ?: doctor.slotDurationMin).coerceIn(5, 240)
                val canonicalFeeMinor = (doctorSnap.getLong("consultationFeeMinor")?.toInt()
                    ?: doctor.consultationFeeMinor).coerceAtLeast(0)
                val canonicalCurrency = doctorSnap.getString("currency")?.takeIf { it.isNotBlank() }
                    ?: doctor.currency.ifBlank { "TND" }

                val startTs = Timestamp(Date(slotMillis))
                val endTs = Timestamp(Date(slotMillis + canonicalDurationMin * 60_000L))

                val patientName = userSnap.getString("name")?.takeIf { it.isNotBlank() }
                    ?: user.displayName.orEmpty().ifBlank { "Patient" }
                val patientEmail = userSnap.getString("email")?.takeIf { it.isNotBlank() }
                    ?: user.email.orEmpty()

                transaction.set(
                    slotLockRef,
                    mapOf(
                        "doctorId" to doctor.id,
                        "userId" to uid,
                        "appointmentId" to apptRef.id,
                        "startAt" to startTs,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    apptRef,
                    mapOf(
                        "userId" to uid,
                        "patientName" to patientName.take(100),
                        "patientEmail" to patientEmail.take(200),
                        "doctorId" to doctor.id,
                        "doctorName" to canonicalDoctorName.take(100),
                        "specialty" to canonicalSpecialty.take(60),
                        "date" to startTs,
                        "durationMin" to canonicalDurationMin,
                        "endAt" to endTs,
                        "status" to "confirmed",
                        "reason" to trimmedReason,
                        "lockId" to lockId,
                        "amountMinor" to canonicalFeeMinor,
                        "currency" to canonicalCurrency.take(10),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(apptRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, apptRef.path)
            Result.failure(e)
        }
    }

    suspend fun createAdminAppointment(
        doctor: DoctorModel,
        patientName: String,
        patientEmail: String,
        slotMillis: Long,
        reason: String = ""
    ): Result<Unit> {
        val apptRef = db.collection("appointments").document()
        return try {
            val adminUid = requireUserId()
            val cleanName = patientName.trim()
            val cleanEmail = patientEmail.trim()
            if (cleanName.isBlank() || cleanEmail.isBlank()) {
                throw AppException("Patient name and email are required.")
            }
            if (slotMillis <= System.currentTimeMillis() + 60_000L) {
                throw AppException("Appointment time must be in the future.")
            }

            val matchedUsers = db.collection("users")
                .whereEqualTo("email", cleanEmail)
                .limit(1)
                .get()
                .await()
            val patientUid = matchedUsers.documents.firstOrNull()?.id ?: adminUid

            val lockId = AppointmentModel.formatSlotKey(slotMillis)
            val doctorRef = db.collection("doctors").document(doctor.id)
            val slotLockRef = doctorRef.collection("bookedSlots").document(lockId)

            db.runTransaction { transaction ->
                val doctorSnap = transaction.get(doctorRef)
                val slotSnap = transaction.get(slotLockRef)

                if (!doctorSnap.exists() || doctorSnap.getBoolean("active") != true) {
                    throw AppException("Selected doctor is currently unavailable.")
                }
                if (slotSnap.exists()) {
                    throw AppException("This appointment time is already booked.")
                }

                val canonicalDoctorName = doctorSnap.getString("name")?.takeIf { it.isNotBlank() }
                    ?: doctor.name
                val canonicalSpecialty = doctorSnap.getString("specialty")?.takeIf { it.isNotBlank() }
                    ?: doctor.specialty.ifBlank { "General" }
                val canonicalDurationMin = (doctorSnap.getLong("slotDurationMin")?.toInt()
                    ?: doctor.slotDurationMin).coerceIn(5, 240)
                val canonicalFeeMinor = (doctorSnap.getLong("consultationFeeMinor")?.toInt()
                    ?: doctor.consultationFeeMinor).coerceAtLeast(0)
                val canonicalCurrency = doctorSnap.getString("currency")?.takeIf { it.isNotBlank() }
                    ?: doctor.currency.ifBlank { "TND" }

                val startTs = Timestamp(Date(slotMillis))
                val endTs = Timestamp(Date(slotMillis + canonicalDurationMin * 60_000L))

                transaction.set(
                    slotLockRef,
                    mapOf(
                        "doctorId" to doctor.id,
                        "userId" to patientUid,
                        "appointmentId" to apptRef.id,
                        "startAt" to startTs,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    apptRef,
                    mapOf(
                        "userId" to patientUid,
                        "patientName" to cleanName.take(100),
                        "patientEmail" to cleanEmail.take(200),
                        "doctorId" to doctor.id,
                        "doctorName" to canonicalDoctorName.take(100),
                        "specialty" to canonicalSpecialty.take(60),
                        "date" to startTs,
                        "durationMin" to canonicalDurationMin,
                        "endAt" to endTs,
                        "status" to "confirmed",
                        "reason" to reason.trim().take(500),
                        "lockId" to lockId,
                        "amountMinor" to canonicalFeeMinor,
                        "currency" to canonicalCurrency.take(10),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, apptRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelAppointment(
        appointment: AppointmentModel,
        isAdmin: Boolean = false
    ): Result<Unit> {
        val path = "appointments/${appointment.id}"
        return try {
            val uid = requireUserId()
            require(appointment.id.isNotBlank()) { "Appointment ID is required." }

            if (!isAdmin && appointment.dateMillis - System.currentTimeMillis() < 48L * 3600_000L) {
                throw AppException("Appointments can only be cancelled 48 hours in advance.")
            }

            val apptRef = db.collection("appointments").document(appointment.id)
            val lockId = appointment.lockId.ifBlank {
                AppointmentModel.formatSlotKey(appointment.dateMillis)
            }
            val slotLockRef = db.collection("doctors").document(appointment.doctorId)
                .collection("bookedSlots").document(lockId)

            db.runTransaction { transaction ->
                val apptSnap = transaction.get(apptRef)
                if (!apptSnap.exists()) throw AppException("Appointment not found.")
                val slotSnap = transaction.get(slotLockRef)

                transaction.update(
                    apptRef,
                    mapOf(
                        "status" to "cancelled",
                        "cancelledBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (slotSnap.exists() && slotSnap.getString("appointmentId") == appointment.id) {
                    transaction.delete(slotLockRef)
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(
        appointment: AppointmentModel,
        newStatus: String
    ): Result<Unit> {
        val path = "appointments/${appointment.id}"
        return try {
            val uid = requireUserId()
            val normalized = AppointmentModel.normalizeStatus(newStatus)
            val apptRef = db.collection("appointments").document(appointment.id)
            val lockId = appointment.lockId.ifBlank {
                AppointmentModel.formatSlotKey(appointment.dateMillis)
            }
            val slotLockRef = db.collection("doctors").document(appointment.doctorId)
                .collection("bookedSlots").document(lockId)

            db.runTransaction { transaction ->
                val apptSnap = transaction.get(apptRef)
                if (!apptSnap.exists()) throw AppException("Appointment not found.")
                val slotSnap = transaction.get(slotLockRef)

                if (normalized == "confirmed") {
                    if (slotSnap.exists() && slotSnap.getString("appointmentId") != appointment.id) {
                        throw AppException("This appointment time is already taken.")
                    }
                    if (!slotSnap.exists()) {
                        transaction.set(
                            slotLockRef,
                            mapOf(
                                "doctorId" to appointment.doctorId,
                                "userId" to appointment.userId,
                                "appointmentId" to appointment.id,
                                "startAt" to (appointment.date ?: Timestamp(Date(appointment.dateMillis))),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    transaction.update(
                        apptRef,
                        mapOf(
                            "status" to "confirmed",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val updates = mutableMapOf<String, Any>(
                        "status" to normalized,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (normalized == "cancelled") {
                        updates["cancelledBy"] = uid
                    }
                    transaction.update(apptRef, updates)
                    if (slotSnap.exists() && slotSnap.getString("appointmentId") == appointment.id) {
                        transaction.delete(slotLockRef)
                    }
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rescheduleAppointment(
        appointment: AppointmentModel,
        newSlotMillis: Long
    ): Result<Unit> {
        val path = "appointments/${appointment.id}"
        return try {
            requireUserId()
            if (newSlotMillis <= System.currentTimeMillis() + 60_000L) {
                throw AppException("Rescheduled appointment time must be in the future.")
            }
            val apptRef = db.collection("appointments").document(appointment.id)
            val oldLockId = appointment.lockId.ifBlank {
                AppointmentModel.formatSlotKey(appointment.dateMillis)
            }
            val newLockId = AppointmentModel.formatSlotKey(newSlotMillis)
            val oldLockRef = db.collection("doctors").document(appointment.doctorId)
                .collection("bookedSlots").document(oldLockId)
            val newLockRef = db.collection("doctors").document(appointment.doctorId)
                .collection("bookedSlots").document(newLockId)

            db.runTransaction { transaction ->
                val apptSnap = transaction.get(apptRef)
                if (!apptSnap.exists()) throw AppException("Appointment not found.")
                val oldSnap = transaction.get(oldLockRef)
                val newSnap = transaction.get(newLockRef)

                if (newSnap.exists() && newSnap.getString("appointmentId") != appointment.id) {
                    throw AppException("This appointment time is already taken.")
                }

                val durationMin = (apptSnap.getLong("durationMin")?.toInt()
                    ?: appointment.durationMin).coerceIn(5, 240)
                val newStartTs = Timestamp(Date(newSlotMillis))
                val newEndTs = Timestamp(Date(newSlotMillis + durationMin * 60_000L))

                if (oldLockId != newLockId &&
                    oldSnap.exists() &&
                    oldSnap.getString("appointmentId") == appointment.id
                ) {
                    transaction.delete(oldLockRef)
                }

                if (!newSnap.exists()) {
                    transaction.set(
                        newLockRef,
                        mapOf(
                            "doctorId" to appointment.doctorId,
                            "userId" to appointment.userId,
                            "appointmentId" to appointment.id,
                            "startAt" to newStartTs,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.update(
                    apptRef,
                    mapOf(
                        "date" to newStartTs,
                        "endAt" to newEndTs,
                        "lockId" to newLockId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAppointment(appointment: AppointmentModel): Result<Unit> {
        val path = "appointments/${appointment.id}"
        return try {
            requireUserId()
            val apptRef = db.collection("appointments").document(appointment.id)
            val lockId = appointment.lockId.ifBlank {
                AppointmentModel.formatSlotKey(appointment.dateMillis)
            }
            val slotLockRef = db.collection("doctors").document(appointment.doctorId)
                .collection("bookedSlots").document(lockId)

            db.runTransaction { transaction ->
                val slotSnap = transaction.get(slotLockRef)
                if (slotSnap.exists() && slotSnap.getString("appointmentId") == appointment.id) {
                    transaction.delete(slotLockRef)
                }
                transaction.delete(apptRef)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
