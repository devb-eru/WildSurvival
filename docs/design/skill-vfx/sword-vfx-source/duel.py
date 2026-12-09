"""A single-target challenge, shown with an illustrative early cancellation."""

import math
import random

import bpy
from mathutils import Vector

from library import emit, keys, mesh, reveal, stroke, window


LOCK_START = 7
CANCEL_START = 35


def socket(group, name, parent, offset=(0, 0, 0)):
    obj = bpy.data.objects.new(name, None)
    group.objects.link(obj)
    obj.parent = parent
    obj.location = offset
    obj.empty_display_size = 0.15
    return obj


def circle_arc(radius, start, end, elevation, steps):
    return [
        (radius * math.cos(angle), radius * math.sin(angle), elevation)
        for angle in (math.radians(start + (end - start) * step / steps) for step in range(steps + 1))
    ]


def ground_sigil(fx, target, crimson, shell, hot):
    pivot = socket(fx, "Duel | target sigil", target, (0, 0, 0.043))
    parts = []
    for quarter in range(4):
        bearing = 90 * quarter
        parts.append(stroke(fx, f"Duel | seal rim {quarter + 1}",
                            circle_arc(0.72, bearing + 9, bearing + 81, 0, 22), 0.015, crimson))
        parts.append(stroke(fx, f"Duel | etched inner rim {quarter + 1}",
                            circle_arc(0.59, bearing + 18, bearing + 72, 0.004, 14), 0.009, shell))
        angle = math.radians(bearing)
        outward = Vector((math.cos(angle), math.sin(angle), 0))
        across = Vector((-math.sin(angle), math.cos(angle), 0))
        rhombus = [outward * 0.75, outward * 0.67 + across * 0.057,
                   outward * 0.57, outward * 0.67 - across * 0.057]
        parts.append(stroke(fx, f"Duel | cardinal inset {quarter + 1}", rhombus, 0.011, hot, cyclic=True))
        for index, tick in enumerate((24, 31, 38, 47, 54, 61)):
            tick_angle = math.radians(bearing + tick)
            direction = Vector((math.cos(tick_angle), math.sin(tick_angle), 0))
            extent = 0.046 if index in (0, 3, 5) else 0.027
            line = (direction * (0.67 - extent), direction * 0.67)
            parts.append(stroke(fx, f"Duel | index mark {quarter + 1}.{index + 1}", line, 0.006, shell))
    for obj in parts:
        obj.parent = pivot
        window(obj, LOCK_START, CANCEL_START)
    keys(pivot, "scale", ((6, (0.63, 0.63, 1)), (9, (1.04, 1.04, 1)),
                          (12, (1, 1, 1)), (33, (1, 1, 1)), (35, (0.72, 0.72, 1))))


def target_brackets(fx, target, crimson, hot):
    for horizontal in (-1, 1):
        for vertical in (-1, 1):
            label = f"{horizontal:+d}{vertical:+d}"
            pivot = socket(fx, f"Duel | bracket lock {label}", target)
            base = Vector((horizontal * 0.48, -0.245, 1.02 + vertical * 0.54))
            inward = Vector((-horizontal, 0, 0))
            drop = Vector((0, 0, -vertical))
            points = (base + inward * 0.20, base + inward * 0.10, base + drop * 0.10, base + drop * 0.20)
            outer = stroke(fx, f"Duel | bracket {label}", points, 0.017, crimson)
            trim = stroke(fx, f"Duel | bracket inlay {label}", points[1:3], 0.009, hot)
            outer.parent = trim.parent = pivot
            for marker in (outer, trim):
                window(marker, LOCK_START, CANCEL_START - 1)
            away = (horizontal * 0.28, -0.05, vertical * 0.22)
            keys(pivot, "location", ((6, away), (10, (0, 0, 0)), (31, (0, 0, 0)),
                                     (34, (horizontal * 0.09, 0, vertical * 0.07))))


def claimant_badge(fx, caster, azure, ice):
    pivot = socket(fx, "Duel | claimant badge pivot", caster, (0, 0, 2.02))
    sword_outline = [
        (-0.028, 0, -0.12), (0.028, 0, -0.12), (0.028, 0, -0.049),
        (0.104, 0, -0.049), (0.104, 0, -0.012), (0.043, 0, -0.012),
        (0.043, 0, 0.105), (0, 0, 0.151), (-0.043, 0, 0.105),
        (-0.043, 0, -0.012), (-0.104, 0, -0.012), (-0.104, 0, -0.049),
        (-0.028, 0, -0.049),
    ]
    badge = stroke(fx, "Duel | claimant sword outline", sword_outline, 0.012, azure, cyclic=True)
    glint = stroke(fx, "Duel | claimant sword spine",
                   [(0, -0.005, 0.007), (0, -0.005, 0.111), (0, -0.005, 0.144)], 0.008, ice)
    badge.parent = glint.parent = pivot
    for obj in (badge, glint):
        window(obj, LOCK_START + 1, CANCEL_START - 1)
    keys(pivot, "location", ((8, (0, 0, 1.96)), (14, (0, 0, 2.13)),
                             (24, (0, 0, 2.06)), (32, (0, 0, 2.13)), (34, (0, 0, 2.15))))
    keys(pivot, "rotation_euler", ((8, (0, 0, -0.37)), (34, (0, 0, 0.36))))
    keys(pivot, "scale", ((8, (0.06,) * 3), (11, (1.07,) * 3), (15, (1,) * 3), (34, (0.65,) * 3)))


