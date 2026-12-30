package com.tyretrack.app.utils

import java.time.LocalDate

object DateUtils {
    fun today(): String = LocalDate.now().toString()
}
