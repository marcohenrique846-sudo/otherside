"""The older Mit (1.90.1), built from nothing. Headless:

    blender -b --factory-startup --python tools/mit_older/build.py -- out.blend [parts] [renders...]

parts: any of head, body, all; a render: name=x,y,z>x,y,z@lens (written beside the .blend). face.png is painted by face_texture.py.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit
from kit import *

args = sys.argv[sys.argv.index('--') + 1:]
OUT, WHAT, SHOTS = args[0], args[1], args[2:]
bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.name = 'Mit'
col = bpy.data.collections.new('Mit mais velha')
scene.collection.children.link(col)
kit.COLLECTION[0] = col
lamp = bpy.data.objects.new(LIGHT, None)
lamp.empty_display_type = 'SPHERE'
lamp.empty_display_size = .12
lamp.location = (-1.6, -3.4, 4.2)
scene.collection.objects.link(lamp)

face = bpy.data.images.load(os.path.join(os.path.dirname(OUT), 'face.png'))
face.pack()
INK = '#231B33'
SKIN = dict(lit='#FFEBE2', shade='#F3BFB4', deep='#DD9C98', line='#7A3B3F', edge=.42, rim=.12)
M = {
    'skin': toon('pele', **SKIN),
    'face': toon('rosto', image=face, ao=.55, **{**SKIN, 'edge': .36}),
    'hair': toon('cabelo', '#FBFBFF', '#C6CCF0', '#A3A9DE', edge=.40, strands=9, tip=('#CFD6FF', '#9DA6EA', '#7F86D6'), line='#4A4A82', rim=.15, ao=.8),
}
import head
if WHAT in ('head', 'all'):
    head.build_face(M['skin'], M['face'], None)
    head.build_hair(M['hair'])
if WHAT in ('body', 'all') and os.path.exists(os.path.join(HERE, 'outfit.py')):
    import outfit
    outfit.OUT_DIR[0] = OUT
    outfit.build(M, INK)

kit.grow_all()
import time
T = time.time()
paint_creases(np.array(lamp.location), rays=int(os.environ.get('RAYS', 28)))
print('creases', round(time.time() - T, 1), 's;', sum(len(o.data.polygons) for o, _, _ in PARTS), 'faces')
if WHAT == 'all' and os.path.exists(os.path.join(HERE, 'rig.py')):
    import rig
    rig.build(PARTS)
outline_all()

world = bpy.data.worlds.new('Mundo')
scene.world = world
world.use_nodes = True
wt = Nodes(world.node_tree)
bg = next(n for n in world.node_tree.nodes if n.type == 'BACKGROUND')
# a backdrop behind her whichever way one looks: dusk blue to pale lilac, a soft light in the middle
sep = wt.new('ShaderNodeSeparateXYZ')
wt.plug(wt.new('ShaderNodeTexCoord').outputs['Window'], sep.inputs[0])
sky = wt.mix(wt.step(sep.outputs[1], 0.0, 1.0), lin('#C9C6EE'), lin('#7E9BDD'))
dx, dy = wt.math('SUBTRACT', sep.outputs[0], .5), wt.math('SUBTRACT', sep.outputs[1], .56)
far = wt.math('SQRT', wt.math('ADD', wt.math('MULTIPLY', dx, dx), wt.math('MULTIPLY', dy, dy)))
wt.plug(wt.mix(wt.math('SUBTRACT', 1.0, wt.step(far, .05, .62)), sky, lin('#DFE7FF')), bg.inputs[0])
for e in ('BLENDER_EEVEE', 'BLENDER_EEVEE_NEXT'):
    try:
        scene.render.engine = e
        break
    except TypeError:
        pass
scene.view_settings.view_transform = 'Standard'
scene.eevee.taa_render_samples = 48
scene.render.resolution_x, scene.render.resolution_y = 1200, 1800
cam = bpy.data.objects.new('Camera', bpy.data.cameras.new('Camera'))
scene.collection.objects.link(cam)
scene.camera = cam
cam.location = (-.95, -6.1, 1.20)
cam.data.lens = 100
cam.rotation_euler = (Vector((0, 0, .96)) - cam.location).to_track_quat('-Z', 'Y').to_euler()
bpy.ops.wm.save_as_mainfile(filepath=OUT, compress=True)
for shot in SHOTS:
    name, rest = shot.split('=')
    view, _, lens = rest.partition('@')
    a, b = [Vector([float(v) for v in s.split(',')]) for s in view.split('>')]
    lens, _, size = lens.partition('@')
    cam.location = a
    cam.rotation_euler = (b - a).to_track_quat('-Z', 'Y').to_euler()
    cam.data.lens = float(lens or 50)
    w, h = [int(v) for v in (size or '800x1000').split('x')]
    scene.render.resolution_x, scene.render.resolution_y = w, h
    scene.render.filepath = os.path.join(os.path.dirname(OUT), name + '.png')
    bpy.ops.render.render(write_still=True)
