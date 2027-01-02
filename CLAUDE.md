# Other Side — contexto para o Claude

Leia este arquivo antes de mexer no projeto. Ele vale para qualquer conta/sessão do Claude
(desktop, terminal ou claude.ai/code) que abrir este repositório.

## O que é

**Other Side** é um mod de Minecraft **1.21.1** para **NeoForge 21.1.259**, feito pelo Marco
(conta GitHub `marcohenrique846-sudo`). Java 21, Gradle (ModDevGradle), Parchment 2024.11.17.

- `mod_id`: `otherside` · pacote: `com.marco.otherside` · licença: All Rights Reserved (repo privado)
- Idioma do projeto: **português do Brasil** (changelog, LOGS, comunicação com o usuário).
  Código e comentários de código em inglês.

Tema: uma **Dimensão Espiritual** (mobs como fantasmas ciano, raízes, Almas, Força das Almas),
5 chefes com cutscenes de entrada (Guardião das Dunas, Agente B-75, Lâmina Ancestral,
Bone Nightmare, Guardião do Portal), mobs de carne (Flesh Fish, Flesh Rat), sistema de magia
(Livro de Magia, Grimório, mana, Metamorfose), tecnologia (Painel Solar, Cabos, Fornalha
Elétrica, chips), acessórios/pets e efeitos de ambiente (clima Vento, água, lava, folhas,
plantas balançando, com suporte a Sodium/Iris).

## Onde está cada coisa

| Arquivo | Para quê |
|---|---|
| `LOGS.md` | **Estado atual e "Onde parei"** — leia primeiro. Detalhes técnicos de cada etapa, tabela de conteúdo → arquivos, comandos úteis, histórico. |
| `changelog.md` | Changelog voltado ao jogador (Keep a Changelog, pt-BR), uma seção por versão. |
| `gradle.properties` | `mod_version` (versão atual). |
| `src/main/java/com/marco/otherside/` | Código: `entity`, `block`, `item`, `magic`, `energy`, `accessory`, `world`, `worldgen`, `client/*` (cutscene, renderer, model, sound…), `mixin/sodium`, `gametest`. |
| `src/main/resources/` | Assets e data (`assets/otherside`, `data/otherside`), pacote embutido `resourcepacks/plant_sway`. |
| `src/test/java/.../AssetGenerator` | Gera texturas placeholder e estruturas (`./gradlew generateAssets`). |
| `blockbench/` | Modelos `.bbmodel`; `tools/*.py` convertem para Java/JSON e escrevem animações. |
| `gameteststructures/` | Estruturas `.snbt` usadas nos GameTests. |

Fora do repositório (só na máquina do Marco, `F:\Mod`): `libs/` (jars exportados de cada
versão + cópia do changelog), `assets/` (arte e músicas originais), `.src/` (fontes
descompilados do Minecraft/NeoForge, só para consulta — **nunca** commitar).

## Fluxo de trabalho

1. Leia `LOGS.md` (seções "Estado atual" e "Onde parei").
2. Cada pedido do usuário vira uma **nova versão**: suba `mod_version` em `gradle.properties`
   (SemVer; nunca numere abaixo da última — veja as notas "Pedida como X; numerada Y" no changelog).
3. Implemente e adicione/atualize **GameTests** (`gametest/`) quando der.
4. `./gradlew build` — compila, roda testes e exporta o jar (ver abaixo).
5. Atualize **`changelog.md`** (nova seção no topo, linguagem de jogador) e **`LOGS.md`**
   ("Estado atual", nova entrada no topo de "Onde parei" com causa/arquivos/testes, linha na
   tabela de histórico).
6. Faça commit e push para o GitHub, para a próxima sessão/conta continuar de onde parou.
7. Depois do push, rode `python tools/publish_releases.py`: põe o jar da versão na página de **Releases** do GitHub (só envia o que falta).
   Jars nunca entram no histórico do Git.

Ao fim de cada etapa importante, **mantenha o `LOGS.md` em dia** — é a memória compartilhada
entre as contas do Claude.

## Build e testes

- `./gradlew build` — build + testes; ao final copia jar e changelog para `F:/Mod/libs` e instala
  o jar na instância do CurseForge "Teste de Mod" (pulado se a pasta não existir).
  Em outra máquina/na nuvem, `F:/Mod/libs` não existe: a cópia vai para um caminho relativo
  estranho, ignore (ou rode só `./gradlew jar`/`test`).
