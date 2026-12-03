package io.github.moooooomin.key2launcher.weather;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/**
 * Animated weather behind the home screen: sky, sun/moon and stars, drifting clouds, rain with
 * drops on the glass, snow, fog, and lightning.
 *
 * <p>When the home screen appears, {@link #playIntro()} runs the effects at full strength for a few
 * seconds, then they settle to a softer idle level at a lower frame rate. Nothing is drawn or
 * scheduled while the view is not visible, so it costs no battery while another app is open.
 */
public class WeatherSceneView extends View {

    private static final long INTRO_MS = 3500;
    private static final float IDLE_STRENGTH = 0.55f;
    private static final long IDLE_FRAME_MS = 50; // ~20 fps after the intro

    private final Random rnd = new Random(7);
    private final float dp;

    private WeatherState.Scene scene = WeatherState.Scene.CLEAR;
    private boolean night;
    private boolean drawSky = true;
    private boolean animate = true;
    private boolean shown;
    private boolean built;
    private long lastFrameMs;
    private long introStartMs = -1;
    private float time;

    private final Paint skyPaint = new Paint();
    private final Paint topScrim = new Paint();
    private final Paint bottomScrim = new Paint();

    private final Paint sunPaint = paint(0xFFFFDB6E);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rayPaint = stroke(0xCCFFF3C4, 3);
    private final Paint moonPaint = paint(0xFFF3EFE0);
    private final Path moonPath = new Path();
    private final Path cut = new Path();
    private float sunX, sunY, sunR;

    private final Paint starPaint = paint(0xFFFFFFFF);
    private float[] starX = new float[0], starY = new float[0], starPhase = new float[0], starSize = new float[0];

    private final Paint cloudPaint = paint(0xFFFFFFFF);
    private float[] cloudX = new float[0], cloudY = new float[0], cloudScale = new float[0], cloudSpeed = new float[0];

    private final Paint rainPaint = stroke(0x99DDEBFF, 1.6f);
    private final Paint snowPaint = paint(0xFFFFFFFF);
    private float[] px = new float[0], py = new float[0], pSpeed = new float[0], pLen = new float[0], pPhase = new float[0];

    private final Paint dropPaint = paint(0x2EFFFFFF);
    private final Paint dropHighlight = paint(0x80FFFFFF);
    private float[] dropX = new float[0], dropY = new float[0], dropR = new float[0], dropLife = new float[0], dropSlide = new float[0];

    private final Paint fogPaint = paint(0xFFFFFFFF);
    private final float[] fogX = new float[4];

    private final Paint flashPaint = paint(0xFFFFFFFF);
    private final Paint boltPaint = stroke(0xFFFFFFFF, 3);
    private final Paint boltGlow = stroke(0x66CFE0FF, 10);
    private final Path bolt = new Path();
    private float flash;
    private float boltAlpha;
    private float nextBoltIn = 2.5f;

    public WeatherSceneView(Context context) {
        super(context);
        dp = context.getResources().getDisplayMetrics().density;
        rainPaint.setStrokeWidth(1.6f * dp);
        rayPaint.setStrokeWidth(3 * dp);
        boltPaint.setStrokeWidth(3 * dp);
        boltGlow.setStrokeWidth(10 * dp);
        boltPaint.setStrokeJoin(Paint.Join.ROUND);
        boltGlow.setStrokeJoin(Paint.Join.ROUND);
    }

