"""Editable Blender primitives shared by the four sword effects."""

from pathlib import Path

import bpy
from mathutils import Vector


def group(parent, name):
    collection = bpy.data.collections.new(name)
    parent.children.link(collection)
    return collection


def mesh(collection, name, vertices, faces, mat):
    data = bpy.data.meshes.new(name)
    data.from_pydata(vertices, [], faces)
    data.update()
    obj = bpy.data.objects.new(name, data)
    collection.objects.link(obj)
    if mat is not None:
        obj.data.materials.append(mat)
    return obj


def emit(name, color, strength=2.0):
    material = bpy.data.materials.new(name)
    material.diffuse_color = (*color, 1)
    material.use_nodes = True
    tree = material.node_tree
    tree.nodes.clear()
    output = tree.nodes.new("ShaderNodeOutputMaterial")
    output.location.x = 240
    source = tree.nodes.new("ShaderNodeEmission")
    source.inputs["Color"].default_value = (*color, 1)
    source.inputs["Strength"].default_value = strength
    tree.links.new(source.outputs[0], output.inputs["Surface"])
    return material


def surface(name, color, metallic=0.0, roughness=0.65):
    material = bpy.data.materials.new(name)
    material.use_nodes = True
    material.diffuse_color = (*color, 1)
    shader = next(node for node in material.node_tree.nodes if node.type == "BSDF_PRINCIPLED")
    shader.inputs["Base Color"].default_value = (*color, 1)
    shader.inputs["Roughness"].default_value = roughness
    shader.inputs["Metallic"].default_value = metallic
    return material


def image_material(name, filename, strength=2.0):
    path = Path(__file__).resolve().parent / "textures" / filename
    image = bpy.data.images.load(str(path), check_existing=True)
    if not image.packed_file:
        image.pack()
    material = emit(name, (1, 1, 1), strength)
    tree = material.node_tree
    texture = tree.nodes.new("ShaderNodeTexImage")
    texture.image = image
    texture.extension = "CLIP"
    texture.location = (-540, 100)
    glow = next(node for node in tree.nodes if node.type == "EMISSION")
    glow.location = (-220, 20)
    clear = tree.nodes.new("ShaderNodeBsdfTransparent")
    clear.location = (-220, -120)
    mix = tree.nodes.new("ShaderNodeMixShader")
    mix.location = (0, 120)
    output = next(node for node in tree.nodes if node.type == "OUTPUT_MATERIAL")
    tree.links.new(texture.outputs["Color"], glow.inputs["Color"])
    tree.links.new(texture.outputs["Alpha"], mix.inputs[0])
    tree.links.new(clear.outputs[0], mix.inputs[1])
    tree.links.new(glow.outputs[0], mix.inputs[2])
    tree.links.new(mix.outputs[0], output.inputs["Surface"])
    return material


def box(collection, name, center, size, mat):
    x, y, z = (component / 2.0 for component in size)
    vertices = [(-x, -y, -z), (x, -y, -z), (x, y, -z), (-x, y, -z),
                (-x, -y, z), (x, -y, z), (x, y, z), (-x, y, z)]
    faces = [(3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]
    obj = mesh(collection, name, vertices, faces, mat)
    obj.location = center
    return obj


def empty(collection, name, location=(0, 0, 0)):
    obj = bpy.data.objects.new(name, None)
    obj.location = location
    obj.empty_display_type = "PLAIN_AXES"
    obj.empty_display_size = 0.22
    collection.objects.link(obj)
    return obj


def stroke(collection, name, points, radius, mat, cyclic=False):
    data = bpy.data.curves.new(name, "CURVE")
    data.dimensions = "3D"
    data.resolution_u = 1
    data.bevel_depth = radius
    data.bevel_resolution = 1
    spline = data.splines.new("POLY")
    spline.points.add(len(points) - 1)
    for slot, coordinate in zip(spline.points, points, strict=True):
        slot.co = (*coordinate, 1)
    spline.use_cyclic_u = cyclic
    obj = bpy.data.objects.new(name, data)
    collection.objects.link(obj)
    data.materials.append(mat)
    return obj


def ribbon(collection, name, inner, outer, mat):
    vertices = [point for pair in zip(inner, outer, strict=True) for point in pair]
    faces = [(i, i + 1, i + 3, i + 2) for i in range(0, len(vertices) - 2, 2)]
    obj = mesh(collection, name, vertices, faces, mat)
    uv = obj.data.uv_layers.new(name="Ribbon UV")
    for polygon in obj.data.polygons:
        for loop_index in polygon.loop_indices:
            index = obj.data.loops[loop_index].vertex_index
            uv.uv[loop_index].vector = (index // 2 / (len(inner) - 1), index % 2)
    return obj


def keys(block, prop, pairs, interpolation="BEZIER"):
    for frame, value in pairs:
        setattr(block, prop, value)
        block.keyframe_insert(data_path=prop, frame=frame)
    animation = block.animation_data
    channel_bag = animation.action.layers[0].strips[0].channelbag(animation.action_slot)
    for curve in channel_bag.fcurves:
        if curve.data_path != prop:
            continue
        for key in curve.keyframe_points:
            key.interpolation = interpolation
            if interpolation == "BEZIER":
                key.handle_left_type = key.handle_right_type = "AUTO_CLAMPED"
    animation.action.name = f"AN_{block.name}"


def window(obj, start, end):
    visibility = [(start - 1, True), (start, False), (end + 1, True)]
    keys(obj, "hide_render", visibility, "CONSTANT")
    keys(obj, "hide_viewport", visibility, "CONSTANT")


def reveal(obj, start, end):
    keys(obj.data, "bevel_factor_end", [(start, 0.0), (end, 1.0)], "LINEAR")


def point_light(collection, name, position, color, power, radius=0.4):
    light = bpy.data.lights.new(name, "POINT")
    light.color = color
    light.energy = power
    light.shadow_soft_size = radius
    obj = bpy.data.objects.new(name, light)
    obj.location = position
    collection.objects.link(obj)
    return obj


def aim(obj, point):
    obj.rotation_euler = (Vector(point) - obj.location).to_track_quat("-Z", "Y").to_euler()
