/***************************************************************
* file: Stars.java
* author: Alana, Nirwisha, Aidan
* class: CS 4450
*
* assignment: Final Program - Extra Feature (Day/Night Cycle)
* date last modified: 11/30/2026
*
* purpose: This class draws the stars for the night sky. Each star
* is a small square (quad) with a random size between MIN_SIZE and
* MAX_SIZE, placed at a random spot on a big sphere around the
* camera. The positions are picked once in the constructor.
*
* The stars turn with the time of day, the same way the sun and
* moon do (around the z axis), so they move across the sky at
* night. Stars that turn below the horizon are not drawn. The alpha
* comes from DayCycle's night weight, so the stars fade in at dusk
* and fade out at dawn. Sky.java calls draw() once per frame.
*
****************************************************************/
import java.util.Random;
import static org.lwjgl.opengl.GL11.*;

public class Stars {

    private static final int STAR_COUNT = 300;
    private static final float RADIUS = 120f;   // distance
    private static final float MIN_SIZE = 0.25f;  // smallest star (half width)
    private static final float MAX_SIZE = 0.5f;   // biggest star (half width)
    private static final float MIN_BRIGHTNESS = 0.4f;  // dimmest star (0 to 1)
    private static final float MAX_BRIGHTNESS = 1.0f;  // brightest star (0 to 1)

    // [BRIGHTNESS EDIT] how bright each star is
    private float[] brightness = new float[STAR_COUNT];

    // center of each star {x, y, z}
    private float[][] centers = new float[STAR_COUNT][3];
    // the 4 corners of each star's square, 4 corners * 3 numbers = 12
    private float[][] corners = new float[STAR_COUNT][12];

    // method: Stars
    // purpose: this constructor picks a random spot and size for every
    // star, anywhere on the sphere (the turning sky brings them up later)
    public Stars() {
        Random rand = new Random();
        for (int i = 0; i < STAR_COUNT; i++) {
            // height from -1 (straight down) to 1 (straight up). Picking it
            // evenly keeps the stars spread out instead of bunched at the poles
            float height = rand.nextFloat() * 2f - 1f;
            // how far around the sky (an angle)
            float spin = (float) (rand.nextFloat() * 2 * Math.PI);
            // size of the circle at that height
            float ring = (float) Math.sqrt(1 - height * height);

            // direction from the camera to the star (length 1)
            float dx = ring * (float) Math.cos(spin);
            float dy = height;
            float dz = ring * (float) Math.sin(spin);

            centers[i][0] = dx * RADIUS;
            centers[i][1] = dy * RADIUS;
            centers[i][2] = dz * RADIUS;

            float size = MIN_SIZE + rand.nextFloat() * (MAX_SIZE - MIN_SIZE);
            makeQuad(i, dx, dy, dz, size);

            // [BRIGHTNESS EDIT] random brightness between the min and max
            brightness[i] = MIN_BRIGHTNESS
                    + rand.nextFloat() * (MAX_BRIGHTNESS - MIN_BRIGHTNESS);
        }
    }

    // method: makeQuad
    // purpose: this method builds the square for star i so it faces the
    // camera. It finds two directions that are sideways to the star's
    // direction (right and up) and puts the corners along them
    private void makeQuad(int i, float dx, float dy, float dz, float size) {
        // right = direction x straight-up (0, 1, 0) = (-dz, 0, dx)
        float rx = -dz;
        float ry = 0f;
        float rz = dx;
        float length = (float) Math.sqrt(rx * rx + rz * rz);
        if (length < 0.01f) {
            // star is almost straight up or down, so use the x axis instead
            rx = 1f;
            rz = 0f;
            length = 1f;
        }
        rx /= length;
        rz /= length;

        // up = right x direction
        float ux = ry * dz - rz * dy;
        float uy = rz * dx - rx * dz;
        float uz = rx * dy - ry * dx;

        float cx = centers[i][0];
        float cy = centers[i][1];
        float cz = centers[i][2];

        // four corners: (-right, -up), (+right, -up), (+right, +up), (-right, +up)
        float[] signR = {-1, 1, 1, -1};
        float[] signU = {-1, -1, 1, 1};
        for (int v = 0; v < 4; v++) {
            corners[i][v * 3]     = cx + (rx * signR[v] + ux * signU[v]) * size;
            corners[i][v * 3 + 1] = cy + (ry * signR[v] + uy * signU[v]) * size;
            corners[i][v * 3 + 2] = cz + (rz * signR[v] + uz * signU[v]) * size;
        }
    }

    // method: draw
    // purpose: this method draws all the stars that are above the horizon.
    // alpha is the night weight (0 = day, 1 = full night) and time is the
    // time of day (0 to 1) from DayCycle. Call it with the sky's matrix
    // already set up (centered on the camera)
    public void draw(float alpha, float time) {
        if (alpha <= 0f) {
            return;
        }

        // the sky turns once per day around the z axis, like the sun
        float angle = time * 360f;
        float sinA = (float) Math.sin(Math.toRadians(angle));
        float cosA = (float) Math.cos(Math.toRadians(angle));

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(1f, 1f, 1f, alpha);

        glPushMatrix();
        glRotatef(angle, 0f, 0f, 1f);

        glBegin(GL_QUADS);
        for (int i = 0; i < STAR_COUNT; i++) {
            // how high the star is after turning (rotation around z)
            float worldY = centers[i][0] * sinA + centers[i][1] * cosA;
            if (worldY < 0f) {
                continue;  // below the horizon, skip it
            }
            // [BRIGHTNESS EDIT] this star's brightness times the night fade,
            // so dim stars stay dim and all of them fade in at dusk
            float b = brightness[i];
            glColor4f(b, b, b, alpha * b);
            for (int v = 0; v < 4; v++) {
                glVertex3f(corners[i][v * 3],
                        corners[i][v * 3 + 1],
                        corners[i][v * 3 + 2]);
            }
        }
        glEnd();

        glPopMatrix();
        glEnable(GL_TEXTURE_2D);
    }
}