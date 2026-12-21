package tv.lounge.feature.iptv.epg

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import tv.lounge.feature.iptv.db.ProgramEntity
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class XmltvStreamParser(
    private val batchSize: Int = 500
) {
    /**
     * Streams an XMLTV InputStream and invokes [onBatch] for every [batchSize] parsed programs.
     * Programs that already ended before [minEndTimeMs] are skipped.
     */
    suspend fun parse(
        inputStream: InputStream,
        minEndTimeMs: Long = System.currentTimeMillis() - 3_600_000L,
        onBatch: suspend (List<ProgramEntity>) -> Unit
    ) {
        val parser: XmlPullParser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(inputStream, null)
        }

        val batch = ArrayList<ProgramEntity>(batchSize)
        var eventType = parser.eventType

        var currentChannelId: String? = null
        var currentStartMs = 0L
        var currentEndMs = 0L
        var currentTitle: String? = null
        var currentDesc: String? = null
        var currentCategory: String? = null
        var currentTag: String? = null

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "programme") {
                        currentChannelId = parser.getAttributeValue(null, "channel")
                        currentStartMs = parseXmltvDate(parser.getAttributeValue(null, "start"))
                        currentEndMs = parseXmltvDate(parser.getAttributeValue(null, "stop"))
                        currentTitle = null
                        currentDesc = null
                        currentCategory = null
                    }
                }

                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim()
                    if (!text.isNullOrEmpty() && currentChannelId != null) {
                        when (currentTag) {
                            "title" -> if (currentTitle == null) currentTitle = text
                            "desc" -> if (currentDesc == null) currentDesc = text
                            "category" -> if (currentCategory == null) currentCategory = text
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (parser.name == "programme") {
                        val channelId = currentChannelId
                        val title = currentTitle
                        if (channelId != null && !title.isNullOrBlank() && currentEndMs >= minEndTimeMs) {
                            batch.add(
                                ProgramEntity(
                                    channelEpgId = channelId,
                                    title = title,
                                    description = currentDesc,
                                    startTimeMs = currentStartMs,
                                    endTimeMs = currentEndMs,
                                    category = currentCategory
                                )
                            )
                            if (batch.size >= batchSize) {
                                onBatch(batch.toList())
                                batch.clear()
                            }
                        }
                        currentChannelId = null
                    }
                    currentTag = null
                }
            }
            eventType = parser.next()
        }

        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
            batch.clear()
        }
    }

    private fun parseXmltvDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return try {
            val cleaned = raw.trim()
            val format = if (cleaned.contains(' ')) {
                SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
            } else {
                SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }
            format.parse(cleaned)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
