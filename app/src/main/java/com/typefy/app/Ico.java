package com.typefy.app;
import android.content.Context;
import android.graphics.*;
import android.view.*;

public class Ico extends View {
  private final String name, label;
  private final int fg, bg;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  Ico(Context c, String n, int fg, int bg) { this(c, n, fg, bg, null); }
  Ico(Context c, String n, int fg, int bg, String label) {
    super(c); name = n; this.fg = fg; this.bg = bg; this.label = label;
    setOnTouchListener((v, e) -> {
      if (e.getAction() == MotionEvent.ACTION_DOWN) v.animate().scaleX(.82f).scaleY(.82f).setDuration(80);
      else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) v.animate().scaleX(1).scaleY(1).setDuration(160);
      return false;
    });
  }
  @Override protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
    if (bg != 0) { p.setColor(bg); float in = h * .08f; c.drawRoundRect(in, in, w - in, h - in, h, h, p); }
    if (label == null) Icons.draw(c, name, w / 2, h / 2, Math.min(w, h) * .27f, fg);
    else {
      Icons.draw(c, name, w / 2, h * .36f, h * .2f, fg);
      p.setColor(fg); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(d * 8.5f);
      c.drawText(label, w / 2, h * .9f, p);
    }
  }
}
