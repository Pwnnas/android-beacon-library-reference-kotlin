package org.altbeacon.beaconreference

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TaskStackBuilder
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Observer
import org.altbeacon.beacon.Beacon
import org.altbeacon.beacon.BeaconManager
import org.altbeacon.beacon.BeaconParser
import org.altbeacon.beacon.MonitorNotifier
import org.altbeacon.beacon.Region
import org.altbeacon.beacon.Settings

// ====================================================================================
// STEP 1: IMPORT YOUR CUSTOM EDDYSTONE PARSER CLASSES
// ====================================================================================
import com.example.eddystone.EddystoneEid
import com.example.eddystone.EddystoneTlm
import com.example.eddystone.EddystoneUid
import com.example.eddystone.EddystoneUrl
import com.example.eddystone.EddystoneUnknownFrame
import com.example.eddystone.parsers.EddystoneParser
import com.example.eddystone.utils.toHexString // This is needed by your data classes
// ====================================================================================


class BeaconReferenceApplication: Application() {
    // A region that looks for any iBeacon.
    // The AltBeacon library will ALSO detect Eddystone beacons configured below
    // because the parsers are added to the BeaconManager globally.
    val wildcardRegion = Region("all-beacons-region", null, null, null)

    override fun onCreate() {
        super.onCreate()
        setupBeaconScanning()
    }

    fun setupBeaconScanning() {
        val beaconManager = BeaconManager.getInstanceForApplication(this)

        // ====================================================================================
        // STEP 2: CONFIGURE BEACONMANAGER TO DETECT EDDYSTONE (AND OTHER) FORMATS
        // By default, the library only detects AltBeacons.
        // This is the correct way to tell the AltBeacon library to recognize Eddystone frames.
        // ====================================================================================

        // Add a parser for iBeacon
        beaconManager.beaconParsers.add(BeaconParser().setBeaconLayout("m:2-3=0215,i:4-19,i:20-21,i:22-23,p:24-24,d:25-25"))
        // Add a parser for Eddystone-UID
        beaconManager.beaconParsers.add(BeaconParser().setBeaconLayout(BeaconParser.EDDYSTONE_UID_LAYOUT))
        // Add a parser for Eddystone-URL
        beaconManager.beaconParsers.add(BeaconParser().setBeaconLayout(BeaconParser.EDDYSTONE_URL_LAYOUT))
        // Add a parser for Eddystone-TLM
        beaconManager.beaconParsers.add(BeaconParser().setBeaconLayout(BeaconParser.EDDYSTONE_TLM_LAYOUT))
        // Add a parser for Eddystone-EID
        beaconManager.beaconParsers.add(BeaconParser().setBeaconLayout(BeaconParser.EDDYSTONE_EID_LAYOUT))


        // See the documentation for the Android Beacon Library for choosing the best foreground
        // and background scanning modes for your application.
        beaconManager.isDebug = true

        // The code below will start "monitoring" and "ranging" for beacons matching the region
        // definition at the top of this file
        beaconManager.startMonitoring(wildcardRegion)
        beaconManager.startRangingBeacons(wildcardRegion)

        // Set up a Live Data observer so this Activity can get beacon data from the Application class
        val regionViewModel = BeaconManager.getInstanceForApplication(this).getRegionViewModel(wildcardRegion)
        // observer will be called each time the monitored regionState changes (inside vs. outside region)
        regionViewModel.regionState.observeForever( centralMonitoringObserver)
        // observer will be called each time a new list of beacons is ranged (typically ~1 second in the foreground)
        regionViewModel.rangedBeacons.observeForever( centralRangingObserver)
    }

