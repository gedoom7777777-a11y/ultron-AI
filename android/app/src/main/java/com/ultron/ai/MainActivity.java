package com.ultron.ai;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private EditText prompt, apiKey;
    private TextView output, status;
    private TextToSpeech tts;
    private SpeechRecognizer recognizer;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ultron_private", MODE_PRIVATE);
        tts = new TextToSpeech(this, result -> { if (result == TextToSpeech.SUCCESS) tts.setLanguage(Locale.US); });
        buildUi();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 42);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 28);
        root.setBackgroundColor(Color.rgb(12, 17, 30));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("ULTRON AI");
        title.setTextColor(Color.rgb(0, 220, 255));
        title.setTextSize(30);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        status = new TextView(this);
        status.setText("Your personal AI assistant");
        status.setTextColor(Color.LTGRAY);
        status.setPadding(0, 8, 0, 20);
        root.addView(status);

        apiKey = new EditText(this);
        apiKey.setSingleLine(true);
        apiKey.setHint("Gemini API key (saved privately on this device)");
        apiKey.setTextColor(Color.WHITE);
        apiKey.setHintTextColor(Color.GRAY);
        apiKey.setText(prefs.getString("api_key", ""));
        root.addView(apiKey);

        Button save = button("Save API key");
        root.addView(save);
        save.setOnClickListener(v -> {
            prefs.edit().putString("api_key", apiKey.getText().toString().trim()).apply();
            status.setText("API key saved on this device.");
        });

        prompt = new EditText(this);
        prompt.setTextColor(Color.WHITE);
        prompt.setHintTextColor(Color.GRAY);
        prompt.setHint("Ask Ultron anything...");
        prompt.setMinLines(2);
        root.addView(prompt);

        Button ask = button("ASK ULTRON");
        root.addView(ask);
        ask.setOnClickListener(v -> askUltron());

        Button mic = button("🎙 SPEAK");
        root.addView(mic);
        mic.setOnClickListener(v -> startListening());

        output = new TextView(this);
        output.setTextColor(Color.WHITE);
        output.setTextSize(17);
        output.setPadding(0, 24, 0, 24);
        output.setText("ULTRON is ready. Enter a Gemini API key, then type or speak a question.");
        root.addView(output);
        setContentView(scroll);
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        return b;
    }

    private void startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.setText("Speech recognition is unavailable on this device.");
            return;
        }
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle p) { status.setText("Listening..."); }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float r) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() { status.setText("Processing speech..."); }
            public void onError(int e) { status.setText("Speech recognition error: " + e); }
            public void onResults(Bundle b) {
                ArrayList<String> results = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (results != null && !results.isEmpty()) { prompt.setText(results.get(0)); askUltron(); }
            }
            public void onPartialResults(Bundle b) {}
            public void onEvent(int t, Bundle p) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        recognizer.startListening(intent);
    }

    private void askUltron() {
        final String question = prompt.getText().toString().trim();
        final String key = prefs.getString("api_key", apiKey.getText().toString().trim());
        if (question.isEmpty()) { status.setText("Type or speak a question first."); return; }
        if (key.isEmpty()) { status.setText("Add and save your Gemini API key first."); return; }
        status.setText("ULTRON is thinking...");
        executor.execute(() -> {
            String answer = callGemini(key, question);
            runOnUiThread(() -> {
                output.setText(answer);
                status.setText("Ready");
                if (tts != null) tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "ultron_reply");
            });
        });
    }

    private String callGemini(String key, String question) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + key);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(30000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            JSONObject part = new JSONObject().put("text", "You are ULTRON, a helpful concise personal AI assistant. User: " + question);
            JSONObject body = new JSONObject().put("contents", new JSONArray().put(new JSONObject().put("parts", new JSONArray().put(part))));
            try (OutputStream os = conn.getOutputStream()) { os.write(body.toString().getBytes("UTF-8")); }
            InputStream stream = conn.getResponseCode() < 400 ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
            StringBuilder raw = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) raw.append(line);
            JSONObject result = new JSONObject(raw.toString());
            if (conn.getResponseCode() >= 400) return "Gemini error: " + result.toString();
            return result.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                .getJSONArray("parts").getJSONObject(0).getString("text");
        } catch (Exception e) {
            return "I could not reach Gemini: " + e.getMessage();
        } finally { if (conn != null) conn.disconnect(); }
    }

    @Override protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        executor.shutdown();
        super.onDestroy();
    }
}
