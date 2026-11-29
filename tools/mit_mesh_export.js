/*
 * 1.68.0: exports Mit (F:/Mod/assets/Mit.bbmodel, open in Blockbench) to the mod's mesh format.
 * Her model is made of Blockbench meshes, not cubes, so it cannot go through bbmodel_to_java.py: this runs inside Blockbench
 * (the MCP's risky_eval, which refuses comments: paste the function only) and writes
 * src/main/resources/assets/otherside/mesh/mit.json:
 *   {name, texture: [w, h], bones: [{name, parent (index or -1), pivot [x,y,z] (world, in pixels), quads: [[x,y,z,u,v] x 4]}]}
 * Positions are world positions in the rest pose (group rotations baked in), y up, the face looking to -Z; UVs are 0..1.
 * A triangle repeats its last corner. Then run python tools/mit_mesh_168.py for the texture.
 */
(function(){
const fs = require('fs');
Canvas.scene.updateMatrixWorld(true);
const r4 = x => Math.round(x*10000)/10000;
const bones = [];
const index = {};
function addBone(g){
  if (index[g.uuid] !== undefined) return index[g.uuid];
  let parent = -1;
  if (g.parent && g.parent !== 'root' && g.parent instanceof Group) parent = addBone(g.parent);
  const v = new THREE.Vector3(); g.mesh.getWorldPosition(v);
  bones.push({name: g.name, parent: parent, pivot: [r4(v.x), r4(v.y), r4(v.z)], quads: []});
  index[g.uuid] = bones.length - 1;
  return bones.length - 1;
}
Group.all.forEach(addBone);
let faces = 0, skipped = 0;
Mesh.all.forEach(el => {
  if (el.visibility === false || !(el.parent instanceof Group)) { skipped++; return; }
  const b = bones[addBone(el.parent)];
  for (const fk in el.faces) {
    const f = el.faces[fk];
    if (f.texture === null || f.texture === false) { skipped++; continue; }
    const vs = f.getSortedVertices();
    if (vs.length < 3) continue;
    const q = [];
    for (let i = 0; i < 4; i++) {
      const k = vs[Math.min(i, vs.length - 1)];
      const p = new THREE.Vector3(el.vertices[k][0], el.vertices[k][1], el.vertices[k][2]);
      el.mesh.localToWorld(p);
      const uv = f.uv[k] || [0, 0];
      q.push(r4(p.x), r4(p.y), r4(p.z), r4(uv[0] / Project.texture_width), r4(uv[1] / Project.texture_height));
    }
    b.quads.push(q);
    faces++;
  }
});
const out = {name: 'mit', texture: [2048, 2048], bones: bones};
fs.writeFileSync('F:/Mod/otherside-template-1.21.1/src/main/resources/assets/otherside/mesh/mit.json', JSON.stringify(out));
return {faces, skipped, bones: bones.map(b => b.name + ':' + b.parent + ':' + b.quads.length)};
})()
