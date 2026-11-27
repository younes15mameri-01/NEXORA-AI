package com.nexora.ai;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK_MODEL = 41;
    private static final int REQ_AUDIO = 42;
    private LocalAiBridge ai;
    private TextToSpeech tts;
    private LinearLayout messages;
    private EditText input;
    private TextView status;
    private SpeechRecognizer recognizer;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ai = new LocalAiBridge();
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar"));
        });
        buildUi();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density); }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(0xFFF4F7F4);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        return b;
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(18), dp(16), dp(12));
        page.setBackgroundColor(0xFF071B16);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = text("NEXORA AI", 27);
        title.setTextColor(0xFFE5C879);
        page.addView(title, new LinearLayout.LayoutParams(-1, dp(54)));
        status = text("مساعدك الذكي المحلي • اختر نموذجاً للبدء", 13);
        page.addView(status, new LinearLayout.LayoutParams(-1, dp(42)));

        Button model = button("اختيار نموذج الذكاء الاصطناعي (.litertlm)");
        page.addView(model, new LinearLayout.LayoutParams(-1, dp(52)));
        model.setOnClickListener(v -> chooseModel());

        ScrollView scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(0, dp(10), 0, dp(10));
        scroll.addView(messages);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        input = new EditText(this);
        input.setSingleLine(false); input.setMinLines(1); input.setMaxLines(4);
        input.setHint("اكتب رسالتك هنا…"); input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFF9BAFA7); input.setGravity(Gravity.RIGHT);
        page.addView(input, new LinearLayout.LayoutParams(-1, dp(56)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button send = button("إرسال");
        Button voice = button("🎙 تحدث");
        actions.addView(send, new LinearLayout.LayoutParams(0, dp(54), 1));
        actions.addView(voice, new LinearLayout.LayoutParams(0, dp(54), 1));
        page.addView(actions);
        send.setOnClickListener(v -> sendMessage());
        voice.setOnClickListener(v -> startVoice());

        setContentView(page);
        addMessage("مرحباً! أنا NEXORA. اختَر ملف نموذج متوافق بصيغة .litertlm حتى أتمكن من الإجابة محلياً.", false);
    }

    private void chooseModel() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, PICK_MODEL);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_MODEL && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                String path = FilePath.copyUriToCache(this, data.getData());
                status.setText("جارٍ تحميل النموذج…");
                ai.load(path, new LocalAiBridge.Callback() {
                    @Override public void done(String result, String error) {
                        status.setText(error == null ? "النموذج جاهز • يعمل محلياً" : "تعذر تحميل النموذج");
                        Toast.makeText(MainActivity.this, error == null ? result : error, Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                Toast.makeText(this, "تعذر قراءة الملف: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void sendMessage() {
        String message = input.getText().toString().trim();
        if (message.isEmpty()) return;
        input.setText("");
        addMessage(message, true);
        ai.send(message, new LocalAiBridge.Callback() {
            @Override public void done(String result, String error) {
                String answer = error == null ? result : "تنبيه: " + error;
                addMessage(answer, false);
                if (error == null && tts != null) tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "nexora_reply");
            }
        });
    }

    private void addMessage(String value, boolean user) {
        TextView bubble = text(value, 16);
        bubble.setGravity(Gravity.RIGHT);
        bubble.setPadding(dp(14), dp(12), dp(14), dp(12));
        bubble.setBackgroundColor(user ? 0xFF174B3B : 0xFF17312A);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(5));
        messages.addView(bubble, p);
    }

    private void startVoice() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "التعرف على الصوت غير متاح في هذا الجهاز", Toast.LENGTH_LONG).show(); return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO); return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar");
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        try {
            if (recognizer != null) recognizer.destroy();
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new android.speech.RecognitionListener() {
                public void onReadyForSpeech(Bundle b) {}
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onError(int e) { runOnUiThread(() -> Toast.makeText(MainActivity.this, "لم أتمكن من فهم الصوت. يمكنك الكتابة بدلاً من ذلك.", Toast.LENGTH_SHORT).show()); }
                public void onResults(Bundle b) {
                    ArrayList<String> results = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (results != null && !results.isEmpty()) { input.setText(results.get(0)); sendMessage(); }
                }
                public void onPartialResults(Bundle b) {}
                public void onEvent(int t, Bundle b) {}
            });
            recognizer.startListening(intent);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر بدء التسجيل الصوتي", Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
