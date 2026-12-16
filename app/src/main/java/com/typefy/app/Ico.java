package com.typefy.app;
import android.content.Context;
import android.graphics.*;
import android.view.*;

public class Ico extends View {
  private final String name;
  private final int fg, bg;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  Ico(Context c, String n, int fg, int bg) {
    super(c); name = n; this.fg = fg; this.bg = bg;
    setOnTouchListener((v, e) -> {
      if (e.getAction() == MotionEvent.ACTION_DOWN) v.animate().scaleX(.82f).scaleY(.82f).setDuration(80);
      else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) v.animate().scaleX(1).scaleY(1).setDuration(160);
      return false;
    });
  }
  @Override protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight();
    if (bg != 0) { p.setColor(bg); float in = h * .08f; c.drawRoundRect(in, in, w - in, h - in, h, h, p); }
    Icons.draw(c, name, w / 2, h / 2, Math.min(w, h) * .27f, fg);
  }
}
