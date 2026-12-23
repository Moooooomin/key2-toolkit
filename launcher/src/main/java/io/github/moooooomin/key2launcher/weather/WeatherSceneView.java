package io.github.moooooomin.key2launcher.weather;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/**
 * Animated weather behind the home screen: sky, sun/moon and stars, drifting clouds, rain with
 * drops on the glass, snow, fog, and lightning; a rainbow after rain and cherry blossom petals in
 * spring (shader only).
 *
 * <p>On Android 13+ the scene is drawn by a realistic GPU shader ({@link WeatherShaderRenderer});
 * older devices, or the "effects only over the wallpaper" mode, use the Canvas drawing below.
 *
 * <p>When the home screen appears, {@link #playIntro()} runs the effects at full strength for a few
 * seconds, then they settle to a softer idle level at a lower frame rate. Nothing is drawn or
 * scheduled while the view is not visible, so it costs no battery while another app is open.
 */
public class WeatherSceneView extends View {

    private static final long INTRO_MS = 3500;
    private static final long BRIEF_FADE_MS = 1200;

    /** How the weather is shown: only effects over the wallpaper, the weather sky, or the sky for a moment then the wallpaper. */
    public static final int MODE_EFFECTS = 0, MODE_SKY = 1, MODE_BRIEF = 2;
    private static final float IDLE_STRENGTH = 0.55f;
    private static final long IDLE_FRAME_MS = 50; // ~20 fps after the intro
    private static final long HOST_FRAME_MS = 33; // a wallpaper: 30 fps at most
    private static final long CALM_FRAME_MS = 66; // a calm sky (no rain, snow or wiper): ~15 fps
    /** Rain on the glass: a wiper sweeps it this long after the intro starts; the drops are back after WIPER_MS. */
    private static final long WIPER_DELAY_MS = 600, WIPER_SWEEP_MS = 2200, WIPER_MS = 7000;
    /**
     * Over the wallpaper the rain keeps falling, so the wiper comes back now and then, at uneven
     * gaps like a car's intermittent wiper (counted from when the drops are back, WIPER_MS after a
     * sweep). The first sweep after the sky has faded comes soon, so it is seen.
     */
    private static final long WIPE_AGAIN_FIRST_MS = 1000, WIPE_AGAIN_FIRST_SPREAD_MS = 1500,
            WIPE_AGAIN_MS = 4000, WIPE_AGAIN_SPREAD_MS = 8000;
    /**
     * Snow: someone breathes on the cold glass and draws a little face in the mist, which then dries
     * (the shader's BREATH_* times: all over in BREATH_MS, the finger done by BREATH_DRAWN_MS). Each
     * time the weather is shown, and over the wallpaper again now and then.
     */
    private static final long BREATH_DELAY_MS = 1100, BREATH_MS = 8600, BREATH_DRAWN_MS = 3500,
            BREATH_AGAIN_MS = 18000, BREATH_AGAIN_SPREAD_MS = 20000;

    private final Random rnd = new Random(7);
    private final float dp;

    private WeatherState.Scene scene = WeatherState.Scene.CLEAR;
    private boolean night;
    private int mode = MODE_SKY;
    private boolean briefKeepsEffects;
    /** When the sky was last shown in {@link #MODE_BRIEF}; -1 once it has faded out. */
    private long briefStartMs = -1;
    private boolean animate = true;
    private boolean powerSave;
    private boolean shown;
    private boolean built;
    private long lastFrameMs;
    private long introStartMs = -1;
    private boolean wiperEnabled = true;
    /** Today's sunrise / sunset (epoch ms, 0 = unknown): the sky goes through dusk and the blue hour live. */
    private long sunrise, sunset;
    private float haze, hazeTint;
    private boolean scrimsEnabled = true;
    /** Frame cap while animating at full speed; 0 = the display's rate. */
    private int maxFps;
    /** Settings preview: a fixed night / twilight instead of the clock (NaN = use the clock). */
    private float overrideNight = Float.NaN, overrideTwilight = Float.NaN;
    /** When the current wiper sweep starts; -1 = none. */
    private long wiperStartMs = -1;
    /** When the wiper comes back over the wallpaper; -1 = not planned yet. */
    private long nextWipeMs = -1;
    /** The last sweep was over the wallpaper (not over the weather sky). */
    private boolean lastWipeOverWallpaper;
    private boolean breathEnabled = true;
    /** When the current breath on the glass starts (-1 = none), and the next one over the wallpaper. */
    private long breathStartMs = -1, nextBreathMs = -1;
    /** Where the breath is (uv) and what the finger draws: 0 "^_^", 1 "^^", 2 a heart; -1 = none yet. */
    private float breathX = 0.5f, breathY = 0.45f, breathKind = -1f;
    /** Spring petals: the setting, a debug override, and whether today is in the blossom season. */
    private boolean petalsEnabled = true, petalsForced, petalSeason;
    /** When the rain stopped (epoch ms, 0 = not lately), for the rainbow; and a debug override. */
    private long rainEndedAt;
    private boolean rainbowForced;
    private float time;

