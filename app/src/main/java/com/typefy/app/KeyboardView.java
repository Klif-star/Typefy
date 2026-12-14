package com.typefy.app;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.*;
import android.util.SparseArray;
import android.view.*;
import java.util.ArrayList;

public class KeyboardView extends View {
  interface Listener { void key(String k); void cursor(int dir); }
  static class Key { String id; RectF r; float press; float startX; boolean moved; Key(String i, RectF rc) { id = i; r = rc; } }
  private final SharedPreferences p;
  private Listener out;
  private final ArrayList<Key> keys = new ArrayList<>();
  private final SparseArray<Key> down = new SparseArray<>();
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Handler h = new Handler(Looper.getMainLooper());
  private final Runnable repeat = new Runnable() {
    public void run() { out.key("DEL"); h.postDelayed(this, 45); }
  };
  int shift; // 0 kecil, 1 sekali, 2 terkunci
  boolean symbols, more;
  private long lastShift;
  KeyboardView(Context c, SharedPreferences prefs, Listener l) { super(c); p = prefs; out = l; }
  private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
  boolean land() { return getResources().getConfiguration().orientation == 2; }
  int wantedHeight() {
    float ht = dp(land() ? 160 : p.getBoolean("numrow", false) ? 250 : 210) * p.getInt("size", 100) / 100f;
    return (int) Math.min(ht, getResources().getDisplayMetrics().heightPixels * (land() ? .48f : .55f));
  }
  private Typeface font() {
    int f = p.getInt("font", 0);
    if (f == 5) try { return Typeface.createFromFile(new java.io.File(getContext().getFilesDir(), "font.ttf")); } catch (Exception ignored) {}
    return Typeface.create(new String[]{"sans-serif", "serif", "monospace", "casual", "cursive", "sans-serif"}[f], Typeface.NORMAL);
  }
  @Override protected void onMeasure(int w, int hSpec) { setMeasuredDimension(MeasureSpec.getSize(w), wantedHeight()); }
  @Override protected void onSizeChanged(int w, int ht, int ow, int oh) { arrange(); }
  void arrange() {
    keys.clear(); down.clear(); h.removeCallbacks(repeat);
    ArrayList<String> rows = new ArrayList<>();
    if (p.getBoolean("numrow", false) && !symbols) rows.add("1 2 3 4 5 6 7 8 9 0");
    if (symbols && more) { rows.add("~ ` | • √ π ÷ × ¶ ∆"); rows.add("£ € ¥ ^ ° = { } \\ ©"); rows.add("MORE ® ™ % [ ] < > DEL"); }
    else if (symbols) { rows.add("1 2 3 4 5 6 7 8 9 0"); rows.add("@ # $ _ & - + ( ) /"); rows.add("MORE * \" ' : ; ! ? DEL"); }
    else { rows.add("q w e r t y u i o p"); rows.add("a s d f g h j k l"); rows.add("SHIFT z x c v b n m DEL"); }
    rows.add("MODE , EMOJI SPACE . ENTER");
    float rh = (float) getHeight() / rows.size();
    for (int i = 0; i < rows.size(); i++) {
      String[] ids = rows.get(i).split(" ");
      float total = 0;
      for (String s : ids) total += weight(s);
      if (land() && p.getBoolean("split", true)) {
        java.util.List<String> list = new ArrayList<>();
        for (String s : ids) { list.add(s); if (s.equals("SPACE")) list.add(s); }
        float half = 0, all = 0;
        for (String s : list) all += s.equals("SPACE") ? 2 : weight(s);
        float unit = getWidth() * .38f / Math.max(all / 2, 5), x = 0;
        boolean right = false;
        for (String s : list) {
          float wt = s.equals("SPACE") ? 2 : weight(s), w = unit * wt;
          if (!right && half + wt / 2 > all / 2) {
            right = true;
            x = getWidth() - unit * (all - half);
          }
          half += wt;
          keys.add(new Key(s, new RectF(x, i * rh, x + w, (i + 1) * rh)));
          x += w;
        }
      } else {
        float unit = getWidth() / Math.max(total, 10), x = (getWidth() - unit * total) / 2;
        for (String s : ids) {
          float w = unit * weight(s);
          keys.add(new Key(s, new RectF(x, i * rh, x + w, (i + 1) * rh)));
          x += w;
        }
      }
    }
    invalidate();
  }
  private float weight(String s) { return s.equals("SPACE") ? 4 : s.length() > 1 && !s.equals("EMOJI") ? 1.5f : 1; }
  private String label(String s) {
    switch (s) {
      case "SHIFT": case "EMOJI": return "";
      case "MORE": return more ? "123" : "=\\<";
      case "DEL": return "⌫";
      case "MODE": return symbols ? "ABC" : "?123";
      case "SPACE": return "Typefy!";
      case "ENTER": return "↵";
      default: return shift > 0 && !symbols ? s.toUpperCase() : s;
    }
  }
  @Override protected void onDraw(Canvas c) {
    int[] t = Theme.C[p.getInt("theme", 0)];
    boolean glass = p.getBoolean("glass", true), moving = false;
    for (Key k : keys) {
      if (down.indexOfValue(k) < 0) k.press *= .78f;
      if (k.press < .02f) k.press = 0; else moving = true;
      RectF r = new RectF(k.r);
      float gap = p.getInt("gap", 4);
      r.inset(dp(gap * .6f) + k.press * dp(2), dp(gap) + k.press * dp(2));
      float rad = dp(glass ? 13 : 8);
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(t[2]); paint.setAlpha(glass ? 95 + (int) (k.press * 120) : 255);
      c.drawRoundRect(r, rad, rad, paint);
      if (glass) {
        paint.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        paint.setAlpha(255); c.drawRoundRect(r, rad, rad, paint); paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(1)); paint.setColor(0x99FFFFFF);
        c.drawRoundRect(r, rad, rad, paint); paint.setStyle(Paint.Style.FILL);
      } else if (k.press > 0) {
        paint.setColor(0xFF888888); paint.setAlpha((int) (k.press * 90)); c.drawRoundRect(r, rad, rad, paint);
      }
      String s = label(k.id);
      paint.setColor(t[3]); paint.setTextAlign(Paint.Align.CENTER);
      paint.setTextSize(Math.min(dp(s.length() > 1 ? 15 : 22), r.height() * .6f));
      paint.setTypeface(font());
      c.drawText(s, r.centerX(), r.centerY() - (paint.ascent() + paint.descent()) / 2, paint);
      float x = r.centerX(), y = r.centerY(), u = dp(1);
      if (k.id.equals("SHIFT")) {
        Path a = new Path();
        a.moveTo(x, y - 10 * u); a.lineTo(x + 10 * u, y); a.lineTo(x + 5 * u, y); a.lineTo(x + 5 * u, y + 7 * u);
        a.lineTo(x - 5 * u, y + 7 * u); a.lineTo(x - 5 * u, y); a.lineTo(x - 10 * u, y); a.close();
        paint.setStyle(shift == 0 ? Paint.Style.STROKE : Paint.Style.FILL); paint.setStrokeWidth(2 * u);
        c.drawPath(a, paint); paint.setStyle(Paint.Style.FILL);
        if (shift == 2) c.drawRect(x - 7 * u, y + 10 * u, x + 7 * u, y + 13 * u, paint);
      } else if (k.id.equals("EMOJI")) {
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2 * u);
        c.drawCircle(x, y, 10 * u, paint); c.drawArc(x - 5 * u, y - 5 * u, x + 5 * u, y + 5 * u, 25, 130, false, paint);
        paint.setStyle(Paint.Style.FILL);
        c.drawCircle(x - 4 * u, y - 3 * u, 1.6f * u, paint); c.drawCircle(x + 4 * u, y - 3 * u, 1.6f * u, paint);
      }
    }
    if (moving) postInvalidateOnAnimation();
  }
  private Key find(float x, float y) {
    Key best = null; float bestD = Float.MAX_VALUE;
    for (Key k : keys) {
      float dx = Math.max(Math.max(k.r.left - x, 0), x - k.r.right);
      float dy = Math.max(Math.max(k.r.top - y, 0), y - k.r.bottom);
      float d = dx * dx + dy * dy;
      if (d < bestD) { bestD = d; best = k; }
    }
    return best;
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
    int a = e.getActionMasked(), i = e.getActionIndex(), id = e.getPointerId(i);
    if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
      Key k = find(e.getX(i), e.getY(i));
      if (k == null) return true;
      for (int j = 0; j < down.size(); j++) {
        Key held = down.valueAt(j);
        if (held.id.equals("SPACE") && !held.moved) { held.moved = true; out.key("SPACE"); }
      }
      down.put(id, k); k.press = p.getBoolean("anim", true) ? 1 : 0; k.startX = e.getX(i); k.moved = false;
      if (p.getBoolean("vibrate", true)) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
      if (p.getBoolean("sound", false)) playSoundEffect(SoundEffectConstants.CLICK);
      if (k.id.equals("DEL")) { out.key("DEL"); h.postDelayed(repeat, 350); }
      else if (k.id.equals("SHIFT")) {
        long now = SystemClock.uptimeMillis();
        shift = now - lastShift < 300 ? 2 : shift == 0 ? 1 : 0; lastShift = now;
      } else if (k.id.length() == 1) {
        out.key(label(k.id));
        if (shift == 1 && !symbols) shift = 0;
      }
      invalidate();
    } else if (a == MotionEvent.ACTION_MOVE) {
      for (int j = 0; j < e.getPointerCount(); j++) {
        Key k = down.get(e.getPointerId(j));
        if (k != null && k.id.equals("SPACE") && Math.abs(e.getX(j) - k.startX) > dp(14)) {
          out.cursor(e.getX(j) > k.startX ? 1 : -1); k.startX = e.getX(j); k.moved = true;
        }
      }
    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP || a == MotionEvent.ACTION_CANCEL) {
      Key k = down.get(id); down.remove(id);
      if (k != null) {
        if (k.id.equals("DEL")) h.removeCallbacks(repeat);
        else if (a != MotionEvent.ACTION_CANCEL && k.id.length() > 1 && !k.id.equals("SHIFT") && !k.moved) out.key(k.id);
      }
      if (a == MotionEvent.ACTION_CANCEL) { down.clear(); h.removeCallbacks(repeat); }
      invalidate();
    }
    return true;
  }
  void stop() { h.removeCallbacks(repeat); down.clear(); }
}
