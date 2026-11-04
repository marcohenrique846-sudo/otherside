# The combat mode's texts (pt_br, en_us). Run from the repo root: python tools/combat_lang.py
import json

T = {
 'item.otherside.longsword': ('Espada Longa', 'Longsword'),
 'item.otherside.greatsword': ('Montante', 'Greatsword'),
 'item.otherside.spear': ('Lança', 'Spear'),
 'item.otherside.daggers': ('Adagas', 'Daggers'),
 'item.otherside.combat_weapon.style': ('Estilo: %s', 'Style: %s'),
 'item.otherside.combat_weapon.special': ('Especial: %s', 'Special: %s'),
 'item.otherside.combat_weapon.hint': ('No modo de combate (Z): clique para os combos, botão direito para defender.',
                                       'In the combat mode (Z): click for the combos, right-click to guard.'),
 'key.otherside.combat_mode': ('Modo de combate', 'Combat mode'),
 'key.otherside.combat_dodge': ('Esquivar (modo de combate)', 'Dodge (combat mode)'),
 'key.otherside.combat_special': ('Golpe especial (modo de combate)', 'Special blow (combat mode)'),
 'combat.otherside.on': ('§6⚔ Modo de combate ligado', '§6⚔ Combat mode on'),
 'combat.otherside.off': ('§7Modo de combate desligado', '§7Combat mode off'),
 'combat.otherside.no_fury': ('§7A fúria ainda não está cheia', '§7Your fury is not full yet'),
 'screen.otherside.magic.tab.combat': ('Combate', 'Combat'),
 'screen.otherside.magic.sub.skills': ('Habilidades', 'Skills'),
 'screen.otherside.magic.sub.weapons': ('Armas e Golpes', 'Weapons and Blows'),
 'combat.otherside.title': ('Modo de Combate', 'Combat Mode'),
 'combat.otherside.status_on': ('LIGADO (%s)', 'ON (%s)'),
 'combat.otherside.status_off': ('desligado (%s para ligar)', 'off (%s to turn on)'),
 'combat.otherside.points': ('Pontos de Combate: %s', 'Combat Points: %s'),
 'combat.otherside.keys': ('%s liga/desliga · clique: combo · %s: esquivar · botão direito: defender · %s: especial (fúria cheia)',
                           '%s on/off · click: combo · %s: dodge · right-click: guard · %s: special (full fury)'),
 'combat.otherside.earn': ('Derrote monstros com o modo ligado para ganhar pontos: 1 por monstro, 3 por monstro armado, 10 por chefe.',
                           'Defeat monsters with the mode on to earn points: 1 per monster, 3 per armed monster, 10 per boss.'),
 'combat.otherside.slot.dodge': ('Esquiva (uma de cada vez)', 'Dodge (one at a time)'),
 'combat.otherside.slot.passive': ('Passivas (duas de cada vez)', 'Passives (two at a time)'),
 'combat.otherside.slot.move': ('Golpes novos (sempre ativos)', 'New blows (always on)'),
 'combat.otherside.learn': ('Aprender · %s pontos', 'Learn · %s points'),
 'combat.otherside.equip': ('Equipar', 'Equip'),
 'combat.otherside.equipped': ('Equipada', 'Equipped'),
 'combat.otherside.slot_n': ('Espaço %s', 'Slot %s'),
 'combat.otherside.always': ('Aprendido: sempre ativo', 'Learned: always on'),
 'combat.otherside.combo': ('Combo: %s', 'Combo: %s'),
 'combat.otherside.special': ('Especial: %s (%s com a fúria cheia)', 'Special: %s (%s with full fury)'),
 'combat.otherside.controls': ('Como lutar', 'How to fight'),
 'combat.otherside.controls.text': (
  'Z liga o modo de combate. Com ele ligado, o clique não quebra blocos: aperte Z de novo para minerar.\n'
  'Cada clique dá o próximo golpe do combo da arma; clicar durante um golpe já guarda o próximo.\n'
  'Os golpes, a esquiva e a defesa gastam stamina (a barra verde embaixo da mira), que volta sozinha.\n'
  'R esquiva para o lado que você está andando (para trás se estiver parado): você fica invulnerável por um instante.\n'
  'Com uma arma do mod, segure o botão direito para defender golpes de frente. Sem stamina, a defesa quebra.\n'
  'Acertar golpes enche a fúria (a barra laranja). Cheia, G solta o golpe especial da arma.\n'
  'Cuidado: alguns zumbis e esqueletos nascem armados e também lutam em combos.',
  'Z turns the combat mode on. While it is on, clicking breaks no blocks: press Z again to mine.\n'
  "Each click strikes the next blow of the weapon's combo; a click during a blow queues the next one.\n"
  'Blows, dodges and the guard spend stamina (the green bar under the crosshair), which comes back on its own.\n'
  'R dodges the way you are walking (backward when standing still): you are invulnerable for a moment.\n'
  "With one of the mod's weapons, hold right-click to guard blows from the front. Out of stamina, the guard breaks.\n"
  "Landing blows fills your fury (the orange bar). Once full, G unleashes the weapon's special.\n"
  'Beware: some zombies and skeletons are born armed and fight in combos too.'),
 # styles
 'combat.otherside.style.fists': ('Punhos', 'Fists'),
 'combat.otherside.style.fists.desc': ('Mão vazia (ou qualquer item que não seja arma): socos rápidos.', 'Empty hand (or anything that is not a weapon): quick punches.'),
 'combat.otherside.style.sword': ('Espada', 'Sword'),
 'combat.otherside.style.sword.desc': ('Qualquer espada do Minecraft: cortes equilibrados.', 'Any Minecraft sword: balanced cuts.'),
 'combat.otherside.style.axe': ('Machado', 'Axe'),
 'combat.otherside.style.axe.desc': ('Qualquer machado: dois golpes pesados.', 'Any axe: two heavy chops.'),
 'combat.otherside.style.longsword': ('Espada Longa', 'Longsword'),
 'combat.otherside.style.longsword.desc': ('Duas mãos, cortes largos e alcance maior. Ferro e couro.', 'Two hands, wide cuts and longer reach. Iron and leather.'),
 'combat.otherside.style.greatsword': ('Montante', 'Greatsword'),
 'combat.otherside.style.greatsword.desc': ('Lento e enorme: varre tudo à frente e esmaga o chão. Bloco de ferro.', 'Slow and huge: sweeps everything ahead and smashes the ground. Iron block.'),
 'combat.otherside.style.spear': ('Lança', 'Spear'),
 'combat.otherside.style.spear.desc': ('O maior alcance: estocadas longas e um giro em volta. Ferro e gravetos.', 'The longest reach: long thrusts and a spin all around. Iron and sticks.'),
 'combat.otherside.style.daggers': ('Adagas', 'Daggers'),
 'combat.otherside.style.daggers.desc': ('Uma em cada mão: combo de cinco golpes muito rápidos. Ferro e couro.', 'One in each hand: a combo of five very quick blows. Iron and leather.'),
 # skills
 'combat.otherside.skill.roll': ('Rolamento', 'Roll'),
 'combat.otherside.skill.roll.desc': ('Rola no chão para longe do perigo, invulnerável no começo. Custa 3 de stamina.', 'Rolls along the ground out of harm, invulnerable at first. Costs 3 stamina.'),
 'combat.otherside.skill.step': ('Passo Rápido', 'Quick Step'),
 'combat.otherside.skill.step.desc': ('Um passo curto e rápido, que acaba antes e custa só 2 de stamina.', 'A short, quick step that ends sooner and costs only 2 stamina.'),
 'combat.otherside.skill.parry': ('Aparar', 'Parry'),
 'combat.otherside.skill.parry.desc': ('Defender bem na hora do golpe anula todo o dano, atordoa o atacante e dá fúria.', 'Guarding just as the blow lands stops all of it, staggers the attacker and gives fury.'),
 'combat.otherside.skill.endurance': ('Fôlego', 'Endurance'),
 'combat.otherside.skill.endurance.desc': ('50% mais stamina, que volta 30% mais rápido.', '50% more stamina, coming back 30% faster.'),
 'combat.otherside.skill.berserker': ('Berserker', 'Berserker'),
 'combat.otherside.skill.berserker.desc': ('Com menos de 40% da vida, seus golpes causam 35% mais dano.', 'Below 40% health, your blows deal 35% more damage.'),
 'combat.otherside.skill.light_feet': ('Pés Leves', 'Light Feet'),
 'combat.otherside.skill.light_feet.desc': ('As esquivas gastam 40% menos stamina.', 'Dodges spend 40% less stamina.'),
 'combat.otherside.skill.dash_strike': ('Ataque Correndo', 'Dash Strike'),
 'combat.otherside.skill.dash_strike.desc': ('Correndo, o primeiro clique vira uma investida com um corte forte.', 'While sprinting, the first click becomes a lunge with a strong cut.'),
 'combat.otherside.skill.air_strike': ('Golpe Aéreo', 'Air Strike'),
 'combat.otherside.skill.air_strike.desc': ('Caindo, o clique te joga no chão com um golpe que acerta tudo em volta.', 'While falling, a click slams you down with a blow that hits all around.'),
 'combat.otherside.skill.extended_combo': ('Combo Estendido', 'Extended Combo'),
 'combat.otherside.skill.extended_combo.desc': ('Todo combo ganha um último golpe: um giro que acerta tudo em volta.', 'Every combo gets one last blow: a spin that hits all around.'),
 # /ots combat
 'commands.otherside.combat.mode_on': ('%s entrou no modo de combate', '%s is now in the combat mode'),
 'commands.otherside.combat.mode_on_many': ('%s jogadores entraram no modo de combate', '%s players are now in the combat mode'),
 'commands.otherside.combat.mode_off': ('%s saiu do modo de combate', '%s left the combat mode'),
 'commands.otherside.combat.mode_off_many': ('%s jogadores saíram do modo de combate', '%s players left the combat mode'),
 'commands.otherside.combat.points': ('%s agora tem %s Pontos de Combate', '%s now has %s Combat Points'),
 'commands.otherside.combat.points_many': ('Pontos de Combate de %s jogadores mudados', 'Combat Points of %s players changed'),
 'commands.otherside.combat.learn': ('Habilidade de combate ensinada a %s', 'Combat skill taught to %s'),
 'commands.otherside.combat.learn_many': ('Habilidade de combate ensinada a %s jogadores', 'Combat skill taught to %s players'),
 'commands.otherside.combat.learn_all': ('%s aprendeu todas as habilidades de combate', '%s learned every combat skill'),
 'commands.otherside.combat.learn_all_many': ('%s jogadores aprenderam todas as habilidades de combate', '%s players learned every combat skill'),
 'commands.otherside.combat.forget': ('%s esqueceu as habilidades de combate (pontos devolvidos: agora tem %s)', '%s forgot the combat skills (points given back: now %s)'),
 'commands.otherside.combat.forget_many': ('%s jogadores esqueceram as habilidades de combate', '%s players forgot the combat skills'),
 'commands.otherside.combat.fill': ('Stamina e fúria de %s cheias', "%s's stamina and fury filled up"),
 'commands.otherside.combat.fill_many': ('Stamina e fúria de %s jogadores cheias', 'Stamina and fury of %s players filled up'),
 'commands.otherside.combat.arm': ('%s monstros armados (agora lutam em combos)', '%s monsters armed (they fight in combos now)'),
 'commands.otherside.combat.unknown_skill': ('Habilidade de combate desconhecida', 'Unknown combat skill'),
}

