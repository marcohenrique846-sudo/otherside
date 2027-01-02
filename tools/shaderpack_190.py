"""1.90.0: the lists and small files of the Other Side Shaders pack. Run at the project's root:

    python tools/shaderpack_190.py

- block.properties: what each block is made of (ids 10020-10036, lib/material.glsl), sorted out by name from the game's own
  blockstates (build/moddev/artifacts), after the plants and lights, which are written out by hand in LIGHTS below;
- item.properties: the metal tools and armour (10040), after the held lights;
- the entry files (a #version, the defines, the include) of the root and of spirit/ (the Spirit Dimension's) and eden/ (the Crimson Eden's: under a vault, with no clouds);
- shaders.properties and the two lang files.
"""
import glob
import re
import zipfile
from pathlib import Path

ROOT = Path("src/main/resources/shaderpacks/otherside/shaders")


def read(p):
    return Path(p).read_text(encoding="utf-8").replace("\r\n", "\n")


def write(p, text):
    Path(p).parent.mkdir(parents=True, exist_ok=True)
    Path(p).write_text(text, encoding="utf-8", newline="\n")


# ---------------------------------------------------------------- blocks
def vanilla_blocks():
    jar = glob.glob("build/moddev/artifacts/*client-extra*.jar")[0]
    with zipfile.ZipFile(jar) as z:
        return sorted(m.group(1) for n in z.namelist() if (m := re.fullmatch(r"assets/minecraft/blockstates/(\w+)\.json", n)))


KINDS = [
    # (id, note, pattern over the whole name); the first that fits takes the block
    (0, "", r".*(glass|_bed|banner|_head|_skull|sign|coral|candle|rail|torch|tripwire.*|potted_.*|air|barrier|structure_void|moving_piston|"
            r"bubble_column|lever|repeater|comparator|redstone_wire|scaffolding|cobweb|ladder|iron_bars|chain|flower_pot|"
            r"lightning_rod|end_rod|light|cake|chest|shulker_box|conduit|bell|decorated_pot|frogspawn|turtle_egg|sniffer_egg|"
            r"item_frame|small_amethyst_bud|cauldron|brewing_stand|hopper|lectern|stonecutter|grindstone|campfire|lantern|"
            r"pointed_dripstone|copper_grate|copper_door|copper_trapdoor|iron_door|iron_trapdoor|heavy_core|slime_block|honey_block|ice|spawner|vault)"),
    (10030, "ores", r".*_ore|ancient_debris|gilded_blackstone"),
    (10022, "red bricks", r"brick(s|_slab|_stairs|_wall)"),
    (10025, "iron, netherite", r"iron_block|netherite_block|.*anvil|heavy_weighted_pressure_plate|raw_iron_block|lodestone"),
    (10026, "gold, copper", r"gold_block|raw_gold_block|raw_copper_block|light_weighted_pressure_plate|(waxed_)?(exposed_|weathered_|oxidized_)?(cut_|chiseled_)?copper(_block)?(_slab|_stairs)?"),
    (10027, "gems", r"diamond_block|emerald_block|lapis_block|amethyst_block|budding_amethyst|(dark_)?prismarine(_bricks?)?(_slab|_stairs|_wall)?"),
    (10031, "black glass", r"obsidian|coal_block|bedrock"),
    (10032, "snow", r"snow|snow_block|powder_snow"),
    (10034, "glazed, enamelled", r".*glazed_terracotta|.*_concrete|bone_block"),
    (10024, "polished stone", r"polished_(?!blackstone_brick|basalt).*|smooth_(stone|quartz|basalt).*|quartz_(?!bricks).*|chiseled_quartz_block|purpur_.*|calcite"),
    (10021, "worked stone", r".*(bricks|_brick_slab|_brick_stairs|_brick_wall|_tiles|_tile_slab|_tile_stairs|_tile_wall)|chiseled_(?!bookshelf).*|"
                            r"cut_(red_)?sandstone.*|smooth_(red_)?sandstone.*|(red_)?sandstone.*|polished_basalt|.*nether_brick_fence|reinforced_deepslate"),
    (10029, "earth with something on it", r"grass_block|podzol|mycelium|dirt_path|farmland|.*_nylium"),
    (10028, "earth", r"dirt|coarse_dirt|rooted_dirt|mud|packed_mud|muddy_mangrove_roots|clay|(red_|soul_|suspicious_)?sand|(suspicious_)?gravel|soul_soil|.*_concrete_powder"),
    (10020, "raw stone", r"(infested_)?(stone|cobblestone|deepslate|cobbled_deepslate|mossy_cobblestone|granite|diorite|andesite|tuff|basalt|"
                         r"blackstone|netherrack|end_stone|dripstone_block)(_slab|_stairs|_wall|_button|_pressure_plate)?|furnace|smoker|blast_furnace|"
                         r"dispenser|dropper|observer|(sticky_)?piston|(.*_)?terracotta|end_portal_frame"),
    (10033, "soft", r".*_wool|.*_carpet|hay_block|moss_block|moss_carpet|(wet_)?sponge|dried_kelp_block|.*mushroom.*block|mushroom_stem|.*wart_block|sculk|target|melon|(carved_)?pumpkin|honeycomb_block|cactus"),
    (10023, "wood", r"(stripped_)?(oak|spruce|birch|jungle|acacia|dark_oak|mangrove|cherry|bamboo|crimson|warped|petrified_oak)_"
                    r"(planks|log|wood|stem|hyphae|slab|stairs|fence|fence_gate|door|trapdoor|button|pressure_plate|mosaic.*|block)|stripped_bamboo_block|bookshelf|"
                    r"chiseled_bookshelf|crafting_table|cartography_table|fletching_table|smithing_table|loom|barrel|composter|note_block|jukebox|beehive|bee_nest|crafter"),
]

