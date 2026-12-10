"""Build the editable four-scene Blender review project. Run inside Blender."""

import argparse
import math
import os
import sys
from pathlib import Path

import bpy

SOURCE = Path(__file__).resolve().parent
sys.path.insert(0, str(SOURCE))
sys.dont_write_bytecode = True

import counter
import duel
import lunge
import ward
from library import aim, box, emit, empty, group, keys, mesh, stroke, surface


SHOTS = (
    ("01 받아치기 베기", "guard-cut", counter, 34, 3.20, (6.6, -7.7, 7.06), (0, 1.85, 1.34), 8.55,
     ((1, "Ready"), (4, "Parry"), (5, "Cut starts"), (8, "Full sweep"), (18, "Ribbon clear"))),
    ("02 집결 돌진", "rally-lunge", lunge, 48, 5.15, (7.9, -7.4, 7), (0, 2.75, 0.64), 9.95,
     ((1, "Charge"), (7, "Dash"), (10, "Impact / mark"), (18, "Wake fades"))),
    ("03 선회 방벽", "turning-guard", ward, 42, 3.25, (7.7, -8.0, 7.6), (0, 0.70, 0.68), 9.7,
     ((2, "Prime"), (5, "Sweep"), (10, "Ward on"), (16, "Deflect"), (30, "Ward off"), (38, "Clear"))),
    ("04 결투 표식", "focused-duel", duel, 49, 4.65, (7.0, -8.1, 6.15), (0, 2.38, 0.82), 8.65,
     ((1, "Aim"), (5, "Signal"), (7, "Lock"), (12, "Mark"), (35, "Early cancel"), (47, "Clear"))),
)


def materials():
    return {
        "floor": surface("Arena | Blue-black basalt", (0.017, 0.023, 0.037), 0.16, 0.80),
        "seam": surface("Arena | Recessed joints", (0.008, 0.012, 0.021), 0.05, 0.85),
        "marker": surface("Arena | Machined markings", (0.075, 0.105, 0.142), 0.47, 0.48),
        "tunic": surface("Caster | Midnight wool", (0.028, 0.079, 0.142), 0.10),
        "steel": surface("Caster | Brushed steel", (0.23, 0.38, 0.47), 0.70, 0.39),
        "lining": surface("Caster | Gold seams", (0.40, 0.20, 0.058), 0.54, 0.48),
        "boot": surface("Boots | Black leather", (0.018, 0.026, 0.040), 0.05),
        "target": surface("Target | Dark plum armor", (0.146, 0.062, 0.106), 0.20, 0.54),
        "trim": surface("Target | Dull copper", (0.35, 0.155, 0.10), 0.55, 0.46),
        "face": surface("Masks | Muted steel", (0.095, 0.122, 0.146), 0.37, 0.55),
        "visor": emit("Visor | Pale ice", (0.18, 0.61, 0.85), 1.2),
    }


def attach(collection, root, name, center, size, mat):
    obj = box(collection, name, center, size, mat)
    obj.parent = root
    return obj


