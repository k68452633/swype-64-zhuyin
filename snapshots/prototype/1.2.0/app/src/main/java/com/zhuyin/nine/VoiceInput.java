package com.zhuyin.nine;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;
import java.util.function.Consumer;

final class VoiceInput {
    private final Context context;
    private final Consumer<String> showError;
    private final Consumer<String> receiveText;
    private final Runnable updateButton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> end("語音辨識逾時，請再試一次。");
    private SpeechRecognizer recognizer;
    private boolean finishing;

    VoiceInput(Context context, Consumer<String> showError, Consumer<String> receiveText, Runnable updateButton) {
        this.context = context;
        this.showError = showError;
        this.receiveText = receiveText;
        this.updateButton = updateButton;
    }

    boolean active() {
        return recognizer != null;
    }

    boolean finishing() {
        return finishing;
    }

    void start(String language) {
        boolean offline = Build.VERSION.SDK_INT >= 31
                && SpeechRecognizer.isOnDeviceRecognitionAvailable(context);
        start(language, offline);
    }

    private void start(String language, boolean offline) {
        if (!offline && !SpeechRecognizer.isRecognitionAvailable(context)) {
            end("這台裝置目前沒有可用的 Android 語音辨識服務。");
            return;
        }
        SpeechRecognizer session;
        try {
            session = offline
                    ? SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                    : SpeechRecognizer.createSpeechRecognizer(context);
            recognizer = session;
            finishing = false;
            session.setRecognitionListener(new Listener(session, language, offline));
            Intent request = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                    .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            session.startListening(request);
            handler.postDelayed(timeout, 25000);
            updateButton.run();
        } catch (RuntimeException unavailable) {
            if (offline) {
                cancel();
                start(language, false);
            } else {
                end("無法啟動語音辨識，請檢查麥克風權限及系統語音設定。");
            }
        }
    }

    void finish() {
        if (recognizer == null || finishing) return;
        finishing = true;
        recognizer.stopListening();
        updateButton.run();
    }

    void cancel() {
        handler.removeCallbacks(timeout);
        SpeechRecognizer previous = recognizer;
        recognizer = null;
        finishing = false;
        if (previous != null) {
            previous.cancel();
            previous.destroy();
        }
        updateButton.run();
    }

    private void end(String message) {
        cancel();
        showError.accept(message);
    }

    private final class Listener implements RecognitionListener {
        private final SpeechRecognizer session;
        private final String language;
        private final boolean offline;

        Listener(SpeechRecognizer session, String language, boolean offline) {
            this.session = session;
            this.language = language;
            this.offline = offline;
        }

        @Override public void onReadyForSpeech(Bundle params) {}
        @Override public void onBeginningOfSpeech() {}
        @Override public void onRmsChanged(float amount) {}
        @Override public void onBufferReceived(byte[] buffer) {}
        @Override public void onPartialResults(Bundle results) {}
        @Override public void onEvent(int type, Bundle params) {}

        @Override public void onEndOfSpeech() {
            if (session != recognizer) return;
            finishing = true;
            updateButton.run();
        }

        @Override public void onResults(Bundle results) {
            if (session != recognizer) return;
            ArrayList<String> matches = results == null ? null
                    : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            String text = matches == null || matches.isEmpty() ? null : matches.get(0);
            cancel();
            if (text != null && !text.isEmpty()) {
                receiveText.accept(text);
            } else {
                showError.accept("沒有辨識到文字。");
            }
        }

        @Override public void onError(int error) {
            if (session != recognizer) return;
            if (offline && (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED
                    || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                    || error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED)) {
                cancel();
                start(language, false);
                return;
            }
            String message = switch (error) {
                case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "請在系統設定允許九鍵注音使用麥克風。";
                case SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "沒有辨識到文字，請再試一次。";
                case SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "語音辨識服務目前無法連線。";
                default -> "語音辨識暫時無法使用，請再試一次。";
            };
            end(message);
        }
    }
}