# the mod's own blocks (those that give light are with the lights)
MOD = {
    10020: "otherside:arcane_keyhole otherside:frozen_netherrack otherside:frozen_bricks otherside:dawnstone otherside:rift_rock otherside:veined_rift_rock "
           "otherside:emberstone",
    10021: "otherside:sun_throne otherside:dune_bricks otherside:dune_glyphs otherside:dune_trim otherside:dune_tile otherside:dune_pillar "
           "otherside:b75_plating otherside:b75_tiles otherside:b75_pillar otherside:b75_hazard otherside:bunker_bricks otherside:bunker_brick_stairs otherside:bunker_brick_slab otherside:lab_tiles otherside:lab_hazard "
           "otherside:dawnstone_bricks otherside:dawnstone_brick_stairs otherside:dawnstone_brick_slab otherside:dawnstone_brick_wall",
    10023: "otherside:soul_bench otherside:soul_altar otherside:arcane_door otherside:druid_arcane_door otherside:sap_log:sap=false "
           "otherside:hand_crank otherside:water_wheel otherside:windmill otherside:counterweight otherside:shaft otherside:gearbox otherside:reduction_gear "
           "otherside:drum_stand otherside:escapement otherside:cam_cylinder otherside:conveyor otherside:sawmill otherside:strap_loom "
           "otherside:grinder "
           "otherside:blushwood_log otherside:blushwood_wood otherside:stripped_blushwood_log otherside:stripped_blushwood_wood otherside:blushwood_planks otherside:blushwood_stairs "
           "otherside:blushwood_slab otherside:blushwood_fence otherside:blushwood_fence_gate otherside:blushwood_door otherside:blushwood_trapdoor otherside:veilcap_stem "
           "otherside:stripped_emberwood_log otherside:stripped_emberwood_wood otherside:emberwood_planks otherside:emberwood_stairs "
           "otherside:emberwood_slab otherside:emberwood_fence otherside:emberwood_fence_gate otherside:emberwood_door otherside:emberwood_trapdoor "
           "otherside:goldwillow_log otherside:goldwillow_wood otherside:stripped_goldwillow_log otherside:stripped_goldwillow_wood otherside:goldwillow_planks otherside:goldwillow_stairs "
           "otherside:goldwillow_slab otherside:goldwillow_fence otherside:goldwillow_fence_gate otherside:goldwillow_door otherside:goldwillow_trapdoor",
    10024: "otherside:celestial_arcane_door",
    10026: "otherside:item_cable",
    10027: "otherside:violet_crystal",
    10028: "otherside:blush_sand otherside:ember_mud",
    10029: "otherside:blush_turf otherside:ember_turf otherside:golden_turf",
    # (with the ores: what is bright in them glows by itself)
    10030: "otherside:dawnstone_coal_ore otherside:dawnstone_iron_ore otherside:dawnstone_gold_ore otherside:dawnstone_diamond_ore otherside:veined_emberstone "
           "otherside:emberwood_log otherside:emberwood_wood",
    10031: "otherside:infernal_arcane_door",
    10033: "otherside:veilcap_block otherside:golden_hedge otherside:rose_coral_block otherside:amber_coral_block",
    10034: "otherside:solar_panel",
    10035: "otherside:electric_furnace:lit=false otherside:furnace_cooler otherside:surgery_table otherside:map_tracker "
           "otherside:saf_shutter otherside:server:burnt=true otherside:cable otherside:lab_console otherside:lab_panel otherside:lab_pump otherside:lab_cart",
    10036: "otherside:glowing_violet_crystal otherside:rose_crystal_block otherside:rose_crystal_cluster",
    10037: "otherside:clutch otherside:mechanical_arm otherside:end_bell otherside:spring_press otherside:forge_hammer otherside:expansion_furnace otherside:lab_arm otherside:gas_cylinder otherside:biohazard_barrel",
}


