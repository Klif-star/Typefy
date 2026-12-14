package com.typefy.app;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

public class Keyboard extends InputMethodService {
  SharedPreferences p;
  LinearLayout root;
  FaceView face;
  boolean shift, symbols;
  final Handler h = new Handler(Looper.getMainLooper());
  final Runnable erase = new Runnable() {
    public void run() { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); h.postDelayed(this, 60); }
  };

  @Override public View onCreateInputView() {
    p = getSharedPreferences("typefy", MODE_PRIVATE);
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(0xFFFFF3BF);
    root.setPadding(dp(3), dp(3), dp(3), dp(6));
    return root;
  }
  @Override public void onStartInputView(EditorInfo info, boolean restarting) {
    symbols = false;
    shift = p.getBoolean("caps", true) && info.inputType != 0 && getCurrentInputConnection() != null
        && getCurrentInputConnection().getCursorCapsMode(info.inputType) != 0;
    build();
  }
  @Override public void onFinishInputView(boolean finishing) { h.removeCallbacks(erase); }

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  void build() {
    root.removeAllViews();
    face = null;
    if (p.getBoolean("face", true)) {
      FrameLayout top = new FrameLayout(this);
      face = new FaceView(this);
      face.canBlink = p.getBoolean("blink", true);
      top.addView(face, new FrameLayout.LayoutParams(dp(36), dp(36),
          p.getBoolean("right", true) ? Gravity.RIGHT : Gravity.LEFT));
      root.addView(top);
    }
    if (symbols) { row("1234567890"); row("@#$_&-+()/"); row("=*\"':;!?"); }
    else { row("qwertyuiop"); row("asdfghjkl"); row("zxcvbnm"); }
    LinearLayout last = line();
    key(last, symbols ? "ABC" : "?123", 1.5f, () -> { symbols = !symbols; build(); });
    key(last, ",", 1, () -> type(","));
    key(last, "Typefy!", 4, () -> type(" "));
    key(last, ".", 1, () -> type("."));
    key(last, "↵", 1.5f, this::enter);
  }
  LinearLayout line() {
    LinearLayout l = new LinearLayout(this);
    root.addView(l, new LinearLayout.LayoutParams(-1, dp(50)));
    return l;
  }
  void row(String chars) {
    LinearLayout l = line();
    boolean third = chars.startsWith("z") || chars.startsWith("=");
    if (third && !symbols) key(l, shift ? "⬆" : "⇧", 1.5f, () -> { shift = !shift; build(); });
    for (char c : chars.toCharArray()) {
      String s = String.valueOf(shift && !symbols ? Character.toUpperCase(c) : c);
      key(l, s, 1, () -> type(s));
    }
    if (third) {
      TextView del = key(l, "⌫", 1.5f, null);
      del.setOnTouchListener((v, e) -> {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
          react(v); sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); h.postDelayed(erase, 400);
        } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL)
          h.removeCallbacks(erase);
        return true;
      });
    }
  }
  TextView key(LinearLayout l, String text, float weight, Runnable action) {
    TextView k = new TextView(this);
    k.setText(text); k.setTextSize(text.length() > 1 ? 15 : 22);
    k.setTextColor(0xFF222222); k.setGravity(Gravity.CENTER);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(text.equals("↵") ? 0xFFFFB300 : 0xFFFFFFFF); bg.setCornerRadius(dp(8));
    k.setBackground(bg);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, weight);
    lp.setMargins(dp(2), dp(3), dp(2), dp(3));
    l.addView(k, lp);
    if (action != null) k.setOnClickListener(v -> { react(v); action.run(); });
    return k;
  }
  void react(View v) {
    if (p.getBoolean("vibrate", true)) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    if (face != null && p.getBoolean("mood", true)) face.flash(FaceView.BINGUNG);
  }
  void type(String s) {
    InputConnection c = getCurrentInputConnection();
    if (c == null) return;
    c.commitText(s, 1);
    if (shift && !symbols) { shift = false; build(); }
  }
  void enter() {
    EditorInfo i = getCurrentInputEditorInfo();
    int a = i.imeOptions & EditorInfo.IME_MASK_ACTION;
    if ((i.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0 && a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED)
      getCurrentInputConnection().performEditorAction(a);
    else sendKeyChar('\n');
  }
}
