#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform RiftConfig {
    vec4 Params;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm2(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    mat2 rot = mat2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 2; i++) {
        v += a * noise(p);
        p = rot * p * 2.02 + vec2(17.1, 31.7);
        a *= 0.5;
    }
    return v;
}

float fbm3(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    mat2 rot = mat2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 3; i++) {
        v += a * noise(p);
        p = rot * p * 2.02 + vec2(17.1, 31.7);
        a *= 0.5;
    }
    return v;
}

vec3 sampleChromaticBlur(vec2 uv, vec2 dir, float blurAmt, float chromaAmt) {
    vec2 baseUv = clamp(uv, vec2(0.001), vec2(0.999));
    if (blurAmt <= 0.004) {
        if (chromaAmt <= 0.001) {
            return texture(InSampler, baseUv).rgb;
        }
        float r = texture(InSampler, clamp(baseUv + dir * chromaAmt, vec2(0.001), vec2(0.999))).r;
        float g = texture(InSampler, baseUv).g;
        float b = texture(InSampler, clamp(baseUv - dir * chromaAmt, vec2(0.001), vec2(0.999))).b;
        return vec3(r, g, b);
    }
    vec2 b1 = dir * (blurAmt * 0.45);
    vec2 cOff = dir * chromaAmt;
    vec3 c0 = texture(InSampler, baseUv).rgb;
    vec3 cPos = texture(InSampler, clamp(baseUv + b1 + cOff, vec2(0.001), vec2(0.999))).rgb;
    vec3 cNeg = texture(InSampler, clamp(baseUv - b1 - cOff, vec2(0.001), vec2(0.999))).rgb;
    vec3 cFar = texture(InSampler, clamp(baseUv + dir * blurAmt, vec2(0.001), vec2(0.999))).rgb;
    vec3 cNear = texture(InSampler, clamp(baseUv - dir * blurAmt, vec2(0.001), vec2(0.999))).rgb;
    return vec3(
        cPos.r * 0.40 + c0.r * 0.30 + cFar.r * 0.15 + cNeg.r * 0.15,
        (c0.g + cPos.g + cNeg.g) * 0.28 + (cFar.g + cNear.g) * 0.08,
        cNeg.b * 0.40 + c0.b * 0.30 + cNear.b * 0.15 + cPos.b * 0.15
    );
}