- `./gradlew runGameTestServer` — GameTests (estado atual: todos passando, ver `LOGS.md`).
- `./gradlew runClient -PcutsceneDemo=<nome>` — abre o jogo numa demo que tira screenshots
  (agent, blade, ghosts, particles, menu, spells…; lista em `build.gradle` e no `LOGS.md`).
- Windows: se o Gradle falhar com "Unable to establish loopback connection", use
  `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=F:\Mod\.gradle-tmp`.

## Cuidados

- Compatibilidade com **Sodium/Iris** importa: mixins em `mixin/sodium` são opcionais
  (`required:false`); o pacote `plant_sway` só liga sem Sodium/Iris/Embeddium/Oculus.
- Efeitos visuais respeitam `client/ParticleSettings` (config de cliente, padrão Desativado).
- O servidor de GameTest não tem a Dimensão Espiritual (os testes usam o Nether no lugar dela).
- Desde a 1.41.0 a Dimensão Espiritual **não** copia mais os blocos do Overworld (o `LevelMixin` foi removido).
  A config `otherside.core.mixins.json` (obrigatória) tem os mixins de cliente (armaduras cosméticas
  e sub-armadura em `HumanoidArmorLayerMixin`/`CustomHeadLayerMixin`).
- Item ou criatura nova: registre a versão em `magic/Additions.java` (o bestiário mostra "Adicionado na X";
  o GameTest `testEverythingHasItsUpdate` falha se faltar). O "Sobre" e o histórico de versões de cada
  entrada vêm de `tools/bestiary_texts.py`: acrescente a entrada (ou a mudança, com a data da versão em
  `DATES`) no `DATA` e rode `python tools/bestiary_texts.py` na raiz (escreve os lang e o `HISTORY` do `Additions`). Chefe novo: `Bestiary.BOSSES` e, se for missão,
  `Missions.ALL`.
- Desde a 1.42.0 a Reencarnação guarda a "alma" do jogador **fora dos mundos**, em `<pasta do jogo>/otherside/reincarnation/<uuid>.dat`
  (`reincarnation/SoulArchive`); cada mundo tem um id próprio (SavedData `otherside_world_id`).
- Desde a 1.44.0 há a dimensão **Castelo no Vazio** (`otherside:void_castle`): gerador próprio `worldgen/castle/VoidCastleGenerator`, castelo montado por `CastlePlan` a partir da semente (desde a 1.45.0 uma grade de salas empilhadas, ver `LOGS.md`); JSONs e assets em `tools/void_castle_assets.py`.
- Fala nova ou alterada da Mit: rode `python tools/mit_voice.py` na raiz (voz do Fish Audio; usa a variável de ambiente
  `FISH_API_KEY` e o modelo gratuito `s2.1-pro-free`). O GameTest `testReturnRespawnVoiceAndGate` cobra um som por fala.
- Desde a 1.74.0 o **Little Angel** é o anjo de armadura (`blockbench/armored_angel.bbmodel`, de trabalho em
  `F:/Mod/assets/AnjoDeArmadura.bbmodel`). Com ele aberto no Blockbench: `tools/angel_animations_174.js` refaz as animações
  e `tools/angel_export_174.js` exporta malha, animações e texturas para o mod (só ele, se a edição foi à mão).
  `tools/armored_angel_model.js` reconstrói o modelo do zero (apaga edições à mão).
- Desde a 1.75.0 a **Asa Serafim** é um modelo de malhas (`blockbench/seraph_wing.bbmodel`, projeto `AsaSerafim`):
  `tools/seraph_wing_175_export.js` leva as edições para o mod; `seraph_wing_175_model.js` a reconstrói do zero.
- Desde a 1.76.0: a barra do Little Angel vem de `tools/angel_bossbar_176.py`; o Selo Anti-Divino não tem receita, só aparece
  nos baús (`tools/divine_seal_loot_176.py`); nas ilhas o Atlas Estelar não sai do inventário (`world/AtlasKeeper`).
- Desde a 1.77.0: o traje, a chave, a fechadura e os baús do mago vêm de `tools/wizard_177_assets.py` (as caixas da textura
  são as de `client/armor/ArchmageModel`); o poço e a sala são de `worldgen/plaza/PlazaWizard`.