def wrap(head, names):
    lines, line = [], head
    for n in names:
        if len(line) + len(n) > 118:
            lines.append(line + " \\")
            line = " "
        line += " " + n
    lines.append(line)
    return "\n".join(lines)


def blocks():
    path = ROOT / "block.properties"
    text = read(path).split("\n# 1.90.0: ")[0].rstrip("\n")
    # by hand: the mod's plants, its glowing leaves and flowers
    # 1.99.0: the sun lamp, with the lights (by hand, once)
    if "otherside:dune_lamp" not in text:
        text = text.replace("minecraft:glowstone", "minecraft:glowstone otherside:dune_lamp", 1)
    if "otherside:b75_circuit" not in text:
        text = text.replace("minecraft:redstone_block", "minecraft:redstone_block otherside:b75_circuit", 1)
    # 1.101.0: the low grass, the banana plant and the pineapple, with the plants and the leaves (once)
    if "otherside:low_grass" not in text:
        text = text.replace("minecraft:short_grass", "minecraft:short_grass otherside:low_grass otherside:pineapple_plant", 1)
        text = text.replace("minecraft:flowering_azalea_leaves", "minecraft:flowering_azalea_leaves otherside:banana_crown otherside:banana_sapling", 1)
    # 1.102.0: the violet caves: the leaves, the berries with the lights, the plants where the game's own are
    if "otherside:violet_azalea_leaves" not in text:
        text = text.replace("otherside:banana_crown", "otherside:banana_crown otherside:violet_azalea_leaves otherside:flowering_violet_azalea_leaves", 1)
        text = text.replace("minecraft:cave_vines_plant:berries=true", "minecraft:cave_vines_plant:berries=true otherside:violet_cave_vines:berries=true otherside:violet_cave_vines_plant:berries=true", 1)
    # 1.104.0: the Crimson Eden: its plants, its leaves and veils, its fruit of light
    if "otherside:blush_grass" not in text:
        text = text.replace("minecraft:short_grass", "minecraft:short_grass otherside:blush_grass otherside:coral_star otherside:dawn_bell otherside:blushwood_sapling "
                            "otherside:blushwood_petals otherside:tall_blush_grass:half=lower otherside:blush_reed:half=lower", 1)
        text = text.replace("minecraft:flowering_azalea_leaves", "minecraft:flowering_azalea_leaves otherside:blushwood_leaves otherside:flowering_blushwood_leaves "
                            "otherside:blush_veil otherside:blush_veil_plant", 1)
        text = text.replace("minecraft:tall_grass:half=upper", "minecraft:tall_grass:half=upper otherside:tall_blush_grass:half=upper otherside:blush_reed:half=upper", 1)
        text = text.replace("minecraft:glowstone", "minecraft:glowstone otherside:lume", 1)
    # 1.106.0: the bunker's tubes of light
    if "otherside:lab_lamp" not in text:
        text = text.replace("minecraft:sea_lantern", "minecraft:sea_lantern otherside:lab_lamp", 1)
    # 1.105.0: the Ember Fen's plants and leaves
    if "otherside:ember_grass" not in text:
        text = text.replace("minecraft:short_grass", "minecraft:short_grass otherside:ember_grass otherside:ember_bloom otherside:emberwood_sapling", 1)
        text = text.replace("minecraft:flowering_azalea_leaves", "minecraft:flowering_azalea_leaves otherside:emberwood_leaves", 1)
    # 1.107.0: the Secret Garden's plants and leaves, and the sea's lantern (what grows in the sea is left plain, as the game's own is)
    if "otherside:golden_grass" not in text:
        text = text.replace("minecraft:short_grass", "minecraft:short_grass otherside:golden_grass otherside:sunpetal otherside:honeybell otherside:goldwillow_sapling "
                            "otherside:golden_petals otherside:tall_golden_grass:half=lower", 1)
        text = text.replace("minecraft:flowering_azalea_leaves", "minecraft:flowering_azalea_leaves otherside:goldwillow_leaves otherside:golden_vine otherside:golden_vine_plant", 1)
        text = text.replace("minecraft:tall_grass:half=upper", "minecraft:tall_grass:half=upper otherside:tall_golden_grass:half=upper", 1)
        text = text.replace("minecraft:sea_lantern", "minecraft:sea_lantern otherside:sea_lume", 1)
    if "block.10003" not in text:
        text = text.replace("minecraft:flowering_azalea_leaves minecraft:vine",
                            "minecraft:flowering_azalea_leaves minecraft:vine otherside:violet_birch_leaves")
        text = text.replace("minecraft:lilac:half=lower minecraft:rose_bush:half=lower minecraft:peony:half=lower\n",
                            "minecraft:lilac:half=lower minecraft:rose_bush:half=lower minecraft:peony:half=lower \\\n"
                            "  otherside:violet_birch_sapling otherside:lilac_bell\n", 1)
        text = text.replace("block.10004 =", "# 10003: the Violet Birch Forest's glowing leaves; 10005: its glowing flowers.\n"
                            "block.10003 = otherside:glowing_violet_birch_leaves\nblock.10005 = otherside:aura_bloom otherside:star_lily\n\nblock.10004 =", 1)
        text = text.replace("otherside:sap_log\n", "otherside:sap_log:sap=true\n")
        text = text.replace("otherside:spirit_portal otherside:sand_seal otherside:void_seal", "otherside:spirit_portal otherside:sand_seal otherside:void_seal otherside:void_return_portal")
    taken = set(re.findall(r"minecraft:(\w+)", text))
    lists = {k: [] for k, _, _ in KINDS if k}
    for b in vanilla_blocks():
        if b in taken:
            # a lamp that is out is still stone, wood or metal, but each state needs its own line: left plain
            continue
        for k, _, pattern in KINDS:
            if re.fullmatch(pattern, b):
                if k:
                    lists[k].append("minecraft:" + b)
                break
    for k, names in MOD.items():
        lists.setdefault(k, []).extend(names.split())
    notes = {k: note for k, note, _ in KINDS}
    notes.update({10035: "the mod's machines", 10036: "glowing crystal", 10037: "the clockwork's metal"})
    out = [text, "", "# 1.90.0: what each block is made of (PBR, lib/material.glsl), written by tools/shaderpack_190.py."]
    for k in sorted(lists):
        out.append(f"# {notes[k]}")
        out.append(wrap(f"block.{k} =", lists[k]))
    write(path, "\n".join(out) + "\n")
    print({k: len(v) for k, v in lists.items()})


