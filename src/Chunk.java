/***************************************************************
* file: Chunk.java
* author: Alana, Nirwisha, Aidan
* class: CS 4450
*
* assignment: Final Program - Final
* date last modified: 12/1/2026
*
* purpose: This class generates terrain within a 30x30x30 chunk
* using Simplex Noise; uses three vertex buffer objects 
* (positions, colors, texture coordinate and normals); Textures come 
* from the terrain.png atlas, which is a 16x16 grid of tiles;
* Regular blocks are rendered as cubes while short grass and flowers 
* are rendered as cross-planes.
*
****************************************************************/
import java.nio.FloatBuffer;
import java.util.Random;
import org.lwjgl.BufferUtils;
import org.newdawn.slick.opengl.Texture;
import org.newdawn.slick.opengl.TextureLoader;
import org.newdawn.slick.util.ResourceLoader;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

public class Chunk {

    static final int CHUNK_SIZE = 30;
    static final int CUBE_LENGTH = 2;

    // The atlas (terrain.png) is 16x16 tiles, so one tile is 1/16 of the image
    private static final float TILE = 1f / 16f;

    private Block[][][] Blocks;
    private int VBOVertexHandle;
    private int VBOColorHandle;
    private int VBOTextureHandle;
    private int VBONormalHandle;
    private Texture texture;
    private int StartX, StartY, StartZ;
    private Random r;
    private int maxFeature = 40;
    private float presistence = 0.4f;
    private int seed;
    private int vertexCount = 0;

    // method: render
    // purpose: this method binds the buffers and texture, then draws
    // the whole chunk with one draw call
    public void render() {
        glPushMatrix();
        glBindBuffer(GL_ARRAY_BUFFER, VBOVertexHandle);
        glVertexPointer(3, GL_FLOAT, 0, 0L);
        glBindBuffer(GL_ARRAY_BUFFER, VBOColorHandle);
        glColorPointer(3, GL_FLOAT, 0, 0L);
        glBindBuffer(GL_ARRAY_BUFFER, VBOTextureHandle);
        glBindTexture(GL_TEXTURE_2D, texture.getTextureID());
        glTexCoordPointer(2, GL_FLOAT, 0, 0L);
        glBindBuffer(GL_ARRAY_BUFFER, VBONormalHandle);
        glNormalPointer(GL_FLOAT, 0, 0L);
        glEnable(GL_ALPHA_TEST);
        glAlphaFunc(GL_GREATER, 0.5f);
        glDrawArrays(GL_QUADS, 0, vertexCount);
        glPopMatrix();
    }