    private final Paint skyPaint = new Paint();
    /** Sun / moon position (fraction of width / height), top right and clear of the centered clock. Same as the shader's uSun. */
    static final float SUN_X = 0.85f, SUN_Y = 0.085f;
    private final Paint topScrim = new Paint();
    private final Paint bottomScrim = new Paint();
    private final Paint glanceScrim = new Paint();
    private final Paint scrimBitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF scrimRect = new RectF();
    /** All scrims baked once per size/scene at quarter resolution (they are smooth gradients). */
    private Bitmap scrimBitmap;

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
    /** Seconds since the last strike, and where it hit (uv) — the shader draws the channel there. */
    private float strikeAge = 99f;
    private float flashX = 0.4f, flashY = 0.22f;

    private final WeatherShaderRenderer shaderRenderer;

    public WeatherSceneView(Context context) {
        super(context);
        dp = context.getResources().getDisplayMetrics().density;
        shaderRenderer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? WeatherShaderRenderer.create(context) : null;
        updateSeason();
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
        boolean changed = built && scene != this.scene;
        this.scene = scene;
        this.night = night;
        rebuild();
        if (changed && shown) {
            startWiper(SystemClock.uptimeMillis() + WIPER_DELAY_MS);   // the weather turned to rain: wipe the glass
            startBreath(SystemClock.uptimeMillis() + BREATH_DELAY_MS); // or to snow: breathe on it
        }
        invalidate();
    }

    /** Sun times for dawn, dusk and the blue hour; 0 when unknown (then only day / night). */
    public void setSunTimes(long sunrise, long sunset) {
        this.sunrise = sunrise;
        this.sunset = sunset;
        invalidate();
    }

    /** Air quality: haze 0 (clean) .. 1 (very bad), tint 0 grey smog .. 1 yellow dust. */
    public void setAir(float haze, float tint) {
        this.haze = haze;
        this.hazeTint = tint;
        invalidate();
    }

    /** Settings preview: show a fixed time of day ({@code night} / {@code twilight} 0..1); NaN for the real one. */
    public void setSkyOverride(float night, float twilight) {
        overrideNight = night;
        overrideTwilight = twilight;
        invalidate();
    }

    /** {night, twilight} now: the preview's choice, else from the sun times, else plain day / night. */
    private float[] sky() {
        if (!Float.isNaN(overrideNight)) return new float[] {overrideNight, overrideTwilight};
        float[] s = WeatherState.skyAt(System.currentTimeMillis(), sunrise, sunset);
        return s != null ? s : new float[] {night ? 1f : 0f, 0f};
    }

    /** Rain on the glass gets a wiper sweep each time the weather is shown (on by default). */
    public void setWiper(boolean enabled) {
        wiperEnabled = enabled;
        if (!enabled) wiperStartMs = -1;
    }

    private boolean wet() {
        return scene == WeatherState.Scene.RAIN || scene == WeatherState.Scene.DRIZZLE || scene == WeatherState.Scene.THUNDER;
    }

    private void startWiper(long at) {
        wiperStartMs = wiperEnabled && wet() && shaderRenderer != null ? at : -1;
        lastWipeOverWallpaper = mode == MODE_EFFECTS;
        nextWipeMs = -1;
    }

    /** Snow gets a breath on the glass with a little drawing each time the weather is shown (on by default). */
    public void setBreath(boolean enabled) {
        breathEnabled = enabled;
        if (!enabled) breathStartMs = -1;
    }

    /** Cherry blossom petals drift by in the blossom season on dry days (on by default). */
    public void setPetals(boolean enabled) {
        petalsEnabled = enabled;
        updateSeason();
        invalidate();
    }

    /** Debug: petals whatever the date, weather or setting. */
    public void setPetalsForced(boolean forced) {
        petalsForced = forced;
        invalidate();
    }

