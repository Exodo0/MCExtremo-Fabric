#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;

uniform float Intensity;

out vec4 fragColor;

void main() {
    vec4 source = texture(DiffuseSampler, texCoord);
    float luminance = dot(source.rgb, vec3(0.299, 0.587, 0.114));

    // Preserve scene detail while shifting its atmosphere toward a deep eclipse red.
    vec3 eclipse = vec3(
        min(1.0, luminance * 1.18 + 0.09),
        luminance * 0.105,
        luminance * 0.125
    );

    float distanceFromCenter = distance(texCoord, vec2(0.5));
    float vignette = smoothstep(0.28, 0.78, distanceFromCenter) * 0.18;
    eclipse *= 1.0 - vignette;

    fragColor = vec4(mix(source.rgb, eclipse, clamp(Intensity, 0.0, 1.0)), source.a);
}
