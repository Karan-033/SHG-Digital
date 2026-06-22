package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "members")
data class Member(
    @PrimaryKey val id: String, // e.g. SHG-101
    val name: String,
    val phone: String,
    val avatarUrl: String?,
    val totalSavings: Double,
    val activeLoan: Double,
    val outstandingLoan: Double,
    val creditScore: Int,
    val groupName: String = "Jai Shakti SHG"
)

@Entity(tableName = "meetings")
data class Meeting(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // e.g. "Oct 24, 2023"
    val groupName: String = "Jai Shakti SHG",
    val attendanceSummary: String, // e.g. "24/24 Present"
    val totalSavings: Double,
    val isFinalized: Boolean = false
)

@Entity(tableName = "attendance_records")
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val meetingId: Int,
    val memberId: String,
    val isPresent: Boolean,
    val savingsAmount: Double,
    val fineAmount: Double
)

@Entity(tableName = "loans")
data class Loan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val memberId: String,
    val memberName: String,
    val amount: Double,
    val interestRate: Double, // e.g. 12.0 (% p.a.)
    val periodMonths: Int, // e.g. 12
    val loanType: String, // "Productive" or "Emergency"
    val estEmi: Double,
    val dateDisbursed: String,
    val outstanding: Double,
    val status: String = "Active" // "Active", "Settled"
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val description: String,
    val type: String, // "Receipt" or "Payment"
    val amount: Double,
    val memberId: String? = null
)
