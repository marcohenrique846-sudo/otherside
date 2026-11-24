"""Texts of the 1.52.0 update (rain strengths, the building helper spells). Run from the repo root:
python tools/otherside_152_assets.py

The Star Atlas's model comes from tools/star_atlas_model.py and the Surgery Table's from tools/surgery_table_model.py;
the bestiary's texts from tools/bestiary_texts.py.
"""
import json
import os

RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'otherside', 'lang')

TEXTS = {
    # rain
    'commands.otherside.weather.rain.light': ('Chuva fraca', 'Light rain'),
    'commands.otherside.weather.rain.medium': ('Chuva média', 'Medium rain'),
    'commands.otherside.weather.rain.heavy': ('Chuva forte', 'Heavy rain'),
    # Excavation
    'spell.otherside.excavate': ('Escavação', 'Excavation'),
    'spell.otherside.excavate.desc': (
        'Cava um cubo no bloco para onde você olha, ou um túnel 3 por 3 bem comprido (agache e lance para trocar). Os blocos se '
        'desmancham um depois do outro, do mais perto ao mais longe, e o que eles soltam vai para o seu inventário, como se fossem '
        'quebrados com uma picareta. Não mexe em blocos inquebráveis, muito duros (obsidiana para cima), que guardam coisas, nem em '
        'líquidos.',
        'Digs a cube into the block you look at, or a long 3 by 3 tunnel (sneak and cast to switch). The blocks crumble one after '
        'the other, nearest first, and what they drop goes into your inventory, as if broken with a pickaxe. Leaves alone blocks '
        'that cannot be broken, very hard ones (obsidian and up), ones that hold things, and liquids.'),
    'spell.otherside.excavate.effect': ('Cubo de lado %s (túnel 3 vezes mais longo)', 'A cube of side %s (a tunnel three times as long)'),
    'excavate.otherside.shape.cube': ('Cubo', 'Cube'),
    'excavate.otherside.shape.tunnel': ('Túnel', 'Tunnel'),
    'message.otherside.excavate.shape': ('Escavação: %s (agache e lance de novo para trocar)', 'Excavation: %s (sneak and cast again to switch)'),
    'message.otherside.excavate.nothing': ('Não há nada que a magia possa tirar aí', 'There is nothing there the spell can take'),
    'message.otherside.excavate.dug': ('%s blocos escavados', '%s blocks dug'),
    # Swap
    'spell.otherside.swap': ('Troca', 'Swap'),
    'spell.otherside.swap.desc': (
        'Troca a superfície para onde você olha pelo bloco na sua mão: os blocos do mesmo tipo ligados a ele (lado a lado, ou um '
        'degrau acima ou abaixo) e virados para o mesmo lado. Os blocos antigos vão inteiros para o seu inventário; escadas, lajes e '
        'troncos mantêm a direção. Gasta os blocos do inventário (nada no criativo).',
        'Swaps the surface you look at for the block in your hand: the blocks of the same kind joined to it (side by side, or a '
        'step up or down) and facing the same way. The old blocks go whole into your inventory; stairs, slabs and logs keep their '
        'way round. Spends blocks from the inventory (none in creative).'),
    'spell.otherside.swap.effect': ('Raio de %s blocos', 'Radius of %s blocks'),
    'message.otherside.swap.same': ('Esse já é o bloco da sua mão', 'That is already the block in your hand'),
    'message.otherside.swap.swapped': ('%s blocos trocados', '%s blocks swapped'),
    # Flattening
    'spell.otherside.flatten': ('Aplainar', 'Flattening'),
    'spell.otherside.flatten.desc': (
        'Nivela o terreno em volta de você na altura dos seus pés: tudo o que estiver até 10 blocos acima sai (e vai para o '
        'inventário) e os buracos até 3 blocos abaixo são tapados com o bloco do chão onde você está, tirado do inventário (o que '
        'foi cavado entra primeiro). Num chão de grama, a camada de cima volta a ser grama. Lance em pé no chão.',
        'Levels the ground round you at your feet: everything up to 10 blocks above comes off (into your inventory) and the holes '
        'down to 3 blocks below are filled with the block of the ground you stand on, taken from the inventory (what was dug comes '
        'first). On grassy ground the top layer is grass again. Cast standing on the ground.'),
    'spell.otherside.flatten.effect': ('Raio de %s blocos', 'Radius of %s blocks'),
    'message.otherside.flatten.ground': ('Fique em pé no chão para aplainar', 'Stand on the ground to flatten it'),
    'message.otherside.flatten.flat': ('O terreno aqui já está plano', 'The ground here is already flat'),
    'message.otherside.flatten.done': ('Aplainando: %s blocos tirados, %s buracos tapados', 'Flattening: %s blocks taken off, %s holes filled'),
    # the Star Atlas's texts without the worlds it no longer knows
    'item.otherside.star_atlas.desc': ('Use para abrir a galáxia e viajar entre o Overworld e o Castelo no Vazio',
                                       'Use to open the galaxy and travel between the Overworld and the Void Castle'),
}


def main():
    for name, idx in (('pt_br.json', 0), ('en_us.json', 1)):
        path = os.path.join(RES, name)
        data = json.load(open(path, encoding='utf-8'))
        for key, value in TEXTS.items():
            data[key] = value[idx]
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')
    print(len(TEXTS), 'texts')


if __name__ == '__main__':
    main()
