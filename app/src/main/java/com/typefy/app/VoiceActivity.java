package com.typefy.app;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;
import java.util.ArrayList;

public class VoiceActivity extends Activity {
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID");
    try { startActivityForResult(i, 1); }
    catch (Exception e) { Toast.makeText(this, "Pengenal suara tidak tersedia", Toast.LENGTH_SHORT).show(); finish(); }
  }
  @Override protected void onActivityResult(int req, int res, Intent d) {
    if (res == RESULT_OK && d != null) {
      ArrayList<String> r = d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
      if (r != null && !r.isEmpty()) Keyboard.pending = r.get(0);
    }
    finish();
  }
}
