package com.example.ilactakip

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class SktIsi(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        SktKontrol.kontrolEt(applicationContext)
        return Result.success()
    }
}