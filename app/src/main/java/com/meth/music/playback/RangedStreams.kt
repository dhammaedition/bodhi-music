package com.meth.music.playback

import com.meth.music.extension.ExtAudioRanges
import java.util.concurrent.ConcurrentHashMap

/**
 * METH: streams that must be read in small ranges, with backup links.
 *
 * Some servers (an extension's CDN) give a file no size in its link, so [ChunkedDataSource] can't
 * cut it into ranges and used to read it in one long request. Such a request can stall or be cut
 * after the first seconds, and nothing tried again: the song stopped and the player spun.
 * A source puts its link here, with the other links to the same file. [ChunkedDataSource] then
 * reads it a small range at a time, learns the size from the first answer, and on a failed or cut
 * range tries again on the next link.
 *
 * Nothing here knows which service the file comes from.
 */
object RangedStreams {
    internal class File(val links: List<String>, ranges: ExtAudioRanges?) {
        val length = ranges?.length?.takeIf { it > 0 }
        private val starts = if (ranges == null || length == null) longArrayOf() else {
            ranges.fragmentStarts.take(MAX_FRAGMENT_STARTS).filter { it in 1L until length }
                .distinct().sorted().toLongArray()
        }

        /** End at a known fragment when possible, while keeping the network request bounded. */
        fun rangeLength(position: Long, limit: Long): Long {
            val index = starts.binarySearch(position + limit).let { if (it >= 0) it else -it - 2 }
            val end = starts.getOrNull(index) ?: return limit
            return if (end > position) end - position else limit
        }
    }

    private val mirrors = LinkedHashMap<String, File>(16, 0.75f, true)
    private val penalties = ConcurrentHashMap<String, Long>()

    /** Marks [urls] (best first) as one file to read in ranges. */
    @Synchronized
    fun register(urls: List<String>, ranges: ExtAudioRanges? = null) {
        val list = urls.distinct().filter { it.isNotBlank() }
        val file = File(list, ranges)
        list.forEach { mirrors[it] = file }
        while (mirrors.size > MAX_FILES) {
            val first = mirrors.entries.iterator()
            first.next()
            first.remove()
        }
    }

    @Synchronized
    internal fun fileFor(url: String): File? = mirrors[url]

    /** Every surviving link to the file, with recently failed hosts ordered last. */
    internal fun linksFor(file: File, preferred: String): List<String> {
        val now = System.currentTimeMillis()
        return file.links.sortedWith(
            compareBy<String> { (penalties[host(it)] ?: 0L) > now }.thenBy { it != preferred },
        )
    }

    /** [url]'s host failed or was slow: it is tried last for a while. */
    fun penalise(url: String) {
        penalties[host(url)] = System.currentTimeMillis() + PENALTY_MS
    }

    fun cleared(url: String) {
        penalties.remove(host(url))
    }

    private fun host(url: String) = url.substringAfter("://").substringBefore('/')

    private const val MAX_FILES = 400
    private const val MAX_FRAGMENT_STARTS = 32_768
    private const val PENALTY_MS = 5 * 60_000L
}
