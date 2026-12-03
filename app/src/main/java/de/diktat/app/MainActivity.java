package de.diktat.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Diktat: Sprechen -> Text -> Kopieren/Teilen in die Notizen-App.
 * Zusätzlich kann der Text vorgelesen werden (Text -> Sprache).
 */
public class MainActivity extends Activity {

    private static final int REQ_AUDIO = 1;
    private static final int REQ_SPEECH_DIALOG = 2;
    private static final String PREFS = "diktat";
    private static final String KEY_TEXT = "text";
    private static final String KEY_LANG = "lang";

    private static final String[] LANG_TAGS = {"de-DE", "en-US"};
    private static final String[] LANG_NAMES = {"Deutsch", "English"};

    private EditText textField;
    private TextView statusView;
    private Button micButton;
    private Button langButton;

    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean listening = false;
    private int langIndex = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable restartRunnable = this::startRecognizerOnce;

    // ------------------------------------------------------------------ Lebenszyklus

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        textField = findViewById(R.id.text);
        statusView = findViewById(R.id.status);
        micButton = findViewById(R.id.mic);
        langButton = findViewById(R.id.lang);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        textField.setText(prefs.getString(KEY_TEXT, ""));
        textField.setSelection(textField.length());
        langIndex = prefs.getInt(KEY_LANG, 0);
        if (langIndex < 0 || langIndex >= LANG_TAGS.length) langIndex = 0;
        updateLangButton();

