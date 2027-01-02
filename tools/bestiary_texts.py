# The bestiary's "about" texts and each entry's history (pt_br, en_us). Run from the repo root: python tools/bestiary_texts.py
import json, re, sys

C = 'creature'
I = 'item'

# (kind, id): (about_pt, about_en, [(version, pt, en), ...])  -- the first version is when it came
DATA = {
 (C, 'dune_guardian'): (
  'O primeiro chefe do mod: guarda a Pirâmide do Sol, no deserto, e dorme no trono do grande salão até alguém entrar. Do tamanho de um jogador, tem chifres, asas de penas de ouro e um khopesh. Luta com golpes em sequência, mergulha como um falcão, lança penas e ergue obeliscos; na metade da vida arde, dispara um raio de sol e chama o próprio sol: só escapa quem se esconde atrás de um obelisco ou de um pilar.',
  'The mod\'s first boss: it guards the Pyramid of the Sun, in the desert, and sleeps on the throne of its great hall until someone walks in. As tall as a player, it has horns, wings of golden feathers and a khopesh. It strikes blow after blow, dives like a falcon, throws its feathers and raises obelisks; at half its life it burns, fires a ray of the sun and calls down the sun itself: only those behind an obelisk or a pillar are spared.',
  [('1.1.0', 'Chegou como chefe de um pequeno templo de arenito, invocado no Altar das Dunas.', 'Came as the boss of a small sandstone temple, summoned at the Dune Altar.'),
   ('1.2.0', 'Refeito por inteiro: Santuário das Dunas com cofre selado, modelo novo, rochas, Chamado das Areias e revanche com um Núcleo das Dunas.', 'Remade from scratch: the Dune Sanctuary with a sealed vault, a new model, boulders, Call of the Sands and a rematch with a Dune Core.'),
   ('1.31.0', 'Virou a 1ª missão do mapa de Missões; a vitória conta para todos os jogadores a até 64 blocos.', 'Became the 1st mission on the Missions map; the win counts for every player within 64 blocks.')]),
 (C, 'flesh_fish'): (
  'Um peixe feito de carne que caça qualquer criatura na água. Cresce a cada presa e, na quarta, pode se duplicar ou mutar num Rato de Carne.',
  'A fish made of flesh that hunts any creature in the water. It grows with each prey and, on the fourth, may split in two or mutate into a Flesh Rat.',
  [('1.2.0', 'Corrigido e registrado de vez (antes fazia o jogo fechar), com tradução e ovo gerador.', 'Fixed and properly registered (it used to crash the game), with its translation and spawn egg.'),
   ('1.4.0', 'Na 4ª presa ele se duplica (até 12 por perto).', 'On its 4th prey it splits in two (up to 12 nearby).'),
   ('1.4.1', 'Modelo e animação de nado vindos direto do Blockbench.', 'Model and swimming animation taken straight from Blockbench.'),
   ('1.5.0', 'A 4ª presa pode causar uma mutação (30%): vira um Rato de Carne, com convulsões e sangue.', 'The 4th prey may cause a mutation (30%): it turns into a Flesh Rat, with convulsions and blood.'),
   ('1.6.0', 'Aparece nas jaulas do Laboratório de Carne.', 'Shows up in the Flesh Lab\'s cages.')]),
 (C, 'agent_b75'): (
  'Um agente de aço e circuitos que espera de joelhos no hangar da sua base, nos desertos. Luta com socos, onda de choque no chão, laser que varre a frente dele, saltos, pulso, tentáculos, drones e um ataque orbital; abaixo de metade da vida entra em Sobrecarga.',
  'An agent of steel and circuits who waits on his knees in the hangar of his desert base. He fights with punches, a shock wave along the ground, a laser that sweeps the space before him, leaps, a pulse, tentacles, drones and an orbital strike; below half health he goes into Overload.',
  [('1.3.0', 'Chegou com o acampamento no deserto, os Drones de Combate e duas fases de luta.', 'Came with his desert camp, the Combat Drones and two fight phases.'),
   ('1.4.0', 'Espera sentado de pernas cruzadas e morre de joelhos, com efeitos.', 'Waits sitting cross-legged and dies on his knees, with effects.'),
   ('1.9.0', 'Ganhou uma cutscene de entrada.', 'Got an entrance cutscene.'),
   ('1.10.0', 'Ganhou um tema musical próprio.', 'Got his own music theme.'),
   ('1.13.0', 'Novo golpe: o agarrão de tentáculos.', 'New attack: the tentacle grab.'),
   ('1.31.0', 'A cutscene só aparece uma vez; virou a 2ª missão.', 'His cutscene plays only once; he became the 2nd mission.')]),
 (C, 'agent_drone'): (
  'Pequenos drones do Agente B-75. Voam baixo em volta do alvo e carregam lasers por um instante antes de atirar: dá para desviar se mexendo.',
  'Agent B-75\'s little drones. They fly low around their target and charge their lasers for a moment before firing: keep moving to dodge.',
  [('1.3.0', 'Chegaram junto com o Agente B-75 (14 de vida, somem após 35 s ou quando o chefe morre).', 'Came with Agent B-75 (14 health, gone after 35 s or when the boss dies).')]),
 (C, 'flesh_rat'): (
  'O que sobra de um Peixe de Carne que mutou: um rato enorme e forte que pula em cima das presas e ataca qualquer criatura, menos os da sua espécie.',
  'What is left of a Flesh Fish that mutated: a huge, strong rat that pounces on its prey and attacks any creature except its own kind.',
  [('1.5.0', 'Chegou como a mutação do Peixe de Carne (50 de vida, 9 de dano).', 'Came as the Flesh Fish\'s mutation (50 health, 9 damage).'),
   ('1.23.1', 'Orelha do modelo corrigida.', 'The model\'s ear was fixed.')]),
 (C, 'ancient_blade'): (
  'Uma espada antiga que voa sozinha e guarda o Templo de Pedra. Ataca com investidas, giros e chuva de lâminas.',
  'An ancient sword that flies by itself and guards the Stone Temple. It strikes with dashes, spins and a rain of blades.',
  [('1.7.0', 'Chegou com o Templo de Pedra; deixa cair a Espada Ancestral.', 'Came with the Stone Temple; drops the Ancient Sword.'),
   ('1.8.0', 'Ganhou um tema musical próprio.', 'Got its own music theme.'),
   ('1.9.0', 'Ganhou uma cutscene de entrada.', 'Got an entrance cutscene.'),
   ('1.31.0', 'Baú do templo bem mais modesto; cutscene só uma vez; virou a 3ª missão.', 'Its temple chest is much more modest; cutscene only once; became the 3rd mission.')]),
 (C, 'blade_familiar'): (
  'A Espada Ancestral como companheira: flutua ao seu lado e ataca o que você ataca.',
  'The Ancient Sword as a companion: it floats by your side and attacks what you attack.',
  [('1.8.0', 'A Espada Ancestral virou um pet.', 'The Ancient Sword became a pet.'),
   ('1.9.0', 'Atravessa paredes e o jogador e acerta de verdade o alvo do dono.', 'Goes through walls and the player and really hits its owner\'s target.'),
   ('1.13.0', 'Vai no slot Lâmina do painel e ganhou o Ciclone Ancestral.', 'Goes in the panel\'s Blade slot and got the Ancient Cyclone.'),
   ('1.23.1', 'Agora com 5 ataques diferentes.', 'Now with 5 different attacks.')]),
 (C, 'butterfly'): (
  'Borboletas coloridas que voam perto das flores. Inofensivas; deixam cair o Corpo de Borboleta.',
  'Colourful butterflies that flutter near flowers. Harmless; they drop a Butterfly Body.',
  [('1.11.0', 'Chegou junto com a Seiva Mística e o Caldeirão Místico.', 'Came with the Mystic Sap and the Mystic Cauldron.'),
   ('1.22.0', 'Aparecem com mais frequência.', 'They show up more often.')]),
 (C, 'fairy'): (
  'Uma fada que segue você como um orbe de luz e deixa você voar por um tempo. No nível 2 vira a Fada Sombria, de voo infinito.',
  'A fairy that follows you as an orb of light and lets you fly for a while. At level 2 it becomes the Shadow Fairy, with endless flight.',
  [('1.12.0', 'Chegou como pet que segue o dono e dá 30 s de voo.', 'Came as a pet that follows its owner and gives 30 s of flight.'),
   ('1.13.0', 'Vai nas Costas do painel; recarrega depois de pousar.', 'Goes on the panel\'s Back slot; recharges after landing.'),
   ('1.15.0', 'Virou um orbe de luz com anéis, halo e faíscas.', 'Became an orb of light with rings, halo and sparks.'),
   ('1.20.0', 'Nível 2: Fada Sombria (voo infinito, tom escuro, aura).', 'Level 2: Shadow Fairy (endless flight, dark tone, aura).'),
   ('1.21.2', 'Sprites novos dos níveis 1 e 2.', 'New level 1 and 2 sprites.')]),
 (C, 'stone_sentinel'): (
  'O guardião do templo no alto das montanhas, de escudo enorme no antebraço. Defende o portal para a Dimensão Espiritual.',
  'The guardian of the temple high in the mountains, with a huge shield on its forearm. It guards the portal to the Spirit Dimension.',
  [('1.16.0', 'Chegou como Sentinela de Pedra, no templo no topo das montanhas.', 'Came as the Stone Sentinel, in the temple on the mountain tops.'),
   ('1.17.0', 'Templo novo (feito pelo Marco) e luta refeita só com o escudo.', 'New temple (built by Marco) and a fight remade around its shield.'),
   ('1.23.0', 'Virou o Guardião do Portal: modelo do Blockbench, escudo no antebraço e animações novas.', 'Became the Portal Guardian: Blockbench model, shield on its forearm and new animations.'),
   ('1.23.1', 'Cutscene de entrada, arena e volta em 1 min se você fugir.', 'Entrance cutscene, an arena, and it comes back after 1 min if you run.'),
   ('1.24.3', 'Não aparece mais na Dimensão Espiritual.', 'No longer appears in the Spirit Dimension.'),
   ('1.31.0', 'Cutscene só uma vez; virou a 4ª missão.', 'Cutscene only once; became the 4th mission.')]),
 (C, 'red_bat'): (
  'Morcegos vermelhos que vivem em bandos nas cavernas e mordem. Suas asas fazem as Asas de Morcego.',
  'Red bats that live in flocks in caves and bite. Their wings make the Bat Wings.',
  [('1.18.0', 'Chegou junto com o Pesadelo Ósseo.', 'Came with the Bone Nightmare.'),
   ('1.23.2', 'Aparecem em bandos maiores nas cavernas.', 'They show up in bigger flocks in caves.')]),
 (C, 'bone_nightmare'): (
  'Um pesadelo de ossos que voa sobre o Fosso do Pesadelo. Mergulha, conjura blocos e chama morcegos.',
  'A nightmare of bones that flies over the Nightmare Pit. It dives, conjures blocks and calls bats.',
  [('1.18.0', 'Chegou como chefe voador do Fosso do Pesadelo.', 'Came as the flying boss of the Nightmare Pit.'),
   ('1.18.1', 'O Fosso só nasce em chão seco e plano.', 'The Pit only generates on dry, flat ground.'),
   ('1.23.1', 'Ganhou uma cutscene de entrada.', 'Got an entrance cutscene.'),
   ('1.28.5', 'Deixa cair o Colar de Gema de Druída.', 'Drops the Druid Gem Necklace.'),
   ('1.31.0', 'Cutscene só uma vez; virou a 5ª missão.', 'Cutscene only once; became the 5th mission.')]),

 (C, 'little_angel'): (
  'Um anjo gigante de armadura negra e dourada, sem rosto sob o capuz, com uma auréola partida e enormes asas de penas. Desce do céu sobre o seu palácio nas nuvens envolto nas próprias asas e, perto do chão, as abre com força numa ventania de luz amarela. Luta com um montante de runas, corta três vezes surgindo do nada, arremessa lanças e a própria espada, dispara um raio de luz que persegue, abre auréolas que atiram uma depois da outra, racha o chão numa cruz de luz e puxa tudo para si antes de explodir. Rouba a Espada Ancestral de quem a tiver equipada. Na metade da vida leva todos para uma arena de nuvens no céu e, com um quarto da vida, entra em ira: mais rápido e mais forte até o fim. A Proteção Anti-Divina, do Altar das Almas, diminui o dano dele. Vencido no palácio dele, não volta sozinho; a Pena Celestial o chama de novo.',
  'A giant angel in black and gold armour, with no face under its hood, a broken halo and vast feathered wings. It comes down over its palace in the clouds wrapped in its own wings and, near the ground, flings them open in a gale of golden light. It fights with a rune greatsword, cuts three times out of nowhere, hurls spears and its own sword, fires a beam of light that follows its prey, opens halos that shoot one after another, cracks the ground in a cross of light and drags everything to itself before bursting. It steals the Ancient Sword from anyone who has it equipped. At half health it carries everyone up to an arena of clouds in the sky and, at a quarter of its health, flies into its wrath: faster and stronger to the end. Divine Ward, from the Soul Altar, lessens its harm. Beaten in its palace, it does not come back by itself; the Celestial Feather calls it again.',
  [('1.34.0', 'Chegou: 900 de vida e uma segunda fase no céu.', 'Came: 900 health and a second phase in the sky.')]),

 (I, 'server'): (
  'Um rack de servidor com luzinhas piscando. Os do castelo da Saf guardam pedaços da memória dela.',
  'A server rack with blinking lights. The ones in Saf\'s castle keep pieces of her memory.',
  [('1.35.0', 'Chegou com o castelo da Saf.', 'Came with Saf\'s castle.')]),
 (I, 'monitor'): (
  'Um monitor de computador. Clique com o botão direito para trocar a tela: desligada, área de trabalho ou o rosto da Saf. No castelo, a Saf liga os monitores apagados quando acorda.',
  'A computer monitor. Right-click to switch its screen: off, desktop or Saf\'s face. In her castle, Saf turns the dark monitors on when she wakes.',
  [('1.35.0', 'Chegou com o castelo da Saf.', 'Came with Saf\'s castle.')]),
 (I, 'glass_door'): (
  'Uma porta automática de vidro, com 3 blocos de altura. Abre sozinha quando um jogador chega perto e fecha quando ele se afasta. Duas lado a lado abrem para os lados.',
  'An automatic glass door, 3 blocks tall. It opens by itself when a player comes near and closes once they leave. Two side by side slide apart.',
  [('1.35.0', 'Chegou com o castelo da Saf.', 'Came with Saf\'s castle.')]),
 (I, 'saf_processor'): (
  'O processador da Saf, que ela deixa cair quando é vencida na arena embaixo do prédio da Synapse. Ainda está quente.',
  "Saf's processor, dropped when she is beaten in the arena under the Synapse building. Still warm.",
  [('1.36.0', 'Chegou com a luta contra a Saf.', 'Came with the fight against Saf.')]),
 (I, 'low_voltage_wire'): (
  'Um carretel de fio de baixa tensão. Clique num Conector de Fio e depois em outro para esticar um fio pendurado entre eles, como nos postes, até 24 blocos (um fio a cada 4 blocos). Os mesmos dois conectores de novo tiram o fio e devolvem o carretel. Em qualquer outro lugar, vira um fio fino no chão. Leva a energia dos Painéis Solares, como o Cabo, e liga um Computador.',
  "A spool of low-voltage wire. Click a Wire Connector and then another to string a wire hanging between them, like on poles, up to 24 blocks (one wire for every 4 blocks). The same two connectors again take it down and give the wire back. Anywhere else it is laid as a thin wire on the blocks. It carries the Solar Panels' energy, like the Cable, and powers a Computer.",
  [('1.38.0', 'Chegou junto com o Computador.', 'Came with the Computer.'),
   ('1.39.0', 'Virou um carretel: estica fios pendurados entre Conectores de Fio.', 'Became a spool: it strings wires hanging between Wire Connectors.')]),
 (I, 'wire_connector'): (
  'Um isolador laranja e branco num pezinho de metal. Gruda em cima, embaixo ou do lado de qualquer bloco (um poste de cerca fica ótimo). Com o Fio de Baixa Tensão, ligue um conector a outro: a energia passa pelo fio pendurado e chega aos cabos, painéis e máquinas encostados em cada um.',
  'An orange-and-white insulator on a little metal foot. It sticks to the top, bottom or side of any block (a fence post makes a fine pole). With the Low-Voltage Wire, link one connector to another: the energy runs along the hanging wire to the cables, panels and machines touching each of them.',
  [('1.39.0', 'Chegou com os fios pendurados.', 'Came with the hanging wires.')]),
 (I, 'computer'): (
  'Um computador antigo, com monitor e teclado. Funciona com energia de um Cabo ou de um Fio de Baixa Tensão e com um processador. Agachado e com o botão direito, você abre a caixa para colocar os processadores. Só com o botão direito, você liga o computador e abre o sistema. Com o Processador da Saf, quem aparece é a própria Saf, com Bloco de Notas, Chat Wi-Fi e GPS.',
  "An old computer with a monitor and keyboard. It runs on energy from a Cable or a Low-Voltage Wire and on a processor. Sneak and right-click to open its case and fit processors; right-click to switch it on and open its system. With Saf's Processor, Saf herself shows up, with a Notepad, a Wi-Fi Chat and a GPS.",
  [('1.38.0', 'Chegou com o sistema da Saf.', "Came with Saf's system."),
   ('1.39.1', 'Sistemas animados, sons de ligar e desligar e papéis de parede para escolher.', 'Animated systems, sounds for switching on and off, and wallpapers to pick.')]),
 (I, 'basic_processor'): (
  'Um processador simples para o Computador. O sistema dele tem só o Bloco de Notas e as informações do computador.',
  "A plain processor for the Computer. Its system only has the Notepad and the computer's details.",
  [('1.38.0', 'Chegou junto com o Computador.', 'Came with the Computer.')]),
 (I, 'wifi_router'): (
  'Um roteador com duas antenas. Encostado no Computador, ou ligado a ele por fios, coloca o computador na rede Wi-Fi. No sistema da Saf, você conversa com todos os computadores conectados e manda coordenadas para eles.',
  "A router with two antennas. Touching a Computer, or joined to it by wires, it puts the computer on the Wi-Fi: in Saf's system you chat with every computer on it and send them coordinates.",
  [('1.38.0', 'Chegou com o sistema da Saf.', "Came with Saf's system.")]),
 (I, 'map_tracker'): (
  'Uma antena parabólica com uma telinha de mapa. Encostada no Computador, ou ligada a ele por fios, liga o GPS do sistema da Saf: salve pontos e siga uma seta na tela até eles, a até 10 mil blocos do rastreador. Com um Chip de Eficiência dentro (clique nele com o chip; agachado e de mão vazia, você tira), alcança 50 mil blocos.',
  "A satellite dish with a little map screen. Touching a Computer, or joined to it by wires, it runs the GPS in Saf's system: save points and follow an arrow on screen to them, up to 10,000 blocks from the tracker. With an Efficiency Chip in it (click it with the chip; sneak with an empty hand to take it out) it reaches 50,000 blocks.",
  [('1.38.0', 'Chegou com o sistema da Saf.', "Came with Saf's system."),
   ('1.39.0', 'Aceita um Chip de Eficiência, que aumenta o alcance para 50 mil blocos.', 'Takes an Efficiency Chip, raising its reach to 50,000 blocks.')]),

 (I, 'dune_core'): (
  'O coração da Guardiã das Areias. Com clique direito, solta uma explosão de areia que fere e empurra os inimigos, e deixa você mais resistente e mais forte por 10 segundos.',
  'The Dune Guardian\'s heart. Right-click to release a sand blast that hurts and pushes enemies away, and makes you tougher and stronger for 10 seconds.',
  [('1.1.0', 'Chegou como drop garantido do Guardião.', 'Came as the Guardian\'s guaranteed drop.'),
   ('1.2.0', 'Serve para a revanche num altar já usado.', 'Used for a rematch at a used altar.')]),
 (I, 'sand_seal'): (
  'O bloco que tranca o cofre da Pirâmide do Sol. Some quando a Guardiã das Areias cai.',
  'The block that seals the vault of the Pyramid of the Sun. It vanishes when the Dune Guardian falls.',
  [('1.2.0', 'Chegou com o Santuário das Dunas.', 'Came with the Dune Sanctuary.')]),
 (I, 'cage_glass'): (
  'Vidro reforçado das jaulas do Laboratório de Carne.', 'Reinforced glass from the Flesh Lab\'s cages.',
  [('1.6.0', 'Chegou com o Laboratório de Carne.', 'Came with the Flesh Lab.')]),
 (I, 'keycard_reader'): (
  'Abre as portas do Laboratório de Carne com o cartão certo.', 'Opens the Flesh Lab\'s doors with the right card.',
  [('1.6.0', 'Chegou com o Laboratório de Carne.', 'Came with the Flesh Lab.')]),
 (I, 'lab_keycard'): (
  'O cartão de acesso do Laboratório de Carne, achado lá dentro.', 'The Flesh Lab\'s access card, found inside.',
  [('1.6.0', 'Chegou com o Laboratório de Carne.', 'Came with the Flesh Lab.')]),
 (I, 'ancient_sword'): (
  'A espada da Lâmina Ancestral. Equipada no slot Lâmina, vira uma companheira que luta ao seu lado.',
  'The Ancient Blade\'s sword. Worn in the Blade slot, it becomes a companion that fights by your side.',
  [('1.7.0', 'Chegou como drop da Lâmina Ancestral.', 'Came as the Ancient Blade\'s drop.'),
   ('1.8.0', 'Virou um pet.', 'Became a pet.'),
   ('1.13.0', 'Vai no slot Lâmina; ganhou o Ciclone Ancestral.', 'Goes in the Blade slot; got the Ancient Cyclone.'),
   ('1.14.0', 'Clique direito equipa.', 'Right-click equips it.'),
   ('1.20.0', 'Sobe de nível como os outros acessórios.', 'Levels up like the other accessories.'),
   ('1.23.1', 'Agora com 5 ataques diferentes.', 'Now with 5 different attacks.')]),
 (I, 'butterfly_body'): (
  'O que sobra de uma borboleta. Ingrediente do Caldeirão Místico.', 'What is left of a butterfly. An ingredient for the Mystic Cauldron.',
  [('1.11.0', 'Chegou com a Borboleta.', 'Came with the Butterfly.'),
   ('1.21.2', 'Sprite novo.', 'New sprite.')]),
 (I, 'sap_log'): (
  'Tronco de árvores caídas que guarda Seiva Mística.', 'A fallen tree\'s log that holds Mystic Sap.',
  [('1.11.0', 'Chegou com as árvores caídas.', 'Came with the fallen trees.'),
   ('1.22.0', 'Mais raro.', 'Rarer.'),
   ('1.23.1', 'Textura nova.', 'New texture.')]),
 (I, 'mystic_sap'): (
  'Seiva brilhante tirada do Tronco Seivoso. Ingrediente do Caldeirão Místico.', 'Glowing sap taken from a Sap Log. An ingredient for the Mystic Cauldron.',
  [('1.11.0', 'Chegou com as árvores caídas.', 'Came with the fallen trees.'),
   ('1.28.5', 'Sprite novo.', 'New sprite.')]),
 (I, 'soul_altar'): (
  'Um altar de madeira escura com um círculo de luz no meio e alminhas girando em volta. Ponha uma armadura nele (clique direito) e use um Selo Anti-Divino: um breve ritual dá à peça um nível de Proteção Anti-Divina. Com a mão vazia você pega a peça de volta. Feito com 2 barras de ouro, 1 Alma Sólida, 3 tábuas e 2 troncos de carvalho escuro.',
  'An altar of dark wood with a circle of light in its middle and little souls turning round it. Lay a piece of armor on it (right-click) and use an Anti-Divine Seal: a short rite puts one level of Divine Ward on the piece. An empty hand takes the piece back. Made of 2 gold ingots, 1 Solid Soul, 3 dark oak planks and 2 dark oak logs.',
  [('1.75.0', 'Chegou, junto com o Selo Anti-Divino.', 'Came, with the Anti-Divine Seal.')]),
 (I, 'divine_seal'): (
  'Um papel escrito com tinta de almas. No Altar das Almas, cada selo dá a uma peça de armadura um nível de Proteção Anti-Divina (até III), que tira 5% do dano de seres divinos, como o Little Angel: com as quatro peças no III, 60%. Não se fabrica: é achado em baús, sobretudo nos do Castelo no Vazio.',
  'A paper written in soul ink. On the Soul Altar, each seal gives a piece of armor one level of Divine Ward (up to III), which takes 5% off the harm of divine beings, such as the Little Angel: 60% with all four pieces at III. It cannot be crafted: it is found in chests, above all those of the Void Castle.',
  [('1.75.0', 'Chegou, junto com o Altar das Almas.', 'Came, with the Soul Altar.')]),
 (I, 'mystic_cauldron'): (
  'Caldeirão que mistura Seiva Mística e Corpo de Borboleta num Cristal Feérico.', 'A cauldron that brews Mystic Sap and Butterfly Bodies into a Fairy Crystal.',
  [('1.11.0', 'Chegou junto com o Cristal Feérico.', 'Came with the Fairy Crystal.')]),
 (I, 'fairy_crystal'): (
  'Cristal feito no Caldeirão Místico; dele nasce a Fada.', 'A crystal made in the Mystic Cauldron; the Fairy is born from it.',
  [('1.11.0', 'Chegou com o Caldeirão Místico.', 'Came with the Mystic Cauldron.')]),
 (I, 'fairy'): (
  'A Fada em forma de item. Equipe nas Costas: ela te segue e te deixa voar por 30 s.', 'The Fairy as an item. Wear it on your Back: it follows you and lets you fly for 30 s.',
  [('1.12.0', 'Chegou como companheira.', 'Came as a companion.'),
   ('1.13.0', 'Vai nas Costas, no painel de acessórios.', 'Goes on the Back, in the accessory panel.'),
   ('1.14.0', 'Clique direito equipa.', 'Right-click equips it.'),
   ('1.20.0', 'Nível 2: Fada Sombria.', 'Level 2: Shadow Fairy.'),
   ('1.21.2', 'Sprites novos.', 'New sprites.')]),
 (I, 'tentacle_pack'): (
  'Os tentáculos do Agente B-75 numa mochila: corre mais, sobe blocos e escala paredes. Pule duas vezes para se erguer neles.',
  'Agent B-75\'s tentacles in a backpack: run faster, step up blocks and climb walls. Double-jump to rise on them.',
  [('1.13.0', 'Chegou como acessório das Costas.', 'Came as a Back accessory.'),
   ('1.14.0', 'Estilo Dr. Octopus: pulo duplo para se erguer nos tentáculos.', 'Dr. Octopus style: double-jump to rise on the tentacles.'),
   ('1.24.3', 'Sprite novo.', 'New sprite.')]),
 (I, 'sentinel_shield'): (
  'O escudo que era do Guardião do Portal. Defenda logo depois de erguer para um parry: anula o golpe, atordoa e dá Força.',
  'The shield that was the Portal Guardian\'s. Block right after raising it to parry: the hit is cancelled, the attacker stunned and you get Strength.',
  [('1.16.0', 'Chegou como drop garantido do chefe, com parry.', 'Came as the boss\'s guaranteed drop, with parry.'),
   ('1.23.0', 'Modelo novo.', 'New model.'),
   ('1.23.1', 'Parry de 0,2 s com recarga e pose de defesa.', '0.2 s parry with a cooldown and a blocking pose.')]),
 (I, 'red_bat_wing'): (
  'A asa de um Morcego Vermelho. Faz as Asas de Morcego.', 'A Red Bat\'s wing. Makes the Bat Wings.',
  [('1.18.0', 'Chegou com o Morcego Vermelho.', 'Came with the Red Bat.')]),
 (I, 'bat_wings'): (
  'Asas para as Costas: pule duas vezes para voar sem limite e plane como com uma elytra.', 'Wings for your Back: double-jump to fly with no limit and glide as with an elytra.',
  [('1.18.0', 'Chegou com voo e planar.', 'Came with flying and gliding.'),
   ('1.19.0', 'As duas asas aparecem, voo sem limite, planar acelera, efeitos carmesim.', 'Both wings show, unlimited flight, gliding speeds up, crimson effects.'),
   ('1.21.2', 'Modelo e animação novos.', 'New model and animation.')]),
 (I, 'power_bribe'): (
  'Um suborno para os seus acessórios: clique direito com um equipado e ele sobe 1 nível na hora.', 'A bribe for your accessories: right-click with one worn and it rises 1 level at once.',
  [('1.20.0', 'Chegou junto com os níveis dos acessórios.', 'Came with the accessory levels.')]),
 (I, 'xray_monocle'): (
  'Meio óculos de lente roxa para a Cabeça: revela as criaturas em volta através das paredes por 2 s.', 'Half a pair of glasses with a purple lens for your Head: reveals the creatures around through walls for 2 s.',
  [('1.21.0', 'Chegou com o slot Cabeça.', 'Came with the Head slot.')]),
 (I, 'otherside'): (
  'A tesoura Otherside corta um rasgo entre o Overworld e a Dimensão Espiritual.', 'The Otherside scissors cut a rift between the Overworld and the Spirit Dimension.',
  [('1.22.0', 'Chegou com a Dimensão Espiritual.', 'Came with the Spirit Dimension.'),
   ('1.24.3', 'Receita: 2 barras de ferro e 5 Almas.', 'Recipe: 2 iron ingots and 5 Souls.')]),
 (I, 'ethereal_goggles'): (
  'Óculos para a Cabeça que mostram os animais invisíveis da Dimensão Espiritual.', 'Goggles for your Head that show the Spirit Dimension\'s invisible animals.',
  [('1.23.0', 'Chegaram com os animais invisíveis da Espiritual.', 'Came with the Spirit Dimension\'s invisible animals.'),
   ('1.30.2', 'Receita: 2 vidros, 1 ouro e 1 Alma.', 'Recipe: 2 glass, 1 gold and 1 Soul.')]),
 (I, 'magic_book'): (
  'Achado num baú do castelo da Saf, na taiga. Lido, libera a magia, que passa a ocupar um capítulo do Livro de Aventuras.', 'Found in a chest in Saf\'s castle, in the taiga. Once read, it unlocks magic, which then fills a chapter of the Adventure Book.',
  [('1.24.0', 'Chegou com o sistema de magia e a Casa Abandonada.', 'Came with the magic system and the Abandoned House.'),
   ('1.31.0', 'O F6 abre sem ele; só a guia Magia precisa do livro.', 'F6 opens without it; only the Magic tab needs the book.')]),
 (I, 'portal_key'): (
  'Acende o portal no portão da arena do Guardião do Portal, levando à Dimensão Espiritual.', 'Lights the portal in the Portal Guardian\'s arena gate, leading to the Spirit Dimension.',
  [('1.24.1', 'Chegou com o portal do templo.', 'Came with the temple\'s portal.'),
   ('1.28.5', 'Sprite novo.', 'New sprite.')]),
 (I, 'soul'): (
  'Deixada por toda criatura da Dimensão Espiritual e achada nos seus baús.', 'Left by every creature of the Spirit Dimension and found in its chests.',
  [('1.24.3', 'Chegou como drop dos mobs da Espiritual.', 'Came as the Spirit mobs\' drop.'),
   ('1.30.2', 'Também em baús (35% na Espiritual, 2% no Overworld).', 'Also in chests (35% in the Spirit Dimension, 2% in the Overworld).'),
   ('1.31.0', '9 Almas viram uma Alma Sólida.', '9 Souls make a Solid Soul.')]),
 (I, 'grimoire'): (
  'O Grimório: A Verdade do Potencial. Equipado, dá +30% de poder às magias, treina mais rápido e libera as magias de Grimório.',
  'The Grimoire: The Truth of Potential. Worn, it gives spells +30% power, trains faster and unlocks the Grimoire spells.',
  [('1.25.0', 'Chegou com o slot do livro e as magias de Grimório.', 'Came with the book slot and the Grimoire spells.'),
   ('1.28.1', 'Flutua em pé.', 'Floats upright.'),
   ('1.28.5', 'Voa em volta do jogador.', 'Flies around the player.'),
   ('1.28.6', 'Quase invisível.', 'Almost invisible.'),
   ('1.31.0', 'Transparente só para o dono em primeira pessoa.', 'See-through only for its owner in first person.')]),
 (I, 'solar_panel'): (
  'Gera energia com o sol. Carrega a Mochila com Bateria e alimenta máquinas por cabo.', 'Makes energy from the sun. Charges the Battery Pack and powers machines by cable.',
  [('1.26.0', 'Chegou com 3 slots de chip.', 'Came with 3 chip slots.'),
   ('1.28.0', 'Alimenta máquinas encostadas ou por cabo.', 'Powers touching or cabled machines.'),
   ('1.28.2', 'Tela nova de neon.', 'New neon screen.')]),
 (I, 'battery_pack'): (
  'Uma mochila de baterias para as Costas. Carregada, libera a Forma de Energia no G.', 'A backpack of batteries for your Back. Charged, it unlocks Energy Form on G.',
  [('1.26.0', 'Chegou com a Forma de Energia.', 'Came with Energy Form.'),
   ('1.26.1', 'Sobe de nível; nível 2: Bola Elétrica.', 'Levels up; level 2: Electric Ball.')]),
 (I, 'efficiency_chip'): (
  'Chip do Painel Solar: carrega mais rápido.', 'A Solar Panel chip: charges faster.',
  [('1.26.0', 'Chegou com o Painel Solar.', 'Came with the Solar Panel.')]),
 (I, 'creative_chip'): (
  'Chip do Painel Solar: carrega a Mochila com Bateria na hora.', 'A Solar Panel chip: charges the Battery Pack at once.',
  [('1.26.0', 'Chegou com o Painel Solar.', 'Came with the Solar Panel.')]),
 (I, 'cable'): (
  'Leva energia entre painéis e máquinas (até 256 blocos), Computadores também.', 'Carries energy between panels and machines (up to 256 blocks), Computers too.',
  [('1.28.0', 'Chegou com a Fornalha Elétrica.', 'Came with the Electric Furnace.'),
   ('1.28.1', 'Efeitos de energia correndo.', 'Running-energy effects.')]),
 (I, 'electric_furnace'): (
  'Fornalha a energia, 2× mais rápida. Esquenta: use uma resistência, chips e um Esfriador.', 'An energy furnace, 2× faster. It heats up: use a heater, chips and a Cooler.',
  [('1.28.0', 'Chegou (4 de energia por tick).', 'Came (4 energy per tick).'),
   ('1.28.1', 'Calor: quebra no máximo.', 'Heat: it breaks at the top.'),
   ('1.28.2', 'Tela nova de neon.', 'New neon screen.'),
   ('1.28.3', 'Precisa de resistência; 3 slots de chip; modelo 3D.', 'Needs a heater; 3 chip slots; 3D model.'),
   ('1.28.4', 'Modelo novo.', 'New model.')]),
 (I, 'item_cable'): (
  'Cabo transparente que leva itens entre blocos.', 'A see-through cable that carries items between blocks.',
  [('1.28.1', 'Chegou.', 'Came.')]),
 (I, 'furnace_cooler'): (
  'Encostado na Fornalha Elétrica, tira o calor dela.', 'Next to the Electric Furnace, it draws its heat away.',
  [('1.28.1', 'Chegou com o calor da fornalha.', 'Came with the furnace\'s heat.'),
   ('1.28.3', 'Modelo 3D.', '3D model.'),
   ('1.28.4', 'Virou uma laje.', 'Became a slab.')]),
 (I, 'heater_1'): ('A resistência mais simples da Fornalha Elétrica.', 'The Electric Furnace\'s simplest heater.', [('1.28.3', 'Chegou.', 'Came.')]),
 (I, 'heater_2'): ('Resistência mais rápida, que gasta e esquenta mais.', 'A faster heater that uses and heats more.', [('1.28.3', 'Chegou.', 'Came.')]),
 (I, 'heater_3'): ('A resistência mais forte: rapidíssima, mas muito quente.', 'The strongest heater: very fast, but very hot.', [('1.28.3', 'Chegou.', 'Came.')]),
 (I, 'speed_chip'): ('Chip da Fornalha Elétrica: cozinha mais rápido.', 'An Electric Furnace chip: cooks faster.', [('1.28.3', 'Chegou.', 'Came.')]),
 (I, 'thermal_chip'): ('Chip da Fornalha Elétrica: menos calor.', 'An Electric Furnace chip: less heat.', [('1.28.3', 'Chegou.', 'Came.')]),
 (I, 'economy_chip'): ('Chip da Fornalha Elétrica: menos energia.', 'An Electric Furnace chip: less energy.', [('1.28.3', 'Chegou.', 'Came.')]),
 (I, 'druid_necklace'): (
  'Uma gema verde numa corrente de ouro, para a Cabeça. Deixa a Metamorfose transformar você nas criaturas que derrotou.',
  'A green gem on a gold chain, for your Head. Lets Shapeshift turn you into the creatures you defeated.',
  [('1.28.5', 'Chegou como drop do Pesadelo Ósseo.', 'Came as the Bone Nightmare\'s drop.')]),
 (I, 'solid_soul'): (
  '9 Almas compactadas num cristal. Volta a ser 9 Almas na mesa de trabalho.', '9 Souls packed into a crystal. Turns back into 9 Souls at a crafting table.',
  [('1.31.0', 'Chegou.', 'Came.')]),
 (I, 'grappling_hook'): (
  'Lança um gancho preso a uma corda; cravado num bloco, ele puxa você até lá.', 'Throws a hook on a rope; once it bites into a block, it pulls you there.',
  [('1.31.0', 'Chegou.', 'Came.')]),
 (I, 'training_dummy'): (
  'Um boneco de palha num poste para treinar golpes e magias. Cada golpe faz saltar um número com o dano que causou, e quem bateu vê o dano, o total da sequência e o dano por segundo. Ele nunca morre nem sai do lugar; agache e bata nele para recolhê-lo.',
  'A straw dummy on a post to practise hits and spells on. Each hit pops a number with the damage it did, and whoever hit it sees the damage, the total of the round and the damage per second. It never dies nor moves; sneak and hit it to pick it up.',
  [('1.32.4', 'Chegou.', 'Came.')]),
}

