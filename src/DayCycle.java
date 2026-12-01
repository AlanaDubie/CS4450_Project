/***************************************************************
* file: DayCycle.java
* author: Alana, Nirwisha, Aidan
* class: CS 4450
*
* assignment: Final Program - Extra Feature (Day/Night Cycle)
* date last modified: 11/30/2026
*
* purpose: This class runs the day/night cycle. It keeps one
* number, "time" (0 to 1), and everything else comes from it:
* the sun's height, the sky colors, the light color, and the
* ambient brightness. It does NOT draw anything (see Sky.java
* for drawing and Light.java for the light).
*
* How it works:
*   time * 2*PI gives an angle, and sin/cos of that angle give
*   the sun's position. sunY > 0 means daytime, sunY < 0 means
*   night. From sunY we make three weights (day, sunset, night)
*   that always add up to 1. Every color is the day color, the
*   sunset color, and the night color mixed using those weights,
*   so the transitions are smooth.
*
*   time 0.00 = sunrise, 0.25 = noon, 0.50 = sunset, 0.75 = midnight
*
* Keys (handled in handleKeys):
*   P       = pause / resume the cycle
*   [       = slow the cycle down
*   ]       = speed the cycle up
*   T       = jump to the next phase (day -> sunset -> night)
*
****************************************************************/
import org.lwjgl.input.Keyboard;

public class DayCycle {

    // how far through the day we are (0 to 1). Starts at noon
    private float time = 0.25f;

    // how many real seconds one full day takes
    private float cycleSeconds = 90f;

    private boolean paused = false;

    // values recalculated every frame in update()
    private float sunX, sunY;
    private float dayW, sunsetW, nightW;

    // times the T key jumps between: day, sunset, night
    private static final float[] PHASES = {0.25f, 0.48f, 0.75f};
    private int phaseIndex = 0;

    // colors, each row is {day, sunset, night}, each color is {r, g, b}
    private static final float[][] SKY_TOP = {
        {0.25f, 0.55f, 0.95f},   // day: bright blue
        {0.35f, 0.25f, 0.55f},   // sunset: purple
        {0.01f, 0.01f, 0.06f}    // night: near-black navy
    };
    private static final float[][] SKY_HORIZON = {
        {0.60f, 0.80f, 1.00f},   // day: pale blue
        {1.00f, 0.50f, 0.20f},   // sunset: orange
        {0.05f, 0.07f, 0.18f}    // night: dark blue
    };
    private static final float[][] LIGHT_COLOR = {
        {1.00f, 0.95f, 0.85f},   // day: warm white
        {1.00f, 0.50f, 0.25f},   // sunset: orange-red
        {0.15f, 0.20f, 0.40f}    // night: dim blue (moonlight)
    };
    // ambient brightness {day, sunset, night}
    private static final float[] AMBIENT = {0.35f, 0.25f, 0.08f};

    // method: DayCycle
    // purpose: this constructor sets the weights for the starting time
    public DayCycle() {
        update(0f);
    }

    // method: update
    // purpose: this method moves time forward by dt seconds (unless
    // paused) and recalculates the sun position and the three weights
    public void update(float dt) {
        if (!paused) {
            time = (time + dt / cycleSeconds) % 1f;
        }

        float angle = time * 2f * (float) Math.PI;
        sunX = (float) Math.cos(angle);
        sunY = (float) Math.sin(angle);

        // day weight goes 0 -> 1 as the sun rises from 0.1 to 0.4
        dayW = smooth(0.1f, 0.4f, sunY);
        // night weight goes 0 -> 1 as the sun drops from 0.1 to -0.25
        nightW = smooth(0.1f, -0.25f, sunY);
        // sunset is whatever is left, so it peaks near the horizon
        sunsetW = 1f - dayW - nightW;
    }

    // method: handleKeys
    // purpose: this method reads the P, [, ], and T keys
    public void handleKeys() {
        while (Keyboard.next()) {
            if (!Keyboard.getEventKeyState()) {
                continue; // ignore key releases
            }
            switch (Keyboard.getEventKey()) {
                case Keyboard.KEY_P:
                    paused = !paused;
                    break;
                case Keyboard.KEY_LBRACKET:
                    cycleSeconds = Math.min(300f, cycleSeconds * 1.5f);
                    break;
                case Keyboard.KEY_RBRACKET:
                    cycleSeconds = Math.max(10f, cycleSeconds / 1.5f);
                    break;
                case Keyboard.KEY_T:
                    phaseIndex = (phaseIndex + 1) % PHASES.length;
                    time = PHASES[phaseIndex];
                    break;
                default:
                    break;
            }
        }
    }

    // method: smooth
    // purpose: this method returns 0 when x is at edge0 and 1 when x is
    // at edge1, with a smooth curve in between (works if edge0 > edge1)
    private static float smooth(float edge0, float edge1, float x) {
        float t = (x - edge0) / (edge1 - edge0);
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    // method: mix
    // purpose: this method blends the day, sunset, and night colors using
    // the current weights
    private float[] mix(float[][] c) {
        float[] result = new float[3];
        for (int i = 0; i < 3; i++) {
            result[i] = c[0][i] * dayW + c[1][i] * sunsetW + c[2][i] * nightW;
        }
        return result;
    }

    // ---------- getters used by Sky.java and Light.java ----------

    public float getTime() {
    return time;
    }

    public float[] getSkyTop() {
        return mix(SKY_TOP);
    }

    public float[] getSkyHorizon() {
        return mix(SKY_HORIZON);
    }

    public float[] getLightColor() {
        return mix(LIGHT_COLOR);
    }

    public float getAmbient() {
        return AMBIENT[0] * dayW + AMBIENT[1] * sunsetW + AMBIENT[2] * nightW;
    }

    public float getSunX() {
        return sunX;
    }

    public float getSunY() {
        return sunY;
    }

    public float getSunsetW() {
        return sunsetW;
    }

    public float getNightW() {
        return nightW;
    }

    // method: getLightDir
    // purpose: this method returns {x, y} direction of whatever is lighting
    // the world: the sun while it is up, the moon (opposite side) after
    public float[] getLightDir() {
        if (sunY >= 0f) {
            return new float[]{sunX, sunY};
        }
        return new float[]{-sunX, -sunY};
    }

    // method: getLightStrength
    // purpose: this method returns 0 to 1. It is 0 right when the sun or
    // moon is on the horizon, so the light fades out and in instead of
    // popping when it switches from sun to moon
    public float getLightStrength() {
        return Math.min(1f, Math.abs(sunY) * 4f);
    }
}