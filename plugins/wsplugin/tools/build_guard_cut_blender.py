"""Build a standalone Blender review scene from the shipped guard-cut item models."""

import json
import math
import sys
from pathlib import Path

import bpy
from mathutils import Matrix, Vector


ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / "plugins/wsplugin/resourcepacks/skill-vfx/assets/wildsurvival"
OUTPUT = ROOT / "docs/design/skill-vfx/guard-cut.blend"
REACH = 4.0
CAST_HEIGHT = 1.1
MODEL_TICKS = (0, 2, 3, 4, 5, 6, 7, 8, 9)
# Corner bits select the low or high X, Y and Z of a Java cuboid.
FACE_CORNERS = {
    "up": ((0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)),
    "down": ((0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)),
    "south": ((0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)),
    "north": ((1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)),
}


def collection(scene, name):
    result = bpy.data.collections.new(name)
    scene.collection.children.link(result)
    return result


def mesh_object(group, name, vertices, faces, material):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    obj.data.materials.append(material)
    group.objects.link(obj)
    return obj


def ribbon_material():
    material = bpy.data.materials.new("Guard cut | packed RGBA")
    material.use_nodes = True
    material.diffuse_color = (0.75, 0.06, 0.015, 1.0)
    nodes = material.node_tree.nodes
    nodes.clear()
    texture = nodes.new("ShaderNodeTexImage")
    texture.image = bpy.data.images.load(str(ASSETS / "textures/item/vfx/guard_cut.png"))
    texture.image.pack()
    texture.image.filepath = "//guard_cut.png"
    texture.interpolation = "Closest"
    texture.extension = "CLIP"
    texture.location = (-510, 70)
    emission = nodes.new("ShaderNodeEmission")
    emission.location = (-250, 90)
    transparent = nodes.new("ShaderNodeBsdfTransparent")
    transparent.location = (-250, -55)
    mix = nodes.new("ShaderNodeMixShader")
    mix.location = (0, 80)
    output = nodes.new("ShaderNodeOutputMaterial")
    output.location = (230, 80)
    link = material.node_tree.links.new
    link(texture.outputs["Color"], emission.inputs["Color"])
    link(texture.outputs["Alpha"], mix.inputs[0])
    link(transparent.outputs[0], mix.inputs[1])
    link(emission.outputs[0], mix.inputs[2])
    link(mix.outputs[0], output.inputs["Surface"])
    return material


def game_mesh(group, model_path, material):
    model = json.loads(model_path.read_text(encoding="utf-8"))
    vertices, faces, uv_corners = [], [], []
    for element in model["elements"]:
        limits = element["from"], element["to"]
        rotate = element["rotation"]
        pivot = Vector(rotate["origin"])
        matrix = Matrix.Rotation(math.radians(rotate["angle"]), 3, rotate["axis"].upper())
        for side, face in element["faces"].items():
            start = len(vertices)
            for corner in FACE_CORNERS[side]:
                point = Vector(limits[bit][axis] for axis, bit in enumerate(corner))
                x, y, z = pivot + matrix @ (point - pivot)
                # Minecraft Y becomes Blender Z. Flip X so handedness and view-relative sweep agree.
                vertices.append((-(x - 8) * REACH / 16, (z - 8) * REACH / 16, (y - 8) / 16))
            faces.append(tuple(range(start, start + 4)))
            u0, v0, u1, v1 = face["uv"]
            uv_corners.extend((u / 16, 1 - v / 16) for u, v in ((u0, v0), (u0, v1), (u1, v1), (u1, v0)))
    obj = mesh_object(group, model_path.stem, vertices, faces, material)
    uv = obj.data.uv_layers.new(name="Minecraft UV")
    for entry, coord in zip(uv.uv, uv_corners, strict=True):
        entry.vector = coord
    obj["model"] = f"wildsurvival:item/vfx/{model_path.stem}"
    obj["segments"] = len(model["elements"])
    return obj


def set_visibility(obj, frame, visible):
    obj.hide_viewport = obj.hide_render = not visible
    for prop in ("hide_viewport", "hide_render"):
        obj.keyframe_insert(data_path=prop, frame=frame, group="Tick visibility")


def matte(name, color, metallic=0.0):
    material = bpy.data.materials.new(name)
    material.use_nodes = True
    material.diffuse_color = (*color, 1)
    shader = next(node for node in material.node_tree.nodes if node.type == "BSDF_PRINCIPLED")
    shader.inputs["Base Color"].default_value = (*color, 1)
    shader.inputs["Roughness"].default_value = 0.72
    shader.inputs["Metallic"].default_value = metallic
    return material


