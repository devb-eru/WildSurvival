"""집결 돌진 — three amber wakes and a grounded landing."""

import math
import random

from library import emit, keys, mesh, reveal, ribbon, stroke, window


def lane_wake(group, name, center_y, beat, handedness, scale, materials):
    gold, core, ember = materials
    rim_left, rim_right, seam = [], [], []
    for step in range(25):
        t = step / 24
        side = 2 * t - 1
        x = handedness * side * 0.99 * scale
        y = -0.54 * side ** 2 + 0.25 * side
        z = 0.78 + 0.27 * side + 0.24 * math.sin(math.pi * t)
        taper = math.sin(math.pi * t) ** 0.72
        rim_left.append((x, y - 0.18 * taper, z - 0.19 * taper))
        rim_right.append((x, y + 0.10 * taper, z + 0.10 * taper))
        seam.append((x, y + 0.045 * taper, z + 0.04 * taper))
    band = ribbon(group, name, rim_left, rim_right, gold)
    band.location.y = center_y
    window(band, beat, beat + 9)
    keys(band, "scale", [(beat, (0.72, 0.78, 0.92)), (beat + 2, (1.0, 1.0, 1.0)),
                         (beat + 6, (1.21, 0.65, 0.67)), (beat + 9, (1.31, 0.20, 0.28))])

    accent = stroke(group, name + " | bright edge", seam[2:-2], 0.020 * scale, core)
    accent.parent = band
    reveal(accent, beat, beat + 1)
    window(accent, beat, beat + 5)

    lower = [(x * 1.04, y - 0.20, z - 0.23) for x, y, z in seam]
    fringe = stroke(group, name + " | amber after-trail", lower[1:-1], 0.011 * scale, ember)
    fringe.parent = band
    reveal(fringe, beat, beat + 2)
    window(fringe, beat, beat + 8)


def ground_arc(group, name, center, start, end, width, height, mat):
    inner, outer = [], []
    for step in range(25):
        progress = step / 24
        theta = math.radians(start + (end - start) * progress)
        taper = math.sin(math.pi * progress) ** 0.72
        dx, dy = math.cos(theta), math.sin(theta)
        inner.append((dx * (1 - width * taper), dy * (1 - width * taper), 0.0))
        outer.append((dx, dy, height * taper))
    obj = ribbon(group, name, inner, outer, mat)
    obj.location = center
    return obj


def shards(group, materials):
    rng = random.Random(205)
    for index in range(23):
        side = 1 if index % 2 else -1
        contact = index >= 13
        start = 6 + index % 4 if not contact else 10 + index % 2
        end = start + rng.randint(5, 11)
        width = rng.uniform(0.014, 0.036)
        length = width * rng.uniform(2.6, 5.0)
        center_y = 4.57 if contact else (0.20 + (index % 3) * 1.5)
        start_pos = (side * rng.uniform(0.18, 0.50), center_y, rng.uniform(0.08, 0.22))
        direction_x = side * rng.uniform(0.5, 1.5)
        direction_y = rng.uniform(-0.72, 0.80) if contact else -rng.uniform(0.65, 1.22)
        points = [(0, -length, 0), (-width, length * 0.5, 0), (width, length * 0.5, 0),
                  (0, 0, width * 0.78)]
        shard = mesh(group, f"FX_Gold chip {index + 1:02d}", points,
                     [(0, 2, 1), (0, 1, 3), (0, 3, 2), (1, 2, 3)], materials[index % len(materials)])
        shard.rotation_euler = (0.38, -0.3 * side, math.atan2(direction_x, direction_y))
        x, y, z = start_pos
        keys(shard, "location", [(start, start_pos),
                                 (start + (end - start) // 2,
                                  (x + direction_x * 0.64, y + direction_y * 0.68,
                                   z + rng.uniform(0.14, 0.58))),
                                 (end, (x + direction_x, y + direction_y, 0.045))], "LINEAR")
        keys(shard, "scale", [(start, (0.64, 0.8, 0.7)), (start + 2, (1.0, 1.16, 1.0)),
                              (end, (0.04, 0.12, 0.04))])
        window(shard, start, end)


