package com.lamps.sdk.data.sdk.channel

import com.lamps.sdk.data.init.ChannelInfoResponse

enum class SdkChannel(val id: String, val displayName: String) {
    CSJ("CSJ", "穿山甲"),
    GDT("GDT", "优量汇"),
    NOAH("NOAH", "汇川"),
    TAKU("TAKU", "塔酷"),
    CUSTOM("CUSTOM", "渠道自定义");

    fun matchesId(raw: String): Boolean = raw.trim().equals(id, ignoreCase = true)

    fun matches(raw: String): Boolean {
        return matchesId(raw) || raw.trim().equals(displayName, ignoreCase = true)
    }

    fun matches(channel: ChannelInfoResponse): Boolean = matches(channel.channelName)
}
