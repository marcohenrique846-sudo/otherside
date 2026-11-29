"""Mit's texture (1.68.0).

Run from the project root: python tools/mit_mesh_168.py

Her model (F:/Mod/assets/Mit.bbmodel) is made of Blockbench meshes; the mesh itself is exported from inside Blockbench by
tools/mit_mesh_export.js (to assets/otherside/mesh/mit.json). This takes the texture painted in the project (2048x2048,
embedded in the .bbmodel) and writes it to textures/entity/mit.png.
"""
import base64
import io
import json
import os
import sys

from PIL import Image

SOURCE = sys.argv[1] if len(sys.argv) > 1 else 'F:/Mod/assets/Mit.bbmodel'
OUT = os.path.join('src', 'main', 'resources', 'assets', 'otherside', 'textures', 'entity', 'mit.png')

if __name__ == '__main__':
    with open(SOURCE, encoding='utf-8') as f:
        project = json.load(f)
    data = project['textures'][0]['source'].split(',', 1)[1]
    img = Image.open(io.BytesIO(base64.b64decode(data))).convert('RGBA')
    img.save(OUT, optimize=True)
    print('wrote', OUT, img.size)
