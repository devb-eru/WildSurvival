"""Guard cut: steel-blue catch, asymmetric scarlet sweep and break sparks."""

import math
import random
from pathlib import Path

import bpy
from mathutils import Vector

from library import emit, keys, mesh, point_light, reveal, ribbon, stroke, window


def blade_texture():
    repo = Path(__file__).resolve().parents[4]
    path = repo / "plugins/wsplugin/resourcepacks/skill-vfx/assets/wildsurvival/textures/item/vfx/guard_cut.png"
    image = bpy.data.images.load(str(path))
    image.pack()
    image.filepath = "//guard_cut.png"
    material = emit("Counter | Scarlet and gold", (1.0, 0.10, 0.02), 2.0)
    tree = material.node_tree
    texture = tree.nodes.new("ShaderNodeTexImage")
    texture.image = image
    texture.extension = "CLIP"
    texture.location.x = -470
    glow = next(node for node in tree.nodes if node.type == "EMISSION")
    output = next(node for node in tree.nodes if node.type == "OUTPUT_MATERIAL")
    mix = tree.nodes.new("ShaderNodeMixShader")
    clear = tree.nodes.new("ShaderNodeBsdfTransparent")
    tree.links.new(texture.outputs["Color"], glow.inputs["Color"])
    tree.links.new(texture.outputs["Alpha"], mix.inputs[0])
    tree.links.new(clear.outputs[0], mix.inputs[1])
    tree.links.new(glow.outputs[0], mix.inputs[2])
    tree.links.new(mix.outputs[0], output.inputs[0])
    return material


def cut_outline(start, end, radius, width, lift=0):
    inner, outer = [], []
    for step in range(33):
        fraction = step / 32
        theta = math.radians(35 - 70 * (start + (end - start) * fraction))
        x, y = math.sin(theta), math.cos(theta)
        height = 1.12 + 0.50 * x + lift
        taper = 0.14 + 0.86 * math.sin(math.pi * fraction) ** 0.72
        inner.append((x * (radius - width * taper), y * (radius - width * taper), height - 0.09 * taper))
        outer.append((x * radius, y * radius, height + 0.09 * taper))
    return inner, outer


def catch(fx, steel, white):
    origin = Vector((0.31, 0.92, 1.30))
    for index, offset in enumerate((-0.10, 0.08)):
        top, bottom = (origin + Vector(value) for value in ((-0.25 + offset, -0.07, 0.68),
                                                           (0.47 + offset, 0.02, -0.46)))
        trace = stroke(fx, f"Parry | Blade catch {index + 1}", [bottom, origin, top],
                       0.012 if index else 0.024, steel if index else white)
        window(trace, 2, 6)
        reveal(trace, 2 + index, 4 + index)
    shape = [(-0.48, 0, 0), (-0.07, 0, 0.07), (0, 0, 0.48), (0.07, 0, 0.07),
             (0.48, 0, 0), (0.07, 0, -0.07), (0, 0, -0.48), (-0.07, 0, -0.07)]
    star = mesh(fx, "Parry | White cross flash", shape, [tuple(range(8))], white)
    star.location = origin
    window(star, 4, 8)
    keys(star, "scale", [(4, (0.2,) * 3), (5, (1.15,) * 3), (8, (0.01,) * 3)])
    light = point_light(fx, "Parry | Light spill", origin, (0.32, 0.75, 1.0), 0, 0.22)
    keys(light.data, "energy", [(1, 0), (4, 0), (5, 65), (8, 0)])


def sparks(fx, mat, gold):
    randomizer = random.Random(71)
    for index in range(23):
        angle = randomizer.uniform(-1.2, 1.2)
        speed = randomizer.uniform(0.45, 1.9)
        start = Vector((randomizer.uniform(-0.64, 0.64), 3.17, randomizer.uniform(0.80, 1.38)))
        movement = Vector((math.sin(angle) * speed, math.cos(angle) * speed * 0.61,
                           randomizer.uniform(0.24, 1.15)))
        spark = stroke(fx, f"Break | Cinder {index + 1:02}", [Vector(), -movement.normalized() * speed * 0.18],
                       randomizer.uniform(0.007, 0.015), gold if index % 3 else mat)
        end = 17 + index % 7
        birth = 6 + index % 4
        window(spark, birth, end)
        keys(spark, "location", [(birth, start), (birth + 5, start + movement * 0.70),
                                 (end, start + movement + Vector((0, 0, -0.48)))])
        keys(spark, "scale", [(birth, (0.28,) * 3), (birth + 2, (1.0,) * 3), (end, (0.02,) * 3)])


def build(scene, fx, caster, target):
    steel = emit("Counter | Cold steel", (0.07, 0.62, 1.0), 3.8)
    white = emit("Counter | Parry white", (0.68, 0.90, 1.0), 4.8)
    scarlet = emit("Counter | Dark ember", (0.86, 0.025, 0.01), 2.0)
    gold = emit("Counter | White-hot gold", (1.0, 0.36, 0.055), 4.0)
    textured = blade_texture()
    catch(fx, steel, white)
    poses = [(5, 5, 0.00, 0.23, 0.42), (6, 6, 0.00, 0.53, 0.58),
             (7, 7, 0.00, 0.82, 0.70), (8, 9, 0.00, 1.00, 0.76),
             (10, 11, 0.10, 1.00, 0.60), (12, 13, 0.33, 1.00, 0.39),
             (14, 15, 0.55, 1.00, 0.23), (16, 17, 0.75, 1.00, 0.08)]
    for index, (birth, end, lo, hi, width) in enumerate(poses, 1):
        inner, outer = cut_outline(lo, hi, 3.87, width)
        blade = ribbon(fx, f"Counter | Scarved slash {index:02}", inner, outer, textured)
        window(blade, birth, end)
        filament = stroke(fx, f"Counter | Gold cutting edge {index:02}", outer[1:-1], 0.014, gold)
        window(filament, birth, end)
        if 2 <= index <= 6:
            trace_lo = max(0.0, lo - 0.06)
            echo_inner, echo_outer = cut_outline(trace_lo, max(trace_lo + 0.01, hi - 0.13), 3.55, width * 0.23, -0.27)
            echo = ribbon(fx, f"Counter | Ember aftertrail {index:02}", echo_inner, echo_outer, scarlet)
            window(echo, birth, end + 1)
    sparks(fx, scarlet, gold)
    light = point_light(fx, "Counter | Ember kick", (0, 3.35, 1.45), (1, 0.22, 0.045), 0, 0.50)
    keys(light.data, "energy", [(1, 0), (6, 0), (8, 95), (11, 24), (18, 0)])
    keys(caster, "rotation_euler", [(1, (0, 0, -0.15)), (4, (0, 0, -0.36)),
                                      (8, (0, 0, 0.57)), (20, (0, 0, 0.00))])
    keys(target, "rotation_euler", [(1, (0, 0, math.pi)), (7, (0, 0, math.pi)),
                                      (9, (-0.16, 0, math.pi + 0.2)), (22, (0, 0, math.pi))])
    return 8
