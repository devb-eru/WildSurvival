"""Turning Guard: a double sweep, a timed ward and a glancing deflection."""

from math import cos, pi, sin, tau
from random import Random

import bpy
from mathutils import Vector

from library import emit, image_material, keys, mesh, point_light, ribbon, stroke, window


def circle_point(angle, radius, height=0.0):
    return (radius * cos(angle), radius * sin(angle), height)


def arc(radius, start, end, height=0.0, samples=32):
    return [circle_point(start + (end - start) * i / samples, radius, height)
            for i in range(samples + 1)]


def pivot(group, name):
    obj = bpy.data.objects.new(name, None)
    group.objects.link(obj)
    return obj


def current(group, name, start, extent, radius, height, radial_width, vertical_width, climb, mat):
    """Wrap one painted brush along the turn. U follows the tip and V crosses its width."""
    inner, outer = [], []
    for index in range(61):
        t = index / 60
        angle = start + extent * t
        swell = sin(pi * t)
        radius_at_t = radius - 0.14 * (1.0 - t) + 0.07 * swell
        height_at_t = height + climb * (t - 0.5) + 0.09 * sin(t * tau)
        inner.append(circle_point(angle, radius_at_t - radial_width * 0.5, height_at_t - vertical_width * 0.5))
        outer.append(circle_point(angle, radius_at_t + radial_width * 0.5, height_at_t + vertical_width * 0.5))
    return ribbon(group, name, inner, outer, mat)

def spectral_glass():
    mat = bpy.data.materials.new("Ward | ruby glass")
    mat.use_nodes = True
    mat.diffuse_color = (0.65, 0.011, 0.018, 0.14)
    if hasattr(mat, "surface_render_method"):
        mat.surface_render_method = "DITHERED"
    nodes = mat.node_tree.nodes
    nodes.clear()
    emission = nodes.new("ShaderNodeEmission")
    emission.inputs["Color"].default_value = (0.72, 0.008, 0.014, 1)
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


def spin(group, painted):
    turn = pivot(group, "Ward | 3 m double sweep")
    keys(turn, "rotation_euler", [(5, (0, 0, -0.9)), (19, (0, 0, 2 * tau - 0.9))], "LINEAR")
    keys(turn, "scale", [(5, (0.38, 0.38, 0.48)), (10, (1, 1, 1)),
                         (16, (1, 1, 1)), (19, (1.04, 1.04, 0.18))])
    for index, phase in enumerate((0, pi), 1):
        # Tilt the wide face of each crest towards the outer lip. Both the
        # floor camera and the three-quarter camera can read the brushwork.
        surge = current(group, f"Sweep {index} | Raking crest", phase, 2.72, 2.44,
                        0.79, 1.04, 1.02, 0.64, painted)
        surge.parent = turn
        window(surge, 5, 18)


def shell(group, painted):
    glass = spectral_glass()
    ward = pivot(group, "Ward | 20-tick guard")
    keys(ward, "scale", [(10, (0.72, 0.72, 0.63)), (12, (1, 1, 1)),
                        (26, (1, 1, 1)), (29, (1.075, 1.075, 0.9))])
    keys(ward, "rotation_euler", [(10, (0, 0, -0.24)), (29, (0, 0, 2.38))], "LINEAR")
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
    for index, phase in enumerate((0.36, pi + 0.36), 1):
        coil = current(group, f"Ward | Rising current {index}", phase, 4.34,
                       1.16, 1.03, -0.28, 0.71, 1.38, painted)
        coil.parent = ward
        window(coil, 10, 29)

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
    soft = emit("Ward | garnet trail", (0.39, 0.004, 0.011), 1.45)
    blade = emit("Ward | scarlet body", (0.81, 0.012, 0.018), 2.30)
    edge = emit("Ward | hot cutting edge", (1.0, 0.10, 0.09), 3.1)
    bright = emit("Ward | deflection core", (1.0, 0.24, 0.21), 5.0)
    bolt = emit("Ward | hostile ruby", (0.58, 0.006, 0.014), 2.15)
    warm_core = emit("Ward | hostile core", (0.90, 0.06, 0.055), 3.5)
    for index in range(7):
        a = tau * index / 7
        priming = stroke(fx, f"Ward wind-up | {index + 1:02}", arc(0.58, a, a + 0.46, 0.12, 8), 0.014, blade)
        window(priming, 2, 5)
    painted = image_material("Ward | Scarlet current", "ward.png", 2.1)
    spin(fx, painted)
    shell(fx, painted)
    source = tuple(target.location + Vector((0.13, -0.24, 1.40)))
    contact = (0.69, 0.99, 1.27)
    escape = (2.88, 2.39, 1.91)
    moving_bolt(fx, "Incoming bolt", source, contact, 11, 15, bolt, warm_core)
    moving_bolt(fx, "Deflected bolt", contact, escape, 16, 24, blade, bright)
    pulse = point_light(fx, "Deflection light", contact, (1.0, 0.024, 0.030), 0, 0.28)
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
