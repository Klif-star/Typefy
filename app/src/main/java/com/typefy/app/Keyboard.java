package com.typefy.app;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.SystemClock;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

public class Keyboard extends InputMethodService implements KeyboardView.Listener {
  private static final String[][] EMOJI = {
    {"😀", "😀 😃 😄 😁 😆 😅 🤣 😂 🙂 😉 😊 😇 🥰 😍 🤩 😘 😋 😛 😜 🤪 🤗 🤭 🤔 🤐 😐 😏 😒 🙄 😬 😌 😔 😪 😴 😷 🤒 🥵 🥶 😵 🤯 🥳 😎 🤓 😕 😟 😮 😲 🥺 😢 😭 😱 😤 😡 🤬 💀 💩 🤡 👻"},
    {"👍", "👍 👎 👌 ✌ 🤞 🤟 🤙 👈 👉 👆 👇 ✋ 👋 👏 🙌 🤝 🙏 💪 👀 🧠 🫶 🤲 ✊ 👊"},
    {"❤", "❤ 🧡 💛 💚 💙 💜 🖤 🤍 💔 💕 💖 💯 🔥 ✨ ⭐ 🎉 🎁 🎂 🎮 ⚽ 🍕 🍔 🍜 🍚 ☕ 🧋 🐱 🐶 🌸 🌙 ☀ 🌧"},
    {"(^_^)", "(^_^) (>_<) (T_T) (¬_¬) ¯\\_(ツ)_/¯ (╯°□°)╯︵┻━┻ (づ｡◕‿‿◕｡)づ ʕ•ᴥ•ʔ (•‿•) (ಥ﹏ಥ)"}};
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
    face = null;
    if (p.getBoolean("face", true)) {
      FrameLayout top = new FrameLayout(this);
      face = new FaceView(this);
      face.canBlink = p.getBoolean("blink", true);
      top.addView(face, new FrameLayout.LayoutParams(dp(56), dp(40), p.getBoolean("right", true) ? Gravity.RIGHT : Gravity.LEFT));
      root.addView(top);
    }
    board = new KeyboardView(this, p, this);
    InputConnection c = getCurrentInputConnection();
    if (p.getBoolean("caps", true) && info.inputType != 0 && c != null && c.getCursorCapsMode(info.inputType) != 0) board.shift = 1;
    panel = new FrameLayout(this);
    panel.addView(board);
    root.addView(panel);
    setInputView(root);
  }
  @Override public void onFinishInputView(boolean finishing) { if (board != null) board.stop(); }

  private void emoji(int tab) {
    int color = Theme.C[p.getInt("theme", 0)][3];
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    LinearLayout tabs = new LinearLayout(this);
    for (int i = -1; i <= EMOJI.length; i++) {
      final int n = i;
      String text = i < 0 ? "ABC" : i == EMOJI.length ? "⌫" : EMOJI[i][0];
      tabs.addView(cell(text, 16, color, () -> {
        if (n < 0) { panel.removeAllViews(); panel.addView(board); }
        else if (n == EMOJI.length) key("DEL");
        else emoji(n);
      }), new LinearLayout.LayoutParams(0, dp(40), 1));
    }
    box.addView(tabs);
    GridLayout grid = new GridLayout(this);
    int cols = tab == 3 ? 2 : 8;
    grid.setColumnCount(cols);
    int w = (getResources().getDisplayMetrics().widthPixels - dp(6)) / cols;
    for (String s : EMOJI[tab][1].split(" "))
      grid.addView(cell(s, tab == 3 ? 16 : 26, color, () -> key(s)), new ViewGroup.LayoutParams(w, dp(44)));
    ScrollView scroll = new ScrollView(this);
    scroll.addView(grid);
    box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    int height = board.wantedHeight();
    panel.removeAllViews();
    panel.addView(box, new FrameLayout.LayoutParams(-1, height));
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
        } else c.commitText(" ", 1);
        lastSpace = now; break;
      case "ENTER": {
        EditorInfo i = getCurrentInputEditorInfo();
        int a = i.imeOptions & EditorInfo.IME_MASK_ACTION;
        if ((i.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0 && a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED) c.performEditorAction(a);
        else sendKeyChar('\n');
        break;
      }
      case "MODE": board.symbols = !board.symbols; board.arrange(); break;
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
