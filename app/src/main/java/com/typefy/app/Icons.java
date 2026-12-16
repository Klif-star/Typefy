package com.typefy.app;
import android.graphics.*;
final class Icons {
  private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static final Path A = new Path();
  static void draw(Canvas c, String n, float x, float y, float r, int col) {
    Paint p = P;
    p.setColor(col); p.setStrokeWidth(r * .22f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
    p.setStyle(Paint.Style.STROKE);
    Path a = A; a.reset();
    switch (n) {
      case "grid":
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 4; i++) {
          float l = x + (i % 2 == 0 ? -r : r * .1f), t = y + (i < 2 ? -r : r * .1f);
          c.drawRoundRect(l, t, l + r * .9f, t + r * .9f, r * .3f, r * .3f, p);
        }
        break;
      case "chevron": a.moveTo(x - r * .6f, y - r * .3f); a.lineTo(x, y + r * .3f); a.lineTo(x + r * .6f, y - r * .3f); c.drawPath(a, p); break;
      case "back": a.moveTo(x + r * .3f, y - r * .7f); a.lineTo(x - r * .4f, y); a.lineTo(x + r * .3f, y + r * .7f); c.drawPath(a, p); break;
      case "emoji":
        c.drawCircle(x, y, r, p);
        c.drawArc(x - r * .5f, y - r * .5f, x + r * .5f, y + r * .5f, 25, 130, false, p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x - r * .35f, y - r * .3f, r * .12f, p); c.drawCircle(x + r * .35f, y - r * .3f, r * .12f, p);
        break;
      case "clip":
        c.drawRoundRect(x - r * .7f, y - r * .8f, x + r * .7f, y + r, r * .2f, r * .2f, p);
        c.drawLine(x - r * .35f, y, x + r * .35f, y, p); c.drawLine(x - r * .35f, y + r * .4f, x + r * .35f, y + r * .4f, p);
        p.setStyle(Paint.Style.FILL);
        c.drawRoundRect(x - r * .35f, y - r * 1.05f, x + r * .35f, y - r * .55f, r * .15f, r * .15f, p);
        break;
      case "translate":
        c.drawRoundRect(x - r, y - r * .9f, x + r * .25f, y + r * .3f, r * .25f, r * .25f, p);
        c.drawRoundRect(x - r * .25f, y - r * .3f, x + r, y + r * .9f, r * .25f, r * .25f, p);
        break;
      case "gear":
        c.drawCircle(x, y, r * .4f, p);
        for (int i = 0; i < 8; i++) {
          float cs = (float) Math.cos(i * Math.PI / 4), sn = (float) Math.sin(i * Math.PI / 4);
          c.drawLine(x + cs * r * .65f, y + sn * r * .65f, x + cs * r, y + sn * r, p);
        }
        break;
      case "sliders":
        for (int i = 0; i < 3; i++) {
          float yy = y + (i - 1) * r * .7f;
          p.setStyle(Paint.Style.STROKE); c.drawLine(x - r, yy, x + r, yy, p);
          p.setStyle(Paint.Style.FILL); c.drawCircle(x + (i - 1) * r * .5f, yy, r * .24f, p);
        }
        break;
      case "palette":
        c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x - r * .4f, y - r * .2f, r * .13f, p); c.drawCircle(x, y - r * .5f, r * .13f, p); c.drawCircle(x + r * .4f, y - r * .2f, r * .13f, p);
        break;
      case "mic":
        c.drawRoundRect(x - r * .35f, y - r, x + r * .35f, y + r * .25f, r * .35f, r * .35f, p);
        c.drawArc(x - r * .7f, y - r * .5f, x + r * .7f, y + r * .7f, 0, 180, false, p);
        c.drawLine(x, y + r * .7f, x, y + r, p);
        break;
      case "globe":
        c.drawCircle(x, y, r, p); c.drawOval(x - r * .45f, y - r, x + r * .45f, y + r, p); c.drawLine(x - r, y, x + r, y, p);
        break;
      case "enter":
        a.moveTo(x + r * .8f, y - r * .7f); a.lineTo(x + r * .8f, y + r * .1f); a.lineTo(x - r * .8f, y + r * .1f); c.drawPath(a, p);
        a.reset(); a.moveTo(x - r * .2f, y - r * .5f); a.lineTo(x - r * .8f, y + r * .1f); a.lineTo(x - r * .2f, y + r * .7f); c.drawPath(a, p);
        break;
      case "del":
        a.moveTo(x - r, y); a.lineTo(x - r * .4f, y - r * .7f); a.lineTo(x + r, y - r * .7f); a.lineTo(x + r, y + r * .7f); a.lineTo(x - r * .4f, y + r * .7f); a.close();
        c.drawPath(a, p);
        c.drawLine(x + r * .05f, y - r * .25f, x + r * .6f, y + r * .25f, p); c.drawLine(x + r * .6f, y - r * .25f, x + r * .05f, y + r * .25f, p);
        break;
      case "shift": case "shiftfill":
        a.moveTo(x, y - r); a.lineTo(x + r, y); a.lineTo(x + r * .5f, y); a.lineTo(x + r * .5f, y + r * .7f);
        a.lineTo(x - r * .5f, y + r * .7f); a.lineTo(x - r * .5f, y); a.lineTo(x - r, y); a.close();
        if (n.equals("shiftfill")) p.setStyle(Paint.Style.FILL);
        c.drawPath(a, p);
        break;
      case "swap":
        c.drawLine(x - r, y - r * .4f, x + r, y - r * .4f, p); c.drawLine(x + r * .5f, y - r * .9f, x + r, y - r * .4f, p); c.drawLine(x + r * .5f, y + r * .1f, x + r, y - r * .4f, p);
        c.drawLine(x + r, y + r * .4f, x - r, y + r * .4f, p); c.drawLine(x - r * .5f, y - r * .1f, x - r, y + r * .4f, p); c.drawLine(x - r * .5f, y + r * .9f, x - r, y + r * .4f, p);
        break;
      case "speaker":
        a.moveTo(x - r, y - r * .3f); a.lineTo(x - r * .4f, y - r * .3f); a.lineTo(x + r * .2f, y - r * .8f); a.lineTo(x + r * .2f, y + r * .8f); a.lineTo(x - r * .4f, y + r * .3f); a.lineTo(x - r, y + r * .3f); a.close();
        c.drawPath(a, p); c.drawArc(x - r * .1f, y - r * .55f, x + r * .85f, y + r * .55f, -50, 100, false, p);
        break;
      default: break;
    }
  }
}
