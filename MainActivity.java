package com.growth365.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
  private static final int FILE_CHOOSER_REQUEST = 42;
  private WebView web;
  private ValueCallback<Uri[]> fileCallback;
  private String lastTask = "Focus session";
  private long lastElapsed = 0;
  private String lastAction = "stop";

  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
    }
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.getSettings().setAllowFileAccess(true);
    web.setWebViewClient(new WebViewClient());
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        fileCallback = callback;
        Intent intent = params.createIntent();
        try { startActivityForResult(intent, FILE_CHOOSER_REQUEST); }
        catch (Exception e) { fileCallback = null; return false; }
        return true;
      }
    });
    web.addJavascriptInterface(new NativeTimerBridge(), "Growth365Native");
    setContentView(web);
    // Bundle the tracker inside the APK so the native timer bridge does not depend on a separate website deployment.
    web.loadUrl("file:///android_asset/growth365/index.html");
  }

  @Override protected void onResume() {
    super.onResume();
    if (Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(this) && !"stop".equals(lastAction)) {
      startTimerService(lastAction, lastTask, lastElapsed);
    }
  }

  private void startTimerService(String action, String task, long elapsedSeconds) {
    Intent intent = new Intent(this, TimerService.class);
    intent.setAction(action); intent.putExtra("task", task); intent.putExtra("elapsed", elapsedSeconds);
    if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent); else startService(intent);
  }

  private class NativeTimerBridge {
    @JavascriptInterface public void timerUpdate(String action, String task, long elapsedSeconds) {
      lastAction = action; lastTask = task == null ? "Focus session" : task; lastElapsed = elapsedSeconds;
      if ("stop".equals(action)) {
        Intent intent = new Intent(MainActivity.this, TimerService.class);
        intent.setAction("stop"); stopService(intent);
      } else {
        startTimerService(action, lastTask, elapsedSeconds);
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(MainActivity.this)) {
          Intent settings = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
          settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          startActivity(settings);
        }
      }
    }
  }

  @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == FILE_CHOOSER_REQUEST && fileCallback != null) {
      Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
      fileCallback.onReceiveValue(results);
      fileCallback = null;
    }
  }

  @Override public void onBackPressed() {
    if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
  }
}