- Desde a 1.78.0: o colosso da **Ilha do Colosso** não é uma entidade: tudo vem do `gameTime` (`colossus/ColossusWalk`). Desde
  a 1.79.0 são peças de células (`colossus/ColossusParts`; escultura em `ColossusIsland`/`ColossusAnatomy`) usadas pelo
  desenho (`client/colossus/ColossusMesh`) e pela colisão (`ColossusRide`); os blocos postos nele são blocos reais num
  terreno oculto (`world/ColossusBuild`, x/z +1.000.000). Assets: `tools/colossus_178_assets.py` e `colossus_179_assets.py`.
- Desde a 1.80.0: o colosso tem um **hotel** na barriga (`colossus/ColossusHotel`: salão, galerias, túneis e sacadas; as pessoas são
  `PlazaMerchantEntity` com `keep(slot)` que andam junto, mantidas por `ColossusIsle.staff`) e um **parkour** numa perna
  (`colossus/ColossusParkour`: degraus e garras acham-se numa pose de referência; `client/colossus/ColossusGrip` é o agarrar). Os
  pés esmagam (`ColossusIsle.crush`) e explosões quebram os blocos postos nele (`ColossusBuild.bombed`). Os materiais do colosso
  são preguiçosos (`ColossusMaterial` não toca em `Blocks` ao carregar), então o relatório `src/test/.../ColossusReport` mede a
  geometria sem abrir o jogo. Textos: `tools/colossus_180_assets.py`.
- Desde a 1.81.0: o hotel (`colossus/ColossusHotel`) tem quatro andares (lajes em `LEVELS`, y 99/108/114/120), entra-se por uma porta
  na parede da ilha (galeria + terraço em y 99) e o parkour acaba num píer (`PIER_Y`) de onde há degraus na parede (`LEDGE_Y`)
  até o terraço; o colosso pisca (`ColossusParts.blink`, peças `LIDS`) e a respiração é `sounds/colossus/breath.ogg`.
- Desde a 1.82.0: o saguão do hotel é um átrio (`ColossusHotel.atrium`: vão pela laje do 1º andar, `WELL_*`, escadaria grande `GRAND_*`,
  lustres, grades `rail`); decoração com `painting`, `lamp`, materiais `FENCE`/`GOLD_POST` (postes) e as lãs coloridas; o corredor de
  trás do 1º andar tem 19 de largura (`BACK_W`). Os apoios do pé do parkour evitam as garras (`ColossusParkour.nearClaw`) e a
  névoa de chuva não vale dentro do hotel (`ColossusSenses.indoors`).
- Desde a 1.83.0: a cidade retro-futurista é `worldgen/plaza/PlazaCity` (lojas em `city/Bytecoins`, tela própria em
  `client/city/`); olho escâner e renascimento em `cyber/Scanner` e `cyber/Rebirth`; escudo em `magic/Barrier`; porta trancável em
  `block/ArcaneDoorBlock`. Assets: `tools/neon_183_assets.py`. Mudou a ilha? renomeie a dimensão (`FountainPlaza.LEVEL`).
- Desde a 1.84.0: a cidade é por quarteirões (`PlazaCity.covers` toma a coluna inteira em `PlazaPlan.column`); a dimensão da ilha é
  `fountain_metro`; árvore de magias em 3D (`MagicScreen.project`); portas e robô em `tools/neon_184_assets.py`.
- Desde a 1.85.0: o robô do renascimento é `client/city/HeartModel` (Blockbench: `tools/heart_185_model.js`/`_export.js`);
  a dimensão da ilha é `fountain_cyber`; sons em `tools/rebirth_185_sounds.py`.
- Desde a 1.86.0: dimensão **Terras do Lar** (`otherside:hearthlands`, só por `/ots hearthlands go`), com fonte de biomas
  `hearth/HearthBiomeSource` e o Bosque de Bétulas Violeta; vilas que crescem em `hearth/village/` (`VillagePlan` lotes,
  `VillageBuilds` prédios por nível, `Village` obra bloco a bloco, `Villages` SavedData e comandos `/ots village`); aldeões e
  guardas em `hearth/entity/`. Dados e texturas: `tools/hearth_186_assets.py`. Demo: `-PcutsceneDemo=hearth`.
