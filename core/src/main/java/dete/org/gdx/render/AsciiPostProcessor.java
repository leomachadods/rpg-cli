package dete.org.gdx.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;

/**
 * Renders the 3D arena into an offscreen FrameBuffer with depth testing,
 * then composites it onto the screen through the ASCII glyph shader.
 */
public final class AsciiPostProcessor implements Disposable {

    private static final float LUM_GLYPH_COUNT = 16f;
    private static final float TOTAL_GLYPH_COUNT = 20f;
    private static final String VERT_PATH = "shaders/ascii.vert";
    private static final String FRAG_PATH = "shaders/ascii.frag";
    private static final String ATLAS_PATH = "textures/ascii_atlas.png";
    private static final String[] REQUIRED_UNIFORMS = {
            "u_projTrans", "u_texture", "u_glyphAtlas", "u_outputSize", "u_cellSize", "u_atlasSize",
            "u_lumGlyphCount", "u_totalGlyphCount", "u_edgeThreshold", "u_brightnessBoost",
            "u_gamma", "u_glowStrength"
    };

    private final AsciiShaderConfig config;
    private final SpriteBatch postBatch;
    private final Texture glyphAtlas;

    private ShaderProgram asciiShader;
    private FrameBuffer sceneBuffer;
    private TextureRegion sceneRegion;
    private int bufferWidth;
    private int bufferHeight;

    public AsciiPostProcessor(AsciiShaderConfig config) {
        this.config = config;

        this.postBatch = new SpriteBatch();
        this.glyphAtlas = new Texture(Gdx.files.internal(ATLAS_PATH));
        this.glyphAtlas.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        this.glyphAtlas.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);

        this.asciiShader = compileShader();
        if (this.asciiShader == null) {
            throw new IllegalStateException("Failed to compile initial ASCII shader.");
        }
    }

    public AsciiShaderConfig getConfig() {
        return config;
    }

    public void resize(int pixelWidth, int pixelHeight) {
        if (pixelWidth <= 0 || pixelHeight <= 0) {
            return;
        }
        if (sceneBuffer != null && bufferWidth == pixelWidth && bufferHeight == pixelHeight) {
            return;
        }
        if (sceneBuffer != null) {
            sceneBuffer.dispose();
        }
        sceneBuffer = new FrameBuffer(Pixmap.Format.RGBA8888, pixelWidth, pixelHeight, true);
        sceneRegion = new TextureRegion(sceneBuffer.getColorBufferTexture());
        sceneRegion.flip(false, true);
        bufferWidth = pixelWidth;
        bufferHeight = pixelHeight;

        postBatch.getProjectionMatrix().setToOrtho2D(0, 0, pixelWidth, pixelHeight);
    }

    public boolean beginSceneCapture() {
        if (sceneBuffer == null) {
            return false;
        }
        sceneBuffer.begin();
        Gdx.gl.glClearColor(0.03f, 0.045f, 0.07f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        return true;
    }

    public void endSceneAndPresent() {
        if (sceneBuffer == null) {
            return;
        }
        sceneBuffer.end();

        Gdx.gl.glViewport(0, 0, bufferWidth, bufferHeight);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glClearColor(0.015f, 0.022f, 0.035f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        postBatch.disableBlending();
        if (config.isAsciiEnabled()) {
            presentAsciiPass();
        } else {
            presentRawPass();
        }
        postBatch.enableBlending();
    }

    private void presentAsciiPass() {
        postBatch.setShader(asciiShader);
        glyphAtlas.bind(1);
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);

        postBatch.begin();
        asciiShader.setUniformi("u_glyphAtlas", 1);
        asciiShader.setUniformf("u_outputSize", bufferWidth, bufferHeight);
        asciiShader.setUniformf("u_cellSize", config.getCellWidth(), config.getCellHeight());
        asciiShader.setUniformf("u_atlasSize", glyphAtlas.getWidth(), glyphAtlas.getHeight());
        asciiShader.setUniformf("u_lumGlyphCount", LUM_GLYPH_COUNT);
        asciiShader.setUniformf("u_totalGlyphCount", TOTAL_GLYPH_COUNT);
        asciiShader.setUniformf("u_edgeThreshold", config.getEffectiveEdgeThreshold());
        asciiShader.setUniformf("u_brightnessBoost", config.getBrightnessBoost());
        asciiShader.setUniformf("u_gamma", config.getGamma());
        asciiShader.setUniformf("u_glowStrength", config.getGlowStrength());
        postBatch.draw(sceneRegion, 0, 0, bufferWidth, bufferHeight);
        postBatch.end();
        postBatch.setShader(null);
    }

    private void presentRawPass() {
        postBatch.setShader(null);
        postBatch.begin();
        postBatch.draw(sceneRegion, 0, 0, bufferWidth, bufferHeight);
        postBatch.end();
    }

    /**
     * Recompiles the ASCII shader from disk on the render thread, preserving the
     * previous program if compilation fails.
     */
    public boolean reloadShader() {
        ShaderProgram candidate = compileShader();
        if (candidate == null) {
            return false;
        }
        ShaderProgram previous = this.asciiShader;
        this.asciiShader = candidate;
        if (previous != null) {
            previous.dispose();
        }
        return true;
    }

    private ShaderProgram compileShader() {
        ShaderProgram program;
        try {
            String vert = Gdx.files.internal(VERT_PATH).readString("UTF-8");
            String frag = Gdx.files.internal(FRAG_PATH).readString("UTF-8");
            program = new ShaderProgram(vert, frag);
        } catch (GdxRuntimeException exception) {
            Gdx.app.error("AsciiPostProcessor", "Could not load the ASCII shader.", exception);
            return null;
        }
        if (!program.isCompiled()) {
            Gdx.app.error("AsciiPostProcessor", "Shader compile error:\n" + program.getLog());
            program.dispose();
            return null;
        }
        for (String uniform : REQUIRED_UNIFORMS) {
            if (!program.hasUniform(uniform)) {
                Gdx.app.error("AsciiPostProcessor", "ASCII shader is missing " + uniform);
                program.dispose();
                return null;
            }
        }
        return program;
    }

    @Override
    public void dispose() {
        if (sceneBuffer != null) {
            sceneBuffer.dispose();
        }
        if (asciiShader != null) {
            asciiShader.dispose();
        }
        glyphAtlas.dispose();
        postBatch.dispose();
    }
}
