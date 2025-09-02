package com.example.voicetovoice;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int SPEECH_REQUEST_CODE = 1;
    private static final int REQ_RECORD_AUDIO = 101;

    // UI
    private Spinner spinnerSource, spinnerTarget;
    private Button btnRecord, btnTranslate, btnPlay, btnSave;
    private TextView tvOriginal, tvTranslated, tvStatus;
    private ProgressBar progressBar;

    // Data
    private String spokenText = "";
    private String translatedText = "";
    private String sourceLangCode = "en";
    private String targetLangCode = "en";

    // TTS
    private TextToSpeech tts;

    // Firebase
    private DatabaseReference dbRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // ensure layout IDs match (spinner_src, spinner_tgt etc.)

        // --- find views (IDs from your layout)
        spinnerSource = findViewById(R.id.spinner_src);
        spinnerTarget = findViewById(R.id.spinner_tgt);
        btnRecord = findViewById(R.id.btn_record);
        btnTranslate = findViewById(R.id.btn_save); // keep as translate/save
        btnPlay = findViewById(R.id.btn_play);
        // optional save button if different:
        // btnSave = findViewById(R.id.btn_save_audio);
        tvOriginal = findViewById(R.id.tv_original);
        tvTranslated = findViewById(R.id.tv_translated);
        tvStatus = findViewById(R.id.tv_status);
        progressBar = findViewById(R.id.progress_upload);

        // disable translate/play until there is a translation
        btnPlay.setEnabled(false);
        btnTranslate.setEnabled(true); // translate button is allowed after speech

        // --- Firebase
        dbRef = FirebaseDatabase.getInstance().getReference("translations");

        // --- TTS init
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.ENGLISH);
            }
        });

        // --- Spinner setup
        final String[] languages = {"English", "Hindi", "Spanish", "French", "German"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, languages);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        spinnerSource.setAdapter(adapter);
        spinnerTarget.setAdapter(adapter);

        // default selections
        spinnerSource.setSelection(0); // English
        spinnerTarget.setSelection(1); // Hindi, change if you want

        // map selection -> code
        spinnerSource.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                sourceLangCode = getCodeForLanguage(parent.getItemAtPosition(position).toString());
                Log.d(TAG, "Source language chosen: " + sourceLangCode);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { sourceLangCode = "en"; }
        });
        spinnerTarget.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                targetLangCode = getCodeForLanguage(parent.getItemAtPosition(position).toString());
                Log.d(TAG, "Target language chosen: " + targetLangCode);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { targetLangCode = "en"; }
        });

        // --- Buttons
        btnRecord.setOnClickListener(v -> {
            // request mic permission if not granted
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
            } else {
                startSpeechRecognition();
            }
        });

        btnTranslate.setOnClickListener(v -> {
            if (spokenText == null || spokenText.trim().isEmpty()) {
                Toast.makeText(this, "Please speak something first", Toast.LENGTH_SHORT).show();
                return;
            }
            // ensure we use latest source/target codes
            tvStatus.setText("");
            translateWithFallback(spokenText, sourceLangCode, targetLangCode);
        });

        btnPlay.setOnClickListener(v -> {
            if (translatedText == null || translatedText.trim().isEmpty()) {
                Toast.makeText(this, "No translation available to play", Toast.LENGTH_SHORT).show();
                return;
            }
            // try to set TTS locale to the target language
            try {
                Locale locale = new Locale(targetLangCode);
                int res = tts.setLanguage(locale);
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.ENGLISH);
                }
            } catch (Exception e) {
                Log.w(TAG, "TTS locale fail: " + e.getMessage());
            }
            tts.speak(translatedText, TextToSpeech.QUEUE_FLUSH, null, "TTSID");
        });
    }

    // map readable name to language code
    private String getCodeForLanguage(String name) {
        if (name == null) return "en";
        switch (name.toLowerCase()) {
            case "hindi": return "hi";
            case "spanish": return "es";
            case "french": return "fr";
            case "german": return "de";
            default: return "en";
        }
    }

    // --- Speech recognition (simple Intent)
    private void startSpeechRecognition() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        // use source language for recognition
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, new Locale(sourceLangCode));
        try {
            startActivityForResult(intent, SPEECH_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(this, "Speech recognition not supported on this device", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "startSpeechRecognition error: " + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> res = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (res != null && !res.isEmpty()) {
                spokenText = res.get(0);
                tvOriginal.setText("You said: " + spokenText);
                // enable translate button
                btnTranslate.setEnabled(true);
            }
        }
    }

    // main translation attempt: first LibreTranslate, then MyMemory fallback
    private void translateWithFallback(String inputText, String srcCode, String tgtCode) {
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText("Translating (LibreTranslate) ...");
        translatedText = "";

        new Thread(() -> {
            try {
                boolean success = tryLibreTranslate(inputText, srcCode, tgtCode);
                if (!success) {
                    Log.w(TAG, "LibreTranslate failed, trying fallback MyMemory");
                    runOnUiThread(() -> tvStatus.setText("LibreTranslate failed, trying fallback..."));
                    success = tryMyMemory(inputText, srcCode, tgtCode);
                }

                final boolean finalSuccess = success;
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    if (finalSuccess) {
                        tvStatus.setText("Done ✅");
                        tvTranslated.setText(translatedText);
                        btnPlay.setEnabled(true);

                        // save to Firebase
                        Map<String, String> doc = new HashMap<>();
                        doc.put("original", spokenText);
                        doc.put("translated", translatedText);
                        doc.put("src", srcCode);
                        doc.put("tgt", tgtCode);
                        dbRef.push().setValue(doc);
                        Toast.makeText(MainActivity.this, "Saved to history", Toast.LENGTH_SHORT).show();
                    } else {
                        tvStatus.setText("Translation failed ❌");
                        tvTranslated.setText("");
                        btnPlay.setEnabled(false);
                        Toast.makeText(MainActivity.this, "Translation failed", Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "translateWithFallback exception: " + e.getMessage(), e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("Translation failed ❌");
                    Toast.makeText(MainActivity.this, "Translation failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    // Updated LibreTranslate attempt
    private boolean tryLibreTranslate(String inputText, String src, String tgt) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://libretranslate.de/translate");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android app)");
            conn.setDoOutput(true);

            String data = "q=" + URLEncoder.encode(inputText, "UTF-8")
                    + "&source=" + URLEncoder.encode(src, "UTF-8")
                    + "&target=" + URLEncoder.encode(tgt, "UTF-8")
                    + "&format=text";

            try (OutputStreamWriter writer = new OutputStreamWriter(conn.getOutputStream())) {
                writer.write(data);
                writer.flush();
            }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader in = new BufferedReader(new InputStreamReader(is));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) sb.append(line);
            in.close();

            String response = sb.toString();
            Log.d(TAG, "LibreTranslate HTTP " + code + " response: " + response);

            // check if response starts with '{' => JSON, otherwise it's likely HTML
            if (response.trim().startsWith("{")) {
                JSONObject json = new JSONObject(response);
                if (json.has("translatedText")) {
                    translatedText = json.getString("translatedText");
                    return true;
                } else {
                    Log.w(TAG, "LibreTranslate returned JSON without translatedText field");
                }
            } else {
                Log.w(TAG, "LibreTranslate returned non-JSON (likely HTML), skipping");
            }

            return false;
        } catch (Exception e) {
            Log.e(TAG, "LibreTranslate exception: " + e.getMessage(), e);
            return false;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }


    // Fallback: MyMemory GET API (public, free, limited)
    private boolean tryMyMemory(String inputText, String src, String tgt) {
        HttpURLConnection conn = null;
        try {
            String q = URLEncoder.encode(inputText, "UTF-8");
            String langpair = URLEncoder.encode(src + "|" + tgt, "UTF-8");
            String urlStr = "https://api.mymemory.translated.net/get?q=" + q + "&langpair=" + langpair;
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android app)");

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader in = new BufferedReader(new InputStreamReader(is));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) sb.append(line);
            in.close();

            String response = sb.toString();
            Log.d(TAG, "MyMemory HTTP " + code + " response: " + response);

            if (code >= 200 && code < 300) {
                JSONObject json = new JSONObject(response);
                if (json.has("responseData")) {
                    JSONObject respData = json.getJSONObject("responseData");
                    if (respData.has("translatedText")) {
                        translatedText = respData.getString("translatedText");
                        return true;
                    }
                }
            }
            return false;
        } catch (Exception e) {
            Log.e(TAG, "MyMemory exception: " + e.getMessage(), e);
            return false;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // handle mic permission result
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startSpeechRecognition();
            } else {
                Toast.makeText(this, "Microphone permission required", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
