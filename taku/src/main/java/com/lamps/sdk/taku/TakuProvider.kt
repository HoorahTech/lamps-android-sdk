package com.lamps.sdk.taku

import com.lamps.sdk.data.sdk.provider.ISdkProvider
import com.lamps.sdk.provider.LampsProvider

class TakuProvider : LampsProvider() {
    override fun createProvider(): ISdkProvider = TakuSdkProvider()
}
