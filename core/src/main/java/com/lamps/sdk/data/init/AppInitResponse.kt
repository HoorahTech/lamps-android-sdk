package com.lamps.sdk.data.init

internal class AppInitResponse(
    val token: String,
    val clientIp: String,
    val channelList: List<ChannelInfoResponse>,
    val rewardAdSlots: List<RewardSlotResponse>,
    val monitorLinks: MonitorLinksResponse,
    val gameCenterPage: String = "",
    val gamePlayPageTemplate: String = "",
    val autoReloadTime: Long? = null,
    val adTimeoutTime: Double? = null,
    val cid: String = ""
) {
    override fun toString(): String {
        return "AppInitResponse(cid=$cid, clientIp=$clientIp, " +
            "channelList=$channelList, rewardAdSlots=$rewardAdSlots, " +
            "monitorLinks=$monitorLinks, gameCenterPage=$gameCenterPage, " +
            "gamePlayPageTemplate=$gamePlayPageTemplate, autoReloadTime=$autoReloadTime, " +
            "adTimeoutTime=$adTimeoutTime)"
    }
}

internal fun AppInitResponse.getChannelAppId(channelName: String): String? {
    return channelList.firstOrNull { it.channelName == channelName }?.channelAppId
}

enum class RewardSlotType {
    PD,
    BD;

    companion object {
        fun from(raw: String): RewardSlotType {
            return values().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PD
        }
    }
}

class ChannelInfoResponse(
    val channelName: String,
    val channelId: String,
    val channelAppId: String,
    val channelAppKey: String = ""
)

class RewardSlotResponse(
    val slotId: String,
    val type: RewardSlotType,
    val price: Double,
    val channelName: String,
    val channelId: String
)

internal class MonitorLinksResponse(
    val rm: List<String>,
    val pm: List<String>,
    val cm: List<String>,
    val wm: List<String>,
    val dm: List<String>
)

internal data class AppInitRequest(
    val androidId: String,
    val appId: String,
    val version: String,
    val oaid: String,
    val os: String,
    val userPortraits: List<String> = emptyList()
)

internal data class AppInitDataSnapshot(
    val data: AppInitResponse,
    val raw: String
) {
    override fun toString(): String = "AppInitDataSnapshot(data=$data)"
}
