package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.drive.GoogleDriveManager
import com.example.data.local.AppDatabase
import com.example.data.local.SessionStore
import com.example.data.media.LocalPhotoStorage
import com.example.data.media.StudioNotificationDispatcher
import com.example.data.repository.PhotoSelectRepository
import com.example.ui.navigation.PhotoSelectProApp
import com.example.ui.theme.PhotoSelectProTheme
import com.example.ui.viewmodel.PhotoSelectViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val appContext = applicationContext
        val repository = PhotoSelectRepository(
            db = AppDatabase.getInstance(appContext),
            sessionStore = SessionStore(appContext),
            mediaStorage = LocalPhotoStorage(appContext),
            driveManager = GoogleDriveManager(),
            notificationDispatcher = StudioNotificationDispatcher(appContext)
        )

        setContent {
            PhotoSelectProTheme {
                val vm: PhotoSelectViewModel = viewModel(
                    factory = PhotoSelectViewModel.Factory(repository)
                )
                PhotoSelectProApp(viewModel = vm)
            }
        }
    }
}
