"""집결 돌진 — a drawn lightning thrust and two peeling contrails."""

import math
import random

from library import emit, image_material, keys, mesh, ribbon, stroke, window


def thrust_strip(group, name, bow, half_height, material):
    lower, upper = [], []
    for step in range(33):
        t = step / 32
        arch = math.sin(math.pi * t)
        x = bow * arch
        z = 0.16 * arch + 0.14 * t
        # Bank the brush around the flight axis so its forks read from above and from the side.
        bank = (0.54 - 0.25 * t) * half_height
        lower.append((x + bank, t, z - half_height))
        upper.append((x - bank, t, z + half_height))
    return ribbon(group, name, lower, upper, material)


def dash(group, bolt, wake):
    blade = thrust_strip(group, "FX_Thrust | drawn lightning", 0.24, 0.92, bolt)
    # Each row fixes the painted tail and tip to the same tick as the moving sword.
    poses = [(6, -0.30, 0.48, 0.33), (7, -0.40, 1.96, 0.66),
             (8, -0.47, 3.76, 0.91), (9, -0.52, 5.46, 1.0),
             (11, -0.24, 5.64, 0.95), (14, 1.82, 5.57, 0.54),
             (17, 4.52, 5.48, 0.14), (18, 5.24, 5.45, 0.025)]
    keys(blade, "location", [(f, (0.32, tail, 1.02)) for f, tail, _, _ in poses], "LINEAR")
    keys(blade, "scale", [(f, (width, tip - tail, width)) for f, tail, tip, width in poses], "LINEAR")
    window(blade, 6, 18)

    for beat, side, start_y in ((7, -1, -0.62), (8, 1, 1.18)):
        wisp = thrust_strip(group, f"FX_Wake | split {beat}", side * 0.26, 0.35, wake)
        keys(wisp, "location", [(beat, (side * 0.22, start_y, 0.53)),
                                (beat + 3, (side * 0.73, start_y + 0.28, 0.48)),
                                (beat + 9, (side * 1.12, start_y + 1.46, 0.28))])
        keys(wisp, "scale", [(beat, (0.5, 0.97, 0.55)), (beat + 2, (1.0, 2.45, 1.0)),
                             (beat + 6, (0.60, 2.04, 0.55)), (beat + 9, (0.08, 0.44, 0.08))])
        window(wisp, beat, beat + 9)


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
        shard = mesh(group, f"FX_Ion chip {index + 1:02d}", points,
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


def target_mark(group, target, scarlet, core, ember):
    # Faceted pin suspended above the actor, with a dark gap around the bright central chevron.
    icon = stroke(group, "FX_Target | faceted diamond",
                  [(0.0, 0, 0.27), (0.20, 0, 0.0), (0.0, 0, -0.23), (-0.20, 0, 0)],
                  0.026, scarlet, cyclic=True)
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
    bolt = image_material("Lunge | Electric blade", "lunge.png", 2.55)
    wake = image_material("Lunge | Afterimage", "lunge.png", 1.22)
    scarlet = emit("Lunge | Scarlet charge", (0.75, 0.011, 0.018), 2.15)
    core = emit("Lunge | Hot contact", (1.0, 0.20, 0.18), 2.80)
    ember = emit("Lunge | Ember sparks", (0.48, 0.006, 0.014), 2.00)
    keys(caster, "location",
         [(1, (0, 0, 0)), (6, (0, 0, 0)), (7, (0, 1.15, 0)),
          (8, (0, 2.95, 0)), (9, (0, 4.65, 0)), (48, (0, 4.65, 0))], "LINEAR")

    for index, (start_angle, end_angle) in enumerate(((20, 156), (207, 350))):
        charge = ground_arc(fx, f"FX_Charge | grip {index + 1}", (0, 0, 0.065),
                            start_angle, end_angle, 0.25, 0.11, wake)
        start = 1 + index
        keys(charge, "scale", [(start, (0.93, 0.93, 1)), (6, (0.36, 0.36, 0.9)),
                               (8, (0.16, 0.18, 0.34))])
        window(charge, start, 8)

    dash(fx, bolt, wake)

    for index, (first, last) in enumerate(((-19, 104), (113, 200), (225, 322))):
        ring = ground_arc(fx, f"FX_Landing | shock ring {index + 1}", (0, 4.62, 0.057),
                          first, last, 0.30, 0.12, wake)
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

    shards(fx, (ember, core, scarlet))
    target_mark(fx, target, scarlet, core, ember)
    scene.frame_end = 48
    return 11
