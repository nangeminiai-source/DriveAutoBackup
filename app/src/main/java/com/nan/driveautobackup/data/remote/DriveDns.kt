package com.nan.driveautobackup.data.remote

import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.*

// Android DNS can block well beyond the HTTP connect timeout. Always use the
// system resolver, including Private DNS. Never queue unlimited stalled requests.
internal class DriveDns(
    private val system: Dns = Dns.SYSTEM,
    private val timeoutMillis: Long = 12_000
) : Dns {
    private val workers = ThreadPoolExecutor(
        0, 2, 30L, TimeUnit.SECONDS, SynchronousQueue(),
        ThreadFactory { task -> Thread(task, "Drive DNS").apply { isDaemon = true } }
    )

    override fun lookup(hostname: String): List<InetAddress> {
        val task = try {
            workers.submit(Callable { system.lookup(hostname) })
        } catch (busy: RejectedExecutionException) {
            throw failure(busy)
        }
        return try {
            task.get(timeoutMillis, TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            task.cancel(true)
            throw failure(e)
        } catch (e: InterruptedException) {
            task.cancel(true)
            Thread.currentThread().interrupt()
            throw failure(e)
        } catch (e: ExecutionException) {
            val reason = e.cause
            if (reason is Error) throw reason
            if (reason is UnknownHostException) throw reason
            throw failure(e)
        }
    }

    private fun failure(e: Exception) = UnknownHostException("Drive DNS unavailable").apply {
        initCause(e)
    }
}
