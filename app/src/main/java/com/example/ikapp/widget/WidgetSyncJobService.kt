package com.example.ikapp.widget

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Uygulama açılmadan 15 dakikada bir widget verilerini D1'den senkronize eden JobService.
 */
class WidgetSyncJobService : JobService() {

    private var syncJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        syncJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetSyncHelper.syncFromCloud(applicationContext)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        syncJob?.cancel()
        return true
    }
}
