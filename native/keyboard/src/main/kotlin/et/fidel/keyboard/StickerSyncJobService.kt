package et.fidel.keyboard

import android.app.job.JobParameters
import android.app.job.JobService
import android.os.Process
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs sticker checks off the main thread at background priority, so typing
 * is never slowed by an update.
 */
class StickerSyncJobService : JobService() {
    private val stopFlags = HashMap<Int, AtomicBoolean>()

    override fun onStartJob(params: JobParameters): Boolean {
        val stopped = AtomicBoolean(false)
        synchronized(stopFlags) { stopFlags[params.jobId] = stopped }
        executor.execute {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            val result = runCatching { StickerSync.run(applicationContext) { stopped.get() } }
                .getOrDefault(StickerSync.Result.RETRY)
            synchronized(stopFlags) { stopFlags.remove(params.jobId) }
            if (!stopped.get()) {
                // Only the one-off check retries with backoff; the periodic one simply runs again later.
                val retry = result == StickerSync.Result.RETRY && params.jobId == StickerSync.JOB_SOON
                jobFinished(params, retry)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        synchronized(stopFlags) { stopFlags[params.jobId]?.set(true) }
        return true
    }

    private companion object {
        val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "fidel-sticker-sync")
        }
    }
}
