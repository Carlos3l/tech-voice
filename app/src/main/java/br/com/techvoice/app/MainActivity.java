package br.com.techvoice.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    EditText wake;
    LinearLayout root;

    void button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(0xff2563eb));
        root.addView(b);
        b.setOnClickListener(v -> action.run());
    }

    void text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setPadding(0,16,0,16);
        root.addView(t);
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(40,60,40,40);
        root.setBackgroundColor(0xff101827);
        scroll.addView(root);
        setContentView(scroll);

        text("Tech Voice",32);
        text("Seu celular. Sua voz. Seu controle.",16);
        text("Nome de ativacao",18);

        wake = new EditText(this);
        wake.setSingleLine(true);
        wake.setTextColor(Color.WHITE);
        wake.setText(getSharedPreferences("voice",0)
            .getString("wake","tech"));
        root.addView(wake);

        button("Salvar nome", () -> {
            getSharedPreferences("voice",0).edit()
                .putString("wake",wake.getText().toString().trim())
                .apply();
            Toast.makeText(this,"Nome salvo",0).show();
        });

        button("Autorizar controle da tela", () ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        button("Ligar assistente", () -> {
            if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                    android.Manifest.permission.RECORD_AUDIO},10);
                return;
            }
            if(Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                    "android.permission.POST_NOTIFICATIONS"},11);
                return;
            }
            startForegroundService(new Intent(this,VoiceService.class));
        });

        button("Desligar assistente", () ->
            stopService(new Intent(this,VoiceService.class)));

        text("Comandos disponiveis",22);
        text("Tech, proximo video\nTech, video anterior\nTech, pausar\nTech, continuar\nTech, aumentar volume\nTech, diminuir volume\nTech, voltar\nTech, tela inicial\nTech, desligar assistente",17);
        text("Versao experimental 0.1.0",14);
    }
}
