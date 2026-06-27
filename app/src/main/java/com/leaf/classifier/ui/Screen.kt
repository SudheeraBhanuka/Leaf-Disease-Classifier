package com.leaf.classifier.ui

/** Sealed class defining all navigation destinations in the app */
sealed class Screen(val route: String) {
    object Home   : Screen("home")
    object Camera : Screen("camera")
    object Result : Screen("result")
}
