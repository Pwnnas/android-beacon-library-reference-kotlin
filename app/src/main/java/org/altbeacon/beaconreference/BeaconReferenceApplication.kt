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


    private val centralRangingObserver = Observer<Collection<Beacon>> { beacons ->
        val rangeAgeMillis = System.currentTimeMillis() - (beacons.firstOrNull()?.lastCycleDetectionTimestamp ?: 0)
        if (rangeAgeMillis < 10000) {
            Log.d(TAG, "Ranged: ${beacons.count()} beacons")
            for (beacon: Beacon in beacons) {
                if (beacon.serviceUuid == 0xfeaa) {
                    // This is an Eddystone beacon
                    when (beacon.beaconTypeCode) {
                        BeaconParser.EDDYSTONE_UID_FRAME_TYPE -> {
                            // This is an Eddystone-UID frame
                            Log.i(TAG, "Eddystone-UID detected:")
                            Log.i(TAG, "  Namespace ID: ${beacon.id2}")
                            Log.i(TAG, "  Instance ID: ${beacon.id3}")
                            Log.i(TAG, "  TX Power: ${beacon.txPower} dBm")
                            Log.d(TAG, "Full beacon data: $beacon")
                        }
                        BeaconParser.EDDYSTONE_URL_FRAME_TYPE -> {
                            // This is an Eddystone-URL frame
                            val url = BeaconParser.decodeUrl(beacon.id1.toByteArray())
                            Log.i(TAG, "Eddystone-URL detected:")
                            Log.i(TAG, "  URL: $url")
                            Log.i(TAG, "  TX Power: ${beacon.txPower} dBm")
                            Log.d(TAG, "Full beacon data: $beacon")
                        }
                        BeaconParser.EDDYSTONE_TLM_FRAME_TYPE -> {
                            // This is an Eddystone-TLM frame
                            Log.i(TAG, "Eddystone-TLM detected:")
                            if (beacon.extraDataFields.size >= 5) {
                                val version = beacon.extraDataFields[0]
                                val voltage = beacon.extraDataFields[1]
                                val temp = beacon.extraDataFields[2]
                                val advCount = beacon.extraDataFields[3]
                                val uptime = beacon.extraDataFields[4]
                                val tempCelsius = if (temp > 32767) temp - 65536 else temp
                                Log.i(TAG, "  Version: $version")
                                Log.i(TAG, "  Voltage: $voltage mV")
                                Log.i(TAG, "  Temperature: ${tempCelsius / 256.0f} C")
                                Log.i(TAG, "  Advertising PDU count: $advCount")
                                Log.i(TAG, "  Uptime: $uptime tenths of a second")
                            } else {
                                Log.w(TAG, "  Invalid TLM frame. Data: ${beacon.extraDataFields}")
                            }
                            Log.d(TAG, "Full beacon data: $beacon")
                        }
                        BeaconParser.EDDYSTONE_EID_FRAME_TYPE -> {
                            // This is an Eddystone-EID frame
                            Log.i(TAG, "Eddystone-EID detected:")
                            Log.i(TAG, "  Ephemeral ID: ${beacon.id1}")
                            Log.i(TAG, "  TX Power: ${beacon.txPower} dBm")
                            Log.d(TAG, "Full beacon data: $beacon")
                        }
                        else -> {
                             Log.d(TAG, "Unknown eddystone frame type: ${beacon.beaconTypeCode}")
                             Log.d(TAG, "Full beacon data: $beacon")
                        }
                    }
                } else {
                    Log.i(TAG, "Detected a non-Eddystone beacon: id1: ${beacon.id1} id2: ${beacon.id2} id3: ${beacon.id3}")
                    Log.d(TAG, "Full beacon data: $beacon")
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