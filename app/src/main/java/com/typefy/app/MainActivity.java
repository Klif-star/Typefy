package com.typefy.app;
import android.app.Activity;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class MainActivity extends Activity {
  private SharedPreferences p;
  private LinearLayout page, card;
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    p = getSharedPreferences("typefy", MODE_PRIVATE);
    page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(dp(16), dp(16), dp(16), dp(32));
    page.addView(new FaceView(this), new LinearLayout.LayoutParams(-1, dp(110)));
    section("Mulai");
    button("1. Aktifkan keyboard", () -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
    button("2. Pilih Typefy!", () -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
    EditText e = new EditText(this); e.setHint("Coba ketik di sini"); card.addView(e);
    section("Tampilan");
    for (int i = 0; i < Theme.NAMES.length; i++) {
      final int n = i;
      Button bt = button("Warna " + Theme.NAMES[i], () -> { p.edit().putInt("theme", n).apply(); Toast.makeText(this, "Warna " + Theme.NAMES[n] + " dipakai", Toast.LENGTH_SHORT).show(); });
      bt.setBackground(round(Theme.C[i][1], 14)); bt.setTextColor(Theme.C[i][3]);
    }
    for (int i = 0; i < Theme.ACC.length; i++) {
      final int n = i;
      Button bt = button("Aksen " + Theme.ACC_NAMES[i], () -> { p.edit().putInt("accent", n).apply(); Toast.makeText(this, "Aksen " + Theme.ACC_NAMES[n] + " dipakai", Toast.LENGTH_SHORT).show(); });
      bt.setBackground(round(Theme.ACC[i], 14)); bt.setTextColor(0xFF2A1A14);
    }
    toggle("Liquid Glass", "glass", true);
    slider("Tinggi keyboard (%)", "size", 75, 140, 100);
    slider("Jarak bawah", "bottom", 0, 60, 6);
    button("Pasang file font (.ttf/.otf)", () -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1));
    toggle("Keyboard terbelah saat landscape", "split", true);
    section("Mengetik");
    toggle("Auto correct saat spasi", "autocorrect", true);
    toggle("Baris angka", "numrow", false);
    toggle("Kapital otomatis", "caps", true);
    toggle("Spasi dua kali jadi titik", "dspace", true);
    toggle("Getar", "vibrate", true);
    toggle("Suara tombol", "sound", false);
    toggle("Animasi tombol", "anim", true);
    section("Maskot");
    toggle("Tampilkan maskot", "face", true);
    toggle("Berkedip", "blink", true);
    toggle("Berubah ekspresi", "mood", true);
    ScrollView s = new ScrollView(this);
    s.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFFFFF0A0, 0xFFFFD0E4, 0xFFD6ECFF}));
    s.addView(page);
    setContentView(s);
  }
  @Override protected void onActivityResult(int req, int res, Intent d) {
    if (res != RESULT_OK || d == null) return;
    java.io.File tmp = new java.io.File(getFilesDir(), "tmp.ttf");
    try (java.io.InputStream in = getContentResolver().openInputStream(d.getData()); java.io.OutputStream o = new java.io.FileOutputStream(tmp)) {
      byte[] buf = new byte[8192];
      for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
      o.close();
      android.graphics.Typeface.createFromFile(tmp);
      tmp.renameTo(new java.io.File(getFilesDir(), "font.ttf"));
      p.edit().putInt("font", 5).apply();
      Toast.makeText(this, "Font dipasang", Toast.LENGTH_SHORT).show();
    } catch (Exception ex) { Toast.makeText(this, "File font tidak bisa dibaca", Toast.LENGTH_SHORT).show(); }
  }
  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  private GradientDrawable round(int color, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(r)); return g; }
  private void section(String title) {
    TextView t = new TextView(this);
    t.setText(title); t.setTextSize(21); t.setTypeface(null, 1); t.setTextColor(new int[]{0xFFFF6B00, 0xFFE91E8C, 0xFF7C4DFF, 0xFF00A6A6}[page.getChildCount() % 4]); t.setPadding(dp(6), dp(18), 0, dp(8));
    page.addView(t);
    card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setPadding(dp(16), dp(10), dp(16), dp(10));
    card.setBackground(round(0xFFFFFFFF, 22));
    page.addView(card);
  }
  private Button button(String text, Runnable r) {
    Button v = new Button(this);
    v.setText(text); v.setAllCaps(false); v.setBackground(round(0xFFFFD60A, 14));
    v.setOnClickListener(x -> r.run());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(46));
    lp.setMargins(0, dp(4), 0, dp(4));
    card.addView(v, lp);
    return v;
  }
  private void toggle(String text, String key, boolean def) {
    Switch v = new Switch(this);
    v.setText(text); v.setTextSize(15); v.setPadding(0, dp(10), 0, dp(10));
    v.setChecked(p.getBoolean(key, def));
    v.setOnCheckedChangeListener((x, on) -> p.edit().putBoolean(key, on).apply());
    card.addView(v);
  }
  private void slider(String text, String key, int min, int max, int def) {
    TextView t = new TextView(this);
    t.setText(text + ": " + p.getInt(key, def));
    SeekBar s = new SeekBar(this);
    s.setMax(max - min); s.setProgress(p.getInt(key, def) - min);
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar bar, int v, boolean user) { t.setText(text + ": " + (v + min)); p.edit().putInt(key, v + min).apply(); }
      public void onStartTrackingTouch(SeekBar bar) {}
      public void onStopTrackingTouch(SeekBar bar) {}
    });
    card.addView(t); card.addView(s);
  }
}