MOVES = {
 'jab': ('Jab', 'Jab'), 'cross': ('Direto', 'Cross'), 'hook': ('Gancho', 'Hook'),
 'sword_1': ('Corte', 'Cut'), 'sword_2': ('Corte de Volta', 'Backcut'), 'sword_3': ('Corte Vertical', 'Downward Cut'),
 'axe_1': ('Machadada', 'Chop'), 'axe_2': ('Machadada Pesada', 'Heavy Chop'),
 'longsword_1': ('Corte Largo', 'Wide Cut'), 'longsword_2': ('Corte Largo de Volta', 'Wide Backcut'), 'longsword_3': ('Golpe Vertical', 'Overhead Cut'),
 'greatsword_1': ('Varredura', 'Sweep'), 'greatsword_2': ('Varredura de Volta', 'Backsweep'), 'greatsword_3': ('Esmagar', 'Smash'),
 'spear_1': ('Estocada', 'Thrust'), 'spear_2': ('Estocada Dupla', 'Second Thrust'), 'spear_3': ('Giro da Lança', 'Spear Spin'),
 'daggers_1': ('Talho', 'Slice'), 'daggers_2': ('Talho Cruzado', 'Cross Slice'), 'daggers_3': ('Pontada', 'Stab'),
 'daggers_4': ('Pontada Cruzada', 'Cross Stab'), 'daggers_5': ('Corte Duplo', 'Double Cut'),
 'dash_strike': ('Ataque Correndo', 'Dash Strike'), 'air_strike': ('Golpe Aéreo', 'Air Strike'), 'finisher': ('Giro Final', 'Finishing Spin'),
 'rising_fist': ('Punho Ascendente', 'Rising Fist'), 'piercing_lunge': ('Estocada Perfurante', 'Piercing Lunge'),
 'cleaver': ('Cutelo', 'Cleaver'), 'whirlwind': ('Redemoinho', 'Whirlwind'), 'earthquake': ('Terremoto', 'Earthquake'),
 'storm_charge': ('Investida Tempestade', 'Storm Charge'), 'blade_storm': ('Tempestade de Lâminas', 'Blade Storm'),
 'roll': ('Rolamento', 'Roll'), 'step': ('Passo Rápido', 'Quick Step'),
}
for k, v in MOVES.items():
    T['combat.otherside.move.' + k] = v

for path, idx in (('src/main/resources/assets/otherside/lang/pt_br.json', 0), ('src/main/resources/assets/otherside/lang/en_us.json', 1)):
    data = json.load(open(path, encoding='utf-8'))
    for k, v in T.items():
        data[k] = v[idx]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')
print(len(T), 'texts')