def items():
    path = ROOT / "item.properties"
    text = read(path).split("\n# 1.90.0: ")[0].rstrip("\n")
    names = [f"minecraft:{m}_{t}" for m in ("iron", "golden", "diamond", "netherite") for t in
             ("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots")]
    names += ["minecraft:" + n for n in "chainmail_helmet chainmail_chestplate chainmail_leggings chainmail_boots shears mace bucket iron_ingot gold_ingot copper_ingot netherite_ingot".split()]
    names += ["otherside:" + n for n in mod_blades()]
    write(path, text + "\n\n# 1.90.0: metal in a hand or on a body: it shines (program/lit.fsh)\n" + wrap("item.10040 =", names)
          + "\n# 1.102.0: blades of light, in their own colours\nitem.10041 = otherside:vesperite_sword\n")


def mod_blades():
    models = Path("src/main/resources/assets/otherside/models/item")
    return sorted(p.stem for p in models.glob("*.json") if p.stem != "vesperite_sword" and re.fullmatch(r".*(sword|blade|katana|dagger|spear|axe|scythe|hammer|knife|halberd)", p.stem))


# ---------------------------------------------------------------- entry files
def entries():
    for name in ("deferred1", "deferred2", "composite1", "composite2"):
        for stage in ("vsh", "fsh"):
            write(ROOT / f"{name}.{stage}", f'#version 330 compatibility\n#include "/program/{name}.{stage}"\n')
    for stage in ("vsh", "fsh"):
        write(ROOT / f"gbuffers_lightning.{stage}", f'#version 330 compatibility\n#define LIGHTNING\n#include "/program/unlit.{stage}"\n')
    for p in list(ROOT.glob("*.[vfc]sh")):
        version, rest = read(p).split("\n", 1)
        write(ROOT / "spirit" / p.name, f"{version}\n#define SPIRIT_WORLD\n{rest}")
        write(ROOT / "eden" / p.name, f"{version}\n#define EDEN_WORLD\n{rest}")