- Desde a 1.87.0: gerador `hearth/HearthGenerator` (sem vilas vanilla); vilas fundadas longe e construídas até a idade da
  seed antes de serem vistas (`Villages.pending`/`prepare`); construtor `HearthBuilderEntity` (a obra só anda rápido com ele
  martelando); guardas e construtor no `client/model/HearthFolkModel`. Peles, martelo e partícula: `tools/hearth_187_assets.py`.
- Desde a 1.88.0: obras da vila são `Village.Job` (cada construtor pega a sua com `claim`; terreno em `sampleGrade`/`gradeOf`,
  trabalho tipo 4); painel dos comerciantes em `client/hearth/HearthTalk` (emoção em `hearth/village/Mood`); guardas e construtor
  no corpo do aldeão vanilla (`HearthFolkModel.createBodyLayer`, roupa por cima); aura `client/VioletAura`, cristais
  `hearth/VioletCrystalFeature`. Assets: rode `tools/hearth_186_assets.py`, `_187_` e `_188_` nessa ordem.
- Desde a 1.89.0: escolha do mundo no login e renascer da luz em `hearth/HearthGate` (pacotes `Choose`/`Chosen`/`Rise`;
  cliente em `client/hearth/WorldCardsScreen` e `LightRebirth`); baús das vilas com saque vanilla (`Village.stock`); verde
  amarelado em `Hearthlands.warm`. Texturas da luz e textos das cartas: `tools/hearth_189_assets.py` (depois do 188).
- Desde a 1.90.0 o **Other Side Shaders** (Iris) é outro: passes, buffers e materiais explicados no `LOGS.md`. Listas de blocos por
  material, arquivos-guia (raiz e `spirit/`), menus e textos saem de `tools/shaderpack_190.py`; **bloco novo do mod**: ponha-o no `MOD`
  dele. Bancada com o jogo aberto: `-PcutsceneDemo=shaderpacklab`. O Iris não desenha shaders próprios do mod: use um tipo de
  desenho do jogo e marque pelo alfa (como `SpiritRoots.PACK_MARK`).
- A **Mit mais velha** (Blender, estilo anime, fora do jogo) é `F:/Mod/assets/MitMaisVelha.blend`, feita por `tools/mit_older/build.py`
  (como refazer: `LOGS.md`, 1.90.1); refazer apaga edições à mão.
- Desde a 1.90.5 a versão que vale é a do **Blockbench**, feita pela folha de cinco vistas do Marco: `F:/Mod/assets/MitMaisVelha.bbmodel` (cópia em
  `blockbench/mit_older.bbmodel`), feita por `tools/mit_adult/build.py`; refazer também apaga edições à mão.
- Desde a 1.90.8 ela repousa em **pose T** (`GROUPS` em `build.py`; a postura da folha é `STANCE`, vista na animação `parada`) e as texturas são
  desenhadas por `tools/mit_adult/ink.py` (o ouro e as peças rígidas por `gold.py`), não mais projetadas da folha. Cada dedo tem dois ossos. Vai para o
  mod por `tools/mit_adult_export.js` (com ela aberta no Blockbench): `mesh/mit_older*.json`. Desenhe com `entityCutout` (no mundo, `GlowRenderTypes.glowingOneSided`): nunca sem culling.
- Desde a 1.91.0 a Mit mais velha está no jogo: entidade `mit_older`, na gruta `worldgen/plaza/PlazaNook` (ilha da fonte, dimensão `fountain_grotto`); conversa em
  `world/OlderMitQuest`, tempos do rito em `world/AtlasRite` (mudou a animação `melhorar`? mude os dois), câmera em `client/cutscene/AtlasRiteCutscene`. Os dois Atlas saem de
  `tools/star_atlas_model.py`; os mundos `Place.radiant` só abrem com o **Atlas Radiante**; ilhas em `worldgen/radiant/`; folhas em `world/AtlasLeaf`; dados e textos (inclusive as
  falas dela) em `tools/radiant_191_assets.py`, e depois `python tools/mit_voice.py` (`SPEAKERS`; desde a 1.91.1 a mais velha fala pt_br e en_us, cada um com a sua voz). Demo: `-PcutsceneDemo=radiant`.