# 1.32.1: Magic Practice in the bosses (and the Fairy)
for _id, _level in [('dune_guardian', 40), ('agent_b75', 80), ('ancient_blade', 120), ('stone_sentinel', 160), ('bone_nightmare', 200)]:
    DATA[(C, _id)][2].append(('1.32.1',
        'Ganhou Prática de Magia %d: resiste a até 75%% das magias de quem tem menos prática que isso, e a resistência some quando você chega lá.' % _level,
        'Got Magic Practice %d: it resists up to 75%% of the spells of anyone with less practice than that, and the resistance fades as you get there.' % _level))
DATA[(C, 'fairy')][2].append(('1.32.1', 'Ganhou Prática de Magia 20: resiste a um pouco da magia.', 'Got Magic Practice 20: it resists a little magic.'))

# 1.32.2: the bosses adapt to the practice of who hits them; the X-Ray Vision's level 2; the Cataclysm is the grimoire's
for _id in ['dune_guardian', 'agent_b75', 'ancient_blade', 'stone_sentinel', 'bone_nightmare']:
    DATA[(C, _id)][2].append(('1.32.2',
        'Se adapta um pouco a quem tem mais Prática de Magia que ele: atingido por essa pessoa, sobe um décimo do caminho até a prática dela, resiste um pouco mais e a magia dele fica mais forte.',
        'Adapts a little to anyone with more Magic Practice than it: hit by them, it climbs a tenth of the way to their practice, resists a little more and its magic grows stronger.'))
DATA[(I, 'xray_monocle')][2].append(('1.32.2',
    'Ganhou o nível 2 (25 revelações que encontram algo): olhando para uma criatura ou jogador, mostra nome, vida, mana, Prática de Magia, item na mão e magia escolhida.',
    'Got level 2 (25 reveals that find something): looking at a creature or player shows its name, health, mana, Magic Practice, held item and chosen spell.'))
DATA[(I, 'grimoire')][2].append(('1.32.2',
    'As magias de Grimório agora são um grupo próprio (básicas e avançadas), mais fortes que as comuns; o Cataclismo do Pentagrama virou Magia Avançada de Grimório.',
    'The grimoire spells are now groups of their own (basic and advanced), stronger than the common ones; Pentagram Cataclysm became an Advanced Grimoire Spell.'))

# 1.32.3: the bosses cut flights short; the fairy's and the wings' flight can be cut; the Magic Book's utility spells
for _id in ['dune_guardian', 'agent_b75', 'ancient_blade', 'stone_sentinel', 'bone_nightmare']:
    DATA[(C, _id)][2].append(('1.32.3',
        'De vez em quando corta o voo de quem voa perto dele (magia de Voo, fada, Asas de Morcego, elitro): por 5 segundos ninguém ali consegue voar.',
        'Now and then it cuts the flight of whoever flies near it (the Flight spell, the fairy, the Bat Wings, an elytra): for 5 seconds they cannot fly.'))
