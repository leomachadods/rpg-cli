#ifdef GL_ES
precision mediump float;
#endif

uniform sampler2D u_texture;
uniform sampler2D u_glyphAtlas;

uniform vec2 u_outputSize;
uniform vec2 u_cellSize;
uniform vec2 u_atlasSize;
uniform float u_lumGlyphCount;
uniform float u_totalGlyphCount;
uniform float u_edgeThreshold;
uniform float u_brightnessBoost;
uniform float u_gamma;
uniform float u_glowStrength;

varying vec2 v_texCoords;

float luminance(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

float cellDither(vec2 cell) {
    float n = fract(sin(dot(cell, vec2(12.9898, 78.233))) * 43758.5453);
    return (n - 0.5) * 0.028;
}

float pickEdgeGlyph(float gx, float gy) {
    float ax = abs(gx);
    float ay = abs(gy);
    if (ax > ay * 1.9) {
        return u_lumGlyphCount; // '|'
    }
    if (ay > ax * 1.9) {
        return u_lumGlyphCount + 1.0; // '-'
    }
    if (gx * gy < 0.0) {
        return u_lumGlyphCount + 2.0; // '/'
    }
    return u_lumGlyphCount + 3.0; // '\'
}

void main() {
    vec2 pixelPosition = v_texCoords * u_outputSize;
    vec2 cellIndex = floor(pixelPosition / u_cellSize);

    vec2 cellStep = u_cellSize / u_outputSize;
    vec2 cellCenter = (cellIndex + 0.5) * cellStep;

    vec3 cCenter = texture2D(u_texture, clamp(cellCenter, 0.0, 1.0)).rgb;
    vec3 cLeft = texture2D(u_texture, clamp(cellCenter - vec2(cellStep.x, 0.0), 0.0, 1.0)).rgb;
    vec3 cRight = texture2D(u_texture, clamp(cellCenter + vec2(cellStep.x, 0.0), 0.0, 1.0)).rgb;
    vec3 cDown = texture2D(u_texture, clamp(cellCenter - vec2(0.0, cellStep.y), 0.0, 1.0)).rgb;
    vec3 cUp = texture2D(u_texture, clamp(cellCenter + vec2(0.0, cellStep.y), 0.0, 1.0)).rgb;

    vec3 sceneColor = mix(cCenter, 0.25 * (cLeft + cRight + cDown + cUp), 0.20);
    float lum = luminance(sceneColor);

    float lL = luminance(cLeft);
    float lR = luminance(cRight);
    float lD = luminance(cDown);
    float lU = luminance(cUp);

    float gx = lR - lL;
    float gy = lU - lD;
    float edgeMag = length(vec2(gx, gy));
    float maxNeighborLum = max(lum, max(max(lL, lR), max(lD, lU)));

    float glyphIndex;
    if (edgeMag > u_edgeThreshold && maxNeighborLum > 0.05) {
        glyphIndex = pickEdgeGlyph(gx, gy);
    } else {
        float adjusted = clamp(pow(max(lum, 0.0), u_gamma) + cellDither(cellIndex), 0.0, 0.999);
        glyphIndex = min(floor(adjusted * u_lumGlyphCount), u_lumGlyphCount - 1.0);
    }

    vec2 localPosition = fract(pixelPosition / u_cellSize);
    vec2 flippedLocal = vec2(localPosition.x, 1.0 - localPosition.y);

    vec2 glyphPixels = vec2(u_atlasSize.x / u_totalGlyphCount, u_atlasSize.y);
    vec2 atlasPixel = vec2(glyphIndex * glyphPixels.x, 0.0)
        + vec2(0.5)
        + flippedLocal * (glyphPixels - vec2(1.0));
    vec2 atlasUv = atlasPixel / u_atlasSize;

    float glyphMask = texture2D(u_glyphAtlas, atlasUv).a;

    vec3 bgBase = vec3(0.015, 0.022, 0.035) + sceneColor * 0.14;
    vec3 glow = sceneColor * (u_glowStrength * lum);
    vec3 fgColor = min(sceneColor * u_brightnessBoost + vec3(0.03), vec3(1.0));

    vec3 finalColor = mix(bgBase + glow, fgColor, glyphMask);
    gl_FragColor = vec4(finalColor, 1.0);
}
