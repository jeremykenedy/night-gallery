package com.jeremykenedy.nightgallery;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.opengl.GLSurfaceView;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextClock;
import java.util.Random;

public final class GallerySceneView extends GLSurfaceView {
  private final GalleryRenderer renderer;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private boolean running;
  private final int clockMode;
  private TextClock clock;
  private long previous;
  private final Runnable tick =
      new Runnable() {
        @Override
        public void run() {
          if (!running) return;
          long now = SystemClock.uptimeMillis();
          renderer.seconds += Math.min(.1f, Math.max(0, now - previous) * .001f);
          previous = now;
          if (clock != null) {
            clock.setTranslationX((float) (getWidth() * .34 * Math.sin(renderer.seconds * .061)));
            clock.setTranslationY((float) (getHeight() * .33 * Math.cos(renderer.seconds * .047)));
          }
          requestRender();
          handler.postDelayed(this, 33);
        }
      };

  public GallerySceneView(Context context) {
    super(context);
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    String[] values = new String[GalleryOptions.SCHEMA.length];
    for (int i = 0; i < values.length; i++)
      values[i] = prefs.getString(GalleryOptions.SCHEMA[i][0], GalleryOptions.SCHEMA[i][2]);
    GalleryOptions settings =
        new GalleryOptions(values, new Random(), prefs.getBoolean("randomize_all", false));
    clockMode = settings.clock;
    renderer = new GalleryRenderer(context, settings);
    setEGLContextClientVersion(2);
    setEGLConfigChooser(8, 8, 8, 0, 0, 0);
    setRenderer(renderer);
    setRenderMode(RENDERMODE_WHEN_DIRTY);
  }

  @Override
  protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
    super.onSizeChanged(width, height, oldWidth, oldHeight);
    if (width <= 0 || height <= 0) return;
    // Limit fragment work on TV GPUs while preserving the display aspect.
    float scale = Math.min(1f, 1280f / Math.max(width, height));
    getHolder().setFixedSize(Math.round(width * scale), Math.round(height * scale));
  }

  View content() {
    if (clockMode == 0) return this;
    FrameLayout panel = new FrameLayout(getContext());
    panel.addView(this);
    clock = new TextClock(getContext());
    String format = clockMode == 1 ? "h:mm a" : "HH:mm";
    clock.setFormat12Hour(format);
    clock.setFormat24Hour(format);
    clock.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 32);
    clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
    clock.setTextColor(0xeef5fbff);
    clock.setShadowLayer(8, 0, 2, 0xb0000000);
    clock.setSingleLine(true);
    clock.setGravity(Gravity.CENTER);
    clock.setMinEms(6);
    clock.setPadding(12, 12, 12, 12);
    panel.addView(clock, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
    return panel;
  }

  public void start() {
    if (running) return;
    running = true;
    previous = SystemClock.uptimeMillis();
    onResume();
    handler.post(tick);
  }

  public void stop() {
    if (!running) return;
    running = false;
    handler.removeCallbacks(tick);
    onPause();
  }

  public void release() {
    stop();
  }

  @Override
  protected void onDetachedFromWindow() {
    stop();
    super.onDetachedFromWindow();
  }
}