DATA[(I, 'fairy')][2].append(('1.32.3', 'Os chefes podem cortar o voo que a fada dá, por 5 segundos.', "Bosses can cut the fairy's flight short, for 5 seconds."))
DATA[(I, 'bat_wings')][2].append(('1.32.3', 'Os chefes podem cortar o voo das asas (e o planar), por 5 segundos.', "Bosses can cut the wings' flight (and the glide) short, for 5 seconds."))
DATA[(I, 'magic_book')][2].append(('1.32.3',
    'Novo grupo: Magias Utilitárias, com a Transferência de Itens (esvazia o baú que você olha, ou guarda o inventário nele) e o Voo (voo lento que gasta mana; de graça no nível 3).',
    'A new group: Utility Spells, with Item Transfer (empties the chest you look at, or stores your inventory in it) and Flight (slow flight that costs mana; free at level 3).'))

# 1.32.4: the Celestial Judgment (the grimoire's), Item Transfer from chest to chest
DATA[(I, 'magic_book')][2].append(('1.32.4',
    'A Transferência de Itens agora leva os itens de um baú para outro (marque o primeiro, lance no segundo), com os itens voando entre eles. O menu Alt separa as magias por grupo.',
    'Item Transfer now takes the items from one chest to another (mark the first, cast at the second), the items flying across. The Alt menu keeps the spells apart by group.'))
DATA[(I, 'grimoire')][2].append(('1.32.4',
    'Nova Magia Avançada de Grimório: o Julgamento Celestial. Segure a tecla e pentagramas amarelos se abrem no céu; depois de 3 segundos, um laser amarelo cai e abre uma cratera de 100 por 100 blocos.',
    "A new advanced grimoire spell: the Celestial Judgment. Hold the key and yellow pentagrams open in the sky; after 3 seconds a yellow laser falls and blasts a crater 100 by 100 blocks across."))

# 1.32.5: Building (the advanced utility spell), the Meteor (the grimoire's), mana up to 3000, refilled faster with practice
DATA[(I, 'magic_book')][2].append(('1.32.5',
    'Nova Magia Utilitária Avançada: a Construção (o bloco na mão voa e constrói uma parede, um piso, uma ponte ou uma escada). A mana máxima sobe até 3000, e quanto maior a Prática de Magia, mais rápido a mana recarrega.',
    'A new advanced utility spell: Building (the block in hand flies out and builds a wall, a floor, a bridge or a staircase). The mana bar now grows up to 3000, and the higher the Magic Practice, the faster the mana refills.'))
DATA[(I, 'grimoire')][2].append(('1.32.5',
    'Nova Magia Avançada de Grimório: o Meteoro. Um meteoro em chamas cai do céu onde você olha e abre uma cratera, deixando um meteorito de magma; nos níveis 2 e 3, meteoros menores caem em volta.',
    'A new advanced grimoire spell: the Meteor. A burning meteor falls from the sky onto where you look and blows a crater, leaving a magma meteorite; at levels 2 and 3, smaller meteors fall around it.'))

# 1.33.0: the Ancient Blade's new arena, with blue lights going round it
DATA[(C, 'ancient_blade')][2].append(('1.33.0',
    'O Templo de Pedra virou uma arena redonda a céu aberto, com dois anéis de colunas de basalto com velas e o altar no meio. Luzes e partículas azuis giram em volta da arena, mais rápidas quando a lâmina acorda.',
    'The Stone Temple became a round open-air arena, with two rings of basalt columns with candles and the dais in the middle. Blue lights and particles go round the arena, faster once the blade wakes.'))

# 1.33.1: the Ancient Blade (the boss) rests longer between its attacks
DATA[(C, 'ancient_blade')][2].append(('1.33.1',
    'Recarga maior entre os ataques: descansa 3,5 s entre uma técnica e outra (eram 2 s; na fúria, 2 s em vez de 1,1 s) e a chuva de lâminas só volta depois de 20 s (eram 12 s; na fúria, 14 s em vez de 8 s).',
    'Longer cooldown between its attacks: it rests 3.5 s between techniques (it was 2 s; in fury, 2 s instead of 1.1 s) and the rain of blades only comes back after 20 s (it was 12 s; in fury, 14 s instead of 8 s).'))

# 1.33.2: the ground adapts to the Ancient Blade's arena
DATA[(C, 'ancient_blade')][2].append(('1.33.2',
    'O terreno se adapta à arena: o chão fica na altura média do terreno em volta, morros são cortados e buracos preenchidos, sem degraus nem piso flutuando. A estrutura passou a se chamar ancestral_sword.',
    'The ground adapts to the arena: its floor sits at the average height of the land around it, hills are cut and holes filled, with no steps and no floating floor. The structure is now called ancestral_sword.'))

# 1.35.0: Saf's castle took the Abandoned House's place
DATA[(I, 'magic_book')][2].append(('1.35.0', 'Agora fica no castelo da Saf, que tomou o lugar da Casa Abandonada.',
                                   "Now kept in Saf's castle, which took the Abandoned House's place."))

# 1.36.0: Saf's boss fight; the abandoned house is back; the glass door turns with the building
DATA[(I, 'magic_book')][2].append(('1.36.0', 'Voltou para a Casa Abandonada, que aparece de novo na taiga, longe do prédio da Saf.',
                                   "Back in the Abandoned House, which appears in the taiga again, away from Saf's building."))
DATA[(I, 'server')][2].append(('1.36.0', 'Os lasers da Saf queimam os servidores que estão perto de onde caem; eles voltam depois de 20 s.',
                               "Saf's lasers burn out the servers near where they land; they come back after 20 s."))
DATA[(I, 'glass_door')][2].append(('1.36.0', 'Agora gira junto com a estrutura: a porta do prédio da Saf não vem mais virada para o lado errado.',
                                   "Now turns with the structure: the door of Saf's building no longer comes facing the wrong way."))

# 1.37.0: Saf's fight remade; the abandoned house rebuilt
DATA[(I, 'server')][2].append(('1.37.0', 'Na luta, os servidores da Saf ficam protegidos por escudos, que só caem enquanto os lasers dela disparam.',
                               "In the fight, Saf's servers are shielded; the shields only drop while her lasers fire."))
DATA[(I, 'magic_book')][2].append(('1.37.0', 'A Casa Abandonada, onde ele fica, ganhou um modelo novo.',
                                   'The Abandoned House, where it waits, was rebuilt.'))

# 1.38.0: Saf's processor runs her system in the Computer; her fight is harder
DATA[(I, 'saf_processor')][2].append(('1.38.0', 'No Computador, roda o sistema da Saf: ela aparece em forma humana, com Bloco de Notas, Chat Wi-Fi e GPS.',
                                      "In the Computer it runs Saf's system: she shows up in human form, with a Notepad, a Wi-Fi Chat and a GPS."))
DATA[(I, 'server')][2].append(('1.38.0', 'A luta da Saf ficou mais difícil: mais vida, mais lasers e golpes mais rápidos.',
                               "Saf's fight is harder: more health, more lasers and faster attacks."))

# 1.39.0: the GPS chip, the hanging wires, Saf's arena twice as big
DATA[(I, 'efficiency_chip')][2].append(('1.39.0', 'Também serve no Rastreador de Mapa: o GPS alcança 50 mil blocos.',
                                        'It also fits the Map Tracker: the GPS reaches 50,000 blocks.'))
DATA[(I, 'server')][2].append(('1.39.0', 'A arena da Saf ficou duas vezes maior, mais funda embaixo do prédio.',
                               "Saf's arena is twice as big, deeper under the building."))

# 1.39.1: the Agent B-75 remade
DATA[(C, 'agent_b75')][2].append((
    '1.39.1', 'Modelo e animações novos (levantar, sentar, cansado); depois de alguns golpes fica cansado, soltando fumaça e sem escudo; título novo com raios e rachaduras; barra de vida própria.',
    'New model and animations (standing up, sitting down, tired); after some blows he wears out, smoking and without his shield; a new title with lightning and cracks; his own health bar.'))

# 1.39.2: the boss intros every 20 minutes; the Ancestral Sword's slashed title and sword-shaped bar; the cable powers computers
DATA[(C, 'agent_b75')][2].append((
    '1.39.2', 'O título perdeu as rachaduras e ganhou mais eletricidade; a barra de vida ficou transparente.',
    'His title lost its cracks and got more lightning; his health bar is see-through.'))
DATA[(C, 'ancient_blade')][2].append((
    '1.39.2', 'Título novo, cortado ao meio por um golpe com som na cutscene; barra de vida em forma de espada, com aura e faíscas de metal.',
    'A new title, slashed in two with a sound in its intro; a sword-shaped health bar, with an aura and metal sparks.'))
DATA[(I, 'cable')][2].append(('1.39.2', 'Liga o Computador, igual ao Fio de Baixa Tensão.', 'Powers the Computer, just like the Low-Voltage Wire.'))
DATA[(I, 'computer')][2].append(('1.39.2', 'O Cabo comum também liga o computador.', 'The ordinary Cable powers it too.'))

# 1.39.3: Saf speaks (her lines read by a Fish Audio voice)
DATA[(I, 'saf_processor')][2].append(('1.39.3', 'A Saf fala: as falas dela no Computador têm voz.', "Saf speaks: her lines on the Computer are voiced."))

# 1.40.0: the combat mode (Epic Fight style) and its weapons
DATA[(I, 'longsword')] = (
  'Uma espada de duas mãos, comprida e fina, feita com ferro e couro. No modo de combate (Z) dá cortes largos que pegam vários inimigos e termina o combo com um golpe vertical; o especial é o Redemoinho. Segurando o botão direito, defende golpes de frente.',
  'A long, slender two-handed sword made of iron and leather. In the combat mode (Z) it strikes wide cuts that catch several enemies and ends its combo with an overhead cut; its special is the Whirlwind. Holding right-click guards against blows from the front.',
  [('1.40.0', 'Chegou com o modo de combate.', 'Came with the combat mode.')])
DATA[(I, 'greatsword')] = (
  'Uma espada enorme, feita com um bloco de ferro. Lenta, mas cada golpe varre tudo à frente; o combo termina esmagando o chão, e o especial (Terremoto) salta e acerta tudo em volta. Alguns esqueletos wither nascem com ela.',
  'A huge sword made with an iron block. Slow, but every blow sweeps everything ahead; its combo ends smashing the ground, and its special (Earthquake) leaps and hits all around. Some wither skeletons are born holding one.',
  [('1.40.0', 'Chegou com o modo de combate.', 'Came with the combat mode.')])
DATA[(I, 'spear')] = (
  'Uma lança de madeira com ponta de ferro: o maior alcance das armas, 1,5 bloco a mais. No modo de combate dá estocadas longas e um giro em volta; o especial (Investida Tempestade) avança acertando tudo no caminho.',
  'A wooden spear with an iron head: the longest reach of the weapons, 1.5 blocks more. In the combat mode it strikes long thrusts and a spin all around; its special (Storm Charge) rushes forward hitting everything in the way.',
  [('1.40.0', 'Chegou com o modo de combate.', 'Came with the combat mode.')])
DATA[(I, 'daggers')] = (
  'Um par de adagas, uma em cada mão. Pouco dano por golpe, mas o combo tem cinco golpes muito rápidos, e o especial (Tempestade de Lâminas) dá nove pontadas seguidas.',
  'A pair of daggers, one in each hand. Little damage per blow, but the combo has five very quick blows, and its special (Blade Storm) strikes nine stabs in a row.',
  [('1.40.0', 'Chegou com o modo de combate.', 'Came with the combat mode.')])

# 1.40.2: the vampire race, Saf's hologram, the Stone Mimic
DATA[(I, 'vampire_blood')] = (
  'Uma taça dourada cheia de sangue, feita com asas de Morcego Vermelho, redstone, ouro e um olho de aranha fermentado. Quem bebe vira vampiro: mais força (+3 de dano) e mais resistência (+4 de armadura) para sempre, e na aba Raça do F6 aprende dons com Sangue, como virar morcego (B). Um vampiro que bebe outra ganha 5 de Sangue.',
  'A golden goblet full of blood, made with Red Bat wings, redstone, gold and a fermented spider eye. Whoever drinks it becomes a vampire: more strength (+3 damage) and toughness (+4 armor) for good, and in the F6 Race tab learns gifts with Blood, such as turning into a bat (B). A vampire who drinks another gets 5 Blood.',
  [('1.40.2', 'Chegou com a raça vampiro.', 'Came with the vampire race.')])
DATA[(I, 'data_server')] = (
  'Um rack de discos que guarda os dados da Saf fora do castelo. Ligado a um Computador com o Processador da Saf e a um Projetor Holográfico (encostados ou por cabos e fios), deixa a Saf aparecer no projetor.',
  "A rack of drives that keeps Saf's data outside her castle. Joined to a Computer with Saf's Processor and to a Holographic Projector (touching, or by cables and wires), it lets Saf appear in the projector.",
  [('1.40.2', 'Chegou com o holograma da Saf.', "Came with Saf's hologram.")])
DATA[(I, 'holo_projector')] = (
  'Um projetor de dois blocos de altura. Quando está ligado a um Servidor de Dados que está ligado a um Computador com o Processador da Saf, a lente acende e a Saf aparece como holograma, de folga: cabelo comprido branco, camiseta larga e tênis. Clique nela para conversar (com voz).',
  "A projector two blocks tall. Joined to a Data Server that is joined to a Computer with Saf's Processor, its lens lights up and Saf appears as a hologram, off duty: long white hair, a baggy shirt and trainers. Click her to talk (voiced).",
  [('1.40.2', 'Chegou com o holograma da Saf.', "Came with Saf's hologram.")])
DATA[(C, 'stone_mimic')] = (
  'Uma criatura quadrada de pedra que vive nas cavernas, abaixo da altura 50. Escondida, é igual a um bloco de pedra: não se mexe, não faz barulho e dá até para subir nela. Quando um jogador chega a uns 3 blocos (ou alguém bate nela), ela levanta nas quatro perninhas, abre a boca cheia de dentes e morde. Depois de um tempo sem ninguém por perto, volta a virar pedra. Deixa cair pedregulho e, às vezes, ferro, carvão ou ouro.',
  'A square creature of stone living in the caves, below height 50. Hidden, it is just like a stone block: it does not move or make a sound, and can even be stood on. When a player comes within about 3 blocks (or something hits it) it stands up on its four stubby legs, opens a mouth full of teeth and bites. After a while with nobody near it turns back to stone. It drops cobblestone and sometimes iron, coal or gold.',
  [('1.40.2', 'Chegou nas cavernas.', 'Came to the caves.')])
DATA[(I, 'computer')][2].append(('1.40.2', 'Ligado a um Servidor de Dados e a um Projetor Holográfico, mostra a Saf como holograma.', "Joined to a Data Server and a Holographic Projector, it shows Saf as a hologram."))

# 1.41.0: wounds and the Bandage, the wardrobe's sub-armors, Saf's hologram in 2D
SUB_SETS = [
  ('padded', 'acolchoada', 'padded', 'lã e couro', 'wool and leather', 'barata e leve', 'cheap and light'),
  ('bone_mail', 'malha de osso', 'bone mail', 'ossos', 'bones', 'protege um pouco mais e tem um pouco de resistência', 'protects a little more and has a little toughness'),
  ('spirit_weave', 'tecido espiritual', 'spirit weave', 'Almas e linha', 'Souls and string', 'leve, resistente e fácil de encantar', 'light, tough and easy to enchant'),
]
SUB_PIECES = {
  'padded': [('padded_cap', 'Touca Acolchoada', 'Padded Cap'), ('gambeson', 'Gibão Acolchoado', 'Gambeson'),
             ('padded_trousers', 'Calça Acolchoada', 'Padded Trousers'), ('padded_boots', 'Botas Acolchoadas', 'Padded Boots')],
  'bone_mail': [('bone_mail_coif', 'Coifa de Malha de Osso', 'Bone Mail Coif'), ('bone_mail_shirt', 'Camisa de Malha de Osso', 'Bone Mail Shirt'),
                ('bone_mail_leggings', 'Calça de Malha de Osso', 'Bone Mail Leggings'), ('bone_mail_boots', 'Botas de Malha de Osso', 'Bone Mail Boots')],
  'spirit_weave': [('spirit_weave_hood', 'Capuz de Tecido Espiritual', 'Spirit Weave Hood'), ('spirit_weave_robe', 'Manto de Tecido Espiritual', 'Spirit Weave Robe'),
                   ('spirit_weave_leggings', 'Calça de Tecido Espiritual', 'Spirit Weave Leggings'), ('spirit_weave_shoes', 'Sapatos de Tecido Espiritual', 'Spirit Weave Shoes')],
}
for key, pt_set, en_set, pt_mat, en_mat, pt_trait, en_trait in SUB_SETS:
    for item, pt_name, en_name in SUB_PIECES[key]:
        DATA[(I, item)] = (
          '%s: uma sub-armadura de %s, feita de %s, %s. Vai no espaço de sub-armadura do guarda-roupa (à direita do inventário), por baixo da armadura, e soma 60%% da proteção dela à da armadura. Também serve como armadura comum.' % (pt_name, pt_set, pt_mat, pt_trait),
          "%s: a %s sub-armor, made of %s, %s. It goes in the wardrobe's sub-armor slot (right of the inventory), under the armor, and adds 60%% of its protection to the armor's. It also works as ordinary armor." % (en_name, en_set, en_mat, en_trait),
          [('1.41.0', 'Chegou com o guarda-roupa.', 'Came with the wardrobe.')])
DATA[(I, 'holo_projector')][2].append(('1.41.0', 'A Saf agora aparece como uma imagem 2D, com 14 poses (uma para cada fala), e voltou para a voz dela de sempre.',
                                        "Saf now appears as a 2D picture, with 14 poses (one for each line), and is back to her usual voice."))
DATA[(I, 'longsword')][2].append(('1.41.0', 'Os monstros armados cercam o alvo, rodeiam, aproveitam brechas e desviam de alguns golpes.',
                                   'Armed monsters surround their target, circle, take openings and dodge some blows.'))

# 1.42.0: the cyber-human race (the Surgery Table and the implants); the projector is only its base
DATA[(I, 'surgery_table')] = (
  'Uma mesa de ferro com dois braços robóticos em volta. Clique nela para a cirurgia: a visão entra no seu corpo, que vira ossos e nervos, e você põe ou tira implantes (um por parte do corpo). O primeiro implante faz de você um Ciber-humano.',
  'An iron table with two robotic arms around it. Click it for the surgery: the view goes into your body, which turns to bones and nerves, and you put implants in or take them out (one per part of the body). The first implant makes you a Cyber-human.',
  [('1.42.0', 'Chegou com a raça Ciber-humano.', 'Came with the Cyber-human race.')])
IMPLANTS = [
  ('cyber_optics', 'Um implante para os olhos: enxerga no escuro e mostra o nome, a vida e a distância da criatura que você olha.',
   'An implant for the eyes: sees in the dark and shows the name, health and distance of the creature you look at.'),
  ('neural_accelerator', 'Um implante para o sistema nervoso. Com a tecla B, por 6 segundos o mundo em volta fica em câmera lenta (criaturas e flechas quase param) enquanto você corre e bate mais rápido, deixando rastros coloridos para trás. Recarrega em 30 segundos.',
   'An implant for the nervous system. With the B key, for 6 seconds the world around slows down (creatures and arrows nearly stop) while you run and strike faster, leaving coloured trails behind. Recharges in 30 seconds.'),
  ('hydraulic_arms', 'Implantes para os braços: golpes mais fortes (+3 de dano) e mineração 30% mais rápida.',
   'Implants for the arms: stronger blows (+3 damage) and 30% faster mining.'),
  ('subdermal_plating', 'Placas por baixo da pele do tronco: +5 de armadura e +2 de resistência que nunca saem.',
   'Plates under the skin of the torso: +5 armor and +2 toughness that never come off.'),
  ('reinforced_tendons', 'Tendões de cabo e mola para as pernas: pulos mais altos e quedas mais suaves.',
   'Cable-and-spring tendons for the legs: higher jumps and softer falls.'),
]
for item, pt, en in IMPLANTS:
    DATA[(I, item)] = (pt + ' Instale na Mesa de Cirurgia Mecânica.', en + ' Install it at the Mechanical Surgery Table.',
                       [('1.42.0', 'Chegou com a raça Ciber-humano.', 'Came with the Cyber-human race.')])
DATA[(I, 'holo_projector')][2].append(('1.42.0', 'Agora o projetor é só a base com a lente (sem colunas nem tampa), e a Saf aparece com dois blocos e meio de altura.',
                                        'The projector is now only the base with its lens (no posts or top cap), and Saf appears two and a half blocks tall.'))

