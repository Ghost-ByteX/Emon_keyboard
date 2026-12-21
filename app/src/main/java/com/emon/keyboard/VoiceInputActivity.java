package com.emon.keyboard;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.ArrayList;

/**
 * Transparent trampoline Activity launched when the user taps the keyboard mic button.
 * Opens the system/Google speech recognition screen via RecognizerIntent.ACTION_RECOGNIZE_SPEECH,
 * receives the first spoken result through ActivityResultLauncher, sends it back to
 * MyKeyboardService for cursor insertion, and closes immediately.
 */
public class VoiceInputActivity extends ComponentActivity {

    private final ActivityResultLauncher<Intent> speechLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    ArrayList<String> matches =
                            result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (matches != null && !matches.isEmpty() && matches.get(0) != null) {
                        String spoken = matches.get(0).trim();
                        if (!spoken.isEmpty()) {
                            KeyboardPrefs.setPendingVoiceText(this, spoken);
                            MyKeyboardService.deliverVoiceResultIfActive();
                        }
                    }
                }
                finishSilently();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            return;
        }

        String lang = KeyboardPrefs.getVoiceLanguage(this);
        Intent speechIntent = buildSpeechIntent(this, lang);

        try {
            speechLauncher.launch(speechIntent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.voice_activity_not_found, Toast.LENGTH_LONG).show();
            finishSilently();
        } catch (Exception e) {
            Toast.makeText(this, R.string.voice_activity_not_found, Toast.LENGTH_LONG).show();
            finishSilently();
        }
    }

    static Intent buildSpeechIntent(Context context, String requestedLang) {
        String lang = KeyboardPrefs.VOICE_LANG_EN.equals(requestedLang)
                ? KeyboardPrefs.VOICE_LANG_EN
                : KeyboardPrefs.VOICE_LANG_BN;
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_prompt));
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        return intent;
    }

    private void finishSilently() {
        finish();
        overridePendingTransition(0, 0);
    }
}
