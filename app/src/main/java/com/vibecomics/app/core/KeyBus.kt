package com.vibecomics.app.core

/** Routes hardware key presses (volume buttons, dpad) from the Activity to the active reader. */
object KeyBus {
    var handler: ((Int) -> Boolean)? = null
}