void main() {
    float t = clamp(Params.x, 0.0, 1.0);
    int theme = int(Params.y + 0.5);
    float intensity = clamp(Params.z, 0.0, 1.0);
    float time = Params.w;

    if (intensity <= 0.001 || t >= 0.999) {
        fragColor = texture(InSampler, texCoord);
        return;
    }

    float aspect = OutSize.x / max(OutSize.y, 1.0);
    vec2 p = (texCoord - 0.5) * vec2(aspect, 1.0);
    float r = length(p);
    vec2 dir = r > 1e-4 ? p / r : vec2(0.0, 1.0);

    float oneMinusT = max(1.0 - t, 1e-4);
    float ease = 1.0 - oneMinusT * oneMinusT * oneMinusT;
    float fade = pow(oneMinusT, 1.7) * intensity;
    float ringR = ease * 1.45;
    float ringW = mix(0.14, 0.24, t);
    float shockArg = (r - ringR) / max(ringW, 0.001);
    float shock = exp(-(shockArg * shockArg)) * (1.0 - t);

    vec3 col;

    if (theme == 1) {
        vec2 heatShift = vec2(0.0);
        vec2 q = vec2(0.5);
        float warpNoise = 0.5;
        if (t < 0.68) {
            q = vec2(
                fbm2(p * 4.2 - vec2(0.0, time * 2.8)),
                fbm2(p * 4.2 + vec2(5.2, 1.3 - time * 2.4))
            );
            warpNoise = fbm3(p * 3.8 + 2.2 * q - vec2(0.0, time * 1.9));
            heatShift = (q - 0.5) * (0.042 * fade + 0.032 * shock);
        }
        vec2 refractUv = texCoord - dir * (shock * 0.048 * intensity) + heatShift;
        float blurAmt = 0.048 * fade + 0.025 * shock;
        float chromaAmt = (0.011 * fade + 0.013 * shock) * intensity;
        col = sampleChromaticBlur(refractUv, dir, blurAmt, chromaAmt);

        vec3 fireRim = mix(vec3(1.45, 0.42, 0.06), vec3(0.85, 0.16, 1.15), smoothstep(0.45, 0.85, q.x));
        float edgeGlow = 0.0;
        if (t < 0.68) {
            float revealR = mix(-0.15, 1.85, ease) + (warpNoise - 0.5) * 0.42;
            float outsideMask = smoothstep(revealR - 0.07, revealR + 0.07, r) * smoothstep(0.62, 0.08, t) * intensity;
            float edgeDist = abs(r - revealR);
            edgeGlow = exp(-(edgeDist * edgeDist) / 0.0032) * smoothstep(0.68, 0.04, t) * intensity;
            float veinBase = clamp(1.0 - abs(warpNoise - 0.5) * 3.2, 1e-4, 1.0);
            float magmaVeins = veinBase * veinBase * veinBase;
            vec3 abyssNether = vec3(0.09, 0.01, 0.02) + vec3(1.15, 0.22, 0.03) * magmaVeins * 0.85;
            col = mix(col, abyssNether, clamp(outsideMask, 0.0, 1.0));
        }
        col += fireRim * (edgeGlow * 1.25 + shock * 0.36 * intensity);

        float vig = smoothstep(0.32, 1.05, r) * fade * 0.62;
        col = mix(col, vec3(0.14, 0.02, 0.02), clamp(vig, 0.0, 0.78));
        float bloomRaw = max(0.0, 1.0 - t / 0.26);
        float arriveBloom = bloomRaw * bloomRaw * intensity * 0.52;
        col += vec3(1.15, 0.46, 0.14) * arriveBloom;
    } else if (theme == 2) {
        vec2 q = vec2(0.5);
        float riftNoise = 0.5;
        vec2 glitchUv = vec2(0.0);
        if (t < 0.68) {
            q = vec2(
                fbm2(p * 3.5 + vec2(time * 0.9, -time * 0.7)),
                fbm2(p * 3.5 + vec2(3.1 - time * 0.8, 7.4))
            );
            riftNoise = fbm3(p * 4.4 + 1.8 * q);
            float rowId = floor(texCoord.y * 42.0);
            float sliceRand = hash21(vec2(rowId, floor(time * 24.0)));
            float glitchAmt = step(0.82, sliceRand) * (sliceRand - 0.82) * 5.5 * smoothstep(0.45, 0.0, t) * intensity;
            glitchUv = vec2((sliceRand - 0.5) * 0.055 * glitchAmt, 0.0);
        }

        float lensPull = shock * 0.075 * intensity;
        vec2 refractUv = texCoord - dir * lensPull + glitchUv + (q - 0.5) * 0.018 * fade;
        float blurAmt = 0.062 * fade + 0.032 * shock;
        float chromaAmt = (0.016 * fade + 0.018 * shock) * intensity;
        col = sampleChromaticBlur(refractUv, dir, blurAmt, chromaAmt);

        vec3 plasmaEdge = mix(vec3(0.78, 0.22, 1.50), vec3(0.14, 1.30, 1.24), smoothstep(0.32, 0.72, q.y));
        float edgeGlow = 0.0;
        if (t < 0.68) {
            float revealR = mix(-0.10, 1.90, ease) + (riftNoise - 0.5) * 0.36;
            float outsideMask = smoothstep(revealR - 0.05, revealR + 0.05, r) * smoothstep(0.65, 0.06, t) * intensity;
            float edgeDist = abs(r - revealR);
            edgeGlow = exp(-(edgeDist * edgeDist) / 0.0022) * smoothstep(0.68, 0.02, t) * intensity;
            float starCell = hash21(floor(p * 110.0));
            float star = pow(max(starCell, 1e-4), 24.0) * (1.2 + 0.8 * sin(time * 10.0 + starCell * 40.0));
            vec3 endVoid = vec3(0.015, 0.004, 0.035) + mix(vec3(0.72, 0.42, 1.15), vec3(0.25, 0.95, 1.0), fract(starCell * 17.3)) * star * 1.4;
            col = mix(col, endVoid, clamp(outsideMask, 0.0, 1.0));
        }
        col += plasmaEdge * (edgeGlow * 1.35 + shock * 0.45 * intensity);

        float vig = smoothstep(0.28, 1.02, r) * fade * 0.70;
        col = mix(col, vec3(0.03, 0.01, 0.07), clamp(vig, 0.0, 0.84));
        float arriveFlash = pow(max(1e-4, 1.0 - t / 0.22), 2.2) * intensity * 0.48;
        col += vec3(0.62, 0.28, 1.10) * arriveFlash;
    } else if (theme == 0) {
        vec2 refractUv = texCoord - dir * (shock * 0.030 * intensity);
        float blurAmt = 0.034 * fade;
        float chromaAmt = 0.006 * fade * intensity;
        col = sampleChromaticBlur(refractUv, dir, blurAmt, chromaAmt);

        float rays = 0.0;
        if (t < 0.68) {
            vec2 sp = p - vec2(0.0, 0.16);
            float spLen = length(sp);
            float ang = atan(sp.y, sp.x);
            float rayA = noise(vec2(ang * 7.0 + time * 0.35, spLen * 2.0 - time * 0.6));
            float rayB = noise(vec2(ang * 13.0 - time * 0.5, spLen * 3.0));
            rays = pow(clamp(rayA * 0.65 + rayB * 0.35, 1e-4, 1.0), 2.2) * smoothstep(1.3, 0.08, spLen);
        }

        float irisRaw = max(0.0, 1.0 - t / 0.42);
        float irisBloom = irisRaw * irisRaw * intensity;
        vec3 warmSun = vec3(1.06, 0.96, 0.76);
        vec3 skyCyan = vec3(0.45, 0.82, 1.05);

        col = mix(col, warmSun, clamp(irisBloom * 0.56, 0.0, 0.65));
        col += mix(skyCyan, warmSun, 0.6) * (rays * fade * 0.42 + shock * 0.22 * intensity);
    } else {
        vec2 q = vec2(0.5);
        float phaseNoise = 0.5;
        if (t < 0.68) {
            q = vec2(
                fbm2(p * 3.8 + vec2(time * 1.1, time * 0.6)),
                fbm2(p * 3.8 + vec2(4.2, -time * 1.0))
            );
            phaseNoise = fbm3(p * 4.0 + 2.0 * q);
        }
        vec2 refractUv = texCoord - dir * (shock * 0.052 * intensity) + (q - 0.5) * 0.025 * fade;
        float blurAmt = 0.048 * fade + 0.026 * shock;
        float chromaAmt = (0.013 * fade + 0.015 * shock) * intensity;
        col = sampleChromaticBlur(refractUv, dir, blurAmt, chromaAmt);

        vec3 irisCol = 0.55 + 0.45 * cos(6.28318 * (vec3(0.0, 0.18, 0.38) + phaseNoise + time * 0.30));
        float edgeGlow = 0.0;
        if (t < 0.68) {
            float revealR = mix(-0.12, 1.88, ease) + (phaseNoise - 0.5) * 0.38;
            float outsideMask = smoothstep(revealR - 0.06, revealR + 0.06, r) * smoothstep(0.62, 0.06, t) * intensity;
            float edgeDist = abs(r - revealR);
            edgeGlow = exp(-(edgeDist * edgeDist) / 0.0026) * smoothstep(0.68, 0.03, t) * intensity;
            vec3 voidCol = vec3(0.03, 0.04, 0.12) + irisCol * 0.18;
            col = mix(col, voidCol, clamp(outsideMask, 0.0, 1.0));
        }
        col += irisCol * (edgeGlow * 1.25 + shock * 0.38 * intensity);

        float vig = smoothstep(0.30, 1.04, r) * fade * 0.58;
        col = mix(col, vec3(0.04, 0.06, 0.18), clamp(vig, 0.0, 0.75));
    }

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