    private static Paint paint(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    private static Paint stroke(int color, float width) {
        Paint p = paint(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        return p;
    }

    /** Sets what to show. Rebuilds particles only when something changed. */
    public void setWeather(WeatherState.Scene scene, boolean night) {
        if (built && scene == this.scene && night == this.night) {
            return;
        }
        this.scene = scene;
        this.night = night;
        rebuild();
        invalidate();
    }

    /** Off: only effects (rain, snow, ...) over the wallpaper. */
    public void setDrawSky(boolean drawSky) {
        this.drawSky = drawSky;
        invalidate();
    }

    /** Off: draw a still frame (battery saver). */
    public void setAnimate(boolean animate) {
        this.animate = animate;
        kick();
    }

    /** Full-strength effects for a few seconds, e.g. each time the home screen is shown. */
    public void playIntro() {
        introStartMs = SystemClock.uptimeMillis();
        lastFrameMs = 0;
        kick();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        shown = isVisible;
        kick();
    }

    @Override
    protected void onDetachedFromWindow() {
        shown = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuild();
    }

    private void kick() {
        lastFrameMs = 0;
        invalidate();
    }

    private float strength(long now) {
        if (introStartMs < 0) {
            return IDLE_STRENGTH;
        }
        float p = (now - introStartMs) / (float) INTRO_MS;
        if (p >= 1f) {
            introStartMs = -1;
            return IDLE_STRENGTH;
        }
        // Hold full strength, then ease down during the last 40%.
        float fade = p < 0.6f ? 0f : (p - 0.6f) / 0.4f;
        fade = fade * fade * (3 - 2 * fade);
        return 1f - (1f - IDLE_STRENGTH) * fade;
    }

    // ----- Build -----

    private void rebuild() {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        built = true;
        buildSky(w, h);
        sunR = w * 0.075f;
        sunX = w * 0.78f;
        sunY = h * 0.17f;
        glowPaint.setShader(new RadialGradient(sunX, sunY, sunR * 3.4f,
                night ? new int[] {0x40F3EFE0, 0x00F3EFE0} : new int[] {0x70FFE9A8, 0x00FFE9A8}, null, Shader.TileMode.CLAMP));
        moonPath.reset();
        moonPath.addCircle(sunX, sunY, sunR * 0.85f, Path.Direction.CW);
        cut.reset();
        cut.addCircle(sunX + sunR * 0.42f, sunY - sunR * 0.22f, sunR * 0.78f, Path.Direction.CW);
        moonPath.op(cut, Path.Op.DIFFERENCE);

        int stars = night && (scene == WeatherState.Scene.CLEAR || scene == WeatherState.Scene.PARTLY) ? 70 : 0;
        starX = new float[stars]; starY = new float[stars]; starPhase = new float[stars]; starSize = new float[stars];
        for (int i = 0; i < stars; i++) {
            starX[i] = rnd.nextFloat() * w;
            starY[i] = rnd.nextFloat() * h * 0.6f;
            starPhase[i] = rnd.nextFloat() * 6.28f;
            starSize[i] = (0.6f + rnd.nextFloat() * 1.2f) * dp;
        }

        int clouds;
        switch (scene) {
            case PARTLY: clouds = 3; break;
            case CLOUDY: case RAIN: clouds = 6; break;
            case THUNDER: clouds = 7; break;
            case DRIZZLE: case SNOW: clouds = 5; break;
            case FOG: clouds = 3; break;
            default: clouds = 0;
        }
        cloudX = new float[clouds]; cloudY = new float[clouds]; cloudScale = new float[clouds]; cloudSpeed = new float[clouds];
        for (int i = 0; i < clouds; i++) {
            cloudScale[i] = (0.8f + rnd.nextFloat() * 0.9f) * 38 * dp;
            cloudX[i] = rnd.nextFloat() * (w + 6 * cloudScale[i]) - 3 * cloudScale[i];
            cloudY[i] = h * (0.06f + rnd.nextFloat() * 0.36f);
            cloudSpeed[i] = (6 + rnd.nextFloat() * 16) * dp;
        }

        int particles;
        switch (scene) {
            case RAIN: particles = 150; break;
            case THUNDER: particles = 170; break;
            case DRIZZLE: particles = 70; break;
            case SNOW: particles = 110; break;
            default: particles = 0;
        }
        px = new float[particles]; py = new float[particles]; pSpeed = new float[particles]; pLen = new float[particles]; pPhase = new float[particles];
        boolean snow = scene == WeatherState.Scene.SNOW;
        boolean drizzle = scene == WeatherState.Scene.DRIZZLE;
        for (int i = 0; i < particles; i++) {
            px[i] = rnd.nextFloat() * w * 1.1f - w * 0.05f;
            py[i] = rnd.nextFloat() * h;
            if (snow) {
                pSpeed[i] = (40 + rnd.nextFloat() * 70) * dp;
                pLen[i] = (1.5f + rnd.nextFloat() * 3f) * dp; // radius
            } else {
                pSpeed[i] = (drizzle ? 380 + rnd.nextFloat() * 220 : 900 + rnd.nextFloat() * 500) * dp / 2.5f;
                pLen[i] = (drizzle ? 8 + rnd.nextFloat() * 8 : 18 + rnd.nextFloat() * 16) * dp;
            }
            pPhase[i] = rnd.nextFloat() * 6.28f;
        }

        boolean wet = scene == WeatherState.Scene.RAIN || scene == WeatherState.Scene.DRIZZLE || scene == WeatherState.Scene.THUNDER;
        int drops = wet ? 16 : 0;
        dropX = new float[drops]; dropY = new float[drops]; dropR = new float[drops]; dropLife = new float[drops]; dropSlide = new float[drops];
        for (int i = 0; i < drops; i++) {
            respawnDrop(i, w, h);
            dropLife[i] = rnd.nextFloat();
        }

        for (int i = 0; i < fogX.length; i++) {
            fogX[i] = rnd.nextFloat() * w;
        }
    }

    private void respawnDrop(int i, int w, int h) {
        dropX[i] = rnd.nextFloat() * w;
        dropY[i] = rnd.nextFloat() * h * 0.85f;
        dropR[i] = (3 + rnd.nextFloat() * 6) * dp;
        dropLife[i] = 0f;
        dropSlide[i] = 0f;
    }

    private void buildSky(int w, int h) {
        int top, bottom;
        switch (scene) {
            case CLEAR:   top = night ? 0xFF0B1630 : 0xFF3D8BE0; bottom = night ? 0xFF23365C : 0xFF9CD0F7; break;
            case PARTLY:  top = night ? 0xFF101B33 : 0xFF4F8FCF; bottom = night ? 0xFF2A3A58 : 0xFFA9CBE8; break;
            case CLOUDY:  top = night ? 0xFF1B2129 : 0xFF6D7D8E; bottom = night ? 0xFF3A434E : 0xFFAAB5C0; break;
            case FOG:     top = night ? 0xFF23282D : 0xFF8C949B; bottom = night ? 0xFF4A5157 : 0xFFC3C8CC; break;
            case SNOW:    top = night ? 0xFF1E2633 : 0xFF8796A8; bottom = night ? 0xFF4A5568 : 0xFFD5DDE6; break;
            case THUNDER: top = night ? 0xFF0C1016 : 0xFF2C3440; bottom = night ? 0xFF252C35 : 0xFF56606C; break;
            default:      top = night ? 0xFF141A21 : 0xFF46525F; bottom = night ? 0xFF2D3640 : 0xFF7D8A96; break;
        }
        skyPaint.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        topScrim.setShader(new LinearGradient(0, 0, 0, h * 0.28f, 0x40000000, 0x00000000, Shader.TileMode.CLAMP));
        bottomScrim.setShader(new LinearGradient(0, h * 0.55f, 0, h, 0x00000000, 0x73000000, Shader.TileMode.CLAMP));
    }

    // ----- Draw -----

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMs == 0 ? 0.016f : Math.min(0.05f, (now - lastFrameMs) / 1000f);
        lastFrameMs = now;
        if (!animate) {
            dt = 0f;
        }
        time += dt;
        float k = strength(now);

        if (drawSky) {
            canvas.drawRect(0, 0, w, h, skyPaint);
        }
        switch (scene) {
            case CLEAR:
                drawStars(canvas, k);
                drawSunOrMoon(canvas, k, dt);
                break;
            case PARTLY:
                drawStars(canvas, k);
                drawSunOrMoon(canvas, k, dt);
                drawClouds(canvas, k, dt, w);
                break;
            case CLOUDY:
                drawClouds(canvas, k, dt, w);
                break;
            case FOG:
                drawClouds(canvas, k * 0.6f, dt, w);
                drawFog(canvas, k, dt, w, h);
                break;
            case SNOW:
                drawClouds(canvas, k, dt, w);
                drawSnow(canvas, k, dt, w, h);
                break;
            case THUNDER:
                drawClouds(canvas, k, dt, w);
                drawRain(canvas, k, dt, w, h);
                drawLightning(canvas, k, dt, w, h);
                drawDrops(canvas, k, dt, w, h);
                break;
            default: // RAIN, DRIZZLE
                drawClouds(canvas, k, dt, w);
                drawRain(canvas, k, dt, w, h);
                drawDrops(canvas, k, dt, w, h);
                break;
        }
        canvas.drawRect(0, 0, w, h * 0.28f, topScrim);
        canvas.drawRect(0, h * 0.55f, w, h, bottomScrim);

        if (shown && animate) {
            if (introStartMs >= 0) {
                postInvalidateOnAnimation();
            } else {
                postInvalidateDelayed(IDLE_FRAME_MS);
            }
        }
    }

    private void drawSunOrMoon(Canvas c, float k, float dt) {
        int a = (int) (255 * Math.min(1f, 0.55f + k * 0.45f));
        glowPaint.setAlpha(a);
        c.drawCircle(sunX, sunY, sunR * 3.4f, glowPaint);
        if (night) {
            moonPaint.setAlpha(a);
            c.drawPath(moonPath, moonPaint);
            return;
        }
        rayPaint.setAlpha((int) (200 * k));
        float base = time * 0.14f;
        for (int i = 0; i < 12; i++) {
            double angle = base + i * Math.PI / 6;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            float r1 = sunR * 1.3f, r2 = sunR * (1.75f + 0.12f * (float) Math.sin(time * 2 + i));
            c.drawLine(sunX + cos * r1, sunY + sin * r1, sunX + cos * r2, sunY + sin * r2, rayPaint);
        }
        sunPaint.setAlpha(a);
        c.drawCircle(sunX, sunY, sunR, sunPaint);
    }

    private void drawStars(Canvas c, float k) {
        for (int i = 0; i < starX.length; i++) {
            float twinkle = 0.35f + 0.65f * Math.abs((float) Math.sin(starPhase[i] + time * 1.3f));
            starPaint.setAlpha((int) (255 * twinkle * (0.5f + 0.5f * k)));
            c.drawCircle(starX[i], starY[i], starSize[i], starPaint);
        }
    }

    private void drawClouds(Canvas c, float k, float dt, int w) {
        int color;
        switch (scene) {
            case PARTLY: color = night ? 0xA6A7B1BF : 0xF2FFFFFF; break;
            case CLOUDY: case FOG: case SNOW: color = night ? 0x998A96A6 : 0xE6D3DAE2; break;
            default: color = night ? 0x99606A78 : 0xE68E99A6; break; // rain, thunder
        }
        cloudPaint.setColor(color);
        cloudPaint.setAlpha((int) (Color_alpha(color) * (0.6f + 0.4f * k)));
        for (int i = 0; i < cloudX.length; i++) {
            float s = cloudScale[i];
            cloudX[i] += cloudSpeed[i] * dt * (0.5f + 0.5f * k);
            if (cloudX[i] - 3 * s > w) {
                cloudX[i] = -3 * s;
            }
            float x = cloudX[i], y = cloudY[i];
            c.drawCircle(x, y, s, cloudPaint);
            c.drawCircle(x - s * 1.1f, y + s * 0.35f, s * 0.75f, cloudPaint);
            c.drawCircle(x + s * 1.15f, y + s * 0.4f, s * 0.7f, cloudPaint);
            c.drawCircle(x + s * 0.45f, y - s * 0.45f, s * 0.8f, cloudPaint);
            c.drawRoundRect(x - s * 1.8f, y + s * 0.1f, x + s * 1.85f, y + s * 1.05f, s * 0.5f, s * 0.5f, cloudPaint);
        }
    }

    private static int Color_alpha(int color) {
        return color >>> 24;
    }

    private void drawRain(Canvas c, float k, float dt, int w, int h) {
        boolean drizzle = scene == WeatherState.Scene.DRIZZLE;
        rainPaint.setStrokeWidth((drizzle ? 1.1f : 1.6f) * dp);
        rainPaint.setAlpha((int) (170 * (0.45f + 0.55f * k)));
        float speedScale = 0.55f + 0.45f * k;
        for (int i = 0; i < px.length; i++) {
            float step = pSpeed[i] * dt * speedScale;
            py[i] += step;
            px[i] += step * 0.16f;
            if (py[i] - pLen[i] > h) {
                py[i] = -pLen[i] * (1 + rnd.nextFloat());
                px[i] = rnd.nextFloat() * w * 1.1f - w * 0.1f;
            }
            c.drawLine(px[i], py[i], px[i] - pLen[i] * 0.16f, py[i] - pLen[i], rainPaint);
        }
    }

    private void drawDrops(Canvas c, float k, float dt, int w, int h) {
        for (int i = 0; i < dropX.length; i++) {
            if (dropSlide[i] > 0f) {
                dropSlide[i] += 160 * dp * dt;
                dropY[i] += dropSlide[i] * dt;
                if (dropY[i] - dropR[i] > h) {
                    respawnDrop(i, w, h);
                }
            } else {
                dropLife[i] = Math.min(1f, dropLife[i] + dt * 0.35f);
                if (dropLife[i] >= 1f && rnd.nextFloat() < dt * 0.25f) {
                    dropSlide[i] = 20 * dp;
                }
            }
            float a = dropLife[i] * (0.5f + 0.5f * k);
            dropPaint.setAlpha((int) (46 * a));
            dropHighlight.setAlpha((int) (128 * a));
            c.drawCircle(dropX[i], dropY[i], dropR[i], dropPaint);
            c.drawCircle(dropX[i] - dropR[i] * 0.3f, dropY[i] - dropR[i] * 0.3f, dropR[i] * 0.3f, dropHighlight);
        }
    }

    private void drawSnow(Canvas c, float k, float dt, int w, int h) {
        float speedScale = 0.5f + 0.5f * k;
        for (int i = 0; i < px.length; i++) {
            py[i] += pSpeed[i] * dt * speedScale;
            if (py[i] - pLen[i] > h) {
                py[i] = -pLen[i];
                px[i] = rnd.nextFloat() * w;
            }
            float x = px[i] + (float) Math.sin(time * 0.9f + pPhase[i]) * 14 * dp;
            snowPaint.setAlpha((int) (255 * (0.55f + 0.4f * k) * (0.6f + 0.4f * (pLen[i] / (4.5f * dp)))));
            c.drawCircle(x, py[i], pLen[i], snowPaint);
        }
    }

    private void drawFog(Canvas c, float k, float dt, int w, int h) {
        fogPaint.setAlpha((int) (30 * (0.6f + 0.4f * k)));
        for (int i = 0; i < fogX.length; i++) {
            fogX[i] += (8 + i * 4) * dp * dt * (i % 2 == 0 ? 1 : -1);
            if (fogX[i] > w * 1.5f) fogX[i] = -w * 0.5f;
            if (fogX[i] < -w * 0.5f) fogX[i] = w * 1.5f;
            float y = h * (0.32f + i * 0.15f);
            for (int j = -1; j <= 1; j++) {
                float cx = fogX[i] + j * w * 0.9f;
                c.drawOval(cx - w * 0.7f, y - h * 0.06f, cx + w * 0.7f, y + h * 0.06f, fogPaint);
                c.drawOval(cx - w * 0.5f, y - h * 0.035f, cx + w * 0.5f, y + h * 0.035f, fogPaint);
            }
        }
    }

    private void drawLightning(Canvas c, float k, float dt, int w, int h) {
        nextBoltIn -= dt;
        if (nextBoltIn <= 0f) {
            nextBoltIn = 4f + rnd.nextFloat() * 6f;
            flash = 1f;
            boltAlpha = 1f;
            bolt.reset();
            float x = w * (0.2f + rnd.nextFloat() * 0.6f), y = 0;
            bolt.moveTo(x, y);
            for (int i = 0; i < 8; i++) {
                x += (rnd.nextFloat() - 0.5f) * 60 * dp;
                y += h * 0.07f;
                bolt.lineTo(x, y);
            }
        }
        if (flash > 0f) {
            flashPaint.setAlpha((int) (140 * flash * k));
            c.drawRect(0, 0, w, h, flashPaint);
            flash = Math.max(0f, flash - dt * 2.2f);
        }
        if (boltAlpha > 0f) {
            boltGlow.setAlpha((int) (102 * boltAlpha * k));
            boltPaint.setAlpha((int) (255 * boltAlpha * k));
            c.drawPath(bolt, boltGlow);
            c.drawPath(bolt, boltPaint);
            boltAlpha = Math.max(0f, boltAlpha - dt * 3f);
        }
    }
}
