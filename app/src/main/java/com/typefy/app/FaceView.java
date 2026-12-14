package com.typefy.app;
import android.content.Context;
import android.graphics.*;
import android.view.View;

public class FaceView extends View {
  static final int NORMAL = 0, BINGUNG = 1, PANIK = 2;
  int mood = NORMAL;
  boolean closed, canBlink = true;
  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  final Runnable blink = new Runnable() {
    public void run() {
      closed = !closed && canBlink; invalidate();
      postDelayed(this, closed ? 150 : 3000);
    }
  };
  final Runnable calm = () -> setMood(NORMAL);
  FaceView(Context c) { super(c); }
  void setMood(int m) { mood = m; invalidate(); }
  void flash(int m) { setMood(m); removeCallbacks(calm); postDelayed(calm, 1200); }
  @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); postDelayed(blink, 3000); }
  @Override protected void onDetachedFromWindow() { removeCallbacks(blink); removeCallbacks(calm); super.onDetachedFromWindow(); }
  @Override protected void onDraw(Canvas c) {
    float s = Math.min(getWidth(), getHeight()) / 100f;
    c.scale(s, s);
    p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFD60A); c.drawCircle(50, 50, 46, p);
    p.setColor(0xFF222222); p.setStrokeWidth(7); p.setStrokeCap(Paint.Cap.ROUND);
    if (closed) {
      c.drawLine(26, 40, 40, 40, p); c.drawLine(60, 40, 74, 40, p);
    } else {
      c.drawCircle(33, 40, mood == PANIK ? 10 : 7, p);
      c.drawCircle(67, 40, mood == BINGUNG ? 4 : mood == PANIK ? 10 : 7, p);
    }
    if (mood == PANIK) c.drawOval(38, 58, 62, 84, p);
    p.setStyle(Paint.Style.STROKE);
    if (mood == NORMAL) c.drawArc(28, 40, 72, 76, 20, 140, false, p);
    if (mood == BINGUNG) { c.drawLine(34, 70, 66, 63, p); c.drawLine(58, 22, 76, 17, p); }
  }
}
