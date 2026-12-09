"""Turning Guard: a double sweep, a timed ward and a glancing deflection."""

from math import cos, pi, sin, tau
from random import Random

import bpy
from mathutils import Vector

from library import emit, keys, mesh, point_light, ribbon, stroke, window


def circle_point(angle, radius, height=0.0):
    return (radius * cos(angle), radius * sin(angle), height)


def arc(radius, start, end, height=0.0, samples=32):
    return [circle_point(start + (end - start) * i / samples, radius, height)
            for i in range(samples + 1)]


def pivot(group, name):
    obj = bpy.data.objects.new(name, None)
    group.objects.link(obj)
    return obj


def crescent(group, name, radius, start, extent, width, height, mat):
    inner, outer = [], []
    for index in range(43):
        amount = index / 42
        angle = start + extent * amount
        taper = sin(pi * amount) ** 0.8
        rise = 0.10 * sin(pi * amount)
        inner.append(circle_point(angle, radius - width * taper, height + rise))
        outer.append(circle_point(angle, radius, height + rise))
    return ribbon(group, name, inner, outer, mat)


def spectral_glass():
    mat = bpy.data.materials.new("Ward | translucent teal")
    mat.use_nodes = True
    mat.diffuse_color = (0.04, 0.45, 0.72, 0.14)
    if hasattr(mat, "surface_render_method"):
        mat.surface_render_method = "DITHERED"
    nodes = mat.node_tree.nodes
    nodes.clear()
    emission = nodes.new("ShaderNodeEmission")
    emission.inputs["Color"].default_value = (0.008, 0.48, 0.68, 1)
    emission.inputs["Strength"].default_value = 1.15
    transparent = nodes.new("ShaderNodeBsdfTransparent")
    weight = nodes.new("ShaderNodeLayerWeight")
    multiplier = nodes.new("ShaderNodeMath")
    multiplier.operation = "MULTIPLY"
    multiplier.inputs[1].default_value = 0.18
    mix = nodes.new("ShaderNodeMixShader")
    output = nodes.new("ShaderNodeOutputMaterial")
    connect = mat.node_tree.links.new
    connect(weight.outputs["Fresnel"], multiplier.inputs[0])
    connect(multiplier.outputs[0], mix.inputs[0])
    connect(transparent.outputs[0], mix.inputs[1])
    connect(emission.outputs[0], mix.inputs[2])
    connect(mix.outputs[0], output.inputs[0])
    return mat


def spin(group, soft, blade, edge):
    turn = pivot(group, "Ward | 3 m double sweep")
    keys(turn, "rotation_euler", [(5, (0, 0, -0.9)), (19, (0, 0, 2 * tau - 0.9))], "LINEAR")
    keys(turn, "scale", [(5, (0.38, 0.38, 0.72)), (10, (1, 1, 1)),
                         (16, (1, 1, 1)), (19, (1.04, 1.04, 0.62))])
    for index, phase in enumerate((0, pi), 1):
        layers = (
            ("ion wake", 2.87, phase - 0.11, 2.57, 0.57, 0.54, soft),
            ("cyan face", 2.98, phase, 2.24, 0.31, 0.56, blade),
            ("white edge", 2.99, phase + 0.05, 2.15, 0.056, 0.575, edge),
            ("lower echo", 2.57, phase - 0.27, 1.72, 0.09, 0.22, blade),
        )
        for label, *parameters in layers:
            obj = crescent(group, f"Sweep {index} | {label}", *parameters)
            obj.parent = turn
            window(obj, 5, 18 if label == "ion wake" else 17)
    for index in range(12):
        angle = tau * index / 12
        for radius, width, material in ((2.95, 0.012, blade), (2.69, 0.009, soft)):
            line = stroke(group, f"Sweep floor | {radius} | {index + 1:02}",
                          arc(radius, angle, angle + 0.34, 0.065, 8), width, material)
            line.parent = turn
            window(line, 8, 17)


def shell(group, soft, blade, edge):
    glass = spectral_glass()
    ward = pivot(group, "Ward | 20-tick guard")
    keys(ward, "scale", [(10, (0.72, 0.72, 0.63)), (12, (1, 1, 1)),
                        (26, (1, 1, 1)), (29, (1.075, 1.075, 0.9))])
    tiers = ((1.04, 0.17), (1.24, 0.46), (1.23, 1.20), (1.05, 1.74), (0.79, 2.04))
    for index in range(8):
        angle = tau * index / 8
        shell_angles = (angle - 0.34, angle + 0.34)
        vertices = [circle_point(phase, radius, height) for radius, height in tiers for phase in shell_angles]
        faces = [(step * 2, step * 2 + 1, step * 2 + 3, step * 2 + 2)
                 for step in range(len(tiers) - 1)]
        panel = mesh(group, f"Ward facet {index + 1:02}", vertices, faces, glass)
        panel.parent = ward
        window(panel, 11, 28)
        for side_index, side in enumerate(shell_angles, 1):
            if side_index == 2 and index % 2:
                continue
            seam = stroke(group, f"Ward facet edge {index + 1:02}.{side_index}",
                          [circle_point(side, radius, height) for radius, height in tiers], 0.012, blade)
            seam.parent = ward
            window(seam, 10, 29)
        for radius, height, width, mat in ((1.04, 0.17, 0.021, edge), (1.24, 0.46, 0.012, soft),
                                           (0.79, 2.04, 0.016, edge)):
            rim = stroke(group, f"Ward rim {height} | {index + 1:02}",
                         arc(radius, *shell_angles, height, 8), width, mat)
            rim.parent = ward
            window(rim, 10, 29)
        # Gapped chevrons sit just in front of the transparent surface.
        chevron = stroke(group, f"Ward facet rune {index + 1:02}",
                         [circle_point(angle - 0.17, 1.28, 1.04),
                          circle_point(angle, 1.29, 0.82),
                          circle_point(angle + 0.17, 1.28, 1.04)], 0.014, blade)
        chevron.parent = ward
        window(chevron, 12, 28)