def fighter(collection, name, place, mats, enemy=False):
    root = empty(collection, f"{name} | Pose root", place)
    root.rotation_euler.z = math.pi if enemy else 0.0
    main = mats["target" if enemy else "tunic"]
    metal = mats["trim" if enemy else "steel"]
    attach(collection, root, f"{name} | Torso", (0, 0, 1.10), (0.53, 0.33, 0.58), main)
    attach(collection, root, f"{name} | Armor breastplate", (0, 0.178, 1.16), (0.45, 0.08, 0.34), metal)
    attach(collection, root, f"{name} | Belt", (0, 0, 0.875), (0.57, 0.365, 0.07), mats["lining"])
    helmet = empty(collection, f"{name} | Head pivot", (0, 0, 1.57))
    helmet.parent = root
    attach(collection, helmet, f"{name} | Helmet", (0, 0, 0), (0.36, 0.35, 0.35), metal)
    attach(collection, helmet, f"{name} | Face plate", (0, 0.177, 0.01), (0.29, 0.028, 0.225), mats["face"])
    attach(collection, helmet, f"{name} | Visor slit", (0, 0.194, 0.041), (0.20, 0.018, 0.030),
           mats["trim"] if enemy else mats["visor"])
    arms, legs = [], []
    for tag, sign in (("L", -1), ("R", 1)):
        arm = empty(collection, f"{name} | Arm {tag}", (0.335 * sign, 0.011, 1.35))
        arm.parent = root
        attach(collection, arm, f"{name} | Sleeve {tag}", (0, 0, -0.23), (0.17, 0.185, 0.53), main)
        attach(collection, arm, f"{name} | Shoulder plate {tag}", (0.012 * sign, 0, -0.055),
               (0.22, 0.237, 0.16), metal)
        attach(collection, arm, f"{name} | Glove {tag}", (0, 0.025, -0.46), (0.168, 0.18, 0.15), mats["boot"])
        leg = empty(collection, f"{name} | Leg {tag}", (0.155 * sign, 0, 0.81))
        leg.parent = root
        attach(collection, leg, f"{name} | Trouser {tag}", (0, 0, -0.32), (0.225, 0.24, 0.68), main)
        attach(collection, leg, f"{name} | Boot {tag}", (0, 0.066, -0.71), (0.24, 0.34, 0.20), mats["boot"])
        arms.append(arm)
        legs.append(leg)
    if not enemy:
        grip = empty(collection, f"{name} | Sword grip", (0, 0.085, -0.46))
        grip.parent = arms[1]
        attach(collection, grip, "Sword | Hilt", (0, 0.015, 0), (0.06, 0.27, 0.07), mats["boot"])
        attach(collection, grip, "Sword | Quillons", (0, 0.145, 0), (0.27, 0.065, 0.065), mats["lining"])
        verts = [(-0.082, 0.18, 0), (0.082, 0.18, 0), (0.084, 0.77, 0), (0, 0.96, 0),
                 (-0.084, 0.77, 0), (0, 0.18, 0.037), (0, 0.78, 0.027), (0, 0.18, -0.037),
                 (0, 0.78, -0.027)]
        faces = [(0, 5, 6, 4), (5, 1, 2, 6), (4, 6, 3), (6, 2, 3), (0, 4, 8, 7), (7, 8, 2, 1),
                 (4, 3, 8), (8, 3, 2), (0, 7, 1, 5)]
        sword = mesh(collection, "Sword | Faceted blade", verts, faces, metal)
        sword.parent = grip
        attach(collection, grip, "Sword | Inset", (0, 0.38, 0.036), (0.021, 0.30, 0.010), mats["lining"])
    return root, arms, legs


def pose_cast(slug, arms, legs):
    motions = {
        "guard-cut": [(1, (0.15, 0.1, 0.01)), (4, (-0.75, -0.78, 0.64)),
                      (6, (0.35, -0.33, -0.34)), (8, (0.96, 0.16, -0.74)), (23, (0.15, 0.1, 0.01))],
        "rally-lunge": [(1, (0.18, 0, 0.08)), (6, (-0.52, 0.27, -0.52)),
                        (8, (1.0, 0, -0.13)), (11, (0.79, 0, -0.11)), (24, (0.18, 0, 0.08))],
        "turning-guard": [(1, (0.2, 0.1, 0.04)), (4, (-0.35, 0.3, -0.9)),
                          (10, (0.66, 0.34, -0.25)), (27, (0.4, 0.01, 0.12)), (37, (0.2, 0.1, 0.04))],
        "focused-duel": [(1, (0.22, 0.1, 0.04)), (5, (0.48, -0.10, 0.04)),
                         (12, (0.28, 0.04, 0.03)), (39, (0.18, 0.1, 0.03))],
    }
    keys(arms[1], "rotation_euler", motions[slug])
    if slug == "rally-lunge":
        for sign, leg in zip((-1, 1), legs, strict=True):
            keys(leg, "rotation_euler", [(1, (0, 0, 0)), (7, (0.38 * sign, 0, 0)),
                                         (9, (-0.49 * sign, 0, 0)), (13, (0.12 * sign, 0, 0)), (20, (0, 0, 0))])


def arena(scene, mats):
    stage = group(scene.collection, "COL_Arena")
    box(stage, "Basalt surface", (0, 1, -0.24), (200, 200, 0.46), mats["floor"])
    for number in range(-10, 11):
        box(stage, f"Recess | Vertical {number}", (number, 1.0, -0.005), (0.015, 22, 0.008), mats["seam"])
        box(stage, f"Recess | Horizontal {number}", (0.0, number, -0.005), (22, 0.015, 0.008), mats["seam"])
    for side in (-1, 1):
        for y in (-1.0, 1.0, 3.0, 5.0, 7.0):
            marker = [(3.5 * side, y, 0.005), (3.86 * side, y, 0.005), (3.86 * side, y + 0.24, 0.005)]
            stroke(stage, f"Inlaid range tick {side} / {y}", marker, 0.010, mats["marker"])


def camera(collection, name, position, focus, scale):
    data = bpy.data.cameras.new(name)
    data.type = "ORTHO"
    data.ortho_scale = scale
    obj = bpy.data.objects.new(name, data)
    collection.objects.link(obj)
    obj.location = position
    aim(obj, focus)
    return obj


def area(collection, name, position, focus, rgb, power, size):
    data = bpy.data.lights.new(name, "AREA")
    data.color, data.energy, data.shape, data.size = rgb, power, "DISK", size
    obj = bpy.data.objects.new(name, data)
    obj.location = position
    collection.objects.link(obj)
    aim(obj, focus)


