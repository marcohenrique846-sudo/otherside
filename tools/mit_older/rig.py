"""The older Mit's skeleton, how the parts follow it, and her floating (a loop of 5 s, "Flutuar")."""
import numpy as np
from mathutils import Euler, Matrix, Quaternion

import kit
from kit import *

Z = [('raiz', None, (0, 0, 0), (0, .20, 0)), ('quadril', 'raiz', (0, 0, .93), (0, 0, 1.02)), ('coluna', 'quadril', (0, 0, 1.02), (0, 0, 1.16)),
     ('peito', 'coluna', (0, 0, 1.16), (0, .010, 1.37)), ('pescoco', 'peito', (0, .010, 1.37), (0, .008, 1.47)), ('cabeca', 'pescoco', (0, .008, 1.47), (0, .008, 1.70)),
     ('cabelo1', 'cabeca', (0, .115, 1.40), (0, .155, 1.17)), ('cabelo2', 'cabelo1', (0, .155, 1.17), (0, .165, .90)), ('aureola', 'cabeca', (0, .105, 1.735), (0, .105, 1.885)),
     ('chave', 'raiz', (.40, .285, .70), (.06, .285, 1.14)), ('estrelas', 'raiz', (0, 0, 1.0), (0, .1, 1.0)),
     ('saia1.T', 'quadril', (0, .10, 1.0), (0, .17, .70)), ('saia2.T', 'saia1.T', (0, .17, .70), (0, .27, .34))]
for s, n in ((1, '.E'), (-1, '.D')):
    Z += [('ombro' + n, 'peito', (.025 * s, .010, 1.355), (.150 * s, .010, 1.332)), ('braco' + n, 'ombro' + n, (.150 * s, .010, 1.332), (.312 * s, .004, 1.135)),
          ('antebraco' + n, 'braco' + n, (.312 * s, .004, 1.135), (.440 * s, -.028, .938)), ('mao' + n, 'antebraco' + n, (.440 * s, -.028, .938), (.500 * s, -.050, .840)),
          ('coxa' + n, 'quadril', (.090 * s, .005, .90), (.075 * s, -.008, .50)), ('perna' + n, 'coxa' + n, (.075 * s, -.008, .50), (.069 * s, .022, .09)),
          ('pe' + n, 'perna' + n, (.069 * s, .022, .09), (.090 * s, -.120, .03)),
          ('saia1' + n, 'quadril', (.150 * s, .030, 1.0), (.215 * s, .060, .72)), ('saia2' + n, 'saia1' + n, (.215 * s, .060, .72), (.275 * s, .090, .40))]
Z = [(n, up, grown(a, n), grown(b, n)) for n, up, a, b in Z]
SEG = {n: (np.array(a, float), np.array(b, float)) for n, _, a, b in Z}


def weights(co, names):
    d = []
    for n in names:
        a, b = SEG[n]
        t = np.clip((co - a) @ (b - a) / np.dot(b - a, b - a), 0, 1)
        d.append(np.linalg.norm(co - a - t[:, None] * (b - a), axis=1))
    w = 1 / np.maximum(np.array(d).T, .004) ** 5
    return w / w.sum(1, keepdims=True)


def build(parts):
    arm = bpy.data.armatures.new('Esqueleto')
    rig = bpy.data.objects.new('Mit', arm)
    kit.COLLECTION[0].objects.link(rig)
    arm.display_type = 'STICK'
    rig.show_in_front = True
    bpy.context.view_layer.objects.active = rig
    bpy.ops.object.mode_set(mode='EDIT')
    for n, up, a, b in Z:
        e = arm.edit_bones.new(n)
        e.head, e.tail = a, b
        if up:
            e.parent = arm.edit_bones[up]
        e.use_deform = n != 'raiz'
    bpy.ops.object.mode_set(mode='OBJECT')
    for ob, names, _ in parts:
        co = np.empty(len(ob.data.vertices) * 3)
        ob.data.vertices.foreach_get('co', co)
        co = co.reshape(-1, 3)
        groups = [ob.vertex_groups.new(name=n).index for n in names]
        if len(names) == 1:
            ob.vertex_groups[0].add(range(len(co)), 1.0, 'REPLACE')
        else:
            w = weights(co, names)
            bm = bmesh.new()
            bm.from_mesh(ob.data)
            layer = bm.verts.layers.deform.verify()
            bm.verts.ensure_lookup_table()
            for v, row in zip(bm.verts, w):
                for g, k in zip(groups, row):
                    if k > .004:
                        v[layer][g] = k
            bm.to_mesh(ob.data)
            bm.free()
        ob.parent = rig
        m = ob.modifiers.new('Esqueleto', 'ARMATURE')
        m.object = rig
    floating(rig)
    rig.animation_data.action.use_fake_user = True
    standing(rig)
    return rig


def turn(rig, name, x=0.0, y=0.0, z=0.0):
    """A turn in the world's own axes (degrees), as the bone feels it."""
    b = rig.data.bones[name].matrix_local.to_quaternion()
    return b.inverted() @ Euler([np.radians(v) for v in (x, y, z)], 'XYZ').to_quaternion() @ b