    // method: rebuildMesh
    // purpose: this method fills the position, color, and texture
    // buffers for every block and uploads them to the graphics card
    public void rebuildMesh(float startX, float startY, float startZ) {
        VBOColorHandle = glGenBuffers();
        VBOVertexHandle = glGenBuffers();
        VBOTextureHandle = glGenBuffers();
        VBONormalHandle = glGenBuffers();

        
        // creating simplex noise object
        SimplexNoise noise = new SimplexNoise(maxFeature, presistence, seed);

        FloatBuffer VertexPositionData
                = BufferUtils.createFloatBuffer(
                        (CHUNK_SIZE * CHUNK_SIZE
                        * CHUNK_SIZE) * 6 * 12);
        FloatBuffer VertexColorData
                = BufferUtils.createFloatBuffer(
                        (CHUNK_SIZE * CHUNK_SIZE
                        * CHUNK_SIZE) * 6 * 12);
        // 6 faces * 4 vertices * 2 floats (u, v) per cube
        FloatBuffer VertexTextureData
                = BufferUtils.createFloatBuffer(
                        (CHUNK_SIZE * CHUNK_SIZE
                        * CHUNK_SIZE) * 6 * 8);
        // 6 faces * 4 vertices * 3 floats (x, y, z) per cube
        FloatBuffer VertexNormalData
                = BufferUtils.createFloatBuffer(
                        (CHUNK_SIZE * CHUNK_SIZE
                        * CHUNK_SIZE) * 6 * 12);

        for (int x = 0; x < CHUNK_SIZE; x++) {
            for (int z = 0; z < CHUNK_SIZE; z++) {
                
                // noise coords (added code)
                int i = StartX + x;
                int k = StartZ + z;
                
                
                //generate blocks up to Chunk Size
                for (int y = 0; y <= CHUNK_SIZE-1; y++) {
                    if (Blocks[x][y][z] == null) {
                        continue;
                    }
                    // checks if its cross block or a normal block
                    if (Blocks[x][y][z].GetID() == 8 
                            || Blocks[x][y][z].GetID() == 9 
                            || Blocks[x][y][z].GetID() == 10) {
                        VertexPositionData.put(
                                createCrossPlane((float) (startX + x
                                        * CUBE_LENGTH),
                                        (float) (y * CUBE_LENGTH
                                                + (int) (CHUNK_SIZE * .8)), 
                                        (float) (startZ + z * CUBE_LENGTH)));
                        VertexColorData.put(
                            createCrossVertexCol(
                                    getCubeColor(
                                            Blocks[(int) x]
                                            [(int) y]
                                            [(int) z])));
                        VertexTextureData.put(
                                createTexCross(
                                    Blocks[(int) x]
                                    [(int) y]
                                    [(int) z]));
                        
                        VertexNormalData.put(createCrossNormals());
                        
                        vertexCount += 8; // 2 faces * 4 verties
                    } else {
                        VertexPositionData.put(
                            createCube((float) (startX + x
                                    * CUBE_LENGTH),
                                    (float) (y * CUBE_LENGTH
                                    + (int) (CHUNK_SIZE * .8)),
                                    (float) (startZ + z
                                    * CUBE_LENGTH)));
                        VertexColorData.put(
                            createCubeVertexCol(
                                    getCubeColor(
                                            Blocks[(int) x]
                                            [(int) y]
                                            [(int) z])));
                        VertexTextureData.put(
                            createTexCube(
                                    Blocks[(int) x]
                                    [(int) y]
                                    [(int) z]));
                        
                        VertexNormalData.put(createCrossNormals());
                        
                        vertexCount += 24; // 6 faces * 4 vertices
                    }

                }
            }
        }
        
        VertexColorData.flip();
        VertexPositionData.flip();
        VertexTextureData.flip();
        VertexNormalData.flip();

        glBindBuffer(GL_ARRAY_BUFFER, VBOVertexHandle);
        glBufferData(GL_ARRAY_BUFFER, VertexPositionData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        glBindBuffer(GL_ARRAY_BUFFER, VBOColorHandle);
        glBufferData(GL_ARRAY_BUFFER, VertexColorData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        glBindBuffer(GL_ARRAY_BUFFER, VBOTextureHandle);
        glBufferData(GL_ARRAY_BUFFER, VertexTextureData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        glBindBuffer(GL_ARRAY_BUFFER, VBONormalHandle);
        glBufferData(GL_ARRAY_BUFFER, VertexNormalData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        
    }

    // method: createCubeNormals
    // purpose: this method returns the 72 normal values (24 vertices * 3) of a
    // cube in the same face order as createCube: top, bottom, front, back,
    // left, right. The light uses these to decide how bright each face is
    private static float[] createCubeNormals() {
        return new float[]{
            // TOP QUAD
            0, 1, 0,  0, 1, 0,  0, 1, 0,  0, 1, 0,
            // BOTTOM QUAD
            0, -1, 0,  0, -1, 0,  0, -1, 0,  0, -1, 0,
            // FRONT QUAD
            0, 0, -1,  0, 0, -1,  0, 0, -1,  0, 0, -1,
            // BACK QUAD
            0, 0, 1,  0, 0, 1,  0, 0, 1,  0, 0, 1,
            // LEFT QUAD
            -1, 0, 0,  -1, 0, 0,  -1, 0, 0,  -1, 0, 0,
            // RIGHT QUAD
            1, 0, 0,  1, 0, 0,  1, 0, 0,  1, 0, 0};
    }
    
    // method: createCrossNormals
    // purpose: returns 24 normal values (8 vertices * 3) of two planes crossed;
    // is the same order as createCrossPlane
    private static float[] createCrossNormals() {
        return new float[]{
            // L -> R PLANE
            1, 0, 1,  1, 0, 1,  1, 0, 1,  1, 0, 1,
            // R -> L PLANE
            1, 0, -1,  1, 0, -1,  1, 0, -1,  1, 0, -1};
    }
    
    // method: createCubeVertexCol
    // purpose: this method repeats one color for all 24 vertices of a cube
    private float[] createCubeVertexCol(float[] CubeColorArray) {
        float[] cubeColors = new float[CubeColorArray.length * 4 * 6];
        for (int i = 0; i < cubeColors.length; i++) {
            cubeColors[i] = CubeColorArray[i
                    % CubeColorArray.length];
        }
        return cubeColors;
    }
    
    // method: createCrossVertexCol
    // purpose: this method repeats one color for all 8 vertices of cross planes
    private float[] createCrossVertexCol(float[] CubeColorArray) {
        float[] cubeColors = new float[CubeColorArray.length * 4 * 2];
        for (int i = 0; i < cubeColors.length; i++) {
            cubeColors[i] = CubeColorArray[i
                    % CubeColorArray.length];
        }
        return cubeColors;
    }

    // method: createCube
    // purpose: this method returns the 24 vertex positions of a cube in
    // this order: top, bottom, front, back, left, right
    public static float[] createCube(float x, float y,
            float z) {
        int offset = CUBE_LENGTH / 2;
        return new float[]{
            // TOP QUAD
            x + offset, y + offset, z,
            x - offset, y + offset, z,
            x - offset, y + offset, z - CUBE_LENGTH,
            x + offset, y + offset, z - CUBE_LENGTH,
            // BOTTOM QUAD
            x + offset, y - offset, z - CUBE_LENGTH,
            x - offset, y - offset, z - CUBE_LENGTH,
            x - offset, y - offset, z,
            x + offset, y - offset, z,
            // FRONT QUAD
            x + offset, y + offset, z - CUBE_LENGTH,
            x - offset, y + offset, z - CUBE_LENGTH,
            x - offset, y - offset, z - CUBE_LENGTH,
            x + offset, y - offset, z - CUBE_LENGTH,
            // BACK QUAD
            x + offset, y - offset, z,
            x - offset, y - offset, z,
            x - offset, y + offset, z,
            x + offset, y + offset, z,
            // LEFT QUAD
            x - offset, y + offset, z - CUBE_LENGTH,
            x - offset, y + offset, z,
            x - offset, y - offset, z,
            x - offset, y - offset, z - CUBE_LENGTH,
            // RIGHT QUAD
            x + offset, y + offset, z,
            x + offset, y + offset, z - CUBE_LENGTH,
            x + offset, y - offset, z - CUBE_LENGTH,
            x + offset, y - offset, z};
    }
    
    // method: createCrossPlane
    // purpose: returns the 8 vertex positions of two places crossing in
    // this order: Plane going from left to right and Plane going right to left
    public static float[] createCrossPlane(float x, float y, float z) {
        int offset = CUBE_LENGTH / 2;
        return new float[]{
            // L -> R PLANE
            x - offset, y + offset, z,
            x + offset, y + offset, z - CUBE_LENGTH,
            x + offset, y - offset, z - CUBE_LENGTH,
            x - offset, y - offset, z,
            // R -> L PLANE
            x + offset, y + offset, z,
            x - offset, y + offset, z - CUBE_LENGTH,
            x - offset, y - offset, z - CUBE_LENGTH,
            x + offset, y - offset, z};
            
    }

    // method: getCubeColor
    // purpose: this method returns white so the color array does not
    // tint the texture. Modified to tint leaves green
    private float[] getCubeColor(Block block) {
        switch(block.GetID())
        {
            case 7:
                return new float[]{0.3f, 0.8f, 0.3f};
            default: 
                return new float[]{1, 1, 1};
        }
        
    }

    // method: quadUV
    // purpose: this method returns the u, v coordinates for one face of
    // the atlas tile at (col, row); "start" picks which corner the first
    // vertex uses
    private static float[] quadUV(int col, int row, int start) {
        float u0 = col * TILE;
        float v0 = row * TILE;
        float u1 = u0 + TILE;
        float v1 = v0 + TILE;
        float[] cornerU = {u0, u1, u1, u0};
        float[] cornerV = {v0, v0, v1, v1};

        float[] uv = new float[8];
        for (int i = 0; i < 4; i++) {
            int c = (start + i) % 4;
            uv[i * 2] = cornerU[c];
            uv[i * 2 + 1] = cornerV[c];
        }
        return uv;
    }

    // method: createTexCube
    // purpose: this method returns the 48 texture coordinates for a cube
    // in the same face order as createCube, using the tiles for the
    // block's type
    public static float[] createTexCube(Block block) {
        int[] top, side, bottom; // each is {column, row} in the atlas

        switch (block.GetID()) {
            case 0: // grass
                top = new int[]{0, 0};
                side = new int[]{3, 0};
                bottom = new int[]{2, 0};
                break;
            case 1: // sand
                top = side = bottom = new int[]{2, 1};
                break;
            case 2: // water
                top = side = bottom = new int[]{13, 12};
                break;
            case 3: // dirt
                top = side = bottom = new int[]{2, 0};
                break;
            case 4: // stone
                top = side = bottom = new int[]{1, 0};
                break;
            case 6: //wood
                top = bottom = new int[]{5, 1};
                side = new int[]{4,1};
                break;
            case 7: //Leaf.
                top = side = bottom = new int[]{4,3};
                break;
            default: // 5- or others = bedrock
                top = side = bottom = new int[]{1, 1};
                break;
        }

        float[] uv = new float[48];
        System.arraycopy(quadUV(top[0], top[1], 0), 0, uv, 0, 8);        // top
        System.arraycopy(quadUV(bottom[0], bottom[1], 0), 0, uv, 8, 8);  // bottom
        System.arraycopy(quadUV(side[0], side[1], 0), 0, uv, 16, 8);     // front
        System.arraycopy(quadUV(side[0], side[1], 2), 0, uv, 24, 8);     // back (flipped start)
        System.arraycopy(quadUV(side[0], side[1], 0), 0, uv, 32, 8);     // left
        System.arraycopy(quadUV(side[0], side[1], 0), 0, uv, 40, 8);     // right
        return uv;
    }
    
    // method: createTexCross
    // purpose: returns the 16 tecture coordinates but for a cross in the same
    // order as createCrossPlane
    public static float[] createTexCross(Block block) {
        int[] crossOne, crossTwo;
        
        switch (block.GetID()) {
            case 8: // short grass
                crossOne = crossTwo = new int[]{7,2};
                break;
            case 9: // rose
                crossOne = crossTwo = new int[]{12,0};
                break;
            case 10: // dandelion
                crossOne = crossTwo = new int[]{13, 0};
                break;
            default: // 5- or others = bedrock
                crossOne = crossTwo = new int[]{1, 1};
                break;
        }
        
        float[] uv = new float[16];
        System.arraycopy(quadUV(crossOne[0], crossOne[1], 0), 0, uv, 0, 8);   //L -> R
        System.arraycopy(quadUV(crossTwo[0], crossTwo[1], 0), 0, uv, 8, 8);   //R -> L
        return uv;
    }

    // method: treeGen()
    // purpose: This function determines suitable spots to place trees, 
    // and makes 100 attempts to place 1-5 trees
    public void  treeGen()
    {
            int maxTrees = r.nextInt(4)+1;
            int treesTotal = 0;
            int attempts = 0;
            int[][] treePositions = new int[4][2];
            while (treesTotal < maxTrees && attempts <= 100)
            {
                attempts++;
                 int x = r.nextInt(CHUNK_SIZE - 4) + 2;
                 int z = r.nextInt(CHUNK_SIZE - 4) + 2;
                 int surfaceY = getSurfaceHeight(x, z);
                // Only spawn trees on grass.
                if (surfaceY < 0 || Blocks[x][surfaceY][z].GetID() != 0) 
                    {
                    continue;
                    }
                // Keep trees separated.
                boolean tooClose = false;
                for (int i = 0; i < treesTotal; i++) 
                {
                    int dx = x - treePositions[i][0];
                    int dz = z - treePositions[i][1];
                    if (dx * dx + dz * dz < 25) 
                    {
                    tooClose = true;
                    break;
                    }
                }
            if (tooClose) 
            {
            continue;
            }
            // Randomized tree heightwawa
            int treeHeight = r.nextInt(3) + 4;
            // Vertical Check
            if (surfaceY + treeHeight + 2 >= CHUNK_SIZE) 
            {
            continue;
            }
            // Generate Tree
            for (int y = 1; y <= treeHeight; y++) 
            {
            Blocks[x][surfaceY + y][z] =
            new Block(Block.BlockType.values()[6]);
            }
            int LeaftopY = surfaceY + treeHeight - 1;
            // Bottom canopy layer: 5x5, with corners removed.
            for (int dx = -2; dx <= 2; dx++) 
                {
                for (int dz = -2; dz <= 2; dz++) 
                {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) 
                    {
                    continue;
                    }
                    int leafX = x + dx;
                    int leafZ = z + dz;
                    if (Blocks[leafX][LeaftopY][leafZ] == null) 
                    {
                    Blocks[leafX][LeaftopY][leafZ] =
                    new Block(Block.BlockType.values()[7]);
                    }
                }
            }
            for (int dx = -1; dx <= 1; dx++) 
            {
                for (int dz = -1; dz <= 1; dz++) 
                {
                int leafX = x + dx;
                int leafZ = z + dz;
                if (Blocks[leafX][LeaftopY + 1][leafZ] == null) 
                    {
                    Blocks[leafX][LeaftopY + 1][leafZ] = new Block(Block.BlockType.values()[7]);
                    }
                }
            }
            // Top leaf
            Blocks[x][LeaftopY + 2][z] = new Block(Block.BlockType.values()[7]);
            treePositions[treesTotal][0] = x;
            treePositions[treesTotal][1] = z;
            treesTotal++;
        }
    }
    
    // method: plantGen()
    // Purpose: checks every surface block for a grass block, if it is a grass 
    // block, it will randomly generate short grass or flower based on a random
    // chance
    public void plantGen() {
        
        for (int x = 0; x < CHUNK_SIZE; x++) {
            for (int z =0; z < CHUNK_SIZE; z++) {
                
                int surfaceY = getSurfaceHeight(x, z);
                // checking if its a grass block (skip otherwise)
                if (surfaceY < 0 || Blocks[x][surfaceY][z].GetID() != 0) {
                    continue;
                }
                
                int foliageChance = r.nextInt(100);
                // 10% chance for flowers (5% dandelion 5% rose), 50% for grass
                if (foliageChance < 5) {
                    Blocks[x][surfaceY + 1][z] = new Block(Block.BlockType.values()[10]);
                }
                else if (foliageChance < 10) {
                    Blocks[x][surfaceY + 1][z] = new Block(Block.BlockType.values()[9]);
                }
                else if (foliageChance < 60) {
                    Blocks[x][surfaceY + 1][z] = new Block(Block.BlockType.values()[8]);
                }
                
            }
        }
        
    }

    // method: getSurfaceHeight()
    // Purpose: find the height of a specific column based on when a block is null
    private int getSurfaceHeight(int x, int z) {
    for (int y = CHUNK_SIZE - 1; y >= 0; y--) 
        {
        if (Blocks[x][y][z] != null) 
            {
            return y;
            }
        }
    return -1;
    }

    // method: Chunk
    // purpose: this constructor loads the texture atlas, fills the chunk
    // with blocks, and builds the mesh
    public Chunk(int startX, int startY, int startZ) {
        try {
            // GL_NEAREST keeps the pixels sharp and stops tiles blurring together
            texture = TextureLoader.getTexture("PNG",
                    ResourceLoader.getResourceAsStream("terrain.png"), GL_NEAREST);
        } catch (Exception e) {
            System.out.println("Could not load terrain.png");
            e.printStackTrace();
        }

        r = new Random();
        Blocks = new Block[CHUNK_SIZE][CHUNK_SIZE][CHUNK_SIZE];
        seed = new Random().nextInt();
        SimplexNoise noise = new SimplexNoise(maxFeature, presistence, seed);
        for (int x = 0; x < CHUNK_SIZE; x++) {
            for (int y = 0; y < CHUNK_SIZE; y++) {
                for (int z = 0; z < CHUNK_SIZE; z++) {
                    double noiseValue = noise.getNoise(startX + x, 0, startZ + z);
                    int terrainHeight = (int)(15 + noiseValue * 8);
                    terrainHeight = Math.max(0, Math.min(CHUNK_SIZE - 1, terrainHeight));
                    if (y == 0)
                    {
                        Blocks[x][y][z] = new Block(Block.BlockType.values()[5]);
                    }
                    if (y == terrainHeight)
                    {
                        Blocks[x][y][z] = new Block(Block.BlockType.values()[r.nextInt(3)]);
                    }
                    if (y > terrainHeight/2 && y < terrainHeight)
                    {
                        Blocks[x][y][z] = new Block(Block.BlockType.values()[r.nextInt(2)+3]);
                    }
                    if (y <= terrainHeight/2 && y != 0)
                    {
                        Blocks[x][y][z] = new Block(Block.BlockType.values()[4]);
                    }
                }
            }
        }
        StartX = startX;
        StartY = startY;
        StartZ = startZ;
        treeGen();
        plantGen();
        rebuildMesh(startX, startY, startZ);
    }
}