# 1.44.0: the Void Castle and its key; the accelerator slows time itself; the table remade as a ripperdoc's chair
DATA[(I, 'void_key')] = (
  'Uma chave de alma e olho de ender que abre a tranca do Selo do Vazio, no fim do grande salão do Castelo no Vazio, onde fica a arena de The Silhouette. Não pode ser fabricada: só é encontrada nos baús do castelo, um castelo enorme de centenas de salas empilhadas no alto de uma montanha, numa ilha no vazio.',
  'A key of soul and ender eye that opens the lock of the Void Seal at the end of the Void Castle\'s great hall, where The Silhouette\'s arena lies. It cannot be crafted: it is only found in the chests of the castle, a huge castle of hundreds of rooms piled up on top of a mountain on an island in the void.',
  [('1.44.0', 'Chegou com o Castelo no Vazio.', 'Came with the Void Castle.'),
   ('1.45.0', 'O castelo ficou muito maior e virou um amontoado de salas, como uma favela, e a ilha agora é de pedra, com rachaduras e espinhos.',
    'The castle grew far bigger and became a heap of rooms, like a favela, and the island is now stone, with cracks and spikes.'),
   ('1.46.0', 'As paredes do castelo ganharam duas camadas: por fora sempre pedra preta, por dentro a parede de cada sala, de pedra, tijolo, reboco branco ou madeira.',
    'The castle walls got two layers: always black stone outside, and the wall of each room inside, of stone, brick, white plaster or wood.')])
DATA[(I, 'void_key')][2].append(('1.47.0', 'Agora também abre a tranca do Selo do Vazio, no fim do grande salão: atrás dele fica a arena circular onde mora The Silhouette.',
                                  'It now also opens the lock of the Void Seal at the end of the great hall: behind it lies the round arena where The Silhouette dwells.'))
# 1.47.0: The Silhouette
DATA[(C, 'silhouette')] = (
  'Um homem feito de sombra, todo preto, com dois olhos brancos. Mora na arena circular no meio do Castelo no Vazio, atrás do Selo do Vazio, e aparece no meio dela entre raios e vento assim que alguém entra. Controla o tempo: chama raios sobre o chão marcado, cria um tornado que persegue você pela arena e solta rajadas de vento. Também mexe no seu HUD, roubando seus corações para se curar e embaralhando os itens da sua barra. Não sente dor nem é empurrado, e a cada golpe tem 10% de chance de sumir e aparecer em outro lugar. Não morre: quando a vida acaba, se desfaz em sombra, deixa o que carregava e volta outra vez.',
  'A man made of shadow, all black, with two white eyes. He dwells in the round arena in the middle of the Void Castle, behind the Void Seal, and appears in its middle out of lightning and wind as soon as someone walks in. He rules the weather: he calls lightning onto marked ground, raises a tornado that hunts you through the arena and throws out gusts of wind. He also reaches into your HUD, stealing your hearts to heal himself and jumbling the items in your hotbar. He feels no pain and is never knocked back, and every blow has a 10% chance of making him vanish and appear somewhere else. He does not die: when his health runs out he comes apart into shadow, leaves what he carried and comes back another time.',
  [('1.47.0', 'Chegou como o chefe da arena do Castelo no Vazio.', "Came as the boss of the Void Castle's arena.")])
# 1.48.0: the castle up on a mountain, the beam one arrives in, the portals home, the great library, the Void Knight
DATA[(I, 'void_key')][2].append(('1.48.0', 'A ilha ficou bem maior e o castelo agora fica no alto de uma montanha, com uma estrada que dá a volta nela até o topo. Você chega no pé da montanha dentro de um raio de luz azul que cai do céu, e há portais no chão (perto da chegada e na praça do portão) que levam de volta. Lá dentro há uma biblioteca enorme de três andares.',
                                  'The island grew far bigger and the castle now stands on top of a mountain, with a road winding round it up to the top. You arrive at the foot of the mountain in a beam of blue light falling from the sky, and portals in the ground (by the arrival and on the plaza before the gate) take you back. Inside there is a huge three-storey library.'))
DATA[(C, 'silhouette')][2].append(('1.48.0', 'Ganhou um vento próprio: redemoinhos de ar claro e de sombra em todas as habilidades.',
                                   'Got a wind of his own: curls of pale air and of shadow in all his abilities.'))
DATA[(C, 'void_knight')] = (
  'Um cavaleiro de armadura preta com uma luz ciano atrás da fenda do elmo. Anda pelas salas do Castelo no Vazio com espada e escudo. Avança atrás do escudo erguido (golpes de frente batem nele), abaixa o escudo para cortar e, de alguns passos de distância, se agacha e dá uma estocada, avançando com a espada na frente. Se três golpes seguidos baterem no escudo, ele é jogado para o lado e o cavaleiro fica cambaleando e aberto por dois segundos.',
  'A knight in black plate with a cyan light behind the slit of his helm. He walks the rooms of the Void Castle with a sword and a shield. He comes on behind his raised shield (blows from the front glance off it), lowers it to cut, and from a few strides off he crouches and lunges, sword first. Three blows in a row on his shield and it is knocked aside: he staggers, open, for two seconds.',
  [('1.48.0', 'Chegou como o guarda do Castelo no Vazio.', 'Came as the guard of the Void Castle.')])
DATA[(I, 'neural_accelerator')][2].append(('1.44.0', 'Agora o tempo em si fica mais lento a até 20 blocos (menos para quem também tem o acelerador), você fica bem mais rápido, um ícone mostra a recarga e a mesa pode mostrar a marca da coluna de metal nas costas.',
                                           'Time itself now slows within 20 blocks (except for others who carry one too), you get much faster, an icon shows the recharge and the table can show the metal spine\'s mark on the back.'))
DATA[(I, 'surgery_table')][2].append(('1.44.0', 'Refeita como uma cadeira reclinada de cirurgião, estofada em azul-claro, com monitor e os braços robóticos.',
                                      'Remade as a reclined surgeon\'s chair, padded in pale blue, with a monitor and the robotic arms.'))

# 1.49.0: the Star Atlas; the key only opens the seal and lies in the castle's chests
DATA[(I, 'void_key')][2].append(('1.49.0', 'Não leva mais ao castelo (agora quem leva é o Atlas Estelar) e não pode mais ser fabricada: só é encontrada nos baús do Castelo no Vazio. Continua abrindo a tranca do Selo do Vazio. A biblioteca do castelo ficou gigante, com quatro andares, e muda de mundo para mundo.',
                                  'It no longer takes you to the castle (the Star Atlas does now) and can no longer be crafted: it is only found in the chests of the Void Castle. It still opens the lock of the Void Seal. The castle\'s library became giant, four storeys high, and differs from world to world.'))
DATA[(I, 'star_atlas')] = (
  'Um atlas das estrelas grosso, encadernado em couro azul-noite e ouro, com uma pequena carta do céu brilhando na capa. Usado, abre uma galáxia em 3D que gira devagar no escuro: os mundos para onde você pode ir brilham nela como planetas (o Overworld e o Castelo no Vazio), e o mundo onde você está fica marcado com um anel. Arraste para girar, role para aproximar e clique num planeta: a câmera voa até ele e você vai para lá. No Castelo no Vazio você chega na praça de spawn ao pé da montanha, dentro de um raio de luz azul. Descansa um pouco depois de cada viagem.',
  'A thick star atlas bound in midnight-blue leather and gold, a little chart of the sky glowing on its cover. Used, it opens a galaxy in 3D turning slowly in the dark: the worlds you can go to shine in it as planets (the Overworld and the Void Castle), and the world you are in is marked with a ring. Drag to turn it, scroll to come closer and click a planet: the camera flies into it and you go there. At the Void Castle you arrive on the spawn plaza at the foot of the mountain, in a beam of blue light. It rests a little after each journey.',
  [('1.49.0', 'Chegou como o caminho para o Castelo no Vazio e para os outros mundos.', 'Came as the way to the Void Castle and the other worlds.')])

# 1.50.0: the Portal Guardian becomes a cracked statue
DATA[(C, 'stone_sentinel')][2].append(('1.50.0', 'Virou uma estátua de pedra: modelo novo, textura com sombras, líquen e musgo, e uma rachadura nas costas com luz ciano saindo de dentro.',
                                       'Became a stone statue: a new model, a texture with shadows, lichen and moss, and a crack down its back with cyan light shining out.'))
# 1.51.0: the Guardian Shield matches the statue
DATA[(I, 'sentinel_shield')][2].append(('1.51.0', 'Modelo novo de pedra, igual à estátua do Guardião: coroa no topo, sombras, musgo e uma cruz ciano que brilha no escuro.',
                                        'A new stone model matching the Guardian statue: a crown on top, shadows, moss and a cyan cross that glows in the dark.'))

# 1.52.0: the Star Atlas only knows the Overworld and the castle, and is a 3D tome; the Surgery Table remade
DATA[(I, 'star_atlas')][2].append(('1.52.0', 'Ganhou um modelo 3D: um livro grosso de couro azul e ouro, com uma rosa dos ventos e uma carta do céu que brilha no escuro. Agora só leva ao Overworld e ao Castelo no Vazio (Nether, End e Dimensão Espiritual saíram da galáxia).',
                                   'Got a 3D model: a thick tome of blue leather and gold, with a compass rose and a chart of the sky that glows in the dark. It now only goes to the Overworld and the Void Castle (the Nether, the End and the Spirit Dimension left the galaxy).'))
DATA[(I, 'surgery_table')][2].append(('1.52.0', 'Modelo novo, mais perto da cadeira de um ripperdoc: estofado acolchoado com sombras, base de metal com grade de ventilação, apoios de braço com painel de botões e uma tela, cabos até o chão e luzes ciano que brilham no escuro.',
                                      "A new model, closer to a ripperdoc's chair: quilted padding with shadows, a metal base with a vent grille, armrests with a button pad and a screen, cables to the floor and cyan lights that glow in the dark."))

# 1.57.0: the Seraph Wing, the Celestial Key, the Sky Sanctuary
DATA[(C, 'little_angel')][2].append(('1.57.0', 'Agora mora num templo no Santuário Celeste, uma ilha no céu aberta com a Chave Celestial no Atlas Estelar, e desce no pátio quando alguém chega perto. No começo da luta chama a Asa Serafim, um par de asas de luz violeta que flutua ao lado dele e ataca sozinho: rajadas de penas, cortes em meia-lua, um círculo mágico com um vórtice escuro que puxa tudo e explode em penas, e uma batida de asas que joga todos para trás.',
                                     'He now dwells in a temple in the Sky Sanctuary, an island in the sky opened with the Celestial Key in the Star Atlas, and comes down into its court when someone draws near. At the start of the fight he calls the Seraph Wing, a pair of wings of violet light that floats beside him and attacks on its own: volleys of feathers, crescent cuts, a magic circle with a dark vortex that drags everything in and bursts into feathers, and a wing beat that throws everyone back.'))
DATA[(C, 'silhouette')][2].append(('1.57.0', 'Sempre deixa uma Chave Celestial quando se desfaz.',
                                   'Always leaves a Celestial Key when he comes apart.'))
DATA[(I, 'star_atlas')][2].append(('1.57.0', 'Ganhou um terceiro mundo, o Santuário Celeste, que começa selado com um cadeado de ouro: clique nele e gaste uma Chave Celestial para quebrar o selo e abrir o caminho para sempre.',
                                   'Got a third world, the Sky Sanctuary, which starts sealed by a golden padlock: click it and spend a Celestial Key to break the seal and open the way for good.'))
DATA[(I, 'celestial_key')] = (
  'Uma chave de ouro com um par de asinhas em volta de uma gema azul. The Silhouette deixa uma sempre que se desfaz. No Atlas Estelar, clique no Santuário Celeste selado e gaste a chave para quebrar o selo: o caminho fica aberto para sempre.',
  'A gold key with a pair of little wings round a blue gem. The Silhouette leaves one every time he comes apart. In the Star Atlas, click the sealed Sky Sanctuary and spend the key to break the seal: the way stays open for good.',
  [('1.57.0', 'Chegou como a chave do Santuário Celeste.', 'Came as the key to the Sky Sanctuary.')])

# 1.58.0: the Seraph Wing worn on the back
DATA[(C, 'little_angel')][2].append(('1.58.0', 'Agora deixa a Asa Serafim quando é derrotado: a asa de luz violeta, para usar nas costas.',
                                     'Now leaves the Seraph Wing behind when defeated: its wing of violet light, to wear on the back.'))
DATA[(I, 'bat_wings')][2].append(('1.58.0', 'Os chefes que cortam o voo cortam também o da Asa Serafim, que voa e plana do mesmo jeito.',
                                  'The bosses that cut flight short cut the Seraph Wing\'s too, which flies and glides the same way.'))
DATA[(I, 'seraph_wing')] = (
  'A asa de armadura do Little Angel, deixada quando ele é derrotado: um broche dourado com uma pedra azul entre os ombros e duas asas de penas negras e douradas, que se dobram no chão, batem no voo e se abrem nos poderes. Vai no espaço das costas, dá voo e um planar mais rápido que o das Asas de Morcego, deixando rastros de luz dourada. A tecla do acessório das costas usa os poderes: planando, a Investida Serafim abre um círculo de luz e dispara você à frente, ferindo os monstros no caminho; fora do planar, a Coroa de Cristal ergue as asas e explode uma coroa de cristais de luz pelo chão, ferindo e empurrando os monstros em volta.',
  "The Little Angel's armoured wing, left when it is beaten: a gold clasp with a blue stone between the shoulders and two wings of black and gold feathers, which furl on the ground, beat in flight and spread wide in their powers. Worn in the back slot, it gives flight and a glide faster than the Bat Wings', trailing golden light. The back accessory key uses its powers: gliding, the Seraph Dash opens a circle of light and shoots you ahead, hurting the monsters in the way; otherwise, the Crystal Crown raises the wings and bursts a crown of crystals of light over the ground, hurting and throwing back the monsters around.",
  [('1.58.0', 'Chegou como a asa do Little Angel, para usar nas costas.', "Came as the Little Angel's wing, to wear on the back.")])

# 1.59.0: the Little Angel's fighting wing removed
DATA[(C, 'little_angel')][2].append(('1.59.0', 'Não chama mais a Asa Serafim para lutar ao lado dele; a asa agora só existe para usar nas costas, deixada quando ele é derrotado.',
                                     "No longer calls up the Seraph Wing to fight beside him; the wing is now only worn on the back, left behind when he is defeated."))

# 1.62.0: the Little Angel remade in Blockbench; the Seraph Wing's trails from its feather tips, and more light
DATA[(C, 'little_angel')][2].append(('1.62.0', 'Modelo novo, feito no Blockbench: armadura branca e dourada, elmo com asinhas sob um capuz, viseira com fenda azul, auréola de luz azul, capa longa rasgada na barra, espada de luz azul e escudo, e asas de penas de verdade.',
                                     'A new model, made in Blockbench: white and gold armour, a little winged helm under a hood, a visor with a blue slit, a halo of blue light, a long cape ragged at the hem, a sword of blue light and a shield, and wings of real feathers.'))
DATA[(C, 'little_angel')][2].append(('1.74.0', 'Virou o anjo de armadura: modelo novo e maior, com animações para cada ataque, uma chegada do céu com as asas fechadas que se abrem numa ventania de luz amarela, rastro de luz nos golpes e tremor de tela.',
 'Became the armoured angel: a new, larger model with an animation for every attack, an arrival from the sky with its wings closed that burst open in a gale of golden light, a trail of light on its cuts and a shaking screen.'))
DATA[(C, 'little_angel')][2].append(('1.75.0', 'Muito mais forte (1024 de vida, recebe menos de cada golpe) e com habilidades novas: raio de luz que persegue, auréolas que atiram, cruz de luz no chão, três cortes do nada, puxão com explosão e a ira no fim da luta. Efeitos novos com lasers e partículas próprias. Vencido no palácio, não volta mais sozinho.',
 'Far stronger (1024 health, taking less from every blow) and with new powers: a beam of light that follows, halos that shoot, a cross of light on the ground, three cuts out of nowhere, a pull and burst, and its wrath at the end. New effects with lasers and particles of its own. Beaten in its palace, it no longer comes back by itself.'))
DATA[(I, 'seraph_wing')][2].append(('1.62.0', 'Os rastros de luz agora saem das pontas das penas, três de cada asa. Novos efeitos: espirais de luz em volta do voo, penas brilhantes que caem, estrelas piscando nas penas, um anel de ar ao abrir o planar e ao pousar, e raios azuis entre as pontas na Investida.',
                                    'The trails of light now leave from the feather tips, three from each wing. New effects: spirals of light round the flight, glowing feathers drifting down, stars twinkling on the feathers, a ring of air as the glide opens and on landing, and blue lightning between the tips in the Dash.'))
DATA[(I, 'seraph_wing')][2].append(('1.75.0', 'Modelo novo, feito no Blockbench: a asa de armadura negra e dourada do anjo, com luz nas pontas das penas. Os efeitos passaram a ser dourados.',
 "A new model made in Blockbench: the angel's black and gold armoured wing, with light at the feather ends. Its effects turned golden."))

# 1.65.0: the Portal Guardian's round arena; its portal opens slowly, watched
DATA[(C, 'stone_sentinel')][2].append(('1.65.0', 'Mora numa arena redonda maior, com oito pilares em volta (uma Investida contra um deles racha a pedra e o deixa tonto por mais tempo; pedra já rachada desmorona) e o portão do portal ao norte, entre dois obeliscos.',
                                       'Dwells in a bigger round arena, with eight pillars round it (a Shield Charge into one cracks its stone and leaves him dazed for longer; stone already cracked crumbles) and the gate of the portal to the north, between two obelisks.'))
DATA[(I, 'portal_key')][2].append(('1.65.0', 'O portal agora se abre devagar, numa cutscene: o portão junta luz de alma, o portal se espalha do meio para as bordas e acende num clarão.',
                                   'The portal now opens slowly, in a cutscene: the gate gathers soul light, the portal spreads from its middle to its edges and lights up in a flash.'))
# 1.66.0: the combat mode's weapons in 3D (Blockbench)
DATA[(I, 'longsword')][2].append(('1.66.0', 'Ganhou um modelo 3D: lâmina com bisel e sulco, guarda dourada de pontas viradas, cabo de couro comprido e uma gema de alma no pomo.',
                                  'Got a 3D model: a bevelled blade with a fuller, a gold cross with upturned tips, a long leather grip and a soul gem in the pommel.'))
DATA[(I, 'greatsword')][2].append(('1.66.0', 'Ganhou um modelo 3D: lâmina larga com sulco fundo, base escura, guarda dourada pesada de pontas caídas e uma gema de alma no pomo.',
                                   'Got a 3D model: a wide blade with a deep fuller, a dark ricasso, a heavy gold cross bent down at the ends and a soul gem in the pommel.'))
DATA[(I, 'spear')][2].append(('1.66.0', 'Ganhou um modelo 3D: haste comprida de madeira com ponteira de ferro, couro onde vão as mãos, anéis de ferro e uma ponta em forma de folha.',
                              'Got a 3D model: a long wooden shaft with an iron butt, leather where the hands go, iron bands and a leaf-shaped head.'))
DATA[(I, 'daggers')][2].append(('1.66.0', 'Ganharam um modelo 3D, e agora aparecem as duas: uma em cada mão (a segunda na mão livre).',
                                'Got a 3D model, and now both show: one in each hand (the second in the empty hand).'))

# 1.68.0: the Fountain Plaza and Mit; the Void Castle sealed by the Astral Key; the Celestial Key from Mit
DATA[(I, 'astral_key')] = (
  'Uma chave de prata com uma estrela violeta no lugar do anel. A Mit dá uma na primeira vez que você fala com ela, na Praça da Fonte. No Atlas Estelar, clique no Castelo no Vazio selado e gaste a chave para quebrar o selo: o caminho fica aberto para sempre. Se você perder a chave antes de usar, a Mit dá outra.',
  'A silver key with a violet star for its bow. Mit gives you one the first time you talk to her, on the Fountain Plaza. In the Star Atlas, click the sealed Void Castle and spend the key to break the seal: the way stays open for good. If you lose the key before using it, Mit gives you another.',
  [('1.68.0', 'Chegou como a chave do Castelo no Vazio, dada pela Mit.', 'Came as the key to the Void Castle, given by Mit.')])
DATA[(I, 'celestial_key')][2].append(('1.68.0', 'The Silhouette não deixa mais a chave: agora é a Mit quem a dá, quando você fala com ela depois de vencê-lo.',
                                      'The Silhouette no longer leaves the key: now Mit gives it, when you talk to her after beating him.'))
DATA[(C, 'silhouette')][2].append(('1.68.0', 'Não deixa mais a Chave Celestial: quem estava na luta quando ele se desfaz pode pedi-la à Mit, na Praça da Fonte.',
                                   'No longer leaves the Celestial Key: whoever was in the fight when he comes apart can ask Mit for it, on the Fountain Plaza.'))
