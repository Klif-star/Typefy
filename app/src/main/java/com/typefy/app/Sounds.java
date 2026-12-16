package com.typefy.app;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

final class Sounds {
  static final String[] NAMES = {"Klik", "Tek", "Pop", "Gelembung", "Bel", "Kayu", "Drum", "Piano C", "Piano E", "Piano G",
    "Laser", "Retro", "Retro 2", "Tetes air", "Mesin ketik", "Plastik", "Kayu tipis", "Boing", "Ting", "Gesek"};
  // jenis (0 sinus, 1 kotak, 2 derau), frekuensi awal, frekuensi akhir, durasi ms, peluruhan
  private static final double[][] D = {{2, 0, 0, 18, 30}, {0, 1800, 1800, 20, 25}, {0, 600, 200, 45, 20}, {0, 300, 900, 70, 12}, {0, 1200, 1250, 220, 12},
    {0, 420, 380, 35, 45}, {0, 180, 60, 90, 18}, {0, 523, 523, 160, 16}, {0, 659, 659, 160, 16}, {0, 784, 784, 160, 16},
    {0, 1500, 300, 70, 14}, {1, 880, 880, 35, 25}, {1, 440, 440, 45, 20}, {0, 1200, 500, 40, 30}, {2, 0, 0, 40, 18},
    {2, 0, 0, 12, 60}, {0, 900, 900, 22, 40}, {0, 250, 450, 90, 12}, {0, 2000, 2000, 120, 18}, {2, 0, 0, 55, 22}};
  private static SoundPool pool;
  private static int id, current = -1;
  private static boolean loaded;
  static float vol = .7f;

  static void init(Context c, int index) {
    if (index == current && pool != null) return;
    if (pool != null) pool.release();
    loaded = false; current = index;
    pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
    pool.setOnLoadCompleteListener((sp, sid, st) -> loaded = true);
    File f = new File(c.getCacheDir(), "snd" + index + ".wav");
    if (!f.exists()) write(f, D[index]);
    id = pool.load(f.getPath(), 1);
  }
  static void play(float rate) { if (pool != null && loaded) pool.play(id, vol, vol, 1, 0, rate); }

  private static void write(File f, double[] d) {
    int sr = 22050, n = (int) (sr * d[3] / 1000);
    ByteBuffer bb = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN);
    bb.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
        .putInt(sr).putInt(sr * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(n * 2);
    double ph = 0;
    Random r = new Random(7);
    for (int i = 0; i < n; i++) {
      double t = (double) i / n, fr = d[1] + (d[2] - d[1]) * t, env = Math.exp(-d[4] * t) * Math.min(1, i / 40.0);
      ph += 2 * Math.PI * fr / sr;
      double v = d[0] == 2 ? r.nextDouble() * 2 - 1 : d[0] == 1 ? Math.signum(Math.sin(ph)) * .6 : Math.sin(ph) + .3 * Math.sin(2 * ph);
      bb.putShort((short) (v * env * .6 * 32767));
    }
    try (FileOutputStream o = new FileOutputStream(f)) { o.write(bb.array()); } catch (Exception e) { f.delete(); }
  }
}
