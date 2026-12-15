#version 150

uniform sampler2D DiffuseSampler;
uniform float EffectTime;
uniform float Intensity;

in vec2 texCoord;
out vec4 fragColor;

vec2 mirrorUV(vec2 uv) {
    vec2 m = mod(uv, 2.0);
    return mix(m, 2.0 - m, greaterThan(m, vec2(1.0)));
}

void main() {
    vec4 rawColor = texture(DiffuseSampler, texCoord);
    if (Intensity <= 0.0001) {
        fragColor = vec4(rawColor.rgb, 1.0);
        return;
    }

    // Slight inward zoom.
    float zoom = 1.0 - min(0.07, 0.04 * Intensity);
    vec2 zoomedCoord = (texCoord - 0.5) * zoom + 0.5;

    // Sway
    vec2 waveOffset = vec2(
        sin(zoomedCoord.y * 2.4 + EffectTime * 1.15) * 0.011 + cos(EffectTime * 0.65) * 0.005,
        cos(zoomedCoord.x * 2.0 + EffectTime * 0.95) * 0.008 + sin(EffectTime * 0.55) * 0.004
    ) * Intensity;

    vec2 baseUV = mirrorUV(zoomedCoord + waveOffset);
    vec4 baseColor = texture(DiffuseSampler, baseUV);

    // Double-vision ghost image.
    float splitAmount = (0.028 + 0.016 * sin(EffectTime * 0.85)) * Intensity;
    vec2 doubleOffset = vec2(
        splitAmount * cos(EffectTime * 0.45),
        splitAmount * 0.45 * sin(EffectTime * 0.60)
    );

    // Slight counter tilt on the ghost image.
    vec2 centered = baseUV - 0.5;
    float angle = sin(EffectTime * 0.55) * 0.025 * Intensity;
    float s = sin(angle);
    float c = cos(angle);
    vec2 rotated = vec2(centered.x * c - centered.y * s, centered.x * s + centered.y * c);
    vec2 ghostUV = mirrorUV(rotated + 0.5 + doubleOffset);

    vec4 ghostColor = texture(DiffuseSampler, ghostUV);

    // Force opaque output alpha on the post-processed screen target.
    float ghostAlpha = clamp(0.48 * Intensity, 0.0, 0.48);
    vec3 mixedRgb = mix(baseColor.rgb, ghostColor.rgb, ghostAlpha);
    fragColor = vec4(mixedRgb, 1.0);
}