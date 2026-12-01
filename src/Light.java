/***************************************************************
* file: Light.java
* author: Alana, Nirwisha, Aidan
* class: CS 4450
*
* assignment: Final Program - Checkpoint 3 + Day/Night Cycle
* date last modified: 11/30/2026
*
* purpose: This class is the light source for the world. It uses
* the "Bringing it to Code" setup from the Lighting slides: the
* position and color buffers are built in initLightArrays, the
* light is turned on in init, and apply puts the light back in its
* place each frame.
*
* Checkpoint 3: the light is a point light, so the half of the
* terrain near it is brightly lit and the half far from it is dim.
*
* [DAYNIGHT EDIT] For the day/night cycle the light is no longer
* fixed. Each frame, update() moves it along the sun's (or moon's)
* path around the terrain's center and changes its color and the
* ambient brightness using DayCycle. It is still a point light, so
* the "half bright / half dim" look still works at every time of day.
*
****************************************************************/
import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL11.*;

public class Light {

    // [DAYNIGHT EDIT] REMOVED the fixed LIGHT_X / LIGHT_Y / LIGHT_Z.
    // The light now orbits around the middle of the terrain instead
    // (the terrain spans x=0 to 58 and z=0 to -60).
    private static final float CENTER_X = 29.0f;
    private static final float CENTER_Y = 50.0f;
    private static final float CENTER_Z = -30.0f;
    private static final float ORBIT_RADIUS = 80.0f;

    // how much ambient light the dim half of the world still gets
    // (only the starting value now, DayCycle changes it every frame)
    private static final float DIM_LEVEL = 0.3f;

    private FloatBuffer lightPosition;
    private FloatBuffer whiteLight;
    private FloatBuffer dimLight;

    // method: Light
    // purpose: this constructor builds the position and color buffers
    public Light() {
        initLightArrays();
    }

    // method: initLightArrays
    // purpose: this method fills the buffers for the light's position, its
    // white (diffuse and specular) color, and its dim (ambient) color. The
    // last position value stays at 1.0f so OpenGL treats it as a position
    private void initLightArrays() {
        lightPosition = BufferUtils.createFloatBuffer(4);
        // [DAYNIGHT EDIT] starts at the top of the orbit (noon);
        // update() moves it every frame after this
        lightPosition.put(CENTER_X).put(CENTER_Y + ORBIT_RADIUS).put(CENTER_Z).put(1.0f).flip();

        whiteLight = BufferUtils.createFloatBuffer(4);
        whiteLight.put(1.0f).put(1.0f).put(1.0f).put(1.0f).flip();

        dimLight = BufferUtils.createFloatBuffer(4);
        dimLight.put(DIM_LEVEL).put(DIM_LEVEL).put(DIM_LEVEL).put(1.0f).flip();
    }

    // method: init
    // purpose: this method sets the light's position and colors, then turns
    // on lighting and light 0. GL_COLOR_MATERIAL makes the lit surfaces use
    // the color array (white), so the textures keep their normal colors
    public void init() {
        glLight(GL_LIGHT0, GL_POSITION, lightPosition); //sets our light's position
        glLight(GL_LIGHT0, GL_SPECULAR, whiteLight);//sets our specular light
        glLight(GL_LIGHT0, GL_DIFFUSE, whiteLight);//sets our diffuse light
        glLight(GL_LIGHT0, GL_AMBIENT, dimLight);//sets our ambient light
        glEnable(GL_LIGHTING);//enables our lighting
        glEnable(GL_LIGHT0);//enables light0
        glEnable(GL_COLOR_MATERIAL);

        // [DAYNIGHT EDIT] OpenGL has a default global ambient light of 0.2
        // that would keep the night too bright. Set it to 0 so only
        // LIGHT0's ambient controls how dark the night gets.
        FloatBuffer none = BufferUtils.createFloatBuffer(4);
        none.put(0.0f).put(0.0f).put(0.0f).put(1.0f).flip();
        glLightModel(GL_LIGHT_MODEL_AMBIENT, none);
    }

    // [DAYNIGHT EDIT] NEW METHOD
    // method: update
    // purpose: this method refills the light buffers from the DayCycle:
    // position (orbits the terrain center along the sun/moon direction),
    // diffuse color (fades out near the horizon), and ambient brightness.
    // Call it once per frame before apply()
    public void update(DayCycle cycle) {
        float[] dir = cycle.getLightDir();
        lightPosition.clear();
        lightPosition.put(CENTER_X + dir[0] * ORBIT_RADIUS)
                .put(CENTER_Y + dir[1] * ORBIT_RADIUS)
                .put(CENTER_Z)
                .put(1.0f).flip();

        float[] color = cycle.getLightColor();
        float strength = cycle.getLightStrength();
        whiteLight.clear();
        whiteLight.put(color[0] * strength)
                .put(color[1] * strength)
                .put(color[2] * strength)
                .put(1.0f).flip();

        float ambient = cycle.getAmbient();
        dimLight.clear();
        dimLight.put(ambient).put(ambient).put(ambient).put(1.0f).flip();
    }

    // method: apply
    // purpose: this method sends the light's position to OpenGL again. It is
    // called every frame right after the camera is applied, so the light stays
    // fixed in the world instead of moving with the camera
    public void apply() {
        glLight(GL_LIGHT0, GL_POSITION, lightPosition);
        // [DAYNIGHT EDIT] the colors change over time now, so they have to
        // be sent every frame too (before, only the position was)
        glLight(GL_LIGHT0, GL_DIFFUSE, whiteLight);
        glLight(GL_LIGHT0, GL_SPECULAR, whiteLight);
        glLight(GL_LIGHT0, GL_AMBIENT, dimLight);
    }
}