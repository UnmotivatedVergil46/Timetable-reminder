package com.example.teachertimetable

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val compiledCsv = File(context.filesDir, "compiled_timetable.csv")
            if (compiledCsv.exists()) {
                try {
                    val reader = BufferedReader(InputStreamReader(compiledCsv.inputStream()))
                    TimetableScheduler.processCsvReader(context, reader)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