# the pose: how each bone is turned, how much it sways (degrees), and how late (parts of the loop): the ends follow the body
POSE = {
    'quadril': ((-4, 0, 6), (1.2, 0, 1.0), .00), 'coluna': ((3, 2, -3), (.8, .4, 0), .04), 'peito': ((-3, 2, -4), (1.0, .5, .6), .08),
    'pescoco': ((3, -1, 0), (.5, 0, 0), .12), 'cabeca': ((5, -6, 6), (1.2, 1.0, 1.0), .16),
    'cabelo1': ((-7, 3, 0), (2.5, 1.5, 0), .26), 'cabelo2': ((-10, 5, 0), (4.0, 2.5, 0), .38),
    'aureola': ((0, 3, 0), (1.5, 2.5, 0), .30),
    'ombro.E': ((0, -4, 0), (0, 1.0, 0), .10), 'braco.E': ((-10, 6, 0), (1.5, 2.0, 0), .16), 'antebraco.E': ((-58, -26, 0), (2.5, 2.0, 0), .24), 'mao.E': ((-8, -6, 0), (3.0, 3.0, 0), .34),
    'ombro.D': ((0, 1, 0), (0, -1.0, 0), .12), 'braco.D': ((10, -7, 0), (1.5, -2.0, 0), .20), 'antebraco.D': ((-22, 2, 0), (2.0, -1.5, 0), .29), 'mao.D': ((6, 14, 0), (2.0, -3.0, 0), .40),
    'coxa.E': ((3, -2, 0), (1.0, 0, 0), .14), 'perna.E': ((12, 0, 0), (2.0, 0, 0), .24), 'pe.E': ((30, 0, 0), (3.0, 0, 0), .34),
    'coxa.D': ((-36, 3, 4), (1.5, 0, 0), .10), 'perna.D': ((62, 0, 0), (2.5, 0, 0), .20), 'pe.D': ((26, 0, 0), (3.0, 0, 0), .30),
    'saia1.T': ((9, 0, 0), (2.5, 1.0, 0), .22), 'saia2.T': ((10, 0, 0), (4.0, 2.0, 0), .36),
    'saia1.E': ((6, -10, 0), (1.5, 2.0, 0), .24), 'saia2.E': ((8, -10, 0), (2.0, 4.0, 0), .38),
    'saia1.D': ((4, 8, 0), (1.5, -2.0, 0), .20), 'saia2.D': ((8, 12, 0), (2.0, -4.0, 0), .34),
    'chave': ((0, 0, 0), (0, 2.0, 1.5), .45), 'estrelas': ((0, 0, 0), (0, 1.5, 2.0), .20)}
TWIST = {'antebraco.E': -25, 'mao.E': -55}  # turned about their own length, to offer the palm
LOOP = 120
# 1.90.2: the stance of the drawing she was proportioned after: walking, her right leg crossing before the left, the weight on it
STANCE = {
    'quadril': (0, 4, 5), 'coluna': (1, -3, -3), 'peito': (-2, -3, -4), 'pescoco': (2, 1, 0), 'cabeca': (2, 2, 3),
    'cabelo1': (-3, -2, 0), 'cabelo2': (-4, -3, 0), 'aureola': (0, 0, 0),
    'ombro.E': (0, 3, 0), 'braco.E': (7, 11, 0), 'antebraco.E': (-15, 3, 0), 'mao.E': (-4, 7, 0),
    'ombro.D': (0, -3, 0), 'braco.D': (6, -11, 0), 'antebraco.D': (-13, -4, 0), 'mao.D': (-4, -8, 0),
    'coxa.E': (6, -3, 0), 'perna.E': (12, 3, 0), 'pe.E': (-6, 0, 6), 'coxa.D': (-15, -5.5, 0), 'perna.D': (11, 1, 0), 'pe.D': (5, 0, -3),
    'saia1.T': (4, 0, 0), 'saia2.T': (5, 0, 0), 'saia1.E': (2, -4, 0), 'saia2.E': (3, -5, 0), 'saia1.D': (2, 3, 0), 'saia2.D': (4, 5, 0)}


def standing(rig):
    act = bpy.data.actions.new('Pose andando')
    act.use_fake_user = True
    rig.animation_data.action = act
    for b in rig.pose.bones:
        b.location = (0, 0, 0)
        b.rotation_quaternion = turn(rig, b.name, *STANCE.get(b.name, (0, 0, 0)))
        b.keyframe_insert('rotation_quaternion', frame=1)
        b.keyframe_insert('location', frame=1)
    bpy.context.scene.frame_set(1)


def floating(rig):
    scene = bpy.context.scene
    scene.frame_start, scene.frame_end = 1, LOOP
    scene.render.fps = 24
    rig.animation_data_create()
    rig.animation_data.action = bpy.data.actions.new('Flutuar')
    for b in rig.pose.bones:
        b.rotation_mode = 'QUATERNION'
    for f in range(1, LOOP + 2, 10):
        a = (f - 1) / LOOP * 2 * np.pi
        for n, (at, sway, late) in POSE.items():
            q = np.sin(a - late * 2 * np.pi)
            b = rig.pose.bones[n]
            b.rotation_quaternion = turn(rig, n, *(np.array(at) + np.array(sway) * q)) @ Quaternion((0, 1, 0), np.radians(TWIST.get(n, 0)))
            b.keyframe_insert('rotation_quaternion', frame=f)
        root = rig.pose.bones['raiz']
        root.location = rig.data.bones['raiz'].matrix_local.to_3x3().inverted() @ Vector((0, 0, .16 + .022 * np.sin(a)))
        root.keyframe_insert('location', frame=f)
        for n, k, late in (('chave', .018, .30), ('estrelas', .025, .55), ('aureola', .005, .25)):
            b = rig.pose.bones[n]
            b.location = rig.data.bones[n].matrix_local.to_3x3().inverted() @ Vector((0, 0, k * np.sin(a - late * 2 * np.pi)))
            b.keyframe_insert('location', frame=f)
    scene.frame_set(1)