# ---------------------------------------------------------------- options
NEW = {
    "LIGHT": "SOFT_SHADOWS COLORED_SHADOWS SUBSURFACE_LIGHT AMBIENT_OCCLUSION AO_STRENGTH BOUNCE_LIGHT BOUNCE_LIGHT_STRENGTH EFFECT_GLOW",
    "SKY": "NIGHT_SKY ROUND_SUN MORNING_MIST",
    "DETAIL": "PBR PBR_REFLECTIONS NORMAL_STRENGTH EMISSIVE_ORES EMISSIVE_STRENGTH PARALLAX PARALLAX_RELIEF PARALLAX_SHADOWS PARALLAX_DISTANCE PARALLAX_SAMPLES WAVING_PLANTS PLANT_SWAY",
    "CAMERA": "TAA SHARPENING AUTO_EXPOSURE TONEMAP LENS_FLARE LENS_FLARE_STRENGTH DEPTH_OF_FIELD DEPTH_OF_FIELD_STRENGTH MOTION_BLUR MOTION_BLUR_STRENGTH",
}
SLIDERS = ("AO_STRENGTH BOUNCE_LIGHT_STRENGTH EFFECT_GLOW NORMAL_STRENGTH EMISSIVE_STRENGTH PARALLAX_RELIEF SHARPENING LENS_FLARE_STRENGTH "
           "DEPTH_OF_FIELD_STRENGTH MOTION_BLUR_STRENGTH")
PROFILES = {
    "SIMPLE": "!SOFT_SHADOWS !COLORED_SHADOWS SUBSURFACE_LIGHT !AMBIENT_OCCLUSION !BOUNCE_LIGHT PBR !PBR_REFLECTIONS !PARALLAX_SHADOWS TAA !LENS_FLARE NIGHT_SKY !MORNING_MIST",
    "MEDIUM": "SOFT_SHADOWS COLORED_SHADOWS SUBSURFACE_LIGHT AMBIENT_OCCLUSION !BOUNCE_LIGHT PBR PBR_REFLECTIONS !PARALLAX_SHADOWS TAA LENS_FLARE NIGHT_SKY MORNING_MIST",
    "HIGH": "SOFT_SHADOWS COLORED_SHADOWS SUBSURFACE_LIGHT AMBIENT_OCCLUSION BOUNCE_LIGHT PBR PBR_REFLECTIONS PARALLAX_SHADOWS TAA LENS_FLARE NIGHT_SKY MORNING_MIST",
    "ULTRA": "SOFT_SHADOWS COLORED_SHADOWS SUBSURFACE_LIGHT AMBIENT_OCCLUSION BOUNCE_LIGHT PBR PBR_REFLECTIONS PARALLAX_SHADOWS TAA LENS_FLARE NIGHT_SKY MORNING_MIST",
}
SAMPLES = {"SIMPLE": 12, "MEDIUM": 16, "HIGH": 24, "ULTRA": 32}

