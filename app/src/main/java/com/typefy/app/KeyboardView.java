package com.typefy.app;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.*;
import android.util.SparseArray;
import android.view.*;
import java.util.ArrayList;
import java.util.Random;

public class KeyboardView extends View {
  interface Listener { void key(String k); void cursor(int dir); }
  static class Key {
    String id; RectF r; float press, startX; boolean moved; Shader grad, sheen;
    Key(String i, RectF rc) { id = i; r = rc; }
  }
  private static final Random RND = new Random();
  private static final int[] CONFETTI = {0xFFFF5252, 0xFFFFD60A, 0xFF4CD964, 0xFF3D8BFF, 0xFFFF6FA8, 0xFF9B6BFF};
  private final SharedPreferences p;
  private final Listener out;
  private final ArrayList<Key> keys = new ArrayList<>();
  private final SparseArray<Key> down = new SparseArray<>();
  private final ArrayList<float[]> parts = new ArrayList<>();
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF tmp = new RectF();
  private final Path path = new Path();
  private final Handler h = new Handler(Looper.getMainLooper());
  private final Runnable repeat = new Runnable() {
    public void run() { out.key("DEL"); h.postDelayed(this, 45); }
  };
  int shift;
  boolean symbols, more;
  private long lastShift;
  private int[] t = new int[8];
  private float radius, gap, outW;
  private boolean glass, kgrad, anim, vib, snd;
  private int fx;
  private Typeface tf = Typeface.DEFAULT;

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
  // semua pengaturan dibaca sekali di sini, bukan di setiap gambar ulang
  private void cache() {
    t = Theme.get(p); radius = dp(p.getInt("krad", 15)); gap = p.getInt("gap", 4); outW = dp(p.getInt("outw", 0));
    glass = p.getBoolean("glass", true); kgrad = p.getBoolean("kgrad", false); anim = p.getBoolean("anim", true);
    vib = p.getBoolean("vibrate", true); snd = p.getBoolean("sound", false); fx = p.getInt("fx", 0);
    Sounds.vol = p.getInt("svol", 70) / 100f; tf = font();
  }
  @Override protected void onMeasure(int w, int hSpec) { setMeasuredDimension(MeasureSpec.getSize(w), wantedHeight()); }
  @Override protected void onSizeChanged(int w, int ht, int ow, int oh) { arrange(); }
  void arrange() {
    cache();
    keys.clear(); down.clear(); h.removeCallbacks(repeat);
    ArrayList<String> rows = new ArrayList<>();
    if (p.getBoolean("numrow", false) && !symbols) rows.add("1 2 3 4 5 6 7 8 9 0");
    if (symbols && more) { rows.add("~ ` | • √ π ÷ × ¶ ∆"); rows.add("£ € ¥ ^ ° = { } \\ ©"); rows.add("MORE ® ™ % [ ] < > DEL"); }
    else if (symbols) { rows.add("1 2 3 4 5 6 7 8 9 0"); rows.add("@ # $ _ & - + ( ) /"); rows.add("MORE * \" ' : ; ! ? DEL"); }
    else { rows.add("q w e r t y u i o p"); rows.add("a s d f g h j k l"); rows.add("SHIFT z x c v b n m DEL"); }
    rows.add("MODE , GLOBE SPACE . ENTER");
    float rh = (float) getHeight() / rows.size();
    for (int i = 0; i < rows.size(); i++) {
      String[] ids = rows.get(i).split(" ");
      if (land() && p.getBoolean("split", true)) {
        java.util.List<String> list = new ArrayList<>();
        for (String s : ids) { list.add(s); if (s.equals("SPACE")) list.add(s); }
        float half = 0, all = 0;
        for (String s : list) all += s.equals("SPACE") ? 2 : weight(s);
        float unit = getWidth() * .38f / Math.max(all / 2, 5), x = 0;
        boolean right = false;
        for (String s : list) {
          float wt = s.equals("SPACE") ? 2 : weight(s), w = unit * wt;
          if (!right && half + wt / 2 > all / 2) { right = true; x = getWidth() - unit * (all - half); }
          half += wt;
          keys.add(new Key(s, new RectF(x, i * rh, x + w, (i + 1) * rh)));
          x += w;
        }
      } else {
        float total = 0;
        for (String s : ids) total += weight(s);
        float unit = getWidth() / Math.max(total, 10), x = (getWidth() - unit * total) / 2;
        for (String s : ids) {
          float w = unit * weight(s);
          keys.add(new Key(s, new RectF(x, i * rh, x + w, (i + 1) * rh)));
          x += w;
        }
      }
    }
    for (Key k : keys) {
      if (kgrad) k.grad = new LinearGradient(0, k.r.top, 0, k.r.bottom, t[2], t[7], Shader.TileMode.CLAMP);
      if (glass) k.sheen = new LinearGradient(0, k.r.top, 0, k.r.bottom, 0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
    }
    invalidate();
  }
  private boolean fn(String id) { return id.length() > 1 && !id.equals("SPACE") || id.equals(",") || id.equals("."); }
  private float weight(String s) { return s.equals("SPACE") ? 4 : s.equals("GLOBE") ? 1.2f : s.length() > 1 ? 1.5f : 1; }
  private String label(String s) {
    switch (s) {
      case "SHIFT": case "DEL": case "ENTER": case "GLOBE": return "";
      case "MORE": return more ? "123" : "=\\<";
      case "MODE": return symbols ? "ABC" : "?123";
      case "SPACE": return "Typefy!";
      default: return shift > 0 && !symbols ? s.toUpperCase() : s;
    }
  }
  private void dirty(Key k) { invalidate((int) (k.r.left - dp(24)), (int) (k.r.top - dp(62)), (int) (k.r.right + dp(24)), (int) k.r.bottom + 1); }
  @Override protected void onDraw(Canvas c) {
    Rect cb = c.getClipBounds();
    boolean moving = false;
    paint.setTypeface(tf); paint.setTextAlign(Paint.Align.CENTER);
    for (Key k : keys) {
      if (down.indexOfValue(k) < 0) k.press *= .78f;
      if (k.press < .02f) k.press = 0;
      else { moving = true; postInvalidateOnAnimation((int) (k.r.left - dp(24)), (int) (k.r.top - dp(62)), (int) (k.r.right + dp(24)), (int) k.r.bottom + 1); }
      if (k.r.right < cb.left || k.r.left > cb.right || k.r.bottom < cb.top || k.r.top > cb.bottom) continue;
      boolean enter = k.id.equals("ENTER");
      tmp.set(k.r);
      tmp.inset(dp(gap * .6f) + k.press * dp(2), dp(gap) + k.press * dp(2));
      float rad = enter ? Math.min(tmp.width(), tmp.height()) / 2 : radius;
      boolean useGrad = kgrad && !enter && !fn(k.id);
      paint.setStyle(Paint.Style.FILL);
      paint.setShader(useGrad ? k.grad : null);
      paint.setColor(useGrad ? 0xFFFFFFFF : enter ? t[5] : fn(k.id) ? t[4] : t[2]);
      paint.setAlpha(glass && !enter ? 110 + (int) (k.press * 110) : 255);
      c.drawRoundRect(tmp, rad, rad, paint);
      paint.setShader(null);
      if (glass && k.sheen != null) {
        paint.setShader(k.sheen); paint.setColor(0xFFFFFFFF);
        c.drawRoundRect(tmp, rad, rad, paint); paint.setShader(null);
      } else if (k.press > 0) {
        paint.setColor(0xFF888888); paint.setAlpha((int) (k.press * 90)); c.drawRoundRect(tmp, rad, rad, paint);
      }
      if (outW > 0 || glass) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(outW > 0 ? outW : dp(1));
        paint.setColor(outW > 0 ? t[6] : 0x99FFFFFF);
        c.drawRoundRect(tmp, rad, rad, paint);
        paint.setStyle(Paint.Style.FILL);
      }
      String s = label(k.id);
      paint.setColor(enter ? 0xFF2A1A14 : t[3]);
      paint.setTextSize(Math.min(dp(s.length() > 1 ? 15 : 22), tmp.height() * .6f));
      c.drawText(s, tmp.centerX(), tmp.centerY() - (paint.ascent() + paint.descent()) / 2, paint);
      String ic = k.id.equals("SHIFT") ? (shift == 0 ? "shift" : "shiftfill") : k.id.equals("DEL") ? "del" : enter ? "enter" : k.id.equals("GLOBE") ? "globe" : null;
      if (ic != null) Icons.draw(c, ic, tmp.centerX(), tmp.centerY(), dp(9), paint.getColor());
      if (k.id.equals("SHIFT") && shift == 2) c.drawRect(tmp.centerX() - dp(7), tmp.centerY() + dp(11), tmp.centerX() + dp(7), tmp.centerY() + dp(13), paint);
      if (k.press > .3f && k.id.length() == 1 && anim) {
        float bw = dp(46), bh = dp(52);
        float bx = Math.max(0, Math.min(getWidth() - bw, tmp.centerX() - bw / 2)), by = Math.max(0, tmp.top - bh - dp(4));
        paint.setColor(t[4]); paint.setAlpha(255);
        c.drawRoundRect(bx, by, bx + bw, by + bh, dp(14), dp(14), paint);
        paint.setColor(t[3]); paint.setTextSize(dp(28));
        c.drawText(s, bx + bw / 2, by + bh / 2 - (paint.ascent() + paint.descent()) / 2, paint);
      }
    }
    if (!parts.isEmpty()) { drawParts(c); moving = true; }
    if (moving && !parts.isEmpty()) postInvalidateOnAnimation();
  }
  private void burst(Key k) {
    if (fx == 0 || parts.size() > 40) return;
    float cx = k.r.centerX(), cy = k.r.centerY();
    if (fx == 1) parts.add(new float[]{cx, cy, 0, 0, 1, 1, t[5] & 0xFFFFFF});
    else for (int i = 0; i < (fx == 3 ? 2 : 6); i++) {
      double a = RND.nextDouble() * Math.PI * 2;
      float sp = dp(1.5f) * (.5f + RND.nextFloat());
      parts.add(new float[]{cx, cy, (float) Math.cos(a) * sp, (float) Math.sin(a) * sp - (fx == 3 ? dp(1.5f) : 0), 1, fx,
          (fx == 3 ? 0xFFFF5C8A : fx == 4 ? 0xFFFFD60A : fx == 2 ? t[5] : CONFETTI[RND.nextInt(6)]) & 0xFFFFFF});
    }
    invalidate();
  }
  private void drawParts(Canvas c) {
    for (int i = parts.size() - 1; i >= 0; i--) {
      float[] q = parts.get(i);
      q[4] -= fx == 1 ? .06f : .045f;
      if (q[4] <= 0) { parts.remove(i); continue; }
      q[0] += q[2]; q[1] += q[3]; q[3] += fx == 3 ? -dp(.03f) : dp(.08f);
      paint.setColor(0xFF000000 | (int) q[6]); paint.setAlpha((int) (q[4] * 255));
      float s = dp(7) * q[4] + dp(2);
      if (q[5] == 1) {
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2));
        c.drawCircle(q[0], q[1], dp(8) + (1 - q[4]) * dp(46), paint);
      } else if (q[5] == 2) { paint.setStyle(Paint.Style.FILL); c.drawCircle(q[0], q[1], s * .6f, paint); }
      else if (q[5] == 5) { paint.setStyle(Paint.Style.FILL); c.drawRect(q[0], q[1], q[0] + s, q[1] + s * .6f, paint); }
      else {
        paint.setStyle(Paint.Style.FILL);
        path.reset();
        float x = q[0], y = q[1];
        if (q[5] == 3) {
          path.moveTo(x, y + s * .9f); path.cubicTo(x - s * 1.6f, y - s * .2f, x - s * .5f, y - s * 1.3f, x, y - s * .4f);
          path.cubicTo(x + s * .5f, y - s * 1.3f, x + s * 1.6f, y - s * .2f, x, y + s * .9f);
        } else {
          path.moveTo(x, y - s * 1.3f); path.quadTo(x, y, x + s * 1.3f, y); path.quadTo(x, y, x, y + s * 1.3f);
          path.quadTo(x, y, x - s * 1.3f, y); path.quadTo(x, y, x, y - s * 1.3f);
        }
        c.drawPath(path, paint);
      }
      paint.setStyle(Paint.Style.FILL);
    }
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
      down.put(id, k); k.press = anim ? 1 : 0; k.startX = e.getX(i); k.moved = false;
      if (vib) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
      if (snd) Sounds.play(k.id.equals("SPACE") ? .8f : k.id.equals("DEL") ? 1.25f : 1f);
      burst(k);
      boolean full = false;
      if (k.id.equals("DEL")) { out.key("DEL"); h.postDelayed(repeat, 350); }
      else if (k.id.equals("SHIFT")) {
        long now = SystemClock.uptimeMillis();
        shift = now - lastShift < 300 ? 2 : shift == 0 ? 1 : 0; lastShift = now; full = true;
      } else if (k.id.length() == 1) {
        out.key(label(k.id));
        if (shift == 1 && !symbols) { shift = 0; full = true; }
      }
      if (full) invalidate(); else dirty(k);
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
        dirty(k);
      }
      if (a == MotionEvent.ACTION_CANCEL) { down.clear(); h.removeCallbacks(repeat); }
    }
    return true;
  }
  void stop() { h.removeCallbacks(repeat); down.clear(); }
}
