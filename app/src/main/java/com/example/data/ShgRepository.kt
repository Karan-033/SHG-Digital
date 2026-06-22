package com.example.data

import kotlinx.coroutines.flow.Flow

class ShgRepository(
    private val memberDao: MemberDao,
    private val meetingDao: MeetingDao,
    private val attendanceRecordDao: AttendanceRecordDao,
    private val loanDao: LoanDao,
    private val transactionDao: TransactionDao
) {
    val allMembers: Flow<List<Member>> = memberDao.getAllMembers()

    fun getMemberById(id: String): Flow<Member?> = memberDao.getMemberById(id)

    suspend fun insertMember(member: Member) = memberDao.insertMember(member)

    suspend fun updateMember(member: Member) = memberDao.updateMember(member)

    suspend fun deleteMember(id: String) = memberDao.deleteMember(id)

    val allMeetings: Flow<List<Meeting>> = meetingDao.getAllMeetings()

    suspend fun insertMeeting(meeting: Meeting): Long = meetingDao.insertMeeting(meeting)

    suspend fun finalizeMeeting(meetingId: Int) = meetingDao.finalizeMeeting(meetingId)

    fun getRecordsForMeeting(meetingId: Int): Flow<List<AttendanceRecord>> =
        attendanceRecordDao.getRecordsForMeeting(meetingId)

    suspend fun insertAttendanceRecords(records: List<AttendanceRecord>) =
        attendanceRecordDao.insertRecords(records)

    val allLoans: Flow<List<Loan>> = loanDao.getAllLoans()

    suspend fun insertLoan(loan: Loan) = loanDao.insertLoan(loan)

    suspend fun updateLoan(loan: Loan) = loanDao.updateLoan(loan)

    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()

    suspend fun insertTransaction(transaction: Transaction) =
        transactionDao.insertTransaction(transaction)
}