def moving_bolt(group, name, start, end, first, last, material, core):
    mover = pivot(group, name)
    direction = Vector(end) - Vector(start)
    mover.rotation_mode = "QUATERNION"
    mover.rotation_quaternion = direction.to_track_quat("Z", "Y")
    keys(mover, "location", [(first, start), (last, end)], "LINEAR")
    outer = stroke(group, f"{name} | outer", [(0, 0, -0.53), (0, 0, 0.08)], 0.035, material)
    inner = stroke(group, f"{name} | core", [(0, 0, -0.18), (0, 0, 0.13)], 0.018, core)
    for obj in (outer, inner):
        obj.parent = mover
        window(obj, first, last)


def scatter(group, name, center, palette, first, amount, velocity):
    rng = Random(23 + first)
    for index in range(amount):
        angle = rng.uniform(-0.95, 0.95)
        length = rng.uniform(0.07, 0.19)
        vec = Vector((velocity[0] * cos(angle) - velocity[1] * sin(angle),
                      velocity[0] * sin(angle) + velocity[1] * cos(angle),
                      rng.uniform(-0.18, 0.63)))
        orientation = vec.to_track_quat("Z", "Y")
        verts = [tuple(orientation @ Vector(point))
                 for point in ((-0.022, 0, 0), (0.022, 0, 0), (0.008, 0.035, length * 0.41),
                               (0, 0, length), (-0.007, 0.026, -0.023))]
        shard = mesh(group, f"{name} {index + 1:02}", verts,
                     [(0, 2, 3), (2, 1, 3), (0, 3, 1), (0, 4, 2), (2, 4, 1), (0, 1, 4)], palette[index % len(palette)])
        offset = Vector((rng.uniform(-0.12, 0.12), rng.uniform(-0.14, 0.14), rng.uniform(-0.10, 0.1)))
        start = Vector(center) + offset
        travel = vec * rng.uniform(0.34, 1.04)
        last = first + rng.randint(5, 9)
        keys(shard, "location", [(first, start), (first + 3, start + 0.68 * travel),
                                 (last, start + travel)], "LINEAR")
        keys(shard, "scale", [(first, (1, 1, 1)), (last, (0.10, 0.10, 0.10))])
        window(shard, first, last)


def build(scene, fx, caster, target):
    """Ward establishes a 20-frame barrier and visibly deflects a warm test bolt."""
    soft = emit("Ward | deep ion blue", (0.012, 0.22, 0.63), 1.45)
    blade = emit("Ward | cyan body", (0.014, 0.62, 0.82), 2.30)
    edge = emit("Ward | ice cutting edge", (0.36, 0.92, 1.0), 3.1)
    bright = emit("Ward | deflection core", (0.65, 0.98, 1.0), 5.0)
    bolt = emit("Ward | hostile amber", (1.0, 0.24, 0.035), 2.15)
    warm_core = emit("Ward | hostile core", (1.0, 0.68, 0.25), 3.5)
    for index in range(7):
        a = tau * index / 7
        priming = stroke(fx, f"Ward wind-up | {index + 1:02}", arc(0.58, a, a + 0.46, 0.12, 8), 0.014, blade)
        window(priming, 2, 5)
    spin(fx, soft, blade, edge)
    shell(fx, soft, blade, edge)
    source = tuple(target.location + Vector((0.13, -0.24, 1.40)))
    contact = (0.69, 0.99, 1.27)
    escape = (2.88, 2.39, 1.91)
    moving_bolt(fx, "Incoming bolt", source, contact, 11, 15, bolt, warm_core)
    moving_bolt(fx, "Deflected bolt", contact, escape, 16, 24, blade, bright)
    pulse = point_light(fx, "Deflection light", contact, (0.13, 0.75, 1), 0, 0.28)
    keys(pulse.data, "energy", [(15, 0), (16, 78), (18, 29), (23, 0)])
    scatter(fx, "Deflection shard", contact, (bright, blade, edge, warm_core), 16, 19, (0.87, 0.57))
    scatter(fx, "Waning ward", (0, 0, 1.28), (soft, blade, edge), 28, 11, (-0.28, 0.68))
    for index in range(6):
        angle = tau * index / 6 + 0.22
        direction = Vector((cos(angle) * 0.27, 0.08, sin(angle) * 0.27))
        flash = stroke(fx, f"Deflection star {index + 1}", [contact, Vector(contact) + direction], 0.019, bright)
        window(flash, 16, 18)
    scene.frame_end = 42
    return 17
