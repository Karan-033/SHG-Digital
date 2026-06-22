package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Member::class,
        Meeting::class,
        AttendanceRecord::class,
        Loan::class,
        Transaction::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memberDao(): MemberDao
    abstract fun meetingDao(): MeetingDao
    abstract fun attendanceRecordDao(): AttendanceRecordDao
    abstract fun loanDao(): LoanDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shg_digital_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(
                        database.memberDao(),
                        database.meetingDao(),
                        database.loanDao(),
                        database.transactionDao()
                    )
                }
            }
        }

        suspend fun populateDatabase(
            memberDao: MemberDao,
            meetingDao: MeetingDao,
            loanDao: LoanDao,
            transactionDao: TransactionDao
        ) {
            // Seed Members
            val members = listOf(
                Member(
                    id = "SHG-101",
                    name = "Rajni Mehra",
                    phone = "+91 98765 11111",
                    avatarUrl = null,
                    totalSavings = 12500.0,
                    activeLoan = 0.0,
                    outstandingLoan = 0.0,
                    creditScore = 750
                ),
                Member(
                    id = "SHG-102",
                    name = "Sunita Devi",
                    phone = "+91 98765 22222",
                    avatarUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuDIDqLmYk7wf0cIvgZzPFKznhlA4h6p9EVyIDGzB_rqMkjFCIEuY69kmpY8d-CaUOyBTm0JlqNg-KH4bxsz5vZQYREnCgBLX9PDXz_grueJrVEmvx0lmLrVx5GBzuyTGij2EklqPTX08asbtcXgmDwXO3oijvbRDcRQC8UO5w3KqSQxQIyapP8YMZ7Zv43VDdXwZGouhd3wsxTVA1PM62KY4J578T7lGXHgz-RnzotHC2lnMpBiGeSshhfq61gSrvX_10V4-_ePh7Q",
                    totalSavings = 8000.0,
                    activeLoan = 3000.0,
                    outstandingLoan = 1800.0,
                    creditScore = 740
                ),
                Member(
                    id = "SHG-103",
                    name = "Pooja Kumari",
                    phone = "+91 98765 33333",
                    avatarUrl = null,
                    totalSavings = 9200.0,
                    activeLoan = 0.0,
                    outstandingLoan = 0.0,
                    creditScore = 760
                ),
                Member(
                    id = "SHG-104",
                    name = "Anita Mahto",
                    phone = "+91 98765 44444",
                    avatarUrl = null,
                    totalSavings = 11000.0,
                    activeLoan = 2500.0,
                    outstandingLoan = 1200.0,
                    creditScore = 710
                ),
                Member(
                    id = "SHG-105",
                    name = "Geeta Sah",
                    phone = "+91 98765 55555",
                    avatarUrl = null,
                    totalSavings = 10500.0,
                    activeLoan = 1500.0,
                    outstandingLoan = 800.0,
                    creditScore = 730
                ),
                Member(
                    id = "SHG-106",
                    name = "Sushila Devi",
                    phone = "+91 98765 43210",
                    avatarUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuAW2etRF5XFWp5JvONMF3ar0sTGjtOcHtA8Eg-u9z4lB-050w7RHib3thkp91O4pdnYT5nrfNVhthI5s-M6vwonNl125PfFYn2kEjmLu058dRrv52BeVy0qWL-jTgTxcsB6kqHw-DP50V3RNDlDjJUagxoHoZJpl0IRzVtJQlDL6bdvgwkUTIcKQSd9NfYQNetRhgEtobE4yC5kvBtenwKjq-UfRQdUHrN2Kj7ZAOIxUSmzqmoengAtjgZ53sfDhayamCMUfCXQt9Y",
                    totalSavings = 8500.0,
                    activeLoan = 2000.0,
                    outstandingLoan = 1200.0,
                    creditScore = 742
                ),
                Member(
                    id = "SHG-107",
                    name = "Meena Devi",
                    phone = "+91 98765 77777",
                    avatarUrl = null,
                    totalSavings = 14000.0,
                    activeLoan = 4000.0,
                    outstandingLoan = 2000.0,
                    creditScore = 745
                )
            )

            for (m in members) {
                memberDao.insertMember(m)
            }

            // Seed Some Meetings
            meetingDao.insertMeeting(
                Meeting(
                    id = 1,
                    date = "Oct 12, 2023",
                    attendanceSummary = "24/24 Present",
                    totalSavings = 1200.0,
                    isFinalized = true
                )
            )

            meetingDao.insertMeeting(
                Meeting(
                    id = 2,
                    date = "Sep 12, 2023",
                    attendanceSummary = "22/24 Present",
                    totalSavings = 1100.0,
                    isFinalized = true
                )
            )

            // Seed Some Transaction History
            val transactions = listOf(
                Transaction(
                    date = "Oct 24, 2023",
                    description = "Savings Collection - Oct 2023",
                    type = "Receipt",
                    amount = 5000.0
                ),
                Transaction(
                    date = "Oct 22, 2023",
                    description = "Loan Disbursed - Sushila Devi",
                    type = "Payment",
                    amount = 10000.0,
                    memberId = "SHG-106"
                ),
                Transaction(
                    date = "Oct 18, 2023",
                    description = "Interest Received - SBI FD",
                    type = "Receipt",
                    amount = 850.0
                ),
                Transaction(
                    date = "Oct 15, 2023",
                    description = "Stationery & Audit Fees",
                    type = "Payment",
                    amount = 450.0
                ),
                Transaction(
                    date = "Oct 10, 2023",
                    description = "Member Registration Fee",
                    type = "Receipt",
                    amount = 200.0
                )
            )

            for (t in transactions) {
                transactionDao.insertTransaction(t)
            }

            // Seed active loans
            val loans = listOf(
                Loan(
                    memberId = "SHG-102",
                    memberName = "Sunita Devi",
                    amount = 3000.0,
                    interestRate = 12.0,
                    periodMonths = 6,
                    loanType = "Productive",
                    estEmi = 517.5,
                    dateDisbursed = "Oct 12, 2023",
                    outstanding = 1800.0
                ),
                Loan(
                    memberId = "SHG-106",
                    memberName = "Sushila Devi",
                    amount = 2000.0,
                    interestRate = 12.0,
                    periodMonths = 12,
                    loanType = "Emergency",
                    estEmi = 177.0,
                    dateDisbursed = "Oct 22, 2023",
                    outstanding = 1200.0
                )
            )

            for (l in loans) {
                loanDao.insertLoan(l)
            }
        }
    }
}