        micButton.setOnClickListener(v -> toggleListening());
        findViewById(R.id.copy).setOnClickListener(v -> copyText());
        findViewById(R.id.share).setOnClickListener(v -> shareText());
        findViewById(R.id.speak).setOnClickListener(v -> readAloud());
        findViewById(R.id.clear).setOnClickListener(v -> confirmClear());
        langButton.setOnClickListener(v -> {
            langIndex = (langIndex + 1) % LANG_TAGS.length;
            updateLangButton();
            if (listening) { // mit neuer Sprache weitermachen
                stopListening();
                startListening();
            }
        });

        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new Listener());
        }

        tts = new TextToSpeech(this, status -> ttsReady = (status == TextToSpeech.SUCCESS));

        setStatus("Bereit.");
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (listening) stopListening();
        if (tts != null) tts.stop();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_TEXT, textField.getText().toString())
                .putInt(KEY_LANG, langIndex)
                .apply();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (recognizer != null) recognizer.destroy();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ Sprache -> Text

    private void toggleListening() {
        if (listening) {
            stopListening();
        } else {
            startListening();
        }
    }

    private void startListening() {
        if (recognizer == null) {
            // Kein Erkennungsdienst direkt nutzbar -> Google-Dialog als Ausweichlösung
            openSpeechDialog();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
            return;
        }
        listening = true;
        micButton.setText(R.string.mic_stop);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        startRecognizerOnce();
    }

    private void stopListening() {
        listening = false;
        handler.removeCallbacks(restartRunnable);
        if (recognizer != null) recognizer.stopListening();
        micButton.setText(R.string.mic_start);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setStatus("Gestoppt.");
    }

    private void startRecognizerOnce() {
        if (!listening || recognizer == null) return;
        recognizer.startListening(buildRecognizerIntent());
    }

    private Intent buildRecognizerIntent() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANG_TAGS[langIndex]);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
        return i;
    }

    /** Fallback: das systemeigene Spracheingabe-Fenster öffnen. */
    private void openSpeechDialog() {
        Intent i = buildRecognizerIntent();
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Sprich jetzt …");
        try {
            startActivityForResult(i, REQ_SPEECH_DIALOG);
        } catch (ActivityNotFoundException e) {
            setStatus("Auf diesem Handy ist keine Spracherkennung installiert. "
                    + "Bitte die Google-App aus dem Play Store installieren/aktualisieren.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH_DIALOG && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) appendText(results.get(0));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                setStatus("Ohne Mikrofon-Berechtigung kann ich nicht zuhören. "
                        + "Du kannst sie in den Einstellungen → Apps → Diktat erlauben.");
            }
        }
    }

    private class Listener implements RecognitionListener {
        @Override public void onReadyForSpeech(Bundle params) { setStatus("🎙️ Höre zu …"); }
        @Override public void onBeginningOfSpeech() { }
        @Override public void onRmsChanged(float rmsdB) { }
        @Override public void onBufferReceived(byte[] buffer) { }
        @Override public void onEndOfSpeech() { }
        @Override public void onEvent(int eventType, Bundle params) { }

        @Override
        public void onPartialResults(Bundle partialResults) {
            ArrayList<String> r = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (r != null && !r.isEmpty() && !r.get(0).isEmpty()) setStatus("🎙️ " + r.get(0));
        }

        @Override
        public void onResults(Bundle results) {
            ArrayList<String> r = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (r != null && !r.isEmpty()) appendText(r.get(0));
            // Weiter zuhören, bis Stopp gedrückt wird
            if (listening) handler.postDelayed(restartRunnable, 200);
        }

        @Override
        public void onError(int error) {
            if (!listening) return;
            switch (error) {
                case SpeechRecognizer.ERROR_NO_MATCH:
                case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                    // Nur Stille – einfach weiter zuhören
                    handler.postDelayed(restartRunnable, 200);
                    break;
                case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                case SpeechRecognizer.ERROR_CLIENT:
                    recognizer.cancel();
                    handler.postDelayed(restartRunnable, 600);
                    break;
                case SpeechRecognizer.ERROR_NETWORK:
                case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                    stopListening();
                    setStatus("Keine Internetverbindung. Prüfe WLAN/Mobile Daten "
                            + "oder lade in den Google-Einstellungen die Offline-Sprache herunter.");
                    break;
                case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                    stopListening();
                    setStatus("Mikrofon-Berechtigung fehlt.");
                    break;
                default:
                    stopListening();
                    setStatus("Spracherkennung meldet Fehler " + error + ". Einfach nochmal versuchen.");
            }
        }
    }

    private void appendText(String s) {
        if (s == null) return;
        s = s.trim();
        if (s.isEmpty()) return;
        Editable e = textField.getText();
        int len = e.length();
        if (len == 0 || e.charAt(len - 1) == '\n' || endsWithSentence(e)) {
            s = Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }
        if (len > 0 && !Character.isWhitespace(e.charAt(len - 1))) e.append(' ');
        e.append(s);
        textField.setSelection(e.length());
    }

    private static boolean endsWithSentence(CharSequence c) {
        for (int i = c.length() - 1; i >= 0; i--) {
            char ch = c.charAt(i);
            if (Character.isWhitespace(ch)) continue;
            return ch == '.' || ch == '!' || ch == '?';
        }
        return true;
    }

    // ------------------------------------------------------------------ Kopieren / Teilen / Löschen

    private String currentText() {
        return textField.getText().toString().trim();
    }

    private void copyText() {
        String t = currentText();
        if (t.isEmpty()) { toast("Noch kein Text da."); return; }
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("Diktat", t));
        toast("Kopiert – jetzt in den Notizen einfügen.");
    }

    private void shareText() {
        String t = currentText();
        if (t.isEmpty()) { toast("Noch kein Text da."); return; }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, t);
        startActivity(Intent.createChooser(send, "An Notizen-App senden"));
    }

    private void confirmClear() {
        if (currentText().isEmpty()) return;
        new AlertDialog.Builder(this)
                .setMessage("Den ganzen Text löschen?")
                .setPositiveButton("Löschen", (d, w) -> {
                    textField.setText("");
                    setStatus("Bereit.");
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    // ------------------------------------------------------------------ Text -> Sprache

    private void readAloud() {
        String t = currentText();
        if (t.isEmpty()) { toast("Noch kein Text da."); return; }
        if (!ttsReady) { toast("Die Vorlese-Stimme ist noch nicht bereit."); return; }
        if (tts.isSpeaking()) { tts.stop(); return; }
        int res = tts.setLanguage(Locale.forLanguageTag(LANG_TAGS[langIndex]));
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            toast("Diese Sprache ist für die Vorlese-Stimme nicht installiert.");
            return;
        }
        tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "diktat");
    }

    // ------------------------------------------------------------------ Hilfsfunktionen

    private void updateLangButton() {
        langButton.setText("Sprache: " + LANG_NAMES[langIndex]);
    }

    private void setStatus(String s) {
        statusView.setText(s);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
