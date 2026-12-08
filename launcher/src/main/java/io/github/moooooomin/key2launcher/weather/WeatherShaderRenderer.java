package io.github.moooooomin.key2launcher.weather;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RecordingCanvas;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.os.Build;
import android.util.Log;

import androidx.annotation.RequiresApi;

import io.github.moooooomin.key2launcher.R;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Draws the realistic weather scene with the AGSL shader in {@code res/raw/weather.agsl}
 * (Android 13+). The shader is rendered into a smaller offscreen layer and scaled up, which keeps
 * the GPU cost reasonable on the KEY2's Adreno 512; {@link #setQuality} picks the layer size.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
final class WeatherShaderRenderer {

    /** Per-scene shader inputs: cloud cover, storm darkness, rain, glass drops, snow, fog. Same as the PC preview presets. */
    private static float[] preset(WeatherState.Scene scene) {
        switch (scene) {
            case CLEAR:   return new float[] {0.12f, 0.00f, 0.00f, 0.00f, 0f, 0.00f};
            case PARTLY:  return new float[] {0.48f, 0.00f, 0.00f, 0.00f, 0f, 0.00f};
            case CLOUDY:  return new float[] {0.86f, 0.15f, 0.00f, 0.00f, 0f, 0.00f};
            case FOG:     return new float[] {0.70f, 0.05f, 0.00f, 0.00f, 0f, 0.85f};
            case DRIZZLE: return new float[] {0.86f, 0.25f, 0.45f, 0.65f, 0f, 0.10f};
            case RAIN:    return new float[] {0.95f, 0.45f, 1.00f, 1.00f, 0f, 0.15f};
            case SNOW:    return new float[] {0.92f, 0.38f, 0.00f, 0.00f, 1f, 0.15f};
            case THUNDER: default:
                          return new float[] {1.00f, 0.70f, 1.00f, 0.90f, 0f, 0.10f};
        }
    }

    /** How often the slow part (sky, clouds, fog) is redrawn when something fast moves over it. */
    private static final long SKY_FRAME_MS = 100;
    /** The slow part is soft (clouds, fog), so it is drawn at a lower resolution than the drops and the wiper. */
    private static final float SKY_SCALE = 0.7f;

    // Two copies of the same shader: one for each pass, so each recording keeps its own uniforms.
    private final RuntimeShader shader, fastShader;
    private final Paint paint = new Paint(), fastPaint = new Paint();
    private final RenderNode layer = new RenderNode("weather"), fastLayer = new RenderNode("weatherFast");
    private float quality = 0.5f;
    private float detail = 0.5f;
    private long skyDrawnMs = -1;
    private String skyKey = "";

    private WeatherShaderRenderer(String source) {
        // Two programs made from the one source, each with its pass fixed: the compiler then drops
        // what that pass never draws. Each is smaller and compiles faster on the GPU (the first draw
        // after an update compiles them, which held up the main thread long enough for an ANR), and
        // they can be compiled in separate frames (see setStage).
        shader = new RuntimeShader(specialize(source, "1.0"));
        fastShader = new RuntimeShader(specialize(source, "2.0"));
        paint.setShader(shader);
        fastPaint.setShader(fastShader);
        layer.setUseCompositingLayer(true, null);
        fastLayer.setUseCompositingLayer(true, null);
    }

    private static String specialize(String source, String pass) {
        String decl = "uniform float uPass;";
        if (!source.contains(decl)) throw new IllegalArgumentException("weather.agsl: no uPass uniform");
        return source.replace(decl, "const float uPass = " + pass + ";");
    }

    /** Which programs may be drawn: 1 = the slow layer only (the fast one isn't compiled yet), 2 = both. */
    private int stage = 2;
    /** The fast program has been drawn once (so it is compiled), even if no scene needed it yet. */
    private boolean fastWarmed;

    void setStage(int stage) {
        this.stage = stage;
    }