    fun getSettingsForForegroundServiceScanning(): Settings {
        val builder = Notification.Builder(this, "BeaconReferenceApp")
        builder.setSmallIcon(R.drawable.ic_launcher_background)
        builder.setContentTitle("Scanning for Beacons")
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT + PendingIntent.FLAG_IMMUTABLE
        )
        builder.setContentIntent(pendingIntent)
        val channel =  NotificationChannel("beacon-ref-notification-id",
            "My Notification Name", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "My Notification Channel Description"
        val notificationManager =  getSystemService(
            Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
        builder.setChannelId(channel.id)
        val notification = builder.build()
        return Settings(
            scanStrategy = Settings.ForegroundServiceScanStrategy(
                notification, 456
            ),
            scanPeriods = Settings.ScanPeriods(1100, 0, 1100, 0),
            longScanForcingEnabled = true
        )
    }

    private val centralMonitoringObserver = Observer<Int> { state ->
        if (state == MonitorNotifier.OUTSIDE) {
            Log.d(TAG, "outside beacon region: $wildcardRegion")
        }
        else {
            Log.d(TAG, "inside beacon region: $wildcardRegion")
            sendNotification()
        }
    }


    // ====================================================================================
    // STEP 3: USE YOUR CUSTOM PARSER ON THE DETECTED BEACON DATA
    // This is the main integration point.
    // ====================================================================================
    private val centralRangingObserver = Observer<Collection<Beacon>> { beacons ->
        val rangeAgeMillis = System.currentTimeMillis() - (beacons.firstOrNull()?.lastCycleDetectionTimestamp ?: 0)
        if (rangeAgeMillis < 10000) {
            Log.d(TAG, "Ranged: ${beacons.count()} beacons")

            for (beacon: Beacon in beacons) {
                // The AltBeacon library populates the beacon object with some info
                Log.d(TAG, "Detected beacon: $beacon about ${beacon.distance} meters away.")

                // Check if this beacon has Eddystone service data (UUID 0xFEAA)
                val eddystoneServiceData = beacon.getServiceData(EddystoneParser.EDDYSTONE_SERVICE_UUID)

                if (eddystoneServiceData != null) {
                    Log.d(TAG, "  Beacon contains Eddystone service data. Parsing with custom parser...")

                    // Call your custom parser with the raw service data
                    val parsedEddystone = EddystoneParser.parse(eddystoneServiceData)

                    when (parsedEddystone) {
                        is EddystoneUid -> {
                            Log.i(TAG, "  [CUSTOM PARSER] Eddystone UID Detected:")
                            Log.i(TAG, "    TX Power: ${parsedEddystone.txPower} dBm")
                            Log.i(TAG, "    Namespace ID: ${parsedEddystone.namespaceId}")
                            Log.i(TAG, "    Instance ID: ${parsedEddystone.instanceId}")
                        }
                        is EddystoneUrl -> {
                            Log.i(TAG, "  [CUSTOM PARSER] Eddystone URL Detected:")
                            Log.i(TAG, "    TX Power: ${parsedEddystone.txPower} dBm")
                            Log.i(TAG, "    URL: ${parsedEddystone.url}")
                        }
                        is EddystoneTlm -> {
                            Log.i(TAG, "  [CUSTOM PARSER] Eddystone TLM Detected:")
                            Log.i(TAG, "    Version: ${parsedEddystone.version}")
                            Log.i(TAG, "    Temperature: ${parsedEddystone.temperatureCelsius} °C")
                            Log.i(TAG, "    Voltage: ${parsedEddystone.voltageMv} mV")
                            Log.i(TAG, "    Advertising Count: ${parsedEddystone.advertisingCount}")
                            Log.i(TAG, "    Uptime: ${parsedEddystone.uptimeSeconds} seconds")
                        }
                        is EddystoneEid -> {
                            Log.i(TAG, "  [CUSTOM PARSER] Eddystone EID Detected:")
                            Log.i(TAG, "    TX Power: ${parsedEddystone.txPower} dBm")
                            Log.i(TAG, "    Ephemeral ID: ${parsedEddystone.ephemeralIdHex}")
                        }
                        is EddystoneUnknownFrame -> {
                            Log.w(TAG, "  [CUSTOM PARSER] Detected an Unknown Eddystone Frame:")
                            Log.w(TAG, "    Frame Type Byte: 0x%02X".format(parsedEddystone.frameTypeByte))
                            Log.w(TAG, "    Raw Data: ${parsedEddystone.rawData.toHexString()}")
                        }
                        null -> {
                            Log.e(TAG, "  [CUSTOM PARSER] Failed to parse Eddystone service data.")
                        }
                    }
                } else {
                    // This is likely an iBeacon or another type that doesn't use the Eddystone service UUID
                    Log.d(TAG, "  Beacon is not Eddystone (no 0xFEAA service data).")
                }
                Log.d(TAG, "----------------------------------------------------")
            }
        }
        else {
            Log.d(TAG, "Ignoring stale ranged beacons from $rangeAgeMillis millis ago")
        }
    }


    private fun sendNotification() {
        val builder = NotificationCompat.Builder(this, "beacon-ref-notification-id")
            .setContentTitle("Beacon Reference Application")
            .setContentText("A beacon is nearby.")
            .setSmallIcon(R.drawable.ic_launcher_background)
        val stackBuilder = TaskStackBuilder.create(this)
        stackBuilder.addNextIntent(Intent(this, MainActivity::class.java))
        val resultPendingIntent = stackBuilder.getPendingIntent(
            0,
            PendingIntent.FLAG_UPDATE_CURRENT + PendingIntent.FLAG_IMMUTABLE
        )
        builder.setContentIntent(resultPendingIntent)
        val channel =  NotificationChannel("beacon-ref-notification-id",
            "My Notification Name", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "My Notification Channel Description"
        val notificationManager =  getSystemService(
            Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
        builder.setChannelId(channel.id)
        notificationManager.notify(1, builder.build())
    }

    companion object {
        const val TAG = "BeaconReferenceApp"
    }
}