    /** When the rain stopped (epoch ms, 0 = it hasn't lately): a rainbow shows for up to an hour after, while the sun is up. */
    public void setRainEnded(long at) {
        rainEndedAt = at;
        invalidate();
    }

    /** Debug: a rainbow whatever the weather and the rain's timing (still only by day). */
    public void setRainbowForced(boolean forced) {
        rainbowForced = forced;
        invalidate();
    }

    private void updateSeason() {
        java.time.LocalDate today = java.time.LocalDate.now();
        petalSeason = WeatherState.petalSeason(today.getMonthValue(), today.getDayOfMonth());
    }

    private boolean petalsOn() {
        return shaderRenderer != null
                && (petalsForced || (petalsEnabled && petalSeason && WeatherState.petalWeather(scene)));
    }

    /** Rainbow strength now (0..1): fading out over the hour after the rain, gone once the sun is down. */
    private float rainbowNow(float night) {
        float day = 1f - smoothstep(0.05f, 0.35f, night);
        if (rainbowForced) return day;
        if (!WeatherState.rainbowSky(scene)) return 0f;
        return WeatherState.rainbowFade(System.currentTimeMillis(), rainEndedAt) * day;
    }

    private static float smoothstep(float lo, float hi, float v) {
        float t = Math.max(0f, Math.min(1f, (v - lo) / (hi - lo)));
        return t * t * (3f - 2f * t);
    }

    private void startBreath(long at) {
        nextBreathMs = -1;
        if (!breathEnabled || scene != WeatherState.Scene.SNOW || shaderRenderer == null) {
            breathStartMs = -1;
            return;
        }
        breathStartMs = at;
        // Somewhere in the middle, clear of the clock and the dock; "^_^" first, then never the same twice in a row.
        breathX = 0.36f + rnd.nextFloat() * 0.28f;
        breathY = 0.41f + rnd.nextFloat() * 0.11f;
        breathKind = breathKind < 0f ? 0f : (breathKind + 1f + rnd.nextInt(2)) % 3f;
    }

    /** Seconds into the breath for the shader, or -1. */
    private float breathTime(long now) {
        if (breathStartMs < 0) return -1f;
        long elapsed = now - breathStartMs;
        if (elapsed > BREATH_MS) {
            breathStartMs = -1;
            return -1f;
        }
        return elapsed < 0 ? -1f : elapsed / 1000f;
    }

    /** Snow over the wallpaper: another breath now and then. */
    private void breatheAgainIfDue(long now, boolean overWallpaper) {
        if (!overWallpaper || !breathEnabled || scene != WeatherState.Scene.SNOW || !animate) {
            nextBreathMs = -1;
            return;
        }
        if (breathStartMs >= 0) {
            return;
        }
        if (nextBreathMs < 0) {
            nextBreathMs = now + BREATH_AGAIN_MS + (long) (rnd.nextFloat() * BREATH_AGAIN_SPREAD_MS);
        } else if (now >= nextBreathMs) {
            startBreath(now);
        }
    }

    /** Rain over the wallpaper: plans the next sweep once the glass is wet again, and starts it when due. */
    private void wipeAgainIfDue(long now, boolean overWallpaper) {
        if (!overWallpaper || !wiperEnabled || !wet() || !animate) {
            nextWipeMs = -1;
            return;
        }
        if (wiperStartMs >= 0) {
            return;   // a sweep is running, or its glass is still drying
        }
        if (nextWipeMs < 0) {
            nextWipeMs = now + (lastWipeOverWallpaper
                    ? WIPE_AGAIN_MS + (long) (rnd.nextFloat() * WIPE_AGAIN_SPREAD_MS)
                    : WIPE_AGAIN_FIRST_MS + (long) (rnd.nextFloat() * WIPE_AGAIN_FIRST_SPREAD_MS));
        } else if (now >= nextWipeMs) {
            wiperStartMs = now;
            lastWipeOverWallpaper = true;
            nextWipeMs = -1;
        }
    }

    /** Seconds into the wiper sweep for the shader, or -1. */
    private float wiperTime(long now) {
        if (wiperStartMs < 0) return -1f;
        long elapsed = now - wiperStartMs;
        if (elapsed > WIPER_MS) {
            wiperStartMs = -1;
            return -1f;
        }
        return elapsed < 0 ? -1f : elapsed / 1000f;
    }

    /** In {@link #MODE_BRIEF}: keep rain/snow effects over the wallpaper after the sky has faded. */
    public void setBriefKeepsEffects(boolean keep) {
        briefKeepsEffects = keep;
        invalidate();
    }