    /** Returns null if the shader can't be used on this device; callers then fall back to the Canvas renderer. */
    static WeatherShaderRenderer create(Context context) {
        // Debug builds only: a weather.agsl pushed to the app's files folder replaces the built-in
        // one, so the shader can be tuned on the phone without reinstalling.
        if ((context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            File dir = context.getExternalFilesDir(null);
            File override = dir == null ? null : new File(dir, "weather.agsl");
            if (override != null && override.isFile()) {
                try (InputStream in = new FileInputStream(override)) {
                    return new WeatherShaderRenderer(read(in));
                } catch (Exception | LinkageError e) {
                    Log.w("WeatherShader", "pushed weather.agsl failed, using the built-in one", e);
                }
            }
        }
        try (InputStream in = context.getResources().openRawResource(R.raw.weather)) {
            return new WeatherShaderRenderer(read(in));
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private static String read(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0) {
            out.write(buffer, 0, n);
        }
        return out.toString(StandardCharsets.UTF_8.name());
    }

    /** Snow: seconds since the breath on the glass (-1 = none), its middle (uv) and what is drawn in it. */
    private float breath = -1f, breathX, breathY, breathKind;

    void setBreath(float seconds, float x, float y, float kind) {
        breath = seconds;
        breathX = x;
        breathY = y;
        breathKind = kind;
    }

    /** Rainbow after rain (0..1, 0 = none) and spring petals (0..1, 0 = none). */
    private float rainbow, petals;

    /** A rainbow after rain, 0..1 (it doesn't move: drawn with the sky). */
    void setRainbow(float amount) {
        rainbow = amount;
    }

    /** Cherry blossom petals drifting by, 0..1 (they move: drawn every frame in the fast pass). */
    void setPetals(float amount) {
        petals = amount;
    }

    /** Fraction of the screen resolution the shader runs at (0.35 .. 1); lower quality also uses fewer noise octaves. */
    void setQuality(float quality) {
        this.quality = Math.max(0.2f, Math.min(1f, quality));
        detail = this.quality >= 0.6f ? 1f : this.quality >= 0.42f ? 0.5f : 0f;
    }

    /** {@code night} 0..1 and {@code twilight} 0..1 come from the sun times; {@code haze} / {@code hazeTint} from the air quality. */
    void draw(Canvas canvas, int width, int height, WeatherState.Scene scene, float night, float twilight, float haze, float hazeTint,
              float timeSeconds, float strength, float flash, float bolt, float flashX, float flashY,
              float skyAlpha, boolean effects, float wiper) {
        boolean hardware = canvas.isHardwareAccelerated();
        boolean scaled = hardware && quality < 0.999f;
        int w = scaled ? Math.max(1, Math.round(width * quality)) : width;
        int h = scaled ? Math.max(1, Math.round(height * quality)) : height;
        float[] p = preset(scene);
        boolean fast = p[2] > 0f || p[3] > 0f || p[4] > 0f || petals > 0f;   // rain, water on the glass (and its wiper), snow, petals
        boolean drawFast = stage >= 2 && (fast || !fastWarmed);   // (once even without fast effects: compile it now)
        if (!hardware) {
            // Software canvas (tests, previews): both layers straight onto it.
            setUniforms(shader, w, h, p, night, twilight, haze, hazeTint, timeSeconds, strength, flash, bolt, flashX, flashY, skyAlpha, effects, wiper);
            paint.setShader(shader);
            canvas.drawPaint(paint);
            if (drawFast) {
                setUniforms(fastShader, w, h, p, night, twilight, haze, hazeTint, timeSeconds, strength, flash, bolt, flashX, flashY, skyAlpha, effects, wiper);
                fastPaint.setShader(fastShader);
                canvas.drawPaint(fastPaint);
            }
            return;
        }
        if (!fast) {
            // Nothing fast: the slow program alone, every frame (the clouds drift).
            skyDrawnMs = -1;
            setUniforms(shader, w, h, p, night, twilight, haze, hazeTint, timeSeconds, strength, flash, bolt, flashX, flashY, skyAlpha, effects, wiper);
            paint.setShader(shader);
            record(layer, paint, w, h);
            drawScaled(canvas, layer, width, height, w, h);
            if (drawFast) {
                setUniforms(fastShader, w, h, p, night, twilight, haze, hazeTint, timeSeconds, strength, flash, bolt, flashX, flashY, skyAlpha, effects, wiper);
                fastPaint.setShader(fastShader);
                record(fastLayer, fastPaint, w, h);
                drawScaled(canvas, fastLayer, width, height, w, h);
                fastWarmed = true;
            }
            return;
        }
        // Two layers. The sky, clouds, fog, a rainbow and the drops resting on the glass change slowly:
        // draw them a few times a second (smaller) and keep the result; only the rain streaks, the running
        // drops, the snowfall, petals and the moving wiper are drawn every frame, on top. On the KEY2 this
        // takes a rainy sky from ~17 to ~27 fps, and rain over the wallpaper from a busy GPU to a light load.
        long now = android.os.SystemClock.uptimeMillis();
        int sw = Math.max(1, Math.round(w * SKY_SCALE)), sh = Math.max(1, Math.round(h * SKY_SCALE));
        // Inputs that change the sky (rounded: the light changes a little every frame around sunset).
        String key = scene.name() + '/' + w + 'x' + h + '/' + Math.round(night * 40) + '/' + Math.round(twilight * 40) + '/'
                + Math.round(haze * 40) + '/' + Math.round(hazeTint * 40) + '/' + detail + '/' + Math.round(skyAlpha * 40) + '/'
                + effects + '/' + (wiper >= 0f) + '/' + Math.round(rainbow * 40);
        if (skyDrawnMs < 0 || now - skyDrawnMs >= SKY_FRAME_MS || !key.equals(skyKey)) {
            skyDrawnMs = now;
            skyKey = key;
            setUniforms(shader, sw, sh, p, night, twilight, haze, hazeTint, timeSeconds, strength, 0f, 0f, flashX, flashY,
                    skyAlpha, effects, wiper);
            paint.setShader(shader);
            record(layer, paint, sw, sh);
        }
        drawScaled(canvas, layer, width, height, sw, sh);
        if (drawFast) {
            setUniforms(fastShader, w, h, p, night, twilight, haze, hazeTint, timeSeconds, strength, flash, bolt, flashX, flashY,
                    skyAlpha, effects, wiper);
            fastPaint.setShader(fastShader);
            record(fastLayer, fastPaint, w, h);
            drawScaled(canvas, fastLayer, width, height, w, h);
            fastWarmed = true;
        }
    }

    private void setUniforms(RuntimeShader s, int w, int h, float[] p, float night, float twilight, float haze, float hazeTint,
                             float timeSeconds, float strength, float flash, float bolt, float flashX, float flashY,
                             float skyAlpha, boolean effects, float wiper) {
        s.setFloatUniform("uResolution", w, h);
        s.setFloatUniform("uTime", timeSeconds);
        s.setFloatUniform("uNight", night);
        s.setFloatUniform("uTwilight", twilight);
        s.setFloatUniform("uHaze", haze);
        s.setFloatUniform("uHazeTint", hazeTint);
        s.setFloatUniform("uCloud", p[0]);
        s.setFloatUniform("uDark", p[1]);
        s.setFloatUniform("uRain", p[2]);
        s.setFloatUniform("uGlass", p[3]);
        s.setFloatUniform("uSnow", p[4]);
        s.setFloatUniform("uFog", p[5]);
        s.setFloatUniform("uFlash", flash);
        s.setFloatUniform("uBolt", bolt);
        s.setFloatUniform("uFlashPos", flashX, flashY);
        s.setFloatUniform("uDetail", detail);
        s.setFloatUniform("uSkyAlpha", skyAlpha);
        s.setFloatUniform("uEffects", effects ? 1f : 0f);
        s.setFloatUniform("uWiper", wiper);
        s.setFloatUniform("uStrength", strength);
        s.setFloatUniform("uSun", WeatherSceneView.SUN_X, WeatherSceneView.SUN_Y);
        s.setFloatUniform("uBreath", breath);
        s.setFloatUniform("uBreathPos", breathX, breathY);
        s.setFloatUniform("uBreathKind", breathKind);
        s.setFloatUniform("uRainbow", rainbow);
        s.setFloatUniform("uPetals", petals);
    }

    private static void record(RenderNode node, Paint paint, int w, int h) {
        node.setPosition(0, 0, w, h);
        RecordingCanvas recording = node.beginRecording(w, h);
        recording.drawPaint(paint);
        node.endRecording();
    }

    private static void drawScaled(Canvas canvas, RenderNode node, int width, int height, int w, int h) {
        canvas.save();
        canvas.scale(width / (float) w, height / (float) h);
        canvas.drawRenderNode(node);
        canvas.restore();
    }
}