def target_mark(group, target, gold, core, ember):
    # Faceted pin suspended above the actor, with a dark gap around the bright central chevron.
    icon = stroke(group, "FX_Target | faceted diamond",
                  [(0.0, 0, 0.27), (0.20, 0, 0.0), (0.0, 0, -0.23), (-0.20, 0, 0)],
                  0.026, gold, cyclic=True)
    icon.parent = target
    icon.location = (0, -0.22, 2.10)
    pin = stroke(group, "FX_Target | glowing chevron",
                 [(-0.090, -0.01, 0.05), (0, -0.01, -0.07), (0.09, -0.01, 0.05)], 0.019, core)
    pin.parent = icon
    flecks = stroke(group, "FX_Target | upper ticks",
                    [(-0.095, 0, 0.23), (0, 0, 0.34), (0.095, 0, 0.23)], 0.011, ember)
    flecks.parent = icon
    keys(icon, "scale", [(10, (0.25, 0.8, 0.35)), (12, (1.12, 1.0, 1.16)),
                         (15, (0.80, 1.0, 0.82)), (29, (0.89, 1.0, 0.93)),
                         (42, (0.8, 1.0, 0.82)), (48, (0.01, 0.1, 0.03))])
    for part in (icon, pin, flecks):
        window(part, 10, 48)


def build(scene, fx, caster, target):
    gold = emit("Lunge | Honey steel", (1.0, 0.37, 0.031), 2.35)
    core = emit("Lunge | White gold", (1.0, 0.82, 0.30), 3.3)
    ember = emit("Lunge | Burnt amber", (1.0, 0.15, 0.017), 1.75)
    warm = emit("Lunge | Sand glow", (0.86, 0.28, 0.053), 0.86)
    keys(caster, "location",
         [(1, (0, 0, 0)), (6, (0, 0, 0)), (7, (0, 1.15, 0)),
          (8, (0, 2.95, 0)), (9, (0, 4.65, 0)), (48, (0, 4.65, 0))], "LINEAR")

    for index, (start_angle, end_angle) in enumerate(((20, 156), (207, 350))):
        charge = ground_arc(fx, f"FX_Charge | grip {index + 1}", (0, 0, 0.065),
                            start_angle, end_angle, 0.13, 0.06, gold)
        start = 1 + index
        keys(charge, "scale", [(start, (0.93, 0.93, 1)), (6, (0.36, 0.36, 0.9)),
                               (8, (0.16, 0.18, 0.34))])
        window(charge, start, 8)

    # Four narrow, offset strands pull the eye along the low forward lane.
    for index, (x, end_y, z) in enumerate(((-0.60, 4.86, 0.19), (0.42, 5.10, 0.23),
                                           (-0.25, 4.05, 0.10), (0.71, 4.60, 0.095))):
        start_y = -0.43 + 0.19 * index
        points = [(x * 0.53, start_y, z + 0.025), (x, 1.42, z),
                  (x * 1.03, 3.07, z), (x * 0.78, end_y, z + 0.03)]
        streak = stroke(fx, f"FX_Lane | airflow {index + 1}", points,
                        0.025 if index < 2 else 0.014, gold if index < 2 else warm)
        reveal(streak, 6 + index % 2, 10 + index % 2)
        window(streak, 6 + index % 2, 15 + index)
        keys(streak.data, "bevel_depth",
             [(10 + index % 2, 0.025 if index < 2 else 0.014), (15 + index, 0.001)], "LINEAR")

    for index, (center, side, scale) in enumerate(((1.06, 1, 0.82), (2.73, -1, 0.94), (4.35, 1, 1.15))):
        lane_wake(fx, f"FX_Wake | beat {index + 1}", center, 7 + index, side, scale, (gold, core, ember))

    for index, (first, last) in enumerate(((-19, 104), (113, 200), (225, 322))):
        ring = ground_arc(fx, f"FX_Landing | shock ring {index + 1}", (0, 4.62, 0.057),
                          first, last, 0.19, 0.068, gold if index != 1 else ember)
        keys(ring, "scale", [(10, (0.31, 0.30, 0.84)), (13, (1.11, 1.02, 1.0)),
                             (18, (1.66, 1.53, 0.72)), (21, (1.87, 1.70, 0.48))])
        window(ring, 10, 20 + index % 2)

    for index, theta in enumerate((32, 151, 277)):
        angle = math.radians(theta)
        x, y = math.cos(angle), math.sin(angle)
        flare = ribbon(fx, f"FX_Landing | impact needle {index + 1}",
                       [(0, 0, 0), (0.51*x - 0.045*y, 0.51*y + 0.045*x, 0.10), (1.04*x, 1.04*y, 0.24)],
                       [(0, 0, 0), (0.51*x + 0.045*y, 0.51*y - 0.045*x, 0.24), (1.04*x, 1.04*y, 0.24)],
                       core)
        flare.location = (0, 4.62, 0.11)
        keys(flare, "scale", [(10, (0.85, 0.85, 1.73)), (11, (1.16, 1.16, 1.12)),
                              (14, (1.37, 1.37, 0.20))])
        window(flare, 10, 13)

    shards(fx, (gold, core, ember))
    target_mark(fx, target, gold, core, ember)
    scene.frame_end = 48
    return 11
