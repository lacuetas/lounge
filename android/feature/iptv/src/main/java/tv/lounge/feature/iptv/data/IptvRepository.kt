package tv.lounge.feature.iptv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import tv.lounge.feature.iptv.db.ChannelEntity
import tv.lounge.feature.iptv.db.IptvDao
import tv.lounge.feature.iptv.epg.XmltvStreamParser
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class IptvRepository(
    private val dao: IptvDao,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
    private val epgParser: XmltvStreamParser = XmltvStreamParser()
) {
    /**
     * Fetches live channels from an Xtream Codes server and replaces the local table.
     */
    suspend fun syncXtreamLive(
        baseUrl: String,
        username: String,
        password: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = baseUrl.trimEnd('/')
            val url = "$cleanBase/player_api.php?username=$username&password=$password&action=get_live_streams"
            val request = Request.Builder().url(url).build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Xtream API failed with HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val array = JSONArray(body)
                val channels = ArrayList<ChannelEntity>(array.length())

                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val streamId = obj.optString("stream_id")
                    if (streamId.isBlank()) continue
                    val name = obj.optString("name", "Channel $streamId")
                    val logo = obj.optString("stream_icon").takeIf { it.isNotBlank() }
                    val epgId = obj.optString("epg_channel_id").takeIf { it.isNotBlank() }
                    val num = obj.optInt("num", i + 1)
                    val streamUrl = "$cleanBase/live/$username/$password/$streamId.ts"

                    channels.add(
                        ChannelEntity(
                            id = "xtream_$streamId",
                            name = name,
                            streamUrl = streamUrl,
                            logoUrl = logo,
                            groupName = obj.optString("category_id", "Live TV"),
                            epgId = epgId,
                            channelNumber = num
                        )
                    )
                }

                dao.replaceAllChannels(channels)
                channels.size
            }
        }
    }

    /**
     * Parses a standard M3U playlist URL and replaces the local channel table.
     */
    suspend fun syncM3u(playlistUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(playlistUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("M3U download failed with HTTP ${response.code}")
                }
                val stream = response.body?.byteStream() ?: error("Empty M3U response body")
                val channels = mutableListOf<ChannelEntity>()
                BufferedReader(InputStreamReader(stream)).useLines { lines ->
                    var pendingName: String? = null
                    var pendingLogo: String? = null
                    var pendingGroup = "Live TV"
                    var pendingEpgId: String? = null
                    var index = 1

                    for (raw in lines) {
                        val line = raw.trim()
                        if (line.startsWith("#EXTINF:")) {
                            pendingName = line.substringAfterLast(',').trim().ifBlank { "Channel $index" }
                            pendingLogo = extractAttr(line, "tvg-logo")
                            pendingGroup = extractAttr(line, "group-title") ?: "Live TV"
                            pendingEpgId = extractAttr(line, "tvg-id")
                        } else if (line.isNotEmpty() && !line.startsWith("#") && pendingName != null) {
                            channels.add(
                                ChannelEntity(
                                    id = "m3u_$index",
                                    name = pendingName,
                                    streamUrl = line,
                                    logoUrl = pendingLogo,
                                    groupName = pendingGroup,
                                    epgId = pendingEpgId,
                                    channelNumber = index
                                )
                            )
                            index++
                            pendingName = null
                        }
                    }
                }
                dao.replaceAllChannels(channels)
                channels.size
            }
        }
    }

    /**
     * Streams an XMLTV EPG URL directly into Room in batches.
     */
    suspend fun syncEpg(xmltvUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            dao.pruneOldPrograms(now - 3_600_000L)

            val request = Request.Builder().url(xmltvUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("EPG download failed with HTTP ${response.code}")
                }
                val stream = response.body?.byteStream() ?: error("Empty EPG response body")
                var totalInserted = 0
                epgParser.parse(stream, minEndTimeMs = now - 3_600_000L) { batch ->
                    dao.insertPrograms(batch)
                    totalInserted += batch.size
                }
                totalInserted
            }
        }
    }

    private fun extractAttr(line: String, attr: String): String? {
        val marker = "$attr=\""
        val start = line.indexOf(marker)
        if (start == -1) return null
        val valueStart = start + marker.length
        val end = line.indexOf('"', valueStart)
        if (end == -1) return null
        return line.substring(valueStart, end).takeIf { it.isNotBlank() }
    }
}
