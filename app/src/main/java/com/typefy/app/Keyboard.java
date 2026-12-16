package com.typefy.app;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextUtils;
import java.util.*;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.SystemClock;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

public class Keyboard extends InputMethodService implements KeyboardView.Listener {
  private static final String KAOMOJI = "(^_^) (^o^) (>_<) (T_T) (;_;) (-_-) (o_O) (O_O) (^.^) (*^▽^*) (≧▽≦) (◕‿◕) (｡♥‿♥｡) (￣ー￣) (¬_¬) (•_•) (⌐■_■) (ಠ_ಠ) (ಥ﹏ಥ) (╥_╥) (ᵔᴥᵔ) ʕ•ᴥ•ʔ (=^･ω･^=) (づ｡◕‿‿◕｡)づ \\(^o^)/ ¯\\_(ツ)_/¯ (╯°□°)╯︵┻━┻ ┬─┬ノ(º_ºノ) (ง'̀-'́)ง (っ˘ڡ˘ς) (－ω－)zzZ (＃`Д´) (⊙_⊙;) (๑>◡<๑) (✿◠‿◠)";
  private static final String SYMBOLS = "! ? . , : ; ' \" - _ ( ) [ ] { } < > @ # $ % ^ & * + = / \\ | ~ ` • · … – — ¡ ¿ « » “ ” ‘ ’ § ¶ © ® ™ ° ± × ÷ √ ∞ ≈ ≠ ≤ ≥ π Σ ∆ µ ½ ⅓ ¼ ¾ ² ³ £ € ¥ ¢ ₩ ₹ ← ↑ → ↓ ↔ ⇒ ★ ☆ ♡ ♥ ♪ ♫ ✓ ✗ ● ○ ■ □ ▲ △ ◆ ◇";
  private final ArrayList<String[]> emojis = new ArrayList<>();
  private LinearLayout strip;
  private StringBuilder capture;
  private boolean folderMode;
  private String folder = "Umum", undoFrom, undoTo, from = "id", to = "en";
  private LinearLayout topRow;
  private boolean barOpen;
  static String pending;
  private SharedPreferences p;
  private FrameLayout panel;
  private KeyboardView board;
  private FaceView face;
  private int deletes;
  private long lastDelete, lastSpace;

