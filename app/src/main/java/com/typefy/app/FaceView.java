package com.typefy.app;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

public class FaceView extends View {
  static final int NORMAL = 0, BINGUNG = 1, PANIK = 2, SENANG = 3, KAGET = 4, CINTA = 5, TIDUR = 6;
  boolean canBlink = true;
  private int mood;
  private float confused, panic, bounce;
  private long until, last = SystemClock.uptimeMillis();
  private final long born = SystemClock.uptimeMillis();
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  FaceView(Context c) { super(c); }
  void flash(int m) { mood = m; last = SystemClock.uptimeMillis(); until = last + 1200; bounce = 1; invalidate(); }
  private void box(Canvas c, float l, float t, float r, float b, float rad, int color) {
    p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawRoundRect(l, t, r, b, rad, rad, p);
  }
  @Override protected void onDraw(Canvas c) {
    long now = SystemClock.uptimeMillis();
    if (now > until) mood = now - last > 15000 ? TIDUR : NORMAL;
    confused += ((mood == BINGUNG ? 1 : 0) - confused) * .18f;
    panic += ((mood == PANIK ? 1 : 0) - panic) * .18f;
    bounce *= .86f;
    float s = Math.min(getWidth() / 120f, getHeight() / 90f);
    c.translate(getWidth() / 2f, getHeight() / 2f);
    c.scale(s * (1 + bounce * .08f), s * (1 - bounce * .08f));
    c.rotate(8 - confused * 16 + panic * (float) Math.sin(now / 30.0) * 5);
    c.translate(-60, -45);
    box(c, 1, 11, 119, 84, 22, Color.WHITE);
    box(c, 5, 15, 115, 80, 18, 0xFF1D1D21);
    for (int i = 0; i < 2; i++) {
      box(c, 14 + i * 14, 45, 25 + i * 14, 55, 3, 0xFF55545B);
      box(c, 83 + i * 14, 45, 94 + i * 14, 55, 3, 0xFF55545B);
    }
    for (int i = 0; i < 6; i++) box(c, 14 + i * 15.7f, 58, 27 + i * 15.7f, 67, 3, 0xFF55545B);
    box(c, 32, 70, 88, 76, 3, 0xFF55545B);
    float phase = (now - born) % 3200;
    float open = canBlink && phase < 180 ? Math.abs(phase - 90) / 90 : 1;
    p.setColor(Color.WHITE); p.setStrokeWidth(5); p.setStrokeCap(Paint.Cap.ROUND);
    for (int x = 40; x <= 80; x += 40) {
      p.setStyle(Paint.Style.STROKE);
      if (mood == CINTA) { p.setStyle(Paint.Style.FILL); p.setColor(0xFFFF5C8A); c.drawCircle(x - 3, 30, 4.5f, p); c.drawCircle(x + 3, 30, 4.5f, p); Path h = new Path(); h.moveTo(x - 7.5f, 31); h.lineTo(x, 41); h.lineTo(x + 7.5f, 31); c.drawPath(h, p); p.setColor(Color.WHITE); }
      else if (mood == TIDUR) c.drawLine(x - 8, 34, x + 8, 34, p);
      else if (mood == KAGET) { p.setStyle(Paint.Style.FILL); c.drawCircle(x, 30, 6, p); }
      else if (mood == SENANG && x == 80) { c.drawLine(x - 8, 26, x + 7, 32, p); c.drawLine(x + 7, 32, x - 8, 38, p); }
      else if (panic > .5f) { p.setStyle(Paint.Style.FILL); c.drawCircle(x, 30, 7 * Math.max(open, .15f), p); }
      else c.drawArc(x - 9, 36 - 12 * open, x + 9, 36 + 6 * open, 190, 160, false, p);
    }
    p.setStyle(Paint.Style.FILL);
    if (mood == KAGET) c.drawCircle(60, 46, 7, p);
    else if (mood == TIDUR) c.drawCircle(60, 45, 4, p);
    else if (panic > .5f) c.drawOval(52, 38, 68, 56, p);
    else if (confused > .5f) { p.setStrokeWidth(4); c.drawLine(51, 47, 69, 42, p); }
    else c.drawArc(48, 27, 72, 53, 0, 180, true, p);
    boolean busy = bounce > .01f || Math.abs((mood == BINGUNG ? 1 : 0) - confused) > .02f || Math.abs((mood == PANIK ? 1 : 0) - panic) > .02f || mood == PANIK || (canBlink && phase < 180);
    if (busy) postInvalidateOnAnimation();
    else {
      long wait = canBlink ? (long) (3200 - phase) : 3000;
      if (until > now) wait = Math.min(wait, until - now);
      postInvalidateDelayed(Math.max(wait, 16));
    }
  }
}
