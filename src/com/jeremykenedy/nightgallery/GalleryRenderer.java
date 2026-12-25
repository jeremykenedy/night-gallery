package com.jeremykenedy.nightgallery;

import static android.opengl.GLES20.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import java.io.*;
import java.nio.*;
import java.util.Random;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

final class GalleryRenderer implements GLSurfaceView.Renderer {
  private final Context context;
  private final GalleryOptions options;
  volatile float seconds;
  private int program, timeLocation, sceneLocation, lightProgram, lightTime;
  private int width, height;
  private final int[] buffers = new int[2];
  private FloatBuffer vertices;

  GalleryRenderer(Context context, GalleryOptions options) {
    this.context = context;
    this.options = options;
  }

  private int shader(int type, String file) {
    try (InputStream stream = context.getAssets().open(file)) {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      byte[] chunk = new byte[4096];
      for (int n; (n = stream.read(chunk)) != -1; ) bytes.write(chunk, 0, n);
      int shader = glCreateShader(type);
      glShaderSource(shader, bytes.toString("UTF-8"));
      glCompileShader(shader);
      int[] status = new int[1];
      glGetShaderiv(shader, GL_COMPILE_STATUS, status, 0);
      if (status[0] == 0) throw new IllegalStateException(file + " " + glGetShaderInfoLog(shader));
      return shader;
    } catch (IOException e) {
      throw new IllegalStateException(file, e);
    }
  }

  private int link(String fragment) {
    int p = glCreateProgram();
    int vs = shader(GL_VERTEX_SHADER, "scene.vert"), fs = shader(GL_FRAGMENT_SHADER, fragment);
    glAttachShader(p, vs);
    glAttachShader(p, fs);
    glBindAttribLocation(p, 0, "grid");
    glLinkProgram(p);
    glDeleteShader(vs);
    glDeleteShader(fs);
    int[] status = new int[1];
    glGetProgramiv(p, GL_LINK_STATUS, status, 0);
    if (status[0] == 0) throw new IllegalStateException(glGetProgramInfoLog(p));
    glUseProgram(p);
    glUniform1f(glGetUniformLocation(p, "brightness"), options.brightness);
    glUniform1f(glGetUniformLocation(p, "palette"), options.palette);
    return p;
  }

  @Override
  public void onSurfaceCreated(GL10 gl, EGLConfig config) {
    program = link("scene.frag");
    glEnableVertexAttribArray(0);
    glClearColor(.003f, .005f, .014f, 1);
    vertices = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
    vertices.put(new float[] {0, 0, 1, 0, 0, 1, 1, 1}).position(0);
    int[] texture = new int[1];
    glGenTextures(1, texture, 0);
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, texture[0]);
    byte[] noise = new byte[256 * 256 * 4];
    new Random(4137).nextBytes(noise);
    ByteBuffer data = ByteBuffer.allocateDirect(noise.length);
    data.put(noise).rewind();
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 256, 256, 0, GL_RGBA, GL_UNSIGNED_BYTE, data);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glGenerateMipmap(GL_TEXTURE_2D);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
    glUniform1i(glGetUniformLocation(program, "noiseTex"), 0);
    // The seamless map packs soft, warped and ridged fractal noise into RGB.
    try (InputStream file = context.getAssets().open("turbulence.jpg")) {
      Bitmap textureMap = BitmapFactory.decodeStream(file);
      glGenTextures(1, texture, 0);
      glActiveTexture(GL_TEXTURE1);
      glBindTexture(GL_TEXTURE_2D, texture[0]);
      GLUtils.texImage2D(GL_TEXTURE_2D, 0, textureMap, 0);
      textureMap.recycle();
      glGenerateMipmap(GL_TEXTURE_2D);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
      glUniform1i(glGetUniformLocation(program, "field"), 1);
      glActiveTexture(GL_TEXTURE0);
    } catch (IOException error) {
      throw new IllegalStateException(error);
    }
    timeLocation = glGetUniformLocation(program, "t");
    sceneLocation = glGetUniformLocation(program, "scene");
    glUniform1i(glGetUniformLocation(program, "terrain"), 2);
    glUniform1i(glGetUniformLocation(program, "curtains"), 3);
    glGenFramebuffers(2, buffers, 0);
    attachment(0, 1280, 432);
    attachment(1, 640, 224);
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    lightProgram = link("lights.frag");
    glUniform1i(glGetUniformLocation(lightProgram, "field"), 1);
    lightTime = glGetUniformLocation(lightProgram, "t");
    glUseProgram(program);
  }

  private void attachment(int i, int w, int h) {
    int[] texture = new int[1];
    glGenTextures(1, texture, 0);
    glActiveTexture(GL_TEXTURE2 + i);
    glBindTexture(GL_TEXTURE_2D, texture[0]);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
    glBindFramebuffer(GL_FRAMEBUFFER, buffers[i]);
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture[0], 0);
    if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE)
      throw new IllegalStateException("Offscreen target unavailable");
  }

  @Override
  public void onSurfaceChanged(GL10 gl, int w, int h) {
    width = w;
    height = h;
    // The mountains are fixed. Only update the light curtains over them each frame.
    int landscape = link("ridge.frag");
    glUniform1i(glGetUniformLocation(landscape, "field"), 1);
    glUniform1f(glGetUniformLocation(landscape, "aspect"), (float) w / h);
    glBindFramebuffer(GL_FRAMEBUFFER, buffers[0]);
    glViewport(0, 0, 1280, 432);
    glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, vertices);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    glDeleteProgram(landscape);
    glUseProgram(lightProgram);
    glUniform1f(glGetUniformLocation(lightProgram, "aspect"), (float) w / h);
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    glUseProgram(program);
    glViewport(0, 0, w, h);
    glUniform2f(glGetUniformLocation(program, "resolution"), w, h);
  }

  @Override
  public void onDrawFrame(GL10 gl) {
    float now = seconds;
    glUniform1f(timeLocation, now * options.speed);
    glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, vertices);
    int current = options.sceneAt(now);
    float weight = options.fadeAt(now);
    if (current == 0 || (current == 2 && weight > 0)) {
      glBindFramebuffer(GL_FRAMEBUFFER, buffers[1]);
      glViewport(0, 0, 640, 224);
      glUseProgram(lightProgram);
      glUniform1f(lightTime, now * options.speed);
      glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
      glBindFramebuffer(GL_FRAMEBUFFER, 0);
      glUseProgram(program);
      glViewport(0, 0, width, height);
    }
    draw(current);
    if (weight > 0) {
      glEnable(GL_BLEND);
      glBlendFunc(GL_CONSTANT_ALPHA, GL_ONE_MINUS_CONSTANT_ALPHA);
      glBlendColor(0, 0, 0, weight);
      draw((current + 1) % 3);
      glDisable(GL_BLEND);
    }
  }

  private void draw(int scene) {
    glUniform1f(sceneLocation, scene);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
  }
}