def box(group, name, center, size, material):
    x, y, z = (axis / 2 for axis in size)
    corners = ((-1, -1, -1), (1, -1, -1), (1, 1, -1), (-1, 1, -1),
               (-1, -1, 1), (1, -1, 1), (1, 1, 1), (-1, 1, 1))
    vertices = [(a * x, b * y, c * z) for a, b, c in corners]
    faces = [(3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]
    obj = mesh_object(group, name, vertices, faces, material)
    obj.location = center
    return obj


def stage(scene):
    stage = collection(scene, "COL_Review Stage")
    floor = matte("Basalt", (0.023, 0.037, 0.055))
    joints = matte("Basalt joints", (0.011, 0.017, 0.027))
    tick_marks = matte("Range marks", (0.058, 0.087, 0.118), 0.25)
    proxy = matte("Sparring dummy | Slate", (0.084, 0.13, 0.18), 0.10)
    box(stage, "Floor", (0, 1, -0.12), (80, 80, 0.20), floor)
    for offset in range(-8, 9):
        box(stage, f"Floor seam X {offset}", (offset, 1, -0.018), (0.012, 17, 0.006), joints)
        box(stage, f"Floor seam Y {offset}", (0, offset, -0.017), (17, 0.012, 0.006), joints)
    for distance in range(5):
        box(stage, f"Forward mark {distance}", (0, distance, 0.001),
            (0.44 if distance in (0, 4) else 0.21, 0.035, 0.015), tick_marks)
    for label, x in (("L", -0.15), ("R", 0.15)):
        box(stage, f"Dummy boot {label}", (x, 2.42, 0.13), (0.22, 0.32, 0.26), proxy)
        box(stage, f"Dummy leg {label}", (x, 2.45, 0.40), (0.21, 0.21, 0.40), proxy)
        box(stage, f"Dummy arm {label}", (2.45 * x, 2.45, 1.01), (0.17, 0.24, 0.58), proxy)
    box(stage, "Dummy torso", (0, 2.45, 0.97), (0.52, 0.30, 0.66), proxy)
    box(stage, "Dummy head", (0, 2.45, 1.49), (0.35, 0.35, 0.35), proxy)


def aim(obj, point):
    obj.rotation_euler = (Vector(point) - obj.location).to_track_quat("-Z", "Y").to_euler()


def camera(group, name, location, point, scale):
    data = bpy.data.cameras.new(name)
    data.type = "ORTHO"
    data.ortho_scale = scale
    obj = bpy.data.objects.new(name, data)
    group.objects.link(obj)
    obj.location = location
    aim(obj, point)
    return obj


def area(group, name, location, color, energy, size):
    data = bpy.data.lights.new(name, "AREA")
    data.energy, data.color, data.shape, data.size = energy, color, "DISK", size
    obj = bpy.data.objects.new(name, data)
    group.objects.link(obj)
    obj.location = location
    aim(obj, (0, 2, 0))


def main():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.name = "Guard Cut | Minecraft Timing"
    scene.render.fps = 20
    scene.frame_end = 20
    scene.render.resolution_x = 1280
    scene.render.resolution_y = 800
    scene.render.resolution_percentage = 100
    scene.view_settings.view_transform = "Standard"
    world = bpy.data.worlds.new("Charcoal backdrop")
    world.use_nodes = True
    background = next(node for node in world.node_tree.nodes if node.type == "BACKGROUND")
    background.inputs["Color"].default_value = (0.07, 0.09, 0.13, 1)
    background.inputs["Strength"].default_value = 0.30
    scene.world = world
    scene["skill_id"] = "ws.sword.guard_cut.v1"
    scene["timing"] = "20 fps; Blender frame 1 = cast tick 0; frame 10 = display removal"
    scene["reference"] = "Minecraft 26.2 resource pack and SwordSlashVfx.java"
    scene["review_notes"] = "Editable slash geometry and packed texture. Stage, dummy and cameras are review aids."

    slash = collection(scene, "COL_Guard Cut")
    origin = bpy.data.objects.new("Cast pivot", None)
    origin.empty_display_type = "PLAIN_AXES"
    origin.empty_display_size = 0.4
    origin.location.z = CAST_HEIGHT
    slash.objects.link(origin)
    material = ribbon_material()
    for index, (start, end) in enumerate(zip(MODEL_TICKS, MODEL_TICKS[1:]), start=1):
        path = ASSETS / f"models/item/vfx/guard_cut_{index:02}.json"
        obj = game_mesh(slash, path, material)
        obj.parent = origin
        obj["tick_start"], obj["tick_end_exclusive"] = start, end
        if start:
            set_visibility(obj, 1, False)
        set_visibility(obj, start + 1, True)
        set_visibility(obj, end + 1, False)
        obj.animation_data.action.name = f"AN_GuardCut_{index:02}"

    stage(scene)
    studio = collection(scene, "COL_Cameras and Lights")
    scene.camera = camera(studio, "CAM Review", (5.7, -4.5, 7.8), (0, 2.65, 0.74), 6.7)
    camera(studio, "CAM Top", (0, 2.0, 11), (0, 2.001, 0), 7.5)
    area(studio, "Cool key", (0, 1, 7), (0.68, 0.80, 1), 470, 6)
    area(studio, "Warm rim", (-5, 6, 4.5), (0.95, 0.65, 0.44), 420, 5)
    for frame, caption in ((1, "T0 · Cast"), (3, "T2 · Sweep"), (7, "T6 · Full arc"),
                           (8, "T7 · Recede"), (10, "T9 · Clear")):
        scene.timeline_markers.new(caption, frame=frame)
    scene.frame_set(7)
    scene.eevee.taa_render_samples = 24
    for screen in bpy.data.screens:
        for area_block in screen.areas:
            if area_block.type == "VIEW_3D":
                space = area_block.spaces.active
                space.region_3d.view_perspective = "CAMERA"
                space.overlay.show_overlays = False
                space.shading.type = "MATERIAL"
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    bpy.context.preferences.filepaths.save_version = 0
    bpy.ops.wm.save_as_mainfile(filepath=str(OUTPUT), compress=True, relative_remap=False)
    if "--render" in sys.argv:
        scene.render.filepath = str(ROOT / "_workspace/guard-cut-preview.png")
        bpy.ops.render.render(write_still=True)


if __name__ == "__main__":
    main()
