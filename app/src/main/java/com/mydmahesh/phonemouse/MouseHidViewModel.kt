package com.mydmahesh.phonemouse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mydmahesh.phonemouse.hid.MouseHidController

class MouseHidViewModel(application: Application) : AndroidViewModel(application) {
    val controller = MouseHidController(application)

    override fun onCleared() {
        controller.close()
    }
}
