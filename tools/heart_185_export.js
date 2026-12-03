// 1.85.0: writes the robot open in Blockbench (built by heart_185_model.js, or edited by hand) to the mod, and saves the
// project in blockbench/. The mod draws it from this file (client/city/HeartModel).
(() => {
    const ROOT = 'F:/Mod/otherside-template-1.21.1';
    const round = v => Math.round(v * 1000) / 1000;
    const part = g => ({
        name: g.name,
        pivot: g.origin.map(round),
        rotation: g.rotation.map(round),
        cubes: g.children.filter(c => c instanceof Cube && c.export !== false).map(c => ({
            from: c.from.map(round),
            to: c.to.map(round),
            origin: c.origin.map(round),
            rotation: c.rotation.map(round),
            uv: Object.fromEntries(['north', 'south', 'east', 'west', 'up', 'down'].map(f => [f, c.faces[f].uv.map(round)]))
        })),
        children: g.children.filter(c => c instanceof Group).map(part)
    });
    const out = {texture: [Project.texture_width, Project.texture_height], parts: Outliner.root.filter(n => n instanceof Group).map(part)};
    Blockbench.writeFile(ROOT + '/src/main/resources/assets/otherside/robot/rebirth_heart.json', {content: JSON.stringify(out)});
    Blockbench.writeFile(ROOT + '/blockbench/rebirth_heart.bbmodel', {content: Codecs.project.compile()});
    return out.parts.length;
})()
