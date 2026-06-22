package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ShgViewModel(
    application: Application,
    private val repository: ShgRepository
) : AndroidViewModel(application) {

    // --- Authentication Context ---
    var isLoggedIn by mutableStateOf(false)
    var loggedInUserEmail by mutableStateOf("karanvish880489@gmail.com")
    var loggedInUserName by mutableStateOf("Lakshmi Devi")
    var loggedInUserAvatar by mutableStateOf("https://lh3.googleusercontent.com/aida-public/AB6AXuAJcHlemgmdxma1Jq2TjKtkiN81FSNUHcGRf7k8LKEw5zDN3acB4K2VGJ9zW9Nb25xjF_0jKDmkSNiSE3f40Q36DvY98FNLYP23PmIGKhtSeLFSl6eQd5CV_uv4YWz855WqGWG7t-FteT_L-JIZ-76VC7NTOgGZcYJFCrlE0JofoDTZiTOc2HjDZ664oKh4JowNImpjNRq3q91RZz-XdHoM-sorzPFrd-FPM3Q7VghpefbdvBm320cQOVvL9l7YAYeWpqPKeJj87YY")

    // --- Language State (Bilingual support) ---
    var isHindi by mutableStateOf(false)

    // --- Financial Configuration ---
    var defaultMonthlySavings by mutableStateOf(500.0)
    var defaultLoanInterest by mutableStateOf(12.0) // % p.a.
    var defaultAbsenceFine by mutableStateOf(50.0)

    // --- Available Cash (Internal ledger) ---
    var availableCash by mutableStateOf(12400.0)

    // --- Reactive Data Streams from Room ---
    val members: StateFlow<List<Member>> = repository.allMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val meetings: StateFlow<List<Meeting>> = repository.allMeetings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loans: StateFlow<List<Loan>> = repository.allLoans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active states inside UI flow ---
    var selectedMemberId by mutableStateOf<String?>("SHG-106") // Default to Sushila Devi for profile
    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedMember: StateFlow<Member?> = snapshotFlow { selectedMemberId }
        .flatMapLatest { id ->
            if (id != null) repository.getMemberById(id) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Meeting Record Builder State ---
    // Mapping of memberId to status, savings, fine for current meeting session
    var activeMeetingAttendanceMap = mutableStateOf<Map<String, MeetingMemberState>>(emptyMap())

    data class MeetingMemberState(
        val isPresent: Boolean = true,
        val savingsAmount: Double = 500.0,
        val fineAmount: Double = 0.0
    )

    // Initialize Active Meeting State
    fun initializeMeetingSession(memberList: List<Member>) {
        val initialMap = memberList.associate { member ->
            member.id to MeetingMemberState(
                isPresent = true,
                savingsAmount = defaultMonthlySavings,
                fineAmount = 0.0
            )
        }
        activeMeetingAttendanceMap.value = initialMap
    }

    fun updateAttendance(memberId: String, isPresent: Boolean) {
        val current = activeMeetingAttendanceMap.value[memberId] ?: MeetingMemberState()
        val defaultSavings = if (isPresent) defaultMonthlySavings else 0.0
        val defaultFine = if (!isPresent) defaultAbsenceFine else 0.0
        activeMeetingAttendanceMap.value = activeMeetingAttendanceMap.value + (memberId to current.copy(
            isPresent = isPresent,
            savingsAmount = defaultSavings,
            fineAmount = defaultFine
        ))
    }

    fun updateSavingsAmount(memberId: String, amount: Double) {
        val current = activeMeetingAttendanceMap.value[memberId] ?: MeetingMemberState()
        activeMeetingAttendanceMap.value = activeMeetingAttendanceMap.value + (memberId to current.copy(
            savingsAmount = amount
        ))
    }

    fun updateFineAmount(memberId: String, amount: Double) {
        val current = activeMeetingAttendanceMap.value[memberId] ?: MeetingMemberState()
        activeMeetingAttendanceMap.value = activeMeetingAttendanceMap.value + (memberId to current.copy(
            fineAmount = amount
        ))
    }

    // Submit Meeting Record, saving to Room and Transactions
    fun finalizeMeeting(onComplete: () -> Unit) {
        viewModelScope.launch {
            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
            val attendanceStates = activeMeetingAttendanceMap.value
            if (attendanceStates.isEmpty()) return@launch

            val presentCount = attendanceStates.values.count { it.isPresent }
            val totalCollectedSavings = attendanceStates.values.sumOf { it.savingsAmount }
            val totalCollectedFines = attendanceStates.values.sumOf { it.fineAmount }
            val totalCollected = totalCollectedSavings + totalCollectedFines

            // 1. Create and insert the Meeting entry
            val meeting = Meeting(
                date = dateStr,
                attendanceSummary = "$presentCount/${attendanceStates.size} Present",
                totalSavings = totalCollectedSavings
            )
            val meetingId = repository.insertMeeting(meeting).toInt()

            // 2. Save individual records and update member savings balances
            val records = attendanceStates.map { (memberId, state) ->
                AttendanceRecord(
                    meetingId = meetingId,
                    memberId = memberId,
                    isPresent = state.isPresent,
                    savingsAmount = state.savingsAmount,
                    fineAmount = state.fineAmount
                )
            }
            repository.insertAttendanceRecords(records)

            // Update individual members' totals in Room database
            for ((mId, state) in attendanceStates) {
                repository.getMemberById(mId).first()?.let { member ->
                    val updatedMember = member.copy(
                        totalSavings = member.totalSavings + state.savingsAmount
                    )
                    repository.updateMember(updatedMember)
                }
            }

            // 3. Register Transaction
            val transaction = Transaction(
                date = dateStr,
                description = "Meeting Collection - $dateStr",
                type = "Receipt",
                amount = totalCollected
            )
            repository.insertTransaction(transaction)

            // 4. Update core ViewModel metrics
            availableCash += totalCollected

            onComplete()
        }
    }

    // --- Loan Disbursement State & Calculation ---
    var loanMemberId by mutableStateOf("")
    var loanAmount by mutableStateOf(10000.0)
    var loanInterestPercentage by mutableStateOf(12.0)
    var loanPeriodMonths by mutableStateOf(12)
    var loanType by mutableStateOf("Productive") // or "Emergency"

    // Live calculations
    fun calculateMonthlyEmi(): Double {
        val p = loanAmount
        val rateAnnual = if (loanType == "Emergency") 0.0 else loanInterestPercentage
        val r = rateAnnual / 1200.0 // monthly decimal interest
        val n = loanPeriodMonths.toDouble()
        return if (r == 0.0) {
            p / n
        } else {
            (p * r * Math.pow(1 + r, n)) / (Math.pow(1 + r, n) - 1)
        }
    }

    fun getEmiAmortizationSchedule(): List<AmortizationRow> {
        val emi = calculateMonthlyEmi()
        val list = mutableListOf<AmortizationRow>()
        var balance = loanAmount
        val rateAnnual = if (loanType == "Emergency") 0.0 else loanInterestPercentage
        val r = rateAnnual / 1200.0

        for (month in 1..minOf(loanPeriodMonths, 5)) {
            val interest = balance * r
            val principal = emi - interest
            balance -= principal
            list.add(AmortizationRow(month, principal, interest, emi))
        }
        return list
    }

    data class AmortizationRow(
        val month: Int,
        val principal: Double,
        val interest: Double,
        val total: Double
    )

    var loanStatusMessage by mutableStateOf<String?>(null)
    var isLoanSuccess by mutableStateOf(true)

    fun disburseLoan(memberList: List<Member>, onComplete: () -> Unit) {
        val selectedMember = memberList.find { it.id == loanMemberId } ?: memberList.firstOrNull()
        if (selectedMember == null) {
            isLoanSuccess = false
            loanStatusMessage = "Please select a valid member"
            return
        }

        if (loanAmount > availableCash) {
            isLoanSuccess = false
            loanStatusMessage = "Insufficient Available Cash (₹$availableCash)"
            return
        }

        viewModelScope.launch {
            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
            val emi = calculateMonthlyEmi()

            // 1. Save new Loan model in Room database
            val loanObj = Loan(
                memberId = selectedMember.id,
                memberName = selectedMember.name,
                amount = loanAmount,
                interestRate = if (loanType == "Emergency") 0.0 else loanInterestPercentage,
                periodMonths = loanPeriodMonths,
                loanType = loanType,
                estEmi = emi,
                dateDisbursed = dateStr,
                outstanding = loanAmount
            )
            repository.insertLoan(loanObj)

            // 2. Update Member activeLoan and outstandingLoan
            val updatedMember = selectedMember.copy(
                activeLoan = selectedMember.activeLoan + loanAmount,
                outstandingLoan = selectedMember.outstandingLoan + loanAmount
            )
            repository.updateMember(updatedMember)

            // 3. Create debit Transaction
            val transaction = Transaction(
                date = dateStr,
                description = "Loan Disbursement - ${selectedMember.name}",
                type = "Payment",
                amount = loanAmount,
                memberId = selectedMember.id
            )
            repository.insertTransaction(transaction)

            // 4. Update core cash metrics
            availableCash -= loanAmount

            isLoanSuccess = true
            loanStatusMessage = "Approve & Disburse Successful!"
            onComplete()
        }
    }

    // --- Admin Operations ---
    var isBackingUp by mutableStateOf(false)
    var isRestoring by mutableStateOf(false)

    fun triggerBackup(onComplete: () -> Unit) {
        isBackingUp = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500) // Visual progress simulation
            isBackingUp = false
            onComplete()
        }
    }

    fun triggerRestore(onComplete: () -> Unit) {
        isRestoring = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500) // Visual progress simulation
            isRestoring = false
            onComplete()
        }
    }

    var newMemberName by mutableStateOf("")
    var newMemberPhone by mutableStateOf("")
    var memberAddMessage by mutableStateOf<String?>(null)

    val nameError: String?
        get() {
            if (newMemberName.isEmpty()) return null
            if (newMemberName.trim().length < 2) return "Name must be at least 2 characters long"
            if (newMemberName.any { it.isDigit() }) return "Name should not contain numbers"
            return null
        }

    val phoneError: String?
        get() {
            if (newMemberPhone.isEmpty()) return null
            if (newMemberPhone.length != 10 || !newMemberPhone.all { it.isDigit() }) {
                return "Phone must be exactly 10 digits"
            }
            return null
        }

    fun addMember(onComplete: () -> Unit) {
        val trimmedName = newMemberName.trim()
        if (trimmedName.isBlank() || newMemberPhone.isBlank()) {
            memberAddMessage = "Name and Phone are mandatory"
            return
        }
        if (trimmedName.length < 2) {
            memberAddMessage = "Name must be at least 2 characters"
            return
        }
        if (trimmedName.any { it.isDigit() }) {
            memberAddMessage = "Name should not contain numbers"
            return
        }
        if (newMemberPhone.length != 10 || !newMemberPhone.all { it.isDigit() }) {
            memberAddMessage = "Phone must be exactly 10 digits"
            return
        }
        val phoneMatched = members.value.any { it.phone == newMemberPhone }
        if (phoneMatched) {
            memberAddMessage = "A member with this phone number already exists"
            return
        }

        viewModelScope.launch {
            val randomId = "SHG-${(108..999).random()}"
            val member = Member(
                id = randomId,
                name = trimmedName,
                phone = newMemberPhone,
                avatarUrl = null,
                totalSavings = 0.0,
                activeLoan = 0.0,
                outstandingLoan = 0.0,
                creditScore = (680..790).random()
            )
            repository.insertMember(member)
            newMemberName = ""
            newMemberPhone = ""
            memberAddMessage = null
            onComplete()
        }
    }

    // Secure login context simulation using Google Sign-in Firebase Auth
    fun handleGoogleSignIn(onSuccess: () -> Unit) {
        viewModelScope.launch {
            // Emulate authentication loop smoothly
            kotlinx.coroutines.delay(800)
            isLoggedIn = true
            onSuccess()
        }
    }

    fun handleLogout() {
        isLoggedIn = false
    }
}