DATA[(I, 'star_atlas')][2].append(('1.68.0', 'Ganhou a Praça da Fonte, sempre aberta, onde está a Mit. O Castelo no Vazio agora começa selado: abra com a Chave Astral que a Mit dá.',
                                   'Got the Fountain Plaza, always open, where Mit is. The Void Castle now starts sealed: open it with the Astral Key Mit gives you.'))
# 1.69.0: the plaza made a big wooded island; the Overworld drawn like the Earth
DATA[(I, 'star_atlas')][2].append(('1.69.0', 'A Praça da Fonte virou uma ilha bem maior, cheia de árvores, com uma fonte de três bacias. O Overworld agora parece a Terra vista do espaço.',
                                   'The Fountain Plaza became a much bigger island full of trees, with a three-tier fountain. The Overworld now looks like the Earth from space.'))

# The date of each update (from the changelog and LOGS)
DATES = {
    '1.93.0': '2026-12-26',
    '1.94.0': '2026-12-26',
    '1.95.0': '2026-12-27',
    '1.96.0': '2026-12-27',
    '1.97.0': '2026-12-28',
    '1.98.0': '2026-12-28',
    '1.99.0': '2026-12-28',
    '1.100.0': '2026-12-28',
    '1.101.0': '2026-12-29',
    '1.102.0': '2026-12-30',
    '1.103.0': '2026-12-30',
    '1.104.0': '2027-01-01',
    '1.105.0': '2027-01-01',
    '1.106.0': '2027-01-02',
    '1.107.0': '2027-01-02',
    '1.92.0': '2026-12-26',
    '1.91.0': '2026-12-23',
    '1.77.0': '2026-11-30', '1.78.0': '2026-12-01', '1.79.0': '2026-12-01', '1.80.0': '2026-12-01', '1.81.0': '2026-12-02', '1.82.0': '2026-12-02', '1.83.0': '2026-12-03', '1.84.0': '2026-12-03', '1.85.0': '2026-12-03', '1.86.0': '2026-12-21', '1.87.0': '2026-12-21', '1.88.0': '2026-12-21',
    '1.76.0': '2026-11-30',
    '1.75.0': '2026-11-30',
    '1.74.0': '2026-11-30',
 '1.1.0': '2026-10-13', '1.2.0': '2026-10-13', '1.3.0': '2026-10-14', '1.4.0': '2026-10-14', '1.4.1': '2026-10-14',
 '1.5.0': '2026-10-14', '1.6.0': '2026-10-14', '1.7.0': '2026-10-14', '1.8.0': '2026-10-15', '1.9.0': '2026-10-15',
 '1.10.0': '2026-10-15', '1.11.0': '2026-10-15', '1.12.0': '2026-10-15', '1.13.0': '2026-10-15', '1.14.0': '2026-10-15',
 '1.15.0': '2026-10-15', '1.16.0': '2026-10-15', '1.17.0': '2026-10-15', '1.18.0': '2026-10-16', '1.18.1': '2026-10-16',
 '1.19.0': '2026-10-16', '1.20.0': '2026-10-16', '1.21.0': '2026-10-16', '1.21.2': '2026-10-16', '1.22.0': '2026-10-16',
 '1.23.0': '2026-10-16', '1.23.1': '2026-10-16', '1.23.2': '2026-10-16', '1.24.0': '2026-10-16', '1.24.1': '2026-10-16',
 '1.24.3': '2026-10-16', '1.25.0': '2026-10-17', '1.26.0': '2026-10-17', '1.26.1': '2026-10-17', '1.28.0': '2026-10-17',
 '1.28.1': '2026-10-17', '1.28.2': '2026-10-17', '1.28.3': '2026-10-17', '1.28.4': '2026-10-17', '1.28.5': '2026-10-17',
 '1.28.6': '2026-10-17', '1.30.2': '2026-10-17', '1.31.0': '2026-10-19', '1.31.1': '2026-10-19',
 '1.32.1': '2026-10-19', '1.32.2': '2026-10-19', '1.32.3': '2026-10-19', '1.32.4': '2026-10-19',
 '1.32.5': '2026-10-19', '1.33.0': '2026-10-21', '1.33.1': '2026-10-21', '1.33.2': '2026-10-21',
 '1.34.0': '2026-10-22', '1.35.0': '2026-10-27', '1.36.0': '2026-10-27', '1.37.0': '2026-10-28', '1.38.0': '2026-10-28', '1.39.0': '2026-10-28', '1.39.1': '2026-10-28', '1.39.2': '2026-10-29', '1.39.3': '2026-10-30', '1.40.0': '2026-11-04', '1.40.2': '2026-11-04', '1.41.0': '2026-11-05', '1.42.0': '2026-11-22', '1.44.0': '2026-11-22', '1.45.0': '2026-11-22', '1.46.0': '2026-11-22', '1.47.0': '2026-11-23', '1.48.0': '2026-11-23', '1.49.0': '2026-11-23', '1.50.0': '2026-11-23', '1.51.0': '2026-11-23', '1.52.0': '2026-11-24', '1.57.0': '2026-11-25', '1.58.0': '2026-11-25', '1.59.0': '2026-11-25', '1.62.0': '2026-11-25', '1.65.0': '2026-11-27', '1.66.0': '2026-11-27', '1.68.0': '2026-11-29', '1.69.0': '2026-11-29',
}


def lang(path, idx):
    data = json.load(open(path, encoding='utf-8'))
    data = {k: v for k, v in data.items() if not k.startswith(('about.otherside.', 'history.otherside.'))}
    for (kind, id_), (apt, aen, hist) in DATA.items():
        data['about.otherside.%s.%s' % (kind, id_)] = (apt, aen)[idx]
        for v, pt, en in hist:
            data['history.otherside.%s.%s.%s' % (kind, id_, v)] = (pt, en)[idx]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')


def java(path):
    s = open(path, encoding='utf-8').read()
    hist = ',\n'.join('            Map.entry("%s:%s", List.of(%s))' % (k, i, ', '.join('"%s"' % v for v, _, _ in h))
                      for (k, i), (_, _, h) in DATA.items())
    dates = ',\n'.join('            Map.entry("%s", "%s")' % (v, d) for v, d in DATES.items())
    block = ('    // generated from the bestiary texts: the updates that changed each entry (the first is when it came)\n'
             '    private static final Map<String, List<String>> HISTORY = Map.ofEntries(\n' + hist + ');\n\n'
             '    /** The day each update came out. */\n'
             '    private static final Map<String, String> DATES = Map.ofEntries(\n' + dates + ');\n')
    s = re.sub(r'    // generated from the bestiary texts.*?\n(?=\n    private Additions\(\))', block, s, flags=re.S)
    if 'private static final Map<String, List<String>> HISTORY' not in s:
        s = s.replace('\n    private Additions() {', '\n' + block + '\n    private Additions() {')
    open(path, 'w', encoding='utf-8', newline='\n').write(s)

DATA[(I, 'divine_seal')][2].append(('1.76.0', 'Não se fabrica mais: só é achado em baús, sobretudo nos do Castelo no Vazio.',
                                    'No longer crafted: only found in chests, above all those of the Void Castle.'))
DATA[(C, 'little_angel')][2].append(('1.76.0', 'Barra de chefe própria, música na luta e uma cena para a sua queda.',
                                     'A boss bar of its own, music in the fight and a scene for its fall.'))
DATA[(I, 'star_atlas')][2].append(('1.76.0', 'Nas ilhas ele não sai mais do inventário: não é largado, guardado nem perdido na morte. Cada ilha ganhou uma tela de carregamento.',
                                   'On the islands it no longer leaves the inventory: it cannot be dropped, stored or lost in death. Each island got a loading screen.'))

# 1.77.0: the mage's secret on the Fountain Island; the Seraph Wing's flight; the atlas that seemed to vanish
DATA[(I, 'archmage_key')] = (
    'Guardada num baú dentro do velho poço, a sudoeste da Praça da Fonte. Girada na fechadura do chão do coreto, no lago, abre o chão e revela a escada em espiral até a sala do mago. A chave fica na fechadura.',
    'Kept in a chest inside the old well, south-west of the Fountain Plaza. Turned in the lock in the lake pavilion\'s floor, it opens the ground onto the spiral stair down to the mage\'s room. The key stays in the lock.',
    [('1.77.0', 'Chegou junto com a sala do mago.', "Came with the mage's room.")])
for _id, _pt, _en in [('archmage_hat', 'O capuz', 'The hood'), ('archmage_robe', 'O manto', 'The robe'),
                      ('archmage_trousers', 'As calças', 'The trousers'), ('archmage_boots', 'As botas', 'The boots')]:
    DATA[(I, _id)] = (
        _pt + ' do traje do Arquimago, achado na sala debaixo do lago da Praça da Fonte. Cada peça protege um pouco, tira 8% do dano mágico e 15% do dano de Magia Divina (como o do Little Angel). Com o traje completo, as magias do Grimório funcionam sem o Grimório e cada magia dá o dobro de XP.',
        _en + " of the Archmage's attire, found in the room under the Fountain Plaza's lake. Each piece protects a little and takes 8% off magic damage and 15% off Divine Magic (such as the Little Angel's). In the whole attire the grimoire's spells work without a grimoire and each cast gives twice the XP.",
        [('1.77.0', 'Chegou junto com a sala do mago.', "Came with the mage's room.")])
DATA[(I, 'seraph_wing')][2].append(('1.77.0', 'Voo novo ao planar: o mouse inclina e levanta o voo, A e D viram, W e S controlam a velocidade e W duas vezes dá um avanço.',
                                    'A new way of gliding: the mouse rolls and pitches, A and D turn, W and S set the speed and W twice dashes.'))
DATA[(I, 'star_atlas')][2].append(('1.77.0', 'Corrigido: apertar a tecla de largar numa ilha fazia o Atlas sumir da mão.',
                                   'Fixed: the drop key on an island made the Atlas vanish from the hand.'))

# 1.78.0: the grey isle and its colossus; the boss bar made compact; the combat mode's animations remade
DATA[(C, 'island_colossus')] = (
    'Um colosso de pedra imenso que carrega uma ilha inteira nas costas, com mata, uma árvore antiga, torres, um templo e ruínas. Não tem boca; dois olhos brancos sem pupila brilham no rosto, e runas acendem nas fendas da carapaça, com pedras flutuando em volta. Caminha sem parar em volta da Ilha do Colosso e não ataca ninguém. Cada passo estremece o chão. É sólido da cabeça aos pés e esmaga quem ficar embaixo de um pé que desce: nas costas dá para andar como numa ilha de verdade e construir, e por dentro tem um hotel enorme de quatro andares, de carvalho escuro, com recepcionista e vendedores de comida, quartos, cinema, spa e um jardim com piscina, aberto por uma porta na parede de cada flanco; uma perna tem um parkour discreto de degraus e garras para subir até lá. Pisca devagar.',
    'An immense colossus of stone that carries a whole island on its back, with woods, an old tree, towers, a temple and ruins. It has no mouth; two white eyes with no pupils shine in its face, and runes light up in the joints of its shell, with rocks floating about it. It walks without end round the Colossus Isle and attacks no one. Each step shakes the ground. It is solid from head to foot and crushes whoever is under a foot coming down: on its back one can walk as on any island, and build, and inside it holds an enormous four-floor hotel of dark oak, its lobby an atrium with a grand staircase, with a receptionist and food sellers, suites, a cinema, a spa and a garden with a pool, opened by a door in the wall of each flank; one leg has a quiet parkour of rungs and grips to climb up to it. It blinks slowly.',
    [('1.78.0', 'Chegou com a Ilha do Colosso.', 'Came with the Colossus Isle.'),
     ('1.79.0', 'Três vezes maior e muito mais detalhado, com sombras e novos efeitos; sem água e sem boca, de olhos brancos; sólido por inteiro; dá para colocar blocos nas costas dele; as raízes de escalar saíram.',
      'Three times the size and far more detailed, with shading and new effects; no water and no mouth, white eyes; solid all over; blocks can be set on its back; the climbing roots are gone.'),
     ('1.80.0', 'Não quebra mais o chão ao pisar; o abalo na câmera só até 50 blocos e o choque do pé faz pular um pouco; esmaga quem fica embaixo do pé; olhos fundos; tem um hotel por dentro, com túneis nos flancos, e um parkour numa perna; TNT e itens soltos funcionam em cima dele.',
      'It no longer breaks the ground where it treads; the camera shake only within 50 blocks and the shock of a foot makes one hop; it crushes whoever is under a foot; deep-set eyes; a hotel inside, with tunnels in its flanks, and a parkour on one leg; TNT and dropped items work on it.'),
     ('1.81.0', 'Pisca devagar; o hotel ficou enorme, com quatro andares; entra-se por uma porta na parede dos flancos; o parkour ficou discreto, de pedra; respira com um som novo.',
      'It blinks slowly; the hotel became enormous, with four floors; one enters by a door in the wall of the flanks; the parkour became quiet, of stone; a new sound of breathing.'),
     ('1.82.0', 'O hotel por dentro ganhou muito mais detalhe: um átrio com escadaria grande e lustres, escadas com tapete e grades, quadros, lareira, piano, jardim com pérgolas e fonte; os apoios do pé foram arrumados.',
      'The hotel inside gained far more detail: an atrium with a grand staircase and chandeliers, carpeted stairs with rails, pictures, a fireplace, a piano, a garden with pergolas and a fountain; the footholds on the foot were tidied.')])
DATA[(I, 'star_atlas')][2].append(('1.78.0', 'Ganhou um novo destino, sempre aberto: a Ilha do Colosso.',
                                   'Got a new destination, always open: the Colossus Isle.'))
DATA[(C, 'little_angel')][2].append(('1.78.0', 'Barra de chefe mais compacta, com o nome colado nela e mais perto do alto da tela.',
                                     'A more compact boss bar, its name resting on it, nearer the top of the screen.'))
for _id in ('longsword', 'greatsword', 'spear', 'daggers'):
    DATA[(I, _id)][2].append(('1.78.0', 'Golpes e guarda refeitos com quadros-chave suaves: preparo, golpe, continuação e volta, e um golpe emenda no outro.',
                              'Blows and guard remade with smooth keyframes: gathering, strike, follow-through and return, one blow flowing into the next.'))

# 1.83.0: the Arcane Door and the retro-future city
DATA[(I, 'arcane_door')] = (
    'Uma porta que a Tranca Arcana tranca com magia.',
    'A door the Arcane Lock seals with magic.',
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.'),
     ('1.84.0', 'Redesenhada, com selo animado quando trancada.', 'Redrawn, with a living seal while locked.')])
DATA[(I, 'celestial_arcane_door')] = (
    'Porta Arcana branca e dourada, trancável com a Tranca Arcana.',
    'An Arcane Door white and gold, sealed by the Arcane Lock.',
    [('1.84.0', 'Nova variação da Porta Arcana.', 'A new variation of the Arcane Door.')])
DATA[(I, 'infernal_arcane_door')] = (
    'Porta Arcana de pedra negra e brasa, trancável com a Tranca Arcana.',
    'An Arcane Door of black stone and ember, sealed by the Arcane Lock.',
    [('1.84.0', 'Nova variação da Porta Arcana.', 'A new variation of the Arcane Door.')])
DATA[(I, 'druid_arcane_door')] = (
    'Porta Arcana de musgo e galhos, trancável com a Tranca Arcana.',
    'An Arcane Door of moss and branches, sealed by the Arcane Lock.',
    [('1.84.0', 'Nova variação da Porta Arcana.', 'A new variation of the Arcane Door.')])