TEXTS = {
    "SOFT_SHADOWS": ("Sombras realistas", "A sombra é nítida perto do que a faz e fica mais suave quanto mais longe ela cai.",
                     "Realistic shadows", "A shadow is sharp near what casts it and softer the farther it falls."),
    "COLORED_SHADOWS": ("Sombras coloridas", "O sol que passa por vidro colorido pinta o chão com a cor dele.",
                        "Coloured shadows", "The sun through stained glass paints the ground with its colour."),
    "SUBSURFACE_LIGHT": ("Luz através das folhas", "O sol atravessa folhas, grama e neve, que brilham contra a luz.",
                         "Light through leaves", "The sun shines through leaves, grass and snow."),
    "AMBIENT_OCCLUSION": ("Sombra dos cantos", "Cantos e frestas ficam mais escuros.", "Corner shading", "Corners and creases are darker."),
    "AO_STRENGTH": ("Força da sombra dos cantos", "", "Corner shading strength", ""),
    "BOUNCE_LIGHT": ("Luz rebatida", "O que está iluminado joga um pouco da sua cor no que está do lado. Precisa da sombra dos cantos.",
                     "Bounced light", "Lit things throw a little of their colour on what is beside them. Needs corner shading."),
    "BOUNCE_LIGHT_STRENGTH": ("Força da luz rebatida", "", "Bounced light strength", ""),
    "EFFECT_GLOW": ("Brilho dos efeitos do mod", "Quanto as magias, os golpes, as auras e as raízes espirituais brilham.",
                    "Glow of the mod's effects", "How bright the spells, slashes, auras and spirit roots shine."),
    "NIGHT_SKY": ("Via Láctea", "Nas noites limpas, a Via Láctea e mais estrelas.", "Milky way", "The milky way and more stars on clear nights."),
    "ROUND_SUN": ("Sol redondo", "", "Round sun", ""),
    "MORNING_MIST": ("Neblina da manhã", "De manhã cedo uma neblina baixa cobre a terra. Precisa da luz volumétrica.",
                     "Morning mist", "A low mist lies over the land in the early morning. Needs volumetric light."),
    "PBR": ("Materiais (PBR)", "Cada bloco do seu material: pedra polida, metal e gemas brilham; madeira e terra não. Feito das próprias texturas (não precisa de pacote); pacotes LabPBR usam os mapas deles.",
            "Materials (PBR)", "Every block of its own stuff: polished stone, metal and gems shine, wood and earth do not. Made from the textures themselves (no pack needed); LabPBR packs use their own maps."),
    "PBR_REFLECTIONS": ("Reflexos nos blocos", "Blocos lisos e o chão molhado refletem o mundo.", "Reflections on blocks", "Smooth blocks and wet ground mirror the world."),
    "NORMAL_STRENGTH": ("Força das texturas em relevo", "", "Texture bumps strength", ""),
    "EMISSIVE_ORES": ("Minérios brilhantes", "As gemas e os metais dos minérios brilham de leve no escuro.", "Glowing ores", "The gems and metals in the ores glow faintly in the dark."),
    "EMISSIVE_STRENGTH": ("Força do que brilha", "", "Strength of glowing blocks", ""),
    "PARALLAX": ("Relevo dos blocos", "Parallax: de perto, cada pixel dos blocos ganha altura de verdade. Funciona com as texturas normais do Minecraft e do mod.",
                 "Block relief", "Parallax: up close every pixel of the blocks has a real height. Works with the game's and the mod's own textures."),
    "PARALLAX_RELIEF": ("Profundidade do relevo", "", "Relief depth", ""),
    "PARALLAX_SHADOWS": ("Sombra no relevo", "O relevo dos blocos faz pequenas sombras.", "Relief shadows", "The relief casts its own small shadows."),
    "TAA": ("Suavizar a imagem (TAA)", "Tira os serrilhados e o chuvisco das sombras e dos reflexos.", "Smooth picture (TAA)", "Smooths jagged edges and the grain of shadows and reflections."),
    "SHARPENING": ("Nitidez", "", "Sharpness", ""),
    "AUTO_EXPOSURE": ("Olho que se acostuma", "A imagem clareia aos poucos no escuro e escurece na luz forte.", "Eye adaptation", "The picture slowly brightens in the dark and dims in strong light."),
    "TONEMAP": ("Estilo das cores", "Cinema: cores vivas e contraste natural. Forte: contraste alto (ACES). Suave: claro e macio.",
                "Colour style", "Film: vivid colours, natural contrast. Strong: high contrast (ACES). Soft: light and gentle."),
    "LENS_FLARE": ("Reflexo na lente", "Círculos de luz na tela quando o sol aparece.", "Lens flare", "Circles of light across the screen when the sun is in view."),
    "LENS_FLARE_STRENGTH": ("Força do reflexo na lente", "", "Lens flare strength", ""),
    "DEPTH_OF_FIELD": ("Foco da câmera", "O que você não está olhando fica desfocado.", "Depth of field", "What you are not looking at is out of focus."),
    "DEPTH_OF_FIELD_STRENGTH": ("Força do desfoque", "", "Depth of field strength", ""),
    "MOTION_BLUR": ("Borrão de movimento", "A imagem borra quando a câmera gira.", "Motion blur", "The picture smears as the camera turns."),
    "MOTION_BLUR_STRENGTH": ("Força do borrão", "", "Motion blur strength", ""),
}
VALUES = {"pt_br": {"value.TONEMAP.1": "Cinema", "value.TONEMAP.2": "Forte", "value.TONEMAP.3": "Suave", "screen.DETAIL": "Materiais, relevo e plantas",
                    "profile.comment": "Simples: leve para o computador (sem sombras nem reflexos). Médio: sombras, materiais e reflexos. Alto: tudo ligado. Ultra: tudo ligado e mais nítido (para computadores fortes)."},
          "en_us": {"value.TONEMAP.1": "Film", "value.TONEMAP.2": "Strong", "value.TONEMAP.3": "Soft", "screen.DETAIL": "Materials, relief and plants"}}