- Desde a 1.92.0 há a **baleia-jubarte** (`whale/`; `blockbench/humpback_whale.bbmodel`, feita por `tools/whale_192_model.py` e `.js`): `WhalePose` diz onde cada peça
  dela está (desenho, colisão e efeitos; mude junto com o modelo), `WhaleBack` torna as costas sólidas e leva quem está em cima. Assets: `tools/whale_192_assets.py`. Demo: `-PcutsceneDemo=whale`.
- Desde a 1.93.0: as árvores das Terras do Lar são de `hearth/tree/` (`ConfiguredFeatureMixin` troca as vanilla e as violeta só lá; confira com `./gradlew treeReport` e
  `python tools/tree_report.py`); o **tigre** é `entity/TigerEntity` (`blockbench/tiger.bbmodel`, feito por `tools/tiger_193_model.py` e `.js`), só na selva de lá
  ("outro mundo", para o Marco, são as Terras do Lar). Partícula deitada na água usa `client/WaterSheet` (não grava profundidade), senão tremeluz. Demos: `tiger`, `trees`.
- Desde a 1.94.0 há o **Sistema de Corda** em `clockwork/` (rede em `ClockNet`, números em `ClockConfig` → `otherside-corda.toml`, máquinas em `ClockMachine`/`MachineKind`, receitas do tipo
  `otherside:clockwork`); as peças que giram são modelos à parte desenhados por `client/clockwork/ClockRenderer`. Texturas, modelos, dados e textos: `tools/clockwork_194_assets.py`. Demo: `clockwork`.
- Desde a 1.95.0: o bioma **Espinhos Congelados** do Nether, o monstro de gelo e os dragões ficam em `nether/` (dados e textos: `tools/frozen_195_assets.py`; modelos: `tools/ice_monster_195_model.*` e `dragon_195_model.*` sobre o
  comum `tools/mob_model.*`). Mexeu num prédio das vilas? `VillageGameTests` cobra que tudo seja alcançável a pé, e subir `Village.LAYOUT` refaz as vilas que já existem. Demos: `frozen`, `houses` (prédios cortados por andar).
- Desde a 1.96.0: o **Dragão Colossal** é `nether/ColossalDragonEntity` (modelo: `tools/colossal_dragon_196_model.*`; nome, ordens e teclas em `nether/Dragons`; evolução em `NetherDragonEntity`), o **Bastião Gelado** é `nether/FrozenBastionPlan`
  (o GameTest anda por ele todo) e a chegada às Terras do Lar (cartas só na primeira vez, morte, portais) é `hearth/HearthGate` + `Hearthlands.land`. O que deve sobreviver à morte do jogador vai no `PERSISTED_NBT_TAG`. Dados e textos:
  `tools/world_196_assets.py`. Demos: `colossal`, `bastion`, `worlds`.
- Desde a 1.97.0: a animação dos menus é de `client/gui/`: `Motion` (molas, luzes, faíscas), `ScreenMotion` (entrada, saída, clique e encaixes de **todo** menu do mod; menu novo: veja `ownEntrance`/`leaves`/`accent`),
  `MotionButton`/`MotionCycle`/`MotionCard`. Menu novo usa isso, nunca botão vanilla nem movimento linear. O tamanho do dragão adulto é `ColossalDragonEntity.TEXELS` (mude junto a caixa e as distâncias); os que nascem são sempre
  os pequenos. Demo de todas as telas: `screens`.
- Desde a 1.98.0: a Mit mais velha em blocos vem de `tools/mit_block/` (`build.py` → `model.js` → `export.js`; o `tools/mit_adult_export.js` é do modelo antigo, não rode) e o **Guardião das Areias** de `tools/dune_guardian/` (`build.py` →
  `model.js` → `motion.js` → `export.js`; os tempos dos golpes estão também em `DuneGuardianEntity`: mude os dois). O jogo desenha um lado só das faces desses modelos. A **Pirâmide do Sol** é `worldgen/pyramid/SunPyramidPlan` (estrutura ainda com o id
  `desert_sanctuary`; `testSunPyramid` cobra que tudo seja alcançável a pé). Assets: `tools/dune_198_assets.py` (sons: veja 1.104.0). Demos: `dune`, `pyramid`, `dance`.
