"""A single-target challenge, shown with an illustrative early cancellation."""

import math
import random

import bpy
from mathutils import Vector

from library import emit, image_material, keys, mesh, reveal, ribbon, stroke, window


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


def target_seal(fx, target, scarlet, hot):
    ground = socket(fx, "Duel | seal footprint", target, (0, 0, 0.043))
    for index in range(4):
        bearing = index * 90
        rim = stroke(fx, f"Duel | footprint arc {index + 1}",
                     circle_arc(0.72, bearing + 12, bearing + 70, 0, 18), 0.009, scarlet)
        angle = math.radians(bearing)
        radial = Vector((math.cos(angle), math.sin(angle), 0))
        across = Vector((-math.sin(angle), math.cos(angle), 0))
        points = [radial * 0.72 + across * 0.045, radial * 0.60, radial * 0.72 - across * 0.045]
        tooth = stroke(fx, f"Duel | seal tooth {index + 1}", points, 0.010, hot)
        for obj in (rim, tooth):
            obj.parent = ground
            window(obj, LOCK_START, CANCEL_START)
    keys(ground, "scale", ((6, (0.63, 0.63, 1)), (9, (1.04, 1.04, 1)),
                           (12, (1, 1, 1)), (32, (1, 1, 1)), (35, (0.72, 0.72, 1))))

    # The orbit is a physical inclined plane around the target. Its near and far
    # sides can occlude and pass behind the armor as the review camera moves.
    pivot = socket(fx, "Duel | orbit bearing", target, (0, 0, 1.02))
    pivot.rotation_euler = Vector((-0.46, 0.60, 0.65)).to_track_quat("Z", "Y").to_euler()
    ink = image_material("Duel | Ruby orbit", "duel.png", strength=2.3)
    radius = 1.25
    orbit = ribbon(fx, "Duel | Challenge orbit", [(-radius, -radius, 0), (radius, -radius, 0)],
                   [(-radius, radius, 0), (radius, radius, 0)], ink)
    orbit.parent = pivot
    window(orbit, LOCK_START, CANCEL_START)
    keys(orbit, "scale", ((7, (0.48,) * 3), (9, (1.08,) * 3), (12, (1,) * 3),
                          (32, (1,) * 3), (35, (0.40,) * 3)))
    keys(orbit, "rotation_euler", ((7, (0, 0, -0.70)), (10, (0, 0, -0.14)),
                                   (32, (0, 0, 0.53)), (35, (0, 0, 0.93))))


def claimant_badge(fx, caster, outline, glint_material):
    pivot = socket(fx, "Duel | claimant badge pivot", caster, (0, 0, 2.02))
    sword_outline = [
        (-0.028, 0, -0.12), (0.028, 0, -0.12), (0.028, 0, -0.049),
        (0.104, 0, -0.049), (0.104, 0, -0.012), (0.043, 0, -0.012),
        (0.043, 0, 0.105), (0, 0, 0.151), (-0.043, 0, 0.105),
        (-0.043, 0, -0.012), (-0.104, 0, -0.012), (-0.104, 0, -0.049),
        (-0.028, 0, -0.049),
    ]
    badge = stroke(fx, "Duel | claimant sword outline", sword_outline, 0.012, outline, cyclic=True)
    glint = stroke(fx, "Duel | claimant sword spine",
                   [(0, -0.005, 0.007), (0, -0.005, 0.111), (0, -0.005, 0.144)], 0.008, glint_material)
    badge.parent = glint.parent = pivot
    for obj in (badge, glint):
        window(obj, LOCK_START + 1, CANCEL_START - 1)
    keys(pivot, "location", ((8, (0, 0, 1.96)), (14, (0, 0, 2.13)),
                             (24, (0, 0, 2.06)), (32, (0, 0, 2.13)), (34, (0, 0, 2.15))))
    keys(pivot, "rotation_euler", ((8, (0, 0, -0.37)), (34, (0, 0, 0.36))))
    keys(pivot, "scale", ((8, (0.06,) * 3), (11, (1.07,) * 3), (15, (1,) * 3), (34, (0.65,) * 3)))


def targeting_line(fx, caster, target, scarlet, shell, hot):
    source = caster.location + Vector((0.32, 0.75, 1.12))
    destination = target.location + Vector((0, -0.21, 1.03))
    route = [
        source.lerp(destination, fraction) + Vector((offset * direction, 0, offset * 0.35))
        for fraction, offset, direction in ((0, 0, 0), (0.16, 0.036, -1), (0.33, 0.023, 1),
                                            (0.56, 0.028, -1), (0.74, 0.018, 1), (1, 0, 0))
    ]
    signal = stroke(fx, "Duel | challenge thread", route, 0.022, scarlet)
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


def cancel_shards(fx, target, hot, scarlet, shell):
    randomizer = random.Random(4105)
    for index in range(16):
        material = (shell, scarlet, hot, shell)[index % 4]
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
    scarlet = emit("Duel | Ruby", (0.80, 0.012, 0.018), 2.5)
    shell = emit("Duel | Garnet afterimage", (0.33, 0.004, 0.012), 1.6)
    hot = emit("Duel | Flare core", (1.0, 0.16, 0.14), 3.4)
    outline = emit("Duel | claimant outline", (0.65, 0.014, 0.019), 2.8)
    glint = emit("Duel | claimant glint", (1.0, 0.26, 0.22), 3.4)
    target_seal(fx, target, scarlet, hot)
    claimant_badge(fx, caster, outline, glint)
    targeting_line(fx, caster, target, scarlet, shell, hot)
    cancel_shards(fx, target, hot, scarlet, shell)
    scene.frame_end = 49
    scene["design_duration_ticks"] = 160
    scene["review_playback"] = "Shows an example early cancel at frame 35; normal mark: 160 ticks."
    for frame, name in ((1, "Aim"), (5, "Signal"), (7, "Lock"), (12, "Mark"), (35, "Early cancel"), (47, "Clear")):
        scene.timeline_markers.new(name, frame=frame)
    return 9