    /** {@link #MODE_EFFECTS}, {@link #MODE_SKY} or {@link #MODE_BRIEF}. */
    public void setMode(int mode) {
        this.mode = mode;
        if (mode == MODE_BRIEF && introStartMs >= 0) {
            briefStartMs = introStartMs;
        }
        invalidate();
    }

    /** Shader resolution as a fraction of the screen (0.35 low .. 1 high). No effect without the shader. */
    public void setQuality(float quality) {
        if (shaderRenderer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shaderRenderer.setQuality(quality);
            invalidate();
        }
    }

    /** True when the realistic shader renderer is in use. */
    public boolean usesShader() {
        return shaderRenderer != null;
    }

    /** Off: a still frame, no drawing (while something covers the home screen). */
    public void setAnimate(boolean animate) {
        if (animate == this.animate) return;
        this.animate = animate;
        kick();
    }

    /** Battery saver: the weather still plays when the home screen is shown, then rests as a still frame. */
    public void setPowerSave(boolean on) {
        if (on == powerSave) return;
        powerSave = on;
        kick();
    }

    /** Full-strength effects for a few seconds, e.g. each time the home screen is shown. */
    public void playIntro() {
        updateSeason();
        introStartMs = SystemClock.uptimeMillis();
        briefStartMs = introStartMs;
        startWiper(introStartMs + WIPER_DELAY_MS);
        startBreath(introStartMs + BREATH_DELAY_MS);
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

    /** 1 = weather sky, 0 = wallpaper; in {@link #MODE_BRIEF} the sky fades out after the intro. */
    private float skyAlpha(long now) {
        if (mode == MODE_SKY) {
            return 1f;
        }
        if (mode == MODE_EFFECTS || briefStartMs < 0) {
            return 0f;
        }
        long elapsed = now - briefStartMs;
        if (elapsed < INTRO_MS) {
            return 1f;
        }
        float f = 1f - (elapsed - INTRO_MS) / (float) BRIEF_FADE_MS;
        if (f <= 0f) {
            briefStartMs = -1;
            return 0f;
        }
        return f * f * (3f - 2f * f);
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

    // ----- Drawing for something that isn't a window (the live wallpaper) -----

    /** Asked for the next frame, instead of the view's own invalidate. */
    interface Host {
        void nextFrame(long delayMs);
    }

    private Host host;
    /** Shader programs drawn so far for the host: one more each frame, so that no frame compiles both. */
    private int hostStage;
    private boolean compileWithoutFocus;

    void setHost(Host host) {
        this.host = host;
    }

    void setHostVisible(boolean visible) {
        shown = visible;
        lastFrameMs = 0;
    }

    void drawHosted(Canvas canvas) {
        onDraw(canvas);
    }

    /** For windows that may never get the focus (the charging clock): compile the shader anyway. */
    public void setCompileWithoutFocus(boolean on) {
        compileWithoutFocus = on;
    }

    private boolean mayCompile() {
        return compileWithoutFocus ? shown : hasWindowFocus();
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
        sunX = w * SUN_X;
        sunY = h * SUN_Y;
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
        // Darker top area behind the clock and weather text.
        topScrim.setShader(new LinearGradient(0, 0, 0, h * 0.34f, 0x5C000000, 0x00000000, Shader.TileMode.CLAMP));
        // Soft oval behind the clock and weather line so white text reads over bright snow and lightning,
        // without dimming the sun or moon in the corner.
        glanceScrim.setShader(new RadialGradient(w * 0.5f, h * 0.2f, w * 0.48f,
                new int[] {0x4D000000, 0x33000000, 0x00000000}, new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        bottomScrim.setShader(new LinearGradient(0, h * 0.55f, 0, h, 0x00000000, 0x73000000, Shader.TileMode.CLAMP));
        scrimBitmap = bakeScrims(w, h);
    }

    /** Top, clock-oval and bottom scrims, with a soft hole where the sun or moon is so it keeps its glare. */
    private Bitmap bakeScrims(int w, int h) {
        int bw = Math.max(1, w / 4), bh = Math.max(1, h / 4);
        Bitmap bitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap);
        c.scale(bw / (float) w, bh / (float) h);
        c.drawRect(0, 0, w, h * 0.34f, topScrim);
        c.save();
        c.scale(1f, (h * 0.16f) / (w * 0.48f), w * 0.5f, h * 0.2f);
        c.drawCircle(w * 0.5f, h * 0.2f, w * 0.48f, glanceScrim);
        c.restore();
        if (scene == WeatherState.Scene.CLEAR || scene == WeatherState.Scene.PARTLY || scene == WeatherState.Scene.FOG) {
            float r = w * 0.16f;
            Paint hole = new Paint();
            hole.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            hole.setShader(new RadialGradient(SUN_X * w, SUN_Y * h, r,
                    new int[] {0xFF000000, 0xB3000000, 0x00000000}, new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(SUN_X * w, SUN_Y * h, r, hole);
        }
        c.drawRect(0, h * 0.55f, w, h, bottomScrim);
        return bitmap;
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

        float sky = skyAlpha(now);
        boolean effects = mode == MODE_EFFECTS || (mode == MODE_BRIEF && briefKeepsEffects);
        if (mode == MODE_BRIEF && sky <= 0f && !briefKeepsEffects) {
            // The weather has been shown; leave the wallpaper alone and stop animating.
            drawScrims(canvas, w, h);
            return;
        }
        if (shaderRenderer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (host == null && warmStage == 0 && compilingStage == 0) {
                // The GPU compiles the weather programs on their first draw, which takes seconds on the
                // KEY2 after an update (no cached copy yet), and meanwhile the main thread can be kept
                // waiting (that raised "앱이 응답하지 않음"). So: only while this window has focus, one
                // program per frame, and no new frames until that frame is on screen (see stageNow).
                drawScrims(canvas, w, h);
                requestStage();
                return;
            }
            if (host != null) hostStage = Math.min(2, hostStage + 1);
            shaderRenderer.setStage(host != null ? hostStage : Math.max(warmStage, compilingStage));
            if (scene == WeatherState.Scene.THUNDER) {
                updateLightning(dt, w, h);
            }
            boolean storm = scene == WeatherState.Scene.THUNDER;
            float[] light = sky();
            wipeAgainIfDue(now, sky <= 0f && effects);
            breatheAgainIfDue(now, sky <= 0f && effects);
            shaderRenderer.setBreath(breathTime(now), breathX, breathY, breathKind);
            shaderRenderer.setRainbow(rainbowNow(light[0]));
            shaderRenderer.setPetals(petalsOn() ? 1f : 0f);
            shaderRenderer.draw(canvas, w, h, scene, light[0], light[1], haze, hazeTint, time % 600f, k,
                    storm ? flash * k : 0f, storm ? boltAlpha * k : 0f, flashX, flashY, sky, effects, wiperTime(now));
            drawScrims(canvas, w, h);
            if (warming) return;   // a program is compiling in this frame: no new frames until it is on screen
            if (host == null && warmStage < 2) requestStage();
            scheduleNext();
            return;
        }
        boolean drawSky = mode != MODE_EFFECTS;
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
        drawScrims(canvas, w, h);
        scheduleNext();
    }

    /** Caps the frame rate (e.g. 30 for the full-screen view, so the GPU isn't busy all the time); 0 = no cap. */
    public void setMaxFps(int fps) {
        maxFps = Math.max(0, fps);
    }

    /** Off for the full-screen weather view: no darkening for icons and text, just the sky. */
    public void setScrimsEnabled(boolean enabled) {
        scrimsEnabled = enabled;
        invalidate();
    }

    private void drawScrims(Canvas canvas, int w, int h) {
        if (scrimsEnabled && scrimBitmap != null) {
            scrimRect.set(0, 0, w, h);
            canvas.drawBitmap(scrimBitmap, null, scrimRect, scrimBitmapPaint);
        }
    }

    /** Rain, drizzle, storms and snow move fast and need every frame; a calm sky looks the same at 15 fps. */
    static boolean hasFastEffects(WeatherState.Scene scene) {
        return scene == WeatherState.Scene.DRIZZLE || scene == WeatherState.Scene.RAIN
                || scene == WeatherState.Scene.THUNDER || scene == WeatherState.Scene.SNOW;
    }

    /** Weather programs compiled in this process: 0 none, 1 the slow layer, 2 both (the GPU keeps them). */
    private static int warmStage;
    /** The stage being compiled in the frame now in flight (0 = none). */
    private int compilingStage;
    private boolean stagePosted, warming;
    private final Runnable stageNow = () -> {
        stagePosted = false;
        if (warmStage >= 2 || compilingStage != 0 || !mayCompile()) return;
        int next = warmStage + 1;
        compilingStage = next;
        // The next frame draws this program for the first time. Ask for no further frames until that
        // one is on screen, so the main thread isn't left waiting on the compiling GPU thread.
        // Registered here, before the frame, because a frame picks up its commit callbacks before it draws.
        warming = true;
        getViewTreeObserver().registerFrameCommitCallback(() -> {
            warmStage = Math.max(warmStage, next);
            compilingStage = 0;
            warming = false;
            lastFrameMs = 0;
            invalidate();   // (draws on; asks for the next stage if one is left)
        });
        invalidate();
    };

    /** Compiles the next program shortly, but only while this window has focus. */
    private void requestStage() {
        if (stagePosted || warmStage >= 2 || compilingStage != 0 || !mayCompile()) return;
        stagePosted = true;
        postDelayed(stageNow, 350);
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus) {
            if (warmStage < 2) invalidate();   // draws, and asks for the next program
        } else {
            removeCallbacks(stageNow);   // not without focus: the window may be going away
            stagePosted = false;
        }
    }

    private void scheduleNext() {
        if (warming) return;
        if (powerSave && introStartMs < 0 && wiperStartMs < 0 && breathStartMs < 0
                && !(mode == MODE_BRIEF && briefStartMs >= 0)) {
            return;
        }
        if (shown && animate) {
            long now = SystemClock.uptimeMillis();
            boolean sweeping = wiperStartMs >= 0 && now - wiperStartMs < WIPER_SWEEP_MS
                    || breathStartMs >= 0 && now - breathStartMs < BREATH_DRAWN_MS;   // (or a finger drawing in the mist)
            long period = introStartMs >= 0 || sweeping ? (maxFps > 0 ? 1000L / maxFps : 0) : IDLE_FRAME_MS;
            if (!hasFastEffects(scene) && !petalsOn()) {   // (the wiper only comes with rain)
                period = Math.max(period, CALM_FRAME_MS);   // clouds drift slowly: 15 fps looks the same and costs half
            }
            // Count from when this frame started, not from now: waiting the whole period after a
            // slow draw used to halve the frame rate (a 30 fps cap gave ~18).
            long wait = lastFrameMs + period - now - 4;
            if (host != null) host.nextFrame(Math.max(wait, HOST_FRAME_MS - (now - lastFrameMs)));
            else if (wait <= 0) postInvalidateOnAnimation();
            else postInvalidateDelayed(wait);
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
            case PARTLY: color = night ? 0xA6A7B1BF : 0xD9F4F7FB; break;
            case CLOUDY: case FOG: case SNOW: color = night ? 0x998A96A6 : 0xCCC9D1DA; break;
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
        updateLightning(dt, w, h);
        if (flash > 0f) {
            flashPaint.setAlpha((int) (140 * flash * k));
            c.drawRect(0, 0, w, h, flashPaint);
        }
        drawBolt(c, k);
    }

    /** Advances the lightning timer; sets {@link #flash} and builds a new bolt when it strikes. */
    private void updateLightning(float dt, int w, int h) {
        nextBoltIn -= dt;
        strikeAge += dt;
        if (nextBoltIn <= 0f) {
            nextBoltIn = 4f + rnd.nextFloat() * 6f;
            strikeAge = 0f;
            flashX = 0.2f + rnd.nextFloat() * 0.6f;
            flashY = 0.12f + rnd.nextFloat() * 0.2f;
            bolt.reset();
            float x = w * flashX, y = 0;
            bolt.moveTo(x, y);
            for (int i = 0; i < 8; i++) {
                x += (rnd.nextFloat() - 0.5f) * 60 * dp;
                y += h * 0.07f;
                bolt.lineTo(x, y);
            }
        }
        flash = lightningAt(strikeAge);
        boltAlpha = Math.min(1f, flash * 1.3f);
    }

    /** Real lightning flickers: a main stroke and two return strokes, then darkness. Same curve as the PC preview. */
    static float lightningAt(float age) {
        float f = (float) Math.exp(-age * 7f);
        if (age > 0.16f) f += 0.75f * (float) Math.exp(-(age - 0.16f) * 8f);
        if (age > 0.34f) f += 0.4f * (float) Math.exp(-(age - 0.34f) * 10f);
        return Math.min(1f, f);
    }

    private void drawBolt(Canvas c, float k) {
        if (boltAlpha > 0f) {
            boltGlow.setAlpha((int) (102 * boltAlpha * k));
            boltPaint.setAlpha((int) (255 * boltAlpha * k));
            c.drawPath(bolt, boltGlow);
            c.drawPath(bolt, boltPaint);
        }
    }
}