- Desde a 1.99.0 **não há mais** sistema de combate (`combat/`), raça vampiro nem menu F6. No lugar do menu há o **Livro de Aventuras** (`item/AdventureBookItem`, `client/book/`): `BookScreen` é o livro (capa, folhas que se curvam, fitas),
  `BookChapters` os seis capítulos, `BookPage` a escrita e `BookArt` as peças. Arte e textos: `tools/book_199_assets.py`. **Criatura nova pede desenho**: `-PcutsceneDemo=sketch` fotografa todas e `python tools/book_199_sketches.py` faz os
  desenhos a tinta (`testAdventureBook` cobra). Os ícones dos itens (32×32) vêm todos de `tools/items_199_sprites.py` (item novo: acrescente uma função lá; os `tools/*_assets.py` antigos ainda sabem gerar os velhos: não os rode para isso).
  A guardiã dorme no trono (`block/SunThroneBlock`, estados `STATE_THRONE`/`STATE_DESCEND`), tem a altura do jogador, e a barra dela é `client/cutscene/DuneBossBar`. Blocos: `tools/dune_199_blocks.py`. Demos: `book`, `throne`, `dune`.
- Desde a 1.100.0 as **Terras do Lar são o Overworld dos mundos novos** (`data/minecraft/worldgen/world_preset/normal.json`); nos antigos seguem à parte. Pergunte por `Hearthlands.in/level/replaced`, nunca pela chave da dimensão. Não há mais cartas de mundo.
  A pirâmide é protegida por `worldgen/pyramid/PyramidWard` até a guardiã cair (sem revanche). Ícones de itens em **16×16** (`tools/items_199_sprites.py`). O **Agente B-75**: modelo em `tools/agent_1100_model.py` → `.js` (Blockbench) → `tools/bbmodel_to_java.py`,
  luzes em `client/renderer/AgentLights`, barra em `AgentBossBar` (`tools/agent_bar_1100.py`), base em `worldgen/base/AgentBasePlan` (id ainda `agent_camp`; blocos e textos: `tools/base_1100_assets.py`). Demos: `base`, `duel`, `fresh` (mundo novo).
- Desde a 1.101.0 **não há mais** ferimentos nem Curativo (`injury/`). Criaturas novas em `beast/` (`Beast` = golpes comuns; o Bruto de Carne nasce do rato que comeu 10; os dois Ocos só à noite na Dimensão Espiritual, por `HollowEntity.addSpawns`): modelos em
  `tools/{flesh_brute,hollow_stalker,hollow_deer}_1101_model.*`, sons e textos em `tools/beasts_1101_assets.py`. Plantas em `flora/` (`tools/flora_1101_assets.py`). A boca do dragão adulto é `nether/ColossalDragonPose` (mudou a animação? mude lá). Pontos de reencarnação
  só em mundo de sobrevivência sem comandos (`Reincarnation.fair`); o comando é só do MarcoH4. Demos: `beasts`, `night`, `flora`, `breath`.
- Desde a 1.102.0: as **Cavernas Exuberantes Violeta** (bioma só das Terras do Lar, em `HearthBiomeSource`), o minério **Vesperita** e as bagas que pingam são de `flora/VioletCaves` (`tools/violet_1102_assets.py`: as texturas das plantas são as do jogo
  com a paleta trocada por `atlases/blocks.json`). A **Bancada das Almas** (`bench/`, receitas do tipo `otherside:soul_bench`) e os textos da versão: `tools/bench_1102_assets.py`. Espada: `tools/vesperite_sword_1102_model.*`; traje do Arquimago: `tools/archmage_1102_model.*`
  (gera `client/armor/ArchmageParts`); as Asas de Morcego são uma malha desenhada a cada quadro (`BatWingsModel`, textura em `tools/bat_wings_1102.py`). O muro das vilas é `hearth/village/VillageWall`, coluna a coluna, sem tocar no mundo (`testVillageWall` anda por ele). A primeira
  magia é `Spell.LOCK`. Item que brilha com cor própria no shader: id 10041 (`tools/shaderpack_190.py`). Demos: `vesper`, `violet`, `walls`, `wings`.
