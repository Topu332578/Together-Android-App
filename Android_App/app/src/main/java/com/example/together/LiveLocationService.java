package com.example.together;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.telephony.SmsManager;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LiveLocationService extends Service {

    private static final String CHANNEL_ID = "LiveLocationChannel";
    private static final long INTERVAL_MS = 10 * 60 * 1000; // প্রতি ১০ মিনিট
    private static final int ALARM_REQUEST_CODE = 3001;

    private String userPhone = "";

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Together Live Location Active")
                .setContentText("Auto-updating location every 10 minutes.")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .build();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            } else {
                startForeground(1001, notification);
            }
        } catch (Exception e) {
            e.printStackTrace();
            startForeground(1001, notification);
        }

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userPhone = prefs.getString("logged_phone", "");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        boolean isActive = prefs.getBoolean("is_live_active", false);

        if (isActive) {
            fetchAndSendLocation();
            scheduleNextAlarm();
        }
        return START_STICKY;
    }

    private void scheduleNextAlarm() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, LiveLocationService.class);
        PendingIntent pendingIntent = PendingIntent.getService(
                this,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        long triggerAtMillis = SystemClock.elapsedRealtime() + INTERVAL_MS;
        if (alarmManager != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtMillis, pendingIntent);
                } else {
                    alarmManager.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtMillis, pendingIntent);
                }
            } catch (SecurityException e) {
                alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtMillis, pendingIntent);
            }
        }
    }

    private void cancelAlarm() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, LiveLocationService.class);
        PendingIntent pendingIntent = PendingIntent.getService(
                this,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    private void fetchAndSendLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        Location location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (location == null) {
            location = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }
        if (location == null) {
            location = locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
        }

        if (location != null) {
            double lat = location.getLatitude();
            double lng = location.getLongitude();

            if (isInternetAvailable()) {
                sendLocationToServer(lat, lng, 1);
            } else {
                sendBackupSmsToTrustedContacts(lat, lng);
            }
        }
    }

    private boolean isInternetAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected();
        }
        return false;
    }

    private void sendLocationToServer(double lat, double lng, int isSharing) {
        if (userPhone.isEmpty()) return;

        String url = "http://192.168.43.205/ride_matching/update_live_loc.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> { },
                error -> {
                    if (isSharing == 1) {
                        sendBackupSmsToTrustedContacts(lat, lng);
                    }
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", userPhone);
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lng));
                params.put("is_sharing", String.valueOf(isSharing));
                return params;
            }
        };
        queue.add(request);
    }

    private void sendBackupSmsToTrustedContacts(double lat, double lng) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        String contactsJson = prefs.getString("contacts_list", "[]");

        try {
            JSONArray jsonArray = new JSONArray(contactsJson);
            if (jsonArray.length() == 0) return;

            String mapsLink = "https://www.google.com/maps/search/?api=1&query=" + lat + "," + lng;
            String smsText = "Emergency/Live Location from Together App: " + mapsLink;

            SmsManager smsManager = SmsManager.getDefault();
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject contact = jsonArray.getJSONObject(i);
                String targetNumber = contact.getString("phone");
                if (!targetNumber.isEmpty()) {
                    smsManager.sendTextMessage(targetNumber, null, smsText, null, null);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        if (prefs.getBoolean("is_live_active", false)) {
            Intent restartServiceIntent = new Intent(getApplicationContext(), this.getClass());
            restartServiceIntent.setPackage(getPackageName());
            PendingIntent restartServicePendingIntent = PendingIntent.getService(
                    getApplicationContext(), 1, restartServiceIntent,
                    PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager alarmService = (AlarmManager) getApplicationContext().getSystemService(Context.ALARM_SERVICE);
            if (alarmService != null) {
                alarmService.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 1000, restartServicePendingIntent);
            }
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        cancelAlarm();
        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        boolean isActive = prefs.getBoolean("is_live_active", false);
        // শুধুমাত্র ইউজার নিজে Stop চাপলেই সার্ভারে 0 পাঠাবে
        if (!isActive && isInternetAvailable() && !userPhone.isEmpty()) {
            sendLocationToServer(0, 0, 0);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Together Live Location Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }
}