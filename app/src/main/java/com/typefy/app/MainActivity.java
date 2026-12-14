package com.typefy.app;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class MainActivity extends Activity {
  LinearLayout box;
  SharedPreferences p;
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    p = getSharedPreferences("typefy", MODE_PRIVATE);
    box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(48, 48, 48, 48);
    box.setBackgroundColor(0xFFFFFBEA);
    TextView t = new TextView(this);
    t.setText("Typefy!"); t.setTextSize(32); t.setTextColor(0xFFF59E00);
    box.addView(t);
    button("1. Aktifkan keyboard", () -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
    button("2. Pilih Typefy!", () -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
    EditText e = new EditText(this); e.setHint("Coba ketik di sini"); box.addView(e);
    toggle("Maskot wajah", "face", true);
    toggle("Maskot berkedip", "blink", true);
    toggle("Maskot berubah ekspresi", "mood", true);
    toggle("Maskot di kanan", "right", true);
    toggle("Getar saat ditekan", "vibrate", true);
    toggle("Kapital otomatis", "caps", true);
    ScrollView s = new ScrollView(this); s.addView(box); setContentView(s);
  }
  void button(String text, Runnable r) {
    Button v = new Button(this); v.setText(text); v.setAllCaps(false);
    v.setOnClickListener(x -> r.run()); box.addView(v);
  }
  void toggle(String text, String key, boolean def) {
    Switch v = new Switch(this); v.setText(text); v.setPadding(0, 24, 0, 24);
    v.setChecked(p.getBoolean(key, def));
    v.setOnCheckedChangeListener((x, on) -> p.edit().putBoolean(key, on).apply());
    box.addView(v);
  }
}
