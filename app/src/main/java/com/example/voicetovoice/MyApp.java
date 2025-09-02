package com.example.voicetovoice;

import android.app.Application;

import com.cloudinary.android.MediaManager;

import java.util.HashMap;
import java.util.Map;

public class MyApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "db55cpidm");
        config.put("api_key", "YOUR_API_KEY_IF_YOU_WANT"); // optional
        MediaManager.init(this, config);

    }
}