- Desde a 1.103.0: a bancada (texturas, luzes e modelos) é de `tools/bench_1103_model.py`, lida da folha do Marco; seus efeitos em `SoulBenchRenderer`, o painel em `client/BenchHud` e o capítulo do livro em `BookChapters.BenchChapter` (receita nova da bancada aparece sozinha). `vesperite` é a **barra**, fundida de
  `raw_vesperite` (`tools/vesper_1103_assets.py`). Guarda e golpes da Espada de Vesperita: poses e tempos no alto de `client/VesperiteBlade`. Demos: `vesper2`, `slash`.
- Desde a 1.104.0: dimensão **Éden Rubro** em `eden/` (tudo por `tools/eden_1104_assets.py`; chão para pousar: `CrimsonEden.landing`) e a **Fenda Rubra** que leva a ela em `rift/` (`tools/rift_1104_assets.py`). Quem nasce não tem vila por perto (`Villages`: 600 blocos de `Hearthlands.hub`; nada de fundar à vista); `hearth/village/Hanging` limpa o que
  ficou no ar nas vilas antigas. Limites de atributos: `world/AttributeLimits`. Modelos em malha: Lâmina Ancestral (`tools/ancient_blade_1104_model.py`, barra em `ancient_bar_1104.py`, luzes em `client/renderer/BladeLights`) e a cadeira de cirurgia (`tools/clinic_1104_chair.py`; **não rode** `surgery_*.py` nem `cyber_assets.py`, escrevem por cima).
  Os sons da Guardiã são arquivos do próprio jogo, escolhidos em `tools/dune_1104_sounds.py`. Demos: `settle`, `grove`, `ancient`, `clinic`, `eden`, `rift`.
- Desde a 1.105.0: as **conquistas** são advancements (`deeds/Deeds`, `tools/deeds_1105_assets.py`; conquista nova: uma linha no script e o nome em `Deeds.ORDER`), com capítulo próprio no livro. O **Éden Rubro fica dentro da terra**: céu = abóbada de `tools/eden_1105_vault.py` (`EdenSky`) e pasta `eden/` no shader (`EDEN_WORLD`).
  Bioma **Brejo em Brasa** e cavernas: `eden/EmberBlocks`, `EdenLand` (`CAVE`, `Kind.EMBER`), `tools/ember_1105_assets.py` (rode depois do `eden_1104_assets.py`); a água ferve pelo bioma (`eden/Boiling`). **Crocodilos**: `beast/CrocodileEntity`, `tools/crocodile_1105_model.*` e `_assets.py`. Demos: `fen`, `steam`, `crocs`, `deeds`.
- Desde a 1.106.0: o **Bunker de Carne** é `worldgen/bunker/` (`BunkerPlan` = a planta; a estrutura ainda tem o id `flesh_lab`, e o template antigo fica para os mundos antigos), blocos em `flesh/Bunker` (`tools/bunker_1106_assets.py`, textos e baús em `bunker_1106_texts.py`; `testFleshBunker` anda por ele todo).
  O chefe **Amálgama de Carne** é `flesh/FleshAmalgamEntity` (modelo `tools/flesh_amalgam_1106_model.*`, o resto em `flesh_1106_assets.py`; no tanque, o rato e as vacas são só desenho do `FleshAmalgamRenderer`). Bússola, Folha da Terra Oca (fonte `otherside:depths`) e asas despertas: `item/Curios` (`tools/curios_1106_assets.py`).
  As Asas de Morcego só voam com o componente `roused`. Demos: `bunker`, `flesh`, `curios`.
- Desde a 1.107.0: o **Jardim Secreto** é `eden/garden/` (`SecretGardenPlan` = a planta; sobre o oceano do Éden), com título em `client/eden/GardenTitle`. Mexeu na ilha ou no oceano? confira fora do jogo com `./gradlew gardenReport` + `python tools/garden_report.py` e `tools/garden_walk.py`, e `./gradlew seaReport`.
  Blocos e dados: `tools/garden_1107_textures.py` e `garden_1107_assets.py`. O Éden tem horas: noite, nuvens e cristais em `client/eden/EdenSky`. Demos: `garden`, `edennight`, `sea`.
- Não commitar `build/`, `run/`, `.gradle/`, logs nem jars.
- Na máquina do Marco há uma **barra de progresso** no canto do Windows alimentada por hooks (`tools/progress_bar/`,
  ver "Comandos úteis" no `LOGS.md`): escreva as etapas do `update_plan` e as `description` dos comandos em pt-BR.
