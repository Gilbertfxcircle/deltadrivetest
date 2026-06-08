package com.deltaplax.nettools.di

import android.content.Context
import com.deltaplax.nettools.core.network.LanScanner
import com.deltaplax.nettools.core.network.NetworkInfoProvider
import com.deltaplax.nettools.core.network.WifiScanner
import com.deltaplax.nettools.core.report.ReportExporter
import com.deltaplax.nettools.data.db.AppDatabase
import com.deltaplax.nettools.data.remote.NetworkModule
import com.deltaplax.nettools.data.remote.api.DohApi
import com.deltaplax.nettools.data.remote.api.IpInfoApi
import com.deltaplax.nettools.data.repository.DnsRepository
import com.deltaplax.nettools.data.repository.HistoryRepository
import com.deltaplax.nettools.data.repository.HostRepository
import com.deltaplax.nettools.data.repository.IpInfoRepository
import com.deltaplax.nettools.data.repository.MonitoringRepository
import com.deltaplax.nettools.data.repository.SettingsRepository

/**
 * Minimal hand-rolled dependency graph.
 *
 * The app is intentionally light on frameworks, so instead of Hilt we expose a
 * single, lazily-initialised object graph. [init] must be called once from
 * [com.deltaplax.nettools.DeltaApp.onCreate].
 */
object ServiceLocator {

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }

    val networkInfoProvider: NetworkInfoProvider by lazy { NetworkInfoProvider(appContext) }

    val wifiScanner: WifiScanner by lazy { WifiScanner(appContext) }

    val lanScanner: LanScanner by lazy { LanScanner(networkInfoProvider) }

    val reportExporter: ReportExporter by lazy { ReportExporter(appContext) }

    private val ipInfoApi: IpInfoApi by lazy { NetworkModule.provideIpInfoApi() }

    private val dohApi: DohApi by lazy { NetworkModule.provideDohApi() }

    val dnsRepository: DnsRepository by lazy { DnsRepository(dohApi) }

    val ipInfoRepository: IpInfoRepository by lazy {
        IpInfoRepository(ipInfoApi, networkInfoProvider)
    }

    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.commandHistoryDao())
    }

    val hostRepository: HostRepository by lazy {
        HostRepository(database.savedHostDao())
    }

    val monitoringRepository: MonitoringRepository by lazy {
        MonitoringRepository(database.monitoringDao())
    }
}
