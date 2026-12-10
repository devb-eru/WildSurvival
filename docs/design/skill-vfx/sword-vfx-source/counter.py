"""Guard cut: scarlet catch, asymmetric crimson sweep and break sparks."""

import math
import random

from mathutils import Vector

from library import emit, image_material, keys, mesh, point_light, reveal, ribbon, stroke, window


def cut_outline(start, end, radius, width, lift=0):
    inner, outer = [], []
    for step in range(33):
        fraction = step / 32
        travel = start + (end - start) * fraction
        theta = math.radians(35 - 70 * travel)
        x, y = math.sin(theta), math.cos(theta)
        # Dip through the contact point, then flick the tip up past the far shoulder.
        height = 0.85 + 1.13 * (2 * travel - 0.72) ** 2 + lift
        taper = 0.45 + 0.55 * math.sin(math.pi * fraction) ** 0.72
        inner.append((x * (radius - width * taper), y * (radius - width * taper), height - width * 0.34 * taper))
        outer.append((x * radius, y * radius, height + width * 0.27 * taper))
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
    star = mesh(fx, "Parry | Hot cross flash", shape, [tuple(range(8))], white)
    star.location = origin
    window(star, 4, 8)
    keys(star, "scale", [(4, (0.2,) * 3), (5, (1.15,) * 3), (8, (0.01,) * 3)])
    light = point_light(fx, "Parry | Light spill", origin, (1.0, 0.025, 0.03), 0, 0.22)
    keys(light.data, "energy", [(1, 0), (4, 0), (5, 65), (8, 0)])


def sparks(fx, mat, glint):
    randomizer = random.Random(71)
    for index in range(23):
        angle = randomizer.uniform(-1.2, 1.2)
        speed = randomizer.uniform(0.45, 1.9)
        start = Vector((randomizer.uniform(-0.64, 0.64), 3.17, randomizer.uniform(0.80, 1.38)))
        movement = Vector((math.sin(angle) * speed, math.cos(angle) * speed * 0.61,
                           randomizer.uniform(0.24, 1.15)))
        spark = stroke(fx, f"Break | Glint {index + 1:02}", [Vector(), -movement.normalized() * speed * 0.18],
                       randomizer.uniform(0.007, 0.015), glint if index % 3 else mat)
        end = 17 + index % 7
        birth = 6 + index % 4
        window(spark, birth, end)
        keys(spark, "location", [(birth, start), (birth + 5, start + movement * 0.70),
                                 (end, start + movement + Vector((0, 0, -0.48)))])
        keys(spark, "scale", [(birth, (0.28,) * 3), (birth + 2, (1.0,) * 3), (end, (0.02,) * 3)])


def build(scene, fx, caster, target):
    steel = emit("Counter | Scarlet guard", (0.85, 0.012, 0.020), 3.8)
    white = emit("Counter | Parry flare", (1.0, 0.26, 0.22), 4.8)
    crimson = emit("Counter | Garnet fragments", (0.55, 0.008, 0.015), 2.2)
    glint = emit("Counter | Scarlet glint", (1.0, 0.11, 0.10), 3.4)
    textured = image_material("Counter | Ruby cut", "counter.png", 2.35)
    catch(fx, steel, white)
    poses = [(5, 5, 0.00, 0.23, 0.42), (6, 6, 0.00, 0.53, 0.58),
             (7, 7, 0.00, 0.82, 0.70), (8, 9, 0.00, 1.00, 0.76),
             (10, 11, 0.10, 1.00, 0.60), (12, 13, 0.33, 1.00, 0.39),
             (14, 15, 0.55, 1.00, 0.23), (16, 17, 0.75, 1.00, 0.08)]
    for index, (birth, end, lo, hi, width) in enumerate(poses, 1):
        inner, outer = cut_outline(lo, hi, 3.87, width * 1.85)
        blade = ribbon(fx, f"Counter | Painted slash {index:02}", inner, outer, textured)
        window(blade, birth, end)
        if 2 <= index <= 6:
            trace_lo = max(0.0, lo - 0.06)
            echo_inner, echo_outer = cut_outline(trace_lo, max(trace_lo + 0.01, hi - 0.13), 3.55, width * 0.65, -0.37)
            echo = ribbon(fx, f"Counter | Crimson aftertrail {index:02}", echo_inner, echo_outer, textured)
            window(echo, birth, end + 1)
    sparks(fx, crimson, glint)
    light = point_light(fx, "Counter | Ruby light spill", (0, 3.35, 1.45), (1.0, 0.018, 0.025), 0, 0.50)
    keys(light.data, "energy", [(1, 0), (6, 0), (8, 95), (11, 24), (18, 0)])
    keys(caster, "rotation_euler", [(1, (0, 0, -0.15)), (4, (0, 0, -0.36)),
                                      (8, (0, 0, 0.57)), (20, (0, 0, 0.00))])
    keys(target, "rotation_euler", [(1, (0, 0, math.pi)), (7, (0, 0, math.pi)),
                                      (9, (-0.16, 0, math.pi + 0.2)), (22, (0, 0, math.pi))])
    return 8
