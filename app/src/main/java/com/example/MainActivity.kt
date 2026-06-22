package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.ShgRepository
import com.example.ui.ShgAppContent
import com.example.ui.ShgViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core scopes and database setup
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val database = AppDatabase.getDatabase(applicationContext, appScope)
        val repository = ShgRepository(
            database.memberDao(),
            database.meetingDao(),
            database.attendanceRecordDao(),
            database.loanDao(),
            database.transactionDao()
        )

        // Instantiate ShgViewModel with constructors injection
        val factory = ShgViewModelFactory(application, repository)
        val viewModel = ViewModelProvider(this, factory)[ShgViewModel::class.java]

        setContent {
            MyApplicationTheme {
                ShgAppContent(viewModel = viewModel)
            }
        }
    }
}

class ShgViewModelFactory(
    private val application: Application,
    private val repository: ShgRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShgViewModel::class.java)) {
            return ShgViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
