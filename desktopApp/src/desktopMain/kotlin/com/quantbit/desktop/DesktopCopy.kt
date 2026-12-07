package com.quantbit.desktop

import java.util.ResourceBundle

object DesktopCopy {
    private val bundle = ResourceBundle.getBundle("desktop.strings")
    val appName: String = bundle.getString("app_name")
}
