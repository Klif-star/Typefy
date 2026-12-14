package com.typefy.app;
import java.util.*;
final class Words {
  static final Set<String> SET = new HashSet<>(Arrays.asList((
    "aku kamu saya dia kita kami mereka yang dan atau tapi karena kalau jika untuk dengan dari pada ini itu sini sana "
  + "apa siapa kapan dimana kenapa bagaimana berapa tidak bukan belum sudah sedang akan bisa harus mau ingin boleh jangan "
  + "bangun tidur makan minum mandi kerja sekolah belajar bermain pergi pulang datang jalan lari duduk berdiri lihat dengar "
  + "baca tulis bicara tanya jawab bantu tolong tunggu beli jual bayar kirim buat pakai cari dapat punya kasih ambil taruh "
  + "rumah kamar pintu meja kursi motor mobil uang harga pasar toko teman keluarga ibu ayah kakak adik anak orang guru "
  + "hari pagi siang sore malam besok kemarin sekarang nanti tadi minggu bulan tahun waktu jam menit "
  + "baik buruk bagus jelek besar kecil panjang pendek baru lama cepat lambat mudah susah senang sedih marah takut lapar haus "
  + "selamat terima kasih maaf halo semua banyak sedikit sekali sangat juga saja lagi masih pernah selalu sering "
  + "gue gua lu lo gak nggak enggak udah belom gimana kenapa banget bgt doang aja sih dong deh nih tuh kok yuk ayo "
  + "bucin mager gabut santuy baper kepo alay lebay anjay mantap kocak receh healing gemoy bestie nongkrong cuan "
  + "bagi bagian dengan dingin panas hujan cerah makasih sama beda benar salah bener").split(" ")));
  static String fix(String w) {
    String l = w.toLowerCase();
    if (l.length() < 4 || SET.contains(l)) return null;
    String best = null; int count = 0;
    for (String d : SET) if (near(l, d)) { best = d; count++; }
    if (count != 1) return null; // mirip 2 kata atau lebih: jangan diubah
    return Character.isUpperCase(w.charAt(0)) ? Character.toUpperCase(best.charAt(0)) + best.substring(1) : best;
  }
  // kurang 1 huruf, lebih 1 huruf, atau 2 huruf tertukar
  static boolean near(String a, String b) {
    int i = 0;
    while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) i++;
    if (b.length() == a.length() + 1) return a.substring(i).equals(b.substring(i + 1));
    if (a.length() == b.length() + 1) return b.substring(i).equals(a.substring(i + 1));
    return a.length() == b.length() && i + 1 < a.length() && a.charAt(i) == b.charAt(i + 1)
        && a.charAt(i + 1) == b.charAt(i) && a.substring(i + 2).equals(b.substring(i + 2));
  }
}
