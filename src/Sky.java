/***************************************************************
* file: Sky.java
* author: Alana, Nirwisha, Aidan
* class: CS 4450
*
* assignment: Final Program - Extra Feature (Day/Night Cycle)
* date last modified: 11/30/2026
*
* purpose: This class draws the sky for the day/night cycle.
* The sky is a dome made of quad strips. Each vertex gets its own
* color (top color overhead, horizon color near the ground) and
* OpenGL blends between them to make the gradient. The sun and moon
* are textured quads that sit on opposite sides of the dome and move
* using the sun position from DayCycle. The sun turns orange and
* gets a little bigger near the horizon, and both fade out as they
* go below it.
*
* The dome is drawn first each frame, centered on the camera, with
* lighting and depth writes turned off so the terrain always draws
* on top of it.
*
* Credit: images are loaded with Slick-util's TextureLoader.
*
****************************************************************/
import org.newdawn.slick.opengl.Texture;
import org.newdawn.slick.opengl.TextureLoader;
import org.newdawn.slick.util.ResourceLoader;
import static org.lwjgl.opengl.GL11.*;

public class Sky {

    // CHANGE THESE to match your image file names exactly
    private static final String SUN_FILE = "sun.png";
    private static final String MOON_FILE = "moon.png";

    private static final float DOME_RADIUS = 100f;  // must stay under the far plane (300)
    private static final float BODY_RADIUS = 90f;   // sun/moon sit just inside the dome
    private static final float BODY_SIZE = 12f;     // half the width of the sun quad

    private Texture sunTex;
    private Texture moonTex;
    private Stars stars = new Stars();

    // method: Sky
    // purpose: this constructor loads the sun and moon images
    // (needs the OpenGL window to exist first)
    public Sky() {
        try {
            sunTex = TextureLoader.getTexture("PNG",
                    ResourceLoader.getResourceAsStream(SUN_FILE), GL_LINEAR);
            moonTex = TextureLoader.getTexture("PNG",
                    ResourceLoader.getResourceAsStream(MOON_FILE), GL_LINEAR);
        } catch (Exception e) {
            System.out.println("Could not load sun/moon image");
            e.printStackTrace();
        }
    }

    // method: draw
    // purpose: this method draws the dome, sun, and moon centered on the
    // camera. camX/camY/camZ are the camera's WORLD position (the negative
    // of the position stored in FPCameraController). Lighting, texturing,
    // and depth writes are turned off while drawing and put back at the end
    public void draw(DayCycle c, float camX, float camY, float camZ) {
        glDisable(GL_LIGHTING);
        glDisable(GL_TEXTURE_2D);
        glDepthMask(false);

        glPushMatrix();
        glTranslatef(camX, camY, camZ); // move the sky with the camera

        drawDome(c.getSkyTop(), c.getSkyHorizon());

        glEnable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // stars go behind the sun and moon
       stars.draw(c.getNightW(), c.getTime());
       
        float sx = c.getSunX();
        float sy = c.getSunY();
        float sunset = c.getSunsetW();

        // sun: white at noon, orange and a bit bigger at sunset,
        // fades out as it drops below the horizon
        float sunAlpha = clamp((sy + 0.1f) * 5f);
        drawBody(sunTex, sx, sy, BODY_SIZE * (1f + 0.25f * sunset),
                1f, 1f - 0.4f * sunset, 1f - 0.75f * sunset, sunAlpha);

        // moon: opposite side of the sky, slightly blue-white
        float moonAlpha = clamp((-sy + 0.1f) * 5f);
        drawBody(moonTex, -sx, -sy, BODY_SIZE * 0.8f,
                0.9f, 0.95f, 1f, moonAlpha);

        glDisable(GL_BLEND);
        glColor4f(1f, 1f, 1f, 1f);
        glPopMatrix();

        // put everything back for the terrain
        glDepthMask(true);
        glEnable(GL_TEXTURE_2D);
        glEnable(GL_LIGHTING);
    }

    // method: drawDome
    // purpose: this method draws the half sphere. Each ring goes from just
    // below the horizon (-10 degrees) up to straight overhead, and each
    // vertex's color is blended between horizon and top by its height
    private void drawDome(float[] top, float[] horizon) {
        int stacks = 16;
        int slices = 32;

        for (int i = 0; i < stacks; i++) {
            float e0 = (float) Math.toRadians(-10 + 100f * i / stacks);
            float e1 = (float) Math.toRadians(-10 + 100f * (i + 1) / stacks);

            glBegin(GL_QUAD_STRIP);
            for (int j = 0; j <= slices; j++) {
                float ang = (float) (2 * Math.PI * j / slices);
                float cx = (float) Math.cos(ang);
                float cz = (float) Math.sin(ang);

                setSkyColor(e0, top, horizon);
                glVertex3f(DOME_RADIUS * (float) Math.cos(e0) * cx,
                        DOME_RADIUS * (float) Math.sin(e0),
                        DOME_RADIUS * (float) Math.cos(e0) * cz);

                setSkyColor(e1, top, horizon);
                glVertex3f(DOME_RADIUS * (float) Math.cos(e1) * cx,
                        DOME_RADIUS * (float) Math.sin(e1),
                        DOME_RADIUS * (float) Math.cos(e1) * cz);
            }
            glEnd();
        }
    }

    // method: setSkyColor
    // purpose: this method picks the color for a vertex based on its
    // elevation angle (horizon color at 0, top color at 90 degrees)
    private void setSkyColor(float elevation, float[] top, float[] horizon) {
        float t = Math.max(0f, (float) Math.sin(elevation));
        t = (float) Math.pow(t, 0.6);  // keeps the horizon color around longer
        glColor3f(horizon[0] + (top[0] - horizon[0]) * t,
                horizon[1] + (top[1] - horizon[1]) * t,
                horizon[2] + (top[2] - horizon[2]) * t);
    }

    // method: drawBody
    // purpose: this method draws the sun or moon image as a square. The sun
    // moves in the x/y plane, so the square lies in the plane made by the
    // z axis and the direction the body is traveling (no billboard math)
    private void drawBody(Texture tex, float dirX, float dirY, float size,
            float r, float g, float b, float alpha) {
        if (alpha <= 0f || tex == null) {
            return;
        }

        float px = dirX * BODY_RADIUS;
        float py = dirY * BODY_RADIUS;
        float tx = -dirY;   // direction along the orbit
        float ty = dirX;

        // Slick pads images to a power of two, so getWidth()/getHeight()
        // (0 to 1) are used as the max u and v
        float u = tex.getWidth();
        float v = tex.getHeight();

        glBindTexture(GL_TEXTURE_2D, tex.getTextureID());
        glColor4f(r, g, b, alpha);
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex3f(px - tx * size, py - ty * size, -size);
        glTexCoord2f(u, 0); glVertex3f(px - tx * size, py - ty * size, size);
        glTexCoord2f(u, v); glVertex3f(px + tx * size, py + ty * size, size);
        glTexCoord2f(0, v); glVertex3f(px + tx * size, py + ty * size, -size);
        glEnd();
    }

    // method: clamp
    // purpose: this method keeps a value between 0 and 1
    private static float clamp(float x) {
        return Math.max(0f, Math.min(1f, x));
    }
}