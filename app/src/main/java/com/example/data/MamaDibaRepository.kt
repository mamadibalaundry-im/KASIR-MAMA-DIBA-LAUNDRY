package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MamaDibaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    @Volatile private var approvedCashierEmails: Set<String> = emptySet()

    fun isCurrentUserOwner(): Boolean =
        auth.currentUser?.email.equals(AUTHORIZED_EMAIL, ignoreCase = true)

    fun cacheApprovedEmails(emails: Collection<String>) {
        approvedCashierEmails = emails.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
    }

    private fun requireAuthorizedUser(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (email != AUTHORIZED_EMAIL.lowercase() && email !in approvedCashierEmails) {
            throw SecurityException("Akses belum diizinkan untuk $email. Minta pemilik menambahkan email ini di Pengaturan.")
        }
        return user.uid
    }

    suspend fun verifyCurrentUserAccess(): Result<Boolean> = try {
        val user = auth.currentUser ?: return Result.success(false)
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (email == AUTHORIZED_EMAIL.lowercase()) {
            Result.success(true)
        } else {
            val doc = db.collection("settings").document("accessControl").get().await()
            val list = doc.toObject(AccessControlConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.allowedEmails
                .orEmpty()
                .map { it.trim().lowercase() }
            cacheApprovedEmails(list)
            Result.success(email in list)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: FirebaseFirestoreException) {
        Result.success(false)
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun <T> safeCollectionFlow(
        path: String,
        uid: String,
        mapper: (List<DocumentSnapshot>) -> T,
    ): Flow<T> = db.collection(path)
        .snapshots()
        .map { snapshot -> mapper(snapshot.documents) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, OperationType.LIST, path)
            }
            throw error
        }

    fun observeCustomers(): Flow<List<Customer>> = flow {
        val uid = requireAuthorizedUser()
        emitAll(
            safeCollectionFlow("customers", uid) { docs ->
                docs.mapNotNull {
                    it.toObject(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.name.lowercase() }
            }
        )
    }

    fun observeServices(): Flow<List<LaundryService>> = flow {
        val uid = requireAuthorizedUser()
        emitAll(
            safeCollectionFlow("services", uid) { docs ->
                docs.mapNotNull {
                    it.toObject(LaundryService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.serviceId }
            }
        )
    }

    fun observeTransactionsWithSync(): Flow<Pair<List<LaundryTransaction>, Int>> = flow {
        val uid = requireAuthorizedUser()
        emitAll(
            db.collection("transactions")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val pendingCount = snapshot.documents.count { it.metadata.hasPendingWrites() }
                    val list = snapshot.documents.mapNotNull {
                        it.toObject(LaundryTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.sortedWith(
                        compareByDescending<LaundryTransaction> { it.transactionDate }
                            .thenByDescending { it.transactionTime }
                            .thenByDescending { it.orderNumber }
                    )
                    list to pendingCount
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "transactions")
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(): Flow<List<LaundryTransaction>> =
        observeTransactionsWithSync().map { it.first }

    suspend fun forceServerRefresh(): Result<Unit> = runCatchingFirestore(OperationType.LIST, "transactions") {
        requireAuthorizedUser()
        db.collection("transactions").get(Source.SERVER).await()
        db.collection("expenses").get(Source.SERVER).await()
    }

    fun observeTransactionDetails(): Flow<List<TransactionDetail>> = flow {
        val uid = requireAuthorizedUser()
        emitAll(
            safeCollectionFlow("transactionDetails", uid) { docs ->
                docs.mapNotNull {
                    it.toObject(TransactionDetail::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
        )
    }

    fun observeExpenses(): Flow<List<Expense>> = flow {
        val uid = requireAuthorizedUser()
        emitAll(
            safeCollectionFlow("expenses", uid) { docs ->
                docs.mapNotNull {
                    it.toObject(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedWith(compareByDescending<Expense> { it.date }.thenByDescending { it.expenseId })
            }
        )
    }

    fun observeBusinessIdentity(): Flow<BusinessIdentity> = observeSetting("businessIdentity") { doc ->
        doc?.toObject(BusinessIdentity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: BusinessIdentity()
    }

    fun observeReceiptSettings(): Flow<ReceiptSettings> = observeSetting("receiptSettings") { doc ->
        doc?.toObject(ReceiptSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: ReceiptSettings()
    }

    fun observeNotificationSettings(): Flow<NotificationSettings> = observeSetting("notificationSettings") { doc ->
        doc?.toObject(NotificationSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: NotificationSettings()
    }

    fun observeFontSettings(): Flow<FontSettings> = observeSetting("fontSettings") { doc ->
        doc?.toObject(FontSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: FontSettings()
    }

    fun observeAppSettings(): Flow<AppSettings> = observeSetting("appSettings") { doc ->
        doc?.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AppSettings()
    }

    fun observePinConfig(): Flow<PinConfig?> = observeSetting("pinConfig") { doc ->
        doc?.toObject(PinConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

    fun observeAccessControl(): Flow<List<String>> = observeSetting("accessControl") { doc ->
        val list = doc?.toObject(AccessControlConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.allowedEmails
            .orEmpty()
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        cacheApprovedEmails(list)
        list
    }

    fun observeActiveDevices(): Flow<List<ActiveDevice>> = flow {
        val uid = requireAuthorizedUser()
        emitAll(
            safeCollectionFlow("devices", uid) { docs ->
                docs.mapNotNull {
                    it.toObject(ActiveDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.lastActiveAt?.toDate()?.time ?: 0L }
            }
        )
    }

    private fun <T> observeSetting(settingId: String, mapper: (DocumentSnapshot?) -> T): Flow<T> = flow {
        val uid = requireAuthorizedUser()
        val path = "settings/$settingId"
        emitAll(
            db.collection("settings").document(settingId)
                .snapshots()
                .map { doc -> mapper(if (doc.exists()) doc else null) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Seeds default L001–L007 services and default settings documents ONLY if missing.
     * Never overwrites or deletes existing records.
     */
    suspend fun ensureDefaultDataSeeded(): Result<Unit> = runCatchingFirestore(OperationType.WRITE, "services,settings") {
        requireAuthorizedUser()
        val servicesSnap = db.collection("services").get().await()
        if (servicesSnap.isEmpty) {
            val batch = db.batch()
            DEFAULT_SERVICES.forEach { svc ->
                val ref = db.collection("services").document(svc.serviceId)
                batch.set(
                    ref,
                    mapOf(
                        "serviceId" to svc.serviceId,
                        "name" to svc.name,
                        "unit" to svc.unit,
                        "price" to svc.price,
                        "active" to svc.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
        }

        val settingsRef = db.collection("settings")
        if (!settingsRef.document("businessIdentity").get().await().exists()) {
            saveBusinessIdentity(BusinessIdentity()).getOrThrow()
        }
        if (!settingsRef.document("receiptSettings").get().await().exists()) {
            saveReceiptSettings(ReceiptSettings()).getOrThrow()
        }
        if (!settingsRef.document("notificationSettings").get().await().exists()) {
            saveNotificationSettings(NotificationSettings()).getOrThrow()
        }
        if (!settingsRef.document("fontSettings").get().await().exists()) {
            saveFontSettings(FontSettings()).getOrThrow()
        }
        if (!settingsRef.document("appSettings").get().await().exists()) {
            saveAppSettings(AppSettings()).getOrThrow()
        }
    }

    // --- CUSTOMERS ---
    suspend fun saveCustomer(
        name: String,
        whatsapp: String,
        address: String,
        existingCustomer: Customer? = null,
    ): Result<Customer> = runCatchingFirestore(
        if (existingCustomer == null) OperationType.CREATE else OperationType.UPDATE,
        "customers"
    ) {
        requireAuthorizedUser()
        val cleanName = name.trim()
        require(cleanName.isNotEmpty() && cleanName.length <= 100) { "Nama pelanggan wajib diisi (maks 100 karakter)." }
        val cleanWa = whatsapp.trim().take(30)
        val cleanAddr = address.trim().take(250)

        if (existingCustomer == null) {
            val id = "cust_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val memberNum = "MDL-M${(System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')}"
            db.collection("customers").document(id).set(
                mapOf(
                    "customerId" to id,
                    "name" to cleanName,
                    "whatsapp" to cleanWa,
                    "memberNumber" to memberNum,
                    "address" to cleanAddr,
                    "registeredAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Customer(
                customerId = id,
                name = cleanName,
                whatsapp = cleanWa,
                memberNumber = memberNum,
                address = cleanAddr,
            )
        } else {
            db.collection("customers").document(existingCustomer.customerId).update(
                mapOf(
                    "name" to cleanName,
                    "whatsapp" to cleanWa,
                    "memberNumber" to existingCustomer.memberNumber,
                    "address" to cleanAddr,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            existingCustomer.copy(name = cleanName, whatsapp = cleanWa, address = cleanAddr)
        }
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> = runCatchingFirestore(
        OperationType.DELETE,
        "customers/$customerId"
    ) {
        requireAuthorizedUser()
        require(customerId.isNotBlank()) { "ID pelanggan tidak valid." }
        db.collection("customers").document(customerId).delete().await()
    }

    // --- SERVICES ---
    suspend fun saveService(
        serviceId: String?,
        name: String,
        unit: String,
        price: Long,
        active: Boolean,
    ): Result<LaundryService> = runCatchingFirestore(
        if (serviceId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
        "services"
    ) {
        requireAuthorizedUser()
        val cleanName = name.trim()
        val cleanUnit = unit.trim().uppercase()
        require(cleanName.isNotEmpty() && cleanName.length <= 100) { "Nama layanan wajib diisi." }
        require(cleanUnit.isNotEmpty() && cleanUnit.length <= 20) { "Satuan wajib diisi." }
        require(price in 0L..10_000_000L) { "Harga layanan tidak valid." }

        if (serviceId.isNullOrBlank()) {
            val newId = "L${(System.currentTimeMillis() % 100000L).toString().padStart(5, '0')}"
            db.collection("services").document(newId).set(
                mapOf(
                    "serviceId" to newId,
                    "name" to cleanName,
                    "unit" to cleanUnit,
                    "price" to price,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            LaundryService(serviceId = newId, name = cleanName, unit = cleanUnit, price = price, active = active)
        } else {
            db.collection("services").document(serviceId).update(
                mapOf(
                    "name" to cleanName,
                    "unit" to cleanUnit,
                    "price" to price,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            LaundryService(serviceId = serviceId, name = cleanName, unit = cleanUnit, price = price, active = active)
        }
    }

    // --- ATOMIC TRANSACTION CREATION (ORDER NUMBER + TRANSACTION + DETAILS) ---
    suspend fun createTransactionAtomic(
        selectedCustomer: Customer?,
        customerNameInput: String,
        customerWhatsappInput: String,
        customerAddressInput: String,
        lineItems: List<CartLineItem>,
        paymentMethod: PaymentMethod,
        deliveryDate: String,
        notes: String = "",
        pieceCount: Long = 0L,
        discount: Long = 0L,
        deliveryFee: Long = 0L,
        expressFee: Long = 0L,
        dpAmount: Long = 0L,
        transactionDateOverride: String? = null,
    ): Result<Pair<LaundryTransaction, List<TransactionDetail>>> = runCatchingFirestore(
        OperationType.CREATE,
        "transactions"
    ) {
        requireAuthorizedUser()
        val cleanName = customerNameInput.trim()
        require(cleanName.isNotEmpty()) { "Nama pelanggan wajib diisi." }
        require(lineItems.isNotEmpty()) { "Pilih minimal 1 layanan laundry." }
        require(lineItems.all { it.quantity > 0.0 }) { "Jumlah layanan harus lebih dari 0." }

        val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        val txDate = transactionDateOverride?.trim()?.takeIf { dateRegex.matches(it) }
            ?: BusinessRules.todayDateStr()
        val dateKey = if (txDate.length == 10) {
            txDate.substring(2, 4) + txDate.substring(5, 7) + txDate.substring(8, 10)
        } else {
            BusinessRules.currentDateKey()
        }
        val txTime = BusinessRules.currentTimeStr()
        val targetDelivery = if (dateRegex.matches(deliveryDate)) {
            deliveryDate
        } else {
            BusinessRules.addDaysToDate(txDate, 3)
        }

        val safeDiscount = discount.coerceIn(0L, 100_000_000L)
        val safeDeliveryFee = deliveryFee.coerceIn(0L, 10_000_000L)
        val safeExpressFee = expressFee.coerceIn(0L, 10_000_000L)
        val safeNotes = notes.trim().take(400)
        val safePieces = pieceCount.coerceIn(0L, 10_000L)

        val (subtotal, total) = BusinessRules.calculateOrderTotals(
            lineItems,
            discount = safeDiscount,
            deliveryFee = safeDeliveryFee,
            expressFee = safeExpressFee,
        )
        val paymentStatus = if (paymentMethod == PaymentMethod.BELUM_BAYAR) {
            PaymentStatus.BELUM_LUNAS
        } else {
            PaymentStatus.LUNAS
        }
        val amountPaid = if (paymentStatus == PaymentStatus.LUNAS) total else dpAmount.coerceIn(0L, total)
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val cleanWa = customerWhatsappInput.trim().take(30)
        val cleanAddr = customerAddressInput.trim().take(250)

        val newCustomerId = selectedCustomer?.customerId?.takeIf { it.isNotBlank() }
            ?: "cust_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val newMemberNumber = selectedCustomer?.memberNumber?.takeIf { it.isNotBlank() }
            ?: "MDL-M${(System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')}"

        val counterRef = db.collection("counters").document(dateKey)
        val txRef = db.collection("transactions").document(txId)
        val customerRef = db.collection("customers").document(newCustomerId)

        val resultPair = db.runTransaction { txn ->
            // READS FIRST
            val counterSnap = txn.get(counterRef)
            val customerSnap = if (selectedCustomer == null) txn.get(customerRef) else null

            val nextSequence = if (counterSnap.exists()) {
                (counterSnap.getLong("lastSequence") ?: 0L) + 1L
            } else {
                1L
            }
            require(nextSequence <= 999L) { "Batas nomor urut harian (999) telah tercapai." }

            val orderNumber = BusinessRules.formatOrderNumber(dateKey, nextSequence)

            // WRITES
            if (counterSnap.exists()) {
                txn.update(
                    counterRef,
                    mapOf(
                        "lastSequence" to nextSequence,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                txn.set(
                    counterRef,
                    mapOf(
                        "dateKey" to dateKey,
                        "lastSequence" to nextSequence,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            if (selectedCustomer == null && (customerSnap == null || !customerSnap.exists())) {
                txn.set(
                    customerRef,
                    mapOf(
                        "customerId" to newCustomerId,
                        "name" to cleanName.take(100),
                        "whatsapp" to cleanWa,
                        "memberNumber" to newMemberNumber,
                        "address" to cleanAddr,
                        "registeredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else if (selectedCustomer != null && cleanWa.isNotBlank() && cleanWa != selectedCustomer.whatsapp) {
                txn.update(
                    customerRef,
                    mapOf(
                        "whatsapp" to cleanWa,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            txn.set(
                txRef,
                mapOf(
                    "transactionId" to txId,
                    "orderNumber" to orderNumber,
                    "transactionDate" to txDate,
                    "transactionTime" to txTime,
                    "customerId" to newCustomerId,
                    "customerName" to cleanName.take(100),
                    "customerWhatsapp" to cleanWa,
                    "subtotal" to subtotal,
                    "total" to total,
                    "amountPaid" to amountPaid,
                    "paymentMethod" to paymentMethod.key,
                    "paymentStatus" to paymentStatus.key,
                    "deliveryDate" to targetDelivery,
                    "completed" to false,
                    "notes" to safeNotes,
                    "pieceCount" to safePieces,
                    "discount" to safeDiscount,
                    "deliveryFee" to safeDeliveryFee,
                    "expressFee" to safeExpressFee,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val savedDetails = lineItems.mapIndexed { idx, line ->
                val detailId = "${txId}_d${idx + 1}"
                val detailRef = db.collection("transactionDetails").document(detailId)
                val lineSub = line.lineSubtotal
                txn.set(
                    detailRef,
                    mapOf(
                        "detailId" to detailId,
                        "transactionId" to txId,
                        "serviceId" to line.service.serviceId,
                        "serviceName" to line.service.name.take(100),
                        "quantity" to line.quantity,
                        "unit" to line.service.unit.take(20),
                        "unitPrice" to line.service.price,
                        "subtotal" to lineSub,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                TransactionDetail(
                    detailId = detailId,
                    transactionId = txId,
                    serviceId = line.service.serviceId,
                    serviceName = line.service.name,
                    quantity = line.quantity,
                    unit = line.service.unit,
                    unitPrice = line.service.price,
                    subtotal = lineSub,
                )
            }

            val savedTx = LaundryTransaction(
                transactionId = txId,
                orderNumber = orderNumber,
                transactionDate = txDate,
                transactionTime = txTime,
                customerId = newCustomerId,
                customerName = cleanName,
                customerWhatsapp = cleanWa,
                subtotal = subtotal,
                total = total,
                amountPaid = amountPaid,
                paymentMethod = paymentMethod.key,
                paymentStatus = paymentStatus.key,
                deliveryDate = targetDelivery,
                notes = safeNotes,
                pieceCount = safePieces,
                discount = safeDiscount,
                deliveryFee = safeDeliveryFee,
                expressFee = safeExpressFee,
            )
            savedTx to savedDetails
        }.await()

        resultPair
    }

    suspend fun updateTransactionPayment(
        tx: LaundryTransaction,
        method: PaymentMethod,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "transactions/${tx.transactionId}") {
        requireAuthorizedUser()
        val newStatus = if (method == PaymentMethod.BELUM_BAYAR) PaymentStatus.BELUM_LUNAS else PaymentStatus.LUNAS
        val newPaid = if (newStatus == PaymentStatus.LUNAS) tx.total else 0L
        db.collection("transactions").document(tx.transactionId).update(
            mapOf(
                "paymentMethod" to method.key,
                "paymentStatus" to newStatus.key,
                "amountPaid" to newPaid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun markTransactionCompleted(
        tx: LaundryTransaction,
        completed: Boolean = true,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "transactions/${tx.transactionId}") {
        requireAuthorizedUser()
        db.collection("transactions").document(tx.transactionId).update(
            mapOf(
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun confirmOrderHandover(
        tx: LaundryTransaction,
        method: BusinessRules.HandoverMethod,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "transactions/${tx.transactionId}") {
        requireAuthorizedUser()
        val updatedNotes = BusinessRules.appendHandoverNote(tx.notes, method)
        db.collection("transactions").document(tx.transactionId).update(
            mapOf(
                "completed" to true,
                "notes" to updatedNotes,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun markOrderInProgress(
        tx: LaundryTransaction,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "transactions/${tx.transactionId}") {
        requireAuthorizedUser()
        val updatedNotes = BusinessRules.appendProcessingMarker(tx.notes)
        db.collection("transactions").document(tx.transactionId).update(
            mapOf(
                "notes" to updatedNotes,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    /**
     * Deletes ONLY completed + fully paid transactions (and their details) plus expenses
     * strictly older than [cutoffDate] (YYYY-MM-DD, Asia/Jakarta).
     * Call ONLY after Google Sheets permanent merge-backup succeeds!
     */
    suspend fun archiveOlderThanDate(
        transactions: List<LaundryTransaction>,
        expenses: List<Expense>,
        cutoffDate: String,
    ): Result<Pair<Int, Int>> = runCatchingFirestore(OperationType.DELETE, "archive_cleanup") {
        requireAuthorizedUser()
        val eligibleTx = transactions.filter {
            it.completed &&
                it.paymentStatus == PaymentStatus.LUNAS.key &&
                it.transactionDate.isNotBlank() &&
                it.transactionDate < cutoffDate
        }
        val eligibleExp = expenses.filter {
            it.date.isNotBlank() && it.date < cutoffDate
        }

        val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
        eligibleTx.forEach { tx ->
            val detSnap = db.collection("transactionDetails")
                .whereEqualTo("transactionId", tx.transactionId)
                .get()
                .await()
            detSnap.documents.forEach { refsToDelete.add(it.reference) }
            refsToDelete.add(db.collection("transactions").document(tx.transactionId))
        }
        eligibleExp.forEach { exp ->
            refsToDelete.add(db.collection("expenses").document(exp.expenseId))
        }

        refsToDelete.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
        eligibleTx.size to eligibleExp.size
    }

    /**
     * One-shot read of all collections and settings from Firestore to generate a full JSON backup.
     * Used by the daily 02:00 WIB background Drive backup receiver when no UI ViewModel is active.
     */
    suspend fun fetchFullBackupJsonPayload(): Result<String> = runCatchingFirestore(OperationType.LIST, "backup_snapshot") {
        requireAuthorizedUser()
        val customers = db.collection("customers").get().await().documents.mapNotNull {
            it.toObject(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        val services = db.collection("services").get().await().documents.mapNotNull {
            it.toObject(LaundryService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        val transactions = db.collection("transactions").get().await().documents.mapNotNull {
            it.toObject(LaundryTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        val details = db.collection("transactionDetails").get().await().documents.mapNotNull {
            it.toObject(TransactionDetail::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        val expenses = db.collection("expenses").get().await().documents.mapNotNull {
            it.toObject(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        val settingsCol = db.collection("settings")
        val identity = settingsCol.document("businessIdentity").get().await()
            .toObject(BusinessIdentity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: BusinessIdentity()
        val receiptSettings = settingsCol.document("receiptSettings").get().await()
            .toObject(ReceiptSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: ReceiptSettings()
        val notificationSettings = settingsCol.document("notificationSettings").get().await()
            .toObject(NotificationSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: NotificationSettings()
        val fontSettings = settingsCol.document("fontSettings").get().await()
            .toObject(FontSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: FontSettings()
        val appSettings = settingsCol.document("appSettings").get().await()
            .toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AppSettings()

        com.example.util.ReceiptAndExportUtil.buildBackupJson(
            identity = identity,
            receiptSettings = receiptSettings,
            notificationSettings = notificationSettings,
            fontSettings = fontSettings,
            appSettings = appSettings,
            customers = customers,
            services = services,
            transactions = transactions,
            details = details,
            expenses = expenses,
        )
    }

    /**
     * Updates an existing order while keeping transactionId, orderNumber, and createdAt immutable.
     */
    suspend fun updateOrderDetails(
        existingTx: LaundryTransaction,
        customerName: String,
        customerWhatsapp: String,
        updatedItems: List<TransactionDetail>,
        paymentMethod: PaymentMethod,
        transactionDate: String = existingTx.transactionDate,
        deliveryDate: String = existingTx.deliveryDate,
        notes: String = existingTx.notes,
        pieceCount: Long = existingTx.pieceCount,
        discount: Long = existingTx.discount,
        deliveryFee: Long = existingTx.deliveryFee,
        expressFee: Long = existingTx.expressFee,
        dpAmount: Long = existingTx.amountPaid,
    ): Result<Pair<LaundryTransaction, List<TransactionDetail>>> = runCatchingFirestore(
        OperationType.UPDATE,
        "transactions/${existingTx.transactionId}"
    ) {
        requireAuthorizedUser()
        val cleanName = customerName.trim()
        val cleanWa = customerWhatsapp.trim().take(30)
        val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        val safeTxDate = if (dateRegex.matches(transactionDate)) transactionDate else existingTx.transactionDate
        val safeDelivery = if (dateRegex.matches(deliveryDate)) deliveryDate else existingTx.deliveryDate
        val safeNotes = notes.trim().take(400)
        val safePieces = pieceCount.coerceIn(0L, 10_000L)
        val safeDiscount = discount.coerceIn(0L, 100_000_000L)
        val safeDeliveryFee = deliveryFee.coerceIn(0L, 10_000_000L)
        val safeExpressFee = expressFee.coerceIn(0L, 10_000_000L)

        require(cleanName.isNotEmpty()) { "Nama pelanggan wajib diisi." }
        require(updatedItems.isNotEmpty()) { "Minimal 1 layanan harus ada di pesanan." }
        require(updatedItems.all { it.quantity > 0.0 }) { "Jumlah layanan harus lebih dari 0." }

        val exactSum = updatedItems.sumOf { it.quantity * it.unitPrice.toDouble() }
        val subtotal = Math.round(exactSum)
        val adjusted = (subtotal - safeDiscount + safeDeliveryFee + safeExpressFee).coerceAtLeast(0L)
        val total = BusinessRules.roundToThousand(adjusted)
        val status = if (paymentMethod == PaymentMethod.BELUM_BAYAR) PaymentStatus.BELUM_LUNAS else PaymentStatus.LUNAS
        val amountPaid = if (status == PaymentStatus.LUNAS) total else dpAmount.coerceIn(0L, total)

        val oldDetailsSnap = db.collection("transactionDetails")
            .whereEqualTo("transactionId", existingTx.transactionId)
            .get()
            .await()

        val batch = db.batch()
        val txRef = db.collection("transactions").document(existingTx.transactionId)
        batch.update(
            txRef,
            mapOf(
                "transactionDate" to safeTxDate,
                "customerName" to cleanName.take(100),
                "customerWhatsapp" to cleanWa,
                "subtotal" to subtotal,
                "total" to total,
                "amountPaid" to amountPaid,
                "paymentMethod" to paymentMethod.key,
                "paymentStatus" to status.key,
                "deliveryDate" to safeDelivery,
                "notes" to safeNotes,
                "pieceCount" to safePieces,
                "discount" to safeDiscount,
                "deliveryFee" to safeDeliveryFee,
                "expressFee" to safeExpressFee,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )

        oldDetailsSnap.documents.forEach { batch.delete(it.reference) }

        val versionTag = (System.currentTimeMillis() % 1_000_000L).toString()
        val newDetails = updatedItems.mapIndexed { idx, item ->
            val newDetailId = "${existingTx.transactionId}_e${versionTag}_${idx + 1}"
            val lineSub = Math.round(item.quantity * item.unitPrice)
            val detRef = db.collection("transactionDetails").document(newDetailId)
            batch.set(
                detRef,
                mapOf(
                    "detailId" to newDetailId,
                    "transactionId" to existingTx.transactionId,
                    "serviceId" to item.serviceId,
                    "serviceName" to item.serviceName.take(100),
                    "quantity" to item.quantity,
                    "unit" to item.unit.take(20),
                    "unitPrice" to item.unitPrice,
                    "subtotal" to lineSub,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            item.copy(detailId = newDetailId, transactionId = existingTx.transactionId, subtotal = lineSub)
        }

        batch.commit().await()

        val updatedTx = existingTx.copy(
            transactionDate = safeTxDate,
            customerName = cleanName,
            customerWhatsapp = cleanWa,
            subtotal = subtotal,
            total = total,
            amountPaid = amountPaid,
            paymentMethod = paymentMethod.key,
            paymentStatus = status.key,
            deliveryDate = safeDelivery,
            notes = safeNotes,
            pieceCount = safePieces,
            discount = safeDiscount,
            deliveryFee = safeDeliveryFee,
            expressFee = safeExpressFee,
        )
        updatedTx to newDetails
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> = runCatchingFirestore(
        OperationType.DELETE,
        "transactions/$transactionId"
    ) {
        requireAuthorizedUser()
        val details = db.collection("transactionDetails")
            .whereEqualTo("transactionId", transactionId)
            .get()
            .await()
        val batch = db.batch()
        details.documents.forEach { batch.delete(it.reference) }
        batch.delete(db.collection("transactions").document(transactionId))
        batch.commit().await()
    }

    // --- EXPENSES ---
    suspend fun saveExpense(
        date: String,
        itemName: String,
        quantity: Double,
        unit: String,
        totalPrice: Long,
        existingExpenseId: String? = null,
        category: String = "Lainnya",
    ): Result<Unit> = runCatchingFirestore(
        if (existingExpenseId == null) OperationType.CREATE else OperationType.UPDATE,
        "expenses"
    ) {
        requireAuthorizedUser()
        val cleanName = itemName.trim()
        val cleanUnit = unit.trim()
        val cleanCategory = category.trim().ifBlank { "Lainnya" }.take(40)
        require(date.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Format tanggal harus YYYY-MM-DD." }
        require(cleanName.isNotEmpty() && cleanName.length <= 120) { "Nama barang/keperluan wajib diisi." }
        require(quantity > 0.0) { "Jumlah harus lebih dari 0." }
        require(cleanUnit.isNotEmpty() && cleanUnit.length <= 30) { "Satuan wajib diisi." }
        require(totalPrice in 0L..100_000_000L) { "Total harga tidak valid." }

        if (existingExpenseId.isNullOrBlank()) {
            val id = "exp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("expenses").document(id).set(
                mapOf(
                    "expenseId" to id,
                    "date" to date,
                    "itemName" to cleanName,
                    "quantity" to quantity,
                    "unit" to cleanUnit,
                    "totalPrice" to totalPrice,
                    "category" to cleanCategory,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            db.collection("expenses").document(existingExpenseId).update(
                mapOf(
                    "date" to date,
                    "itemName" to cleanName,
                    "quantity" to quantity,
                    "unit" to cleanUnit,
                    "totalPrice" to totalPrice,
                    "category" to cleanCategory,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> = runCatchingFirestore(
        OperationType.DELETE,
        "expenses/$expenseId"
    ) {
        requireAuthorizedUser()
        db.collection("expenses").document(expenseId).delete().await()
    }

    // --- SETTINGS ---
    suspend fun saveBusinessIdentity(identity: BusinessIdentity): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "settings/businessIdentity") {
            requireAuthorizedUser()
            val cleanName = identity.name.trim()
            require(cleanName.isNotEmpty()) { "Nama usaha wajib diisi." }
            db.collection("settings").document("businessIdentity").set(
                mapOf(
                    "settingKey" to "businessIdentity",
                    "name" to cleanName.take(100),
                    "slogan" to identity.slogan.trim().take(150),
                    "email" to identity.email.trim().take(120),
                    "whatsapp" to identity.whatsapp.trim().take(30),
                    "address" to identity.address.trim().take(300),
                    "serviceArea" to identity.serviceArea.trim().take(150),
                    "operatingHours" to identity.operatingHours.trim().take(100),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun saveReceiptSettings(settings: ReceiptSettings): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "settings/receiptSettings") {
            requireAuthorizedUser()
            db.collection("settings").document("receiptSettings").set(
                mapOf(
                    "settingKey" to "receiptSettings",
                    "imageReceiptEnabled" to settings.imageReceiptEnabled,
                    "textReceiptEnabled" to settings.textReceiptEnabled,
                    "footerMessage" to settings.footerMessage.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun saveNotificationSettings(settings: NotificationSettings): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "settings/notificationSettings") {
            requireAuthorizedUser()
            db.collection("settings").document("notificationSettings").set(
                mapOf(
                    "settingKey" to "notificationSettings",
                    "newOrder" to settings.newOrder,
                    "toProcess" to settings.toProcess,
                    "dueToday" to settings.dueToday,
                    "late" to settings.late,
                    "paymentReceived" to settings.paymentReceived,
                    "newExpense" to settings.newExpense,
                    "dataSync" to settings.dataSync,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun saveFontSettings(settings: FontSettings): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "settings/fontSettings") {
            requireAuthorizedUser()
            val safeKey = FontSizeOption.fromKey(settings.fontSize).key
            db.collection("settings").document("fontSettings").set(
                mapOf(
                    "settingKey" to "fontSettings",
                    "fontSize" to safeKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "settings/appSettings") {
            requireAuthorizedUser()
            val safeWidth = if (settings.printerWidthMm >= 80L) 80L else 58L
            db.collection("settings").document("appSettings").set(
                mapOf(
                    "settingKey" to "appSettings",
                    "defaultDeliveryDays" to settings.defaultDeliveryDays.coerceIn(0L, 14L),
                    "showChartByDefault" to settings.showChartByDefault,
                    "lastBackupAt" to settings.lastBackupAt.take(60),
                    "googleSheetUrl" to settings.googleSheetUrl.trim().take(500),
                    "enableOrderNotesAndPieces" to settings.enableOrderNotesAndPieces,
                    "enableQuickWaMessages" to settings.enableQuickWaMessages,
                    "enableFullOrderEdit" to settings.enableFullOrderEdit,
                    "enableReceivablesAndDp" to settings.enableReceivablesAndDp,
                    "enableDiscountDeliveryExpress" to settings.enableDiscountDeliveryExpress,
                    "enableExpenseCategories" to settings.enableExpenseCategories,
                    "enableSyncIndicatorAndRefresh" to settings.enableSyncIndicatorAndRefresh,
                    "enableSixSheetExport" to settings.enableSixSheetExport,
                    "enableThermalPrinter" to settings.enableThermalPrinter,
                    "enableDuplicateGuard" to settings.enableDuplicateGuard,
                    "printerWidthMm" to safeWidth,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- NON-DESTRUCTIVE IMPORT FROM GOOGLE SHEETS CSV ---
    suspend fun importCustomersFromSheet(
        rows: List<com.example.util.ImportedCustomerRow>,
        existingCustomers: List<Customer>,
    ): Result<Int> = runCatchingFirestore(OperationType.WRITE, "customers") {
        requireAuthorizedUser()
        val byName = existingCustomers.associateBy { it.name.trim().lowercase() }
        var count = 0
        for (row in rows) {
            val cleanName = row.name.trim().take(100)
            if (cleanName.isBlank()) continue
            val cleanWa = row.whatsapp.trim().take(30)
            val cleanAddr = row.address.trim().take(250)
            val existing = byName[cleanName.lowercase()]
            if (existing != null) {
                db.collection("customers").document(existing.customerId).update(
                    mapOf(
                        "name" to cleanName,
                        "whatsapp" to cleanWa.ifBlank { existing.whatsapp },
                        "address" to cleanAddr.ifBlank { existing.address },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val id = "cust_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val memberNum = row.memberNumber.trim().take(40).ifBlank {
                    "MDL-M${((System.currentTimeMillis() + count) % 1_000_000L).toString().padStart(6, '0')}"
                }
                db.collection("customers").document(id).set(
                    mapOf(
                        "customerId" to id,
                        "name" to cleanName,
                        "whatsapp" to cleanWa,
                        "memberNumber" to memberNum,
                        "address" to cleanAddr,
                        "registeredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            count++
        }
        count
    }

    suspend fun importServicesFromSheet(
        rows: List<com.example.util.ImportedServiceRow>,
        existingServices: List<LaundryService>,
    ): Result<Int> = runCatchingFirestore(OperationType.WRITE, "services") {
        requireAuthorizedUser()
        val byId = existingServices.associateBy { it.serviceId }
        val byName = existingServices.associateBy { it.name.trim().lowercase() }
        var count = 0
        for (row in rows) {
            val cleanName = row.name.trim().take(100)
            if (cleanName.isBlank()) continue
            val cleanUnit = row.unit.trim().uppercase().take(20).ifBlank { "KG" }
            val safePrice = row.price.coerceIn(0L, 10_000_000L)
            val existing = byId[row.serviceId] ?: byName[cleanName.lowercase()]
            if (existing != null) {
                db.collection("services").document(existing.serviceId).update(
                    mapOf(
                        "name" to cleanName,
                        "unit" to cleanUnit,
                        "price" to safePrice,
                        "active" to row.active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val safeId = row.serviceId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(60)
                    .ifBlank { "LS${((System.currentTimeMillis() + count) % 100000L).toString().padStart(5, '0')}" }
                db.collection("services").document(safeId).set(
                    mapOf(
                        "serviceId" to safeId,
                        "name" to cleanName,
                        "unit" to cleanUnit,
                        "price" to safePrice,
                        "active" to row.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            count++
        }
        count
    }

    suspend fun importFullSnapshotFromSheet(
        snapshot: com.example.util.FullSheetSnapshot,
        existingCustomers: List<Customer>,
        existingServices: List<LaundryService>,
        existingTransactions: List<LaundryTransaction>,
        existingExpenses: List<Expense>,
    ): Result<String> = runCatchingFirestore(OperationType.WRITE, "google_sheets_import") {
        requireAuthorizedUser()
        var custAdded = 0
        var svcAdded = 0
        var txAdded = 0
        var detAdded = 0
        var expAdded = 0

        if (snapshot.customers.isNotEmpty()) {
            custAdded = importCustomersFromSheet(snapshot.customers, existingCustomers).getOrThrow()
        }
        if (snapshot.services.isNotEmpty()) {
            svcAdded = importServicesFromSheet(snapshot.services, existingServices).getOrThrow()
        }

        val txById = existingTransactions.associateBy { it.transactionId }.toMutableMap()
        val txByOrder = existingTransactions.associateBy { it.orderNumber }.toMutableMap()

        for (row in snapshot.transactions) {
            val existing = txById[row.transactionId] ?: txByOrder[row.orderNumber]
            if (existing != null) {
                // Only update mutable status/notes/payment if changed — never overwrite orderNumber/createdAt
                if (existing.paymentStatus != row.paymentStatus ||
                    existing.completed != row.completed ||
                    existing.amountPaid != row.amountPaid
                ) {
                    db.collection("transactions").document(existing.transactionId).update(
                        mapOf(
                            "paymentMethod" to row.paymentMethod,
                            "paymentStatus" to row.paymentStatus,
                            "amountPaid" to row.amountPaid,
                            "completed" to row.completed,
                            "notes" to row.notes.ifBlank { existing.notes },
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else {
                val safeId = row.transactionId.take(120)
                db.collection("transactions").document(safeId).set(
                    mapOf(
                        "transactionId" to safeId,
                        "orderNumber" to row.orderNumber,
                        "transactionDate" to row.transactionDate,
                        "transactionTime" to row.transactionTime,
                        "customerId" to row.customerId.take(120),
                        "customerName" to row.customerName.take(100),
                        "customerWhatsapp" to row.customerWhatsapp.take(30),
                        "subtotal" to row.subtotal,
                        "total" to row.total,
                        "amountPaid" to row.amountPaid,
                        "paymentMethod" to row.paymentMethod,
                        "paymentStatus" to row.paymentStatus,
                        "deliveryDate" to row.deliveryDate,
                        "completed" to row.completed,
                        "notes" to row.notes.take(400),
                        "pieceCount" to row.pieceCount,
                        "discount" to row.discount,
                        "deliveryFee" to row.deliveryFee,
                        "expressFee" to row.expressFee,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                txById[safeId] = LaundryTransaction(transactionId = safeId, orderNumber = row.orderNumber)
                txByOrder[row.orderNumber] = LaundryTransaction(transactionId = safeId, orderNumber = row.orderNumber)
                txAdded++
            }
        }

        for (det in snapshot.details) {
            if (!txById.containsKey(det.transactionId)) continue
            val detRef = db.collection("transactionDetails").document(det.detailId.take(120))
            if (!detRef.get().await().exists()) {
                detRef.set(
                    mapOf(
                        "detailId" to det.detailId.take(120),
                        "transactionId" to det.transactionId.take(120),
                        "serviceId" to det.serviceId.take(64),
                        "serviceName" to det.serviceName.take(100),
                        "quantity" to det.quantity,
                        "unit" to det.unit.take(20),
                        "unitPrice" to det.unitPrice,
                        "subtotal" to det.subtotal,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                detAdded++
            }
        }

        val expById = existingExpenses.associateBy { it.expenseId }
        for (exp in snapshot.expenses) {
            val safeId = exp.expenseId.take(120)
            if (!expById.containsKey(safeId)) {
                db.collection("expenses").document(safeId).set(
                    mapOf(
                        "expenseId" to safeId,
                        "date" to exp.date,
                        "itemName" to exp.itemName.take(120),
                        "quantity" to exp.quantity,
                        "unit" to exp.unit.take(30),
                        "totalPrice" to exp.totalPrice,
                        "category" to exp.category.take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                expAdded++
            }
        }

        "Sinkron selesai: $custAdded pelanggan, $svcAdded layanan, $txAdded transaksi baru, $detAdded detail, $expAdded pengeluaran baru."
    }

    // --- RESTORE FROM JSON BACKUP (NON-DESTRUCTIVE UPSERT) ---
    suspend fun restoreFromBackupJson(jsonString: String): Result<Int> =
        runCatchingFirestore(OperationType.WRITE, "backup_restore") {
            requireAuthorizedUser()
            val root = JSONObject(jsonString)
            var restored = 0

            val custArr = root.optJSONArray("customers") ?: JSONArray()
            for (i in 0 until custArr.length()) {
                val o = custArr.getJSONObject(i)
                val id = o.optString("customerId").ifBlank { continue }
                db.collection("customers").document(id).set(
                    mapOf(
                        "customerId" to id,
                        "name" to o.optString("name").take(100),
                        "whatsapp" to o.optString("whatsapp").take(30),
                        "memberNumber" to o.optString("memberNumber").ifBlank { "MDL-M000000" }.take(40),
                        "address" to o.optString("address").take(250),
                        "registeredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                restored++
            }

            val svcArr = root.optJSONArray("services") ?: JSONArray()
            for (i in 0 until svcArr.length()) {
                val o = svcArr.getJSONObject(i)
                val id = o.optString("serviceId").ifBlank { continue }
                db.collection("services").document(id).set(
                    mapOf(
                        "serviceId" to id,
                        "name" to o.optString("name").take(100),
                        "unit" to o.optString("unit", "KG").take(20),
                        "price" to o.optLong("price", 0L),
                        "active" to o.optBoolean("active", true),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                restored++
            }

            val expArr = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until expArr.length()) {
                val o = expArr.getJSONObject(i)
                val id = o.optString("expenseId").ifBlank { continue }
                db.collection("expenses").document(id).set(
                    mapOf(
                        "expenseId" to id,
                        "date" to o.optString("date", BusinessRules.todayDateStr()),
                        "itemName" to o.optString("itemName").take(120),
                        "quantity" to o.optDouble("quantity", 1.0).coerceAtLeast(0.01),
                        "unit" to o.optString("unit", "PCS").take(30),
                        "totalPrice" to o.optLong("totalPrice", 0L),
                        "category" to o.optString("category", "Lainnya").take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                restored++
            }

            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArr.length()) {
                val o = txArr.getJSONObject(i)
                val id = o.optString("transactionId").ifBlank { continue }
                val existingTx = db.collection("transactions").document(id).get().await()
                if (!existingTx.exists()) {
                    db.collection("transactions").document(id).set(
                        mapOf(
                            "transactionId" to id,
                            "orderNumber" to o.optString("orderNumber"),
                            "transactionDate" to o.optString("transactionDate"),
                            "transactionTime" to o.optString("transactionTime"),
                            "customerId" to o.optString("customerId"),
                            "customerName" to o.optString("customerName").take(100),
                            "customerWhatsapp" to o.optString("customerWhatsapp").take(30),
                            "subtotal" to o.optLong("subtotal", 0L),
                            "total" to o.optLong("total", 0L),
                            "amountPaid" to o.optLong("amountPaid", 0L),
                            "paymentMethod" to PaymentMethod.fromKey(o.optString("paymentMethod")).key,
                            "paymentStatus" to PaymentStatus.fromKey(o.optString("paymentStatus")).key,
                            "deliveryDate" to o.optString("deliveryDate", o.optString("transactionDate")),
                            "completed" to o.optBoolean("completed", false),
                            "notes" to o.optString("notes", "").take(400),
                            "pieceCount" to o.optLong("pieceCount", 0L),
                            "discount" to o.optLong("discount", 0L),
                            "deliveryFee" to o.optLong("deliveryFee", 0L),
                            "expressFee" to o.optLong("expressFee", 0L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    restored++
                }
            }

            val detArr = root.optJSONArray("transactionDetails") ?: JSONArray()
            for (i in 0 until detArr.length()) {
                val o = detArr.getJSONObject(i)
                val id = o.optString("detailId").ifBlank { continue }
                val existingDet = db.collection("transactionDetails").document(id).get().await()
                if (!existingDet.exists()) {
                    db.collection("transactionDetails").document(id).set(
                        mapOf(
                            "detailId" to id,
                            "transactionId" to o.optString("transactionId"),
                            "serviceId" to o.optString("serviceId"),
                            "serviceName" to o.optString("serviceName").take(100),
                            "quantity" to o.optDouble("quantity", 1.0).coerceAtLeast(0.01),
                            "unit" to o.optString("unit", "KG").take(20),
                            "unitPrice" to o.optLong("unitPrice", 0L),
                            "subtotal" to o.optLong("subtotal", 0L),
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    restored++
                }
            }

            restored
        }

    suspend fun savePinConfig(enabled: Boolean, salt: String, hash: String): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "settings/pinConfig") {
            requireAuthorizedUser()
            val cleanSalt = if (enabled) salt.take(128) else ""
            val cleanHash = if (enabled) hash.take(128) else ""
            db.collection("settings").document("pinConfig").set(
                mapOf(
                    "settingKey" to "pinConfig",
                    "enabled" to enabled,
                    "salt" to cleanSalt,
                    "hash" to cleanHash,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun saveAllowedEmails(emails: List<String>): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "settings/accessControl") {
            require(isCurrentUserOwner()) { "Hanya pemilik ($AUTHORIZED_EMAIL) yang dapat mengubah daftar akses email." }
            val cleaned = emails
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() && it != AUTHORIZED_EMAIL.lowercase() }
                .distinct()
                .take(20)
            db.collection("settings").document("accessControl").set(
                mapOf(
                    "settingKey" to "accessControl",
                    "allowedEmails" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            cacheApprovedEmails(cleaned)
        }

    suspend fun registerOrHeartbeatDevice(
        deviceId: String,
        fallbackLabel: String,
        model: String,
        androidVersion: String,
        appVersion: String,
    ): Result<Unit> = runCatchingFirestore(OperationType.WRITE, "devices/$deviceId") {
        requireAuthorizedUser()
        val ref = db.collection("devices").document(deviceId)
        val existing = ref.get().await()
        val safeModel = model.trim().ifBlank { "HP Android" }.take(80)
        val safeAndroid = androidVersion.trim().ifBlank { "Android" }.take(30)
        val safeAppVer = appVersion.trim().ifBlank { "1.0" }.take(30)
        if (!existing.exists()) {
            val safeLabel = fallbackLabel.trim().ifBlank { safeModel }.take(60)
            ref.set(
                mapOf(
                    "deviceId" to deviceId,
                    "label" to safeLabel,
                    "model" to safeModel,
                    "androidVersion" to safeAndroid,
                    "appVersion" to safeAppVer,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            val currentLabel = existing.getString("label").orEmpty().trim().ifBlank { safeModel }.take(60)
            ref.update(
                mapOf(
                    "label" to currentLabel,
                    "model" to safeModel,
                    "androidVersion" to safeAndroid,
                    "appVersion" to safeAppVer,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun renameDevice(deviceId: String, newLabel: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "devices/$deviceId") {
            requireAuthorizedUser()
            val cleanLabel = newLabel.trim().take(60)
            require(cleanLabel.isNotEmpty()) { "Nama perangkat tidak boleh kosong." }
            db.collection("devices").document(deviceId).update(
                mapOf(
                    "label" to cleanLabel,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun removeDevice(deviceId: String): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "devices/$deviceId") {
            requireAuthorizedUser()
            db.collection("devices").document(deviceId).delete().await()
        }

    // --- 1-TAP ACCESS REQUESTS (ACC / TOLAK) ---
    suspend fun submitOrRefreshAccessRequest(
        deviceModel: String,
        androidVersion: String,
        forceResubmit: Boolean = false,
    ): Result<String> = runCatchingFirestore(OperationType.WRITE, "accessRequests") {
        val user = auth.currentUser
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")
        val uid = user.uid
        val email = user.email?.trim()?.lowercase().orEmpty()
        require(email.isNotEmpty()) { "Email akun Google tidak ditemukan." }

        val safeModel = deviceModel.trim().ifBlank { "HP Android" }.take(80)
        val safeAndroid = androidVersion.trim().ifBlank { "Android" }.take(30)
        val ref = db.collection("accessRequests").document(uid)
        val existing = ref.get().await()

        if (!existing.exists()) {
            ref.set(
                mapOf(
                    "uid" to uid,
                    "email" to email,
                    "deviceModel" to safeModel,
                    "androidVersion" to safeAndroid,
                    "status" to "PENDING",
                    "requestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            "PENDING"
        } else {
            val currentStatus = existing.getString("status").orEmpty().ifBlank { "PENDING" }
            if (forceResubmit || currentStatus == "PENDING") {
                ref.update(
                    mapOf(
                        "deviceModel" to safeModel,
                        "androidVersion" to safeAndroid,
                        "status" to "PENDING",
                        "requestedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                "PENDING"
            } else {
                currentStatus
            }
        }
    }

    fun observeMyAccessRequestStatus(uid: String): Flow<String?> =
        db.collection("accessRequests").document(uid)
            .snapshots()
            .map { doc ->
                if (doc.exists()) doc.getString("status") else null
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }

    fun observePendingAccessRequests(): Flow<List<AccessRequest>> = flow {
        if (!isCurrentUserOwner()) {
            emit(emptyList())
            return@flow
        }
        val uid = auth.currentUser?.uid ?: run {
            emit(emptyList())
            return@flow
        }
        emitAll(
            safeCollectionFlow("accessRequests", uid) { docs ->
                docs.mapNotNull {
                    it.toObject(AccessRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                    .filter { it.status == "PENDING" }
                    .sortedByDescending { it.requestedAt?.toDate()?.time ?: 0L }
            }
        )
    }

    suspend fun approveAccessRequest(
        request: AccessRequest,
        currentAllowedEmails: List<String>,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "accessRequests/${request.uid}") {
        require(isCurrentUserOwner()) { "Hanya pemilik ($AUTHORIZED_EMAIL) yang dapat menyetujui akses." }
        val cleanEmail = request.email.trim().lowercase()
        val updatedEmails = (currentAllowedEmails + cleanEmail)
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && it != AUTHORIZED_EMAIL.lowercase() }
            .distinct()
            .take(20)
        // First add email to allowedEmails so requester passes verifyCurrentUserAccess() immediately on APPROVED
        db.collection("settings").document("accessControl").set(
            mapOf(
                "settingKey" to "accessControl",
                "allowedEmails" to updatedEmails,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        cacheApprovedEmails(updatedEmails)

        db.collection("accessRequests").document(request.uid).update(
            mapOf(
                "status" to "APPROVED",
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun rejectAccessRequest(request: AccessRequest): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "accessRequests/${request.uid}") {
            require(isCurrentUserOwner()) { "Hanya pemilik ($AUTHORIZED_EMAIL) yang dapat menolak akses." }
            db.collection("accessRequests").document(request.uid).update(
                mapOf(
                    "status" to "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    private suspend inline fun <T> runCatchingFirestore(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> T,
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