  @Override public View onCreateInputView() {
    p = getSharedPreferences("typefy", MODE_PRIVATE);
    loadEmoji();
    return new LinearLayout(this);
  }
  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  @Override public void onStartInputView(EditorInfo info, boolean restarting) {
    int[] t = Theme.get(p);
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{t[0], t[1]}));
    root.setPadding(dp(3), dp(4), dp(3), dp(p.getInt("bottom", 6)));
    face = null; capture = null; barOpen = false;
    if (p.getBoolean("face", true)) { face = new FaceView(this); face.canBlink = p.getBoolean("blink", true); }
    topRow = new LinearLayout(this);
    topRow.setGravity(Gravity.CENTER_VERTICAL);
    root.addView(topRow, new LinearLayout.LayoutParams(-1, dp(44)));
    drawTop();
    strip = new LinearLayout(this);
    root.addView(strip);
    int side = getResources().getDisplayMetrics().widthPixels * (100 - p.getInt("width", 100)) / 200;
    root.setPadding(dp(3) + side, dp(4), dp(3) + side, dp(p.getInt("bottom", 6)));
    board = new KeyboardView(this, p, this);
    InputConnection c = getCurrentInputConnection();
    if (p.getBoolean("caps", true) && info.inputType != 0 && c != null && c.getCursorCapsMode(info.inputType) != 0) board.shift = 1;
    panel = new FrameLayout(this);
    panel.addView(board);
    root.addView(panel);
    setInputView(root);
    if (p.getBoolean("sound", false)) Sounds.init(this, p.getInt("sfx", 0));
    if (pending != null && c != null) { c.commitText(pending + " ", 1); pending = null; }
  }
  @Override public void onFinishInputView(boolean finishing) { if (board != null) board.stop(); }

  private static final int[] ORDER = {3, 0, 4, 2, 1, 6, 5};
  private static final String[] LABELS = {"Clip", "Ukuran", "Warna", "Emoji", "Trans", "Atur", "Bunyi"};
  private static final String[] IC = {"clip", "sliders", "palette", "emoji", "translate", "gear", "speaker"};
  private static final String[] FNAMES = {"Clipboard", "Ukuran", "Warna", "Emoji", "Translate", "Pengaturan", "Bunyi"};
  @Override public boolean onEvaluateFullscreenMode() { return false; }
  private int fg() { return Theme.get(p)[3]; }
  private GradientDrawable round(int color, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(r)); return g; }
  private void drawTop() {
    int[] t = Theme.get(p);
    topRow.removeAllViews();
    Ico left = new Ico(this, barOpen ? "chevron" : "grid", t[3], t[4]);
    left.setOnClickListener(v -> { barOpen = !barOpen; drawTop(); });
    topRow.addView(left, new LinearLayout.LayoutParams(dp(44), dp(44)));
    if (barOpen) {
      LinearLayout pill = new LinearLayout(this);
      pill.setBackground(round(t[4], 22));
      for (int n : ORDER) {
        Ico b = new Ico(this, IC[n], t[3], 0, LABELS[n]);
        b.setOnClickListener(v -> feature(n));
        pill.addView(b, new LinearLayout.LayoutParams(0, -1, 1));
      }
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(44), 1);
      lp.setMargins(dp(6), 0, dp(6), 0);
      topRow.addView(pill, lp);
      pill.setPivotX(0); pill.setAlpha(0); pill.setScaleX(.7f);
      pill.animate().alpha(1).scaleX(1).setDuration(200);
    } else {
      int sc = p.getInt("shortcut", 0) % 7;
      Ico s = new Ico(this, IC[sc], t[3], t[4], LABELS[sc]);
      s.setOnClickListener(v -> feature(sc));
      LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(dp(48), dp(44));
      sl.setMargins(dp(6), 0, 0, 0);
      topRow.addView(s, sl);
      topRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
      if (face != null) topRow.addView(face, new LinearLayout.LayoutParams(dp(56), dp(40)));
    }
    Ico mic = new Ico(this, "mic", 0xFF2A1A14, t[5], "Suara");
    mic.setOnClickListener(v -> voice());
    LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(dp(48), dp(44));
    ml.setMargins(dp(4), 0, 0, 0);
    topRow.addView(mic, ml);
  }
  private void home() { capture = null; strip.removeAllViews(); panel.removeAllViews(); panel.addView(board); board.arrange(); }
  private LinearLayout screen(String title, boolean tall) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    LinearLayout head = new LinearLayout(this);
    head.setGravity(Gravity.CENTER_VERTICAL);
    Ico back = new Ico(this, "back", fg(), 0);
    back.setOnClickListener(v -> home());
    head.addView(back, new LinearLayout.LayoutParams(dp(44), dp(36)));
    head.addView(cell(title, 15, fg(), () -> {}));
    box.addView(head, new LinearLayout.LayoutParams(-1, dp(36)));
    int ht = Math.max(board.wantedHeight(), tall ? dp(250) : 0);
    panel.removeAllViews(); strip.removeAllViews(); capture = null;
    panel.addView(box, new FrameLayout.LayoutParams(-1, ht));
    box.setAlpha(0); box.setTranslationY(dp(16));
    box.animate().alpha(1).translationY(0).setDuration(180);
    return box;
  }
  private LinearLayout chips(LinearLayout parent) {
    HorizontalScrollView h = new HorizontalScrollView(this);
    h.setHorizontalScrollBarEnabled(false);
    LinearLayout l = new LinearLayout(this);
    h.addView(l); parent.addView(h, new LinearLayout.LayoutParams(-1, dp(40)));
    return l;
  }
  private TextView chipSel(LinearLayout l, String text, boolean sel, Runnable r) {
    TextView v = cell(text, 15, sel ? 0xFF2A1A14 : fg(), r);
    v.setPadding(dp(14), 0, dp(14), 0);
    if (sel) v.setBackground(round(Theme.get(p)[5], 16));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(34));
    lp.setMargins(dp(3), dp(3), dp(3), dp(3));
    l.addView(v, lp);
    return v;
  }
  private void chip(LinearLayout l, String text, Runnable r) { chipSel(l, text, false, r); }
  private void refresh() { onStartInputView(getCurrentInputEditorInfo(), true); }
  private void voice() { Intent i = new Intent(this, VoiceActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); }
  private void feature(int n) {
    if (n == 0) clips();
    else if (n == 1) sizePanel();
    else if (n == 2) palette();
    else if (n == 3) emoji(1);
    else if (n == 4) translate();
    else if (n == 6) sfxPanel();
    else { Intent i = new Intent(this, MainActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); }
  }
  private void sizePanel() {
    LinearLayout box = screen("Ukuran & tombol", true);
    slider(box, "Tinggi", "size", 75, 140, 100);
    slider(box, "Lebar", "width", 70, 100, 100);
    slider(box, "Jarak antar tombol (kecil = tombol besar)", "gap", 1, 8, 4);
    LinearLayout l = chips(box);
    chip(l, "Tombol atas:", () -> {});
    for (int i = 0; i < FNAMES.length; i++) {
      final int n = i;
      chipSel(l, FNAMES[i], p.getInt("shortcut", 0) == i, () -> { p.edit().putInt("shortcut", n).apply(); refresh(); sizePanel(); });
    }
  }
  private void palette() {
    LinearLayout box = screen("Warna, aksen & font", false);
    LinearLayout l = chips(box);
    for (int i = 0; i < Theme.NAMES.length; i++) {
      final int n = i;
      chipSel(l, Theme.NAMES[i], p.getInt("theme", 0) == i, () -> { p.edit().putInt("theme", n).apply(); refresh(); palette(); });
    }
    chip(l, "Kustom…", () -> customPanel(2));
    l = chips(box);
    for (int i = 0; i < Theme.ACC.length; i++) {
      final int n = i;
      chipSel(l, Theme.ACC_NAMES[i], p.getInt("accent", 0) == i, () -> { p.edit().putInt("accent", n).apply(); refresh(); palette(); })
          .setTextColor(p.getInt("accent", 0) == i ? 0xFF2A1A14 : Theme.ACC[i]);
    }
    l = chips(box);
    String[] fonts = {"Biasa", "Serif", "Mono", "Santai", "Sambung", "File sendiri"};
    for (int i = 0; i < fonts.length; i++) {
      final int n = i;
      chipSel(l, fonts[i], p.getInt("font", 0) == i, () -> { p.edit().putInt("font", n).apply(); refresh(); palette(); });
    }
  }
  private void slider(LinearLayout box, String name, String key, int min, int max, int def) {
    box.addView(cell(name, 14, fg(), () -> {}));
    SeekBar s = new SeekBar(this);
    s.setMax(max - min); s.setProgress(p.getInt(key, def) - min);
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar b, int v, boolean u) { p.edit().putInt(key, v + min).apply(); }
      public void onStartTrackingTouch(SeekBar b) {}
      public void onStopTrackingTouch(SeekBar b) { refresh(); sizePanel(); }
    });
    box.addView(s, new LinearLayout.LayoutParams(-1, dp(32)));
  }
  private void row(LinearLayout parent, String label, int max, int cur, java.util.function.IntConsumer on, Runnable stop) {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.addView(cell(label, 13, fg(), () -> {}), new LinearLayout.LayoutParams(dp(84), -2));
    SeekBar s = new SeekBar(this);
    s.setMax(max); s.setProgress(cur);
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar b, int v, boolean user) { if (user) on.accept(v); }
      public void onStartTrackingTouch(SeekBar b) {}
      public void onStopTrackingTouch(SeekBar b) { if (stop != null) stop.run(); }
    });
    r.addView(s, new LinearLayout.LayoutParams(0, dp(34), 1));
    parent.addView(r, new LinearLayout.LayoutParams(-1, dp(36)));
  }
  private LinearLayout scrolled(LinearLayout box) {
    LinearLayout inner = new LinearLayout(this);
    inner.setOrientation(LinearLayout.VERTICAL);
    ScrollView sv = new ScrollView(this);
    sv.addView(inner);
    box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    return inner;
  }
  private static final int[] TIDX = {0, 1, 2, 7, 5, 6};
  private static final String[] TNAME = {"Latar atas", "Latar bawah", "Tombol", "Tombol 2", "Aksen", "Garis"};
  private void customPanel(int target) {
    LinearLayout inner = scrolled(screen("Kustom warna & tombol", true));
    int idx = TIDX[target];
    float[] hsv = new float[3];
    Color.colorToHSV(Theme.get(p)[idx], hsv);
    LinearLayout l = chips(inner);
    for (int i = 0; i < TNAME.length; i++) { final int n = i; chipSel(l, TNAME[i], i == target, () -> customPanel(n)); }
    View sw = new View(this);
    sw.setBackground(round(Theme.get(p)[idx], 10));
    l.addView(sw, new LinearLayout.LayoutParams(dp(40), dp(30)));
    String[] names = {"Warna", "Pekat", "Terang"};
    int[] max = {360, 100, 100};
    Runnable again = () -> { refresh(); customPanel(target); };
    for (int i = 0; i < 3; i++) {
      final int n = i;
      row(inner, names[i], max[i], n == 0 ? (int) hsv[0] : (int) (hsv[n] * 100), v -> {
        hsv[n] = n == 0 ? v : v / 100f;
        int col = Color.HSVToColor(hsv);
        sw.setBackground(round(col, 10));
        p.edit().putInt("c" + idx, col).apply();
      }, again);
    }
    row(inner, "Lengkung", 30, p.getInt("krad", 15), v -> p.edit().putInt("krad", v).apply(), again);
    row(inner, "Garis tepi", 4, p.getInt("outw", 0), v -> p.edit().putInt("outw", v).apply(), again);
    l = chips(inner);
    boolean g = p.getBoolean("kgrad", false);
    chipSel(l, "Gradasi tombol: " + (g ? "ON" : "OFF"), g, () -> { p.edit().putBoolean("kgrad", !g).apply(); again.run(); });
    chip(l, "Reset warna", () -> {
      SharedPreferences.Editor ed = p.edit();
      for (int i : TIDX) ed.remove("c" + i);
      ed.remove("krad").remove("outw").remove("kgrad").apply();
      again.run();
    });
  }
  private static final String[] FX = {"Tidak ada", "Riak", "Percikan", "Hati", "Bintang", "Konfeti"};
  private void toggleChip(LinearLayout l, String name, String key, boolean def) {
    boolean on = p.getBoolean(key, def);
    chipSel(l, name + (on ? ": ON" : ": OFF"), on, () -> { p.edit().putBoolean(key, !on).apply(); refresh(); sfxPanel(); });
  }
  private void sfxPanel() {
    LinearLayout inner = scrolled(screen("Bunyi & efek", true));
    LinearLayout l = chips(inner);
    toggleChip(l, "Bunyi", "sound", false);
    toggleChip(l, "Getar", "vibrate", true);
    toggleChip(l, "Animasi", "anim", true);
    row(inner, "Volume", 100, p.getInt("svol", 70), v -> { p.edit().putInt("svol", v).apply(); Sounds.vol = v / 100f; }, null);
    inner.addView(cell("Pilih bunyi (ketuk untuk mencoba)", 13, fg(), () -> {}));
    for (int r = 0; r < 5; r++) {
      l = chips(inner);
      for (int j = 0; j < 4; j++) {
        final int n = r * 4 + j;
        chipSel(l, Sounds.NAMES[n], p.getInt("sfx", 0) == n, () -> {
          p.edit().putInt("sfx", n).apply(); Sounds.init(this, n);
          new Handler(Looper.getMainLooper()).postDelayed(() -> Sounds.play(1f), 200);
          refresh(); sfxPanel();
        });
      }
    }
    inner.addView(cell("Efek saat mengetik", 13, fg(), () -> {}));
    l = chips(inner);
    for (int i = 0; i < FX.length; i++) {
      final int n = i;
      chipSel(l, FX[i], p.getInt("fx", 0) == i, () -> { p.edit().putInt("fx", n).apply(); refresh(); sfxPanel(); });
    }
  }
  private ArrayList<String> list(String key) {
    ArrayList<String> a = new ArrayList<>(Arrays.asList(p.getString(key, "").split("\u0001")));
    a.remove("");
    return a;
  }
  private void save(String key, ArrayList<String> a) { p.edit().putString(key, TextUtils.join("\u0001", a)).apply(); }
  private void clips() {
    LinearLayout box = screen("Clipboard", false);
    ArrayList<String> folders = list("folders"), items = list("clips");
    if (!folders.contains("Umum")) folders.add(0, "Umum");
    LinearLayout l = chips(box);
    for (String f : folders) chip(l, f.equals(folder) ? "[" + f + "]" : f, () -> { folder = f; clips(); });
    chip(l, "+ Folder", () -> { home(); folderMode = true; capture = new StringBuilder(); showCapture(); });
    chip(chips(box), "Simpan teks yang disalin ke " + folder, () -> {
      ClipData d = ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
      if (d != null && d.getItemCount() > 0 && d.getItemAt(0).getText() != null) { items.add(0, folder + "\u0002" + d.getItemAt(0).getText()); save("clips", items); clips(); }
    });
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    for (String it : items) {
      if (!it.startsWith(folder + "\u0002")) continue;
      String text = it.substring(folder.length() + 1);
      TextView v = cell(text, 15, Theme.get(p)[3], () -> { getCurrentInputConnection().commitText(text, 1); home(); });
      v.setMaxLines(2); v.setPadding(dp(8), dp(8), dp(8), dp(8));
      v.setOnLongClickListener(x -> { items.remove(it); save("clips", items); clips(); return true; });
      col.addView(v);
    }
    ScrollView sv = new ScrollView(this);
    sv.addView(col);
    box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
  }
  private volatile boolean emojiReady, emojiStarted;
  private void loadEmoji() {
    if (emojiStarted) return;
    emojiStarted = true;
    new Thread(() -> {
      ArrayList<String> good = new ArrayList<>();
      Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
      q.setTextSize(28);
      String cache = p.getString("emo5", null);
      if (cache != null) good.addAll(Arrays.asList(cache.split("\u0001")));
      else {
        // hanya emoji berwarna: glyph teks berubah warna sesuai cat, emoji asli tidak
        Bitmap bm = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        int[] a = new int[1600], b = new int[1600];
        int[][] ranges = {{0x1F600, 0x1F64F}, {0x1F90C, 0x1F9FF}, {0x1F300, 0x1F5FF}, {0x1F680, 0x1F6FF}, {0x1FA70, 0x1FAFF}, {0x2600, 0x27BF}, {0x2B00, 0x2BFF}};
        for (int[] r : ranges) for (int cp = r[0]; cp <= r[1]; cp++) {
          if (cp >= 0x1F3FB && cp <= 0x1F3FF || !Character.isDefined(cp)) continue;
          String e = new String(Character.toChars(cp)) + (cp < 0x3000 ? "\uFE0F" : "");
          if (!q.hasGlyph(e)) continue;
          bm.eraseColor(0); q.setColor(0xFFFF0000); cv.drawText(e, 2, 30, q); bm.getPixels(a, 0, 40, 0, 0, 40, 40);
          bm.eraseColor(0); q.setColor(0xFF0000FF); cv.drawText(e, 2, 30, q); bm.getPixels(b, 0, 40, 0, 0, 40, 40);
          if (Arrays.equals(a, b)) good.add(e);
        }
        bm.recycle();
        p.edit().putString("emo5", TextUtils.join("\u0001", good)).apply();
      }
      ArrayList<String[]> tmp = new ArrayList<>();
      for (String e : good) tmp.add(new String[]{e, String.valueOf(Character.getName(e.codePointAt(0))).toLowerCase()});
      for (String cc : Locale.getISOCountries()) {
        String e = new String(Character.toChars(0x1F1E6 + cc.charAt(0) - 'A')) + new String(Character.toChars(0x1F1E6 + cc.charAt(1) - 'A'));
        if (q.hasGlyph(e)) tmp.add(new String[]{e, "bendera " + new Locale("", cc).getDisplayCountry(new Locale("id")).toLowerCase()});
      }
      emojis.addAll(tmp);
      emojiReady = true;
    }).start();
  }
  private static final String[] CATS = {"Terbaru", "Wajah", "Orang", "Hewan", "Makanan", "Aktivitas", "Tempat", "Objek", "Simbol", "Bendera", "Kaomoji"};
  private static final int[][][] RANGES = {null,
    {{0x1F600, 0x1F64F}, {0x1F910, 0x1F92F}, {0x1F970, 0x1F97F}},
    {{0x1F440, 0x1F4AB}, {0x1F90C, 0x1F90F}, {0x1F930, 0x1F93F}},
    {{0x1F400, 0x1F43F}, {0x1F330, 0x1F344}, {0x1F980, 0x1F9AF}},
    {{0x1F345, 0x1F37F}, {0x1F950, 0x1F96F}},
    {{0x1F380, 0x1F3FA}, {0x1F940, 0x1F94F}},
    {{0x1F680, 0x1F6FF}, {0x1F300, 0x1F32F}},
    {{0x1F4AC, 0x1F4FF}, {0x1F500, 0x1F5FF}, {0x1F9B0, 0x1F9FF}, {0x1FA70, 0x1FAFF}}};
  private int catOf(int cp) {
    for (int i = 1; i < RANGES.length; i++) for (int[] r : RANGES[i]) if (cp >= r[0] && cp <= r[1]) return i;
    return 8;
  }
  private void emoji(int tab) {
    LinearLayout box = screen("", true);
    if (!emojiReady) {
      box.addView(cell("Menyiapkan emoji…", 15, fg(), () -> {}));
      new Handler(Looper.getMainLooper()).postDelayed(() -> { if (panel.getChildCount() > 0 && panel.getChildAt(0) == box) emoji(tab); }, 700);
      return;
    }
    LinearLayout head = (LinearLayout) box.getChildAt(0);
    TextView sb = cell("Cari emoji…", 14, fg(), () -> { home(); folderMode = false; capture = new StringBuilder(); showCapture(); });
    sb.setBackground(round(Theme.get(p)[4], 16));
    sb.setGravity(Gravity.CENTER_VERTICAL); sb.setPadding(dp(14), 0, dp(14), 0);
    head.addView(sb, new LinearLayout.LayoutParams(0, dp(30), 1));
    Ico del = new Ico(this, "del", fg(), 0);
    del.setOnClickListener(v -> key("DEL"));
    head.addView(del, new LinearLayout.LayoutParams(dp(44), dp(36)));
    ArrayList<String> data = new ArrayList<>();
    if (tab == 0) data.addAll(list("recent"));
    else if (tab == 10) data.addAll(Arrays.asList(KAOMOJI.split(" ")));
    else {
      if (tab == 8) data.addAll(Arrays.asList(SYMBOLS.split(" ")));
      for (String[] e : emojis) {
        int cat = e[1].startsWith("bendera") ? 9 : catOf(e[0].codePointAt(0));
        if (cat == tab) data.add(e[0]);
      }
    }
    GridView g = new GridView(this);
    g.setNumColumns(tab == 10 ? 2 : getResources().getDisplayMetrics().widthPixels / dp(46));
    int color = fg();
    g.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, data) {
      @Override public View getView(int pos, View old, ViewGroup parent) {
        TextView v = old != null ? (TextView) old : cell("", 1, color, () -> {});
        v.setText(getItem(pos)); v.setTextSize(tab == 10 ? 15 : 26); v.setMinHeight(dp(46));
        v.setOnClickListener(x -> {
          pick(getItem(pos));
          x.animate().scaleX(1.5f).scaleY(1.5f).setDuration(80).withEndAction(() -> x.animate().scaleX(1).scaleY(1).setDuration(120));
        });
        return v;
      }
    });
    box.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout tl = chips(box);
    for (int i = 0; i < CATS.length; i++) { final int n = i; chipSel(tl, CATS[i], i == tab, () -> emoji(n)); }
  }
  private static final String[] LCODE = {"id", "en", "ja", "ko", "ar", "es", "fr", "de", "zh", "pt", "hi", "th", "vi", "tr", "ru", "it", "nl", "ms"};
  private static final String[] LNAME = {"Indonesia", "Inggris", "Jepang", "Korea", "Arab", "Spanyol", "Prancis", "Jerman", "Mandarin", "Portugis", "Hindi", "Thai", "Vietnam", "Turki", "Rusia", "Italia", "Belanda", "Melayu"};
  private String lname(String code) { for (int i = 0; i < LCODE.length; i++) if (LCODE[i].equals(code)) return LNAME[i]; return code; }
  private TextView pill(String text, Runnable r) {
    TextView v = cell(text, 14, fg(), r);
    v.setBackground(round(Theme.get(p)[4], 18)); v.setPadding(dp(12), 0, dp(12), 0);
    return v;
  }
  private void translate() {
    LinearLayout box = screen("", true);
    LinearLayout head = (LinearLayout) box.getChildAt(0);
    head.addView(pill(lname(from), () -> pickLang(true)), new LinearLayout.LayoutParams(0, dp(30), 1));
    Ico swap = new Ico(this, "swap", fg(), 0);
    swap.setOnClickListener(v -> { String x = from; from = to; to = x; translate(); });
    head.addView(swap, new LinearLayout.LayoutParams(dp(44), dp(36)));
    head.addView(pill(lname(to), () -> pickLang(false)), new LinearLayout.LayoutParams(0, dp(30), 1));
    head.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
    int[] t = Theme.get(p);
    TextView src = cell("", 16, t[3], () -> {}), res = cell("Menerjemahkan…", 17, 0xFF2A1A14, () -> {});
    src.setBackground(round(t[2], 18)); res.setBackground(round(t[5], 18));
    for (TextView v : new TextView[]{src, res}) { v.setGravity(Gravity.TOP | Gravity.START); v.setPadding(dp(14), dp(10), dp(14), dp(10)); }
    LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(-1, 0, 1), b = new LinearLayout.LayoutParams(-1, 0, 1);
    a.setMargins(dp(4), dp(3), dp(4), dp(3)); b.setMargins(dp(4), dp(3), dp(4), dp(3));
    box.addView(src, a); box.addView(res, b);
    runTranslate(src, res);
  }
  private void pickLang(boolean isFrom) {
    LinearLayout box = screen("Pilih bahasa " + (isFrom ? "asal" : "tujuan"), true);
    GridView g = new GridView(this);
    g.setNumColumns(3);
    int color = fg();
    g.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, LNAME) {
      @Override public View getView(int pos, View old, ViewGroup parent) {
        TextView v = old != null ? (TextView) old : cell("", 15, color, () -> {});
        v.setText(getItem(pos)); v.setMinHeight(dp(44));
        v.setOnClickListener(x -> { if (isFrom) from = LCODE[pos]; else to = LCODE[pos]; translate(); });
        return v;
      }
    });
    box.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
  }
  private void runTranslate(TextView src, TextView res) {
    InputConnection ic = getCurrentInputConnection();
    if (ic == null) return;
    CharSequence sel = ic.getSelectedText(0);
    boolean hasSel = sel != null && sel.length() > 0;
    CharSequence s0 = hasSel ? sel : ic.getTextBeforeCursor(500, 0);
    if (s0 == null || s0.toString().trim().isEmpty()) { src.setText("Ketik teks di kolom, lalu buka Translate lagi."); res.setText("Hasil terjemahan muncul di sini."); return; }
    src.setText(s0);
    if (from.equals(to)) { res.setText(s0); return; }
    int len = s0.length();
    String text = from.equals("id") ? Words.casual(s0.toString()) : s0.toString();
    Translator tr = Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(from).setTargetLanguage(to).build());
    res.setText("Menyiapkan model (butuh internet sekali)…");
    tr.downloadModelIfNeeded().addOnSuccessListener(x -> tr.translate(text).addOnSuccessListener(r -> {
      res.setText(r);
      res.setOnClickListener(v -> {
        InputConnection c2 = getCurrentInputConnection();
        if (c2 == null) return;
        if (!hasSel) c2.deleteSurroundingText(len, 0);
        c2.commitText(r, 1);
        home();
      });
      tr.close();
    }).addOnFailureListener(e -> res.setText("Gagal menerjemahkan."))).addOnFailureListener(e -> res.setText("Gagal mengunduh model. Cek internet."));
  }
  private void links() {
    LinearLayout box = screen("Tautan tersimpan", false);
    ArrayList<String> a = list("links");
    if (a.isEmpty()) box.addView(cell("Belum ada. Ketik link lalu tekan spasi atau enter.", 14, fg(), () -> {}));
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    for (String it : a) {
      TextView v = cell(it, 15, fg(), () -> { getCurrentInputConnection().commitText(it, 1); home(); });
      v.setPadding(dp(8), dp(8), dp(8), dp(8));
      v.setOnLongClickListener(x -> { a.remove(it); save("links", a); links(); return true; });
      col.addView(v);
    }
    ScrollView sv = new ScrollView(this);
    sv.addView(col);
    box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
  }
  private void grabLink(InputConnection c) {
    CharSequence b = c.getTextBeforeCursor(300, 0);
    if (b == null) return;
    String s = b.toString();
    String tok = s.substring(Math.max(s.lastIndexOf(' '), s.lastIndexOf('\n')) + 1);
    if (tok.matches("(?i)(https?://\\S+|www\\.\\S+|[\\w-]+(\\.[\\w-]+)*\\.(com|id|net|org|co|io|me|app|dev|xyz|ly)(/\\S*)?)")) {
      ArrayList<String> a = list("links");
      a.remove(tok); a.add(0, tok);
      while (a.size() > 30) a.remove(30);
      save("links", a);
    }
  }
  private void pick(String e) {
    InputConnection c = getCurrentInputConnection();
    if (c == null) return;
    c.commitText(e, 1);
    ArrayList<String> r = list("recent");
    r.remove(e); r.add(0, e);
    while (r.size() > 5) r.remove(5);
    save("recent", r);
    if (face != null && p.getBoolean("mood", true)) face.flash(FaceView.CINTA);
  }
  private void showCapture() {
    strip.removeAllViews();
    LinearLayout l = chips(strip);
    chip(l, (folderMode ? "Nama folder (↵ simpan): " : "Cari: ") + capture + "|", () -> {});
    chip(l, "✕", this::home);
    if (folderMode || capture.length() < 2) return;
    String q = capture.toString().toLowerCase();
    String[][] id = {{"senyum", "smil"}, {"ketawa", "joy"}, {"sedih", "cry"}, {"marah", "angry"}, {"cinta", "heart"}, {"hati", "heart"}, {"kucing", "cat"}, {"anjing", "dog"}, {"api", "fire"}, {"makan", "food"}, {"bintang", "star"}, {"tangan", "hand"}};
    for (String[] a : id) if (q.equals(a[0])) q = a[1];
    int found = 0;
    for (String[] e : emojis) if (e[1].contains(q) && found++ < 30) chip(l, e[0], () -> pick(e[0]));
  }
  private TextView cell(String text, int size, int color, Runnable r) {
    TextView v = new TextView(this);
    v.setText(text); v.setTextSize(size); v.setTextColor(color); v.setGravity(Gravity.CENTER);
    v.setOnClickListener(x -> r.run());
    return v;
  }
  @Override public void key(String k) {
    InputConnection c = getCurrentInputConnection();
    if (c == null) return;
    if (capture != null) {
      if (k.equals("DEL")) { if (capture.length() > 0) capture.setLength(capture.length() - 1); }
      else if (k.equals("SPACE")) capture.append(' ');
      else if (k.equals("MODE")) { board.symbols = !board.symbols; board.arrange(); }
      else if (k.equals("ENTER")) {
        if (folderMode && capture.toString().trim().length() > 0) { ArrayList<String> f = list("folders"); folder = capture.toString().trim(); if (!f.contains(folder)) f.add(folder); save("folders", f); home(); clips(); }
        return;
      } else if (k.length() == 1) capture.append(k);
      showCapture();
      return;
    }
    if (k.equals("DEL") && undoTo != null) {
      CharSequence b = c.getTextBeforeCursor(undoTo.length(), 0);
      if (b != null && b.toString().equals(undoTo)) { c.deleteSurroundingText(undoTo.length(), 0); c.commitText(undoFrom, 1); undoTo = null; return; }
    }
    undoTo = null;
    int mood = FaceView.BINGUNG;
    long now = SystemClock.uptimeMillis();
    switch (k) {
      case "DEL":
        deletes = now - lastDelete < 500 ? deletes + 1 : 1; lastDelete = now;
        if (deletes >= 4) mood = FaceView.PANIK;
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); break;
      case "SPACE":
        grabLink(c);
        CharSequence b = c.getTextBeforeCursor(2, 0);
        if (p.getBoolean("dspace", true) && now - lastSpace < 500 && b != null && b.length() == 2
            && Character.isLetterOrDigit(b.charAt(0)) && b.charAt(1) == ' ') {
          c.deleteSurroundingText(1, 0); c.commitText(". ", 1);
        } else {
          CharSequence before = c.getTextBeforeCursor(30, 0);
          String word = before == null ? "" : before.toString();
          int at = word.length();
          while (at > 0 && Character.isLetter(word.charAt(at - 1))) at--;
          word = word.substring(at);
          String fixed = p.getBoolean("autocorrect", true) ? Words.fix(word) : null;
          if (fixed != null) {
            c.deleteSurroundingText(word.length(), 0); c.commitText(fixed + " ", 1);
            undoFrom = word; undoTo = fixed + " "; mood = FaceView.KAGET;
          } else { c.commitText(" ", 1); mood = FaceView.SENANG; }
        }
        lastSpace = now; break;
      case "ENTER": {
        grabLink(c);
        EditorInfo i = getCurrentInputEditorInfo();
        int a = i.imeOptions & EditorInfo.IME_MASK_ACTION;
        if ((i.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0 && a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED) c.performEditorAction(a);
        else sendKeyChar('\n');
        break;
      }
      case "MORE": board.more = !board.more; board.arrange(); break;
      case "MODE": board.more = false; board.symbols = !board.symbols; board.arrange(); break;
      case "GLOBE": links(); break;
      default: c.commitText(k, 1);
    }
    if ((k.equals("SPACE") || k.equals("ENTER")) && board.shift != 2 && p.getBoolean("caps", true)) {
      EditorInfo info = getCurrentInputEditorInfo();
      board.shift = info.inputType != 0 && c.getCursorCapsMode(info.inputType) != 0 ? 1 : 0;
      board.invalidate();
    }
    if (face != null && p.getBoolean("mood", true)) face.flash(mood);
  }
  @Override public void cursor(int dir) { sendDownUpKeyEvents(dir > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT); }
}