def properties():
    path = ROOT / "shaders.properties"
    text = read(path)
    if "program.composite2" not in text:
        text = text.replace("# four profiles:", """# 1.90.0: what each lit thing is (its mirror, its distance) is written whole, never blended with what is behind it
blend.gbuffers_terrain.colortex5 = off
blend.gbuffers_terrain.colortex6 = off
blend.gbuffers_block.colortex5 = off
blend.gbuffers_block.colortex6 = off
blend.gbuffers_entities.colortex5 = off
blend.gbuffers_entities.colortex6 = off
blend.gbuffers_hand.colortex5 = off
blend.gbuffers_hand.colortex6 = off
blend.gbuffers_textured.colortex5 = off
blend.gbuffers_textured.colortex6 = off
blend.gbuffers_textured_lit.colortex5 = off
blend.gbuffers_textured_lit.colortex6 = off

# the passes that are not needed are left out
program.deferred.enabled = AMBIENT_OCCLUSION
program.composite2.enabled = DEPTH_OF_FIELD || MOTION_BLUR

# four profiles:""")
    out = []
    for line in text.split("\n"):
        m = re.match(r"profile\.(\w+) = (.*)", line)
        if m:
            words = [w for w in m.group(2).split() if w.lstrip("!").split("=")[0] not in
                     [x.lstrip("!") for x in PROFILES[m.group(1)].split()] + ["PARALLAX_SAMPLES"]]
            line = f"profile.{m.group(1)} = " + " ".join(words + PROFILES[m.group(1)].split() + [f"PARALLAX_SAMPLES={SAMPLES[m.group(1)]}"])
        m = re.match(r"screen\.(\w+) = (.*)", line)
        if m and m.group(1) in NEW:
            words = [w for w in m.group(2).split() if w not in NEW[m.group(1)].split() and w != "PARALLAX_DEPTH"]
            line = f"screen.{m.group(1)} = " + " ".join(NEW[m.group(1)].split() + words)
        if line.startswith("sliders ="):
            words = [w for w in line.split("=")[1].split() if w not in SLIDERS.split() and w != "PARALLAX_DEPTH"]
            line = "sliders = " + " ".join(words + SLIDERS.split())
        out.append(line)
    write(path, "\n".join(out))


def lang():
    for code, i in (("pt_br", 0), ("en_us", 2)):
        path = ROOT / "lang" / f"{code}.lang"
        have = {}
        for line in read(path).split("\n"):
            if "=" in line:
                k, v = line.split("=", 1)
                have[k] = v
        for k in ("option.PARALLAX_DEPTH", "option.PARALLAX.comment"):
            have.pop(k, None)
        for option, t in TEXTS.items():
            have["option." + option] = t[i]
            if t[i + 1]:
                have[f"option.{option}.comment"] = t[i + 1]
        have.update(VALUES[code])
        write(path, "\n".join(f"{k}={v}" for k, v in have.items()) + "\n")


blocks()
items()
entries()
properties()
lang()
