package com.lamps.sdk.custom

import com.lamps.sdk.data.sdk.provider.ISdkProvider
import com.lamps.sdk.provider.LampsProvider

class CustomProvider : LampsProvider() {
    override fun createProvider(): ISdkProvider = CustomRewardSdkProvider()
}