def targeting_line(fx, caster, target, crimson, shell, hot):
    source = caster.location + Vector((0.32, 0.75, 1.12))
    destination = target.location + Vector((0, -0.21, 1.03))
    route = [
        source.lerp(destination, fraction) + Vector((offset * direction, 0, offset * 0.35))
        for fraction, offset, direction in ((0, 0, 0), (0.16, 0.036, -1), (0.33, 0.023, 1),
                                            (0.56, 0.028, -1), (0.74, 0.018, 1), (1, 0, 0))
    ]
    signal = stroke(fx, "Duel | challenge thread", route, 0.022, crimson)
    flash = stroke(fx, "Duel | thread core", route, 0.008, hot)
    guide = stroke(fx, "Duel | etched return streak",
                   [point + Vector((0.032, 0, -0.040)) for point in route[1:]], 0.009, shell)
    for obj, start, arrival, end in ((signal, 5, 7, 9), (flash, 5, 7, 8), (guide, 6, 8, 9)):
        window(obj, start, end)
        reveal(obj, start - 1, arrival)
        keys(obj.data, "bevel_depth", ((arrival, obj.data.bevel_depth), (end + 1, 0.002)))

    for name, center, first, last in (("sword glimmer", source, 2, 7),
                                      ("target lock", destination, 7, 11)):
        ring = socket(fx, f"Duel | {name} pivot", None, center)
        for axis in (Vector((1, 0, 0)), Vector((0, 0, 1))):
            for sign in (-1, 1):
                part = stroke(fx, f"Duel | {name} flare", [axis * (sign * offset) for offset in (0.025, 0.135)],
                              0.012, hot)
                part.parent = ring
                window(part, first, last)
        keys(ring, "scale", ((first, (0.28,) * 3), (first + 2, (1,) * 3), (last + 1, (0.06,) * 3)))


def cancel_shards(fx, target, hot, crimson, shell):
    randomizer = random.Random(4105)
    for index in range(16):
        material = (shell, crimson, hot, shell)[index % 4]
        angle = math.tau * index / 16 + randomizer.uniform(-0.13, 0.13)
        radial = Vector((math.cos(angle), math.sin(angle), 0))
        height = randomizer.uniform(0.05, 0.93)
        origin = target.location + radial * randomizer.uniform(0.41, 0.70) + Vector((0, 0, height))
        obj = mesh(fx, f"Duel | broken seal shard {index + 1:02d}",
                   [(-0.032, 0, 0), (0.014, 0, -0.07), (0.035, 0.012, 0.06), (-0.014, 0.019, 0.10)],
                   [(0, 1, 2), (0, 2, 3)], material)
        rotation = (randomizer.uniform(-1, 1), angle, randomizer.uniform(-0.5, 0.5))
        first = CANCEL_START + index % 3
        final = first + randomizer.randint(5, 9)
        end = origin + radial * randomizer.uniform(0.32, 0.65) + Vector((0, 0, randomizer.uniform(-0.41, 0.10)))
        end.z = max(0.025, end.z)
        apex = origin.lerp(end, 0.44) + Vector((0, 0, 0.13))
        window(obj, first, final)
        keys(obj, "location", ((first, origin), (first + 3, apex), (final, end)))
        keys(obj, "rotation_euler", ((first, rotation),
                                     (final, (rotation[0] + 1.1, rotation[1] + 2.4, rotation[2] - 1.7))))
        size = randomizer.uniform(0.55, 1.0)
        keys(obj, "scale", ((first, (size,) * 3), (final, (0.02,) * 3)))


def build(scene, fx, caster, target):
    crimson = emit("Duel | lacquer red", (0.93, 0.011, 0.066), 3.2)
    shell = emit("Duel | burgundy inlay", (0.56, 0.016, 0.064), 1.8)
    hot = emit("Duel | rose-white core", (1.0, 0.24, 0.22), 4.1)
    azure = emit("Duel | sapphire claimant", (0.025, 0.35, 0.93), 2.8)
    ice = emit("Duel | claimant glint", (0.35, 0.76, 1.0), 3.4)
    ground_sigil(fx, target, crimson, shell, hot)
    target_brackets(fx, target, crimson, hot)
    claimant_badge(fx, caster, azure, ice)
    targeting_line(fx, caster, target, crimson, shell, hot)
    cancel_shards(fx, target, hot, crimson, shell)
    scene.frame_end = 49
    scene["design_duration_ticks"] = 160
    scene["review_playback"] = "Shows an example early cancel at frame 35; normal mark: 160 ticks."
    for frame, name in ((1, "Aim"), (5, "Signal"), (7, "Lock"), (12, "Mark"), (35, "Early cancel"), (47, "Clear")):
        scene.timeline_markers.new(name, frame=frame)
    return 9
