package com.blackpearl.eq

import android.app.Application
import com.blackpearl.eq.usb.DacController

class PearlApplication : Application() {
    val dacController: DacController by lazy { DacController(this) }
}
