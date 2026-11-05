# The texts of 1.41.0 (wounds and the Bandage, the wardrobe and its sub-armors). Run from the repo root.
import json

TEXTS = {
    'item.otherside.bandage': ('Bandagem', 'Bandage'),
    'item.otherside.bandage.desc': ('Clique com o botão direito e escolha a parte ferida', 'Right-click and pick the wounded part'),
    'item.otherside.padded_cap': ('Touca Acolchoada', 'Padded Cap'),
    'item.otherside.gambeson': ('Gibão Acolchoado', 'Gambeson'),
    'item.otherside.padded_trousers': ('Calça Acolchoada', 'Padded Trousers'),
    'item.otherside.padded_boots': ('Botas Acolchoadas', 'Padded Boots'),
    'item.otherside.bone_mail_coif': ('Coifa de Malha de Osso', 'Bone Mail Coif'),
    'item.otherside.bone_mail_shirt': ('Camisa de Malha de Osso', 'Bone Mail Shirt'),
    'item.otherside.bone_mail_leggings': ('Calça de Malha de Osso', 'Bone Mail Leggings'),
    'item.otherside.bone_mail_boots': ('Botas de Malha de Osso', 'Bone Mail Boots'),
    'item.otherside.spirit_weave_hood': ('Capuz de Tecido Espiritual', 'Spirit Weave Hood'),
    'item.otherside.spirit_weave_robe': ('Manto de Tecido Espiritual', 'Spirit Weave Robe'),
    'item.otherside.spirit_weave_leggings': ('Calça de Tecido Espiritual', 'Spirit Weave Leggings'),
    'item.otherside.spirit_weave_shoes': ('Sapatos de Tecido Espiritual', 'Spirit Weave Shoes'),
    'death.attack.otherside.bleeding': ('%1$s sangrou até a morte', '%1$s bled to death'),
    'death.attack.otherside.bleeding.player': ('%1$s sangrou até a morte fugindo de %2$s', '%1$s bled to death whilst fighting %2$s'),
    # wounds
    'injury.otherside.screen': ('Ferimentos', 'Wounds'),
    'injury.otherside.none': ('Nenhum ferimento.', 'No wounds.'),
    'injury.otherside.hint': ('Clique numa parte ferida para enfaixar', 'Click a wounded part to bandage it'),
    'injury.otherside.click': ('Clique para enfaixar (gasta 1 bandagem)', 'Click to bandage (uses 1 bandage)'),
    'injury.otherside.wrapped': ('Enfaixado', 'Bandaged'),
    'injury.otherside.bleeding': ('Sangrando!', 'Bleeding!'),
    'injury.otherside.part.head': ('Cabeça', 'Head'),
    'injury.otherside.part.torso': ('Tronco', 'Torso'),
    'injury.otherside.part.arms': ('Braços e mãos', 'Arms and hands'),
    'injury.otherside.part.legs': ('Pernas', 'Legs'),
    'injury.otherside.part.feet': ('Pés', 'Feet'),
    'injury.otherside.level.0': ('Sem ferimento', 'Unhurt'),
    'injury.otherside.level.1': ('Ferimento leve', 'Light wound'),
    'injury.otherside.level.2': ('Ferimento sério', 'Serious wound'),
    'injury.otherside.level.3': ('Ferimento grave', 'Grave wound'),
    'injury.otherside.effect.head': ('Tonturas de vez em quando; grave, a vista escurece', 'Dizzy spells now and then; grave, the sight goes dark'),
    'injury.otherside.effect.torso': ('Menos vida máxima', 'Less maximum health'),
    'injury.otherside.effect.arms': ('Golpes mais fracos e lentos, minera mais devagar', 'Weaker, slower blows; slower mining'),
    'injury.otherside.effect.legs': ('Anda mais devagar', 'Slower steps'),
    'injury.otherside.effect.feet': ('Anda mais devagar e pula menos', 'Slower steps, lower jumps'),
    # wardrobe
    'wardrobe.otherside.sub': ('Sub', 'Sub'),
    'wardrobe.otherside.cosmetic': ('Visual', 'Look'),
    'wardrobe.otherside.part.head': ('cabeça', 'head'),
    'wardrobe.otherside.part.chest': ('peito', 'chest'),
    'wardrobe.otherside.part.legs': ('pernas', 'legs'),
    'wardrobe.otherside.part.feet': ('pés', 'feet'),
    'wardrobe.otherside.sub_slot': ('Sub-armadura (%s)', 'Sub-armor (%s)'),
    'wardrobe.otherside.sub_slot.hint': ('Uma armadura leve por baixo da armadura: couro, cota de malha, acolchoada, malha de osso ou tecido espiritual',
                                         'A light armor under the armor: leather, chainmail, padded, bone mail or spirit weave'),
    'wardrobe.otherside.cosmetic_slot': ('Armadura cosmética (%s)', 'Cosmetic armor (%s)'),
    'wardrobe.otherside.cosmetic_slot.hint': ('O que aparece no lugar da armadura (ela continua protegendo)',
                                              'What is shown in place of the armor (it keeps protecting)'),
    'wardrobe.otherside.sub_worn': ('Sub-armadura: soma %s%% da proteção', 'Sub-armor: adds %s%% of its protection'),
    'wardrobe.otherside.cosmetic_worn': ('Cosmética: só aparência', 'Cosmetic: looks only'),
    'wardrobe.otherside.mode.cosmetic': ('Mostrar a cosmética', 'Show the cosmetic'),
    'wardrobe.otherside.mode.cosmetic.hint': ('Aparece a peça cosmética (ou a armadura, se não houver)', 'The cosmetic piece is shown (or the armor, if there is none)'),
    'wardrobe.otherside.mode.real': ('Mostrar a armadura', 'Show the armor'),
    'wardrobe.otherside.mode.real.hint': ('Aparece a armadura de verdade', 'The real armor is shown'),
    'wardrobe.otherside.mode.hidden': ('Esconder', 'Hide'),
    'wardrobe.otherside.mode.hidden.hint': ('Nada aparece nessa parte do corpo', 'Nothing is shown on that part of the body'),
    'wardrobe.otherside.mode.click': ('Clique para trocar', 'Click to change'),
}


def write(path, idx):
    data = json.load(open(path, encoding='utf-8'))
    for key, value in TEXTS.items():
        data[key] = value[idx]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')


write('src/main/resources/assets/otherside/lang/pt_br.json', 0)
write('src/main/resources/assets/otherside/lang/en_us.json', 1)
print(len(TEXTS), 'texts')