def compositor(scene):
    graph = bpy.data.node_groups.new(f"{scene.name} | Render composite", "CompositorNodeTree")
    scene.compositing_node_group = graph
    graph.interface.new_socket(name="Image", in_out="OUTPUT", socket_type="NodeSocketColor")
    layers = graph.nodes.new("CompositorNodeRLayers")
    layers.scene = scene
    layers.location.x = -300
    bloom = graph.nodes.new("CompositorNodeGlare")
    bloom.inputs["Type"].default_value = "Fog Glow"
    for name, value in (("Threshold", 0.75), ("Strength", 0.38), ("Size", 0.32)):
        if name in bloom.inputs:
            bloom.inputs[name].default_value = value
    output = graph.nodes.new("NodeGroupOutput")
    output.location.x = 250
    graph.links.new(layers.outputs["Image"], bloom.inputs["Image"])
    graph.links.new(bloom.outputs["Image"], output.inputs["Image"])


def setup(scene, shot, mats):
    name, slug, effect, end, target_y, eye, focus, scale, markers = shot
    scene.name = name
    scene["review_id"] = slug
    scene.render.engine = "BLENDER_EEVEE"
    scene.render.fps = 20
    scene.frame_end = end
    scene.render.resolution_x = 1280
    scene.render.resolution_y = 800
    scene.render.resolution_percentage = 100
    scene.eevee.taa_render_samples = 20
    scene.view_settings.view_transform = "AgX"
    scene.world = bpy.data.worlds.new(f"World | {slug}")
    scene.world.use_nodes = True
    background = next(node for node in scene.world.node_tree.nodes if node.type == "BACKGROUND")
    background.inputs["Color"].default_value = (0.055, 0.078, 0.132, 1)
    background.inputs["Strength"].default_value = 0.32
    arena(scene, mats)
    fighters = group(scene.collection, "COL_Combat Proxies")
    caster, arms, legs = fighter(fighters, "Caster", (0, 0, 0), mats)
    target, _, _ = fighter(fighters, "Target", (0, target_y, 0), mats, enemy=True)
    pose_cast(slug, arms, legs)
    fx = group(scene.collection, "COL_VFX")
    hero = effect.build(scene, fx, caster, target)
    scene["hero_frame"] = hero
    for frame, label in markers:
        if not any(marker.frame == frame for marker in scene.timeline_markers):
            scene.timeline_markers.new(label, frame=frame)
    rig = group(scene.collection, "COL_Cameras and Lighting")
    scene.camera = camera(rig, "CAM Review", eye, focus, scale)
    camera(rig, "CAM Top", (0, focus[1] - 0.001, 13), (0, focus[1], 0), scale)
    area(rig, "Cool sky key", (-3, 0, 8), focus, (0.62, 0.74, 1.0), 750, 6)
    area(rig, "Rim from north", (4, 7, 6), focus, (0.63, 0.79, 1.0), 850, 5)
    area(rig, "Front fill", (5, -5, 4), focus, (0.94, 0.76, 0.61), 310, 5)
    compositor(scene)
    scene.frame_set(hero)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", type=Path, default=SOURCE.parent / "sword-vfx.blend")
    parser.add_argument("--stills", type=Path)
    options = parser.parse_args(sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else [])
    bpy.ops.wm.read_factory_settings(use_empty=True)
    studio = materials()
    first = bpy.context.scene
    scenes = [first] + [bpy.data.scenes.new(shot[0]) for shot in SHOTS[1:]]
    for scene, shot in zip(scenes, SHOTS, strict=True):
        bpy.context.window.scene = scene
        setup(scene, shot, studio)
    bpy.context.window.scene = first
    for screen in bpy.data.screens:
        for area_block in screen.areas:
            if area_block.type == "VIEW_3D":
                space = area_block.spaces.active
                space.region_3d.view_perspective = "CAMERA"
                space.overlay.show_overlays = False
                space.shading.type = "MATERIAL"
    bpy.context.preferences.filepaths.save_version = 0
    for image in bpy.data.images:
        if image.packed_file:
            image.filepath = "//" + Path(os.path.relpath(image.filepath, options.output.resolve().parent)).as_posix()
    bpy.ops.wm.save_as_mainfile(filepath=str(options.output.resolve()), compress=True, relative_remap=False)
    if options.stills:
        options.stills.mkdir(parents=True, exist_ok=True)
        for scene in scenes:
            bpy.context.window.scene = scene
            scene.render.filepath = str((options.stills / f"{scene['review_id']}.png").resolve())
            bpy.ops.render.render(write_still=True)


if __name__ == "__main__":
    main()
