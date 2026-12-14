package com.typefy.app;
import android.content.*;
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
  private String folder = "Umum", undoFrom, undoTo;
  private SharedPreferences p;
  private FrameLayout panel;
  private KeyboardView board;
  private FaceView face;
  private int deletes;
  private long lastDelete, lastSpace;

  @Override public View onCreateInputView() {
    p = getSharedPreferences("typefy", MODE_PRIVATE);
    return new LinearLayout(this);
  }
  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  @Override public void onStartInputView(EditorInfo info, boolean restarting) {
    int[] t = Theme.C[p.getInt("theme", 0)];
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{t[0], t[1]}));
    root.setPadding(dp(3), dp(4), dp(3), dp(p.getInt("bottom", 6)));
    face = null; capture = null;
    FrameLayout top = new FrameLayout(this);
    View grid = new View(this) {
      @Override protected void onDraw(Canvas c) {
        Paint q = new Paint(1); q.setColor(Theme.C[p.getInt("theme", 0)][3]);
        float u = dp(1), x = getWidth() / 2f, y = getHeight() / 2f;
        for (int i = 0; i < 4; i++) {
          float l = x + (i % 2 == 0 ? -10 : 1) * u, t = y + (i < 2 ? -10 : 1) * u;
          c.drawRoundRect(l, t, l + 9 * u, t + 9 * u, 3 * u, 3 * u, q);
        }
      }
    };
    grid.setOnClickListener(v -> menu());
    top.addView(grid, new FrameLayout.LayoutParams(dp(48), dp(40), Gravity.LEFT));
    int sc = p.getInt("shortcut", 0);
    top.addView(cell(FEATURES[sc], 14, t[3], () -> feature(sc)), new FrameLayout.LayoutParams(dp(110), dp(40), Gravity.CENTER_HORIZONTAL));
    if (p.getBoolean("face", true)) {
      face = new FaceView(this);
      face.canBlink = p.getBoolean("blink", true);
      top.addView(face, new FrameLayout.LayoutParams(dp(56), dp(40), Gravity.RIGHT));
    }
    root.addView(top);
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
  }
  @Override public void onFinishInputView(boolean finishing) { if (board != null) board.stop(); }

  private static final String[] FEATURES = {"Clipboard", "Ukuran", "Warna", "Tombol", "Translate", "Font"};
  @Override public boolean onEvaluateFullscreenMode() { return false; }
  private void home() { capture = null; strip.removeAllViews(); panel.removeAllViews(); panel.addView(board); board.arrange(); }
  private LinearLayout screen() {
    int color = Theme.C[p.getInt("theme", 0)][3];
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.addView(cell("‹ Kembali", 15, color, this::home), new LinearLayout.LayoutParams(-1, dp(32)));
    int ht = board.wantedHeight();
    panel.removeAllViews(); strip.removeAllViews(); capture = null;
    panel.addView(box, new FrameLayout.LayoutParams(-1, ht));
    return box;
  }
  private LinearLayout chips(LinearLayout parent) {
    HorizontalScrollView h = new HorizontalScrollView(this);
    LinearLayout l = new LinearLayout(this);
    h.addView(l); parent.addView(h);
    return l;
  }
  private void chip(LinearLayout l, String text, Runnable r) {
    TextView v = cell(text, 16, Theme.C[p.getInt("theme", 0)][3], r);
    v.setPadding(dp(12), dp(8), dp(12), dp(8));
    l.addView(v);
  }
  private void menu() {
    if (board == null) return;
    LinearLayout box = screen();
    for (int i = 0; i < FEATURES.length; i += 3) {
      LinearLayout row = new LinearLayout(this);
      for (int j = i; j < i + 3; j++) {
        final int n = j;
        row.addView(cell(FEATURES[j], 16, Theme.C[p.getInt("theme", 0)][3], () -> feature(n)), new LinearLayout.LayoutParams(0, -1, 1));
      }
      box.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
    }
    LinearLayout l = chips(box);
    chip(l, "Tombol tengah: " + FEATURES[p.getInt("shortcut", 0)] + " (ganti)", () -> { p.edit().putInt("shortcut", (p.getInt("shortcut", 0) + 1) % 6).apply(); refresh(); menu(); });
  }
  private void refresh() { onStartInputView(getCurrentInputEditorInfo(), true); }
  private void feature(int n) {
    if (n == 0) { clips(); return; }
    if (n == 4) { Toast.makeText(this, "Translate belum tersedia", Toast.LENGTH_SHORT).show(); return; }
    LinearLayout box = screen();
    if (n == 1) { slider(box, "Tinggi", "size", 75, 140, 100); slider(box, "Lebar", "width", 70, 100, 100); }
    else if (n == 3) slider(box, "Jarak antar tombol (kecil = tombol besar)", "gap", 1, 8, 4);
    else {
      String[] names = n == 2 ? Theme.NAMES : new String[]{"Biasa", "Serif", "Mono", "Santai", "Sambung", "File sendiri"};
      LinearLayout l = chips(box);
      for (int i = 0; i < names.length; i++) {
        final int v = i;
        chip(l, names[i], () -> { p.edit().putInt(n == 2 ? "theme" : "font", v).apply(); refresh(); });
      }
    }
  }
  private void slider(LinearLayout box, String name, String key, int min, int max, int def) {
    int color = Theme.C[p.getInt("theme", 0)][3];
    box.addView(cell(name, 14, color, () -> {}));
    SeekBar s = new SeekBar(this);
    s.setMax(max - min); s.setProgress(p.getInt(key, def) - min);
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar b, int v, boolean u) { p.edit().putInt(key, v + min).apply(); }
      public void onStartTrackingTouch(SeekBar b) {}
      public void onStopTrackingTouch(SeekBar b) { refresh(); }
    });
    box.addView(s, new LinearLayout.LayoutParams(-1, dp(40)));
  }
  private ArrayList<String> list(String key) {
    ArrayList<String> a = new ArrayList<>(Arrays.asList(p.getString(key, "").split("\u0001")));
    a.remove("");
    return a;
  }
  private void save(String key, ArrayList<String> a) { p.edit().putString(key, TextUtils.join("\u0001", a)).apply(); }
  private void clips() {
    LinearLayout box = screen();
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
      TextView v = cell(text, 15, Theme.C[p.getInt("theme", 0)][3], () -> { getCurrentInputConnection().commitText(text, 1); home(); });
      v.setMaxLines(2); v.setPadding(dp(8), dp(8), dp(8), dp(8));
      v.setOnLongClickListener(x -> { items.remove(it); save("clips", items); clips(); return true; });
      col.addView(v);
    }
    ScrollView sv = new ScrollView(this);
    sv.addView(col);
    box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
  }
  private void loadEmoji() {
    if (!emojis.isEmpty()) return;
    Paint q = new Paint();
    int[][] ranges = {{0x1F600, 0x1F64F}, {0x1F90C, 0x1F9FF}, {0x1F300, 0x1F5FF}, {0x1F680, 0x1F6FF}, {0x1FA70, 0x1FAFF}, {0x2600, 0x27BF}};
    for (int[] r : ranges) for (int cp = r[0]; cp <= r[1]; cp++) {
      if (cp >= 0x1F3FB && cp <= 0x1F3FF) continue;
      String e = new String(Character.toChars(cp)) + (cp < 0x3000 ? "\uFE0F" : "");
      if (Character.isDefined(cp) && q.hasGlyph(e)) emojis.add(new String[]{e, String.valueOf(Character.getName(cp)).toLowerCase()});
    }
    for (String cc : Locale.getISOCountries()) {
      String e = new String(Character.toChars(0x1F1E6 + cc.charAt(0) - 'A')) + new String(Character.toChars(0x1F1E6 + cc.charAt(1) - 'A'));
      if (q.hasGlyph(e)) emojis.add(new String[]{e, "bendera " + new Locale("", cc).getDisplayCountry(new Locale("id")).toLowerCase()});
    }
  }
  private void emoji(int tab) {
    loadEmoji();
    LinearLayout box = screen();
    LinearLayout tabs = chips(box);
    String[] names = {"Emoji", "Kaomoji", "Simbol"};
    for (int i = 0; i < 3; i++) { final int n = i; chip(tabs, names[i], () -> emoji(n)); }
    chip(tabs, "Cari", () -> { home(); folderMode = false; capture = new StringBuilder(); showCapture(); });
    chip(tabs, "⌫", () -> key("DEL"));
    LinearLayout recent = chips(box);
    for (String e : list("recent")) chip(recent, e, () -> pick(e));
    ArrayList<String> data = new ArrayList<>();
    if (tab == 0) for (String[] e : emojis) data.add(e[0]);
    else data.addAll(Arrays.asList((tab == 1 ? KAOMOJI : SYMBOLS).split(" ")));
    GridView g = new GridView(this);
    g.setNumColumns(tab == 1 ? 2 : getResources().getDisplayMetrics().widthPixels / dp(44));
    int color = Theme.C[p.getInt("theme", 0)][3];
    g.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, data) {
      @Override public View getView(int pos, View old, ViewGroup parent) {
        TextView v = old != null ? (TextView) old : cell("", 1, color, () -> {});
        v.setText(getItem(pos)); v.setTextSize(tab == 1 ? 15 : 24); v.setMinHeight(dp(44));
        v.setOnClickListener(x -> pick(getItem(pos)));
        return v;
      }
    });
    box.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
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
        EditorInfo i = getCurrentInputEditorInfo();
        int a = i.imeOptions & EditorInfo.IME_MASK_ACTION;
        if ((i.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0 && a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED) c.performEditorAction(a);
        else sendKeyChar('\n');
        break;
      }
      case "MORE": board.more = !board.more; board.arrange(); break;
      case "MODE": board.more = false; board.symbols = !board.symbols; board.arrange(); break;
      case "EMOJI": emoji(0); break;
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