DATA[(I, 'scrap')] = (
    'Restos de metal achados em baús, em monstros e cavando em qualquer mundo; o Sucateiro da cidade paga 5 Bytecoins por peça.',
    "Bits of metal found in chests, on monsters and by digging in any world; the city's Scrapper pays 5 Bytecoins apiece.",
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.')])
DATA[(I, 'energy_cell')] = (
    'A munição das armas da cidade retro-futurista.',
    "The ammunition of the retro-future city's guns.",
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.')])
DATA[(I, 'pulse_pistol')] = (
    'Pistola de luz, rápida. Vendida na cidade por 150 BC.',
    'A quick gun of light. Sold in the city for 150 BC.',
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.')])
DATA[(I, 'scatter_blaster')] = (
    'Seis feixes de uma vez, de perto. Vendida na cidade por 320 BC.',
    'Six beams at once, up close. Sold in the city for 320 BC.',
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.')])
DATA[(I, 'plasma_rifle')] = (
    'Um feixe forte e longo que atravessa quem estiver na linha. Vendido na cidade por 600 BC.',
    'A strong long beam through everyone in line. Sold in the city for 600 BC.',
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.')])
DATA[(I, 'scanner_eye')] = (
    'Olho cibernético: segurando R, marca as criaturas à vista, lê a escolhida e enxerga no escuro. Só se compra, por 800 BC.',
    'A cyber eye: holding R it marks the creatures in sight, reads the one picked and sees in the dark. Only bought, for 800 BC.',
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.')])
DATA[(I, 'rebirth_core')] = (
    'Implante de peito: ao morrer, vira um coração mecânico de duas pernas; se sobreviver 30 s, o corpo se refaz. Só se compra, por 3000 BC.',
    'A chest implant: on death one becomes a mechanical heart on two legs; if it lasts 30 s the body grows back. Only bought, for 3000 BC.',
    [('1.83.0', 'Chegou com a cidade retro-futurista.', 'Came with the retro-future city.'),
     ('1.85.0', 'O robô virou um coração mecânico e o corpo se refaz em volta dele.', 'The robot is now a mechanical heart and the body grows back round it.')])

DATA[(I, 'violet_birch_leaves')] = (
    'Folhas roxas das bétulas altas do Bosque de Bétulas Violeta, nas Terras do Lar.',
    'Purple leaves of the tall birches of the Violet Birch Forest, in the Hearthlands.',
    [('1.86.0', 'Chegou com as Terras do Lar.', 'Came with the Hearthlands.'),
     ('1.87.0', 'Um lilás mais claro.', 'A lighter lilac.')])
DATA[(I, 'violet_birch_sapling')] = (
    'Cai das Folhas de Bétula Violeta; cresce numa bétula alta de copa roxa.',
    'Drops from Violet Birch Leaves; grows into a tall birch with a purple crown.',
    [('1.86.0', 'Chegou com as Terras do Lar.', 'Came with the Hearthlands.')])

DATA[(I, 'builder_hammer')] = (
    'O martelo do Construtor da Vila nas Terras do Lar: com ele os prédios sobem de nível.',
    "The hammer of the Village Builder in the Hearthlands: with it the buildings go up a tier.",
    [('1.87.0', 'Chegou com o Construtor da Vila.', 'Came with the Village Builder.')])

DATA[(I, 'glowing_violet_birch_leaves')] = (
    'Folhas das bétulas violeta que brilham por dentro: algumas em cada copa, pulsando devagar e soltando ciscos de luz.',
    'Violet birch leaves that glow from within: a few in every crown, pulsing slowly and letting motes of light go.',
    [('1.88.0', 'Chegou com o Bosque de Bétulas Violeta mais rico.', 'Came with the richer Violet Birch Forest.')])

DATA[(I, 'violet_crystal')] = (
    'Cristal violeta escuro dos cristais gigantes do Bosque de Bétulas Violeta.',
    'Dark violet crystal from the giant crystals of the Violet Birch Forest.',
    [('1.88.0', 'Chegou com o Bosque de Bétulas Violeta mais rico.', 'Came with the richer Violet Birch Forest.')])

DATA[(I, 'glowing_violet_crystal')] = (
    'O coração dos cristais gigantes: brilha através das faces.',
    'The heart of the giant crystals: it glows through their faces.',
    [('1.88.0', 'Chegou com o Bosque de Bétulas Violeta mais rico.', 'Came with the richer Violet Birch Forest.')])

DATA[(I, 'lilac_bell')] = (
    'Flor de sinos lilases, só do Bosque de Bétulas Violeta.',
    'A flower of lilac bells, found only in the Violet Birch Forest.',
    [('1.88.0', 'Chegou com o Bosque de Bétulas Violeta mais rico.', 'Came with the richer Violet Birch Forest.')])

DATA[(I, 'star_lily')] = (
    'Lírio branco de miolo ciano que brilha à noite, só do Bosque de Bétulas Violeta.',
    'A white lily with a cyan heart that glows at night, found only in the Violet Birch Forest.',
    [('1.88.0', 'Chegou com o Bosque de Bétulas Violeta mais rico.', 'Came with the richer Violet Birch Forest.')])

DATA[(I, 'aura_bloom')] = (
    'Flor ciano de pontas luminosas, só do Bosque de Bétulas Violeta.',
    'A cyan flower with glowing tips, found only in the Violet Birch Forest.',
    [('1.88.0', 'Chegou com o Bosque de Bétulas Violeta mais rico.', 'Came with the richer Violet Birch Forest.')])

DATA[(I, 'radiant_atlas')] = (
    'O Atlas Estelar melhorado pela Mit mais velha, escondida na ilha da fonte. Abre também as Terras do Lar, o Jardim de Cristal e o Observatório das Estrelas, e mostra as folhas que estavam coladas.',
    "The Star Atlas improved by the older Mit, hidden on the fountain's island. It also opens the Hearthlands, the Crystal Garden and the Star Observatory, and shows the leaves that were stuck shut.",
    [('1.91.0', 'Chegou com a Mit mais velha.', 'Came with the older Mit.')])
DATA[(I, 'star_atlas')][2].append(('1.91.0', 'Ganhou um modelo novo e folhas para ler. Alguém na ilha da fonte sabe transformá-lo no Atlas Radiante.',
                                   "Got a new model and leaves to read. Someone on the fountain's island knows how to turn it into the Radiant Atlas."))

DATA[(C, 'humpback_whale')] = (
    'Uma baleia-jubarte de 17 blocos que cruza os oceanos, inclusive os da Dimensão Espiritual. De tempos em tempos ela sobe, com a água escorrendo pelo corpo, respira pelo esguicho e canta. É mansa: dá para subir nas costas dela e andar; enquanto houver alguém em cima, ela fica na superfície. Se for ferida, mergulha.',
    'A humpback whale 17 blocks long that cruises the oceans, those of the Spirit Dimension too. Now and then she comes up, water running off her, blows her spout and sings. She is gentle: you can climb on her back and walk about; while someone is up there she stays at the surface. Hurt her and she dives.',
    [('1.92.0', 'Chegou aos oceanos.', 'Came to the oceans.')])

DATA[(C, 'tiger')] = (
    'O tigre das selvas das Terras do Lar. Ronda, descansa deitado e caça animais: chega agachado, dispara e salta. Se você se aproximar, ele avisa com um rugido; afaste-se. Quem insiste em ficar perto, ou o machuca, vira presa.',
    "The tiger of the Hearthlands' jungles. It prowls, lies down to rest and hunts animals: it creeps up, breaks into a run and pounces. Come near and it warns you with a roar; back away. Whoever stays near all the same, or hurts it, becomes its prey.",
    [('1.93.0', 'Chegou às selvas das Terras do Lar.', "Came to the Hearthlands' jungles.")])

# 1.94.0: the clockwork
for _id, _pt, _en in (
    ('hand_crank', 'Giro à mão: torque 1 e 4 de energia por segundo enquanto alguém segura. É o começo de tudo no Sistema de Corda.',
     'Turning by hand: torque 1 and 4 energy a second while someone keeps at it. Everything in the clockwork starts here.'),
    ('water_wheel', 'Gira de graça onde houver água corrente: torque 2 e 16 de energia por segundo. Com um redutor na frente, chega a dar corda em tambores de aço.',
     'Turns for free wherever water runs: torque 2 and 16 energy a second. With a reduction gear before it, it winds even steel drums.'),
    ('windmill', 'Gira mais forte no alto e no mau tempo: torque de 1 a 4. Precisa de céu aberto e das pás livres.',
     'Turns harder high up and in bad weather: torque 1 to 4. It needs open sky and room for its sails.'),
    ('expansion_furnace', 'Ferve água para empurrar um pistão: torque 8, o mais forte dos geradores. Só gasta quando alguma coisa usa a força.',
     'Boils water to push a piston: torque 8, the strongest of the generators. It only burns fuel while something uses its strength.'),
    ('counterweight', 'Guarda energia no alto: quanto mais pesada a carga e maior a queda, mais ele devolve.',
     'Keeps energy up high: the heavier the load and the longer the drop, the more it gives back.'),
    ('shaft', 'Leva o giro de um bloco a outro. Depois de 16 blocos, cada trecho perde 5%: para mais longe, leve tambores.',
     'Carries turning from block to block. After 16 blocks each stretch loses 5%: for longer ways, carry drums.'),
    ('gearbox', 'Leva o giro para qualquer um dos seis lados.',
     'Takes turning to any of its six sides.'),
    ('reduction_gear', 'Troca duração por força: o dobro do torque, metade das voltas. A energia é a mesma.',
     'Trades lasting for strength: twice the torque, half the turns. The energy is the same.'),
    ('clutch', 'Solta o eixo quando recebe redstone. Com o sino de fim de corda, desliga uma linha antes que ela pare sozinha.',
     'Lets the shaft go on a redstone signal. With the end bell, it stops a line before it runs down by itself.'),
    ('drum_stand', 'Dá corda no tambor que estiver nele, ou deixa o tambor mover o que está à frente.',
     'Winds the drum that is on it, or lets the drum drive what is in front.'),
    ('escapement', 'O tique-taque da fábrica: solta a força em pulsos, no ritmo do pêndulo.',
     "The factory's tick-tock: it lets strength go in beats, to the time of its pendulum."),
    ('cam_cylinder', 'A programação das máquinas: oito passos, quatro trilhas e pinos que se põem com a mão.',
     'How machines are programmed: eight steps, four tracks, and pins put in by hand.'),
    ('end_bell', 'Toca e manda redstone quando o tambor vizinho chega a 10% das voltas.',
     'Rings and gives a redstone signal when the drum beside it is down to 10% of its turns.'),
    ('conveyor', 'Leva itens e tambores de um recipiente a outro, sem gastar corda.',
     'Carries goods and drums from one container to another, and spends nothing.'),
    ('mechanical_arm', 'Pega, gira, solta e volta, conforme os pinos do cilindro ao lado. Troca o tambor vazio de uma máquina por um cheio.',
     "Takes, turns, lets go and comes back, as the pins of the cylinder beside it say. It trades a machine's spent drum for a full one."),
    ('sawmill', 'A primeira máquina: seis tábuas por tronco, e engrenagens a partir de tábuas.',
     'The first machine: six planks a log, and gears out of planks.'),
    ('grinder', 'Mói minério em pó, que rende mais lingotes no forno.',
     'Grinds ore into dust, which makes more ingots in the furnace.'),
    ('strap_loom', 'Tece correias de linha ou de couro, usadas nas esteiras.',
     'Weaves straps out of string or leather, for the conveyors.'),
    ('forge_hammer', 'Bate lingotes em chapas. Um tambor de aço cheio faz 64.',
     'Beats ingots into plates. A full steel drum makes 64.'),
    ('spring_press', 'Dobra chapas em molas que a mão não consegue fazer: de aço e de liga especial.',
     'Bends plates into springs no hand can make: steel and special alloy.'),
    ('wooden_spring', 'A mola mais simples: torque 1, 64 voltas.',
     'The simplest spring: torque 1, 64 turns.'),
    ('copper_spring', 'Mola de torque 2 e 128 voltas.',
     'A spring of torque 2 and 128 turns.'),
    ('steel_spring', 'Mola de torque 4 e 256 voltas. Só a prensa faz.',
     'A spring of torque 4 and 256 turns. Only the press makes it.'),
    ('alloy_spring', 'A mola mais forte: torque 8 e 512 voltas. Só a prensa faz.',
     'The strongest spring: torque 8 and 512 turns. Only the press makes it.'),
    ('wooden_drum', 'Uma mola de madeira numa caixa: a primeira bateria do Sistema de Corda. Guarda 64 de energia.',
     "A wooden spring in a case: the clockwork's first battery. It holds 64 energy."),
    ('copper_drum', 'Tambor de torque 2. Guarda 256 de energia.',
     'A drum of torque 2. It holds 256 energy.'),
    ('steel_drum', 'Tambor de torque 4. Guarda 1024 de energia.',
     'A drum of torque 4. It holds 1024 energy.'),
    ('alloy_drum', 'Tambor de torque 8. Guarda 4096 de energia.',
     'A drum of torque 8. It holds 4096 energy.'),
    ('wooden_gear', 'Peça básica de quase todas as máquinas de corda.',
     'A basic part of nearly every clockwork machine.'),
    ('steel_gear', 'Engrenagem para as máquinas de precisão: escapamento, cames, braço e prensa.',
     'The gear of the finer machines: escapement, cams, arm and press.'),
    ('drive_strap', 'Tira forte e flexível, para fazer esteiras.',
     'A strong, supple strip, for making conveyors.'),
    ('iron_dust', 'Ferro moído. Volta a ser lingote no forno.',
     'Ground iron. The furnace makes it an ingot again.'),
    ('copper_dust', 'Cobre moído. Volta a ser lingote no forno.',
     'Ground copper. The furnace makes it an ingot again.'),
    ('gold_dust', 'Ouro moído. Volta a ser lingote no forno.',
     'Ground gold. The furnace makes it an ingot again.'),
    ('alloy_blend', 'Pós de ferro, cobre e ouro com redstone. O alto-forno funde em liga especial.',
     'Iron, copper and gold dust with redstone. The blast furnace melts it into special alloy.'),
    ('steel_ingot', 'Ferro passado duas vezes pelo fogo: um lingote de ferro no alto-forno.',
     'Iron put through the fire twice: an iron ingot in the blast furnace.'),
    ('alloy_ingot', 'Metal violeta que dobra e não quebra: o das molas mais fortes.',
     'A violet metal that bends and does not break: that of the strongest springs.'),
    ('iron_plate', 'Ferro batido no martelo de forja.',
     'Iron beaten under the forge hammer.'),
    ('copper_plate', 'Cobre batido no martelo de forja.',
     'Copper beaten under the forge hammer.'),
    ('steel_plate', 'Aço batido no martelo de forja: molas, tambores e máquinas saem dele.',
     'Steel beaten under the forge hammer: springs, drums and machines are made of it.'),
    ('alloy_plate', 'Liga especial batida no martelo de forja.',
     'Special alloy beaten under the forge hammer.'),
):
    DATA[(I, _id)] = (_pt, _en, [('1.94.0', 'Chegou com o Sistema de Corda.', 'Came with the clockwork.')])

# 1.95.0: the ice of the Nether and the dragons
DATA[(C, 'ice_monster')] = (
    'Um gigante magro de gelo que vive nos Espinhos Congelados, o bioma gelado do Nether. De longe arremessa bolas de gelo que deixam você lento; de perto usa as garras. O fogo o machuca mais. Pode soltar Bolas de Gelo, ossos e gelo compactado.',
    'A gaunt giant of ice that lives in the Frozen Spires, the frozen biome of the Nether. From afar it throws balls of ice that slow you; up close it uses its claws. Fire hurts it more. It may drop Ice Balls, bones and packed ice.',
    [('1.95.0', 'Chegou com os Espinhos Congelados.', 'Came with the Frozen Spires.')])
DATA[(C, 'red_dragon')] = (
    'Um dragão pequeno que vive pelo Nether. Não gosta de sustos: se você correr para cima dele, ele rosna e depois cospe bolas de fogo. Chegue agachado e dê a ele uma bola de fogo para comer, e ele passa a ser seu: segue você andando ou voando, senta quando você manda e ataca quem luta com você. Bolas de fogo também o curam e fazem dois dragões domados terem filhote.',
    'A small dragon that lives about the Nether. It does not like to be startled: run at it and it growls, then spits balls of fire. Come up crouching and give it a fire charge to eat, and it is yours: it follows you on foot or on the wing, sits when told to and attacks what you fight. Fire charges heal it too, and bring two tame dragons to have a young one.',
    [('1.95.0', 'Chegou ao Nether.', 'Came to the Nether.'),
     ('1.97.0', 'Só nasce filhote, sempre do mesmo tamanho; adulto, só com o Coração Colossal.', 'Only young ones are born wild, always of one size; it grows up only with the Colossal Heart.')])
DATA[(C, 'snow_dragon')] = (
    'O dragão cor de neve dos Espinhos Congelados. Tem o mesmo gênio do vermelho, mas cospe bolas de gelo, que deixam lento quem elas acertam. Para domá-lo, chegue agachado e dê uma bola de fogo ou uma Bola de Gelo.',
    'The snow-coloured dragon of the Frozen Spires. It has the same temper as the red one, but spits balls of ice, which slow whoever they hit. To tame it, come up crouching and give it a fire charge or an Ice Ball.',
    [('1.95.0', 'Chegou com os Espinhos Congelados.', 'Came with the Frozen Spires.'),
     ('1.97.0', 'Só nasce filhote, sempre do mesmo tamanho; adulto, só com o Coração Colossal.', 'Only young ones are born wild, always of one size; it grows up only with the Colossal Heart.')])
for _id, _pt, _en in (
    ('ice_ball', 'Arremesse para machucar um pouco e deixar o alvo lento. Cai dos monstros de gelo ou se faz com gelo compactado e bola de neve; os dragões de neve gostam de comer.',
     'Throw it to hurt a little and slow what it hits. Dropped by ice monsters or made of packed ice and a snowball; snow dragons like to eat it.'),
    ('frozen_netherrack', 'A rocha do Nether onde o gelo dos Espinhos Congelados chegou até dentro.',
     "The Nether's rock where the ice of the Frozen Spires has gone right into it."),
    ('glowing_ice', 'Gelo com luz por dentro, do miolo dos espinhos gigantes. Só sai inteiro com Toque Suave.',
     'Ice with light in it, from the heart of the giant spikes. It only comes whole with Silk Touch.'),
):
    DATA[(I, _id)] = (_pt, _en, [('1.95.0', 'Chegou com os Espinhos Congelados.', 'Came with the Frozen Spires.')])

# 1.96.0: the colossal dragons and the Frozen Bastion
DATA[(C, 'colossal_ice_dragon')] = (
    'O que um dragão de neve domado vira com um Coração Colossal: uns dezesseis blocos do focinho à ponta da cauda. O dono (e mais um atrás) sobe nas costas dele e voa: pular alça voo e sobe, W vai para onde se olha, atacar sopra gelo. Agachado e de mão vazia, o dono abre o painel com o nome e a ordem de ficar ou vir junto.',
    'What a tame snow dragon becomes with a Colossal Heart: some sixteen blocks from the snout to the tip of the tail. Its owner (and one more behind) climbs on its back and flies: jumping takes wing and rises, W goes where one looks, attacking breathes ice. Crouching, empty-handed, its owner opens the panel with its name and the order to stay or come along.',
    [('1.96.0', 'Chegou com o Coração Colossal.', 'Came with the Colossal Heart.'),
     ('1.97.0', 'Ficou menor: de vinte e seis blocos de comprimento para dezesseis.', 'Smaller now: sixteen blocks long rather than twenty-six.')])
DATA[(C, 'colossal_red_dragon')] = (
    'O que um dragão vermelho domado vira com um Coração Colossal. Tem o tamanho e o jeito do de gelo, mas sopra fogo, que queima quem estiver em volta de onde acerta, sem quebrar nem incendiar blocos.',
    'What a tame red dragon becomes with a Colossal Heart. It has the size and the ways of the ice one, but breathes fire, which burns whoever is round where it hits and neither breaks nor lights any block.',
    [('1.96.0', 'Chegou com o Coração Colossal.', 'Came with the Colossal Heart.'),
     ('1.97.0', 'Ficou menor: de vinte e seis blocos de comprimento para dezesseis.', 'Smaller now: sixteen blocks long rather than twenty-six.')])
# 1.98.0: the Dune Guardian redone, its great pyramid, the young dragons dance
DATA[(C, 'dune_guardian')][2].append(('1.98.0', 'Refeito por inteiro: modelo novo com rosto que muda de expressão e olhos que seguem você, golpes novos com efeitos e sons próprios, e uma pirâmide gigante no lugar do santuário.',
                                      'Remade from scratch: a new model whose face changes and whose eyes follow you, new moves with effects and sounds of their own, and a giant pyramid in place of the sanctuary.'))
for _id in ('sand_seal',):
    DATA[(I, _id)][2].append(('1.98.0', 'Agora fica na Pirâmide do Sol, uma pirâmide gigante no deserto.', 'Now in the Pyramid of the Sun, a giant pyramid in the desert.'))
for _id in ('red_dragon', 'snow_dragon'):
    DATA[(C, _id)][2].append(('1.98.0', 'Dança com a música de blocos musicais e toca-discos por perto.', 'Dances to the music of note blocks and jukeboxes near it.'))
DATA[(I, 'colossal_heart')] = (
    'Use num dragão domado, num lugar aberto, e ele cresce: vira colossal, com o mesmo nome e o mesmo dono. Há sempre um no tesouro do Bastião Gelado; também se faz com estrela do Nether, gelo azul e blocos de magma. Um dragão colossal que morre deixa o dele.',
    'Use it on a tame dragon somewhere open, and it grows up: it becomes colossal, with the same name and the same owner. There is always one in the treasure of the Frozen Bastion; it is also made of a nether star, blue ice and magma blocks. A colossal dragon that dies leaves its own.',
    [('1.96.0', 'Chegou com os dragões colossais.', 'Came with the colossal dragons.')])
DATA[(I, 'frozen_bricks')] = (
    'Tijolos de Netherrack Congelada, das paredes do Bastião Gelado.',
    'Bricks of Frozen Netherrack, from the walls of the Frozen Bastion.',
    [('1.96.0', 'Chegaram com o Bastião Gelado.', 'Came with the Frozen Bastion.')])

# 1.99.0: the guardian on her throne, the size of a player; the blocks of her pyramid
DATA[(C, 'dune_guardian')][2].append(('1.99.0', 'Modelo e animações refeitos pela folha original, agora do tamanho de um jogador. Espera sentada no trono de uma pirâmide maior (não há mais altar), desce dele numa cutscene e ganhou uma barra de vida própria.',
                                      'Model and animations redone after the original sheet, now as tall as a player. Waits seated on the throne of a larger pyramid (there is no altar any more), comes down from it in a cutscene and got a health bar of its own.'))
DATA[(I, 'dune_core')][2].append(('1.99.0', 'O altar saiu: agora a revanche se pede no trono vazio.', 'The altar is gone: a rematch is now asked for at the empty throne.'))
DATA[(I, 'sand_seal')][2].append(('1.99.0', 'Textura nova: um escaravelho sob o sol, com luz correndo em volta.', 'New texture: a scarab under the sun, light running round it.'))
DATA[(I, 'sun_throne')] = (
    'O trono do grande salão da Pirâmide do Sol. A Guardiã das Areias dorme nele até alguém entrar.',
    'The throne in the great hall of the Pyramid of the Sun. The Dune Guardian sleeps on it until someone walks in.',
    [('1.99.0', 'Chegou no lugar do Altar das Dunas.', 'Came in place of the Dune Altar.')])
for _id, _pt, _en in (
    ('dune_bricks', 'Tijolos claros, das paredes da Pirâmide do Sol. Feitos de arenito cortado.', 'Pale bricks from the walls of the Pyramid of the Sun. Made of cut sandstone.'),
    ('dune_glyphs', 'Uma faixa de hieróglifos entre dois filetes de ouro. Há quatro desenhos, escolhidos conforme o lugar.', 'A band of hieroglyphs between two lines of gold. There are four designs, picked by where it stands.'),
    ('dune_trim', 'Um friso de pétalas de lótus, turquesa e lápis-lazúli.', 'A frieze of lotus petals, turquoise and lapis lazuli.'),
    ('dune_tile', 'Um ladrilho com uma estrela turquesa em ouro.', 'A tile with a turquoise star set in gold.'),
    ('dune_pillar', 'Um feixe de juncos de pedra, preso com ouro e turquesa. Gira como os troncos.', 'A bundle of stone reeds, bound with gold and turquoise. It turns like logs do.'),
    ('dune_lamp', 'Um disco do sol que ilumina como uma pedra luminosa.', 'A disc of the sun that gives as much light as glowstone.'),
):
    DATA[(I, _id)] = (_pt, _en, [('1.99.0', 'Chegou com a nova Pirâmide do Sol.', 'Came with the new Pyramid of the Sun.')])

DATA[(I, 'adventure_book')] = (
    'Um livro de couro com cantos de ouro que reúne tudo: missões, bestiário com desenhos a tinta, itens, magias, implantes e a alma. Cada um ganha o seu ao entrar num mundo pela primeira vez; outro se faz com um livro, uma pepita de ouro e uma pena.',
    'A leather book with golden corners that gathers everything: missions, a bestiary with ink drawings, items, spells, implants and the soul. Everyone gets one on first joining a world; another is made of a book, a gold nugget and a feather.',
    [('1.99.0', 'Chegou no lugar do menu da tecla F6.', 'Came in place of the menu of key F6.')])
DATA[(I, 'magic_book')][2].append(('1.99.0', 'As magias agora ficam no Livro de Aventuras.', 'The spells are now in the Adventure Book.'))
# the combat mode and the vampire race left in 1.99.0, and what came with them
for _id in ('longsword', 'greatsword', 'spear', 'daggers', 'vampire_blood'):
    del DATA[(I, _id)]

# 1.100.0: the guardian fights once; the agent and his base redone
DATA[(C, 'dune_guardian')][2].append(('1.100.0', 'Areia voa em volta dela. Derrotada, não volta mais, e só então os blocos da pirâmide podem ser quebrados.',
                                      'Sand flies around her. Once defeated she no longer comes back, and only then can the blocks of the pyramid be broken.'))
DATA[(I, 'dune_core')][2].append(('1.100.0', 'Não chama mais a Guardiã de volta: não há mais revanche.', 'No longer calls the Guardian back: there are no rematches any more.'))
DATA[(I, 'sun_throne')][2].append(('1.100.0', 'Não aceita mais o Núcleo das Dunas.', 'No longer takes the Dune Core.'))
DATA[(C, 'agent_b75')][2].append(('1.100.0', 'Refeito pela folha original: modelo, animações, luzes e barra de vida novos; dois golpes novos (onda de choque e varredura de laser) e uma base militar no lugar do acampamento.',
                                  'Redone after the original sheet: a new model, animations, lights and health bar; two new attacks (a shock wave and a laser sweep) and a military base in place of the camp.'))
for _id, _pt, _en in (
    ('b75_plating', 'Chapas de aço rebitadas, das paredes da base do Agente B-75.', "Riveted steel plates, from the walls of Agent B-75's base."),
    ('b75_tiles', 'Um piso de aço com ranhuras, da base do Agente B-75.', "A grooved steel floor, from Agent B-75's base."),
    ('b75_hazard', 'Uma chapa com listras amarelas e pretas de perigo.', 'A plate with yellow and black hazard stripes.'),
    ('b75_circuit', 'Um painel de circuitos vermelhos que pulsam e iluminam quase como uma tocha.', 'A panel of red circuits that pulse and give about as much light as a torch.'),
    ('b75_pillar', 'Um feixe de canos de aço com anéis e luzinhas vermelhas. Gira como os troncos.', 'A bundle of steel pipes with rings and small red lights. It turns like logs do.'),
):
    DATA[(I, _id)] = (_pt, _en, [('1.100.0', 'Chegou com a nova base do Agente B-75.', "Came with Agent B-75's new base.")])

# 1.101.0: the Flesh Brute, the two of the spirit's night, and the plants
DATA[(C, 'flesh_brute')] = (
    'O que um Rato de Carne vira depois de comer dez criaturas: um gigante de carne e ossos expostos. Golpeia duas vezes com as garras, salta em quem está longe e se cura a cada presa. Caça tudo o que vive, menos os seus.',
    'What a Flesh Rat becomes after eating ten creatures: a giant of flesh and bare bones. It claws twice, leaps on whoever is far off and heals with each prey. It hunts all that lives but its own.',
    [('1.101.0', 'Chegou como a última forma do Rato de Carne (220 de vida, 18 de dano).', "Came as the Flesh Rat's last form (220 health, 18 damage).")])
DATA[(C, 'hollow_stalker')] = (
    'Um monstro de crânio de veado que sai à noite na Dimensão Espiritual. Dilacera de perto com as garras, e o seu grito escurece a vista e deixa os passos lentos. Os que a noite traz somem quando o dia chega.',
    'A monster with a deer\'s skull that comes out at night in the Spirit Dimension. It tears with its claws up close, and its scream darkens the eyes and slows the feet. Those the night brings are gone when the day comes.',
    [('1.101.0', 'Chegou à noite da Dimensão Espiritual (70 de vida, 11 de dano).', 'Came to the night of the Spirit Dimension (70 health, 11 damage).')])
DATA[(C, 'hollow_deer')] = (
    'Um veado negro com a cabeça de osso, da noite da Dimensão Espiritual. De longe ele raspa o chão e investe em linha reta: saia da frente. De perto usa os chifres e os cascos.',
    'A black deer with a head of bone, from the night of the Spirit Dimension. From afar it scrapes the ground and charges in a straight line: step aside. Up close it uses its antlers and hooves.',
    [('1.101.0', 'Chegou à noite da Dimensão Espiritual (55 de vida, 9 de dano).', 'Came to the night of the Spirit Dimension (55 health, 9 damage).')])
DATA[(C, 'flesh_rat')][2].append(('1.101.0', 'Incha a cada presa e, na décima, vira o Bruto de Carne.', 'Swells with each prey and, at the tenth, becomes the Flesh Brute.'))
DATA[(C, 'colossal_ice_dragon')][2].append(('1.101.0', 'O fogo sai da boca em qualquer pose. Domado, só ataca quem o dono atacou ou quem atacou o dono.', 'Its breath leaves its mouth in every pose. Tame, it only attacks those its owner struck or who struck its owner.'))
DATA[(C, 'colossal_red_dragon')][2].append(('1.101.0', 'O fogo sai da boca em qualquer pose. Domado, só ataca quem o dono atacou ou quem atacou o dono.', 'Its breath leaves its mouth in every pose. Tame, it only attacks those its owner struck or who struck its owner.'))
DATA[(I, 'adventure_book')][2].append(('1.101.0', 'Ícone redesenhado.', 'Its icon was redrawn.'))
for _id, _pt, _en, _npt, _nen in (
    ('low_grass', 'Uma grama que mal passa do tornozelo. Cresce nos campos e florestas; com farinha de osso vira grama comum.', 'Grass that hardly comes over the ankle. It grows in fields and forests; bone meal makes common grass of it.', 'Chegou aos campos e florestas.', 'Came to the fields and forests.'),
    ('banana_stem', 'O tronco macio da bananeira. Cortado embaixo, a planta inteira cai.', 'The soft stem of the banana plant. Cut at the foot, the whole plant falls.', 'Chegou com as bananeiras.', 'Came with the banana plants.'),
    ('banana_sapling', 'Cai das folhas da bananeira. Plante em terra ou areia: cresce sozinha ou com farinha de osso e dá cachos para sempre.', 'Falls from the leaves of the banana plant. Plant it in earth or sand: it grows by itself or with bone meal and bears bunches for ever.', 'Chegou com as bananeiras.', 'Came with the banana plants.'),
    ('banana', 'Fruta rápida de comer. Colha com o botão direito nos cachos amarelos das bananeiras, nas selvas; o cacho volta a crescer.', 'A fruit quickly eaten. Pick it with a right click from the yellow bunches of banana plants, in jungles; the bunch grows again.', 'Chegou com as bananeiras.', 'Came with the banana plants.'),
    ('pineapple', 'Dá para comer ou plantar em terra, areia ou solo arado. Maduro, colha com o botão direito e o pé dá outro. Nasce nas selvas.', 'It can be eaten, or planted in earth, sand or tilled soil. When ripe, pick it with a right click and the plant bears another. It grows in jungles.', 'Chegou às selvas.', 'Came to the jungles.'),
):
    DATA[(I, _id)] = (_pt, _en, [('1.101.0', _npt, _nen)])

# 1.102.0: the violet caves, the Soul Bench and the Vesperite; the mage's new attire, the wings, the book
V = '1.102.0'
_CAVE = ('Chegou com as Cavernas Exuberantes Violeta.', 'Came with the Violet Lush Caves.')
for _id, _pt, _en, _npt, _nen in (
    ('violet_moss_block', 'Musgo violeta das Cavernas Exuberantes Violeta, nas Terras do Lar. Com farinha de osso se espalha pela pedra e faz brotar as plantas da caverna.', 'Violet moss of the Violet Lush Caves, in the Hearthlands. Bone meal spreads it over stone and makes the cave\'s plants sprout.', *_CAVE),
    ('violet_moss_carpet', 'Uma camada fina de musgo violeta.', 'A thin layer of violet moss.', *_CAVE),
    ('violet_azalea', 'Arbusto das cavernas violeta. Com farinha de osso vira árvore.', 'A bush of the violet caves. Bone meal makes a tree of it.', *_CAVE),
    ('flowering_violet_azalea', 'A azaleia violeta em flor. Com farinha de osso vira árvore.', 'The violet azalea in bloom. Bone meal makes a tree of it.', *_CAVE),
    ('violet_azalea_leaves', 'As folhas da azaleia violeta.', 'The leaves of the violet azalea.', *_CAVE),
    ('flowering_violet_azalea_leaves', 'As folhas da azaleia violeta, com flores.', 'The leaves of the violet azalea, in bloom.', *_CAVE),
    ('violet_spore_blossom', 'Uma flor do teto das cavernas violeta, que solta esporos brilhantes.', 'A flower from the ceilings of the violet caves, shedding glowing spores.', *_CAVE),
    ('violet_big_dripleaf', 'Uma folha larga que aguenta o seu peso por um instante e depois se dobra.', 'A broad leaf that bears your weight for a moment and then bends.', *_CAVE),
    ('violet_small_dripleaf', 'Cresce perto da água; com farinha de osso vira a grande.', 'Grows near water; bone meal makes the big one of it.', *_CAVE),
    ('violet_glow_berries', 'Bagas que brilham no teto das cavernas violeta. São venenosas: comê-las envenena por 5 segundos, e de vez em quando uma delas pinga uma gota que envenena por 2,5 segundos quem está embaixo.',
     'Berries that glow on the ceilings of the violet caves. They are poisonous: eating them poisons for 5 seconds, and now and then one lets fall a drop that poisons whoever is under it for 2.5 seconds.', *_CAVE),
    ('vesperite_ore', 'O minério da Vesperita, raro como o diamante. Só existe no fundo das Cavernas Exuberantes Violeta; pede uma picareta de ferro.', 'Vesperite\'s ore, as rare as diamond. It is only found deep in the Violet Lush Caves; it takes an iron pickaxe.', *_CAVE),
    ('deepslate_vesperite_ore', 'O minério da Vesperita na ardósia profunda.', 'Vesperite\'s ore in deepslate.', *_CAVE),
    ('vesperite', 'Uma barra de metal roxo com um fio ciano dentro. Sai da Vesperita Bruta, na fornalha ou no alto-forno. Vai na Espada de Vesperita, na Fada e nas Asas de Morcego.', 'A bar of violet metal with a cyan thread in it. It is made of Raw Vesperite, in a furnace or a blast furnace. It goes into the Vesperite Sword, the Fairy and the Bat Wings.', *_CAVE),
    ('soul_bench', 'Coloque quatro num quadrado de 2 por 2 e elas viram uma só bancada. Não tem tela: clique com o botão direito para pôr um item em cada canto e no círculo do meio para pegar o que foi feito. As receitas estão no Livro de Aventuras, e olhando para ela você vê quanto há em cada canto e o que falta.',
     'Set four in a square of 2 by 2 and they become one bench. It has no screen: right-click to lay an item on each corner, and on the circle in the middle to take what was made. Its recipes are in the Adventure Book, and looking at it shows how much lies on each corner and what is missing.', 'Chegou como a bancada da Espada de Vesperita.', 'Came as the bench of the Vesperite Sword.'),
    ('vesperite_sword', 'Uma espada de prata com a lâmina de Vesperita, feita na Bancada das Almas. O botão direito na hora do golpe apara e anula o dano. Caindo rente a uma parede, segure o botão direito para fincar a lâmina e descer devagar. Golpes seguidos formam uma sequência de três cortes.',
     'A silver sword with a blade of Vesperite, made on the Soul Bench. A right click as a blow falls parries it and undoes its harm. Falling along a wall, hold right click to drive the blade in and come down slowly. Blows one after another make a chain of three cuts.', 'Chegou com a Bancada das Almas.', 'Came with the Soul Bench.'),
):
    DATA[(I, _id)] = (_pt, _en, [(V, _npt, _nen)])


def told(kind, id_, pt, en):
    DATA[(kind, id_)][2].append((V, pt, en))


told(I, 'sentinel_shield', 'O Guardião do Portal não o deixa mais cair.', 'The Portal Guardian no longer drops it.')
told(C, 'stone_sentinel', 'Não deixa mais cair o seu escudo.', 'No longer drops its shield.')
told(C, 'little_angel', 'A Pena Celestial, que o chamava, saiu do jogo: agora ele só aparece no seu palácio.', 'The Celestial Feather, which called him, left the game: he is now only met in his palace.')
told(C, 'hollow_stalker', 'Perdeu o anel de fogo e não aparece mais translúcido: à noite, na Dimensão Espiritual, é de carne e osso.', 'Lost its ring of fire and is no longer see-through: at night, in the Spirit Dimension, it is flesh and bone.')
told(C, 'hollow_deer', 'Não aparece mais translúcido: à noite, na Dimensão Espiritual, é de carne e osso.', 'No longer see-through: at night, in the Spirit Dimension, it is flesh and bone.')
for _id in ('archmage_hat', 'archmage_robe', 'archmage_trousers', 'archmage_boots'):
    told(I, _id, 'Traje refeito no Blockbench: capuz, manto vermelho com ouro, ombreiras e capa.', 'The attire was remade in Blockbench: a hood, a red robe with gold, shoulder guards and a cape.')
told(I, 'bat_wings', 'Asas novas, que se fecham como um manto sem atravessar o corpo, com fitas de luz nas pontas ao planar. Agora pedem Vesperita.', 'New wings, which close like a cloak without crossing the body, with ribbons of light from their tips in a glide. They now take Vesperite.')
told(I, 'fairy', 'Agora pede Vesperita.', 'Now takes Vesperite.')
told(I, 'adventure_book', 'Ícone novo em 32 por 32, com o olho da capa.', 'A new icon, 32 by 32, with the eye of its cover.')
told(I, 'rebirth_core', 'Recarrega por 5 minutos depois de cada renascimento.', 'Recharges for 5 minutes after each rebirth.')

# 1.103.0: Vesperite a metal; the bench after Marco's sheet, its chapter and its panel; the sword's three blows
V = '1.103.0'
DATA[(I, 'raw_vesperite')] = ('A Vesperita como sai do minério. Aqueça na fornalha ou no alto-forno para virar uma barra.', 'Vesperite as it comes out of the ore. Heat it in a furnace or a blast furnace to make a bar.',
                              [(V, 'Agora é isto que o minério solta.', 'This is now what the ore gives.')])
told(I, 'vesperite', 'De gema virou barra: agora é fundida da Vesperita Bruta.', 'From a gem it became a bar: it is now smelted from Raw Vesperite.')
for _id in ('vesperite_ore', 'deepslate_vesperite_ore'):
    told(I, _id, 'Textura nova, de metal, e agora solta Vesperita Bruta.', 'A new texture, of metal, and it now gives Raw Vesperite.')
told(I, 'soul_bench', 'Visual refeito pela folha de referência, com luzes e almas. Mostra na tela quanto há em cada canto, e tem um capítulo no Livro de Aventuras.',
     'Remade after its reference sheet, with lights and souls. It shows on screen how much lies on each corner, and has a chapter in the Adventure Book.')
told(I, 'vesperite_sword', 'Guarda própria com as duas mãos, três golpes em sequência e cortes de luz. Agora pede barras de Vesperita.', 'A guard of its own with both hands, three blows in a chain and cuts of light. Now takes Vesperite Ingots.')
told(I, 'archmage_robe', 'A gola e as ombreiras desceram: não atravessam mais o pescoço.', 'The collar and the shoulder guards sit lower: they no longer cross the neck.')
told(I, 'adventure_book', 'Ganhou o capítulo da Bancada das Almas, e a página de um item mostra também o que se faz na fornalha.', 'It gained the chapter of the Soul Bench, and an item\'s page also shows what a furnace makes.')

# 1.104.0: the Crimson Eden and the rift to it; the surgery chair, the Ancient Blade, the banana plants, the guardian's voice
V = '1.104.0'
for _id, _pt, _en in (
    ('blushwood_log', 'Tronco das árvores vermelhas do Éden Rubro.', "Log of the Crimson Eden's red trees."),
    ('stripped_blushwood_log', 'O tronco de Pau-rubro sem casca, rosado e liso.', 'The blushwood log without its bark, rosy and smooth.'),
    ('blushwood_wood', 'Casca de Pau-rubro em todos os lados.', 'Blushwood bark on every side.'),
    ('stripped_blushwood_wood', 'Madeira de Pau-rubro lisa em todos os lados.', 'Smooth blushwood on every side.'),
    ('blushwood_planks', 'Tábuas cor de coral, feitas do tronco ou do Talo de Cogumelo-véu.', 'Coral planks, made from the log or from Veilcap Stem.'),
    ('blushwood_stairs', 'Escadas de madeira coral.', 'Stairs of coral wood.'),
    ('blushwood_slab', 'Meio bloco de madeira coral.', 'Half a block of coral wood.'),
    ('blushwood_fence', 'Cerca de madeira coral.', 'A fence of coral wood.'),
    ('blushwood_fence_gate', 'Portão para a cerca de Pau-rubro.', 'A gate for the blushwood fence.'),
    ('blushwood_door', 'Porta com uma janela redonda.', 'A door with a round window.'),
    ('blushwood_trapdoor', 'Alçapão vazado, com uma cruz no meio.', 'An open trapdoor with a cross in the middle.'),
    ('blushwood_button', 'Botão de madeira coral.', 'A button of coral wood.'),
    ('blushwood_pressure_plate', 'Dá sinal quando algo pisa nela.', 'Gives a signal when something steps on it.'),
    ('blushwood_leaves', 'Folhas de um vermelho claro.', 'Leaves of a light red.'),
    ('flowering_blushwood_leaves', 'Folhas vermelhas com flores cor de creme.', 'Red leaves with cream blossoms.'),
    ('blushwood_sapling', 'Vira um Pau-rubro; quatro juntas viram um gigante.', 'Grows into a blushwood; four together grow a giant.'),
    ('blushwood_petals', 'Flores caídas que cobrem o chão.', 'Fallen blossoms that cover the ground.'),
    ('veilcap_stem', 'O tronco pálido dos cogumelos gigantes do Bosque dos Véus; rende tábuas.', "The pale trunk of the Veil Grove's giant mushrooms; it yields planks."),
    ('veilcap_block', 'O chapéu coral dos cogumelos gigantes, com pintas claras.', "The giant mushrooms' coral cap, with pale spots."),
    ('veilcap', 'Pequeno, mas cresce até virar um cogumelo gigante.', 'Small, but it grows into a giant mushroom.'),
    ('blush_veil', 'Cipó claro que cresce para baixo e pode ser escalado.', 'A pale vine that grows downwards and can be climbed.'),
    ('lume', 'Fruto que brilha como uma lanterna, no chão ou pendurado.', 'A fruit that shines like a lantern, standing or hanging.'),
    ('dawnstone', 'A pedra pálida de que o Éden Rubro é feito.', 'The pale stone the Crimson Eden is made of.'),
    ('dawnstone_bricks', 'Tijolos claros e rosados de Pedra Aurora.', 'Light, rosy bricks of Dawnstone.'),
    ('dawnstone_brick_stairs', 'Escadas de tijolos claros.', 'Stairs of pale bricks.'),
    ('dawnstone_brick_slab', 'Meio bloco de tijolos claros.', 'Half a block of pale bricks.'),
    ('dawnstone_brick_wall', 'Muro de tijolos claros.', 'A wall of pale bricks.'),
    ('blush_turf', 'Relva coral sobre pedra; só sai inteira com Toque Suave.', 'Coral turf on stone; only Silk Touch takes it whole.'),
    ('blush_sand', 'Areia clara das praias do Éden Rubro; cai como a comum.', "Light sand of the Crimson Eden's shores; it falls like any sand."),
    ('blush_grass', 'Capim vermelho-claro; farinha de osso o faz crescer.', 'Light red grass; bone meal makes it taller.'),
    ('tall_blush_grass', 'Capim de dois blocos com espigas claras.', 'Two-block grass with pale ears.'),
    ('coral_star', 'Flor em forma de estrela que vira corante rosa.', 'A star-shaped flower that makes pink dye.'),
    ('dawn_bell', 'Flor de sinos claros que vira corante branco.', 'A flower of pale bells that makes white dye.'),
    ('blush_reed', "Junco da beira d'água, com o pé na areia ou na água rasa.", 'A waterside reed, its foot in sand or shallow water.'),
    ('blush_lily', 'Folha com uma flor clara que flutua na água.', 'A pad with a pale flower that floats on water.'),
):
    DATA[(I, _id)] = (_pt, _en, [(V, 'Chegou com o Éden Rubro.', 'Came with the Crimson Eden.')])
for _id, _pt, _en in (
    ('rift_rock', 'A rocha vermelho-clara das paredes da Fenda Rubra, o buraco de luz dos Bosques de Bétulas Violeta que leva ao Éden Rubro.', 'The light red rock of the walls of the Crimson Rift, the hole of light in the Violet Birch Forests that leads to the Crimson Eden.'),
    ('veined_rift_rock', 'Rocha da Fenda com veios que brilham.', 'Rift rock with veins that glow.'),
):
    DATA[(I, _id)] = (_pt, _en, [(V, 'Chegou com a Fenda Rubra.', 'Came with the Crimson Rift.')])
DATA[(I, 'surgery_table')] = (
    'Uma cadeira de cirurgia com dois braços robóticos. Clique nela para sentar e abrir a cirurgia: clique num implante ou arraste-o até o corpo para instalar, e segure o clique num instalado para tirar (um por parte do corpo). O primeiro implante faz de você um Ciber-humano.',
    'A surgery chair with two robotic arms. Click it to sit down and open the surgery: click an implant or drag it onto the body to install it, and hold the click on an installed one to take it out (one per part of the body). The first implant makes you a Cyber-human.',
    DATA[(I, 'surgery_table')][2])
told(I, 'surgery_table', 'Modelo novo pela folha de referência: cadeira de couro com braços que se mexem e operam. Agora você senta nela, e o menu é outro, com o corpo ligado às partes por linhas de luz.',
     'A new model after its reference sheet: a leather chair whose arms move and operate. You now sit in it, and its menu is another, the body joined to its parts by lines of light.')
told(C, 'ancient_blade', 'Modelo novo: lâmina de cristal com gravuras douradas, fitas de luz e pequenas espadas espectrais em volta. A barra de vida também é outra, com um medalhão e fogo por dentro.',
     'A new model: a crystal blade with golden engravings, ribbons of light and small spectral swords about it. Its health bar is another as well, with a medallion and fire inside.')
told(C, 'dune_guardian', 'Sons novos para cada golpe, passo e estado dela, feitos com gravações do próprio jogo.', 'New sounds for each blow, step and state, made with the game\'s own recordings.')
for _id in ('banana_stem', 'banana_sapling', 'banana'):
    told(I, _id, 'Bananeiras refeitas: caule de bainhas, folhas arqueadas e rasgadas, cachos com o coração roxo e várias alturas. Agora só nascem nas selvas.',
         'Banana plants remade: a stem of sheaths, arched and torn leaves, bunches with their purple heart and several heights. They now only grow in jungles.')
told(I, 'pineapple', 'Agora só nasce nas selvas.', 'Now only grows in jungles.')

V = '1.105.0'
for _id, _pt, _en in (
    ('emberwood_log', 'Tronco escuro rachado por veios que brilham, das árvores do Brejo em Brasa.', 'A dark log cracked by veins that glow, from the trees of the Ember Fen.'),
    ('stripped_emberwood_log', 'O tronco de Pau-brasa sem casca, vermelho e liso.', 'The emberwood log without its bark, red and smooth.'),
    ('emberwood_wood', 'Casca de Pau-brasa em todos os lados.', 'Emberwood bark on every side.'),
    ('stripped_emberwood_wood', 'Madeira de Pau-brasa lisa em todos os lados.', 'Smooth emberwood on every side.'),
    ('emberwood_planks', 'Tábuas de um vermelho fechado.', 'Planks of a deep red.'),
    ('emberwood_stairs', 'Escadas de madeira vermelho-escura.', 'Stairs of dark red wood.'),
    ('emberwood_slab', 'Meio bloco de madeira vermelho-escura.', 'Half a block of dark red wood.'),
    ('emberwood_fence', 'Cerca de madeira vermelho-escura.', 'A fence of dark red wood.'),
    ('emberwood_fence_gate', 'Portão para a cerca de Pau-brasa.', 'A gate for the emberwood fence.'),
    ('emberwood_door', 'Porta de madeira vermelho-escura.', 'A door of dark red wood.'),
    ('emberwood_trapdoor', 'Alçapão de madeira vermelho-escura.', 'A trapdoor of dark red wood.'),
    ('emberwood_button', 'Botão de madeira vermelho-escura.', 'A button of dark red wood.'),
    ('emberwood_pressure_plate', 'Dá sinal quando algo pisa nela.', 'Gives a signal when something steps on it.'),
    ('emberwood_leaves', 'Folhas da cor do fogo.', 'Leaves the colour of fire.'),
    ('emberwood_sapling', 'Vira um Pau-brasa.', 'Grows into an emberwood.'),
    ('emberstone', 'A rocha escura e quente debaixo do Brejo em Brasa.', 'The dark, warm rock under the Ember Fen.'),
    ('veined_emberstone', 'Rocha com veios acesos. Debaixo da água, solta bolhas que empurram para cima.', 'Rock with burning veins. Under water it lets out bubbles that push upwards.'),
    ('ember_turf', 'Relva vermelha sobre rocha; só sai inteira com Toque Suave.', 'Red turf on rock; only Silk Touch takes it whole.'),
    ('ember_mud', 'Lama do fundo e das margens do brejo.', "Mud of the fen's beds and banks."),
    ('ember_grass', 'Capim vermelho com pontas claras.', 'Red grass with pale tips.'),
    ('ember_bloom', 'Flor que brilha um pouco no escuro.', 'A flower that glows a little in the dark.'),
    ('rose_crystal_block', 'O cristal maciço de onde crescem os Cristais Rosados, nas cavernas do Éden Rubro.', 'The solid crystal Rose Crystals grow from, in the caves of the Crimson Eden.'),
    ('rose_crystal_cluster', 'Um punhado de cristais que iluminam as cavernas do Éden Rubro.', 'A handful of crystals that light the caves of the Crimson Eden.'),
    ('dawnstone_coal_ore', 'Carvão na Pedra Aurora, debaixo do Éden Rubro.', 'Coal in Dawnstone, under the Crimson Eden.'),
    ('dawnstone_iron_ore', 'Ferro na Pedra Aurora, debaixo do Éden Rubro.', 'Iron in Dawnstone, under the Crimson Eden.'),
    ('dawnstone_gold_ore', 'Ouro na Pedra Aurora, debaixo do Éden Rubro.', 'Gold in Dawnstone, under the Crimson Eden.'),
    ('dawnstone_diamond_ore', 'Diamante na Pedra Aurora, no fundo do Éden Rubro.', 'Diamond in Dawnstone, deep under the Crimson Eden.'),
):
    DATA[(I, _id)] = (_pt, _en, [(V, 'Chegou com o Brejo em Brasa e as cavernas do Éden Rubro.', 'Came with the Ember Fen and the caves of the Crimson Eden.')])
DATA[(C, 'crocodile')] = (
    'Vive em pântanos, manguezais e rios, e nos lagos das selvas e savanas. Na água só aparecem os olhos e as costas; na margem, toma sol de boca aberta. Morde quem chega perto demais ou nada perto dele, e na água segura a presa e gira com ela. Não vai longe da água: fugir para terra firme funciona.',
    'Lives in swamps, mangroves and rivers, and in the lakes of jungles and savannas. In the water only its eyes and back show; on the bank it basks with its jaws open. It bites whoever comes too near or swims by it, and in the water it holds its prey and rolls. It does not go far from water: running inland works.',
    [(V, 'Apareceu nos lagos e pântanos.', 'Came to the lakes and swamps.')])
DATA[(C, 'crimson_crocodile')] = (
    'O crocodilo vermelho do Brejo em Brasa, no Éden Rubro. Maior e mais forte que o comum, vive na água fervente sem se queimar e cospe fogo em quem está longe da sua mordida. Resistência ao Fogo protege do sopro, não dos dentes.',
    'The red crocodile of the Ember Fen, in the Crimson Eden. Larger and stronger than the common one, it lives in boiling water unharmed and breathes fire at whoever is out of reach of its bite. Fire Resistance guards against its breath, not its teeth.',
    [(V, 'Apareceu no Brejo em Brasa.', 'Came to the Ember Fen.')])
DATA[(I, 'dawnstone')] = ('A pedra pálida de que é feito o Éden Rubro, o mundo que fica dentro da terra.', 'The pale stone the Crimson Eden, the world inside the earth, is made of.', DATA[(I, 'dawnstone')][2])
DATA[(I, 'rift_rock')] = ('A rocha vermelho-clara das paredes da Fenda Rubra, o buraco de luz dos Bosques de Bétulas Violeta que desce até o Éden Rubro, dentro da terra.', 'The light red rock of the walls of the Crimson Rift, the hole of light in the Violet Birch Forests that goes down to the Crimson Eden, inside the earth.', DATA[(I, 'rift_rock')][2])
told(I, 'adventure_book', 'Novo capítulo: Conquistas, com tudo o que já foi feito no mod e o que falta fazer.', 'A new chapter: Deeds, with all that has been done in the mod and what is left to do.')

V = '1.106.0'
for _id, _pt, _en in (
    ('bunker_bricks', 'Blocos cinzentos grandes, das paredes do bunker de carne.', 'Large grey blocks, from the walls of the flesh bunker.'),
    ('bunker_brick_stairs', 'Escadas de Tijolos de Bunker.', 'Stairs of Bunker Bricks.'),
    ('bunker_brick_slab', 'Meio bloco de Tijolos de Bunker.', 'Half a block of Bunker Bricks.'),
    ('lab_tiles', 'Azulejos brancos dos pisos e paredes do bunker.', 'White tiles from the floors and walls of the bunker.'),
    ('tank_glass', 'O vidro do grande tanque. Não se quebra: só cede ao que cresce lá dentro.', 'The glass of the great tank. It cannot be broken: it only gives way to what grows inside.'),
    ('lab_lamp', 'Luz em tubo, para o teto ou a parede. Várias em linha formam um tubo só.', 'A tube of light, for a ceiling or a wall. Several in a row make one long tube.'),
    ('lab_console', 'Mesa de controle com uma tela acesa.', 'A control desk with a lit screen.'),
    ('lab_panel', 'Caixa de força para pendurar na parede.', 'A fuse box to hang on a wall.'),
    ('biohazard_barrel', 'Barril amarelo lacrado. Melhor não abrir.', 'A sealed yellow barrel. Better not opened.'),
    ('gas_cylinder', 'Cilindro verde de gás, de enfeite.', 'A green cylinder of gas, for looks.'),
    ('lab_chair', 'Cadeira de rodinhas dos laboratórios.', "A laboratory's chair on wheels."),
    ('lab_arm', 'Braço robótico que se pendura no teto.', 'A robotic arm that hangs from a ceiling.'),
    ('lab_cart', 'Carrinho com gavetas e um aparelho em cima.', 'A cart with drawers and a device on top.'),
    ('lab_pump', 'Bomba azul com um cano de metal.', 'A blue pump with a metal pipe.'),
    ('lab_cables', 'Cabos que correm pelo chão. Não atrapalham quem passa.', "Cables that run over the floor. They are in nobody's way."),
    ('lab_hazard', 'Listras amarelas e pretas: cuidado com o que há depois delas.', 'Yellow and black stripes: mind what is beyond them.'),
    ('blood_stain', 'Uma mancha no chão. Quanto mais fundo no bunker, mais delas.', 'A stain on the floor. The deeper in the bunker, the more of them.'),
):
    DATA[(I, _id)] = (_pt, _en, [(V, 'Chegou com o bunker de carne.', 'Came with the flesh bunker.')])
DATA[(I, 'flesh_tentacle')] = ('O que sobra do Amálgama de Carne depois que ele explode. Ainda se mexe. Por enquanto só se guarda: terá uso em outra atualização.',
                               'What is left of the Flesh Amalgam once it has burst. It still moves. For now it can only be kept: another update will find a use for it.', [(V, 'Cai do Amálgama de Carne.', 'Dropped by the Flesh Amalgam.')])
DATA[(I, 'rift_compass')] = ('Aponta para a Fenda Rubra mais próxima; dentro do Éden Rubro, para a fenda que leva de volta. Feita na Bancada das Almas com uma bússola, 1 Vesperita e 2 Almas.',
                             'Points to the nearest Crimson Rift; inside the Crimson Eden, to the rift that leads back. Made at the Soul Bench with a compass, 1 Vesperite and 2 Souls.', [(V, 'Primeira versão.', 'First version.')])
DATA[(I, 'hollow_earth_sheet')] = ('Uma folha escrita em letras que ninguém conhece, sobre o mundo que existe dentro da terra. Aparece nos baús do bunker de carne. Abra-a para ler; com paciência, dá para decifrar.',
                                   'A sheet written in letters nobody knows, about the world that lies inside the earth. Found in the chests of the flesh bunker. Open it to read; with patience it can be deciphered.', [(V, 'Primeira versão.', 'First version.')])
DATA[(C, 'flesh_amalgam')] = (
    'O chefe do bunker de carne. Espera no Tanque 0, no terceiro andar, ainda como rato, ao lado de três vacas; quando alguém entra na sala, ele as come, incha e explode o tanque. Cospe coágulos que cobrem a sua tela de sangue, estica um tentáculo de longe, varre a sala com outro e se joga no chão. Com pouca vida fica furioso e mais rápido. Dele saem Flesh Fish. Se você fugir, ele se cura.',
    "The flesh bunker's boss. It waits in Tank 0, on the third floor, still a rat, beside three cows; when someone enters the hall it eats them, swells and bursts the tank. It spits clots that cover your screen in blood, reaches out with a tentacle, sweeps the hall with another and throws itself on the floor. Low on life it rages and grows quicker. Flesh Fish come out of it. If you flee, it mends.",
    [(V, 'Apareceu no fundo do bunker de carne.', 'Came to the bottom of the flesh bunker.')])
told(I, 'bat_wings', 'Como são feitas, só planam. Para voar, desperte-as com 12 Vesperitas na Bancada das Almas: elas mudam de cor e guardam o nome e o desgaste.',
     'As they are made, they only glide. To fly, rouse them with 12 Vesperite at the Soul Bench: they change colour and keep their name and wear.')
told(I, 'vesperite_sword', 'Golpes e guarda refeitos, agora com o braço do jogador à mostra, e novos rastros de luz, faíscas e cortes.', "Its blows and guard redone, now with the player's arm in sight, and new trails of light, sparks and cuts.")
told(I, 'mystic_cauldron', 'Modelo e texturas novos.', 'A new model and textures.')
told(I, 'soul_bench', 'Não balança mais com o vento nos shaders, e a área de clique acompanha o modelo. Aprendeu a despertar as Asas de Morcego e a fazer a Bússola da Fenda.', 'No longer sways in the wind with shaders, and its outline follows the model. It learnt to rouse the Bat Wings and to make the Rift Compass.')
told(I, 'lab_keycard', 'Agora aparece no bunker de carne, que tomou o lugar do laboratório em terras novas.', 'Now found in the flesh bunker, which takes the place of the laboratory in new lands.')
for _id in ('flesh_fish', 'flesh_rat', 'flesh_brute'):
    told(C, _id, 'Agora vive também no bunker de carne, cada andar mais fundo com formas piores.', 'Now lives in the flesh bunker as well, in worse shapes the deeper its floors.')

V = '1.107.0'
for _id, _pt, _en in (
    ('stripped_goldwillow_log', 'O tronco de Salgueiro-dourado sem casca.', 'The goldwillow log without its bark.'),
    ('stripped_goldwillow_wood', 'Madeira lisa de Salgueiro-dourado em todos os lados.', 'Smooth goldwillow on every side.'),
    ('goldwillow_log', 'Tronco claro e torcido do Salgueiro-dourado.', 'A pale, twisted log of the goldwillow.'),
    ('goldwillow_wood', 'Casca de Salgueiro-dourado em todos os lados.', 'Goldwillow bark on every side.'),
    ('goldwillow_planks', 'Tábuas da cor do mel claro.', 'Planks the colour of pale honey.'),
    ('goldwillow_stairs', 'Escadas de madeira dourada.', 'Stairs of golden wood.'),
    ('goldwillow_slab', 'Meio bloco de madeira dourada.', 'Half a block of golden wood.'),
    ('goldwillow_fence', 'Cerca de madeira dourada.', 'A fence of golden wood.'),
    ('goldwillow_fence_gate', 'Portão para a cerca de Salgueiro-dourado.', 'A gate for the goldwillow fence.'),
    ('goldwillow_door', 'Porta de madeira dourada.', 'A door of golden wood.'),
    ('goldwillow_trapdoor', 'Alçapão de madeira dourada.', 'A trapdoor of golden wood.'),
    ('goldwillow_button', 'Botão de madeira dourada.', 'A button of golden wood.'),
    ('goldwillow_pressure_plate', 'Dá sinal quando algo pisa nela.', 'Gives a signal when something steps on it.'),
    ('goldwillow_leaves', 'Folhas douradas, de onde pendem cipós.', 'Golden leaves, from which vines hang.'),
    ('goldwillow_sapling', 'Vira um Salgueiro-dourado, com cipós que chegam ao chão.', 'Grows into a goldwillow, with vines down to the ground.'),
    ('golden_turf', 'Relva amarela sobre terra, o chão do Jardim Secreto. Espalha capim dourado com farinha de osso.', 'Yellow turf on earth, the ground of the Secret Garden. Bone meal spreads golden grass over it.'),
    ('golden_hedge', 'Folhagem cerrada, podada em muros: os labirintos do Jardim Secreto são feitos dela.', 'Dense foliage clipped into walls: the mazes of the Secret Garden are made of it.'),
    ('golden_grass', 'Capim amarelo do Jardim Secreto.', 'Yellow grass of the Secret Garden.'),
    ('tall_golden_grass', 'Capim amarelo de dois blocos.', 'Yellow grass two blocks high.'),
    ('sunpetal', 'Flor que parece um pequeno sol.', 'A flower like a small sun.'),
    ('honeybell', 'Campânulas brancas com cheiro de mel.', 'White bells that smell of honey.'),
    ('golden_petals', 'Pétalas amarelas caídas; até quatro punhados por bloco.', 'Fallen yellow petals; up to four handfuls to a block.'),
    ('golden_vine', 'Cipó que pende e cresce para baixo. Dá para subir por ele: é assim que se chega ao Jardim Secreto sem asas.', 'A vine that hangs and grows downwards. It can be climbed: that is how one reaches the Secret Garden without wings.'),
    ('golden_ivy', 'Hera amarela, que cobre paredes e serve de escada.', 'Yellow ivy that covers walls and can be climbed.'),
    ('golden_lily', 'Nenúfar amarelo, dos lagos do Jardim Secreto.', 'A yellow lily pad, from the ponds of the Secret Garden.'),
):
    DATA[(I, _id)] = (_pt, _en, [(V, 'Chegou com o Jardim Secreto, a ilha que flutua sobre o oceano do Éden Rubro.', 'Came with the Secret Garden, the island that floats over the ocean of the Crimson Eden.')])
for _id, _pt, _en in (
    ('rose_kelp', 'Alga que cresce em florestas altas no oceano do Éden Rubro.', 'Kelp that grows in tall forests in the ocean of the Crimson Eden.'),
    ('blush_seagrass', 'Capim vermelho do fundo do mar.', 'Red grass of the sea floor.'),
    ('sea_fan', 'Leque roxo que balança nos recifes.', 'A purple fan that sways on the reefs.'),
    ('sea_anemone', 'Anêmona que brilha um pouco no escuro.', 'An anemone that glows a little in the dark.'),
    ('sea_lume', 'Planta com uma bolha de luz na ponta, a lanterna do fundo do mar.', 'A plant with a bulb of light at its tip, the lantern of the sea floor.'),
    ('rose_coral_block', 'Coral rosado maciço; vive também fora da água.', 'Solid pink coral; it lives out of the water too.'),
    ('amber_coral_block', 'Coral alaranjado maciço; vive também fora da água.', 'Solid orange coral; it lives out of the water too.'),
    ('rose_coral', 'Galhos de coral rosado.', 'Branches of pink coral.'),
    ('amber_coral', 'Galhos de coral alaranjado.', 'Branches of orange coral.'),
):
    DATA[(I, _id)] = (_pt, _en, [(V, 'Chegou com o oceano do Éden Rubro.', 'Came with the ocean of the Crimson Eden.')])
told(C, 'crocodile', 'Nada e mergulha com movimentos próprios: afunda de cabeça, some lá embaixo e volta à tona.', 'Swims and dives with movements of its own: it goes under head first, is gone for a while and comes up again.')
told(C, 'crimson_crocodile', 'Nada e mergulha com movimentos próprios.', 'Swims and dives with movements of its own.')
told(I, 'vesperite_sword', 'A guarda e os golpes ficam mais para o lado e para baixo: o meio da tela está livre.', 'Its guard and its blows are further to the side and down: the middle of the screen is free.')

for (k, i), (_, _, h) in DATA.items():
    for v, _, _ in h:
        assert v in DATES, (k, i, v)
lang('src/main/resources/assets/otherside/lang/pt_br.json', 0)
lang('src/main/resources/assets/otherside/lang/en_us.json', 1)
java('src/main/java/com/marco/otherside/magic/Additions.java')
print(len(DATA), 'entries')
