package com.nfc.ifru

import android.content.Context

object AppGraph {
    lateinit var providers: ProviderRepository
        private set
    lateinit var logs: LogRepository
        private set
    lateinit var history: HistoryDatabase
        private set
    lateinit var api: ApiClient
        private set
    lateinit var chat: ChatRepository
        private set

    fun init(context: Context) {
        if (::providers.isInitialized) return
        val app = context.applicationContext
        logs = LogRepository(app)
        providers = ProviderRepository(app)
        history = HistoryDatabase.get(app)
        api = ApiClient(logs)
        chat = ChatRepository(app, providers, api)
    }
}
