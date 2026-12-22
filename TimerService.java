package com.growth365.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class TimerService extends Service {
  private static final String CHANNEL = "growth365_focus";
  private static final int NOTIFICATION_ID = 365;
  private String task = "Focus session";
  private long elapsedMillis = 0;
  private long baseElapsedMillis = 0;
  private long startedAt = 0;
  private boolean running = true;
  private WindowManager windowManager;
  private View bubble;
  private TextView timerText;
  private final Handler handler = new Handler();
  private final Runnable ticker = new Runnable() {
    @Override public void run() {
      if (bubble != null) timerText.setText(format(currentElapsed()));
      if (running) handler.postDelayed(this, 1000);
    }
  };

  @Override public void onCreate() {
    super.onCreate();
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel channel = new NotificationChannel(CHANNEL, "GROWTH 365 focus timer", NotificationManager.IMPORTANCE_LOW);
      channel.setDescription("Shows your active focus session");
      getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
    windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
  }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent == null) return START_NOT_STICKY;
    String action = intent.getAction();
    if ("stop".equals(action)) {
      handler.removeCallbacks(ticker); removeBubble(); stopForeground(true); stopSelf(); return START_NOT_STICKY;
    }
    String incomingTask = intent.getStringExtra("task");
    if (incomingTask != null && !incomingTask.trim().isEmpty()) task = incomingTask;
    baseElapsedMillis = Math.max(0, intent.getLongExtra("elapsed", 0)) * 1000L;
    running = "start".equals(action);
    startedAt = running ? System.currentTimeMillis() : 0;
    elapsedMillis = baseElapsedMillis;
    startForeground(NOTIFICATION_ID, buildNotification());
    showOrUpdateBubble();
    handler.removeCallbacks(ticker);
    if (running) handler.post(ticker);
    return START_STICKY;
  }

  private long currentElapsed() { return baseElapsedMillis + (running ? System.currentTimeMillis() - startedAt : 0); }

  private void showOrUpdateBubble() {
    if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return;
    if (bubble != null) { timerText.setText(format(currentElapsed())); return; }
    LinearLayout pill = new LinearLayout(this);
    pill.setOrientation(LinearLayout.HORIZONTAL); pill.setGravity(Gravity.CENTER_VERTICAL);
    pill.setPadding(dp(14), dp(9), dp(14), dp(9)); pill.setBackgroundColor(Color.rgb(25, 35, 48));
    TextView dot = new TextView(this); dot.setText("●"); dot.setTextColor(Color.rgb(90, 220, 150)); dot.setTextSize(10); dot.setPadding(0,0,dp(7),0);
    timerText = new TextView(this); timerText.setTextColor(Color.WHITE); timerText.setTextSize(14); timerText.setTypeface(Typeface.DEFAULT, Typeface.BOLD); timerText.setText(format(currentElapsed()));
    pill.addView(dot); pill.addView(timerText);
    pill.setOnClickListener(v -> { Intent open = new Intent(this, MainActivity.class); open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(open); });
    final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT);
    lp.gravity = Gravity.TOP | Gravity.END; lp.x = dp(12); lp.y = dp(90);
    pill.setOnTouchListener(new View.OnTouchListener() {
      float downX, downY; int startX, startY; boolean moved;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) { downX=e.getRawX(); downY=e.getRawY(); startX=lp.x; startY=lp.y; moved=false; return true; }
        if (e.getAction() == MotionEvent.ACTION_MOVE) { int dx=(int)(downX-e.getRawX()); int dy=(int)(e.getRawY()-downY); if (Math.abs(dx)+Math.abs(dy)>8) moved=true; lp.x=Math.max(0,startX+dx); lp.y=Math.max(0,startY+dy); try { windowManager.updateViewLayout(bubble,lp); } catch(Exception ignored) {} return true; }
        if (e.getAction() == MotionEvent.ACTION_UP) { if (!moved) { Intent open=new Intent(TimerService.this,MainActivity.class); open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(open); } return true; }
        return true;
      }
    });
    try { windowManager.addView(pill, lp); bubble = pill; } catch (Exception ignored) { bubble = null; }
  }

  private void removeBubble() { if (bubble != null) { try { windowManager.removeView(bubble); } catch (Exception ignored) {} bubble=null; timerText=null; } }
  private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

  private Notification buildNotification() {
    long baseTime = System.currentTimeMillis() - currentElapsed();
    Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
    builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
      .setContentTitle(running ? "GROWTH 365 · Focus running" : "GROWTH 365 · Focus paused")
      .setContentText(task).setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_SERVICE);
    if (running) { if (Build.VERSION.SDK_INT >= 24) builder.setUsesChronometer(true); builder.setWhen(baseTime); }
    else { if (Build.VERSION.SDK_INT >= 24) builder.setUsesChronometer(false); builder.setSubText("Elapsed: " + format(currentElapsed())); }
    Intent open = new Intent(this, MainActivity.class);
    PendingIntent pending = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    builder.setContentIntent(pending); return builder.build();
  }

  private String format(long millis) {
    long seconds = millis / 1000;
    return String.format(java.util.Locale.getDefault(), "%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60);
  }
  @Override public void onDestroy() { handler.removeCallbacks(ticker); removeBubble(); super.onDestroy(); }
  @Override public IBinder onBind(Intent intent) { return null; }
}
