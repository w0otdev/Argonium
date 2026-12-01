// Copyright (C) 2026 Ded811
// SPDX-License-Identifier: LGPL-3.0-only
#version 460

// ArgoniumMesh wave 2 — shared fragment stage for both hello meshlet variants.
// Writes the loud solid colour the mesh stage chose (magenta for the NDC
// triangle, yellow for the world-space one) — one frag file serves both
// pipelines.

layout(location = 0) in vec4 argonium_meshColor;
layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = argonium_meshColor;
}
