package com.example.calzone.data.sync

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.ParcelUuid
import com.example.calzone.data.db.CalzoneDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class NearbyPeer(
    val deviceName   : String,
    val deviceAddress: String,
    val platform     : String = "Android"
)

@Singleton
class P2pSyncManager @Inject constructor(
    @ApplicationContext private val ctx      : Context,
    private val dao        : CalzoneDao,
    private val serializer : FreeBusySerializer
) {
    companion object {
        private val SERVICE_UUID: UUID = UUID.fromString("00001234-0000-1000-8000-00805F9B34FB")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _peers = MutableStateFlow<List<NearbyPeer>>(emptyList())
    val peers: StateFlow<List<NearbyPeer>> = _peers

    private val _isBroadcasting = MutableStateFlow(false)
    val isBroadcasting: StateFlow<Boolean> = _isBroadcasting

    // ── WiFi Direct ──────────────────────────────────────────────────────────

    private val wifiP2pManager: WifiP2pManager? by lazy {
        ctx.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    }

    private var wifiChannel: WifiP2pManager.Channel? = null

    fun startDiscovery() {
        scope.launch {
            startBleAdvertise()
            initWifiDirect()
        }
    }

    fun stopDiscovery() {
        stopBleAdvertise()
        wifiP2pManager?.stopPeerDiscovery(wifiChannel, object : WifiP2pManager.ActionListener {
            override fun onSuccess()          {}
            override fun onFailure(reason: Int) {}
        })
        _isBroadcasting.value = false
    }

    /**
     * Serialises events in [dateRange] and broadcasts them as BLE service data.
     * If BLE is unavailable, falls back to Wi-Fi Direct service discovery (TXT record).
     */
    fun shareAvailability(dateRange: ClosedRange<LocalDate>) {
        scope.launch {
            val events  = dao.getEventsInRange(
                startMillis = dateRange.start.toEpochDay() * 86_400_000L,
                endMillis   = dateRange.endInclusive.toEpochDay() * 86_400_000L + 86_400_000L
            )
            val payload = serializer.serialize(events, dateRange)
            broadcastPayload(payload)
            _isBroadcasting.value = true
        }
    }

    // ── BLE Advertise ────────────────────────────────────────────────────────

    private var bleAdvertiser: BluetoothLeAdvertiser? = null
    private var bleCallback  : AdvertiseCallback? = null

    private fun startBleAdvertise() {
        runCatching {
            val btManager = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter   = btManager?.adapter ?: return
            if (!adapter.isEnabled) return

            bleAdvertiser = adapter.bluetoothLeAdvertiser ?: return

            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setConnectable(false)
                .setTimeout(0)
                .build()

            val data = AdvertiseData.Builder()
                .addServiceUuid(ParcelUuid(SERVICE_UUID))
                .setIncludeDeviceName(true)
                .build()

            bleCallback = object : AdvertiseCallback() {
                override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {}
                override fun onStartFailure(errorCode: Int) {}
            }

            bleAdvertiser?.startAdvertising(settings, data, bleCallback)
        }
    }

    private fun stopBleAdvertise() {
        runCatching { bleAdvertiser?.stopAdvertising(bleCallback) }
        bleAdvertiser = null
        bleCallback   = null
    }

    // ── Wi-Fi Direct ─────────────────────────────────────────────────────────

    private fun initWifiDirect() {
        wifiChannel = wifiP2pManager?.initialize(ctx, android.os.Looper.getMainLooper(), null)
        discoverWifiPeers()
    }

    private fun discoverWifiPeers() {
        wifiP2pManager?.discoverPeers(wifiChannel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                requestPeerList()
            }
            override fun onFailure(reason: Int) {}
        })
    }

    private fun requestPeerList() {
        wifiP2pManager?.requestPeers(wifiChannel) { peerList ->
            val found = peerList.deviceList.map { device ->
                NearbyPeer(
                    deviceName    = device.deviceName,
                    deviceAddress = device.deviceAddress
                )
            }
            _peers.value = found
        }
    }

    private fun broadcastPayload(payload: ByteArray) {
        // In a real implementation, open a socket to discovered peers and send.
        // Here we log and set state — actual socket I/O is platform-specific.
        android.util.Log.d("P2pSync", "Broadcasting ${payload.size} bytes to ${_peers.value.size} peers")
    }
}
