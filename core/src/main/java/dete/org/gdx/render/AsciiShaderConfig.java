package dete.org.gdx.render;

/**
 * Holds tunable visual parameters for the ASCII FBO post-processing pass.
 */
public final class AsciiShaderConfig {

    public enum DensityPreset {
        FINE(6f, 9f, "Fine (6x9)"),
        CLASSIC(8f, 12f, "Classic (8x12)"),
        CHUNKY(12f, 18f, "Chunky (12x18)");

        public final float cellWidth;
        public final float cellHeight;
        public final String label;

        DensityPreset(float cellWidth, float cellHeight, String label) {
            this.cellWidth = cellWidth;
            this.cellHeight = cellHeight;
            this.label = label;
        }
    }

    private DensityPreset preset = DensityPreset.CLASSIC;
    private boolean asciiEnabled = true;
    private boolean edgesEnabled = true;
    private float edgeThreshold = 0.16f;
    private float brightnessBoost = 1.50f;
    private float gamma = 0.80f;
    private float glowStrength = 0.28f;

    public DensityPreset getPreset() {
        return preset;
    }

    public DensityPreset cycleDensity() {
        DensityPreset[] values = DensityPreset.values();
        preset = values[(preset.ordinal() + 1) % values.length];
        return preset;
    }

    public float getCellWidth() {
        return preset.cellWidth;
    }

    public float getCellHeight() {
        return preset.cellHeight;
    }

    public boolean isAsciiEnabled() {
        return asciiEnabled;
    }

    public void setAsciiEnabled(boolean asciiEnabled) {
        this.asciiEnabled = asciiEnabled;
    }

    public boolean toggleAscii() {
        asciiEnabled = !asciiEnabled;
        return asciiEnabled;
    }

    public boolean isEdgesEnabled() {
        return edgesEnabled;
    }

    public boolean toggleEdges() {
        edgesEnabled = !edgesEnabled;
        return edgesEnabled;
    }

    public float getEffectiveEdgeThreshold() {
        return edgesEnabled ? edgeThreshold : 99.0f;
    }

    public float getBrightnessBoost() {
        return brightnessBoost;
    }

    public float getGamma() {
        return gamma;
    }

    public float getGlowStrength() {
        return glowStrength;
    }
}
