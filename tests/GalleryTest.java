package com.jeremykenedy.nightgallery;

import java.util.Arrays;
import java.util.Random;

public final class GalleryTest {
  private static void check(boolean condition) {
    if (!condition) throw new AssertionError();
  }

  public static void main(String[] args) {
    String[] values = new String[GalleryOptions.SCHEMA.length];
    for (int row = 0; row < values.length; row++) values[row] = GalleryOptions.SCHEMA[row][2];
    GalleryOptions defaults = new GalleryOptions(values, new Random(1), false);
    check(
        defaults.palette == 0
            && defaults.scene == 0
            && defaults.interval == 45
            && defaults.clock == 0
            && defaults.speed == 1
            && defaults.brightness == 1);
    check(!GalleryOptions.supported(null, "random"));
    check(!GalleryOptions.supported("palette", null));
    check(!GalleryOptions.supported("palette", "invalid"));
    check(!GalleryOptions.supported("randomize_all", "random"));
    check(GalleryOptions.supported("randomize_all", "true"));
    check(GalleryOptions.supported("randomize_all", "false"));
    for (int row = 0; row < values.length; row++) {
      String[] spec = GalleryOptions.SCHEMA[row];
      check(GalleryOptions.row(spec[0]) == row);
      for (int option = 3; option < spec.length; option++) {
        values[row] = spec[option];
        check(GalleryOptions.supported(spec[0], values[row]));
        GalleryOptions resolved = new GalleryOptions(values, new Random(1), false);
        check(resolved.speed > 0 && resolved.brightness > 0);
      }
      values[row] = null;
      GalleryOptions fallback = new GalleryOptions(values, new Random(1), false);
      check(fallback.speed > 0);
      values[row] = spec[2];
      check(GalleryOptions.supported(spec[0], "random"));
    }
    check(
        defaults.sceneAt(0) == 0
            && defaults.sceneAt(45) == 1
            && defaults.sceneAt(90) == 2
            && defaults.sceneAt(135) == 0);
    check(
        defaults.fadeAt(42) == 0
            && defaults.fadeAt(43.5f) == .5f
            && defaults.fadeAt(44.99f) > .99f
            && defaults.fadeAt(45) == 0);
    values[1] = "dunes";
    values[5] = "24h";
    GalleryOptions fixed = new GalleryOptions(values, new Random(2), false);
    check(
        fixed.sceneAt(44) == 2
            && fixed.sceneAt(90) == 2
            && fixed.fadeAt(44) == 0
            && fixed.clock == 2);
    Arrays.fill(values, "random");

    boolean slow = false, fast = false;
    for (int seed = 0; seed < 100; seed++) {
      GalleryOptions opts = new GalleryOptions(values, new Random(seed * 73), seed % 2 == 0);
      check(opts.palette >= 0 && opts.palette <= 2 && opts.scene >= 0 && opts.scene <= 3);
      slow |= opts.speed < 1;
      fast |= opts.speed > 1;
    }
    check(slow && fast);
    values[0] = "invalid";
    check(new GalleryOptions(values, new Random(5), false).palette == 0);
  }
}
