package br.com.techvoice.app;

import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import android.media.AudioManager;
import java.util.*;
import java.text.Normalizer;

public class VoiceService extends Service {
    SpeechRecognizer recognizer;
    Handler handler = new Handler(Looper.getMainLooper());
    boolean running = false;
    boolean paused = false;

    @Override public IBinder onBind(Intent i) { return null; }

    PendingIntent action(String name,int id) {
        return PendingIntent.getService(this,id,
            new Intent(this,VoiceService.class).setAction(name),
            PendingIntent.FLAG_UPDATE_CURRENT |
            PendingIntent.FLAG_IMMUTABLE);
    }

    Notification notification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
            "voice","Tech Voice",NotificationManager.IMPORTANCE_LOW));

        return new Notification.Builder(this,"voice")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Tech Voice")
            .setContentText(paused ? "Microfone pausado" :
                "Assistente de voz ativo")
            .setOngoing(true)
            .addAction(new Notification.Action.Builder(null,
                paused?"Reativar":"Pausar",action("TOGGLE",1)).build())
            .addAction(new Notification.Action.Builder(null,
                "Desligar",action("STOP",2)).build())
            .build();
    }

    @Override public int onStartCommand(Intent i,int flags,int id) {
        String a = i==null?null:i.getAction();

        if("STOP".equals(a)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if("TOGGLE".equals(a) && running) {
            paused = !paused;
            handler.removeCallbacksAndMessages(null);
            if(recognizer!=null) recognizer.cancel();
            getSystemService(NotificationManager.class)
                .notify(100,notification());
            if(!paused) restart(500);
            return START_NOT_STICKY;
        }

        if(running) return START_NOT_STICKY;

        startForeground(100,notification());

        if(Build.VERSION.SDK_INT < 31 ||
            !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        running = true;
        recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this);

        recognizer.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle b) {}
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float f) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle b) {}
            public void onEvent(int e,Bundle b) {}

            public void onError(int e) {
                restart(2000);
            }

            public void onResults(Bundle b) {
                ArrayList<String> r = b.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION);
                if(r!=null && !r.isEmpty()) execute(r.get(0));
                restart(600);
            }
        });

        restart(300);
        return START_NOT_STICKY;
    }

    void restart(long delay) {
        handler.removeCallbacksAndMessages(null);
        if(!running || paused) return;
        handler.postDelayed(() -> {
            if(!running || paused || recognizer==null) return;
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pt-BR");
            i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            try { recognizer.startListening(i); }
            catch(Exception e) { restart(3000); }
        },delay);
    }

    String clean(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT),
            Normalizer.Form.NFD).replaceAll("\\p{M}","").trim();
    }

    void execute(String raw) {
        if(paused || !running) return;
        String s = clean(raw);
        String wake = clean(getSharedPreferences("voice",0)
            .getString("wake","tech"));

        if(wake.isEmpty() || !s.startsWith(wake+" ")) return;

        s = s.substring(wake.length()).trim();
        GestureService g = GestureService.active;
        AudioManager audio = getSystemService(AudioManager.class);

        if(s.contains("desligar assistente")) {
            running = false;
            stopSelf();
        } else if(s.contains("aumentar volume")) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_RAISE,0);
        } else if(s.contains("diminuir volume")) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_LOWER,0);
        } else if(g!=null) {
            if(s.contains("proximo video")) g.swipe(true);
            else if(s.contains("video anterior")) g.swipe(false);
            else if(s.equals("pausar") || s.equals("continuar")) g.tap();
            else if(s.equals("voltar"))
                g.performGlobalAction(AccessibilityServiceConstants.BACK);
            else if(s.equals("tela inicial"))
                g.performGlobalAction(AccessibilityServiceConstants.HOME);
        }
    }

    @Override public void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        if(recognizer!=null) {
            recognizer.cancel();
            recognizer.destroy();
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    static class AccessibilityServiceConstants {
        static final int BACK = 1;
        static final int HOME = 2;
    }
}
