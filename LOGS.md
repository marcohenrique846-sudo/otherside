# LOGS — Other Side (NeoForge 1.21.1)

Registro de onde o desenvolvimento parou. Atualizado ao fim de cada etapa importante.
O histórico detalhado de mudanças está no `changelog.md` (cópia em `F:\Mod\libs`).

## Estado atual

- **Versão:** 1.107.0
- **Jar mais recente:** `F:\Mod\libs\otherside-1.107.0.jar` (gerado 2027-01-02)
- **Repositório:** https://github.com/marcohenrique846-sudo/otherside (privado). Contexto para outras contas do Claude em `CLAUDE.md`.
- **Perfil de teste (CurseForge):** o `./gradlew build` instala o jar novo em `C:\Users\marco henrique\curseforge\minecraft\Instances\Teste de Mod\mods` e apaga as versões antigas do otherside de lá (task `exportJarToTestInstance`). Se o jogo estiver aberto, o jar antigo pode ficar travado; nesse caso aparece um aviso e ele precisa ser apagado à mão.
- **Build:** OK — GameTests e testes unitários passando (1.107.0: 411 GameTests, com os 4 de `GardenGameTests`; 1.106.0: 407 GameTests, com os 3 de `BunkerGameTests`; 1.105.0: 404 GameTests, com os 9 de `DeepGameTests`; 1.104.0: 395 GameTests, com os de `SettleGameTests`, `GroveGameTests`, `AncientBladeGameTests`, `ClinicGameTests`, `EdenGameTests` e `RiftGameTests`; 1.103.0: 371 GameTests, com `testVesperiteIsSmelted` e `testBenchTellsWhatIsMissing`; 1.102.0: 369 GameTests, com os de `VesperGameTests`; 1.101.0: 363 GameTests, com os de `BeastGameTests`, `testColossalMindsItsOwnerAlone` e `testDragonBreathLeavesTheMouth`, sem os dos ferimentos; 1.100.0: 351 GameTests, com `testAgentBase`, `testAgentWakesWhenAttacked` e os da pirâmide protegida; 1.99.0: 347 GameTests, com `testAdventureBook` e `testGuardianOnHerThrone`, sem os 17 do combate e do vampiro; 1.98.0: 364 GameTests, com os 8 de `PyramidGameTests`; 1.97.0: 357 GameTests, com `testDragonsSpawnSmall`; 1.96.0: 356 GameTests, com os 8 de `ColossalGameTests`; 1.95.0: 347 GameTests, com os 7 de `NetherGameTests` e os 3 de `VillageGameTests`; 1.94.0: 338 GameTests, com os 9 de `ClockworkGameTests`; 1.93.0: 329 GameTests, com `testHearthTreesKnowTheirKinds`, `testHearthTreesGrow`, `testVillagesFellWholeTrees`, `testTigerBelongsToTheJungle`, `testTigerHunts` e `testTigerWarnsBeforeItAttacks`; 1.92.0: 323 GameTests, com `testWhaleIsWalkedOn`, `testWhaleComesUp` e `testWhaleSpawnsAndFiles`; 1.91.1: 320 GameTests, com `testOlderMitFacesTheWayIn`; 1.91.0: 319, com `testOlderMitMakesTheRadiantAtlas`, `testOlderMitsNookAndTheBooksWay` e `testRadiantIslesAndLeaves`; 1.90.8: os mesmos 316 GameTests, `testOlderMitModelIsReady` cobra a pose T; 1.90.7: 316 GameTests, com `testOlderMitModelIsReady`; 1.90.1: os mesmos 315 GameTests; 1.90.0: 315 GameTests, com `testShaderPackMaterials`; 1.89.0: 314 GameTests, com `testHearthChestsPlantsAndColours` e `testHearthRiseFromLight`; o construtor de `testHearthBuilderHammers` ganhou `tireless` (outro teste deixava o mundo de noite e ele descansava); 1.88.0: 312 GameTests, com `testHearthVillageGradeSmooth`, `testHearthBuildersShareWork` e `testHearthMerchantPanelAndForest`, e `testHearthVillagePlan` com os bairros de fora; `testFairyFlightThenRechargeAfterLanding` ganhou 1,5 s de margem (a fada que conduz o voo pode perder ticks num lote cheio) e o construtor de `testHearthBuilderHammers` é invulnerável (morria pelos monstros dos testes vizinhos); 1.87.0: 309 GameTests, com `testHearthlandsSeedVillagesNotVanilla` e `testHearthBuilderHammers`, e `testHearthVillagePlan` com o nível 4 e as variações; 1.86.0: 307 GameTests, com `testHearthVillagePlan`, `testHearthVillagerPricesAndGrowth`, `testHearthGuardFightsMonsters` e `testHearthVillageBuildsItsPlaza`; 1.85.0: 303 GameTests, com `testHeartRebirthAndRockUnderTheCity`; 1.84.0: 302 GameTests, com `testNeonMetropolisAndDoors`; `testCombatGuardFromTheFront` passou a medir pela vida de antes do golpe, e `testStarAtlasStaysOnTheIslands` falhou uma vez e passou nas outras; 1.83.0: 301 GameTests; 1.82.0: GameTests com `testColossusHotelInside` acrescido do átrio e `ColossusGeometryTest` com a escadaria grande; 1.81.0: 1.81.0: 295 GameTests, com `testColossusBlinks` e `testColossusHotelInside`/`testColossusParkourOnOneLeg` refeitos, e `ColossusGeometryTest` refeito; 1.80.0: 1.80.0: 294 GameTests, com `testColossusHotelInside`, `testColossusParkourOnOneLeg`, `testColossusCrushesUnderItsFoot` e `testColossusKeepsWhatIsDropped`, mais os testes unitários `ColossusGeometryTest`; 1.79.0: 1.79.0: 290 GameTests, com `testColossusIsHugeAndShaded`, `testColossusIsSolidAllOver`, `testColossusIsNotWalkedThrough` e `testColossusIsBuiltOn` (saiu `testColossusRootsAndFeet`); 1.78.0: 287 GameTests, com `testCombatBlowsAreSmoothKeys`, `testAngelBossBarCompact`, `testColossusWalks`, `testColossusIsleGround`, `testColossusIsWalkedOn`, `testColossusRootsAndFeet` e `testColossusIsleInTheAtlas`; 1.77.0: 280 GameTests, com `testAtlasRefusedDropIsSentBack`, `testFountainIslandPaths`, `testMerchantsStandAtTheCounter`, `testMageRoomUnderTheLake`, `testOldWellKeepsTheKey`, `testArchmageKeyOpensTheFloor`, `testArchmageAttire` e `testSeraphFlightTurns`; 1.76.0: 272 GameTests, com `testStarAtlasStaysOnTheIslands`, `testDivineSealIsOnlyFound`, `testFountainIslandLake`, `testMerchantsGreet`, `testMerchantTurnsToTheCustomer`, `testAngelThemeBarAndLoadingAssets` e `testLittleAngelFalls`; 1.75.0: 265 GameTests, com `testLittleAngelBeamOfLight`/`HalosShoot`/`CrossOfLight`/`PhantomCuts`/`SingularityBursts`/`WrathWakes`/`StaysBeaten`, `testSoulAltarWardsArmor`, `testDivineWardLessensTheAngelsHarm` e `testArmouredSeraphWingModel`; 1.74.0: 255 GameTests, com `testArmouredAngelModelAndAnimations` (no lugar de `testLittleAngelRemodelTextures`) e `testLittleAngelArrivesFromTheSky`; 1.73.0: 254 GameTests, com `testReturnRespawnVoiceAndGate` e `testSkySanctuaryPlan` refeito; 1.72.0: 253 GameTests, com `testFountainCastleAndIslandEntry`; 1.71.0: 252 GameTests, com `testMitStarsAuroraAndAtlasIslands`; 1.70.0: 251 GameTests, com `testMitAnimationsAndPlazaShop`; 1.69.0: 250 GameTests, `testFountainPlazaPlan`, `testMitGivesTheKeys` e `testPlazaMerchantsSell` ampliados; 1.68.0: 250 GameTests, com `testMitGivesTheKeys`, `testPlazaMerchantsSell` e `testFountainPlazaPlan`; 1.67.0: 247 GameTests, com `testWaterOnIceIsAFilm`; 1.66.0: 246 GameTests, com `testCombatWeaponModels`; 1.65.0: 245 GameTests, com `testGuardianArenaShape`, `testGuardianChargeCracksPillar` e `testPortalOpensSlowly`, `testShaderPackFiles` ampliado; 1.64.0: 242 GameTests, `testShaderPackFiles` ampliado; 1.63.0: 242 GameTests, com `testArcaneTentaclesHoldAndSlam`, `testArcaneTentaclesLash` e `testMagicLassoPullsAndTies`; 1.62.0: 239 GameTests, com `testLittleAngelRemodelTextures`; 1.61.0: 238 GameTests, com `testBuildShapes` e os testes da Construção refeitos; 1.59.0: 237 GameTests, sem o teste da asa de luta; 1.58.0: 238 GameTests, com `testBuildingIsOneSpellWithModes`, `testSeraphWingWorn` e `testSeraphWingIsABackAccessory`; 1.57.0: 235 GameTests, com `testSeraphWingFightsBesideTheAngel`, `testCelestialKeyOpensTheSanctuary` e `testSkySanctuaryPlan`; 1.56.0: 232 GameTests, `testShaderPackFiles` ampliado; 1.55.0: 232 GameTests, `testShaderPackFiles` ampliado; 1.54.0: 232 GameTests, com `testShaderPackFiles`; 1.53.0: 231 GameTests, com `testRainBringsWind` e `testCinematicShaderFiles`; 1.52.0: 229 GameTests, com `testStarAtlasAndSurgeryTableModels`, `testRainStrengths` e `testBuildingHelperSpells` (este num lote próprio, `shaping`: uma luta do Saf ao lado trava os blocos; no `flat17` o piso fica em y=1 e há ar embaixo); 1.51.0: 226 GameTests, com `testGuardianShieldStatueTexture`; 1.50.0: 225 GameTests, com `testPortalGuardianStatueTexture`; 1.49.0: 224 GameTests, com `testVoidCastleLibraryStairsCanBeClimbed`, `testVoidCastleLibraryIsProcedural`, `testVoidCastleHasASpawn`, `testVoidKeyIsFoundInTheCastle` e `testStarAtlasKnowsTheWorlds`; 1.48.0: 219 GameTests, com `testVoidCastleRoadWindsUpTheMountain`, `testVoidCastleHasPortalsHome`, `testVoidCastleHasAGreatLibrary`, `testVoidKnightBlocksFromTheFront`, `testVoidKnightStaggersAfterThreeBlocks`, `testVoidKnightLunges` e `testVoidWindParticleIsRegistered`; 1.47.0: 212 GameTests, com `testVoidCastleRoomsHaveOwnWalls`, `testVoidArenaAndItsSeal`, `testSilhouetteNeitherFlinchesNorDies` e `testSilhouetteDrainScrambleTornado`; 1.46.0: 208 GameTests, com `testVoidCastleWallsHaveTwoLayers`; 1.45.0: castelo refeito com `testVoidCastleIsWalkable` (todas as salas alcançáveis), `testVoidCastleNothingFloats` e `testVoidCastleIslandIsCrackedStone`) (`testAgentTentaclesPullTarget`, `testBladeRainStrikesTarget` e `testCombatGuardFromTheFront` são instáveis: já falharam uma vez e passaram nas outras rodadas); cliente abre sem erros
- **Não testado no cliente do jogo:** animações e efeitos visuais (Agente B-75, Flesh Rat, mutação), visual do laboratório e texturas placeholder do vidro/leitor/cartão; animações, voo e visual da Lâmina Ancestral e do Templo de Pedra; tema musical (fades/loop), o pet Espada Ancestral (cutscenes dos dois bosses verificadas no cliente com screenshots)

## Onde parei

### 1.107.0 — Jardim Secreto, oceano, noite, nuvens e sombra no Éden Rubro, mergulho dos crocodilos, espada fora do meio (2027-01-02)
- Pedido: o cartão roxo novo do quadro do Obsidian (`Mods/Otherside/Adicionar.canvas`), com a imagem da ilha. "Eden" = Éden Rubro. Decidido aqui (dito antes ao Marco): a ilha fica sobre o oceano novo, é rara e tem caminho para quem não voa.
- **Jardim Secreto** (`eden/garden/`): `SecretGardenPlan` desenha a ilha inteira numa grade (`GardenCanvas`, nomes de blocos; y 0 da planta = y 132 do mundo; mar em -92; jardim em 44) a partir da semente, ~1,3 s, guardada em `SecretGardenPiece`, que a põe chunk a chunk.
  `SecretGardenStructure` só aceita mar aberto num raio de 84 blocos. `marks` = baús, abelhas, coelhos e allays. Sem asas: cipó da ilhota do mar (`WELL_X/Z`) até a ilha.
  - Ver e conferir **sem abrir o jogo**: `./gradlew gardenReport`, depois `python tools/garden_report.py` (desenha) e `python tools/garden_walk.py 1 2 … 8` (com `gardenReport -Pseeds=8`: anda da ilhota até tudo em oito sementes; só os altos do aqueduto e da ponte das torres podem ficar fora do alcance, são enfeite). `./gradlew seaReport` mede quanto oceano há e quantos lugares servem para a ilha.
  - Título: `GardenVisit` (servidor, pacote `Arrived`) e `client/eden/GardenTitle` (150 ticks).
- **Blocos**: `eden/GardenBlocks` (Salgueiro-dourado e plantas douradas) e `eden/OceanBlocks`; texturas em `tools/garden_1107_textures.py`, dados, textos, saque e estruturas em `tools/garden_1107_assets.py`. Árvores em `EdenTree` (GOLDWILLOW, OLD_WILLOW, GOLD_SCION).
- **Oceano** (`CrimsonEden.OCEAN`, `EdenLand.Kind.OCEAN`): um ruído lento afunda a terra; os rochedos e pilares do resto do Éden não nascem no mar aberto (sem isso quase não caberia ilha: 2 de 768 lugares; agora 100). O oceano toma 27% do Éden e a terra seca 41% (`testEdenLand` cobra 35%).
- **Noite, sombra, nuvens** (`client/eden/EdenSky`, `mixin/core/CloudColorMixin`): a dimensão agora tem horas; os cristais da abóbada (`eden_crystals.png`, de `tools/eden_1105_vault.py`) aparecem quando o sol some; nuvens em y 146. Dormir lá passa a noite (`CrimsonEden.onSlept`). Shader: `EDEN_WORLD` em `lib/common.glsl`, `lib/clouds.glsl` e `unlit.fsh`.
- **Cavernas do Éden**: `WALL` de 0,95 para 1,0: havia lugar raro em que uma caverna seca encostava em água (`./gradlew caveReport`: 24 lugares, zero contatos). `testEdenCaves` agora olha terra firme (600, 600): à beira do mar quase todas são fechadas.
- **Crocodilos**: nado e mergulho em `CrocodileEntity` e `CrocodileAnimations` (modelo `blockbench/crocodile.bbmodel`). **Espada**: poses em `client/VesperiteBlade`.
- Demos: `garden`, `edennight`, `sea`, `v1107` (as três), `dive` (o mergulho, num tanque). O jogador dos mundos de demo tem implante de visão noturna, que estraga a cor da noite: `GardenDemo.eyes()` o tira.
- Sombra: o `ambient_light` da dimensão caiu de 0,55 para 0,1 e a hora fixa saiu; sombra projetada só com shader (o jogo puro não tem).
- **Não testado**: dois jogadores na ilha, dormir no Éden numa partida de verdade, subir o cipó à mão do mar até a ilha (o GameTest confere que o caminho existe), desempenho com distância de visão alta, e Éden já explorado em mundo antigo (a borda entre a terra velha e o oceano novo pode ter degraus).

### 1.106.0 — Bunker de carne e Amálgama de Carne, bússola, folha da Terra Oca, asas, caldeirão, sombras do shader (2027-01-02)
- Pedido: os dois cartões roxos do quadro do Obsidian (`Mods/Otherside/Adicionar.canvas`) e, no meio, "Adicione trilha sonora no boss de carne" (`The Flesh Awakens.mp3`). Entendido assim: "Eren" = Éden Rubro, "portal de eren" = Fenda Rubra, "rato humanizado" = Bruto de Carne.
- **Bunker** (`worldgen/bunker/`): `BunkerPlan` desenha tudo a partir da semente numa grade (y 0 = chão; andares em -13, -21 e -37; +z é a entrada), `BunkerPiece` põe no mundo chunk a chunk, `BunkerStructure` só aceita lugar com terra por cima e guarita livre. O id segue `flesh_lab` (só o `structure/flesh_lab.json` mudou de tipo);
  o template antigo, o `template_pool` e os testes dele **ficam**: mundos antigos precisam. Blocos em `flesh/Bunker` (`tools/bunker_1106_assets.py`), baús, relatórios e missão em `tools/bunker_1106_texts.py` (`Reports`: um livro por mesa, texto traduzível).
- **Chefe** (`flesh/FleshAmalgamEntity`, sobre `beast/Beast`): fases TANK (rato), FEEDING (`BITES`, `BURST`), RISING, FIGHT. No tanque é `FleshAmalgamRenderer` quem desenha o rato e as vacas (não são entidades). `burstOut` tira vidro, água e a base: ele tem de nascer dois blocos acima do piso da sala (`BunkerPlan.BOSS`).
  Modelo: `tools/flesh_amalgam_1106_model.py` → `.js` (Blockbench) → `bbmodel_to_java.py`; sons, saque, barra, título e sangue na tela: `tools/flesh_1106_assets.py`. Música: `tools/make_boss_theme.py flesh_amalgam`. Cutscene: `BossCutscene.fleshShot`.
- **Curiosidades** (`item/Curios`, `tools/curios_1106_assets.py`): `rift_compass` (`rift/RiftFinder` procura aos poucos e confirma com o jogo que a fenda existe: terras geradas antes da 1.104.0 não têm nenhuma), `hollow_earth_sheet` (`client/HollowEarthScreen`, fonte `otherside:depths` desenhada da folha do Marco), componente `roused` das asas.
- **Asas**: `Accessories.canFly`; sem `roused` só planam. A receita da bancada devolve o próprio item posto nela com o que é novo (`SoulBenchRecipe.made`) e não aceita o que já está feito.
- **Espada**: poses em `client/VesperiteBlade`, rastros por `tools/slash_1106.py`. **Caldeirão**: `tools/cauldron_1106_model.py`, três modelos.
- **Shader**: a mesa balançava porque o id dela caía nas plantas; a mão marca a história do TAA com exposição negativa (`composite1.fsh`) para não deixar rastro; a lateral da grama pega a terra de baixo em `lit.fsh`. `tools/sway_scan.py` lista blocos que balançam sem ser plantas.
- O bunker não nasce a menos de 8 chunks de uma vila do jogo (`exclusion_zone`); com as vilas das Terras do Lar não há essa regra.
- **Cercas das vilas**: `Village.clear` solta as cercas vizinhas do que tira; vilas antigas passam uma vez por `SWEEP` 2.
- Demos: `bunker`, `flesh`, `curios`.
- **Não testado**: jogado de verdade por uma pessoa (dificuldade do chefe inclusive), ninguém ouviu a trilha dentro do jogo, dois jogadores na mesma luta, servidor dedicado.

### 1.105.0 — Conquistas, Éden dentro da terra, cavernas, Brejo em Brasa, crocodilos (2027-01-01)
- Pedido (com a folha do crocodilo): conquistas visíveis no Livro de Aventuras; esclarecer que o Éden Rubro fica dentro da terra; cavernas nele; bioma mais vermelho, com árvores diferentes e água fervente que machuca e solta vapor; crocodilos em lagos e pântanos, e um vermelho, no bioma vermelho, que cospe fogo.
- **Conquistas** (`deeds/Deeds`, `tools/deeds_1105_assets.py`): são advancements do jogo (`data/otherside/advancement`), 38. O servidor manda a cada jogador todas elas com o progresso (o jogo só manda ao cliente as vizinhas das feitas); `Deeds.remember` credita o que o bestiário já sabia (itens achados e mortes, inclusive de chefe
  derrotado por outro ao lado); `Deeds.look` cuida das que o jogo não sabe notar (primeira magia, implante, costas da baleia) e a Saf credita em `SafCoreEntity.finish`. Conquista nova: uma linha em `DEEDS` do script e o nome em `Deeds.ORDER` (`testDeeds` cobra). Capítulo em `BookChapters.DeedsChapter` (1; os outros andaram uma casa).
- **Éden dentro da terra**: `EdenSky` desenha meia esfera com `textures/environment/eden_vault.png` (feita por `tools/eden_1105_vault.py`, ~17 s) no lugar do anel; nuvens desligadas (`Float.NaN`). Não há teto de blocos. No shader do mod, pasta nova `eden/` (`EDEN_WORLD`, escrita pelo `entries()` do `shaderpack_190.py`): sem nuvens nem sombra
  delas, ar sempre claro e a abóbada mais viva; a luz na rocha gira 25° para acompanhar o sol do shader (`PACK_TURN`).
- **Cavernas** (`EdenLand`, célula `CAVE`): secas em qualquer profundidade, a pelo menos uma parede da água (o teste cobra zero contatos); cristais, lumes, véus e relva por `EdenGrowthFeature`. Minérios da Aurora em todos os biomas do Éden.
- **Brejo em Brasa** (`CrimsonEden.EMBER`, `EmberBlocks`, `EdenLand.Kind.EMBER`; `tools/ember_1105_assets.py`, rodar **depois** do `eden_1104_assets.py`): a água é a comum do jogo; quem a faz ferver é o bioma (`eden/Boiling`, 2 de dano a cada 12 ticks; Resistência ao Fogo protege) e o vapor é `eden/Steam` + `client/eden/SteamParticle`.
  Balde de água de lá não leva o calor. Árvores em `EdenTree` (EMBERWOOD, PYRE, STILT, SCION).
- **Crocodilos** (`beast/CrocodileEntity`, os dois tipos; modelo pela folha em `tools/crocodile_1105_model.py` → `.js`, `blockbench/crocodile.bbmodel`; sons, saque e biomas em `tools/crocodile_1105_assets.py`). Lista de biomas em `biome_modifier` não aceita tags misturadas: use uma tag própria (`crocodile_lakes`).
- Demos: `fen` (abóbada, cavernas, brejo, árvores), `steam` (vapor e abóbada, com e sem shader), `crocs` e `deeds` (o capítulo).
- **Vapor** (`SteamParticle`): folha própria `MIST`, porque o shader de partículas do jogo corta o que tem menos de 10% de alfa e deixa borda dura. No pacote, `lit.fsh` corta pela textura vazia, não pelo alfa final (`alphaTest` desligado em `gbuffers_textured*`).

### 1.104.0 — Éden Rubro e a Fenda Rubra, Lâmina Ancestral, cadeira e menu cyber, vilas longe, bananeiras, sons, limites (2027-01-01)
- Pedido (com a folha da Lâmina, um print do menu de outro mod, a folha da cadeira e dois prints de bugs): nada de vila perto de quem nasce; tirar o limite de vida, dano etc.; minérios voando nas vilas; sons prontos para a Guardiã; barra (sem o texto) e modelo novos da Lâmina Ancestral; menu cyber
  parecido com o print, mas não igual; cadeira da folha; bananeira e abacaxi só na selva, bananeira mais bonita; portal no bioma roxo (buraco com brilho), cutscene caindo nele, dimensão parecida com o Nether mas clara, com floresta vermelho-clara e água, e cutscene caindo do céu. Feito com **seis agentes em paralelo**
  (um por parte; uma fila só para o Gradle e o jogo).
- **Nascimento** (`hearth/Hearthlands`): terra boa e plana, sem construir vila na criação do mundo. `Villages` não funda a menos de 600 blocos do ponto de chegada (`Hearthlands.hub`), à vista de alguém nem onde alguém já viveu. Os lugares ainda não fundados perto da origem podem ter mudado.
- **Coisas voando**: a obra só cortava terra e pedra comum, e tomava o caule da bananeira por chão. Agora corta tudo o que é natural, árvores inteiras e poças. `hearth/village/Hanging` varre uma vez cada vila antiga (40 colunas por tick, só chunks carregados, guardado no mundo); não mexe no que encosta em bloco que possa ser de jogador.
- **Flora**: `tools/grove_1104_assets.py` (modelos OBJ do caule, coroa e cachos); `fruit_warm` removido.
- **Sons da Guardiã**: `tools/dune_1104_sounds.py` aponta o `sounds.json` para arquivos do próprio jogo (22 eventos `dune.*`, corpo + detalhe); os 30 `.ogg` sintetizados e o `dune_198_sounds.py` saíram.
- **Limites** (`world/AttributeLimits`, `mixin/core/RangedAttributeAccessor`): vida, dano, armadura… até 1e9; alcance, passo, pulo e sorte até onde o jogo aguenta; frações, tamanho e gravidade ficam. Armadura acima de 30: `CombatRulesMixin`. Corações acima de 200: `GuiHeartsMixin`. Nunca baixa um limite que outro mod tenha subido.
- **Lâmina Ancestral**: malha `mesh/ancient_blade.json` por `tools/ancient_blade_1104_model.py` (`.js` exporta do Blockbench, ainda não usado); fitas e espadas espectrais em `client/renderer/BladeLights`; barra recortada da folha por `tools/ancient_bar_1104.py`, desenhada em `AncientBladeBossBar`.
- **Cadeira e menu**: malha por `tools/clinic_1104_chair.py` (`client/cyber/ChairMesh`), texturas do menu por `clinic_1104_assets.py`; senta-se na entidade `surgery_seat`; menu em `SurgeryScreen`. Não rode mais `surgery_table_model.py`, `surgery_chair_assets.py` nem `cyber_assets.py`: escrevem por cima.
- **Éden Rubro** (`eden/`, `client/eden/`): `otherside:crimson_eden`, gerador próprio (`EdenGenerator`, `EdenLand`), quatro biomas, árvores em `EdenTree`; `CrimsonEden.landing` acha chão seco a céu aberto. Tudo em `tools/eden_1104_assets.py` (texturas em `eden_1104_textures.py`). `/ots eden go|back`. O `skyAt` do shader guarda claro um horizonte muito pálido e quente (só o de lá).
- **Fenda Rubra** (`rift/`, `client/rift/`): estrutura `otherside:crimson_rift` (espaçamento 12/5: 20 de 21 bosques violeta grandes têm uma, a uns 156 blocos em média), forma em `RiftShape`. `RiftTravel` segura quem cai e troca de mundo; `RiftPairs` (SavedData) guarda os pares, e a fenda do outro lado é cavada na chegada.
  Cutscenes em `RiftCutscene` (o túnel é `RiftTunnel`, desenhado na tela); `RiftScreen` fica no lugar de "Carregando terreno", em branco rosado com pétalas, até a terra chegar. `ConfiguredFeatureMixin` não deixa árvore nem cristal nascer em cima dela. Textos e dados: `tools/rift_1104_assets.py`.
- Demos: `settle`, `grove`, `ancient`, `clinic`, `eden`, `rift` (e a `blade`, da cutscene da Lâmina, conferida com o modelo novo).
- **Não testado**: ninguém ouviu os sons novos da Guardiã; a varredura das vilas antigas só rodou em GameTest; AttributeFix junto; arrastar implantes com o mouse; visual sem shaders (menos no Éden); dois jogadores ao mesmo tempo na fenda ou na cadeira.

### 1.103.0 — Bancada pela folha do Marco, painel, capítulo no livro, Vesperita fundida, golpes da espada, gola do mago (2026-12-30)
- Pedido (com a folha de seis vistas da bancada): menu de receitas da bancada no Livro de Aventuras; bancada igual à referência, com efeitos; quantidades dela no HUD; animação de ataque, cortes e outro jeito de segurar a espada; Vesperita vira barra, fundida, com minério novo; peitoral do mago mais baixo no pescoço.
- **Bancada**: `tools/bench_1103_model.py` lê a folha (`F:/Mod/assets/BancadaDasAlmasReferencia.webp`) texel a texel na grade em que ela foi desenhada e escreve texturas (32 por bloco), luzes (`textures/entity/soul_bench_*`) e modelos. Um quarto é desenhado e girado pelo blockstate;
  os dos lados (`_turned`) levam o desenho com a diagonal trocada. Os tons claros saem mais frios do que na folha, senão o sol do shader os deixa creme. O `bench_1102_assets.py` ficou só com receitas e textos.
- **Efeitos**: `SoulBenchRenderer`. As luzes usam `RenderType.eyes` (soma: textura escura onde é transparente) e nada disso entra na sombra do Iris. `SoulBenchBlockEntity.laidAt/madeAt/takenAt` existem só no cliente, tirados do pacote de atualização.
- **HUD**: `client/BenchHud` (mapa girado de quarto em quarto com o jogador). O que falta vem de `SoulBenchRecipe.fits`, que também escolhe a receita mais próxima.
- **Livro**: capítulo novo `BookChapters.BENCH` (3; Magias, Implantes e Alma andaram uma casa), uma página por receita da bancada: receita nova aparece sozinha. A página de item mostra mesa de trabalho, senão fornalha, senão bancada.
- **Vesperita**: `raw_vesperite` nova; o id `vesperite` virou a barra (as que as pessoas tinham e as receitas seguem valendo). Tudo em `tools/vesper_1103_assets.py`, depois de `violet_1102` e `bench_1102`.
- **Espada**: `client/VesperiteBlade`: guarda e três golpes por poses (`ARMS_*` para os braços, `HAND_*` para a primeira pessoa; tempos em `DRAWN/THROUGH/SETTLED/OVER`), contados por um relógio próprio e não pelo `swingTime`. A pose entra pelo `HumanoidModelCastMixin`. O corte no alvo é visto por quem percebe `hurtTime` novo na frente do golpe, sem pacote.
- **Traje**: `LOWER` em `tools/archmage_1102_model.py` desce a gola, o tronco, as mangas e as ombreiras depois de pintados.
- Demos: `vesper2` (bancada, painel, livro) e `slash` (espada e gola).
- **Não testado**: jogado de verdade por uma pessoa, golpes vistos por outro jogador, servidor dedicado.

### 1.102.0 — Cavernas violeta e Vesperita, Bancada das Almas, espada, Recrutar, traje do mago, asas, muros (2026-12-30)
- Pedido (quadro "Otherside" do Obsidian): modelo novo do traje de mago; o Guardião do Portal sem o escudo; ícone do Livro de Aventuras 32×32; Espreitador sem fogo e os dois Ocos sem o efeito azulado, sem outros mobs à noite; variação roxa das
  Lush Caves, com bagas venenosas que pingam (2,5 s de veneno) e um minério roxo raro como diamante; sem Pena Celestial; magia inicial = tranca; muros das vilas mais bonitos e grossos; espada do minério novo numa bancada nova de quatro blocos e
  sem tela, com aparar (só anula o dano) e fincar na parede para frear a queda; o minério na Fada e na Asa de Morcego; arrumar a Asa de Morcego; 5 min de recarga no renascimento cibernético; magia que recruta monstros.
  Entendido assim: a Pena chamava o Little Angel, que agora só aparece no palácio; só o ícone do livro é 32×32; "fogo do Espreitador" = o anel de chamas (o grito ficou); a "magia de tranca" é a que tranca e destranca Portas Arcanas.
- **Cavernas**: `flora/VioletCaves` (blocos, itens, minério, gota `PoisonDropEntity`). O bioma entra pelo `HearthBiomeSource`, no lugar de parte das Lush Caves, buscado por `RegistryOps.retrieveElement` (os mundos guardam o gerador, e o código antigo não tem o campo).
  `tools/violet_1102_assets.py`: as plantas usam as texturas do jogo com a paleta trocada (`atlases/blocks.json`, `paletted_permutations`), então acompanham pacotes de textura.
- **Bancada** em `bench/`: cada quarto guarda um item, o do noroeste guarda o resultado; clique no círculo (`CIRCLE`) pega. Receitas em `recipe/bench/`. O bloco que fecha o quadrado fica com o estado antigo guardado (ele vira parte da bancada ainda dentro do próprio `setBlock`): pergunte ao mundo (`state()`), não ao `getBlockState()` do block entity. Peças e textos: `tools/bench_1102_assets.py`.
- **Espada**: `item/VesperiteSwordItem` (aparar em 10 ticks; `wallAhead`), poses e o corte em `client/VesperiteBlade`. Modelo: `tools/vesperite_sword_1102_model.py` → `.js` (Blockbench) → `export`. No nosso shader a lâmina tem material próprio (id 10041 em `lit.fsh`): a luz de tocha a
  deixava rosa e verde.
- **Árvore de magias**: a Tranca é a raiz do ramo comum; o Laço estava desenhado em cima da Escavação e ganhou lugar próprio (`testSpellTreeNeedsParent` cobra). O menu do Alt tem agora até 9 cartas por fileira.
- **Recrutar**: `magic/Recruits`; o juramento fica nos dados da criatura, então sobrevive a sair do mundo.
- **Traje do Arquimago**: `tools/archmage_1102_model.py` (68 caixas medidas na folha) → `.js` (Blockbench) → `export` → `ArchmageParts`. O `wizard_177_assets.py` não escreve mais o traje.
- **Asas**: o bug era a mão dobrada para cima, por cima do braço, atravessando as costas. `BatWingsModel` agora é uma malha desenhada entre as juntas (ombro, pulso, quatro dedos, quadril), e o `z` nunca entra no corpo. Fitas de luz em `BatWingsClient.renderTrails`.
- **Muros**: `hearth/village/VillageWall` diz o que há em cada coluna sem tocar no mundo; `Village.wallStep` põe. As alturas são tiradas uma vez, no começo da obra (`wallHeights`, salvo), das linhas logo dentro e logo fora dele. `Village.LAYOUT` 3: vilas de antes trocam só o muro.
- Demos novas em `WildsDemo`: `vesper` (bancada, espada, traje, Espreitador), `violet` (as cavernas) e `walls`.
- GameTest instável: `testSafCoreDropsTheBridgeAndLocksBlocks` falhou 1 vez em 5 rodadas ("Building is fine again"): outra Saf de teste, vizinha, ainda lutava perto. Não é desta versão. `testGuardianKhopesh` ("The first cuts") também falhou 1 vez em 6 e não foi investigado.
- **Não testado**: tudo jogado de verdade por uma pessoa (aparar no tempo certo, fincar numa queda real), vários jogadores, servidor dedicado, e a troca do muro numa vila de um mundo antigo.

### 1.101.0 — Bruto de Carne, os dois Ocos, bananeiras, abacaxi, grama rasteira; sai o sangue (2026-12-29)
- Pedido: "Melhore o sprite do livro de aventuras. Retire o sistema de sangue do player. Arrume o lugar aonde sai a bola de fogo no dragão adulto. Faça que o dragão adulto domesticado não ataca nenhum mob além que o player bater ou que bateu no player. Faça uma
  variação da grama menor. Faça bananeiras [...]. Adicione poder comer e plantar abacaxi. Variação do rato de carne quando ele come 10 mobs [...] muito forte. Um monstro que aparece na dimensão Espiritual de noite [...] forte, mas não muito forte. Outro mob [...]
  levemente mais fraco (a imagem do veado). Pontos de reencarnação só em um mundo criado no sobrevivência sem comando (o comando de receber pontos só funciona pra mim, com meu nick MarcoH4)".
  Entendido assim: "sistema de sangue" = os ferimentos inteiros, com o Curativo (o véu vermelho do renascimento ciber e as partículas de sangue das criaturas são outros efeitos e ficaram); o comando vale só para MarcoH4 (em servidor alheio, só se for operador);
  montado no dragão, quem mira é o jogador e o fogo fere em volta de onde estoura.
- **Criaturas** em `beast/`: `Beast` (golpes como `Move(id, total, at…)`, com o objetivo de luta comum), `FleshBruteEntity`, `HollowEntity` (hora deles em `theirHour`; entram na lista de monstros da Dimensão Espiritual por `addSpawns`, sem mexer nos biomas, sempre com os **mesmos** objetos `SpawnerData`, senão o jogo recusa todos; medido na demo `night`: 1 a 5 em cada 50 a 60 monstros; os que a noite
  trouxe somem de dia), `HollowStalkerEntity` e `HollowDeerEntity`. O rato conta as presas em `FleshRatEntity.eat` (NBT `Meals`, incha a cada uma) e vira o bruto em `evolve`.
- **Modelos** no Blockbench: `tools/{flesh_brute,hollow_stalker,hollow_deer}_1101_model.py` (formas e textura, sobre `mob_model.py`; `rod` = caixa entre dois pontos) → `.js` (monta e anima) → `tools/bbmodel_to_java.py`. Projetos: `RatoDeCarneEvoluido`, `MonstroEspiritual` e
  `VeadoEspiritual.bbmodel` em `F:/Mod/assets`. Refazer apaga edições à mão. Sons, saque e textos: `tools/beasts_1101_assets.py`.
- **Plantas** em `flora/`: `Flora` (registros), `LowGrassBlock`, `PineappleBlock` (o item é a comida e a muda), `BananaPlant` (caule, copa, cacho com idade, muda, bosque). Tudo o mais em `tools/flora_1101_assets.py`.
- **Dragão**: a boca é calculada no servidor por `nether/ColossalDragonPose` (mesma pose do desenho; mudou a animação ou o modelo? mude lá), e a bola de fogo sai dela. Domado, só tem os objetivos do dono.
- **Reencarnação**: `Reincarnation.fair(server)`: o mundo tem de ter nascido em sobrevivência e nunca ter permitido comandos (a marca fica gravada no mundo). `Reincarnation.keeper` guarda o comando.
- **Ferimentos** removidos: `injury/`, `client/injury/`, o Curativo e os textos. `tools/wounds_wardrobe_assets.py` ficou só com as sub-armaduras.
- Demos novas em `WildsDemo`: `breath`, `flora`, `beasts` (as três criaturas, os golpes e a evolução do rato) e `night` (quem aparece numa noite da Dimensão Espiritual e quem sobra de dia).
- **Não testado**: a luta jogada de verdade por uma pessoa (dificuldade das três), vários jogadores e servidor dedicado.

### 1.100.0 — Guardiã sem revanche, Terras do Lar no Overworld, sprites 16×16 e o Agente B-75 refeito (2026-12-28)
- Pedido: "Tire a opção de poder respawnar a Dune guardian. Tire a opção de poder quebrar a estrutura da Dune guardian so depois de derrotar a Dune guardian. Refaça as dos sprites novos serem 16x16. Arrume alguns baús da estrutura da Dune guardian. Tire o
  opção de selecionar os mundos quando spawnam. Faça a Terras do lar substituir o overworld. Adicione um efeito visual de areia voando ao redor da Dune Guardian. Adicione Rework do Agent-B75. Melhore a estrutura dele. Faça modelo usando imagem de referencia e
  com Blockbench. Faça uma bossbar usando a imagem de referencia."
  Entendido assim: a estrutura só pode ser quebrada **depois** da derrota; as Terras do Lar substituem o Overworld nos mundos **novos** (os antigos ficam como estão); a barra mantém o nome real dele, não "Cybernetic Guardian"; cada célula é um décimo da vida.
- **Pirâmide**: `worldgen/pyramid/PyramidWard` (quebrar, explosão, pistão, magia; no cliente `client/PyramidWardClient` evita a rachadura) guarda a peça até `fall`. Saiu a revanche do `SunThroneBlock`. Baús sem bloco em cima.
- **Areia**: `client/renderer/GuardianSand` (malha, não partículas: aparece com as partículas desativadas); textura em `tools/dune_sand_1100.py`.
- **Sprites**: `tools/items_199_sprites.py` desenha agora direto em 16×16.
- **Terras do Lar**: `data/minecraft/worldgen/world_preset/normal.json` troca o gerador do Overworld; `dimension/hearthlands.json` saiu (mundo antigo guarda a dimensão no `level.dat`). Use sempre `Hearthlands.in(level)`, `Hearthlands.level(server)` e
  `Hearthlands.replaced(server)`, nunca a chave da dimensão. `clientReplaced` chega ao cliente pelo pacote `HearthGate.Here`. Saiu `WorldCardsScreen`.
- **Agente B-75**: modelo em `tools/agent_1100_model.py` (formas e textura) → `agent_1100_model.js` (Blockbench: monta e anima) → `tools/bbmodel_to_java.py`. Golpes em `AgentB75Entity` (`STATE_SLAM`, `STATE_SWEEP`, `STATE_PUNCH_2` novos; `AIM` e `MARKS`
  sincronizados), luzes em `client/renderer/AgentLights`. Barra: `client/cutscene/AgentBossBar`, peças recortadas da folha por `tools/agent_bar_1100.py`.
- **Base** em `worldgen/base/`: `AgentBasePlan` desenha tudo; a estrutura continua com o id `otherside:agent_camp`. Blocos, receitas e textos: `tools/base_1100_assets.py`. O gerador de acampamento do `AssetGenerator` e os `.nbt`/`.snbt` saíram.
- Demos novas em `WildsDemo`: `base`, `duel` (todos os golpes, a Sobrecarga e a queda) e `fresh` (cria um mundo novo e anota onde se nasce, vila, chefes e renascimento).
- Nascer num mundo novo: a primeira vila era sempre a do meio do mapa, e se ali houvesse mar nascia-se num pedaço de grama no oceano, sem vila. Agora `Villages.firstSite` procura em volta a região com terra boa mais próxima, e a vila é construída ainda na
  tela de criação (`Hearthlands.placeSpawn`). No Overworld as Terras do Lar usam o ruído `minecraft:overworld`, não o de biomas grandes da dimensão antiga: com ele os desertos dos chefes ficavam longe demais. O livro procura os chefes até 320 chunks (5120 blocos).
- Chefes do deserto mais perto: os desertos são 1 a 6% da terra e quase todo lugar era recusado por um canto na água. Pirâmide: `spacing` 34→22, `separation` 12, até 3 dos 9 cantos na água (as fundações atravessam). Base: 30→16/8, até 2 cantos, e nunca a menos de
  7 chunks de onde cabe uma pirâmide (`AgentBaseStructure.byPyramid`; os números repetidos em `SunPyramidStructure.SPREAD` são cobrados por `testAgentBase`). Medido na demo `fresh`, de cinco lugares de dois mundos: 17 de 20 buscas acharam, de 370 a 4.930 blocos
  (antes a pirâmide falhava em 4 de 5, num raio de 5.120). Em mundos antigos o livro pode apontar para um deserto já visitado onde a construção não nasceu: as novas só aparecem em terreno novo.
- Mundo que ficava "salvando" para sempre (2 de umas 8 rodadas da demo `fresh`): falha do Minecraft 1.21.1. Um terreno solto e pedido de novo enquanto ainda é gerado (morrer ou se teleportar e sair logo) põe a sua descarga de volta na fila a cada tentativa, e ao fechar
  `ChunkMap.processUnloads` esvazia a fila sem limite de tempo: nunca sai dela, e o trabalho que terminaria o terreno não roda. `mixin/core/ChunkMapMixin` faz cada volta tentar só o que já estava na fila. Achado com `jstack` no travamento; `testWorldClosesWithLandInTheMaking` monta o caso e falha sem o mixin.
- Demo `fresh`: `-PfreshSeed=<semente>` repete um mundo; `-PfreshSites` fotografa também a pirâmide e a base dele. A de `172972035785900` tem o mar no meio (com biomas grandes).
- Cutscene do agente: o título cinza vira as letras vermelhas da barra no caminho até ela (`AgentBossBar.arrive`).
- **Não testado**: a luta jogada de verdade por uma pessoa (dificuldade dos golpes novos), vários jogadores, servidor dedicado, e tentar quebrar a pirâmide à mão no cliente (só por GameTest).

### 1.99.0 — Livro de Aventuras, Guardiã no trono, sprites novos; saem o combate e o vampiro (2026-12-28)
- Pedido: "Refaça o modelo do Dune guardian igual a referencia. Faça maior a estrutura [...] sentada em um trono antes de começar a bossfight, com uma cutscene. Refaça as texturas dos blocos [...]. Retire o bloco de spawn dela. [...] do tamanho
  do player. Adicione Bossbar estilo a que eu mandei [...]. Retire o menu f6 e adicione um livro [...] desenhos em preto e branco dos mobs do mod [...]. Retire o sistema de combate, e a raça vampiro. Refaça os sprites de todos os itens do mod (so os de pixel art)".
  Entendido assim: a barra mantém o nome real dela, não "Akhenaten"; as três joias são os terços da vida; as armas do combate e o Sangue de Vampiro saem junto com os sistemas; os ferimentos ficam, mas só golpe de chefe fere (`Injuries.onDamage`).
- **Guardiã**: modelo e animações em `tools/dune_guardian/`; dorme no trono (`STATE_THRONE`), acorda com jogador no salão e desce (`STATE_DESCEND`). `SunThroneBlock` no lugar do altar (o id antigo é apelido: vira trono vazio). Na 1.98 o linho do torso
  sumia no jogo por ter as faces viradas para dentro. Pirâmide: `worldgen/pyramid/`; blocos: `tools/dune_199_blocks.py`; textos e dados: `tools/dune_199_assets.py`; barra: `client/cutscene/DuneBossBar`.
- **Livro de Aventuras** (`client/book/`): `BookScreen` desenha as páginas fora da tela (`TextureTarget`) enquanto a folha vira e as põe numa malha curva, sem mistura (a transparência já foi resolvida na textura). `BookChapters` tem o que era das abas do F6.
  `AdventureBookItem.welcome` entrega um por mundo (marca no `PERSISTED_NBT_TAG`). Saíram `MagicScreen`, `RacePage`, `ReincarnationPage` e a tecla F6.
- **Desenhos**: `SketchPress` (demo `sketch`) fotografa cada criatura em fundo preto e branco e tira a transparência da diferença; `tools/book_199_sketches.py` faz contorno, hachura e três quadros com o traço tremido.
- **Sprites**: `tools/items_199_sprites.py`, 98 ícones em 32×32 feitos de formas com relevo, luz do alto à esquerda, seis tons por material e sem pixel solto. De fora: texturas de modelos 3D, a Asa Serafim (retrato do modelo) e o próprio livro.
- Demos novas em `WildsDemo`: `book`, `sketch`, `throne` (e `dune` no tamanho novo). O número de cada passo (`client(n, …)`) é a espera **depois** dele, não antes.
- Quem entra num mundo já vem com o livro na mão: GameTest que precisa da mão vazia limpa o inventário antes (`testPetStayAndRecall`).
- **Não testado**: a luta jogada de verdade por uma pessoa (dificuldade com ela pequena), vários jogadores, e carregar um mundo antigo com armas do combate ou jogador vampiro.
- **Remoção**: `combat/`, `client/combat/`, `RaceSkill`, `VampireBloodItem`, vozes da Saf sobre o assunto, 17 testes e quase 190 textos. `world/Senders` ficou com os envios que outros pacotes usavam. `Memory` perdeu pontos e habilidades de combate.

### 1.98.0 — Guardião das Areias e Mit refeitos, Pirâmide do Sol e a dança dos filhotes (2026-12-28)
- Pedido: "Adicione que os dragão filhote dançam com blocos musicais. Refaça o modelo da Mit usando essa imagem. Rework do Dune Guardian: modelo pela imagem (Blockbench), moveset novo com efeitos visuais, sons e partículas, e a estrutura
  para uma pirâmide gigante"; depois "olhos e partes do rosto separados para expressões e olhares" e "idêntico à referência, com generic model".
  Entendido assim: "blocos musicais" = bloco musical e também toca-discos; "a Mit" = a mais velha (`mit_older`), que é a da folha.
- **Modelos** (Generic Model de malhas; refazer apaga edições à mão): `tools/dune_guardian/` e `tools/mit_block/` têm `build.py` (formas e textura) → `model.js` (monta no Blockbench; o do Guardião pede também `motion.js`) → `export.js` (mesh, animações, textura).
  Rode cada `.js` num eval separado. As formas comuns estão em `tools/dune_guardian/shape.py`; o esqueleto e as animações da Mit ainda vêm de `tools/mit_adult/motion.py`. Folha: `F:/Mod/assets/DuneGuardianFolha.png`; projetos:
  `GuardiaoDasDunas.bbmodel` e `MitMaisVelha.bbmodel` (o antigo: `MitMaisVelha_1.97.bbmodel`). O jogo desenha **um lado só** de cada face: peça chata precisa olhar para fora (`shape.py` acerta pelo `side`), senão some no jogo e aparece no Blockbench.
- **Guardião**: `DuneGuardianEntity` (estados `STATE_*`, tempos iguais aos de `motion.js`: mude os dois), `SandworkEntity` (marca, onda, lua, pena, obelisco, brasa), `GuardianPose` (pose, expressão por golpe, olhar), `DuneGuardianRenderer` (rastros, raio, sol, clarão),
  `Light` (formas de luz), `SandworkRenderer`. Sons: `tools/dune_198_sounds.py`; texturas, textos e dados: `tools/dune_198_assets.py`. O colar não brilha na fúria (de longe parecia um sorriso).
- **Pirâmide** em `worldgen/pyramid/`: `SunPyramidPlan` desenha tudo a partir da semente (as salas **antes** dos corredores, que abrem as portas nelas), `SunPyramidPiece` põe no mundo, `SunPyramidStructure` escolhe o lugar (terreno com até 22 blocos de desnível).
  O id da estrutura continua `otherside:desert_sanctuary` (missão e localizar). Saíram o modelo antigo, a pedra arremessada, o `.nbt` e o gerador do santuário.
- **Dança**: `NetherDragonEntity.music` ouve os eventos do jogo de nota e de toca-discos; `hear`, `DANCING`, `DanceGoal`; animação `dance` em `tools/dragon_195_model.js`.
- **Shader**: o ouro saía verde porque o brilho do metal (`f0` em `lit.fsh` e `deferred2.fsh`) era cortado canal por canal, o que mudava o matiz; agora é dividido pelo maior canal. E em `deferred2.fsh` o espelho dos metais coloridos perde a cor do céu.
- Retrato da Mit mais velha na conversa: a cabeça segue menos o mouse (`MitOlderRenderer`).
- GameTests novos em `PyramidGameTests`: a pirâmide inteira a pé (todos os baús, cofre só depois da morte), despertar, golpes, mergulho, penas, obeliscos, sol com sombra, outros golpes e dança. O da pirâmide achou as portas das salas do norte tapadas (corrigido).
- Demos: `dune` (luta), `pyramid`, `dance`, `radiant` (Mit).
- **Não testado**: a luta jogada de verdade por uma pessoa (dificuldade), nem com vários jogadores.

### 1.97.0 — Dragão só nasce filhote, adulto menor, e menus e cartas animados (2026-12-28)
- Pedido: "O dragão so pode spawnar filhote, e do tamanho de antes. Diminui o tamanho do dragão adulto. Melhore as cartes e menus (como o menu F6) sempre com animações dinamicas".
  Entendido assim: "filhote" é o `NetherDragonEntity` (tamanho da 1.95), "adulto" é o Colossal.
- **Dragão**: `finalizeSpawn` do `NetherDragonEntity` nunca sorteia a versão bebê (que encolhia o modelo); os ovos dos colossais saíram (`/summon` ainda os cria). `ColossalDragonEntity.TEXELS` 6 → 10 é o tamanho; mudou ele, mude
  junto a caixa em `OtherSide.colossal`, `mouth`, distâncias de seguir e pousar, passos e a câmera em `DragonClient`. `testDragonsSpawnSmall` cobra os tamanhos.
- **Animação dos menus** em `client/gui/`:
  - `Motion`: relógio (`time`, `dt`), molas e transições guardadas por chave (`spring`, `ease`, `hover`, `kick`, `count`), curvas (`out`, `back`, `smooth`) e desenho (`glow`, `disc`, `ring`, `line`, `runner`, `sheen`, `motes`, `aurora`,
    `burst`, `ripple`). `flat(true)` desenha tudo num plano só (cartas dos mundos: sem isso as camadas disputam profundidade e piscam).
  - `ScreenMotion`: o que vale para todo menu do mod sem ele saber (entrar, sair, anel do clique, moldura dos encaixes, faísca do item que chega). **Menu novo**: já ganha isso; ponha-o em `ownEntrance` se ele tiver a própria entrada, em `leaves`
    se puder ser desenhado depois de fechado, e em `accent` para a cor.
  - `MotionButton` (botões do jogo, `MotionButton.builder`), `MotionCycle` (botões de opção) e `MotionCard` (cartões com o próprio botão, usados em Combate, Raça e Reencarnação).
- **F6** `MagicScreen`: `layoutTabs` (a aba aberta com o nome inteiro, as outras no que sobra), céu por aba, rolagem por mola (`view` atrás de `scroll`), `watch` (compara níveis e seleção com o quadro anterior e solta faíscas), `fit`/`small` diminuem o texto
  antes de cortar, e a dica da carta fica ao lado (`beside`).
- `Motion.slide` e `Motion.clip`: texto que não cabe desliza até o fim e volta (`TechGui.small` e `MagicScreen.small`).
- Demo nova `screens`: abre todos os menus que abrem sozinhos (e Saf, Mit, lojas e trocas), fotografa entrada, mouse e saída (`scr_*`) e anota os quadros por segundo. A `colossal` agora apaga os dragões deixados por rodadas anteriores (montava num
  soterrado).
- Conferido nela e em `menu`, `worlds` e `colossal`, com shader: 54 a 75 quadros por segundo com menu aberto, 57 sem menu, na mesma cena.
- **Não testado**: menus em escalas de interface muito grandes, e dois jogadores num servidor.

### 1.96.0 — Dragão colossal, Bastião Gelado e a chegada às Terras do Lar (2026-12-27)
- Pedido: cartas do mundo só na primeira entrada e sem piscar; renascer nas Terras do Lar ao morrer lá, sempre em terra; animação de surgir com o corpo sendo construído; portais do Nether lá; bastião
  gelado no bioma do Nether; dar nome ao dragão domado; evolução do dragão, com item, no colosso da folha do Marco (gelo e vermelho), montável.
- **Cartas** `hearth/HearthGate`: `firstTime` guarda `DEALT`/`PICKED` no `PERSISTED_NBT_TAG` do jogador (a morte apaga o resto dos dados; era essa a causa). Quem já tem tempo de jogo no mundo não é perguntado.
  `WorldCardsScreen`: o piscar era disputa de profundidade entre as camadas da carta e o alvo do mouse mudando com a carta inclinada.
- **Morte**: `PlayerRespawnPositionEvent` decide pelo jogador que morreu (`comesBackHere`): morreu lá e não tem cama lá, ou veio de lá e não tem cama nenhuma. O jogador novo não traz os dados do antigo, por isso a versão
  anterior falhava.
- **Terra firme** `Hearthlands.land`: anéis crescentes pelo ruído do terreno, depois os blocos de verdade; sem terra em 400 blocos, põe um tapete de grama.
- **Portais** `BaseFireBlockMixin` (acender) e `NetherPortalBlockMixin` (a volta leva a `HearthGate.fromHearth`: o último dos dois mundos em que a entidade esteve).
- **Surgir** `client/hearth/SkinShards` (a skin em fragmentos, cada um com o seu caminho e hora) e `LightRebirth` (câmera, círculo, faíscas, assentar). As partículas do chão são poucas de propósito: muitas `END_ROD` com o bloom do shader
  escondiam o corpo.
- **Modelo**: `tools/colossal_dragon_196_model.py` → `.js` (no Blockbench) → `python tools/bbmodel_to_java.py blockbench/colossal_dragon.bbmodel ColossalDragon colossal_ice_dragon`. A crista é nua onde se senta e no começo do
  pescoço, senão tapa a visão em primeira pessoa. Refazer apaga edições à mão.
- **Dragão** `nether/ColossalDragonEntity` (estende `NetherDragonEntity`), sopro `DragonOrbEntity`, pacotes e painel `Dragons` + `client/nether/DragonScreen`, teclas e câmera `client/nether/DragonClient`. Evolução em `NetherDragonEntity`
  (`beginEvolving`, `EVOLVE_TICKS`, `roomToEvolve`), desenhada por `NetherDragonRenderer`. Dano de parede e de queda em quem monta é cancelado em `Dragons`.
- **Bastião** `nether/FrozenBastion{Structure,Piece,Plan}`: o plano é por funções (`cave`, `house`, torres, salão…). `testFrozenBastion` anda por ele todo e cobra que os 8 baús sejam alcançáveis. `IceSpiresFeature` não faz espinhos nos
  chunks de um bastião. Não aparece onde haja fortaleza ou bastião do jogo.
- Texturas, receitas, saque, estrutura, sons e textos: `tools/world_196_assets.py`.
- Demos: `colossal`, `bastion` e `worlds` (cartas, chegadas pedidas sobre a água, morte e renascimento, portal de ida e volta; o servidor de GameTest não tem as Terras do Lar). Conferido nela: chegadas sobre a água, todas em terra;
  renasce lá morrendo lá e no Nether; o portal acende e volta para lá.
- **Não testado**: dois jogadores montados num servidor de verdade.

### 1.95.0 — Vilas por dentro, gelo no Nether, monstro de gelo e dragões (2026-12-27)
- Pedido: arrumar as construções avançadas das vilas (interiores sem sentido, partes quebradas, terreno engolindo a casa); parallax na grama; animação deitada e sons prontos para o tigre; bioma de
  gelo com espinhos gigantes no Nether; monstro de gelo e dragão (com variação de neve) pelas folhas do Marco, no Blockbench.
- **Terreno**: `Village.blendAround` lia a altura da beira do lote no mundo; com chaminé na beira, lia o topo dela e amontoava terra até lá. Agora usa o chão do próprio lote (`floorOf`). Vilas antigas:
  `layout`/`LAYOUT` no save e `refit`, que refaz cada prédio uma vez (guardando o que há nos baús) e tira os montes; chamado por `Villages` com a vila carregada.
- **Interiores** `VillageBuilds`: escadas (`flight`), `ground`/`upstairs` por função. Quem confere é `VillageGameTests`: anda por todos os prédios, níveis, estilos e sementes a partir da rua e cobra que toda
  porta, cama, baú e canto seja alcançável; que nada fique sem apoio; que numa vila plana inteira não haja terra acima do chão.
- **Grama** `lib/material.glsl` (material 10029): o relevo agora vale em todas as faces, e a franja verde do lado é mais alta que a terra.
- **Tigre**: `deitar` refeita em `tools/tiger_193_model.js`; sons cortados por `tools/tiger_195_sounds.py` das gravações em `F:/Mod/assets/sons_tigre` (créditos abaixo). **Não rode** `tiger_193_assets.py sounds`: ele
  refaz os sintéticos.
  - Créditos (freesound.org, todas CC0): 263115 "Tiger Roar", de lauramellis; 439280 "Angry tiger.wav", de schots; 811790 "Tiger roar female", de eZZin.
- **Bioma** (`nether/`): `FrozenSpires` acrescenta o bioma à fonte do Nether quando o servidor vai subir (`ServerAboutToStartEvent`, `mixin/core/MultiNoiseBiomeSourceMixin` + `ExtraBiomes`), sem trocar o JSON da dimensão,
  para conviver com datapacks. O jogo lista os biomas possíveis e as features antes disso (ao checar o mundo): `BiomeSourceMixin` e `refreshFeaturesPerStep` refazem as duas listas. `FrozenGroundFeature` congela o que o gerador do Nether fez; `IceSpiresFeature` faz os espinhos. Vale para chunks novos.
- **Luz do bioma** `client/FrozenLight` (+ `LightTextureMixin`): o mapa de luz do Nether é laranja e a neve ficava marrom; lá dentro ele esfria aos poucos, com ou sem shader. No shader, `lib/lighting.glsl` só dá o
  tom quente das lâmpadas onde chega luz de lâmpada e, onde o mapa de luz é frio, esfria esse tom e segura a cor da lava em volta. O monstro tem luz própria mínima (`IceMonsterRenderer.getBlockLightLevel`).
- **Testes de vila**: o mundo dos GameTests fica salvo entre rodadas; quem constrói longe da estrutura do teste precisa de terreno novo a cada vez.
- **Modelos**: `tools/mob_model.py` e `mob_model.js` são o comum (caixas pintadas texel a texel; montar no Blockbench). `tools/ice_monster_195_model.py`/`.js` → `python tools/bbmodel_to_java.py blockbench/ice_monster.bbmodel
  IceMonster ice_monster`; `tools/dragon_195_model.py`/`.js` → `... blockbench/nether_dragon.bbmodel NetherDragon red_dragon`. O `.py` também escreve os olhos do monstro e a pele `snow_dragon.png`. Refazer apaga edições à mão.
- **Dragão** `NetherDragonEntity`: uma classe, dois tipos (`red_dragon`, `snow_dragon`). `startles` diz quanto cada jogador o assusta (pela velocidade, direção, distância e se está agachado); com `GROWL_AT` rosna, com `ATTACK_AT`
  ataca, e depois de 8 s de sossego desiste. Tem dois navegadores (chão e ar) trocados por `setFlying`. No modelo, cada pose traz as asas dobradas ou abertas, e os pesos somam sempre 1.
- **Monstro** `IceMonsterEntity`: arremesso (bola sai no tique 13 de 24) e garras (7 de 18); mudou a animação? mude os números.
- Dados, texturas dos blocos, sons (eventos do jogo com outro tom) e textos: `tools/frozen_195_assets.py`. Shader: `glowing_ice` na luz 10016, `frozen_netherrack` como pedra.
- Demo: `-PcutsceneDemo=frozen` (paisagens, o monstro, os dois dragões e uma luta); `-PcutsceneDemo=houses` (cada prédio das vilas inteiro, depois cortado no 2º andar e no térreo).

### 1.94.0 — Sistema de Corda e a mancha da baleia (2026-12-26)
- Pedido: investigar a mancha escura nas costas da baleia e montar um sistema de tecnologia pelo documento "Sistema de Corda" do Marco.
- **Mancha**: o mapa de sombras é distorcido (mais detalhe perto do jogador), mas a distorção só é aplicada nos vértices. Numa face muito grande (as costas da baleia, uns 3×5 blocos) o meio
  ficava numa profundidade errada e a face sombreava a si mesma. `program/shadow.vsh` agora passa a posição sem distorção (`straight`) e `shadow.fsh` grava em `gl_FragDepth` a profundidade
  certa do ponto do mapa. Comparado antes e depois na bancada (`shaderpacklab`), de cima, de lado e de perto.
- **Escopo**: tudo do documento até "Máquinas e linhas de produção". Ficaram para depois, um de cada vez, como ele mesmo pede: fadiga e sobrecarga, lubrificação, ressonância, autômatos e torre do relógio.
  O documento marcava o item tambor como pronto, mas ele não existia no projeto; foi criado agora.
- **Pacote `clockwork/`** (cliente em `client/clockwork/`):
  - `ClockConfig`: todos os números, num config de servidor próprio (`otherside-corda.toml`, enviado a quem entra). Leia sempre com `ClockConfig.of`, que devolve o padrão enquanto o arquivo não carregou.
  - `ClockNet`: a rede. Quem precisa de giro pede (`draw`), da máquina para as fontes. Os caminhos são achados uma vez e guardados até algum bloco de corda ser posto, tirado ou virado (`changed`); `searches` conta as
    buscas (o teste cobra). A energia é conservada nas engrenagens; só o comprimento perde (`keeps`). Um bloco entra na rede por `Part` (lados, se deixa passar, engrenagem) e a entidade dele por `Source`/`Pulsed`.
  - `KineticBlock`/`KineticBlockEntity` (base; `turn` guarda e envia a velocidade só para o desenho), `ShaftBlocks`, `Generators`, `Stores` (suporte e contrapeso), `Controls` (escapamento, cames, sino), `Carriers`
    (esteira, braço), `ClockMachine` (as cinco máquinas, tipo em `MachineKind`), `DrumItem` (energia no componente `otherside:wound`), `ClockRecipe` (tipo de receita `otherside:clockwork`).
  - **Cames**: o cilindro encostado numa máquina ou num braço os comanda (`Cammed`). Braço: 1 pega, 2 gira à direita, 3 solta, 4 volta. Máquina: 1 alimenta, 2 trabalha. O braço troca tambor gasto por cheio
    (`DrumHolder.trade`); mostrado um tambor cheio a ele, só pega cheios (e vice-versa).
  - Uma máquina atrás de um escapamento faz uma operação por pulso; cada pulso custa 1 de energia.
- **Desenho**: os modelos têm uma parte parada (JSON comum) e as peças que giram à parte (`models/block/clockwork/part_*`, registradas em `ClockClient`), desenhadas por `ClockRenderer`. Tudo olha para o norte.
  Texturas, modelos, receitas, loot, tags e textos: `python tools/clockwork_194_assets.py`.
- **Shader**: material novo 10037 (metal do sistema de corda; só brilha o que é cor de fogo).
- Receitas das máquinas não aparecem no livro de receitas; a tela da máquina mostra o que vai sair, e as dicas e o bestiário dizem o que cada uma faz.
- Demo: `-PcutsceneDemo=clockwork` (monta a oficina no céu e tira as fotos `clock_*`) e `clockworkfloor` (monta e fica aberta).

### 1.93.0 — Tigre, árvores novas das Terras do Lar e a água sem tremeluzir (2026-12-26)
- Pedido: acabar com o tremeluzir antigo dos efeitos de água; um mob pela folha de seis vistas (tigre em voxel), feito no Blockbench, que aparece na selva do outro
  mundo; refazer melhor todas as árvores do outro mundo. **"Outro mundo", para o Marco, são as Terras do Lar** (a outra carta da escolha de mundo), não a Dimensão
  Espiritual.
- **Água**: as partículas deitadas na superfície (onda, espuma, gota) gravavam profundidade e disputavam o mesmo plano entre si. Agora usam `client/WaterSheet`
  (translúcida, sem gravar profundidade) e ficam um pouco mais altas quanto mais longe da câmera (`WaterEffects.FlatParticle`). A névoa da baleia também usa a `WaterSheet`.
- **Modelo do tigre**: `tools/tiger_193_model.py` (52 caixas, textura 256×128 com os mapas `FLANK`, `FACE`, `TEMPLE`, `CROWN`) → `tools/tiger_193_model.js` (monta no
  Blockbench com 8 animações; salva `blockbench/tiger.bbmodel` e `F:/Mod/assets/Tigre.bbmodel`) → `python tools/bbmodel_to_java.py blockbench/tiger.bbmodel Tiger tiger`.
  Refazer apaga edições à mão; para levar uma edição à mão, rode só o último passo.
- **Tigre** `entity/TigerEntity`: posturas sincronizadas (`PROWL`, `STALK`, `ROAR`, `RUN`, `POUNCE`, `REST`) que `client/model/TigerModel` mistura entre si; `HuntGoal`
  (espreita, corre, agacha, salta), `RoarGoal` (aviso a `WARN` blocos; depois do rugido fica encarando o jogador) e `RestGoal`. Ataca quem está a menos de `TOO_NEAR`, ou a menos de `STILL_NEAR` depois do aviso.
  Os biomas são os do Overworld, então quem o limita às Terras do Lar é `checkTigerSpawnRules`.
- **Árvores** `hearth/tree/`: `HearthTree` (20 tipos, três deles da bétula violeta, e o desenho de cada um), `TreeSketch` (galhos, nuvens de folhas, espirais; nenhuma folha fica longe demais de um
  tronco) e `HearthTrees` (acha o tipo pela configuração da árvore, confere o espaço, põe os blocos e roda os decoradores). `ConfiguredFeatureMixin` troca a árvore na
  hora de gerar, só nas Terras do Lar (mudas também). Cogumelos gigantes não mudaram.
- **Vilas**: `Village.fellTree` derruba só a madeira ligada ao tronco e `prune` tira o que ficou no ar (galhos sem tronco, folhas sem madeira, cipós, neve, chapéus de
  cogumelo); antes sobravam pedaços de copa flutuando junto ao muro. `groundY` desce até 44 blocos à procura do chão. A chegada às Terras do
  Lar usa `groundY`, para não pôr o jogador em cima de um galho.
- Ver as árvores sem abrir o jogo: `./gradlew treeReport` e `python tools/tree_report.py` (folhas em `build/trees/`).
- Sons, dados e textos do tigre: `tools/tiger_193_assets.py`. Demos: `-PcutsceneDemo=tiger`, `trees` (as matas, bioma por bioma) e `clearing` (uma vila
  nova na mata, vista de cima).
- As árvores são baratas (cerca de 0,4 ms cada). O que trava a chegada a uma região nova das Terras do Lar é fundar a vila (uns 18 s numa vila inteira, a maior parte
  gerando e medindo o terreno: `Villages.roughness`, `Village.sampleGrade`); já era assim.
- A mancha escura nas costas da baleia (com o Other Side Shaders) foi resolvida na 1.94.0.

### 1.92.0 — Baleia-jubarte (2026-12-26)
- Pedido: um mob pela folha de cinco vistas (pixel art de uma jubarte), feito no Blockbench, que aparece no oceano e no outro mundo, com o jogador podendo
  andar em cima, e efeitos de água quando sobe à superfície.
- **Modelo**: `tools/whale_192_model.py` (caixas e textura 256×128, 1 unidade = 1 pixel) → `tools/whale_192_model.js` (monta no Blockbench, com as animações
  `nadar`, `boiar` e `cantar`; salva `blockbench/humpback_whale.bbmodel` e `F:/Mod/assets/BaleiaJubarte.bbmodel`) → `python tools/bbmodel_to_java.py
  blockbench/humpback_whale.bbmodel HumpbackWhale humpback_whale`. Refazer apaga edições à mão; para levar uma edição à mão, rode só o último passo.
- **Pose** `whale/WhalePose`: escala 3; seis peças (cabeça, tronco, traseiro, cauda, ponta, leque) com as mesmas juntas do modelo. É ela que diz onde cada peça
  está, para o desenho, as costas sólidas, os efeitos e as partes que se acertam (`WhalePart`). Mudou junta ou caixa do modelo? Mude `JOINT`/`BODY` nela.
- **Andar em cima** `whale/WhaleBack`: o corpo vira colunas estreitas (`shapes`, pedidas pelo `EntityGetterMixin`); no fim de cada tique do mundo (`settle`)
  quem está em cima é levado com a peça sob os pés. O jogador é movido só pelo próprio cliente; no servidor ele não colide com ela. Por isso `ColossusFloatingMixin`
  não o expulsa por "voar". A visão gira com ela a cada quadro (`WhaleEffects.onFrame`): sem isso, quem andava "reto" saía pelo lado.
- **Mente** `whale/HumpbackWhaleEntity`: `CRUISE`, `RISE` (sobe `HEAVE` acima do nível e assenta), `SURFACE` (respira; fica enquanto houver alguém nela),
  `DIVE` (primeiro inclina, `TIPPING`, e a cauda sai da água).
- **Água** `client/WhaleEffects` (jorros e espuma por estação do corpo quando as costas furam a superfície, pingos, rastro, jato) e
  `client/renderer/WhaleWaterLayer` (lâminas de água escorrendo, `whale_water.png`). Seguem `ParticleSettings`, com um mínimo de 0,45: aparecem mesmo com ele desativado.
  A camada usa `GlowRenderTypes.film` (não grava profundidade: sem Iris o mar é desenhado depois e sumia atrás dela, deixando linhas pretas). O renderer usa a luz
  de cima das costas, porque a posição dela fica dentro da água, onde é escuro.
- **Aparecimento**: `biome_modifier/humpback_whale_spawns.json` (`#minecraft:is_ocean`, peso 3); como a Dimensão Espiritual e as Terras do Lar usam os biomas do
  Overworld, vale lá também. Precisa de 13 blocos de água e de nenhuma outra num raio de 96. Ela não conta como criatura espiritual (não precisa de visão para ser vista).
- Sons, textura da água, dados e textos: `tools/whale_192_assets.py`.
- Demos: `-PcutsceneDemo=whale` (tudo), `whaleride` (andar nela), `whalewater` (só a subida).

### 1.91.1 — Vozes novas da Mit mais velha, uma por idioma (2026-12-23)
- Pedido: trocar a voz dela por uma em inglês e outra em português (Fish Audio; os ids estão em `SPEAKERS`, `tools/mit_voice.py`).
- Sons `voice.mit_older.<idioma>.<fala>` em `sounds/voice/mit_older/<idioma>/`; quem escolhe é `OlderMitQuest.voice(key, idioma)` (`LANGUAGES`; fora do pt_br, inglês,
  como o texto). A Mit da fonte continua com uma voz só, em português.
- `mit_voice.py` grava três falas por vez e refaz tudo se a voz mudar; memória em `tools/mit_older_voice_lines_<idioma>.json`.
- Pedido também: aumentá-la um pouco. `MitOlderEntity.GROWN` (1,13) vale para o modelo, a caixa de colisão e a câmera da cutscene.
- Ela ficava de costas: o corpo seguia a cabeça (`BodyRotationControl`) quando ela olhava em volta; agora só `tick` vira o corpo e ela não olha à toa.
- A voz inglesa é lenta: `MitDialogueScreen.pace` digita o texto a 0,45 letra por tique (0,8 em português).

### 1.91.0 — Mit mais velha no jogo, Atlas Radiante e ilhas novas (2026-12-23)
- Pedido: busto melhor e sem estrelas; pô-la num canto secreto da ilha da fonte; ela melhora o livro das ilhas (Atlas Estelar) com cutscene, abrindo mais
  ilhas e folhas; modelo novo para o livro normal e outro para o melhorado; voz dela pelo Fish Audio.
- **Entidade** `mit_older` (`entity/MitOlderEntity`, filha de `MitEntity`; `client/renderer/MitOlderRenderer`): `parada` + `falar`, e `melhorar` durante o rito.
- **Canto secreto** `worldgen/plaza/PlazaNook`: pedra em (-48, -30), escada para oeste, gruta com centro em (-74, -30) e piso 14 abaixo do chão. Ela é posta por
  `FountainPlaza.populateNook`. A dimensão da ilha passou a `fountain_grotto`.
- **Conversa** `world/OlderMitQuest` (etapas `NO_ATLAS`, `OFFER`, `AGAIN`, `DONE`, `CHAT`; pacotes `Say` e `Ready`). O livro nunca sai do inventário: no
  tique `AtlasRite.CHANGE` (156 de 260) o Atlas Estelar vira `radiant_atlas` na mesma casa (nome e dados mantidos).
- **Tempos** em `world/AtlasRite` (os mesmos da animação `melhorar`, de `tools/mit_adult/motion.py`): `book(t, ...)` diz onde o livro está, quanto está aberto e virado.
  O livro é desenhado pelo renderer dela, com `mesh/star_atlas.json` e `mesh/radiant_atlas.json` (ossos `capa`, `lombada`, `folhas_E`, `folha_1..6`...). Câmera,
  sons e tela em `client/cutscene/AtlasRiteCutscene` (`KEYS`: câmera em blocos à direita, acima e à frente dela).
- **Livros**: `python tools/star_atlas_model.py [star_atlas] [radiant_atlas]` faz `.bbmodel`, modelo do item, texturas e malha com juntas.
- **Mundos** `StarAtlas.Place.radiant`: só abrem com o Atlas Radiante no inventário (`StarAtlas.carriesRadiant`), sem chave. As Terras do Lar usam `Hearthlands.travel` e
  não contam como ilha. `crystal_garden` e `star_observatory`: `world/RadiantIsles`, `worldgen/radiant/` (`RadiantPlan`, `CrystalGarden`, `StarObservatory`).
- **Folhas** `world/AtlasLeaf` e `client/AtlasPagesScreen`. Dados e todos os textos: `tools/radiant_191_assets.py`.
- **Voz**: `tools/mit_voice.py` agora tem duas vozes (`SPEAKERS`); memória das falas dela em `tools/mit_older_voice_lines.json`.
- **Cores**: ela e o livro do rito são desenhados sem a luz do lugar (`GlowRenderTypes.glowingOneSided`, com culling), como a Mit, porque a luz quente da gruta
  os amarelava; com outros pacotes de shader, `entityCutout`. Os brilhos do rito são quadradinhos do renderer (`motes`), não partículas (que tapavam a câmera).
- Demos: `-PcutsceneDemo=radiant` (tudo), `radiantrite` (gruta e cutscene), `radiantisles` (livros e ilhas).

### 1.90.8 — Mit mais velha corrigida: pose T, chave reta, mãos novas e texturas desenhadas (2026-12-23)
- Pedido: chave torta, buraco no topo do cabelo, mãos esmagadas, texturas melhores (como as da folha) e pose T. Continua **fora do jogo**.
- **Chave torta**: as malhas seguiam o contorno da folha em cada vista. Agora chave, roda e auréola são peças rígidas num plano só (`gold.py`, classe `Gold`).
- **Buraco no cabelo**: o corte não fechava no topo; `BOB` em `figure.py` agora começa num anel quase fechado na coroa.
- **Mãos**: refeitas em `clothes.py` (`hand`, `digits`): palma com volume, dedos separados com unhas, meia-luva, pedra nas costas da mão.
- **Texturas**: nada mais é projetado da folha (saíram `tracing.py` e `sheet/`, estão no commit da 1.90.7). Cada peça tem um pintor que
  desenha linhas e formas nítidas com `ink.py` (`Ink`: `see(vista, pontos)` recebe pontos em pixels da folha; `line`, `shape`, `wash`, `beads`).
- **Pose T**: o repouso dos ossos (`GROUPS` em `build.py`) é a pose T; a postura da folha fica em `STANCE` e é a animação `parada` no quadro 0.
  Para comparar com a folha use `parada`, não o repouso.
- **Teste instável corrigido**: `testStarAtlasStaysOnTheIslands` falhava às vezes porque os jogadores de teste nascem em volta do spawn do mundo e ele via o Atlas
  largado por `testAtlasRefusedDropIsSentBack`; agora um só conta o que é dele e o outro limpa o que deixou no chão.
- 108 malhas, 24,7 mil faces, textura de 4096 px no Blockbench e 2048 px no mod. Folga das mãos com roda, chave e saia medida em `parada`, `andar` e `flutuar`.

### 1.90.7 — Mit mais velha traçada da folha, com dedos, e exportada para o mod (2026-12-23)
- Pedido: deixar muito parecida com a folha de cinco vistas (rosto, cabeça e corpo) e funcional, com dedos que dobram, para importar no mod.
  Ela **ainda não é uma entidade** nem aparece no jogo: falta decidir o que ela será (NPC, chefe, companheira).
- As cores vêm da própria folha: `tools/mit_adult/sheet/view0|1|2|4.png` (frente, 3/4, lado esquerdo, costas) são projetadas nas malhas por
  `tracing.py` (`kinds`: que cores cada peça aceita; o que a folha não mostra é preenchido por `fill`). `cel.sheet(traced=dict(kind, views, skip, ...))`.
  Os `key.png` e `halo.png` antigos saíram: chave, roda e auréola são malhas novas (`Cast` em `clothes.py`).
- 95 malhas, 16,8 mil faces, textura de 4096 px no Blockbench. `DRAFT=1` = rascunho rápido; `PART=head,sleeves` = só algumas partes.
- Esqueleto de 46 ossos: cada dedo tem dois (`indicador_D` e `indicador_ponta_D`; também `polegar`, `medio`, `anelar`, `minimo`; `_E` na esquerda) e
  fecha girando só em Z: negativo na mão direita, positivo na esquerda; 0 = mão aberta. Painéis da saia em `painel_D`/`painel_E`.
  A animação `testar_articulacoes` (10 s, só no Blockbench) mexe tudo, dedo por dedo.
- **Exportar**: com `MitMaisVelha` aberta no Blockbench, rode `tools/mit_adult_export.js`; grava `mesh/mit_older.json`, `mesh/mit_older_anim.json`
  (`parada`, `andar`, `flutuar`, `falar`) e `textures/entity/mit_older.png` (2048 px). Edição à mão vai para o mod só com ele. Lê-se com
  `BlockbenchMesh` e `MeshAnimation`, como o Little Angel.
- **Para desenhá-la**: `RenderType.entityCutout` (com culling), nunca `NoCull`: cada pano tem um lado só e o forro é outra malha.
- Limites conhecidos: a chave e os lados das pernas e do pescoço, que a folha não mostra bem, têm cor preenchida; com a coxa muito erguida
  a saia é atravessada (ela não tem ossos para isso).

### 1.90.6 — Mit mais velha: ajustes de fidelidade (2026-12-23)
- Pedido: ajustar o modelo antes de pô-lo no jogo. O jogo não mudou.
- Cabelo (`figure.py`, `hair`): mechas de `half`/`locks` com ponta curva e sombra em folha (`leaf`), vão da orelha, pontas soltas que nascem sob a superfície.
- Mangas (`clothes.py`, `sleeves`): facetadas (`sheet(flat=True)` em `cel.py`), barra em pontas com tira escura, emblema da luva maior.
- Chave (`key`): três anéis torneados (`Chave aneis`); `hoop(shown=...)` ajusta a pintura ao aro e os furos ficaram livres. Sapatos mais baixos, com salto.

### 1.90.5 — Mit mais velha do zero, pela folha de cinco vistas (2026-12-23)
- Pedido: apagar o modelo antigo e refazer o mais parecido possível com a imagem enviada (frente, 3/4, lado, 3/4 de costas, costas).
  O jogo não mudou: ela ainda não é uma entidade.
- O antigo (`tools/mit_lowpoly/` e o `.bbmodel` dele) saiu; está no histórico do git até a 1.90.4. Os `.blend` em `F:/Mod/assets` ficaram.
- Modelo: `F:/Mod/assets/MitMaisVelha.bbmodel` e a cópia `blockbench/mit_older.bbmodel`; 121 malhas, cerca de 12 mil faces, textura única de 2048 px.
- `python tools/mit_adult/build.py [saída]` refaz tudo e **apaga edições à mão**. 1 unidade = 10 px da folha (chão em y = 702, meio em x = 150).
  `low.py` = malhas, atlas e escrita; `cel.py` = sombra de desenho calculada pelas normais suaves (`sheet` pintado, `solid` em rampa de cor);
  `figure.py` = corpo, rosto (`face_chart`, `relief`), cabelo (`bob`, franja com borda recortada por transparência);
  `clothes.py` = roupa, botas, chave, roda e auréola; `motion.py` = animações; `build.py` = grupos e pose (mão na cintura por `aim`).
- `key.png` e `halo.png` são recortes da textura da Mit original (`Mit.bbmodel`); a chave é geometria com essa pintura projetada (`Forged`).
- Animações: `parada`, `andar`, `flutuar`, `falar`. Conferido no Blockbench: solas a no máximo 0,08 do chão ao andar.

### 1.90.4 — Mit mais velha: rosto, cabelo e roupa refeitos (2026-12-22)
- Pedido: rosto parecido com as duas bases enviadas; roupa sem a parte dos ombros e dos braços; cabelo e roupas refeitos.
- Rosto (`body.py`): `HEAD` (crânio largo, queixo pequeno), `relief` (nariz, órbitas, lábios, queixo), olhos em `face_chart`.
  Pálpebras e boca aberta são pedaços do rosto com outra pintura, **escondidos dentro da cabeça** (grupos `palpebras` e `boca`);
  as animações os trazem 0,52 para a frente, com chaves `step`. Animação nova: `falar`.
- Cabelo (`hair.py`): mechas dobradas que azulam nas pontas (`lock`, `CAP`), presilhas de estrela.
- Roupa (`outfit.py`): sem bolero, mangas bufantes e mangas de sino; blusa cavada (`under_arm`) e colete azul (`vest`). As luvas ficaram.

### 1.90.3 — Mit mais velha do zero no Blockbench, low poly (2026-12-22)
- Pedido: em vez do Blender, um modelo low poly no Blockbench, com o corpo e os olhos dos desenhos do Marco e roupas melhores.
  O jogo não mudou: ela ainda não é uma entidade.
- Modelo: `F:\Mod\assets\MitMaisVelha.bbmodel` (de trabalho) e `blockbench/mit_older.bbmodel` (cópia no repositório); formato
  livre, cerca de 6 mil faces, 24 ossos (a pose do desenho está na rotação dos grupos), textura única de 2048 px embutida.
- `python tools/mit_lowpoly/build.py [saída]` refaz tudo e **apaga edições à mão**. `low.py` = malhas, pintura, texture atlas e
  gravação do `.bbmodel`; `body.py` = medidas tiradas do desenho (`TORSO`, `LEG`, `ARM`, 1 unidade = 20 px) e o rosto; `hair.py`;
  `outfit.py`; `motion.py` = `parada`, `andar` (pés apoiados por `legs_down`) e `flutuar`. A direita dela é +X (`_D`).

### 1.90.2 — Mit mais velha com base nova (2026-12-22)
- Pedido: refazer a base do modelo por dois desenhos do Marco (corpo andando; olhos grandes). O jogo não mudou.
- `kit.grown`/`tall`: as roupas são cortadas nas medidas antigas e, no fim, as pernas são alongadas (`RISE`) e a cabeça reduzida
  (`SMALL`); os ossos passam pela mesma conta. Larguras do corpo em `TORSO` e `LEG` (`outfit.py`): cintura mais fina, quadril e
  coxas mais largos, ombros mais estreitos. Cerca de 7,5 cabeças de altura. O corpo só existe onde a roupa deixa ver.
- Olhos refeitos em `face_texture.py`; franja mais curta. Ações: `Pose andando` (a do desenho, ativa) e `Flutuar`.
- Versão anterior guardada em `F:\Mod\assets\MitMaisVelha_antiga_1.90.1.blend`.

### 1.90.1 — Parallax de perto e a Mit mais velha no Blender (2026-12-22)
- **Parallax sumindo de perto** (`program/lit.fsh`): a direção da textura vem de `dFdx`/`dFdy` da posição e da UV, e o limite
  fixo `1e-14` descartava o produto quando um pixel cobria menos de uns 0,0025 bloco (perto; em Full HD, mais longe ainda).
  Agora as derivadas são divididas pelo próprio tamanho, e `squared()` encaixa a direção nos eixos do mundo (de perto a UV
  tem pouca precisão e o relevo tremeria). Conferido em fotos antes/depois de 0,5 a 3 blocos (parede, tijolo, piso, tábuas).
- **Construtores parados** (`HearthBuilderEntity.due`, também no `HearthVillagerEntity`): o `canUse` pedia `tickCount % 10 == 0`, mas
  `Mob.serverAiStep` só procura objetivos quando `tickCount + id` é par, então quem tinha id ímpar nunca trabalhava. Era a
  causa das falhas intermitentes de `testHearthBuilderHammers`. **Nunca** use `tickCount % n == 0` num `canUse`; use `due`.
- **Mit mais velha** (modelo de Blender, estilo anime; **não está no jogo**): `F:\Mod\assets\MitMaisVelha.blend`, feito do zero por
  `tools/mit_older/`. Para refazer: `python face_texture.py <pasta>/face.png`, `python lace_texture.py <pasta>/lace.png` e
  `blender -b --factory-startup --python tools/mit_older/build.py -- <pasta>/mit.blend all` (`RAYS=0` pula as sombras dos
  vãos, para testar rápido). Refazer apaga edições à mão.
  - `kit.py` (curvas, lofts, materiais, contorno, sombra dos vãos no atributo `ao`), `head.py` (rosto, cabelo), `outfit.py`
    (roupa, chave, auréola), `rig.py` (ossos em português, `.E`/`.D`, ação `Flutuar` de 5 s).
  - Os materiais são emissivos: a luz vem do vazio `Luz da Mit` (mova-o para mudar o lado iluminado), não das lâmpadas.
  - Cerca de 400 mil faces: para o mod seria preciso uma versão simplificada. Os dedos e o rosto não têm ossos próprios.

### 1.90.0 — Other Side Shaders refeito: PBR, parallax, reflexos, TAA, água, luz e céu (2026-12-22)
- **Passes** (`shaderpacks/otherside/shaders`): shadow (+ `shadowcomp`, `shadowcomp1`) → gbuffers → `deferred` (sombra dos
  cantos e luz rebatida) → `deferred1` (borra e aplica; nuvens) → `deferred2` (reflexos; copia a cena para a água) → água →
  `composite` (debaixo da água, luz no ar, neblina) → `composite1` (TAA; exposição no `.vsh`) → `composite2` (foco e
  borrão, só se ligados) → `final` (nitidez, brilho, lente, curva de cor).
- **Buffers**: 0 cena; 1 histórico do TAA (alfa = exposição; não é limpo); 2 cantos e luz rebatida; 4 cópia do mundo sólido;
  5 superfície (parte ambiente, distância, céu aberto, força do espelho); 6 material (normal, cor, lisura e metal).
- **Materiais** (`lib/material.glsl`): a altura, a lisura e o metal saem da textura e da categoria do bloco (ids 10020–10036
  no `block.properties`; 10003/10005 folhas e flores brilhantes do mod; 10040 itens de metal). Um pacote LabPBR é detectado.
  Grama e parecidos só têm relevo na face de cima (senão a lateral rasgava).
- **Gerador**: `tools/shaderpack_190.py` escreve as listas de blocos e itens, os arquivos-guia da raiz e de `spirit/`, os perfis e
  menus novos e os textos. Rode-o ao criar um passe, um bloco (`MOD`) ou uma opção (`TEXTS`, `NEW`, `PROFILES`).
- **Raízes espirituais** (`client/SpiritRoots`): o Iris não desenha shader próprio de mod. Com um pacote ligado, elas usam o
  shader do feixe do sinalizador com alfa 252 (`PACK_MARK`); `program/unlit.fsh spiritRoots` as reconhece e anima.
- **Efeitos do mod**: `gbuffers_lightning` (golpes, raios, rastros) e os aditivos (`RenderType.eyes`, feixes) brilham com
  `EFFECT_GLOW`; o que já é claro ganha menos, senão estourava em branco.
- **Espuma**: `WaterEffects.edges` não solta espuma na margem quando o Other Side Shaders está ligado (ele desenha a sua).
- **Nuvens**: a densidade desiste cedo onde a nuvem está rasgada e reusa a cobertura na luz. Com as opções do Marco (nuvens
  no máximo), de 55 para 187 fps em 1280×720 na RX 7600.
- `PARALLAX_DEPTH` virou `PARALLAX_RELIEF`: o valor antigo salvo na instância (0.10) deixaria o relevo fraco.
- **Bancada** `-PcutsceneDemo=shaderpacklab`: o jogo fica aberto e obedece a `run/pack_lab.txt` (`reload`, `quit` ou
  `nome hora clima espera posição>alvo [comandos]`), com fotos `lab_*`. O pacote é recarregado das fontes.
- **Verificado no jogo** (Iris 1.8.14 + Sodium 0.8.13): perfis Simples, Médio, Alto e Ultra, as opções salvas do Marco e
  recursos desligados, tudo sem erro de compilação; Overworld, Terras do Lar, Dimensão Espiritual, Castelo no Vazio, magias e
  combate. Fps em 1280×720: Simples ~550, Médio ~300, Alto ~200.
- **Não verificado**: outros pacotes de shader com as raízes, pacote LabPBR de verdade, Nether, End, ilha da cidade e a instância do CurseForge.

### 1.89.0 — escolha do mundo em cartas, renascer da luz, painel animado, baús cheios, verde amarelado (2026-12-21)
- **Portão** (`hearth/HearthGate`): três pacotes opcionais.
  - `Choose` (servidor → cliente) é enviado no login, se o cliente tem o canal e o jogador está no Overworld ou nas Terras
    do Lar.
  - `Chosen` (cliente → servidor) leva o jogador com `Hearthlands.travel` ou `home`.
  - `Rise` (servidor → clientes a até 96 blocos) desenha o renascer.
  - `rise(player)` segura o jogador no lugar e cancela o dano por `RISE_TICKS = 120`. O tick é o `ServerTickEvent` (o tick
    do próprio jogador vem da conexão, e o jogador falso dos testes não tem).
  - A morte nas Terras do Lar fica marcada (`otherside_died_in_hearthlands`); no respawn, o jogador volta para lá e renasce.
- **Cartas** (`client/hearth/WorldCardsScreen`):
  - abre no primeiro tick com o mundo carregado;
  - desenhada só com `fill` em décimos de unidade de carta;
  - as cartas são distribuídas, viram, sobem e se inclinam (`Axis.YP`/`XP`); a escolhida vai ao centro com um clarão;
  - não abre nas demos.
- **Renascer** (`client/hearth/LightRebirth`):
  - o corpo é baixado em `RenderPlayerEvent.Pre`;
  - o círculo e o pilar usam `RenderType.eyes` (aditivo), em `AFTER_PARTICLES`, com as texturas `textures/misc/rebirth_glow.png`
    e `rebirth_beam.png` de `tools/hearth_189_assets.py`;
  - partículas `END_ROD`, `GLOW`, `VIOLET_MOTE` e `ELECTRIC_SPARK`;
  - a camada `rebirth_flash` (`registerAboveAll`) faz o branco e a vinheta; o resto do HUD é cancelado em
    `RenderGuiLayerEvent.Pre`;
  - a câmera vai para terceira pessoa de frente e volta depois: o jogador olha para cima (`HearthGate.RISE_PITCH`, a câmera
    da frente fica acima), vira para a direção mais livre (`clearest`, 8 raios; senão copas e paredes jogam a câmera no
    rosto), a câmera fica a 7 blocos (`CalculateDetachedCameraDistanceEvent`) e mira o corpo (`ComputeCameraAngles`);
  - `RenderType.eyes` é aditivo `ONE, ONE` e ignora o alfa: a força vai na cor do vértice;
  - a tela de troca é deslocada para baixo por translação (desenho e mouse), porque o `MerchantScreen` calcula a própria
    posição; com a interface grande o painel fica baixo (46).
- **Painel** (`client/hearth/HearthTalk`):
  - `plate` é a plaquinha do mundo, sem fala;
  - `panel` é o painel completo da `TradeScreen`: cai com `back` (passa do ponto), tem anel que respira, `drawMark` com o
    movimento de cada emoção, ciscos e o balão com digitação, letra que sobe e cursor.
- **Baús** (`Village.stock`/`lootOf`): os baús e barris recebem `chests/village/village_*` do vanilla conforme o `Kind`.
  O `restock` passa uma vez nas vilas antigas (`stocked`, salvo).
- **Mato voando**:
  - `clearPlantsOn` tira as plantas (`Village.plant`: replaceable, `BushBlock`, flores, cana) antes de cortar o chão,
    nos dois cortes (grade e borda do lote);
  - `groundY` e a rua pulam flores.
- **Verde amarelado**: `Hearthlands.warm`, usado por `SpiritColors.spirit` quando o jogador está nas Terras do Lar. Só mexe
  em cores com o verde dominante.
- **Construtor**: se anda 80 ticks sem chegar mais perto da obra, vai direto (`HammerGoal.best`/`idle`).
- **Demo**: tela de troca (`hearth_trade_open`, `hearth_trade`), cartas (`hearth_cards`) e renascer (`hearth_rise_1..4`).

### 1.88.0 — bosque violeta rico, painel dos comerciantes, guardas-aldeões de verdade, vários construtores (2026-12-21)
- **Bosque**:
  - Blocos novos em `OtherSide`: `GLOWING_VIOLET_BIRCH_LEAVES` (`hearth/block/GlowingVioletLeavesBlock`, luz 9, solta
    `VIOLET_MOTE`), `VIOLET_CRYSTAL`, `GLOWING_VIOLET_CRYSTAL` e as flores `LILAC_BELL`, `STAR_LILY`, `AURA_BLOOM`
    (`hearth/block/VioletFlowerBlock`).
  - Os cristais vêm da feature `otherside:violet_crystals` (`hearth/VioletCrystalFeature`): uma agulha grande inclinada e
    2–4 menores, enterradas 3 blocos, com miolo brilhante e ametista na base.
  - Features novas, em `tools/hearth_186_assets.py`: `violet_grass`, `violet_bushes`, `violet_wildflowers` e
    `violet_crystals`. As folhas das árvores são um `weighted_state_provider` (20:1 com as brilhantes).
  - Texturas, modelos, loot, tags e lang em `tools/hearth_188_assets.py`. Ordem de execução: 186 → 187 → 188.
- **Aura**: partícula `VIOLET_AURA` (`client/VioletAura`); o próprio cliente a solta em volta do jogador no bioma
  (mais à noite; nada com partículas no mínimo).
- **Painel dos comerciantes** (`client/hearth/HearthTalk`):
  - camada de HUD acima da hotbar quando a mira está num `HearthVillagerEntity` a até 7 blocos;
  - mostra retrato, nome, profissão, emoção (`hearth/village/Mood`) e a fala (`villager.otherside.line.*` e `say.<mood>.*`),
    escrita aos poucos;
  - a `MerchantScreen` vira `HearthTalk.TradeScreen`, com o painel em cima.
  - O aldeão guarda `NAME` e `FEELING` sincronizados. Sem customName: o antigo "Nome · Personalidade" migra ao carregar.
  - Emoção: assustado (ferido ou monstro a 10 blocos), empolgado (troca recente), com sono (noite), senão a da personalidade.
- **Guardas e construtor**:
  - `HearthFolkModel.createBodyLayer` = `VillagerModel.createBodyModel` sem os braços cruzados, com dois braços
    (manga em 44,22 e mão em 44,38), camada `otherside:hearth_folk`;
  - `HearthFolkRenderer` desenha o `villager.png` do jogo, a túnica `type/plains.png` e por cima a roupa
    `hearth_guard.png`/`hearth_builder.png`, no molde do aldeão (`hearth_188_assets.py`).
- **Obras** (`Village`): os campos `job*` viraram uma lista de `Job` (tipo, lote, nível, índice, planta, forma, construtor,
  `carry`).
  - `claim(uuid, now)` dá a cada construtor uma obra própria. Praça, ruas, muralha, derrubada e terreno são exclusivos.
  - Um lote só anda quando o seu construtor martela (`Job.hammer(now, skill)`; habilidade 0,7–1,5).
  - `builderSite` dá a volta no lote e procura chão firme perto da altura do lote.
  - `Villages.populate` mantém `VillagePlan.builders(level)` = 1 + nível/2 construtores; os que sobram vão embora.
- **Terreno**:
  - `Villages.site` escolhe o candidato mais plano (`roughness`);
  - `Village.sampleGrade`/`gradeOf` faz uma grade de 4 blocos, 6 passadas de média 5×5 e praça plana com rampa de 28 blocos;
  - **cuidado**: a grade lê a altura do **gerador** (`getBaseHeight`, `OCEAN_FLOOR_WG`), não o heightmap. Os chunks em
    volta de uma vila recém-fundada quase nunca estão gerados, e o heightmap ali dá o fundo do mundo. Na primeira versão
    a grade saiu em y −40…−65 e o construtor cavou as ruas em valas até perto do fundo. `gradeStep` agora nunca corta nem
    aterra mais de 12 blocos numa coluna;
  - árvores em chão cortado caem inteiras (`Village.fellTree`: troncos e folhas não colocadas, até 12 de lado e 40 de
    altura), também na derrubada. Antes sobravam árvores em pilares de terra e copas soltas no ar;
  - o trabalho tipo 4 (`gradeStep`) corta ou aterra cada coluna com peso pela distância do que a vila constrói;
  - a base do lote é a mediana do chão da frente.
  - Vilas antigas carregam com `graded = true` (não mexe).
- **Crescimento**:
  - `VillagePlan.REACH = 92`, bairros de fora (`OUTSKIRTS`, 16 lotes fora da muralha, liberados nos níveis 4–5);
  - ruas até 91;
  - `villagers(level) = 4 + 3·nível`.
- **Demo** (`-PcutsceneDemo=hearth`): ganhou o painel (`hearth_talk`) e uma galeria com todos os prédios em todos os níveis
  (`Village.gallery`, `hearth_gallery_<n>_<tipo>`).
- **Testes**:
  - novos: `testHearthVillageGradeSmooth`, `testHearthBuildersShareWork` e `testHearthMerchantPanelAndForest`;
  - `testHearthBuilderHammers` monta a vila sem `found` (não lê 200×200 blocos de terreno) e com `builderCalled` no
    futuro;
  - `testHearthVillagePlan` aceita os lotes de fora.

### 1.87.0 — vilas pela seed, terreno suave, variações, construtor e guardas-aldeões (2026-12-21)
- **Sem vilas vanilla**: a dimensão usa o gerador `otherside:hearthlands` (`hearth/HearthGenerator`, um
  `NoiseBasedChunkGenerator` cujo `createState` filtra os structure sets com estruturas `minecraft:village_*`). Mundos
  já criados podem manter o gerador antigo no level.dat; os chunks já gerados mantêm o que tinham.
- **Vilas pela seed e fora de vista** (`Villages`): o lugar de cada vila já vinha da seed (`site`); agora ela é fundada a
  `FOUND` = 420 blocos do jogador. Antes pede os chunks com um ticket (`TICKET`, raio `AREA`), funda quando estão todos
  carregados (`pending`/`foundPending`) e constrói até a idade inicial (`startAge`: pela seed, níveis 1–5; a primeira vila
  só 1–2) a `PREPARE` = 6000 blocos por tick (`Village.ready` = false até acabar). A viagem por comando constrói a primeira
  vila na hora (`prepareNear`). `/ots village found` começa do zero.
- **Terreno** (`Village.shape`/`blendAround`/`builtOn`, `Canvas.noise`): perto do prédio (2 blocos) o lote é plano; mais
  longe o chão volta em rampa (smoothstep) à altura natural; fora do lote, 5 blocos de suavização em terreno livre (não
  em outros lotes, ruas ou praça); nas reformas a terra em volta fica como está (só some o que o nível antigo tinha). A
  derrubada de árvores só pega praça, ruas, lotes (+3) e a faixa da muralha. Praça e ruas de terra com ruído de manchas.
- **Variações** (`VillageBuilds.house`): `variant = hash % 3` por lote (comprida / oitão para a rua + `porch` / chalé de
  pedra + `woodshed`); `HOUSE` vai ao nível 4 (casarão: 3 andares, torre de 4, sacada de 2 de fundo), `TAVERN`/`LIBRARY`
  ao 3 (casa 4). `Lot.tier`: o nível 4 só com idade ≥ 4.
- **Construtor** `hearth/entity/HearthBuilderEntity` (MISC; `OtherSide.HEARTH_BUILDER`, item `BUILDER_HAMMER`):
  `HammerGoal` vai a `Village.builderSite` e martela (`HAMMERING` sincronizado; golpe a cada `STROKE` = 14 ticks, batida
  no `STRIKE` = 10, com som e partículas). A obra só anda rápido com ele (`Village.hammered`; `PACE` 1 / `RUSH` 3 blocos
  por tick); sem ele, 1 bloco a cada 20 ticks. Um por vila (`builderSeen` evita duplicar).
- **Guardas e construtor** com `client/model/HearthFolkModel` (geometria do ilager, `ModelLayers.VINDICATOR`, braços
  livres, chapéu = elmo/boné; martelada com antecipação e impacto) e `HearthFolkRenderer` (sai `HearthGuardRenderer`).
- **Bioma**: grama `0xC9B0EC`, folhagem `0xC4A6EE`, folhas `ramp('#b394e8')`; partícula `otherside:violet_mote`
  (`Hearthlands.VIOLET_MOTE`, `client/VioletMote`), probabilidade 0,0025.
- Assets: `tools/hearth_187_assets.py` (rode depois do `hearth_186_assets.py`): peles 64×64 no layout do ilager, martelo,
  partícula e textos. A pele do guarda saiu do script da 1.86.
- **Conferido por capturas** (`-PcutsceneDemo=hearth`): vila jovem, construtor martelando (`hearth_builder2`), guarda
  de perto, vila no nível 5, bosque lilás.

### 1.86.0 — Terras do Lar: bosque violeta, vilas que crescem, guardas e personalidades (2026-12-21)
- **Dimensão** `otherside:hearthlands` (`data/otherside/dimension/hearthlands.json`): gerador de ruído `minecraft:large_biomes`
  com a fonte de biomas própria `hearth/HearthBiomeSource` (`otherside:hearthlands`, registrada em `Hearthlands.BIOME_SOURCES`):
  usa o multi_noise do Overworld e troca as florestas de bétula (e manchas de floresta/planície/campina, ruído `patch` > 0,58)
  pelo `otherside:violet_birch_forest`. Só por comando: `/ots hearthlands go|back [alvos]` (`hearth/Hearthlands`; volta para
  onde estava, guardado em `otherside_hearth_return`). O servidor de GameTest não cria a dimensão; o teste monta a fonte à mão.
- **Bioma e árvores**: tudo gerado por `tools/hearth_186_assets.py` (bioma, `violet_birch`/`_giant`/`_young`, `violet_birch_mix`,
  `violet_birch_trees`, `violet_flowers`, modelos, loot, tags, lang, texturas). A ordem das features do passo 9 segue a do
  `birch_forest` (senão dá ciclo de features). Copa `fancy_foliage_placer` offset 2 (a `blob` de raio 3 fazia "cogumelos").
  Blocos `VIOLET_BIRCH_LEAVES` e `VIOLET_BIRCH_SAPLING` (`TreeGrower` "otherside_violet_birch").
- **Vilas** (`hearth/village/`): `VillagePlan` (37 lotes: praça, 24 à beira das 4 ruas em 3 anéis — nas ruas leste-oeste
  começam em 17 (`LOT_ALONG_X`) para não dividir a esquina com as norte-sul —, 12 de fazenda/curral nos quadrantes; níveis
  por dias `LEVEL_DAYS`), `VillageBuilds` (desenho de cada prédio por nível num `Canvas` local virado para o norte; regras da
  skill construcao-minecraft: enxaimel, base de pedra, andar saliente, janelas 1×2 com venezianas, chaminé com fogueira),
  `Village` (obra bloco a bloco de baixo para cima: primeiro derruba as árvores (`clearStep`, raio `WALL+3`), depois praça,
  ruas e postes, muralha, lotes novos e reformas; salva onde parou), `Villages` (SavedData `otherside_hearth_villages`;
  funda uma vila por região de 768 perto dos jogadores, 45% com muralha; bloqueia monstros naturais dentro da muralha ou
  perto da praça; explosões não quebram a vila), `Style` (materiais por bioma), `Personality`, `Trades`.
- **Aldeões** `hearth/entity/HearthVillagerEntity` (AbstractVillager; ofício, personalidade, nome "Nome · Personalidade",
  saudações `villager.otherside.greet.<p>.<0-2>`, ofertas por nível da vila e multiplicador da personalidade; o alegre faz
  promoção do dia) e **guardas** `HearthGuardEntity` (espada/escudo; atacam `Enemy` dentro da vila; à noite rondam a vila
  inteira). Renderers `HearthVillagerRenderer` (modelo e skins do aldeão vanilla) e `HearthGuardRenderer` (textura
  `entity/hearth_guard.png`, feita com a skill pixel-art-minecraft).
- **Comandos**: `/ots village info | grow <dias> [instant] | found [walled]`.
- **Skill nova** (fora do repositório): `~/.claude/skills/pixel-art-minecraft` (regras de pixel art e `scripts/pixel.py` com
  `ramp`, prévias e checagem de tile).
- **Conferido por capturas** (`-PcutsceneDemo=hearth`, `client/cutscene/HearthDemo`, fotos `hearth_*`: vila do ar, rua de dia
  e de noite, praça com guardas, bosque violeta). A demo mexe no mundo "New World": faça cópia e restaure.
- **Pendências**: as vilas vanilla ainda podem aparecer na dimensão; o bosque ainda não tem nada exclusivo além das árvores e
  flores.

### 1.85.0 — robô-coração, reconstrução, telas de venda e cidade (2026-12-03)
- Robô: `blockbench/rebirth_heart.bbmodel`, gerado por `tools/heart_185_textures.py` + `heart_185_model.js` e exportado por
  `heart_185_export.js` para `assets/otherside/robot/rebirth_heart.json` (lido por `client/city/HeartModel`).
- Reconstrução: `Rebirth.REGROW_TICKS` (sons e proteção no servidor) e `CityClient.renderReforming`; sons de
  `tools/rebirth_185_sounds.py`. Telas: `CityShopScreen`. Cidade: `PlazaCity` (sem carros, `street`, `hologram`,
  `clinging`, `rockBottom`); dimensão renomeada para `fountain_cyber`. Textos: `tools/neon_185_assets.py`.
- Teste novo: `testHeartRebirthAndRockUnderTheCity`. Conferido por capturas; não ouvidos os sons nem medido o FPS.

Pedido de 2026-12-03 ("Fazer tudo": os 4 itens novos do canvas do Obsidian, numa versão só, **1.84.0**) **concluído**.

- **Cidade** (`worldgen/plaza/PlazaCity` reescrita; `HALF` 150, `CZ` 406, `LOT` 50, `PlazaPlan.REACH` 560): 6×6 quarteirões (torres,
  torres com telão, gêmeas, galerias baixas), passarelas, ruas, carros, três lojas em quarteirões distantes. Na pegada do
  tabuleiro (`PlazaCity.covers`) `PlazaPlan.column` só monta a cidade (até `G`+140). Dimensão renomeada para `fountain_metro`.
- **Renascimento:** robô quadrado com 4 pernas (`client/city/CityClient`, caixas desenhadas em código; escala -0,75); carne e sangue
  se remontando (`CityClient.renderReforming`, `Rebirth.gore`); texturas em `tools/neon_184_assets.py`.
- **Portas:** `arcane_door` redesenhada + `celestial_`, `infernal_` e `druid_arcane_door` (selo animado, luz 7 trancada).
- **Árvore 3D:** `MagicScreen.project`/`byDepth`/`renderTree` (arrastar gira, botão direito move, rolagem aproxima).
- **Conferido por capturas** (`-PcutsceneDemo=city`): cidade, ponte, rua, loja, portas, árvore, robô e a remontagem do corpo.
- **Não conferido:** andar a cidade inteira a pé, girar a árvore com o mouse, FPS na cidade.

Pedido de 2026-12-03 ("1.83.0": o nó "Adicione" do canvas do Obsidian com três pedidos: cidade retro-futurista com Bytecoins,
armas, olho escâner e núcleo de renascimento; porta com tranca de magia; magia de escudo. O usuário pediu **uma versão só com
tudo**) **concluído**.

**Cidade** (`worldgen/plaza/PlazaCity`, `CZ` 312, `HALF` 52; ponte a partir de `GATE_Z`+3; `PlazaPlan.REACH` 370): três lojas
(`STALLS`, `PlazaMerchantEntity.Shop` SCRAPPER/ARMORY/CLINIC, `FountainPlaza.populateCity`); a grade do portão fica levantada;
a dimensão virou `otherside:fountain_neon`.

**Bytecoins** (`city/Bytecoins`: anexo copiado na morte, preços em `wares`, `deal`, quedas de sucata, `/ots bc add|set`), loja em
janela própria (`client/city/CityShopScreen`), saldo no F6 sob o título (`MagicScreen.renderHeader`). Armas: `city/TechGunItem`.

**Cyber:** `Implant.SCANNER_EYE` (`cyber/Scanner`, desenho em `client/city/CityClient`, tecla R, que também é usada pelo XRay e
pelo combate) e `REBIRTH_CORE` (parte CHEST; `cyber/Rebirth`: o "robô" é o próprio jogador encolhido com metade da vida,
desenhado como esfera; sem recarga; `/kill` e o vazio não são interceptados). Um implante por parte.

**Magia:** `magic/Barrier` (25/40/55 de resistência, 12 mana/s), `block/ArcaneDoorBlock` + `Spell.LOCK` (`LOCK` 0..3); o menu de
magias passou a 8 por linha. Assets: `tools/neon_183_assets.py`.

**Conferido:** 301 GameTests; `-PcutsceneDemo=city` (`client/cutscene/CityDemo`, fotos `city_*`; ela mexe no jogador do mundo
"New World": copie o mundo antes e restaure depois). **Não conferido:** jogar de fato (tiros das armas, compra com saldo, tecla R
à mão, porta sendo trancada pela magia no cliente) e a cor do robô sem shader (com Iris ele puxa para a cor da luz do lugar).

Pedido de 2026-12-02 ("1.82.0": "Melhore muito o Hotel de dentro, faça com detalhes como escadas, etc, ta muito simples. Arrume um erro que fica na perna do colosso", com uma imagem recortada da perna) **concluído**.

**Hotel por dentro** (`colossus/ColossusHotel`): o saguão virou um **átrio** (`atrium`): um vão pela laje do 1º andar (`WELL_U` 5, v de `WELL_V0` -99 a `WELL_V1` -62), com a **escadaria grande** de cada lado (`GRAND_V` -82, `GRAND_RISE` 9 degraus de 2 de fundo, de u 3 a 5: degrau branco, tapete vermelho no meio, base de carvalho, grade `FENCE` nos dois lados), vigas, dois **lustres** (`grandChandelier`), o jato da fonte (agora em v -72) e uma sacada de quartzo cinzelado com grade (`rail`) em volta. Para a sacada o corredor de trás do 1º andar ficou com 19 de largura (`BACK_W` 10: as suítes de trás começam em |u| 10; `suite(..., w)` recebe a distância da parede; a parede em v -45 abre na largura do corredor). **Escadas do meio:** tapete vermelho nos degraus, grades `FENCE` (pontas `GOLD_POST`) e lâmpadas; o vão tem grade de carvalho. **Decoração:** `painting` (quadros de 4 estilos), `lamp` (lâmpada embutida na parede), placas douradas nos pilares das portas, anéis de piso em volta da fonte, piano e lareira no saguão, mesas com toalha e lâmpada quente (`table`), lâmpadas penduradas e quadros no restaurante, suítes com criados-mudos, abajures, tapete de borda dourada, armário e estante, fliperamas coloridos (`arcade`), cortinas/palco/bomboniere no cinema, lâmpadas e um quadro nos corredores, jardim com sebes, pérgolas e uma fonte. Materiais novos no fim do enum: `BLUE_WOOL`, `YELLOW_WOOL`, `PURPLE_WOOL`, `ORANGE_WOOL`, `BLACK_WOOL`, `BRICKS`, `GLOWSTONE`, `CHISELED_QUARTZ`, `FENCE`, `GOLD_POST` (os dois últimos são postes, que colidem como células inteiras).

**A perna:** na captura do pedido viam-se degraus brancos nos dois lados do pé e musgo no meio. Eram as **garras** dos dedos (`CLAW`, calcita, grossas e curtas, que na grade de células viram montes de degraus brancos) e os apoios do pé (`ColossusParkour.pads`), que desciam pelo dedo do meio por cima das garras e deixavam tijolos, musgo e pontas brancas misturados. Agora as garras são finas (raio 2,5 e 2,0 nos de trás, mais curtas; `ColossusAnatomy.foot`), os apoios evitam as garras (`nearClaw`) e começam no chão ao lado da borda de fora do pé (a cadeia até a canela continua fechando, o teste da cadeia passa).

**Névoa de chuva:** dentro do hotel não vale mais (`ColossusSenses.indoors`, usado em `RainClient.onRenderFog`); era a neblina branca das capturas de andares altos (o jardim) que tinha ficado sem causa na 1.81.0 (a causa era a chuva forte, não confirmada por um teste a parte: nas capturas seguintes ela sumiu).

**Conferido** (`-PcutsceneDemo=colossus`, novas tomadas `hotel_atrium`, `hotel_atrium_up`, `hotel_balcony_l1`, `hotel_stairs`, `hotel_suite`, `hotel_leisure`, `hotel_gym`, `hotel_cinema`, `hotel_lobby_left/right`, `leg_foot`, `leg_foot_side`, `leg_shin`; as da perna esperam a perna ficar plantada, `viewPiece`): átrio, escadaria, escadas do meio, quadros, jardim e o pé com garras finas. `ColossusGeometryTest`: cada degrau da escadaria grande tem onde ficar e grade ao lado, as 19 metas a pé nos dois flancos continuam alcançáveis. **Não** foi jogado à mão, sem testar o multiplayer, e não se sabe se o "erro" do pedido era mesmo as garras (a imagem era só um recorte).

Pedido de 2026-12-02 ("1.81.0", "leia os arquivos do obsidian para atualizar") **concluído**: o nó `2fe8a3ea` de `Mods/Otherside/Adicionar.canvas`, ligado ao nó "Adicione" (`36a4c797`, que era só o título; o que faltava na 1.80.0), com as imagens `Pasted image 20261201211054` (corredor de hotel), `...211406` (planta de quatro andares) e `...20261202004631` (a parede da ilha com um retângulo vermelho) e o áudio `Colosso_respiração.mp3`: melhorar o hotel com as imagens e deixá-lo bem grande, fazer o colosso piscar lentamente, trocar o som de respirada, mudar o lugar de entrar (como na imagem) e deixar o parkour mais discreto.

**Hotel** (`colossus/ColossusHotel`, refeito): quatro andares no tronco, lajes em `LEVELS` (y 99, 108, 114, 120; teto da cobertura 128), interior u de -30 a 30 e v de -100 a 40 (61 x 141), a camada sob cada laje é um forro escuro. **Térreo:** saguão com fonte (`POOL`) e pilares brancos de pés dourados, balcão de recepção (a recepcionista em (0,5; 100; -53,5)), sofás, lojinhas (vitrines) e, na frente, o restaurante com quatro balcões e cozinha atrás (os `KEEPERS` de comida em v 31,5). **1º:** suítes de dois lados do corredor (tapete vermelho sobre branco), 8 por lado. **2º:** sala de lazer (bilhar e fliperamas), biblioteca, cinema (tela e fileiras), café, área infantil. **3º:** academia, sauna, spa e o jardim com piscina, árvores e flores. **Escadas:** três lances por lado (`FLIGHTS`, u 22 a 25) com o vão aberto sobre os últimos degraus e grade; as vigas do teto páram antes delas. Materiais novos no fim do enum: `CONCRETE`, `POOL` (azul claro: a água é só azulejo), `GREEN_WOOL`.

**Entrada:** a galeria (7 de largura, v -64) sai da parede do hotel até a face da ilha (`mouth`, achada na pedra) em y 99, com a moldura da porta (pilares e dourado) e um terraço de pedra (`stage`) até |u| 80; os túneis de baixo saíram. Só o flanco direito (+u, o da perna) tem como subir: o **píer** (`PIER_Y` 84, o antigo balcão) no fim do parkour e **quatro degraus na parede** (`LEDGE_Y`, `LEDGE_V`) até o terraço, todos na mesma distância da parede (a garra de cada um num plano), a 3 de altura um do outro.

**Parkour discreto** (`ColossusParkour`, `ColossusMaterial.GRIP`): os degraus e apoios são `TUFF_BRICKS`, sem a tampa de quartzo; a garra é `mossy_cobblestone` (era cobre); os degraus da canela têm 3 de largura (eram 5) e alternam ±2. O píer é o novo destino das `pads`.

**Piscar:** `ColossusParts.blink(time)` (0 aberto, 1 fechado; a cada 260 ticks: 18 fechando, 8 fechado, 22 abrindo, suavizado) e duas peças novas, as pálpebras (`LIDS`, `ColossusAnatomy.lid`: placa de pedra com borda de basalto presa na borda de cima do poço do olho): aberta, deitada para trás sob o teto do poço; fechada, em pé na frente do olho (gira em X de 90 a 0 graus). O brilho dos olhos (`ColossusEffects`) apaga com o piscar. `COUNT` subiu para `LIDS + 2`.

**Som:** `sounds/colossus/breath.ogg` (a gravação do Obsidian, mono; saíram `groan1/2.ogg`); o evento passou de `colossus.groan` para `colossus.breath` (legenda "Respiração do colosso"), tocado a cada 700 ticks, sem variar o tom. `tools/colossus_178_assets.py` não gera mais os roncos.

**Conferido** (`-PcutsceneDemo=colossus`, com Iris, 74 a 75 fps com 590 mil quadros): saguão, restaurante (as pessoas nos balcões), corredor, entrada vista de fora (a porta na parede com o tapete vermelho), o parkour (as pedras da perna quase não se vêem), o olho aberto e fechado (`colossus_eyes_shut.png`, as duas pálpebras cinzas sobre os olhos). `ColossusGeometryTest`: 19 metas a pé em cada flanco (térreo ao jardim e à sauna) e a cadeia de garras do chão até o terraço, pé plantado. **Não** foi jogado à mão, os sons não foram ouvidos, o agarrar (a perna mais as pedras da parede) só foi medido por geometria e **o jardim do terceiro andar aparece com uma neblina branca na captura, sem causa achada** (o saguão, que fica mais baixo, não tem).

Pedido de 2026-12-01 ("1.80.0", "Leia os arquivos do obsidian") **concluído**: o nó **novo** `d0e068c5` de `Mods/Otherside/Adicionar.canvas` (e as imagens dele): tirar o quebrar do chão, item solto que não dá para pegar, folhas, morrer esmagado, onda de choque que faz pular, olho fundo, TNT que some, vibração só até 50 blocos, buracos nos flancos levando a um hotel chique (carvalho escuro e branco) com recepcionista e vendedores de comida, parkour numa perna com cantos para se segurar com o botão direito. (O nó `36a4c797`, só "Adicione", e a foto do paredão `914169bc` seguem sem pedido escrito: a foto foi tomada como o lado do colosso onde ficam os buracos.)

**Chão e abalo:** `ColossusPlan.printed` sempre falso (sem pegadas no terreno; partes já visitadas guardam as antigas); `ColossusSenses.step` só solta poeira e fumaça (saiu o entulho de bloco), abalo da câmera só até 50 blocos (`SHAKE_RANGE`) e um pulinho de quem está no chão a até 40 (`JUMP_RANGE`).

**Esmagar:** `ColossusIsle.crush` (a cada tick do servidor): para cada pé descendo (`treading`), quem tem o corpo (esticado 0,8 para cima) tocando as células do pé leva 1000 de dano `cramming` (criativo não morre). `ColossusRide.touches` testa uma peça só.

**TNT:** o `PrimedTnt` que aparece no terreno oculto (`ColossusBuild`, `EntityJoinLevelEvent`) é levado para onde o colosso está, e `ExplosionEvent.Detonate` chama `ColossusBuild.bombed`: quebra os blocos postos em volta (pela resistência e a distância) e deixa o chão do mundo inteiro. Conferido no jogo: o TNT aceso aparece em cima do colosso, explode e leva os blocos.

**Item que não dava para pegar, duas causas:** (1) o servidor não tem o colosso embaixo do **jogador** (o cliente o segura), então o `aiStep` do jogador no servidor o deixava cair um bloco ou mais por tick e o item ficava fora do alcance da coleta (meio bloco para cima ou para baixo); agora `ColossusIsle` limita a queda de quem está sobre ele no `PlayerTickEvent.Pre`. (2) o item que encostava na quina de um bloco ligava o próprio `noPhysics` e o carregamento (`ColossusIsle.tick`) o pulava, deixando-o para trás; agora itens, orbes e TNT são carregados mesmo assim. O cliente também passou a carregar o item sozinho (o servidor só o atualiza de 20 em 20 ticks). `ColossusBuild.inPlot` ficou só na caixa de verdade (era qualquer x e z acima de 999.000, o que pegava os GameTests e os fazia falhar quando um deles ligava a ilha). Conferido no jogo: diamantes soltos ficam onde caem e são pegos sozinhos; os blocos quebrados são pegos andando.

**Folhas:** as copas ficavam pretas porque as próprias folhas contavam como sólido na oclusão e na sombra (`ColossusShade.blocks` e `dims`); agora deixam passar a luz, e o tom ficou mais claro (`ColossusMaterial`).

**Olhos fundos:** `ColossusAnatomy.eyes` cava uma cova de uns 17 blocos de fundo em cada olho, com anel de pedra escura, e o olho branco no fundo.

**Hotel** (`colossus/ColossusHotel`): salão de dois andares na barriga (chão em y=84 do referencial do tronco, u de −31 a 31, v de −72 a 16): vestíbulo com tapete vermelho e dourado, recepção (balcão e estantes), sofás e mesas, restaurante com quatro balcões (cozinheiro, padeiro, barman e confeiteiro), pilares, lustres, galerias com cinco quartos de cada lado e uma escada de cada lado. Dois túneis (v −64) saem para os flancos numa sacada de pedra com a ponta de garras. `ColossusMaterial` ganhou QUARTZ, PILLAR, STRIPPED, WOOL, RED_WOOL, BOOKS, GOLD e GRIP; os blocos do material agora são `Supplier` (não carrega `Blocks` ao iniciar), o que deixa testar a geometria sem o jogo (`ColossusGeometryTest`). O salão é iluminado de si (`ColossusMesh.face`: sombra mínima 0,86 dentro dele). **Gente:** `PlazaMerchantEntity` ganhou os cargos RECEPTION, BAKERY, BAR e SWEETS e `keep(slot)`: ela vai para o lugar do `ColossusHotel.KEEPERS` a cada tick (posição e rumo vêm do relógio), e `ColossusIsle.staff` (a cada 5 s, com jogador por perto) põe quem faltar e tira a duplicata. `MerchantPose` ganhou um gesto para cada cargo novo.

**Parkour** (`colossus/ColossusParkour`, `client/colossus/ColossusGrip`): a perna traseira esquerda tem peças próprias (`ColossusParts`). Os degraus e apoios são achados com a perna na metade da passada (`REFERENCE`): degraus de madeira com garra de cobre (`GRIP`) na canela, e apoios guiados (`pads`, subida gulosa pelas faces da coxa e do pé) do chão até a ponta da sacada, de modo que cada garra fique a no máximo 6 blocos da seguinte. `ColossusGrip.handle` (gancho `ColossusIsle.grip`): no ar, perto de uma garra, com o botão direito: pendura e vai junto com a peça; pular impulsiona (0,86 para cima e um pouco para onde olha); soltar o botão ou agachar solta. `ColossusFloatingMixin` não deixa o servidor expulsar quem está pendurado. Conferido: `ColossusGeometryTest` (a cadeia de garras do chão até a sacada com o pé no chão) e, no jogo, pendurado quatro segundos acompanhando a perna (uma vez).

**Conferido** (`-PcutsceneDemo=colossus`, com Iris, 73 a 75 fps com 521 mil quadros): hotel (salão, restaurante, átrio, quarto, sacada), cinco pessoas nos lugares, parkour visível subindo a perna até o buraco do flanco, olhos, folhas. **Não** foi jogado à mão, o agarrar ficou conferido uma vez só (as outras tentativas da demonstração caíram em cima de um degrau), os sons não foram ouvidos, nem o multiplayer, nem os cargos novos negociando.

Pedido de 2026-12-01 ("1.79.0", "Leia os arquivos do obsidian") **concluído**: o nó **novo** `1ca28654` de `Mods/Otherside/Adicionar.canvas`: muito mais detalhe e efeitos no colosso, sombra de oclusão e sombra normal, tirar água e boca, olho branco sem pupila, 3x maior, corrigir o atravessar, colocar blocos em cima (estilo Create: Aeronautics), tirar as vinhas de escalar.

**Forma:** o colosso agora é um conjunto de peças rígidas (`colossus/ColossusParts`: tronco com a ilha, cabeça, cauda, coxa/canela/pé x4, 12 pedras flutuantes), cada uma uma grade de células (`ColossusShape`, `ColossusMaterial`) esculpida por `ColossusSculpt` (elipsoides, membros, placas com juntas e runas), `ColossusIsland` (tronco e planalto) e `ColossusAnatomy` (cabeça sem boca, olhos `EYE`, cauda, pernas, pedras). Gerado em segundo plano no `FMLCommonSetupEvent`. `ColossusWalk`: ciclo de 360 ticks, volta de 12960, passada de ~40 blocos; o pé apoiado **não gira** (`footYaw`).

**Colisão** (`ColossusRide`): caixas de todas as peças (`getEntityCollisions`), `riding`/`carried` por peça, `escape` só quando o **meio** do corpo está dentro de uma célula (`inside`, medido no referencial da peça) e `settle` desencosta sobreposições pequenas. **Causa do atravessar:** só a ilha era sólida; depois, nos testes, o pé apoiado girando encostava no jogador (e o jogo deixa andar para dentro do que já está sobreposto) e um empurrão por caixa inchada fazia subir em paredes.

**Construção** (`world/ColossusBuild`): blocos **de verdade** num terreno oculto em x/z +1.000.000 da própria dimensão (célula local = bloco do terreno), chunks forçados; o uso chama `gameMode.useItemOn` no terreno com cópias do colosso em volta (apoio) e a visão girada para o referencial dele; o que muda é sincronizado (`ColossusPayloads`) e salvo (SavedData `otherside_colossus_blocks`); itens e sons do terreno são levados para onde o colosso está; `mixin/core/ColossusReachMixin` mantém baús e mesas abertos. Cliente: `client/colossus/ColossusBuilding` (mira por DDA na grade, usar, quebrar com desgaste, desenho). Sem areia/cascalho, camas e baldes; só no tronco.

**Desenho:** `ColossusMesh` monta (fora da thread de desenho) ~443 mil quadros em setores de 40 e sobe para VBOs (6 ms por quadro; refaz ao trocar texturas ou ligar/desligar shader); `colossus/ColossusShade` assa oclusão de canto, abertura e sombra projetada nas cores. A névoa nos VBOs é por setor sem shader (o shader do jogo mede a distância na malha) e pela névoa do próprio pack com Iris. `ColossusShadow` (sombra no chão, pelo mapa `MOTION_BLOCKING`, o único que o cliente tem), `ColossusEffects`, `ColossusPicture` (bestiário). Texturas novas e textos: `tools/colossus_179_assets.py`.

**Ilha:** altura 448; `ColossusPlan.WAY` 116, pegadas de raio 20 em dois anéis (`trodden`), morros foram para a borda, desembarque em (0,119,34) com `ColossusIsle.landing` subindo acima do terreno antigo.

**Conferido** (`-PcutsceneDemo=colossus`, com Iris): 75 fps (no limite) com o colosso inteiro à vista; 12 s nas costas sem escorregar (0,0 a 0,1 bloco); colocar tábuas, escada, tocha e baú, abrir o baú, quebrar (a tocha caiu junto), blocos mantidos ao reabrir o jogo; andar contra um pé sem entrar; sombra no chão medida com e sem. 290 GameTests passando (o antigo `testCombatGuardFromTheFront`, instável, falhou em algumas rodadas; o `testLittleAngelCarriesTheFightToTheSky` falhava quando um jogador falso de outro teste ficava perto, e agora afasta os outros antes de começar; a rodada final passou inteira). Sem shader, a demo também passou, com o colosso mais escuro e menos enevoado que com o pack. **Não** foi jogado à mão, os sons não foram ouvidos, **não** foi testado sem shader nem no multiplayer, e a construção não foi testada com redstone, fornalha ou muitos blocos.

Pedido de 2026-12-01 ("1.78.0", "Leia os arquivos do obsidian") **concluído**: os nós **novos** de `Mods/Otherside/Adicionar.canvas`: `31221261` (barra do Little Angel mais compacta e mais alta; animações do modo de combate refeitas com "key smooth") e `ee980fd6`, "Grande atualização" (ilha nova no Atlas, referência `Pasted image 20261201014401.png`, ~5x maior, mais cinza e com névoa; chefe colossal que carrega uma ilha nas costas, referência `...015347.png`, que não ataca, anda em trajeto fixo, dá para andar em cima, passos muito pesados).

**Barra:** `client/cutscene/AngelBarLayout` (medidas, sem classes de cliente, para o GameTest) + `AngelBossBar`: largura 48% da tela (250..330), letras no topo, subtítulo colado na moldura, asas 72% e mais baixas.

**Combate:** `combat/CombatPose` (a pose em 28 canais) e `combat/CombatClips` (cada golpe em quadros-chave com spline Catmull-Rom: antecipação, recuo, golpe, contato no tick do dano, continuação, assentamento, guarda; guardas por arma; espelho para a mão esquerda; combo começa na pose em que o golpe anterior estava). `CombatAnimator` só aplica as poses (e sobe/desce a defesa em 4 ticks). Os ticks e o dano (`Move`) não mudaram. Em primeira pessoa o agachamento não abaixa mais os braços (mudança feita depois da demo `combat`; não conferida em captura).

**Ilha do Colosso:** dimensão `otherside:colossus_isle` (`world/ColossusIsle`, `worldgen/colossus/ColossusPlan` e `ColossusGenerator`; raio 430, caminho plano em r=230 com pegadas, patamar de chegada em (0,119,160)); `StarAtlas.Place.COLOSSUS_ISLE` aberto a todos. Névoa em `ColossusSenses.onRenderFog` (começa a 34%, some em até 260) e céu liso `ColossusSky`.

**Colosso** (não é entidade no mundo): `colossus/ColossusWalk` calcula posição, rumo e cada pé a partir do `gameTime` (volta de 18000 ticks, passada de 180; pé plantado não escorrega; pé traseiro pisa na pegada do dianteiro), igual no cliente e no servidor, sem pacotes. `colossus/ColossusIsland` é a grade de blocos das costas; `colossus/ColossusRide` colisão, carregar quem está em cima, raízes (escalada) e empurrão dos pés. Colisão pelo `mixin/core/EntityGetterMixin` (`getEntityCollisions`); o jogador é movido e carregado **no cliente** (no servidor nada é somado para jogadores) e `ColossusFloatingMixin` evita o kick por voo. Desenho: `client/colossus/ColossusModel` (cerca de 42,5 mil quadros de texturas do próprio jogo) e `ColossusRenderer` (`RenderLevelStageEvent`, IK das pernas). `entity/ColossusEntity` (`island_colossus`) existe só para o bestiário e se descarta se for invocada. Sons sintetizados e JSONs: `tools/colossus_178_assets.py`.

**Limites:** só a ilha das costas é sólida (corpo, pernas e cabeça são atravessáveis; os pés empurram); não se coloca bloco nem mob anda por conta própria lá em cima; outros jogadores em cima dele (multiplayer) e itens largados lá não foram testados no jogo; o modelo é feito por código, não há `.bbmodel`.

**Demos e testes:** `-PcutsceneDemo=colossus` (viagem, colosso de vários ângulos, parado 12 s nas costas sem escorregar, andar, andar agachado, pular, subir a raiz, bestiário, Atlas, barra do anjo; 75 fps, no limite, com ou sem o colosso à vista) e `combat`. 287 GameTests passando. **Não** foi jogado à mão, os sons não foram ouvidos e a fluidez das animações não foi vista em movimento (só poses congeladas e capturas).

Pedido de 2026-11-30 ("1.77.0", "Leia os arquivos do obsidian") **concluído**: o nó novo `831a163e` de `Mods/Otherside/Adicionar.canvas` (voz da Mit; vendedores mais perto do balcão; Atlas que some ao largar; chave, escada e sala de mago com roupa na ilha da fonte; erros dos caminhos; imagens `Pasted image 20261130230557/231642/231715.png`) e o item **novo** acrescentado ao nó `554dafca` depois da 1.76.0 (a asa do Little Angel voar como o mod Do a Barrel Roll, W/S na velocidade, W duas vezes avança).

**Voz da Mit:** `tools/mit_voice.py` com a voz `570b3b9c665a451398cb2dfac081de6c`; as 20 falas refeitas com `--force`.

**Atlas que sumia** (causa): `LocalPlayer.drop` tira o item do inventário **no cliente** antes de perguntar ao servidor e não consulta `onDroppedByPlayer`; a recusa da 1.76.0 não mandava nada de volta. `AtlasKeeper.refusedDrop` reenvia o inventário. Conferido no jogo (`arcana`: sumiu no clique e voltou em seguida).

**Caminhos:** o caminho diagonal da ponte morria na praça num canteiro, na cerejeira de (20,-19) e num banco (os três saíram dali, `LAKE_WAY`); o píer começava em z=-8, numa vala que não chegava ao caminho leste (agora `PIER_FROM` -3, terreno plano em volta). O caminho sul para na grade do portão do castelo (de propósito).

**Vendedores:** `Stall.keeper()` a 1 bloco do balcão (era 2).

**Sala do mago** (`worldgen/plaza/PlazaWizard`): poço em (-52,52), baú no nicho (`chests/old_well`, sempre a chave); `block/ArcaneKeyholeBlock` no chão do coreto (indestrutível, `TURN` 0..9, a chave é gasta e o buraco fica aberto); escada de 33 meias-lajes em volta de um pilar; sala octogonal com piso em G-17, baú `chests/mage_room` com o traje. Os baús recebem a tabela pelo `setBlockEntityNbt` em `PlazaPlan.fill`. A dimensão virou `otherside:fountain_arcana`.

**Traje** (`armor/MageAttire`, `item/MageAttireItem`, `client/armor/ArchmageModel`, `tools/wizard_177_assets.py`): material com 2/5/4/2 de armadura; completo = `Magic.knowsGrimoireSpells` (Grimório dispensado, sem o bônus de poder dele) e XP x2; por peça -8% mágico (`witch_resistant_to`) e -15% divino (`DivineWard.isDivine`, soma com a Proteção Anti-Divina multiplicando). Só um baú por mundo.

**Voo** (`accessory/FlightFrame`, `client/accessory/SeraphFlight`, `mixin/core/EntityTurnMixin`): só planando com a Asa Serafim; mouse X rola, Y inclina, A/D 70°/s, curva pela inclinação até 45°/s, W/S de 0,35 a 2,2 blocos/tick, W duplo (7 ticks) = Avanço Serafim; câmera pelo `setRoll`, corpo girado no `RenderPlayerEvent`. `PlayerRendererGlideMixin`: o `acos` do jogo em `PlayerRenderer.setupRotations` dava NaN com a velocidade alinhada ao olhar e o corpo sumia. Não há opção para desligar o voo novo.

**Demo e testes:** `-PcutsceneDemo=arcana` (ilha, poço, sala, traje, Atlas, voo) e `arcanawing` (traje de perto e posições do voo). `testLittleAngelCarriesTheFightToTheSky` passou a rodar num lote próprio (`angelSky`): o jogador de outro teste atrapalhava. 280 GameTests passando (numa das rodadas finais o antigo `testCombatGuardFromTheFront` falhou uma vez, com o jogador de teste com 16 de vida máxima; passou nas duas repetições). **Não** foi jogado à mão: o voo não foi pilotado com mouse e teclado de verdade, a escada não foi descida andando e a voz e os sons não foram ouvidos.

Pedido de 2026-11-30 ("1.76.0", "leia o obsidian") **concluído**: o nó novo `554dafca` de `Mods/Otherside/Adicionar.canvas` (com as imagens `Pasted image 20261130211101.png`, do lago marcado na ilha, e `20261130213510.png`, a barra de referência, e a música `The Reveal - usesuno.com.mp3`): selo sem craft; lago grande na ilha da fonte; tela de carregamento das ilhas; animação dos vendedores; barra de chefe, música e cutscene de morte do Little Angel; Atlas Estelar que não sai do inventário nas ilhas.

**Atlas preso** (`world/AtlasKeeper`, `mixin/core/AbstractContainerMenuMixin`, `StarAtlasItem.onDroppedByPlayer`): "preso" = numa dimensão de ilha. O mixin em `AbstractContainerMenu.clicked` (nos dois lados) recusa cliques que o levariam para slot que não é do inventário (clique, shift, número, arrastar, fora da tela, bolsa); `ItemTossEvent` devolve; `LivingDropsEvent` guarda no `persistentData` e o `Clone` devolve; moldura, suporte de armadura, allay e vaso decorado recusam. `holdForTest` existe porque o servidor de teste não tem as ilhas. Criativo ainda apaga pela tela do criativo.

**Selo** (`tools/divine_seal_loot_176.py`): receita removida; um pool em cada tabela do castelo (70% na `ancient_city`) e, mais raro, nas estruturas da Dimensão Espiritual. `sanctuary_vault` também recebeu, mas hoje nada coloca essa tabela no mundo (o palácio não tem baús). Se o `void_castle_149_assets.py` rodar de novo, rodar o script do selo depois.

**Lago** (`worldgen/plaza/PlazaLake`): quadrante nordeste (x>0, z<0), entre os caminhos e a muralha, profundidade até 7; o castelo de (79,-79) fica numa ilhota; ponte na diagonal x = -z (`BRIDGE_FROM` 45 a `BRIDGE_TO` 96, degraus de meia altura); píer em x=46; coreto em (38,-103). A dimensão foi renomeada para `otherside:fountain_lake` para mundos antigos receberem a ilha nova.

**Telas de carregamento** (`client/IslandLoadingScreen`, `RegisterDimensionTransitionScreenEvent`): ficam no mínimo 2,6 s; a `ArrivalCutscene` e o `IslandIntro` já esperavam `screen == null`. Ao entrar no mundo já numa ilha aparece a tela do jogo (o NeoForge não tem origem nesse caso).

**Vendedores** (`client/model/MerchantPose` + `PlazaMerchantModel`): braços separados com a mesma textura do aldeão; a entidade percebe o cliente a 6 blocos (solta aos 8), vira o corpo (`tickHeadTurn`), pula e acena, abre os braços, faz o gesto do ofício a cada 90 ticks e acena na saída.

**Barra** (`tools/angel_bossbar_176.py` → `textures/gui/angel_bar/`, `client/cutscene/AngelBossBar`): desenhada com Pillow no estilo da referência (não usa pedaços da imagem); fase pela cor do boss event (amarela I, azul II, vermelha III).

**Música** (`tools/make_boss_theme.py little_angel`, fonte `F:/Mod/assets/Som/The Reveal.mp3`): intro 28,1 s, laço 164,4 s (volta no golpe de 26,1 s); toca da descida até a queda, alcance 72.

**Morte** (200 ticks; `LittleAngelEntity.tickDeath`/`deathPos`, animação `morte` refeita em `angel_animations_174.js`, `client/cutscene/AngelDeathCutscene` + `AngelDeathPath`, raios e coluna no `LittleAngelRenderer`): marcos 40 queda, 80 joelhos, 108 auréola, 124 erguido, 162 explosão. O corpo fica virado como estava. A exportação muda o `angel.json` só por arredondamento (0,0001): foi descartado.

**Demo e testes:** `-PcutsceneDemo=isles` (telas, vendedores, lago, barra, morte; esvazia a mão e devolve no fim). 272 GameTests passando. **Não** foi jogado à mão, a música e os sons não foram ouvidos, e a morte e a barra foram vistas numa plataforma no Overworld, não no santuário.

Pedido de 2026-11-30 ("1.75.0", "Ficou bom. Leia os arquivos do obsidian") **concluído**: o nó novo `b5e21742` (laranja, solto abaixo do "Adicione") de `Mods/Otherside/Adicionar.canvas`: anjo renascendo depois de derrotado; modelo novo da asa que ele dropa (Blockbench); efeitos visuais melhores das habilidades (laser, partículas próprias); mesa de encantamento nova (altar de madeira escura com círculo e alminhas) que encanta armaduras com um papel novo contra entidades divinas; anjo mais forte com habilidades novas.

**Renascimento** (`SkySanctuary`): a causa era `NEXT` contado de quando ele descia (5 min): numa luta longa o próximo vinha na hora. Agora `die()` grava `Fate.beaten` (SavedData `otherside_sky_sanctuary`) e quem já tem o anjo no bestiário também não o chama; se ele vai embora sem ser vencido, 30 s (`RESPAWN` 600). A Pena Celestial continua valendo.

**Anjo** (`LittleAngelEntity`): vida 1024 (o máximo do jogo), `RESISTANCE` 0,7, `HIT_CAP` 60, armadura 16/8, dano e cooldowns (34/22/12). Estados novos 14–19: raio (entity data `BEAM`, vira no máximo 0,038–0,06 rad/tick, para em blocos), auréolas (`haloPos`, avisa 14 ticks antes), cruz (`Fissure`), fantasma, singularidade (o puxão do jogador é feito no cliente dele) e ira (`WRATH` a 25% no céu: dano ×1,25, cooldown 12, barra vermelha). Efeitos: o pacote `world/AngelFx` desenhado por `client/AngelSpells` (feixes, parede do julgamento por `beamAngle`, marcas do chão, nova), partículas próprias `world/AngelParticles` + `client/AngelParticle`.

**Animações** (`tools/angel_animations_174.js`): `raio`, `aureolas`, `cruz`, `fantasma`, `gravidade`, `ira`; exportadas com `angel_export_174.js` (a malha não mudou). `rayOrigin` é a palma esquerda estendida.

**Asa** (`tools/seraph_wing_175_model.js` + `seraph_wing_175_export.js`, projeto `AsaSerafim`, `F:/Mod/assets/AsaSerafim.bbmodel`): malha de 4,8 mil faces, 43 ossos (5 juntas e 13 rêmiges por lado, `marca_*` para os rastros), meshes `luz*` só brilham. `SeraphWingPose` (dobrada no chão, batida em onda, poderes), `SeraphWingLayer` novo (`PIXEL` 0,85/16); No planeio as juntas da raiz giram em x (`GLIDE_TILT` 0,7), senão a asa fica de quina vista de trás. Removidos `SeraphWingModel`/`Geometry`/`Animations`. Sob o pacote `Other Side Shaders` o preto da asa e do anjo puxa para o marrom/vinho pela luz; sem shader as cores são as do Blockbench. Efeitos do `SeraphWingClient` recoloridos para branco e ouro (eram violeta e ciano; se o Marco preferir o violeta, são só as cores).

**Altar e selo** (`SoulAltarBlock`/`BlockEntity`, `SoulAltarRenderer`, `DivineSealItem`, `magic/DivineWard`, `tools/angel_175_assets.py`): encantamento de dados `otherside:divine_ward` (fora da mesa de encantamentos), efeito no `LivingIncomingDamageEvent` para fontes da tag `otherside:divine`; 5% por nível por peça, até 60%; ritual de 70 ticks.

**Testes e demo:** 265 GameTests passando (os testes de poderes fixam o alvo a cada tick: jogadores falsos de outros testes roubavam o alvo). Demo `-PcutsceneDemo=angel` refeita (altar, chegada, cada habilidade num husk, ira, luta, céu) e `seraph` para a asa. A demo mostrou o anjo sumindo quando um ataque cortava o teleporte: `setState` agora desfaz a invisibilidade (e apaga o raio) ao sair do estado. `testAgentTentaclesPullTarget` e `testCombatGuardFromTheFront` (instáveis conhecidos) falharam uma vez cada antes da rodada com os 265 passando. A luta **não** foi jogada à mão, o som não foi ouvido e o santuário não foi testado na dimensão real.

Pedido de 2026-11-30 ("1.74.0", "leia os arquivos do obsidian") **concluído**: o nó novo `8be11459` de `Mods/Otherside/Adicionar.canvas` (ligado ao "Adicione" `36a4c797`, com a imagem `Pasted image 20261130004826.png` do diálogo da Mit): consertar o diálogo da Mit; opção de opacidade das poças no shader; bloco sumindo do inventário na Ilha da Fonte; magia de construção colocando bloco lá; animações do anjo de armadura com key smooth, anjo no lugar do Little Angel, luta muito mais imponente e chegada do céu com as asas fechadas abrindo com vento e luz amarela.

**Diálogo da Mit** (`GlowRenderTypes.inScreen`, `MitRenderer`): com o nosso pacote de shader ela era desenhada com o programa do sinalizador, que numa tela (sem o pacote) não descarta os texels transparentes: retângulos pretos na chave e na auréola. Em telas (`VertexSorting.ORTHOGRAPHIC_Z`) agora é `entityCutoutNoCull`. Conferido na demo `plazacastle`.

**Ilha da Fonte** (`FountainPlaza`, `Building.kept`, `Meteor`, `Judgment`): o NeoForge restaura a contagem quando o `EntityPlaceEvent` é cancelado, mas o cliente já tinha tirado o bloco; agora `RightClickBlock` com `BlockItem` na ilha recebe `setUseItem(FALSE)` (nos dois lados) e o cancelamento reenvia o inventário. A magia de Construção (formas, cavar, nivelar, desfazer/refazer) recusa na ilha (`message.otherside.build.not_here`); o meteorito do Meteoro e a cratera do Julgamento não alteram blocos lá. **Não testado jogando** (o servidor de teste não tem a ilha).

**Poças** (`settings.glsl` `PUDDLE_OPACITY` 0–2): multiplica o espelho (`composite.fsh`) e o escurecido (`lit.fsh`); menu Água. O pacote compilou na demo. O Eclipse (pacote do Marco) tem as próprias opções; esta é do Other Side Shaders.

**Anjo no jogo:**
- **Animações** (`tools/angel_animations_174.js`, dentro do `AnjoDeArmadura.bbmodel`): keyframes `catmullrom` só nas poses-chave; braços por cinemática inversa a partir de onde está a espada e para onde aponta a lâmina (as mãos continuam fechadas no cabo); asas em formas prontas (fechada, estouro, aberta…) com atraso por junta. `flutuar` e `bater_asas` refeitas; `chegada` (110 ticks, abre no 72), `corte`, `investida`, `lancas`, `penas`, `arremesso`, `arremesso_esquerdo`, `roubo`, `ascensao`, `chuva`, `julgamento`, `explosao`, `partida`, `morte`, `roubada`. Os tempos batem com as constantes da entidade.
- **Exportação** (`tools/angel_export_174.js`, roda no Blockbench; edições feitas à mão entram rodando só ele): `mesh/angel.json` (148 ossos com rotação de descanso, quads no espaço de ligação e quads que brilham), `mesh/angel_anim.json` (20 fps), `textures/entity/angel.png` e `angel_glow.png`.
- **Cliente:** `BlockbenchMesh` ganhou rotação de descanso, quads `glow`, normais pré-calculadas, `upward` (sombreado suavizado; o anjo usa 0,72, senão ficava preto contra a luz) e `drawLoose`; `AngelPose` mistura os clipes (estado atual com entrada de 4 ticks, o anterior saindo, voo por velocidade, braço esquerdo da espada roubada, cabeça no alvo); `LittleAngelRenderer` novo (escala `1,15/16`, brilho com `eyes`, arco de luz reposando a malha 10 vezes por quadro só durante os golpes, espada roubada como item, montante arremessado, coluna da descida, menor em telas); `AngelEffects` (anéis, vento, coluna, clarão, tremor) recebe o pacote `world/AngelBurst`.
- **Luta** (`LittleAngelEntity`): caixa 2,0×4,6; descida de 110 ticks a partir de 34 blocos, `ARRIVE_OPEN` 72 com ventania de 16 blocos sem dano; `AngelBurst` nos golpes, no impacto, ao agarrar e na morte; corte com alcance maior. `BossIntro.LITTLE_ANGEL_TICKS` 150; `CutsceneKind` ganhou distância de câmera (2,3 no anjo) e o tick do tremor.
- **Removidos:** `LittleAngelModel`, `LittleAngelGeometry`, as texturas antigas, `tools/little_angel_162_model.py` e `LittleAngelAssets`. `blockbench/little_angel.bbmodel` ficou só como histórico.
- **Desempenho:** na demo, olhando o anjo de perto com o Other Side Shaders: cerca de 105–135 fps com ele e 500–640 com ele escondido na mesma vista, ou seja, uns **6 a 8 ms por quadro** (RX 7600). Usar o `addVertex` completo não mudou muito; para aliviar seria preciso menos penas ou um nível de detalhe à distância.

**Testes e demo:** 255 GameTests passando; demo `-PcutsceneDemo=angel` refeita (chegada com e sem cutscene, cada ataque, espada roubada, luta, céu, morte). Conferido por screenshots; a luta **não** foi jogada à mão, o som não foi ouvido e a prévia do bestiário não foi aberta.

Pedido de 2026-11-30 (anjo de armadura: "Faça ele ser funcional podendo mexer as asas, pernas, mãos, cabeça, etc (faça bem articulado). Arrume esse erro que o pulso dele parece mole, e arrume esses dedos de linguiça") **concluído no Blockbench** (continua fora do jogo, sem versão nova).
- **Esqueleto:** 148 ossos com o pivô na articulação (antes 30). Braços, pernas e dedos são montados retos e posados pela rotação dos grupos, então cada dobradiça gira num eixo limpo: cotovelo em X, `giro_antebraco_*` em Y, 3 falanges por dedo em Z (`indicador_1_direita`…) e 2 no polegar; ombro, ombreira, pescoço, cabeça, abdômen, quadril, escarcelas, joelho, pé e ponta do pé; asas com 5 juntas (`asa_direita`, `_braco`, `_antebraco`, `_mao`, `_ponta`), `penas_*` por segmento e `remige_*` soltas na metade de fora; cada pano em 3 pedaços; auréola em 4 partes; a `espada` vai presa na `mao_direita`.
- **Pulso e dedos:** antebraço reto e facetado com punho rígido (era um tubo curvo); manopla com palma e placas chanfradas, falanges separadas com juntas, lâminas, rebites e garras (eram tubos curvos). O cotovelo é escolhido pelo script para o pulso dobrar o mínimo. A correia que atravessava as mãos saiu.
- **Animações (no `.bbmodel`):** `flutuar` (6 s, loop), `bater_asas` (2,2 s, loop) e `testar_articulacoes` (10 s: cabeça, asas fechando e abrindo, mão esquerda soltando a espada, abrindo e fechando, e as pernas). Keyframes nos valores que o Blockbench mostra (sem eixo invertido no formato `free`).
- **Testes:** conferido só por capturas no Blockbench (pose de descanso, mão fechada e aberta, braço estendido, cabeça virada, asas fechadas e batendo). Nada no jogo.
- **Cuidado:** `tools/armored_angel_model.js` refaz o projeto do zero; ele se recusa a rodar se o projeto aberto tiver edição não salva, mas edições já salvas à mão seriam perdidas. 699 meshes, cerca de 12,6 mil faces: o desempenho no jogo com o `BlockbenchMesh` ainda precisa ser medido.

Pedido de 2026-11-30 ("faça um modelo de anjo de armadura", "faça no blockbench"; duas imagens de referência) **modelo pronto, ainda fora do jogo** (por isso sem versão nova): anjo encapuzado sem rosto, armadura de aço negro com filigrana dourada, asas em arco (penas claras na borda, escuras embaixo), auréola partida com raios e montante com runas ciano apoiado nas duas mãos.
- **Arquivos:** `F:\Modssets\AnjoDeArmadura.bbmodel` (o de trabalho), cópia em `blockbench/armored_angel.bbmodel`, imagem em `F:\Modssets\Imagensnjo_de_armadura.png`.
- **Gerador:** `tools/armored_angel_model.js` roda dentro do Blockbench (`eval(require('fs').readFileSync(...))` no `risky_eval`), pinta o atlas 1024x1024 num canvas e monta o projeto `free` de meshes; rodar de novo refaz o projeto (e apaga edições feitas à mão nele). Salvar é um passo separado (`Codecs.project.compile()`).
- **Estrutura:** 514 meshes, cerca de 9,9 mil faces, 30 ossos com nomes em português (`anjo`, `tronco`, `cabeca`, `asa_direita`/`_meio`/`_ponta`, `mao_direita`, `espada`, `pano_*`, `perna_*`); frente para -Z, mão direita em +X; cerca de 5,9 blocos de altura e 6,3 de envergadura em escala 1. Textura de dupla face com recorte (penas e panos).
- **Falta, se for para o jogo:** decidir o papel (substituir o Little Angel ou ser criatura nova, com `magic/Additions.java`), exportar como a Mit (`tools/mit_mesh_export.js`), animações e conferir o desempenho do `BlockbenchMesh` com tantas faces. Nada disso foi feito nem testado no jogo.
- O projeto `LittleAngel` que estava aberto no Blockbench (4 meshes, sem salvar) não foi alterado.

Pedido de 2026-11-29 ("1.73.0", "Leia os arquivos do obsidian") **concluído** em 2026-11-30: o nó novo `ba4542be` de `Mods/Otherside/Adicionar.canvas` (ligado ao "Adicione" `36a4c797`, com a imagem `Pasted image 20261129213955.png` do portão): grade/vidros bugados e caminho que não chega na porta; laser de chegada em todas as ilhas; renascer na ilha onde morreu; voltar ao mesmo lugar do Overworld; voz da Mit (Fish Audio, voz `ba6bc3c80bc3400895f77f8f18b21a2c`); galáxia do Atlas vista de cima; só estrelas ciano na Mit, menores; refazer o palácio do Little Angel, ilha muito maior, com parte redonda no meio para a luta.

**Grades/vidros** (`worldgen/Connections`): blocos postos por gerador não se ligam sozinhos; `PlazaPlan.fill` e `SanctuaryPlan.fill` marcam cercas, grades, vidraças, muros e líquidos para pós-processamento (o `CastlePlan` já fazia). Dimensão da praça renomeada para `otherside:fountain_keep`.

**Caminho** (`PlazaPlan.GATE_PATH_END = GATE_Z + 8`; `PlazaCastle`): o caminho atravessa o portão, o piso sob o arco é contínuo e `GATE_TOWER_X` passou de 10 para 12 (os pés das torres tapavam parte da passagem).

**Chegada** (`world/VoidCastle.beam`, `StarAtlas.travel`, `client/cutscene/ArrivalCutscene`): o pacote `ArrivalScene` é mandado em toda ilha; a câmera fica do lado de fora do "coração" da ilha (montanha, arena, fonte). `IslandIntro` virou só o título (entra quando a cutscene passa de `IntroPath.AFTER_BEAM`, ou sozinho após 60 ticks sem laser), com uma sombra suave atrás; a varredura de câmera da 1.72.0 foi removida.

**Renascer e voltar** (`world/IslandTravel`): `PlayerRespawnPositionEvent` manda para o ponto de chegada da ilha onde morreu (a cama é mantida). `remember` guarda `otherside_overworld_spot` ao sair do Overworld pelo Atlas; ao voltar, `safe` usa o ponto exato (ou até 6 acima se houver bloco), senão o topo da coluna, e esquece o ponto. `Clone` copia o ponto e o retorno do Castelo no Vazio na morte. Ponto menor: uma Âncora de Renascimento marcada ainda gasta carga ao morrer numa ilha (o jogo usa antes do evento).

**Voz da Mit** (`tools/mit_voice.py`, `sounds/voice/mit/*.ogg`, `sounds.json` `voice.mit.<estágio>_<n>`, `MitQuest.voice`, `MitDialogueScreen`): 20 falas do `pt_br.json` geradas pela API do Fish Audio (chave na variável de ambiente `FISH_API_KEY`, nunca gravada). A conta não tem crédito de API, então usa o modelo gratuito `s2.1-pro-free` (o `s1` respondeu 402). Cortadas as pontas em silêncio e nivelado o volume com ffmpeg. `tools/mit_voice_lines.json` lembra os textos: só falas novas ou alteradas são geradas de novo. Categoria `VOICE`; a voz toca mesmo com o jogo em inglês. Os bips de digitação saíram e a digitação ficou em 0,8 letra/tick. **A voz não foi ouvida pelo Claude** (conferido: arquivos, durações e que o jogo conhece o som).

**Estrelas** (`MitStarMotion.size` 0,032–0,064, antes 0,07–0,14); removida a partícula `GLOW` e o `END_ROD` ao dar chaves virou estrela.

**Atlas** (`client/AtlasView`): projeção olhando de cima (antes a câmera estava por baixo do disco), inclinação inicial 74° (35–89 arrastando), distância 440. Modelo 3D do Santuário atualizado (`AtlasIslandModels`).

**Palácio** (`worldgen/sanctuary/SanctuaryPlan`, reescrito; dimensão `otherside:sky_palace`): `REACH 206`, ilha com borda `150 ± 16`, 6 ilhotas; plataforma `|x| ≤ 58`, `z −64..54`, piso em `G+5`; arena `ARENA_R 24` com anel até 30 (16 colunas, 4 portões, obeliscos, finiais), halo `r 19` em `G+47`; salas norte (trono, cúpula r15), sul (pórtico e frontão), leste (piscina) e oeste (biblioteca); torres em `TOWERS`; colunatas, canteiros, balaustrada; avenida, anjos, espelhos d'água, pavilhões, lago, árvores e colinas. `SkySanctuary.CALL_RANGE = ARENA_R − 0,5` (o anjo desce só para quem está na arena); a fase 2 nas nuvens não mudou.

**Testes e demos:** `testReturnRespawnVoiceAndGate` (flat17) e `testSkySanctuaryPlan` refeito; `testFountainCastleAndIslandEntry` ajustado ao `IntroPath` novo; 254 passando. Demos `-PcutsceneDemo=sanctuary` (laser, título, palácio, salas, anjo na arena) e `plazacastle` (agora também portão, vidros, estrelas e fala da Mit). Conferido por screenshots com o Other Side Shaders; a luta completa com o anjo na arena nova, o renascimento e a volta ao Overworld **não** foram jogados à mão (cobertos por GameTest nas partes testáveis).

Pedido de 2026-11-29 ("1.72.0") **concluído**: o nó novo do Obsidian (`Mods/Otherside/Adicionar.canvas`, nó `12f99850`, com a imagem `Pasted image 20261129193026.png` da Mit branca e transparente com shader): consertar a Mit brilhando com shaders; aurora em volta da ilha inteira e sempre de noite; menos opacidade nas poças; consertar o shader piscando quando a chuva para; chaves gastas ao desbloquear ilhas; animação de entrada em cada ilha; chuva fraca às vezes na Ilha da Fonte; Ilha da Fonte bem maior, como dentro de um castelo (muralha, castelos em volta e ao fundo); sem voo de nenhum jeito (só criativo) e sem pérola do Ender na ilha.

**Mit com shaders** (`client/renderer/GlowRenderTypes`, `MitRenderer`, `shaderpacks/.../unlit.fsh`): o Iris manda `rendertype_entity_translucent_emissive` para o programa "eyes", que é aditivo (o Eclipse usa `blend.gbuffers_spidereyes = ONE ONE ONE ONE`), e por isso ela virava um fantasma branco. Agora:
- Sem Iris, ou com o nosso pacote (`OtherSideShaderPack.inUse()`): `GLOWING_PACK` (formato BLOCK, `RENDERTYPE_BEACON_BEAM_SHADER`, sem transparência, escrevendo profundidade) com a cor de vértice `PACK_MARK = 0xFEFFFFFF`. O `unlit.fsh` (ramo EMISSIVE) reconhece `glcolor.a > 0.99 && glcolor.a < 0.999` como "modelo brilhante": opaco, cor dividida pelo alfa, `* 1.2`.
- Com outros pacotes, o beacon não serve (o Eclipse escreve o beacon só como brilho fraco no colortex2 e ela sumia): `entityCutoutNoCull` em `FULL_BRIGHT` com normais planas + `RenderType.eyes` por cima com `GLOW_OVER = 0xFF404040`. Conferido com o Eclipse 26.1 (o pacote do Marco, ver `iris.properties` do Teste de Mod).

**Poças** (`composite.fsh`, `lit.fsh`): reflexo `mark.r * clamp(0.06 + fresnel * 0.55, 0.0, 0.5)`; chão molhado `col *= 1.0 - wetness * open * 0.2 - puddle * 0.15`.

**Chuva piscando ao parar** (`client/RainClient`): o pacote de chuva do servidor é processado em quadros que não rodam tick, então o nível sem escala (chuva fraca) era desenhado até o tick seguinte. Novo `onRenderFrame(RenderFrameEvent.Pre)` reescreve o nível (fora da ilha, `serverRain = atual; written = serverRain * shownScale`) a cada quadro. Na demo `plazacastle` com o Eclipse, parar uma chuva fraca no Overworld deu 524 quadros com 0 saltos para cima (máximo 0,45). Não foi rodada a comparação sem a correção.

**Sempre de noite e chuva própria** (`dimension_type/fountain_plaza.json` `fixed_time: 18000`, bioma `has_precipitation: true`, `world/PlazaRain`): períodos de `SPELL = 6000` ticks, chove num em `ONE_IN = 4` (hash do período), nível com rampa suave (smoothstep) no meio do período; `PlazaRain.demoLevel` força um nível nas demos. O `RainClient` usa a força LEVE e o nível do `PlazaRain` a cada tick na ilha. Raios cancelados (`EntityJoinLevelEvent` de `LightningBolt`).

**Sem voo** (`magic/Grounding`, `Morph`, `world/FountainPlaza`): `Grounding.noFlight(player)` = na ilha, sem `instabuild` e sem espectador; entra no `isGrounded` (a mesma mecânica dos chefes) e no tick para o voo do feitiço (`message.otherside.flight.no_flight_here`), o planador (`Accessories.setGliding(false)`), `mayfly` e `flying`. A Metamorfose não devolve o `mayfly` lá. Pérola do Ender: `RightClickItem` e `EntityTeleportEvent.EnderPearl` cancelados.

**Chaves gastas** (`world/StarAtlas.unseal`): `stack.shrink(1)` sempre, inclusive no criativo.

**Castelo** (`worldgen/plaza/PlazaCastle`, `PlazaPlan`, `tools/fountain_plaza_168_assets.py`):
- **Dimensão renomeada** para `otherside:fountain_castle` (`dimension/fountain_island.json` → `fountain_castle.json`), para os chunks antigos não se misturarem. **Os chunks da `fountain_island` ficam abandonados.**
- `PlazaPlan`: `REACH 262`, `MIN_Y G−100`, `MAX_Y G+76`; borda `180 + 9sin(3a+2) + 5sin(5a+1) + 3sin(11a)`; o terreno fica plano perto das construções (`smooth` com `PlazaCastle.clearance`); o caminho sul vai até o portão; nenhuma árvore com `clearance < 5`.
- Muralha `WALL_R 150`, passarela em `G+12`, pilastras, mísulas, ameias a cada 4, seteiras e lanternas por dentro; 12 torres (raio 6, corpo 23, telhado 9, ponta de ouro) a cada 30°; portão em `z = 150` com torres de tambor em x=±10 e grade de `IRON_BARS` em |x| ≤ 3.
- `KEEPS` em (±79, ±79): torre ocas (meia-largura 7, corpo 21), portas para o centro, lanternas, torrinhas nos cantos.
- `FAR`: 4 castelos em ilhas de raio 30 (topo em G, cone de 56) a ~220 do centro, com torre principal maciça (janelas de glowstone), 4 torres, agulha central até ~G+71, torre lateral e muro.
- Textura: degradê `stone()` (ardósia profunda → musgo → pedra limpa).
- Atlas (`client/AtlasIslandModels`): anel de muralha com abertura ao sul, ameias e 6 torres.

**Aurora** (`client/AuroraShape`, `FountainAurora`): 8 cortinas em volta (raio 255–325, base G+92..108) e duas internas altas (raio 215/220, base G+128/132); 72 segmentos.

**Entrada nas ilhas** (`client/cutscene/IntroPath` puro e testável, `IslandIntro` cliente; lang `intro.otherside.<ilha>`): 120 ticks; antecipação (recua 2,5% até 0,08), arco quadrático do alto (92 de distância e 40 de altura na Fonte; 58/28 no Santuário) até os olhos em 0,8 (smootherstep), olhando o marco e depois para onde o jogador olha, devolvendo a visão de 0,88 a 1; movimento travado e mão escondida até pousar; HUD escondido; faixas com overshoot (`easeOutBack`) e saída mais rápida (`easeIn`); clarão branco no começo; nome com espaçamento fechando, linha dourada, frase; sons de ametista e sino. O Castelo no Vazio só ganha o título depois do `ArrivalCutscene`.

**Demo:** `./gradlew runClient -PcutsceneDemo=plazacastle` (`PlazaDemo.castleOnly`): quadros da entrada, chegada, portão, muralha de cima, passarela, castelo interno, castelo ao fundo, aurora (norte e sudeste), Mit (frente e lado), chuva na ilha e a chuva parando (25 quadros), e depois mede a chuva parando no Overworld.

**Testes:** novo `testFountainCastleAndIslandEntry` (muralha, passarela, ameias, grade do portão, caminho, pontas de ouro das torres, castelinhos iluminados, castelos ao fundo e alcance; `fixed_time` e chuva; frequência e suavidade do `PlazaRain`; chave gasta no criativo; `noFlight` falso fora da ilha; textos do shader; `IntroPath`). O teste da aurora agora pede y > G+85 e distância 190–360. 253 GameTests passando.

Pedido de 2026-11-29 ("1.71.0") **concluído**: o nó novo ligado ao "Adicione" do Obsidian (`Mods/Otherside/Adicionar.canvas`, nó `a04010de`): partícula de estrela ciano animada saindo da Mit; Mit sem sombras em nenhum shader; pegar o modelo novo da Mit aberto no Blockbench (com animações novas); Mit soltando um pouco de luz; não poder colocar bloco na ilha da fonte; aurora boreal na ilha da fonte compatível com shaders; modelos de ilhas no Atlas Estelar; animação do Atlas abrindo na câmera e entrando na galáxia.

**Modelo novo da Mit:** a geometria do `F:\Mod\assets\Mit.bbmodel` (salvo às 18:13) era a mesma (o `mit.json` reexportado por `tools/mit_mesh_export.js` saiu idêntico); mudaram a textura (`python tools/mit_mesh_168.py`) e as animações (o Marco refez o `flutuar` com os dedos e o `acenar`; reassadas com `tools/mit_animations_170.js` com `MAKE = false`). O aceno novo levanta o antebraço no eixo x (antes z), e o `testMitAnimationsAndPlazaShop` passou a aceitar qualquer eixo. Exporte sempre na pose de repouso (`Animator.showDefaultPose()` antes).

**Brilho e shaders** (`client/renderer/GlowRenderTypes`, `MitRenderer`, `world/FountainPlaza.lightAt`):
- A Mit é desenhada com um RenderType próprio (`otherside_glowing`): o shader do jogo `rendertype_entity_translucent_emissive` (sem lightmap: brilha no escuro), mas sem transparência e **escrevendo profundidade** (o `entityTranslucentEmissive` do jogo não escreve e mostraria o lado de trás do modelo pela frente). O Iris troca esse shader pelo programa "eyes" (`gbuffers_spidereyes`, sem luz nem sombras) de qualquer pacote; o nosso pacote também desenha esse programa sem luz (`#define EMISSIVE`). A passada de sombra do Iris continua pulada (1.69.0).
- Luz de verdade: `FountainPlaza.populate` (a cada 40 ticks) põe blocos de luz nível 11 onde ela flutua e logo acima (só se for ar).

**Estrela ciano** (`client/MitStarParticle`, `MitStarMotion`, `WaterParticles.MIT_STAR`, `tools/mit_star_171.py`): 6 quadros 16x16 de estrela de quatro pontas (pontas longas crescendo, curtas diminuindo) tocados de ida e volta (`frame`), tamanho com "pop" com overshoot e encolhendo no fim (`grow`), giro lento, sobe devagar, luz cheia, cor ciano a ciano-pálido. `MitEntity.tick` (cliente) solta uma a cada ~3 ticks de um ponto do corpo, indo para fora e para cima.

**Ilha da Fonte:** `BlockEvent.EntityPlaceEvent` cancelado na dimensão (nem no criativo) e `RightClickItem`/`RightClickBlock` cancelados com balde que despeja (`FountainPlaza.pours`: `BucketItem` com fluido, `SolidBucketItem`).

**Aurora** (`client/FountainAurora`, `AuroraShape`, `tools/fountain_aurora_171.py`): 4 cortinas em arco ao norte da ilha (raio 70–150, base em G+64..G+86, 30–56 de altura), 56 segmentos cada, ondulando (duas ondas correndo), com faixas de brilho andando e "respiração"; textura 128x64 de raios que se repetem e brilho de baixo para cima; verde embaixo, ciano/violeta em cima; some de dia (`AuroraShape.night` pela escuridão do céu e a chuva). Desenhada no `RenderLevelStageEvent.AFTER_WEATHER` com `entityTranslucentEmissive` (sem neblina durante o desenho): com Iris vai para o programa "eyes" dos pacotes, que não é descartado como céu/nuvens costumam ser. Não testada com Iris/um pacote de shader nesta sessão (a demo roda sem Sodium/Iris).

**Atlas Estelar** (`client/StarAtlasScreen`, `AtlasIslands`, `AtlasIslandModels`):
- Ilhas: modelo de blocos (raio 7) com topo de grama, cone de terra/pedra afinando para baixo e o que fica em cima (castelo escuro com torres e luzes violeta na montanha; templo branco com colunas e telhado dourado e nuvens; praça com fonte, árvores verdes/rosa e torre do sino). Cada face visível vira um quad projetado pela câmera do Atlas, sem as faces viradas para trás nem as cobertas, desenhadas de trás para frente, com sombreado por lado; giram devagar. Tamanho `pl.size * 1.7`. Lugares lacrados ficam escuros como antes.
- Abertura (`INTRO_OPEN 9`, `INTRO_DIVE 23`, `INTRO 38` ticks): o livro (capa azul-marinho com moldura dourada e estrela) sobe com overshoot, treme (antecipação), a capa gira no lombo em perspectiva, a página direita vira céu noturno com uma galáxia de dois braços girando e brilho, e a câmera mergulha (zoom cúbico até 17x) com um clarão; a galáxia aparece durante o mergulho e só então voa para perto. Clique pula; `skipIntro()` (usado pela demo `sanctuary`).
- Demo `plaza`: novas fotos `plaza_atlas_intro_rise/open/opened/dive`, atlas aos 125 ticks, `plaza_aurora` e `plaza_mit_night` (meia-noite).

**Testes:** novo `testMitStarsAuroraAndAtlasIslands` (partícula registrada e seus 6 quadros, pop com overshoot e encolhimento, quadros de ida e volta; luz da Mit; ninguém bloqueado fora da ilha e baldes que despejam; aurora só de noite, alta e em volta da ilha; ilhas do Atlas com algo em cima, cone afinando, sem bloco repetido; abertura em até 2,5 s). O servidor de GameTest não tem a dimensão da Ilha da Fonte, então a luz é testada na sala do teste (`FountainPlaza.lightAt`). 252 GameTests passando (na primeira rodada falhou só o `testCombatGuardFromTheFront`, instável; na segunda passaram todos). Demo `plaza` conferida: abertura do Atlas, ilhas 3D, aurora, Mit brilhando com as estrelas.

Pedido de 2026-11-29 ("1.70.0") **concluído**: o nó novo ligado ao "Adicione" do Obsidian (`Mods/Otherside/Adicionar.canvas`, texto "Tire as sombras do modelo da Mit no minecraft. / Faça a animação no modelo pelo blockbench (modelo da Mit) / Faça um hud personalizado pro vendedor, com animações dinâmicas").

**Mit — animações do Blockbench** (`tools/mit_animations_170.js`, `assets/otherside/mesh/mit_anim.json`, `client/model/MeshAnimation`, `client/renderer/MitRenderer`):
- As animações ficam **no próprio `F:\Modssets\Mit.bbmodel`** (salvo pelo Blockbench): `flutuar` (8 s, loop) e `acenar` (3,5 s, uma vez, **somada** por cima do `flutuar`, como o Blockbench faz quando as duas tocam juntas). Keyframes catmullrom, com os mesmos valores e princípios da pose de código da 1.69.0 (a pose por código saiu).
- **Convenção conferida no Blockbench:** no formato free, a rotação do keyframe é o ângulo de Euler do osso em graus, ordem ZYX, **sem troca de sinal** (igual ao `BlockbenchMesh`, rad = graus·π/180); a posição move o osso no espaço do pai, em pixels (igual ao `move`).
- `tools/mit_animations_170.js` roda **dentro do Blockbench** (risky_eval: `(function(){ return eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mit_animations_170.js','utf8')); })()`): cria as duas animações (com `MAKE = false` só exporta as que já estão no projeto, para quando forem editadas à mão) e **assa** cada uma a 20 quadros/s lendo a rotação/posição de cada osso como o Blockbench mostra (menos a pose de repouso) → `mesh/mit_anim.json` (`{fps, animations: {nome: {frames, loop, bones: {osso: {rot, pos?}}}}}`).
- `MeshAnimation` lê `mesh/<nome>_anim.json` e `Clip.apply(mesh, pose, tick, peso)` soma a animação na pose (lerp entre quadros; loop dá a volta, "once" segura nas pontas). `MitRenderer.pose`: `flutuar(age)` + `acenar(TALK_TICKS − talk)` enquanto fala + cabeça/pescoço olhando o jogador por código. O sobe-e-desce agora está na posição do `tronco` na animação (`hover` ficou fixo em 0,35).
- **Sem sombreado:** `BlockbenchMesh.render(..., flat)` usa a normal para cima em todas as faces (luz de entidade cheia, cada lado igual), e a Mit é desenhada com `flat = true`. A sombra no chão e a do shader já tinham saído na 1.69.0.

**Loja dos vendedores** (`client/PlazaShopScreen`, `OtherSideClient`, lang `screen.otherside.plaza_shop.*`):
- `PlazaShopScreen::onScreenOpening` (ScreenEvent.Opening) troca o `MerchantScreen` pela tela nova quando o título é `entity.otherside.plaza_merchant.<loja>` (o título traduzível chega do servidor; funciona em multiplayer). Mesmo `MerchantMenu`, mesmos slots (posições fixas do menu: pagamento 136/162,37; resultado 220,37; inventário 108,84); a escolha da oferta repete o `MerchantScreen.postButtonClick` (`setSelectionHint`, `tryMoveItems`, `ServerboundSelectTradePacket`).
- Desenho todo por código: toldo listrado da cor da loja que desenrola e balança (vieiras), placa com o nome, medalhão com o vendedor mais próximo da mesma loja seguindo o mouse, painel que sobe com overshoot (o fundo escurecido não desliza), cartões de oferta entrando em cascata (easeOutBack), hover suavizado (acende rápido, apaga devagar), oferta escolhida pulsando, oferta sem dinheiro apagada com a quantidade em vermelho, faixa vermelha se esgotada, rolagem com a roda se houver mais de 7, setas correndo até o resultado e brilho quando a troca está pronta, faíscas de esmeralda (sempre algumas subindo; uma explosão + pulo do resultado + som de ametista a cada compra, detectada quando o pagamento diminui com resultado pronto).
- Demo `plaza`: depois do diálogo abre o Armeiro (`plaza_shop_opening`, `plaza_shop`, `plaza_shop_chosen`, `plaza_shop_bought`), a noite foi para o tick 1170.

**Testes:** novo `testMitAnimationsAndPlazaShop` (as duas animações no jar, todo osso animado existe no `mit.json`, `flutuar` fecha o loop sem salto e tem 161 quadros, `acenar` começa e termina em repouso e levanta o antebraço, títulos das lojas reconhecíveis, textos da loja nos dois idiomas). 251 GameTests passando; na primeira rodada falhou só o `testCombatGuardFromTheFront`, que já é instável, e na segunda passaram todos. Demo `plaza` conferida (loja abrindo, pronta, oferta escolhida, compra; Mit sem sombreado acenando).

Pedido de 2026-11-29 ("1.69.0") **concluído**: o nó novo ligado ao "Adicione" do Obsidian (`Mods/Otherside/Adicionar.canvas`, com as imagens `Pasted image 20261129151556/151816/151958.png` na raiz do cofre `F:\Coisas Do Obsidian\Cofre1`): arrumar a animação da Mit com a skill de princípios da animação, mais uma pose voando como na referência (figura flutuando, braços abertos para baixo, um joelho levantado); cores do Overworld do Atlas parecidas com a Terra; não dá para bater na Mit e nos vendedores, nem quebrar blocos na ilha da fonte; ilha da fonte bem maior, cheia de árvores, com a fonte maior e mais bonita. No meio do trabalho o Marco pediu: "retire a sombra da Mit".

**Mit — animação** (`client/renderer/MitRenderer`, `tools/mesh_pose_preview.py`):
- **Causa do "bugado":** os sinais das rotações estavam invertidos. No `BlockbenchMesh` (rosto para −Z, y para cima, `rotateZYX`, ou seja, o vetor gira primeiro em X), o braço direito (+x) vai **para a frente com +Y** e o esquerdo com −Y; a coxa vai para a frente com **+X**; a canela dobra o joelho **para trás com −X**; e o pé estica a ponta com **−X**. O código antigo usava o contrário em tudo. Por isso os cotovelos dobravam para trás, os joelhos para a frente, os pés apontavam para cima e, no aceno, o braço ia para trás com o antebraço caído.
- **Pose nova de voo:** tronco levemente para trás; braços abertos para baixo (`ARMS_DOWN` 0,80) e um pouco à frente, cotovelos e mãos soltos; joelho esquerdo levantado (coxa +0,85, canela −1,35, pé −0,45); perna direita pendurada com o pé esticado (−0,75). As pernas balançam atrasadas em relação ao sobe-e-desce (overlap), cada uma de um jeito (sem twinning). A capa sobe um pouco.
- **Aceno:** interpolado (`lerp`) da pose de voo para o aceno. O braço sobe para o lado e à frente (y 0,35, z 0,25), com um pequeno mergulho antes (antecipação). O antebraço fica em pé (z 1,45) e balança ±0,35; a mão vai atrás.
- **Sem sombra:** `shadowRadius = 0` (a sombra redonda) e, com shader pack do Iris, ela não é desenhada no passe de sombra (`CinematicShader.irisShadowPass()`, que chama `IrisApi.isRenderingShadowPass` por reflexão). Nas fotos da demo, a sombra que aparecia era a do shader.
- **`tools/mesh_pose_preview.py`:** desenha o `mesh/<nome>.json` numa pose (dicionário osso → rx, ry, rz) em 4 vistas, com a mesma matemática do jogo, sem abrir o Minecraft. Serve para acertar poses de modelos de mesh.

**Proteção** (`world/FountainPlaza`, `MitEntity`, `PlazaMerchantEntity`):
- `BlockEvent.BreakEvent` é cancelado em toda a dimensão, inclusive no criativo. `ExplosionEvent.Detonate` limpa os blocos afetados.
- `AttackEntityEvent` é cancelado para a Mit e os vendedores (`FountainPlaza.isProtected`).
- O `hurt` deles só aceita dano que ignora invulnerabilidade (o `/kill`); antes, o criativo também conseguia.

**Ilha nova** (`worldgen/plaza/PlazaPlan`, reescrito; as barracas mantêm o mesmo código):
- **Dimensão renomeada** para `otherside:fountain_island` (`data/otherside/dimension/fountain_island.json`). Tipo, gerador e bioma continuam `fountain_plaza`. Sem isso, os chunks da praça pequena já salvos ficariam misturados com a ilha nova. A pasta antiga fica órfã, o que não causa problema.
- **Ilha:** borda com raio ~96 ± 13 (`REACH` 112), fundo até 72 abaixo (`MIN_Y` = G − 80) e `MAX_Y` = G + 40. O `top` tem colinas (`valueNoise` de 22 e 9 blocos, até ~7) e fica plano na praça, nos caminhos (`pathDistance`), na torre, nos mirantes, na chegada e na beirada.
- **Fonte** (`BASIN_R` 15,5):
  - tanque com 2 de fundo e borda larga de quartzo, com 8 colunas e lanternas do mar;
  - 8 bicas (`spout`, raio 12): coluna com água no topo em h3;
  - vitórias-régias;
  - bacias de raio 8,5 em h5, 5,5 em h10 e 3 em h14, cada uma com borda de blocos inteiros e vãos nos 4 rumos (`rim`);
  - ponta até h20 (vara de luz).
- **Praça** (`SQUARE_R` 34):
  - anel claro de diorito em volta da fonte;
  - anéis e raios como antes;
  - 24 postes;
  - bancos nas diagonais a 14;
  - canteiros com roseira, peônia e azaleia (as metades de cima das plantas altas também são colocadas);
  - 4 cerejeiras em canteiros (`SQUARE_TREES`).
- **Barracas:** em (±26, ±11) e (±11, −26).
- **Mit:** em `MIT` (3, 101, 19).
- **Caminhos** (`paths`, 5 de largura, postes a cada 8, livres até a altura da cabeça para as copas passarem por cima):
  - sul até a `ARRIVAL` (0, 101, 70), com marca de ouro;
  - norte até a torre (`TOWER_Z` −46);
  - leste e oeste até os mirantes (`LOOKOUT` ±72, `lookout`: piso redondo de raio 6, mureta, postes nas diagonais e 2 bancos virados para fora).
- **Torre:** raio 4,5 (plinto de 6,5), janelas 1×2 em h7–8 e h12–13, sineiro aberto em h17–20, sino em h21 e cone de ardósia de h23 até a ponta de ouro e o para-raios (h30).
- **Floresta** (`Tree`, `parkTree`, `treesNear`, `tree`): uma árvore por célula de 7 (12% de clareiras), longe da praça, dos caminhos, da torre, dos mirantes e da beirada. Os tipos:
  - carvalho (36%);
  - cerejeira de copa larga e chata (26%);
  - bétula alta e fina (22%);
  - carvalho escuro gigante (16%), com tronco 2×2, raízes e copa de até 6,5.
  
  As folhas são persistentes. `treeCount()` é usado no teste. O `column` calcula as árvores perto uma vez por coluna.
- **Plantas:** grama, samambaia, azaleias e flores em manchas (`valueNoise`), cada mancha com 2 ou 3 espécies.

**Atlas:** a causa do Overworld amarelo-esverdeado era o `StarAtlasScreen`, que pintava o planeta com azul `lightUp * 1.05`. Em 1,05, o byte da cor estoura (267), e os planetas abertos ficavam quase sem azul (os oceanos viravam preto e o verde puxava para o amarelo). Agora o valor é limitado a 1. Além disso, `tools/overworld_planet_169.py` gera `textures/gui/star_atlas/planet_overworld.png` em 128²: cerca de 70% de oceano em dois tons, continentes verdes e secos, planaltos, gelo nos polos, nuvens em faixas e brilho azul na borda. A textura antiga, de 64², era quase toda de terra amarela.

**Bestiário:** mudança 1.69.0 do `star_atlas` (`tools/bestiary_texts.py`).

**Demo** `-PcutsceneDemo=plaza`: as câmeras foram refeitas para a ilha nova, com as fotos novas `plaza_island` (a ilha inteira de cima), `plaza_forest` e `plaza_lookout`.

**Testes:**
- `testFountainPlazaPlan`: tanque com 2 de fundo, 3 bacias com vãos, 8 bicas, vitórias-régias, ponta em h20, fonte com 20 de altura, ilha com raio acima de 80, pelo menos 150 árvores e caminhos livres até os mirantes e a torre.
- `testMitGivesTheKeys` e `testPlazaMerchantsSell`: não levam dano nem no criativo, e `isProtected`.

Pedido de 2026-11-29 ("1.68.0") **concluído**: os dois outros itens do nó "Adicione" do Obsidian (`Mods/Otherside/Adicionar.canvas`): a ilha nova (praça com fonte gigante, NPCs de loja e a Mit perto da fonte) e a personagem Mit (modelo `F:\Mod\assets\Mit.bbmodel`; fala de boas-vindas; dá a chave do Castelo no Vazio e, depois do The Silhouette, a da ilha do anjo). No meio do trabalho o Marco pediu: "Faça a Mit ficar flutuando na animação".

**Mit — modelo** (`tools/mit_mesh_export.js`, `tools/mit_mesh_168.py`, `assets/otherside/mesh/mit.json`, `textures/entity/mit.png`, `client/model/BlockbenchMesh`):
- O modelo é todo de **meshes** do Blockbench (não cubos), então não passa pelo `bbmodel_to_java.py`. O `mit_mesh_export.js` roda **dentro do Blockbench** (pelo `risky_eval` do MCP: cole só a função, sem comentários) e grava `mesh/mit.json`: 37 ossos (pivô no mundo, pai) e 2042 quads (posição já no repouso, com as rotações dos grupos, y para cima, rosto para −Z; UV 0..1; triângulo repete o último canto). O `mit_mesh_168.py` tira a textura 2048² do `.bbmodel`.
- `BlockbenchMesh` lê o JSON (cache, pelo ResourceManager), monta a matriz de cada osso (`pai · T(pivô) · RzRyRx · T(−pivô)`, como o Blockbench) e desenha quads com a normal calculada dos cantos. `parse(Reader)` é público.
- `MitRenderer` (EntityRenderer, `entityCutoutNoCull`): gira pelo corpo, escala para 1,75 bloco até o topo do cabelo, **flutua** (`hover`: 0,35 acima do chão ± 0,08, seno lento) e faz a pose por código: braços baixados do T-pose (`ARMS_DOWN` 1,30 rad em Z), cotovelos dobrados, respiração (peito sobe, ombros atrasados), peso balançando, cabeça seguindo o olhar (pescoço leva 25%), pernas soltas com os pés para baixo atrasadas em relação ao sobe-e-desce (overlap), capa mexendo, e o **aceno** enquanto fala (antecipação pequena, sobe com ease, antebraço balança atrasado do braço, mão atrasada do antebraço, desce no fim). Partícula `GLOW` caindo dos pés (1 em 9 ticks).

**Mit — entidade e missão** (`entity/MitEntity`, `world/MitQuest`, `client/MitDialogueScreen`):
- `MitEntity` (PathfinderMob, MISC, 0,6×1,8): parada (velocidade 0, volta ao `home`), não é empurrada, só leva dano de jogador no criativo; olha para jogadores; `TALK` sincronizado (70 ticks) para o aceno.
- `MitQuest` guarda tudo em `persistentData.otherside_mit` (copiado no `Clone`): `castle_key`, `angel_key`, `silhouette_beaten`, `chat`. Estágios: `HELLO` (dá a **Chave Astral**), `WAITING` (aponta o Silhouette), `AGAIN_CASTLE` (perdeu a chave e o castelo ainda está selado: dá outra), `VICTORY` (venceu: dá a **Chave Celestial**), `AGAIN_ANGEL`, `CHAT` (5 falas por vez). O pacote `Talk(entity, stage, variant)` abre a caixa no cliente.
- `SilhouetteEntity.die` marca `MitQuest.markBeaten` em quem está a 48 blocos. A Chave Celestial **saiu** do `loot_table/entities/silhouette.json`.
- `MitDialogueScreen`: painel no pé da tela (entra com overshoot), retrato com o modelo dela seguindo o mouse, nome, texto letra por letra (1,4/tick, som baixinho), contador e "Clique para continuar"/"fechar"; clique/Espaço/Enter; fecha se ela some ou fica a mais de 12 blocos. Não pausa.

**Praça da Fonte** (`world/FountainPlaza`, `worldgen/plaza/PlazaPlan` e `PlazaGenerator`):
- Dimensão `otherside:fountain_plaza` (JSONs de `tools/fountain_plaza_168_assets.py`): como o Santuário, mas **com dia e noite** (sem `fixed_time`), bioma sem spawns.
- `PlazaPlan` (planta fixa, `G` = 100): ilha de raio ~50; praça de raio 23 em anéis de tijolo/pedra lisa com 8 raios de diorito e borda cinzelada; caminho de 5 do sul (`ARRIVAL` = 0, 101, 40) até a fonte; **fonte**: tanque de raio 10,5 (fundo de prismarinho, borda de tijolo de quartzo com laje), coluna, bacia de 5,5 em h4 e de 3,5 em h8 com água e **vãos nos 4 rumos** por onde a água cai, ponta de ouro + lanterna do mar + vara de luz (h13); **6 barracas** (`STALLS`, `Stall` com eixo para o fundo): chão de tábua, postes nos cantos, balcão com tapete da cor e a bancada da profissão, cerca nos lados, fundo com barris/prateleiras e janela, lanterna pendurada, **toldo listrado** que sobe de h4 na frente a h6 no fundo; **torre do sino** redonda (0, −24) até h22 com sino, arcos, janelas 1×2 e cone de ardósia; postes com lanterna na borda, bancos, canteiros, 12 árvores.
- `FountainPlaza.populate` (a cada 40 ticks com jogador na dimensão): põe a Mit em `MIT` (2, 101, 13, virada para o sul) e um vendedor por barraca, **só quando as entidades do chunk já carregaram** (`areEntitiesLoaded`, para não duplicar); se houver mais de um, apaga os extras.
- `PlazaMerchantEntity` (AbstractVillager + VillagerDataHolder, MISC): `Shop` (WEAPONS, MAGIC, EXPLORER, APOTHECARY, FOOD, TECH) com profissão (roupa), cor e ofertas em esmeraldas (estoque 64, `restock` a cada conversa); nome visível; parado, sem dano. `PlazaMerchantRenderer` usa o modelo de aldeão com `VillagerProfessionLayer` (nível 5).

**Atlas Estelar:** `Place` ganhou a chave de cada selo (`key()`; o nome em lang virou `id()`): `VOID_CASTLE` agora é **selado pela Chave Astral** (`OtherSide.ASTRAL_KEY`, classe `CelestialKeyItem`), `SKY_SANCTUARY` pela Celestial, e há `FOUNTAIN_PLAZA` (aberto, ordinal 3; `clientOpened` padrão 0b1001). O painel e a dica mostram a chave do lugar (`atlas.otherside.sealed`/`seal.text`/`seal.keys` com `%s`). `travel` leva à `FountainPlaza.arrival()` virado para a fonte. **Mundos antigos:** o castelo fica fechado até falar com a Mit.

**Bestiário:** `astral_key` (1.68.0) e mudanças em `celestial_key`, `silhouette` e `star_atlas` (`tools/bestiary_texts.py`, data 2026-11-29).

**Demo** `-PcutsceneDemo=plaza` (`client/cutscene/PlazaDemo`): `plaza_atlas`, `plaza_arrival`, `plaza_aerial`, `plaza_fountain`, `plaza_stalls_east`, `plaza_north`, `plaza_keeper`, `plaza_mit_front/_2/side/back`, `plaza_mit_wave_1..3`, `plaza_dialogue_1/2`, `plaza_night`.

**Testes:** novos `testMitGivesTheKeys`, `testPlazaMerchantsSell` e `testFountainPlazaPlan`; `testCelestialKeyOpensTheSanctuary` (castelo selado, Chave Astral, Silhouette sem chave) e `testStarAtlasKnowsTheWorlds` (4 lugares) atualizados.

Pedido de 2026-11-29 ("1.67.0") **concluído**: primeiro item do nó novo do Obsidian (`Mods/Otherside/Adicionar.canvas`, nó "Adicione" → "Corrija o erro da água com gelo.", com print). Os outros dois itens do mesmo nó ficam para as próximas versões: a ilha nova (praça com fonte gigante e NPCs de loja) e a personagem Mit (modelo em `F:\Modssets\Mit.bbmodel`, fala de boas-vindas, entrega a chave do Castelo do Vazio e, depois do The Silhouette, a da ilha do anjo).

**Causa** (só com o shader pack): as "linhas pretas em zigue-zague" do print são as **laterais de uma camada fina de água corrente** (níveis 1–7, altura < 8/9) que se espalha por cima do gelo, um bloco acima dele. O `program/water.fsh` desenha a água inteira e opaca a partir da cópia do mundo sólido (`colortex4`/`depthtex1`), que não tem o gelo (translúcido): a camada fina virava "água funda" escura com o fundo do rio, refletindo o barranco (o "buraco" do print), e as laterais (faces verticais, que a água desenha nos dois lados) viravam faixas escuras. Além disso a onda (`swellOffset`, até −0,25) afundava a superfície fina para dentro do bloco de baixo. Confirmado pintando as faces na demo: as linhas eram faces verticais de água em y 63, sobre gelo com topo em 63. (Deixar o gelo opaco, primeira tentativa, não mudava nada: revertido.)

**Correção:**
- `program/water.vsh`: `waterFill` (varying) = quanto do bloco a água enche naquele canto (`y − floor(y − 0,001)`: 0,889 parada, menos quando corre). A onda só vale com `waterFill > WATER_FILM_FILL` e nunca desce abaixo do fundo do próprio bloco (`max(lower, 0,04 − waterFill)`).
- `program/water.fsh`: faces verticais e superfícies com `waterFill < WATER_FILM_FILL` são uma **película** translúcida (cor da água × luz, reflexo do céu com fresnel no topo, alfa 0,42–0,85) por cima do que já foi desenhado (o gelo, o chão), como no vanilla. Vale também para quedas d'água e água contra vidro.
- `lib/settings.glsl`: `WATER_FILM_FILL` 0,8 (constante, não é opção).

**Demo:** `-PcutsceneDemo=shaderpackice` (novo, dentro do `ShaderPackDemo`): lago congelado com buraco (`pack_ice`, `pack_ice_hole`, `pack_ice_down`), água caindo de um bloco sobre o gelo (`pack_ice_fall`) e um rio congelado de verdade (`findClosestBiome3d` frozen_river/frozen_ocean), depois de chover, de quatro lados ao meio-dia e com o sol baixo (`pack_ice_world_1..6`). O bug só aparecia com as opções do Marco (perfil Ultra, cópia de `Teste de Mod/shaderpacks/Other Side Shaders.txt`) e numa beira de água corrente sobre gelo; foi reproduzido em `pack_ice_world_5` e sumiu depois da correção. `pack_lake`/`pack_water` da demo `shaderpack` continuam iguais.

**Testes:** `testWaterOnIceIsAFilm`: o varying, a regra da onda (para toda altura acima do limite e toda onda até −0,75 a superfície fica acima do fundo do bloco), 8/9 > `WATER_FILM_FILL` > 7/9 e a película com alfa < 1.

**Não confirmado:** a cena exata do print do Marco (o mundo dele); desempenho (a película é mais barata que a água funda).

Pedido de 2026-11-27 ("1.66.0") **concluído**: o último item do nó do Obsidian (`Mods/Otherside/Adicionar.canvas`): "Adicione modelos 3d pras armas do modo de combate (use o blockbench)". Com isso o nó inteiro está feito (1.64.0–1.66.0).

**Modelos** (`tools/combat_weapons_166_model.py`, gera `blockbench/longsword|greatsword|spear|daggers.bbmodel` e chama o `bbmodel_item_to_json.py`):
- Projetos Blockbench no formato Java bloco/item, textura 64×64 embutida (`textures/item/<arma>_3d.png`): uma faixa de 8×64 por material (aço escovado, fio claro, aço escuro, couro em espiral, ouro, madeira, ferro, gema ciano), cada face pega um pedaço do tamanho dela (1 texel por pixel; faces mais largas que a faixa giram 90°). Ids estáveis (`uuid5`), então rodar de novo não reescreve tudo.
- A arma é modelada **em pé** (eixo y, centro x = z = 8, mão em y = 1). Os `display` dobram a inclinação de 45° no giro em z: o vanilla `Rx·Ry·Rz(a)` vira `Rz(a − 45)` (mão direita em terceira pessoa `[0, −90, 10]`, primeira `[0, −90, −20]`; esquerda espelhada). Assim a mão cai onde o sprite vanilla seria segurado. `gui`/`ground`/`fixed` giram −45° e encolhem para caber (`21 / comprimento`).
- Lâminas em degraus (cubo não afina): um cubo largo e fino de "fio" por baixo de um núcleo de aço mais estreito e grosso (bisel), e uma faixa escura um fio para fora (sulco). Comprimentos: adaga 15,5, espada longa 30, montante 36,5, lança 45 px.
- `bbmodel_item_to_json.py`: o `HELD` (posição em primeira pessoa do escudo) só vale com `--blocking`; `front_gui_light` vira `"gui_light": "front"`.
- `tools/combat_weapons.py` não escreve mais os modelos chatos (só com `--flat-models`); os sprites 16×16 continuam lá, sem uso.

**Segunda adaga** (`client/combat/PairedDaggerLayer`): o item Adagas é um só, e o modelo é uma adaga. A camada desenha a segunda na mão livre (como o `ItemInHandLayer`) quando a principal tem Adagas e a outra está vazia. Vale para as skins de jogador e para todo renderizador com modelo `ArmedModel` (zumbis, esqueletos...). Na primeira pessoa do modo de combate, `CombatAnimator.renderArms` usa `PairedDaggerLayer.pairedDagger`. Registrada no `OtherSideClient` com lambda tipada (a referência de método não inferia o genérico).

**Rastro:** `CombatAnimator.bladeLength` usa o novo tamanho (ponta − mão) × 0,85: 19,5 / 25 / 26 / 9,5.

**Demo:** `-PcutsceneDemo=combat` tem a foto nova `combat_models_frames` (as 4 armas em molduras numa parede de ardósia).

**Visto nas fotos:** as quatro em molduras de perto (bisel, sulco, guarda, gema, ponta de folha); a fileira de zumbis com as armas 3D nos golpes; o jogador em guarda com a Espada Longa; a lança e as duas adagas em primeira pessoa; os ícones 3D na hotbar e na aba Combate. **Não confirmado:** o Blockbench não estava aberto (MCP sem conexão), então os `.bbmodel` não foram abertos nele, só convertidos e vistos no jogo; a segunda adaga em mobs não foi fotografada de perto.

**Testes:** `testCombatWeaponModels`: sem `parent` de sprite, ≥ 6 cubos, textura `_3d`, os displays, a inclinação (z = 10 na mão), cubos dentro de −16..32 e adaga < espada longa < montante < lança.

Pedido de 2026-11-27 ("1.65.0") **concluído**: o resto do bloco 1 do nó do Obsidian (`Mods/Otherside/Adicionar.canvas`): "efeito de fantasma no chão, na dimensão other_side (no shaders)", "a água se mexe como na vida real (está só com a textura mexendo)", "nova estrutura pro guardião do portal, maior, com uma arena redonda, com pilares para ele bater, e adicione o portal" e "animação pro portal abrindo junto com uma cutscene". Fica faltando só o último item do nó, os modelos 3D das armas do modo de combate no Blockbench (proposta 1.66).

**Shader pack** (`src/main/resources/shaderpacks/otherside/shaders/`):
- **Pasta por dimensão:** todo programa da raiz virou uma ponte de duas linhas (`#version` + `#include "/program/<nome>"`); os corpos de `composite`, `deferred`, `final`, `shadow` e `shadowcomp(1)` foram para `program/`. `dimension.properties` manda a Dimensão Espiritual (`otherside:spirit`) para `spirit/`, com as mesmas pontes mais `#define SPIRIT_WORLD` (gerado por `scratchpad/split165.py`, 44 arquivos). As outras dimensões continuam na raiz (no Iris, dimensão sem pasta usa o conjunto da raiz).
- **Fantasmas** (`lib/spirit.glsl`, chamado em `program/lit.fsh` só com `SPIRIT_WORLD` + `SPIRIT_GHOSTS`, no terreno, sem água nem folhagem): `spiritMist` (ruído em duas camadas levado pelo vento, limiar 0,52–0,86) e `spiritSouls` (uma alma por célula de 14 blocos, vizinhas também: cabeça gaussiana e cauda que ondula, período 16–30 s, entra e sai com `sin²`). Só em faces viradas para cima. Brilho ciano somado depois da luz (emissivo): névoa × 0,09, almas × 0,55, × `SPIRIT_GHOST_STRENGTH`.
- **Água** (`lib/water.glsl`, `program/water.vsh`, `program/water.fsh`): `waveSwell` (três ondas longas com `pow(sin·0,5+0,5, 2,2)`, crista pontuda, 0 no topo até −1,25 no vale) e `swellOffset` (× 0,2 × `WATER_WAVE_HEIGHT`, mais calmo longe). O vértice só **desce** (nunca entra no bloco de cima). `waveNormal` soma a inclinação da onda. Espuma (`WATER_FOAM`): nas cristas (`waveSwell` > −0,12, ruído `cloudNoise2`) e na beira (água rasa sobre o fundo, `through` < alcance que muda com a onda).
- **Opções novas:** `SPIRIT_GHOSTS`, `SPIRIT_GHOST_STRENGTH` (tela nova `[SPIRIT]`), `WATER_WAVE_HEIGHT`, `WATER_FOAM` (desligada no Simples). Nomes nos dois `lang`.

**Arena do Guardião** (`AssetGenerator.buildSentinelTemple`, medidas em `world/GuardianTemple`: `SIZE_X/Y/Z` 51×24×59, `ARENA_X/Z` 25/34, `FLOOR_Y` 4, `FLOOR_RADIUS` 21, `PILLARS` 8 em `PILLAR_RING` 14, `PILLAR_HEIGHT` 11, `PORTAL_Z` 6, abertura 5×7, `HOME` (25,6,34)):
- O NBT do Marco (`portal_temple.nbt`) não é mais usado. A estrutura é gerada (regras da skill de construção: círculo + retângulos, alturas ímpares, obeliscos os mais altos, moldura e painel, textura por hash de posição, `arenaHash`). Fundação de 4 camadas (pedregulho/musgo/tufo embaixo, tijolo, faixa de andesito polido) e `start_height` −4 no `worldgen/structure/sentinel_temple.json`, para o chão ficar na superfície.
- Chão redondo com anéis (ardósia polida em 5, tijolo talhado em 10, ladrilho de ardósia em 17) e 8 raios de andesito polido; estrado de escadas no meio; muro com ameias (lajes) e 16 postes com lanterna de alma, aberto ao sul (|dx| ≤ 2) e ao norte (|dx| ≤ 5); musgo nas bordas.
- Pilares 3×3 com base e capitel de escadas, cantos de andesito polido (moldura), faixa talhada, lanterna em cima; o `BROKEN_PILLAR` (6) para na altura 5 com destroços em volta.
- Portão: estrado de ardósia polida (z 3–9) com degraus, colunas de tijolo de ardósia 2×3, coroa e dois obeliscos (x ±7) até y 22.
- `ModUnitTest.testSentinelTempleIsUpToDate` continua valendo (tamanho vem das constantes). O `generateAssets` também mexeu em `saf_castle_basement.snbt` e nos brilhos do Guardião; esses foram revertidos (não fazem parte do pedido).

**Pilares** (`StoneSentinelEntity.crackWhatItRammed`, chamado quando a Investida bate em algo): na área 3×4×3 à frente, até `ARENA_RADIUS` + 4 da casa, tijolo de pedra/musgo/talhado e andesito polido viram tijolo rachado (60%), rachado desmorona (45%). O cansaço de bater na parede (`TIRED_WALL_TICKS`) já existia.

**Portal animado** (`world/GuardianTemple`): `openPortalSlowly` (a Chave do Portal usa este; `openPortal` instantâneo continua para testes/demos) ordena a abertura do centro para fora e enche entre `CHARGE_TICKS` 30 e `FILLED_TICK` 80 (suavizado), com chamas de alma puxadas para o meio, sons de âncora/sino de ametista/portal e um estrondo no fim; o portal gêmeo da Espiritual é preenchido no fim. Payload `PortalScene` (`portal_open_scene`) para quem estiver a 48 blocos. `register(IEventBus)` agora registra o payload.
- **Cutscene** (`client/cutscene/PortalCutscene`, registrada no `OtherSideClient`): câmera do lado do jogador, de 16 para 11 blocos, baixa e de lado subindo, com `BossCutscene.ease`; leve tremor enquanto junta luz, tranco quadrático no clarão; faixas pretas, névoa ciano crescendo e clarão branco-ciano; controles travados e HUD escondido; faíscas `END_ROD` na beira e almas no meio.
- Textos da chave e do bestiário trocam "arco do templo" por "portão da arena"; histórico 1.65.0 no Guardião e na Chave (`tools/bestiary_texts.py`).

**Demos:** `-PcutsceneDemo=sentinel` (arena de frente, de cima, portão, pilar, estátua...), `-PcutsceneDemo=portal` (fotos `portal_opening_charge/spread/flash` da cutscene) e `-PcutsceneDemo=shaderpack` (novas `pack_spirit_ghosts` e `_2` num chão de grama no céu da Espiritual, à noite).

**Visto nas fotos:** arena redonda, pilares, portão entre obeliscos; cutscene com o portão inteiro no quadro, o portal se espalhando com faíscas e o clarão; ondas e reflexo na água (`pack_lake`); na Espiritual o chão aberto ganha o brilho ciano que muda entre as duas fotos enquanto a folhagem fica escura (o chão de teste no céu não ficou; as fotos caíram no terreno). **Não confirmado:** almas individuais bem nítidas nas fotos, multiplayer (outros jogadores vendo a cutscene), desempenho, perfil Simples, a arena gerada em terreno real do worldgen.

**Testes:** `testGuardianArenaShape` (estrado, Guardião, chão redondo, 7 pilares inteiros e 1 quebrado ao alcance, abertura 35), `testGuardianChargeCracksPillar`, `testPortalOpensSlowly` (nada antes de 30 ticks, o meio antes dos cantos, 35 blocos em 80); `testSentinelTempleHasDormantBoss` usa `HOME`; `testShaderPackFiles` lê os corpos em `program/` e confere `dimension.properties`, as 42 pontes de `spirit/`, `spiritGround`, `waveSwell`/`swellOffset` e `WATER_FOAM`.

Pedido de 2026-11-27 ("1.64.0") **concluído**: o novo nó do Obsidian (lista de pedidos do shader e do resto). O Marco escolheu começar pelo bloco do shader: "a visão debaixo d'água está muito feia ainda", "mais uma camada de nuvem acima das outras", "nuvens fazendo sombra no chão (com opção de desligar)", "luz volumétrica", "poças com reflexo quando chove" e "segurar lanterna/tocha gerar luz". O resto do nó fica para depois: fantasma no chão do other_side pelo shader, água que se mexe de verdade e a arena do Guardião do Portal com a cutscene de abertura do portal (proposta 1.65), e os modelos 3D das armas de combate no Blockbench (proposta 1.66).

Tudo em `src/main/resources/shaderpacks/otherside/shaders/`:
- **Opções novas** (`lib/settings.glsl`, perfis e telas em `shaders.properties`, nomes nos dois `lang`): `HANDHELD_LIGHT`, `VOLUMETRIC_LIGHT`, `VOLUMETRIC_STRENGTH`, `VOLUMETRIC_SAMPLES` (6/8/12/24 nos perfis Simples/Médio/Alto/Ultra), `UNDERWATER_BLUR`, `RAIN_PUDDLES`, `PUDDLE_AMOUNT`, `CLOUD_HIGH_LAYER`, `CLOUD_SHADOWS`, `CLOUD_SHADOW_STRENGTH`. No Simples, volumétrica, camada alta e poças vêm desligadas.
- **Uniforms** (`lib/uniforms.glsl`): `colortex5`, `wetness`, `heldBlockLightValue(2)`, `heldItemId(2)`. `wetnessHalflife`/`drynessHalflife` (100/400) ficam no `composite.fsh`.
- **Nuvens** (`lib/clouds.glsl`, com guarda de include): `skyHasClouds()` (tem luz do céu e não é o Castelo no Vazio), `highClouds()` (plano de cirros a CLOUD_HEIGHT+560, ruído esticado e torcido, mais apagado à noite) e `cloudShadow()` (lê a cobertura das nuvens na direção da luz). `deferred.fsh` desenha a camada alta antes das nuvens de baixo.
- **Luz** (`lib/lighting.glsl`): `cloudShadow` multiplica a sombra do sol; `heldLight()` põe uma luz na mão (0, -0,3, 0) com o nível do item segurado menos a distância, voltada para a face, com tremular nas tochas e a cor de `emitterColor(id)`; os ids vêm do novo `item.properties` (10010 a 10018, os mesmos do `block.properties`). `shadowTap()` é uma leitura só do mapa de sombras, usada pelos raios.
- **Poças** (`program/lit.fsh`, `RENDERTARGETS: 0,5`): no terreno virado para cima, a céu aberto (luz do céu ≥ ~0,9), com `wetness`, sem folhagem nem água: ruído `cloudNoise2` decide a poça, o chão escurece de molhado, e `outPuddle` (colortex5, RGBA16F, limpo a 0) guarda força e profundidade. O `composite.fsh` faz o reflexo (`puddles()`: SSR em `traceReflection()` sobre depthtex0/colortex0, céu quando o raio sai da tela, Fresnel, anéis de gotas `rainRings()`).
- **Luz volumétrica** (`composite.fsh`, `volumetricLight()`): N passos pelo raio de visão lendo `shadowTap` × `cloudShadow` × densidade pela altura, fase Henyey-Greenstein (g = 0,6), mais forte com chuva e em lugares baixos, só ao ar livre (eyeBrightness).
- **Debaixo d'água** (`composite.fsh` `underwater()` e `final.fsh`): cor de espalhamento verde-azulada, absorção menor (`vec3(0.15, 0.05, 0.036)`), cáusticas no que se vê, 16 passos de raios de luz, vinheta; no `final`, aberração cromática leve e desfoque pela distância (`UNDERWATER_BLUR`). Partículas debaixo d'água com luz ×0,45 e alfa ×0,7 (as "quadradinhas brancas").
- **Demo** (`client/cutscene/ShaderPackDemo.java`): tocha na mão desde o tique 421; foto `pack_puddles` na chuva junto ao muro; tocha de alma e foto `pack_held_soul` à noite; o Castelo no Vazio passou para o tique 1250.
- **Testes:** `testShaderPackFiles` agora confere `volumetricLight(`, `puddles(`, `colortex5Format`, `outPuddle`, `RENDERTARGETS: 0,5`, `highClouds(`, `cloudShadow(`, `heldBlockLightValue`, o `item.properties` e `UNDERWATER_BLUR` (continua 242 GameTests).
- **Visto nas fotos da demo:** o pack carrega sem erro no Iris; raios volumétricos sob a árvore no nascer do sol; cirros ao meio-dia; água verde-azulada com raios. **Não confirmado:** a cor azul da tocha de alma na mão (a foto ficou escura demais para ver), as poças de perto em chão liso, multiplayer, desempenho na máquina do Marco e o perfil Simples.

Pedido de 2026-11-25 ("1.63.0") **concluído**: "agora faça o resto", ou seja, o outro nó ligado a "Adicione" em `Mods/Otherside/Adicionar.canvas`: "Adição de magia de tentáculo aonde pode segurar o inimigo ou bater" e "Adição de magia de laço utilitária, aonde pode criar um laço com magia e trazer mob". O nó não tem imagens.

**Tentáculos Arcanos** (`magic/Tentacles`, `Spell.TENTACLE`, `client/magic/TentacleSpellRenderer`):
- **Magia:** grupo `ADVANCED`, filha de `SPIRIT_ROOTS`, prática 30, 24 de mana, recarga 80, na árvore em (7,0; 2,6). `power` é o dano da esmagada: 6, 9 ou 12. O chicote faz ¾ disso.
- **Segurar:** `Tentacles.cast` mira até 16 blocos.
  - Com criatura e sem agachar, chama `grab`: guarda um `Hold` por jogador. A cada tick, `pin` põe a criatura na base + `LIFT` (0,6, subindo em 6 ticks), zera o movimento e para a navegação. Jogadores são teleportados.
  - O aperto dá 1 + 0,5·nível por segundo. Dura `holdTicks`: 3, 4 ou 5 s, ou 1 s para chefe.
- **Esmagar:** em `Magic.cast`, se `Tentacles.holding`, chama `slam` antes da recarga e da mana, de graça.
  - São `SLAM_LIFT` (8) ticks subindo até `SLAM_HEIGHT` (3,2), com desaceleração. Depois a criatura vai ao chão (`ground`), leva o dano e há explosão de partículas e `MACE_SMASH_GROUND_HEAVY`.
- **Chicote:** agachado, ou sem criatura mas com bloco, chama `lash`. Depois de `LASH_DELAY` (6) ticks, acerta tudo a até 1,6 bloco: dano ¾ e empurrão para cima.
  - Sem nada à vista, devolve 0 e nada é gasto.
- **Pacote:** `Tentacles.Shown`, com o tipo (`GRAB`, `SLAM`, `LASH`, `RELEASE`), o id da criatura, o ponto e os ticks.
- **Desenho:**
  - Tubos de 6 lados com pele violeta e ventosas (`arcane_tentacle.png`, `entityCutoutNoCull`) e brilho de ventosas, costura e runas (`arcane_tentacle_glow.png`, `eyes`).
  - Para segurar, são 3 tentáculos que saem do chão, se curvam e enrolam 1,35 volta no corpo, do quadril ao peito, com um aperto que passa do ponto e assenta. Eles se contorcem.
  - Para chicotear, um tentáculo grande sobe, se inclina para trás e desce com aceleração, sem desacelerar no impacto.
  - Saem e entram no chão por comprimento (`cut`), em 7 e 9 ticks.
  - Rasgos de luz violeta giram no chão (`lightning`). Partículas no cliente.
- **Textura:** gerada por `tools/spell_tentacle_163_assets.py`, de 48×192. u = face/6, v da raiz à ponta.

**Laço Mágico** (`magic/Lasso`, `Spell.LASSO`, `client/magic/LassoRenderer`):
- **Magia:** grupo `UTILITY`, filha de `TRANSFER`, prática 10, 12 de mana, recarga 30, em (-1,8; 2,2), no lugar da Escavação, que está escondida.
  - `power` é o alcance: 12, 18 ou 24. Não é reforçado pelo grimório.
- **Lançar:** `Lasso.cast` pega uma criatura com `takes` (não jogador, não chefe, não imune).
  - O laço voa por `flyTicks` (distância / 1,6). Depois puxa: velocidade até 0,9 na direção do jogador, com pulinho se bater num degrau, até chegar a `CLOSE` (2,5) ou passar de 60 ticks.
  - Depois segue o jogador como guia além de `SLACK` (4,5) por `tieTicks` (10, 20 ou 30 s). Arrebenta se ficar longe demais (24 blocos ou 1,5× o alcance) ou trocar de mundo.
- **Soltar:** lançar de novo solta, de graça (`Magic.cast` chama `Lasso.release`).
- **Pacote:** `Lasso.Shown`, com `THROW` ou `RELEASE`, o lançador, o alvo e os ticks de voo.
- **Desenho:**
  - Fitas de luz dourada voltadas para a câmera (`lightning`), com brilho e núcleo.
  - O laço aberto voa em arco girando. Ao pegar, se fecha no meio da criatura, passando do ponto e assentando.
  - A corda sai da mão direita, ou de baixo e à direita da vista na primeira pessoa. Ela fica esticada e vibrando enquanto puxa e cede perto.
  - Ao soltar, o laço abre e some.
- **Textos:** os nomes, as descrições e as mensagens (`message.otherside.tentacle.none`, `lasso.none`, `lasso.too_strong`) estão em pt-BR e en-US.

**Menu de magias** (`SpellMenu.PER_ROW` 6 → 7): com os Tentáculos, a fileira de cima (básicas e avançadas) tem 7 cartas, e o `testSpellMenu` exige que cada grupo fique numa fileira só.

**Desenho de luz:** o `RenderType.lightning()` descarta a face de trás. Toda fita precisa ser desenhada dos dois lados, como em `SeraphWingClient.quad` e no `LassoRenderer.strand`. A corda do laço esmaece a menos de 3,5 blocos da câmera.

**Mob sem IA:** um mob com `NoAI` não anda nem quando arrastado (o `travel` não roda), então o laço não o puxa. Na demo, o porco ganha IA antes do laço.

**Demo:** `./gradlew runClient -PcutsceneDemo=tentacles` (`client/cutscene/TentacleDemo`) monta um piso de grama em y 150 e tira as fotos `tentacle_*` (subindo, segurando, de lado, esmagada, chicote) e `lasso_*` (lançando, pego e puxando na primeira pessoa; preso, visto de frente). Ela tira o acessório das costas e apaga os mobs de rodadas anteriores.

**Testes:** novos `testArcaneTentaclesHoldAndSlam`, `testArcaneTentaclesLash` e `testMagicLassoPullsAndTies`. São 242 GameTests passando.

**Não verificado:** com o shader pack do mod (Iris) e em multiplayer. Quem chega perto depois do lançamento não vê os tentáculos e laços que já estavam ativos.

Pedido de 2026-11-25 ("1.62.0") **concluído**: o nó "Adicione" de `Mods/Otherside/Adicionar.canvas` (no Obsidian, `F:\Coisas Do Obsidian\Cofre1`), na parte que o Marco escolheu ("Asa e Little Angel"). Os itens são: "Adicionar mais efeitos visuais na asa" (com o vídeo da 1.58.0), "Alinhar o efeito da asa com a ponta da asa" e "Refazer o modelo do Little Angel com referência e no Blockbench" (3 imagens: anjo sombrio de asas pretas rasgadas, paladino dourado com elmo alado, espada e escudo, e cavaleiro branco tecnológico com auréola azul). O outro nó (magias de tentáculo e de laço) virou a 1.63.0.

**Little Angel** (`tools/little_angel_162_model.py`, `blockbench/little_angel.bbmodel`, `client/model/LittleAngelGeometry`, `LittleAngelModel`):
- **Geração:** o script escreve os ossos e cubos em espaço de modelo do Minecraft (como `addBox`/`PartPose`) e os converte para o Blockbench.
  - Pinta a textura 256×256 por cubo, no layout de box UV: material, bisel, frisos dourados, dobras de pano e penas com ponta rasgada. Também gera o `little_angel_glow.png` no mesmo layout.
  - Salva o `.bbmodel` com a textura embutida.
  - Depois, `python tools/bbmodel_to_java.py blockbench/little_angel.bbmodel LittleAngel little_angel` gera o `LittleAngelGeometry`. O `LittleAngelAnimations` vazio é apagado, porque as poses são feitas por código.
  - O `tools/little_angel_162_model.py` precisa rodar de novo depois do conversor, porque o conversor reescreve só o `little_angel.png`, não o brilho.
  - A ferramenta antiga `LittleAngelAssets` (test sources) ainda pinta a textura velha. Não rode a parte de textura dela.
- **Ossos:** os mesmos pivôs e nomes de antes (`body`, `head`, `halo`, `tabard`, `right_arm`/`left_arm`, `right_sword`, `right_wing`/`left_wing`, pernas), então as poses continuam valendo.
  - Novos: `cape` → `cape_0..3`, `left_shield` (no lugar da espada esquerda), `*_helm_wing`, `halo_seg_*`/`halo_ray_*`, `*_wing_arm`, `*_feather_0..13` e `*_covert_0..9`.
  - As penas são caixas 8×L×1 pendurando do braço da asa, giradas `side·(π − φ)` com φ crescendo para a ponta.
  - A auréola é só brilho: transparente na textura e acesa no glow.
- **Poses:**
  - em repouso, o braço do escudo fica à frente (`yRot` 0,9);
  - a segunda pancada do `SLASH` vira batida de escudo;
  - descida, chuva de lanças e mergulho zeram o `yRot` do escudo;
  - a capa sobe com o movimento e cada tira ondula fora de fase, mais rápido no céu.
- **Renderizador:** o mesmo, sem mudanças. Só os comentários mudaram.
- **Demo `angel`:** agora monta um piso de quartzo limpo em y 150, com tempo limpo, e põe o anjo a 3 blocos. Antes as fotos saíam dentro do mar ou no fim da tarde.
- **Bestiário:** a descrição e o histórico da 1.62.0 do anjo e da Asa Serafim (`tools/bestiary_texts.py`, rodado).

**Asa Serafim** (`SeraphWingModel.marks`, `SeraphWingLayer`, `SeraphWingClient`):
- **Alinhamento:**
  - **Causa:** a ponta do rastro era um palpite: centro do corpo ± 1,35 bloco para o lado. A asa desenhada (escala 0,55, braço e antebraço girados) fica bem menor e mais alta, então os rastros nasciam longe das pontas.
  - **Correção:** `marks(pose)` percorre os ossos com o `PoseStack` do próprio desenho e devolve, por lado, as pontas de `fore_*_r10` (a pena mais longa), `fore_*_r5` e `arm_*_r11`, mais o núcleo.
  - `recordMarks` soma a posição da câmera. Ele descarta as marcas se o núcleo não cair a até 2 blocos do jogador, como na prévia do inventário ou no passe de sombra de um shader.
  - No tick, as marcas andam junto com o jogador (`marksNow`). No desenho, a marca deste quadro (`markFrame == frame`) é posta na frente do rastro, colando a fita na pena.
  - Na primeira pessoa a própria asa não é desenhada, então os seus rastros não aparecem.
- **Rastros:** seis fitas (3 por asa, larguras 1 / 0,6 / 0,45), esmaecidas a menos de 6 blocos da câmera (`near`).
- **Efeitos novos:**
  - `helix`: duas espirais em volta do caminho do núcleo, no planar.
  - `Shard`: penas brilhantes desenhadas como losangos voltados para a câmera, até 400.
  - `Twinkle`: estrelas de 4 pontas nas penas, com os vetores da câmera.
  - `Wave`: anéis de ar ao abrir o planar, ao pousar (depois de mais de 20 ticks no ar), na Investida, e penas na Coroa.
  - `arcs`: raios azuis entre as pontas e o núcleo na Investida, refeitos a cada 2 ticks.
- **Contagem de quadros:** `frame` avança no fim de cada `AFTER_PARTICLES`, mesmo sem nada para desenhar.

**Testes:** novo `testLittleAngelRemodelTextures`. Ele confere que as duas texturas são 256×256, que a armadura enche mais de 12 mil texels e que só a auréola é luz sem armadura (menos de 200 texels). Confere também que as partes muito acesas são poucas. São 239 GameTests passando.

**Verificado nas fotos** (sem Sodium/Iris):
- `angel_*`: frente, lado, costas e com a espada roubada;
- `seraph_*`: os rastros saindo das pontas, os raios na Investida, as penas na Coroa e as estrelas e penas no voo.

**Não verificado:** com o shader pack do mod (Iris) e em multiplayer.

Pedido de 2026-11-25 ("1.61.0") **concluído**: "Fazer a magia de contrução baseada nesse mod: https://www.curseforge.com/minecraft/mc-mods/effortless-building". A página do mod (e o README do GitHub `Requios/effortless-building-multi`) lista os modos, a roda (Alt), os modificadores, as opções de troca e o desfazer/refazer. A roda da Construção já existia (V segurado), então a tecla V faz o papel do clique direito do mod.

**Geometria** (`magic/BuildShapes`, comum a cliente e servidor):
- **Toques (`pick`):**
  - o 1º toque é o bloco mirado: a face, ou o próprio bloco se ele é substituível, se a ação é escavar ou se a opção é "só blocos";
  - o 2º é onde o raio da mira encontra o plano y do canto (piso e as formas com altura), o plano em pé x ou z mais próximo (parede), ou o eixo mais próximo da mira (linha, por `closest`, reta contra raio);
  - o 3º sobe ou desce a vertical do 2º canto.
  - Cada canto fica a no máximo 64 blocos do anterior em cada eixo.
- **Formas (`positions`):**
  - caixa com `Fill` (cheio, oco = faces ou moldura, esqueleto = arestas);
  - linha 3D;
  - parede diagonal: linha no chão estendida na altura;
  - rampa ao longo do eixo mais longo;
  - elipse e elipsoide com raio + 0,5.
  - `volume` recusa caixas acima de 150.000 antes de calcular.
- **Modificadores (`apply`):** primeiro o array (`array` cópias lado a lado na `arrayDir`), depois os espelhos x/z pelo centro do bloco, depois o radial (4 quartos de volta); sem repetir blocos.

**Servidor** (`magic/Building`):
- **`Shape`:** 12 formas com `clicks` e `fills`; `FLATTEN` (0 toques) continua lançando na hora pelo `Shaping.flatten`.
- **Pedido:** o pacote `Request` (C→S) traz a forma, as opções, os cantos e os modificadores.
  - `Building.request` confere o nível, a magia escolhida, o alcance dos cantos e o limite `maxBlocks` (256/1024/2048, também o `Spell.power`).
  - Guarda a forma em `PREPARED` e chama `Magic.cast`, que faz as checagens de recarga e mana. `Magic.cost` usa `Building.cost`, que é `costFor(blocos)` = 5 + ⌈n/8⌉; depois do lançamento o custo passa a ser o dos blocos que foram.
  - Agachar e lançar não troca mais o modo no servidor.
- **Construir:** `build` com `Replace`:
  - AIR usa `free`;
  - ALL usa `free` ou `swappable`;
  - BLOCKS só `swappable` (bloco sólido, diferente, quebrável pelo `Shaping.breakable`).
  - Ao pousar, a troca devolve o bloco antigo ao inventário e mantém a orientação (`Shaping.keepShape`).
- **Escavar:** `Shaping.dig` (novo) põe as quebras na fila com a `Entry` do histórico.
  - `Shaping.excavate`, `excavation`, `surface` e `swap` foram removidos.
- **Histórico:** `Entry`/`Change` por lançamento, preenchidos quando cada bloco pousa ou quebra. `UNDO`/`REDO` guardam até 20 por jogador.
  - `undo`/`redo` (ações `BUILD_UNDO` 6 e `BUILD_REDO` 7) só mexem no bloco que ainda é o que o lançamento deixou.
  - Em sobrevivência, desfazer devolve o item do bloco colocado e pega do inventário o bloco a repor (se não houver, pula).

**Cliente:**
- **`client/magic/BuildClicks`:**
  - guarda as opções e os modificadores;
  - toque de V (`MagicClient`: antes mandava CAST) chama `tap` e marca o canto; agachar + V chama `cancel`;
  - a prévia é recalculada a cada tick;
  - fantasma em `AFTER_PARTICLES` com `RenderType.debugQuads()` (só as faces externas, até 30.000), caixa de linhas em volta, canto seguinte em branco e planos dos espelhos;
  - linha no HUD (camada `build_preview` acima da mira);
  - teclas Ctrl+Z e Ctrl+Y (`KeyModifier.CONTROL`).
  - O HUD da magia mostra o custo da prévia.
- **`BuildModeScreen`:** anel de 12 formas (1 a 9 pelo teclado).
  - Painel direito: preenchimento, ação, onde constrói.
  - Painel esquerdo: desfazer, refazer, espelho X/Z, radial, repetir (1 a 4), centro aqui.
  - Clicar nos painéis não fecha a roda; soltar V sobre eles fecha sem trocar a forma.

**Demo** `./gradlew runClient -PcutsceneDemo=build` (`client/cutscene/BuildDemo`): a roda, a prévia e o resultado de uma parede, de uma esfera oca de vidro e de quatro paredes com o espelho radial, e o desfazer (`build_*`).
- Na demo, o centro da esfera cai na face da parede recém-construída, então a esfera fica quase na câmera. Os quadrados verdes grandes na foto `build_sphere_built` são as partículas verdes de pouso coladas na lente.

**Testes:**
- `testBuilding` refeito: parede por pedido, mana pelos blocos, desfazer e refazer, piso com poucos blocos.
- `testBuildingHelperSpells` refeito: escavar um cubo marcado, trocar um piso com "só blocos", espelho X, aplainar.
- `testBuildingIsOneSpellWithModes`: 12 formas, sem cantos não lança, grande demais é recusado.
- Novo `testBuildShapes`: contagens das formas, modificadores e onde caem os toques.
- 238 GameTests passando. Na primeira rodada falhou só `testCombatGuardFromTheFront`, que já é instável; na segunda passaram todos.

**Não verificado:** a roda e a prévia com o shader do mod (Iris) e em multiplayer; desfazer em sobrevivência depois de escavar pedra (a pedra vira pedregulho no inventário, então a pedra não volta).

Pedido de 2026-11-25 ("1.60.0") **concluído**: o Marco mandou um print da Asa Serafim nas costas com "esta com problema na transparencia, e junto com shaders tem o msm problema".
- **Causa:** a camada (`client/renderer/SeraphWingLayer`) desenhava a asa com `entityTranslucentEmissive` e alfa 235. Por cima ia sempre uma cópia translúcida maior (o halo, esticada 1,6× em z). Translúcido não ordena as faces do próprio modelo, então as penas de trás e a outra asa apareciam pela frente, e o Iris faz o mesmo.
- **Correção:** a textura `seraph_wing.png` só tem alfa 0 ou 255, então a asa passou a `entityCutoutNoCull` (no `SeraphWingModel` e na camada), opaca e com a profundidade certa. O halo agora só aparece quando o brilho da pose passa de 0,45 (investida e coroa), com alfa `(brilho - 0,45) / 0,45 × 0,6` e escala z de 1,3.
- **Verificado:** na demo `seraph` com o shader do mod ligado (Iris) e sem Sodium/Iris, a asa aparece sólida no chão, voando e na coroa.
- **Testes:** só mudou o desenho no cliente. Os GameTests não foram rodados nesta versão; passaram na 1.61.0, que veio em seguida.

Pedido de 2026-11-25 ("1.59.0") **concluído**: na conversa, depois da 1.58.0, o Marco escolheu "Remover a de luta", ou seja, tirar a asa que luta ao lado do Little Angel e deixar só a que se usa nas costas.
- **Removidos:** `entity/SeraphWingEntity` e `client/renderer/SeraphWingRenderer`, o registro `OtherSide.SERAPH_WING` (a entidade era `noSave`, então nenhum mundo guardou asas), a chave de idioma `entity.otherside.seraph_wing` e o `callWing`/`getWing` do `LittleAngelEntity`.
- **`SeraphWingModel`:** ficou só com o `setupWorn`, usado pela camada da asa nas costas. A textura `textures/entity/seraph_wing.png` e o `.bbmodel` continuam.
- **Demo do Santuário** (`SanctuaryDemo`): tira só uma foto do anjo no pátio (`sanctuary_angel_court`) e encerra.
- **Testes:** `testSeraphWingFightsBesideTheAngel` foi removido; são 237 GameTests passando.
- **Bestiário:** a entrada do Little Angel ganhou o histórico da 1.59.0 (`tools/bestiary_texts.py`).

Pedido de 2026-11-25 ("1.58.0") **concluído**: o nó novo ligado a "Adicione" em `Mods/Otherside/Adicionar.canvas`:
- "Mude a asa que o Little Angel spawna para um item equipável, como no vídeo (https://www.youtube.com/watch?v=g79UhTJYMVc) e adicione aqueles efeitos visuais";
- "Arrume que quando o tempo é mudado para outro ele acelera muito o movimento de vento das plantas/blocos";
- "Faça as magias de construção serem uma só, faça um hud podendo mudar o modo".

**Vento das plantas** (`shaderpacks/otherside/shaders/program/lit.vsh` e `shadow.vsh`):
- **Causa:** a fase era `frameTimeCounter * (1 + rainStrength * 0.8)`. Enquanto a chuva entra ou sai, a fase muda com `frameTimeCounter * d(rainStrength)`, e o `frameTimeCounter` chega a 3600. Por isso o balanço disparava na troca de tempo.
- **Correção:** `swayAt(t)` em dois ritmos (`t` e `t * 1.8 + 11`) misturados por `mix(calm, storm, rainStrength)`. O caminho sem shader (`PlantSway`) usa o `gameTime` puro e não tinha o problema.

**Construção numa magia só** (`magic/Building`, `Shaping`, `Spell`, `MagicData`, `Magic`, `client/magic/BuildModeScreen`):
- **Modos:** `Building.Shape` ganhou `CUBE`, `TUNNEL`, `SWAP` e `FLATTEN`, cada um com `icon` e `mana` (30, 30, 30, 30, 20, 20, 15, 60).
  - `Building.cast` despacha para `build` ou para `Shaping.excavate(player, level, tunnel)`, `swap` e `flatten`.
  - `Shaping` perdeu o `cycle` e o mapa `TUNNELS`.
- **Magias antigas:** `EXCAVATE`/`SWAP`/`FLATTEN` ficam no enum (os níveis salvos são por ordinal), com `Spell.merged()`.
  - Não se aprendem nem se escolhem, e `Magic.cast` as recusa. Somem dos laços da árvore no `MagicScreen`.
  - `MagicData.foldMerged()`, chamado no `deserializeNBT`, passa o nível delas para `BUILD` (o maior) e troca a escolhida.
- **Construção:** `BUILD` vai para prática 15 e custo 40.
  - `Magic.cost(player, spell)` dá a mana do modo, usada na checagem e no `finish`.
- **Sincronização e roda:**
  - O `Sync` leva `buildMode`. A ação nova `BUILD_MODE` (5) chama `Building.choose`, que avisa e sincroniza.
  - **Roda (`BuildModeScreen`):** abre ao segurar V com a Construção escolhida, como no Metamorfose (`MagicClient`). Agachar e lançar ainda passa para o próximo modo.
    - Oito casas em anel; abre com passada do ponto (`backOut`), e a casa apontada sobe.
    - No meio aparecem o nome, a descrição e a mana. Os modos que constroem são verdes, os outros dourados.
    - Escolhe-se soltando V, clicando ou com as teclas 1 a 8.
  - O HUD da magia desenha o ícone do modo e escurece pela mana dele.

**Asa Serafim equipável** (`accessory/SeraphWing`, `item/SeraphWingItem`, `client/accessory/SeraphWingClient`, `client/renderer/SeraphWingLayer`):
- **Item `seraph_wing`:** `OtherSide.SERAPH_WING_ITEM`, porque `SERAPH_WING` já é a entidade da luta, que continua. Fica na tag `accessories/back` e cai sempre no `dropReward` do Little Angel. Ícone, tag e textos vêm de `tools/seraph_wing_158_assets.py`.
- **Voo:** `Accessories.hasWings` (Asas de Morcego ou Serafim) no lugar de `hasBatWings` no voo, no planar e na `FairyFlight`. `glideTopSpeed` é 2,2 com a Serafim e 1,6 com as de morcego.
- **Poderes:** pela tecla G do acessório das costas (`TentacleClient`, antes da Forma de Energia). O pacote `Use` (C→S), e `Fx` (S→C) vai para todos a até 128 blocos.
  - **Investida:** só planando. Velocidade de 2,6 no olhar, prevista no cliente. Durante 12 ticks, fere com 8 e empurra de lado cada hostil a até 2 blocos, uma vez cada. Recarga de 60 ticks.
  - **Coroa:** 10 ticks de preparação, depois fere com 12 e empurra cada hostil a até 9 blocos. Recarga de 300 ticks.
  - **Alvos:** `SeraphWing.hostile` aceita `Enemy` ou um `Mob` mirando o jogador. Nunca jogadores, aliados ou domados.
- **Visual:**
  - A camada no jogador usa o mesmo modelo do Blockbench em escala 0,55, com `setupWorn(up, sweep, foreBend, age)` e uma cópia maior e fraca como halo.
  - **Pose** (`WingState.pose`):
    - dobrada nas costas no chão; batendo no ar; aberta planando;
    - na investida, varrida para trás sem desaceleração antes do golpe;
    - na coroa, ergue-se na preparação e depois se abre até 2,1× o tamanho, voltando ao normal.
  - **Efeitos** em `AFTER_PARTICLES`, com `RenderType.lightning()` e os dois lados:
    - fitas de luz das pontas (16 pontos, voltadas para a câmera, larga e violeta mais uma fina e branca);
    - círculos mágicos com dois anéis, estrela de seis pontas e runas;
    - 44 cristais em losango, raios dourados entre as pontas, onda de choque e auréola.
  - **HUD:** linhas de velocidade na tela por 14 ticks na investida e dois ícones de recarga embaixo da mira.

**Demo** `./gradlew runClient -PcutsceneDemo=seraph` (`client/cutscene/SeraphDemo`): a roda, o HUD com o modo, a asa no chão, voando (de trás e de frente), planando, a investida e a coroa entre 8 zumbis (`seraph_*`).

**Testes:**
- Novos: `testBuildingIsOneSpellWithModes`, `testSeraphWingWorn` e `testSeraphWingIsABackAccessory`.
- `testBuilding` agora espera prática 15. `testBuildingHelperSpells` usa os modos.
- São 238 GameTests passando.

**Interpretação:** o pedido diz "mude a asa que o Little Angel spawna para um item". A asa que luta ao lado do anjo continuou, e a do item é a que ele deixa ao ser derrotado. Na 1.59.0 a asa de luta foi removida.

**Não verificado:** a investida e a coroa em multiplayer (outros jogadores vendo os efeitos) e com o shader pack do mod ligado.

Pedido de 2026-11-25 ("1.57.0") **concluído**: o outro nó novo ligado a "Adicione" em `Mods/Otherside/Adicionar.canvas`, que pede um lugar novo no Atlas Estelar e uma asa com poderes para o Little Angel. O pedido:
- O lugar novo abre com uma chave que The Silhouette dropa.
- Na ilha há um templo onde o Little Angel nasce.
- Um HUD para desbloquear a ilha com a chave.
- A asa com poderes usa como referência a primeira parte de https://www.youtube.com/watch?v=g79UhTJYMVc.
- O usuário pediu ainda: "use blockbench para modelos".

**Asa Serafim** (`entity/SeraphWingEntity`, `client/model/SeraphWingModel`, `client/renderer/SeraphWingRenderer`):
- **Modelo:** feito no Blockbench pelo MCP (`blockbench/seraph_wing.bbmodel`, 50 cubos, textura 128×256 pintada por script) e convertido com `tools/bbmodel_to_java.py`. Tem um `core` (gema e anel) e, de cada lado, `wing_*` → `arm_*` (osso, 6 coberteiras, 6 secundárias) → `fore_*` (osso, 10 primárias em leque).
  - **Armadilha:** o grupo de topo não pode se chamar `root`, porque o gerador declara `PartDefinition root` duas vezes. Ele foi renomeado para `body`.
  - **Armadilha:** o `risky_eval` do MCP recusa código com `//` ou `console.`.
- **Animação:** procedural, pose a pose:
  - antecipação em cada poder;
  - golpe sem desaceleração (`pulse` com subida quadrática);
  - passada do ponto (`backOut` na entrada);
  - o `fore` atrasado em relação ao braço;
  - os lados levemente defasados, sem twinning.
- **Desenho:** `entityTranslucentEmissive` em luz cheia, com uma cópia 6% maior e fraca como halo, que fica forte no clarão da batida.
- **Entidade:** `Entity` (MISC, `noSave`), invulnerável. Segue o anjo de lado e acima, virada para o alvo dele.
  - Fica em `STATE_IDLE` com recarga de 110 ticks (80 na primeira) e roda os poderes `FEATHERS`/`CRESCENTS`/`ABYSS`/`BEAT`, às vezes pulando um.
  - Penas e meias-luas são `Shot`s do servidor desenhados com partículas. A meia-lua atravessa e acerta cada um uma vez.
  - Fica `STATE_GONE` (some em 20 ticks) quando o dono não existe, está morto ou não está `isAwake()`.
- **No anjo:** `LittleAngelEntity.callWing` roda a cada 20 ticks, depois da intro e com alvo, e guarda o UUID da asa. Se a asa sumiu, chama outra.

**Chave Celestial** (`item/CelestialKeyItem`): é o primeiro pool, garantido, de `loot_table/entities/silhouette.json`. Textura 16×16 e modelo gerados por `tools/sky_sanctuary_157_assets.py`.

**Atlas Estelar** (`world/StarAtlas`, `client/StarAtlasScreen`):
- `Place` ganhou `sealed`, e há `SKY_SANCTUARY` (tamanho 12, cor 0xFFD46B).
- **Guarda:** o que o jogador abriu fica no `persistentData` (`otherside_atlas_opened`, bits por ordinal), copiado no `PlayerEvent.Clone`.
- **Pacotes:** `Unseal` (C→S) e `Opened(mask, just)` (S→C).
  - O `Opened` é mandado no login, ao usar o atlas e ao abrir um lugar.
  - O cliente guarda `StarAtlas.clientOpened` e chama `clientUnsealed`, que dispara a animação na tela.
- `travel` recusa um lugar fechado.
- **HUD:**
  - planeta escurecido, anel de ouro e cadeado (`drawPadlock`);
  - painel com a chave girando, o texto e quantas chaves há, e os botões Desbloquear/Cancelar;
  - animação de 34 ticks: treme, a argola abre com passada do ponto, o cadeado estoura em pedaços, o anel se expande e o planeta acende.
- **Armadilhas:**
  - A tela desenha os widgets antes da galáxia, então os botões são desenhados de novo por cima do painel.
  - O painel vai em z=400, senão os nomes dos planetas aparecem através dele.

**Santuário Celeste** (`world/SkySanctuary`, `worldgen/sanctuary/SanctuaryPlan` e `SkySanctuaryGenerator`):
- **Dimensão** `otherside:sky_sanctuary`: `min_y` 0, altura 384 (assim o shader não confunde com o Castelo no Vazio), efeitos do Overworld, `fixed_time` 5000. O bioma é claro e não tem spawns. Os JSONs vêm do script.
- **Planta** fixa, igual em todo mundo, seguindo a skill de construção:
  - **Ilha:** grama em y=100, raio de ~46 com borda ondulada e cone de pedra pendurado (de tufo a calcita).
  - **Templo:** base de 3 degraus; colunata de colunas a cada 4 blocos com teto em 15; salão de paredes 17 com pilares 1 bloco para fora; cúpula (raio 9, nervuras de ouro, óculo de vidro) até 27; torres redondas até 33.
  - **Paredes:** degradê de andesito polido → diorito → calcita, com tijolo de quartzo como acento (1 em 9).
  - **Arredores:** caminho com postes, chafarizes, flores e cerejeiras.
- **Chegada:** o Atlas leva ao fim do caminho (0, 101, 34), virado para o templo.
- **O anjo:** `SkySanctuary.tick` roda a cada 20 ticks. Quando um jogador (não criativo) chega a 26 blocos do salão e não há anjo, chama `LittleAngelEntity.summon` no pátio (0, 101, 10). A próxima vez só depois de 6000 ticks, num `WeakHashMap` por nível (só enquanto o servidor roda).

**Demo** `./gradlew runClient -PcutsceneDemo=sanctuary` (`client/cutscene/SanctuaryDemo`), com 21 fotos `sanctuary_*`:
- o atlas selado, o painel, o tremor, a explosão e o planeta aberto;
- a frente, o alto, o salão, as torres e a ilha vista de baixo;
- a asa abrindo, parada e em cada poder.
- **Visto nas fotos:** tudo aparece. Por baixo, a ilha fica escura porque é a sombra do próprio céu.
- **Acidente:** apaguei `run/saves/New World` e o recriei copiando `ArenaProbe` (o mesmo mundo, sem os chunks).

**Testes:** novos `testSeraphWingFightsBesideTheAngel`, `testCelestialKeyOpensTheSanctuary` e `testSkySanctuaryPlan`. `testStarAtlasKnowsTheWorlds` agora espera 3 lugares. São 235 GameTests passando. `testCombatGuardFromTheFront` falhou uma vez (instável, já conhecido) e passou na rodada seguinte.

**Não verificado:**
- a luta completa no Santuário com um jogador de verdade, incluindo a fase do céu a partir da ilha;
- o desbloqueio em multiplayer;
- o visual da asa com o shader pack do mod.

Pedido de 2026-11-25 ("1.56.0") **concluído**: o nó novo ligado a "Adicione" em `Mods/Otherside/Adicionar.canvas`, com a lista de correções do shader (com 3 imagens). O outro nó novo (ilha do Little Angel no Atlas Estelar) virou a 1.57.0.
- **Grama e relevo:**
  - `program/lit.fsh` tirava a altura do relevo do brilho da textura. No `grass_block_side_overlay`, isso puxava a borda verde para o meio da lateral, que aparecia como uma faixa.
  - Agora `heightAt` lê `normals.a` (LabPBR), e as saliências vêm do próprio mapa normal.
  - Sem pacote de textura, o Iris empresta um mapa plano (0x7F7FFFFF, altura 1), então as texturas do jogo ficam como são.
- **Pontos pretos na água:** ao longe, a normal das ondas virava o raio refletido para baixo, e o SSR acertava o fundo escuro. Em `water.fsh`, o raio refletido agora fica sempre acima do horizonte (`dirWorld.y = max(abs(y), 0.02)`).
- **Água que se mexe:**
  - `program/water.vsh` sobe e desce os vértices do topo com `waveHeight` (até 0,055 × `WATER_WAVES`, menos ao longe).
  - O corpo da água não usa mais a luma da textura parada; usa a crista da onda.
  - Visto de baixo, a superfície mostra o mundo de cima (`colortex4`, entortado) dentro da janela de Snell, ou a cor da água por reflexão interna total. Alfa 1.
- **Luz colorida** (`COLORED_LIGHTS`, `lib/voxel.glsl`):
  - **A grade:** são 128×64×128 blocos em volta do jogador, em imagens do Iris (`image.voxelImg` R8UI e `image.lightImgA/B` RGBA16F em `shaders.properties`, com `iris.features.optional = CUSTOM_IMAGES COMPUTE_SHADERS`).
  - **Marcação:** `shadow.vsh` (agora `#version 430`) marca cada bloco pelo `at_midBlock`: 10..19 para luzes, pelos ids novos 10010..10019 do `block.properties`; 10 para outras luzes (`at_midBlock.w`); 1 para sólidos (`MC_RENDER_STAGE_TERRAIN_SOLID`).
  - **Espalhamento:** dois passes de compute por quadro, `shadowcomp.csh` (A→B, deslocando com `previousCameraPosition`) e `shadowcomp1.csh` (B→A). Cada bloco de ar recebe a média dos 6 vizinhos × 0,995.
  - **Leitura:** `sceneLight` usa só o tom de `lightSamplerA` (trilinear com `texelFetch`). O brilho continua sendo o do lightmap do jogo.
  - **Armadilhas:**
    - A primeira versão alternava entre A e B pelo `frameCounter`, mas o compute nunca espalhava. Foi trocada pelos dois passes.
    - O Iris só reconhece uma opção liga/desliga testada como `#ifdef NOME`. Com `#if defined X && ...`, o log dizia "Invalid pack option" e as imagens não eram criadas.
  - As pontas das próprias luzes brilham na cor delas.
- **Partículas:** com `PARTICLE_SHADOWS`, elas usam `sceneLight` (como folhas, sem direção) com sombra.
- **Debaixo d'água** (`UNDERWATER_EFFECTS`, `composite.fsh`):
  - A imagem ondula; há absorção `exp(-d × (0,12; 0,05; 0,035) × UNDERWATER_FOG)` misturada à cor da névoa.
  - Os feixes de luz usam `caustics` projetada na direção do sol, em 16 passos ao longo da vista; os cantos ficam mais escuros.
  - `applyFog` não aplica mais a névoa do jogo debaixo d'água: ela pintava o fundo próximo todo de azul.
- **Nuvens** (`CLOUD_STYLE` 0/1/2, `lib/clouds.glsl`):
  - `deferred.fsh` agora escreve `RENDERTARGETS: 0,4` e desenha as nuvens antes da cópia, então a água as reflete.
  - **Volumétricas:** camada de `CLOUD_HEIGHT` até +110, `CLOUD_QUALITY` passos, 3 passos de luz, Beer × powder e fase para a frente.
  - **Suaves:** um plano a +30 com cobertura 2D, mais clara do lado do sol.
  - **Quando aparecem:** só com `hasSkylight`. No Castelo no Vazio (`heightLimit == 320 && bedrockLevel == 0`) não há nuvens do céu.
  - As nuvens do jogo são descartadas em `gbuffers_clouds`. As caixas do castelo (cor pura, desenhadas no estágio das nuvens) passam por `castleCloud` em `unlit.fsh`: sol, prata, ruído suave e o topo mais claro.
  - **Armadilha:** `noise2`/`noise3` são funções embutidas do GLSL (erro "overloaded functions").
- **Servidores da Saf:**
  - `server.png` e `server_top.png` tinham 485 pixels com alfa 0. O `SafAssets` escrevia `RACK_DARK` e os LEDs sem o 0xFF. Sem shader o jogo desenha o sólido inteiro, mas o shader cortava buracos.
  - Agora há `opaque()` no gerador, e as duas texturas foram corrigidas.
  - **Tentativa descartada:** forçar alfa 1 no estágio sólido. Com o Sodium, o recorte (grama, flores, tochas) passa no mesmo estágio, e tudo virou quadrado.
- **Demo `shaderpack`:** fotos novas `pack_grass`, `pack_servers`, `pack_clouds`, `pack_lake` (lago de 30×30 com 4 de fundo), `pack_underwater`, `pack_underwater_down`, `pack_lights` (lanterna das almas, tocha de redstone, ametista e lanterna do mar à noite) e `pack_castle`.
  - **Armadilha:** o mod recopia o pack ao iniciar, mas o Iris já leu a cópia antiga antes. Ele recarrega ao entrar no mundo, então os erros da primeira leitura (às 00:0x do log) podem ser da cópia velha.
  - **Visto nas fotos:**
    - A borda da grama limpa e os racks inteiros com LEDs.
    - As nuvens volumétricas, inclusive refletidas na água.
    - O lago sem pontos pretos.
    - Vermelho, roxo e ciano em volta das luzes.
    - O fundo visível debaixo d'água.
    - As nuvens do castelo com sombreado suave.
- **Testes:** `testShaderPackFiles` agora confere:
  - `#version 430` no `shadow.vsh`;
  - `RENDERTARGETS: 0,4` e `skyClouds(` no `deferred`;
  - os dois estilos de nuvem e o `castleCloud(`;
  - os dois `shadowcomp`, as imagens e o `imageStore`;
  - a lanterna das almas azul;
  - o relevo vindo de `normals`;
  - a água se mexendo;
  - os racks opacos.
  - 232 GameTests passando.
- **Não verificado:**
  - O desempenho das nuvens volumétricas no Ultra.
  - A luz colorida em cavernas grandes ou andando rápido.
  - Pacotes de textura com LabPBR (o relevo foi testado só sem pacote).

Pedido de 2026-11-24 ("1.55.0") **concluído**: o nó novo ligado a "Adicione" em `Mods/Otherside/Adicionar.canvas` pedia melhorar a água do shader e adicionar mais opções de configuração.
- **Referência:** o vídeo https://www.youtube.com/shorts/iRbohorNFnw compara packs (Noble, Super Duper Vanilla, Derivative) numa estátua de anjo sobre o mar. A água ali é um espelho claro do céu e da estátua, entortado por ondas largas.
- **Água refeita:**
  - **Por que não no composite:** a primeira ideia foi desenhar a água no composite (a água deixando só a normal e a cor). Só que partículas, chuva e mão são desenhadas depois da água e sumiriam por baixo dela.
  - **Como ficou:** o novo `deferred.fsh` copia `colortex0` para `colortex4` (RGBA16F, sem limpar) entre o mundo sólido e o translúcido. Assim, `program/water.fsh` desenha a água inteira, opaca (alfa 1).
  - **O que o passe da água faz:**
    - Lê o fundo em `colortex4`, deslocado pela diferença entre a normal das ondas e a normal plana. Só desloca se `depthtex1` no ponto deslocado estiver atrás da superfície.
    - Mede a distância percorrida dentro da água (de `depthtex1` até a superfície) e aplica absorção `exp(-d × (0,52; 0,17; 0,11) / WATER_CLARITY)`, misturando com a cor do corpo d'água (o antigo `tint × (0,07; 0,17; 0,20) × luz`).
    - Faz as cáusticas (`lib/water.glsl`: senos dobrados em rede, deslocados na direção do sol, com a sombra do fundo).
    - Reflete o mundo com SSR em `depthtex1`/`colortex4` (agora com passos configuráveis) e, quando não acerta nada, o céu: `colortex4` na direção refletida, se ela estiver na tela e for céu (`depthtex1 = 1`); senão, `skyAt`. Por fim, o brilho do sol.
  - Debaixo d'água continua o desenho simples (alfa 0,55).
  - `composite.fsh` ficou só com os raios de sol. Saíram o `colortex2` e o `blend.gbuffers_water.colortex2`, e entrou `alphaTest.gbuffers_water = off`.
  - As ondas foram para `lib/water.glsl` (`waveHeight`/`waveNormal`/`caustics`): duas ondulações longas, quatro menores e anéis de chuva, achatadas com a distância.
- **Opções novas** (`lib/settings.glsl`, telas `LIGHT`/`WATER`/`DETAIL`/`CAMERA` em `shaders.properties` e textos nos dois `.lang`):
  - `SHADOW_SAMPLES`: as amostras de sombra agora seguem uma espiral de Vogel, então qualquer número funciona; o Poisson fixo de 12 saiu.
  - Luz: `SUN_BRIGHTNESS`, `AMBIENT_LIGHT`, `BLOCK_LIGHT`, `BLOCK_LIGHT_WARMTH`.
  - Água: `WATER_REFLECTION_STRENGTH/QUALITY`, `WATER_SKY_REFLECTION`, `WATER_REFRACTION(_STRENGTH)`, `WATER_CAUSTICS(_STRENGTH)`, `WATER_CLARITY`, `WATER_SUN_GLINT`, `WATER_WAVE_SPEED/SIZE`.
  - Relevo e plantas: `PARALLAX_DISTANCE/SAMPLES`, `PLANT_SWAY`.
  - Câmera: `VIGNETTE(_STRENGTH)`, `FILM_GRAIN`, `CONTRAST`, `COLOR_TEMPERATURE`.
  - Perfis novos `MEDIUM` e `ULTRA`.
- **Testes:**
  - `testShaderPackFiles` agora inclui o `deferred`; confere os quatro perfis (no `.properties` e nas duas línguas), pelo menos 40 opções e que a água lê `colortex4`/`depthtex1` e tem cáusticas.
  - Total: 232 GameTests passando.
- **Demo `shaderpack`:** com Iris e Sodium, não houve erros de compilação. Nas fotos `pack_water`/`pack_noon` aparecem o fundo de areia entortado, as cáusticas, o reflexo do carvalho e o azul mais forte na parte funda. O pôr do sol reflete o sol.
  - Os pontos brancos na borda do lago são a espuma do próprio mod (`WaterEffects`).
  - Iris e Sodium voltaram para `$TEMP/irisjars`.
- **Não verificado:**
  - Mar fundo e grande (a demo só tem um lago raso).
  - Os perfis Médio, Ultra e Simples.
  - O desempenho do Ultra.

Pedido de 2026-11-24 ("1.54.0") **concluído**: os 2 nós laranja novos ligados a "Adicione" em `Mods/Otherside/Adicionar.canvas`. Pediam melhorar o shader com sombras, reflexos, água realista e parallax, como as 4 imagens de referência; arrumar o vento da chuva, que empurrava para o lado contrário ao da chuva inclinada; e que a chuva fraca fosse só um chuvisco.
- **Direção da chuva (causa):** em `RainClient.slantX/Z` o topo de cada coluna ia para o lado do vento e a base para o outro, então a gota descia **contra** o vento das folhas. Agora `slant = -dir × 0,65 × força`: os topos inclinam contra o vento e a gota cai a favor. Vale para o mixin e para a cortina do aguaceiro. A demo `rain` registra `towards` (direção) e `slant`, com sinais opostos.
- **Chuvisco:**
  - `RainClient` ganhou `light`/`drizzle()` (0..1, suavizado como o `heavy`) e `streaks()`.
  - O `LevelRendererRainMixin` ganhou um segundo `@WrapOperation` em `VertexConsumer.setColor(FFFF)`, ordinais 0 a 3, que são os quatro cantos da chuva; a neve vem depois. Ele multiplica o alfa por `streaks` (0,25 no chuvisco).
  - O `onRenderStage` virou `sheets(...)` genérico, que desenha a cortina do aguaceiro (cantos dos blocos) e as folhas do chuvisco no centro das colunas. Elas usam a textura `textures/environment/drizzle.png` (34 gotas de 3 a 6 px, gerada por `tools/otherside_154_assets.py`) e descem devagar (velocidade base 1,6).
  - Com um pacote do Iris ligado, a cortina do aguaceiro fica mais cinza e com metade do alfa (o pack ilumina partículas de outro jeito).
- **Pacote de shaders "Other Side Shaders" (`src/main/resources/shaderpacks/otherside/shaders`):**
  - GLSL `#version 330 compatibility`, iluminação direta (forward) nos gbuffers, HDR em `colortex0` (RGBA16F) e tone mapping ACES no `final`.
  - `lib/settings.glsl`: opções. `lib/uniforms.glsl`: todos os uniforms, declarados uma vez. `lib/common.glsl`: cor linear, ruído IGN, distorção do shadow map, luz do sol e da lua por `sunAngle`, névoa com `fogStart/fogEnd` (pega a neblina do aguaceiro e a da água) e céu. `lib/lighting.glsl`: sombra e luz.
  - Os programas `program/lit.*` (terreno, blocos, entidades, mão, partículas), `program/water.*` e `program/unlit.*` (céu, sol e lua, nuvens, chuva, emissivos, glint, básico) são incluídos por arquivos de 3 linhas com um `#define`.
  - **Luz:** usa o lightmap do próprio jogo, separado em parte de bloco e parte de céu (`max(bloco, céu × (ambiente + sol × N·L × sombra))` pesado por `skyL³`). Assim noite, cavernas, Nether, End e as dimensões do mod mantêm a luz delas.
  - **Sombras:** comparação manual (`step(d.z - 0,0001, textureLod(shadowtex1))`, 12 amostras Poisson giradas). Três armadilhas encontradas na demo:
    - O `shadowHardwareFiltering` com `sampler2DShadow` sempre dava "aceso".
    - `texture()` dentro de `if` não uniforme também dava "aceso" na AMD. Use `textureLod`.
    - O bloom com limiar baixo apagava as sombras. Agora o limiar é 2,2.
  - **Viés das sombras:** nas plantas o viés vai para o lado da luz, não da normal.
  - **Água** (`block.10008`): ondas por soma de senos com derivadas, gotinhas na chuva, Fresnel e brilho do sol com sombra. Grava a normal e a luz do céu em `colortex2` (com `blend.gbuffers_water.colortex2 = off`). O `composite` faz reflexo em tela (40 passos e 5 de refino em `depthtex1`; sem acerto usa o céu × skyL) e raios de sol (28 amostras de `depthtex0 == 1` até o sol).
  - **Parallax** só no terreno, até 18 blocos: altura = luminância da textura dentro do tile (`mc_midTexCoord`), 16 passos, mais normais de relevo pela diferença de um texel.
  - **Plantas:** `block.10001` (topos), `10002` (folhas) e `10004` (metade de cima das plantas altas) balançam no gbuffer e na sombra.
  - **Perfis:** `SIMPLE` e `HIGH` (o padrão) e telas Luz/Água/Câmera, com textos em `shaders/lang/{en_us,pt_br}.lang`.
  - **Opções:** precisam aparecer num `#ifdef X` simples; com `#if defined A && defined B` o Iris não reconhece a opção.
- **Instalação (`client/OtherSideShaderPack`):**
  - Só com o Iris carregado: copia o pacote de dentro do jar (`IModFile.findResource`) para `<jogo>/shaderpacks/Other Side Shaders/`.
  - `otherside_version.txt` guarda a versão do mod mais um CRC32 dos arquivos. Se mudar, o pacote é copiado de novo (o `.txt` de opções do Iris fica ao lado e é mantido).
  - O Iris carrega o pacote antes da cópia. Por isso, no primeiro tick num mundo, se o pacote copiado for o que está em uso, `Iris.reload()` é chamado.
  - `use(on)` escolhe o pacote e liga ou desliga os shaders por reflexão (`Iris.getIrisConfig().setShaderPackName/setShadersEnabled/save`, `Iris.reload`).
  - O botão "Shaders do Other Side" aparece na tela de efeitos só com o Iris (textos em `tools/otherside_154_lang.py`).
- **Testes:**
  - GameTest novo: `testShaderPackFiles`. Confere os 20 programas com os dois estágios em GLSL 330 e os includes resolvidos, que o número de render targets bate com as saídas de cada fragment, que toda opção dos perfis e telas está definida e tem nome nas duas línguas, além do id da água, da textura do chuvisco e dos textos do botão.
  - Total: 232 GameTests passando.
- **Demo nova `shaderpack` (`client/cutscene/ShaderPackDemo`):** um prado com lago, carvalho, grama alta e um muro de pedra, com fotos `pack_*` ao meio-dia, na água, no muro, no nascer e no pôr do sol, à noite e num aguaceiro.
  - Ela precisa de `iris-neoforge-1.8.14-beta.1+mc1.21.1.jar` e `sodium-neoforge-0.8.13+mc1.21.1.jar` (da instância "Teste de Mod") em `run/mods` e de `run/config/iris.properties` com `shaderPack=Other Side Shaders`.
  - Tire os jars de `run/mods` depois: outras demos e o servidor de GameTest não devem rodar com eles.
- **Não verificado:**
  - O relevo (parallax) aparece pouco nas fotos: o muro foi visto de frente e à sombra.
  - O perfil Simples não foi fotografado.
  - Desempenho na máquina do Marco; outras dimensões com o pacote.

Pedido de 2026-11-24 ("1.53.0") **concluído**: os 3 nós laranja ligados a "Adicione" em `Mods/Otherside/Adicionar.canvas`. Pediam inverter o lado em que as nuvens do Castelo no Vazio giram, um shader compatível com o mod (cinematográfico, com opção simples e uma alta com sombras realistas e água com física, sempre compatível com os efeitos do mod) e que quanto mais forte a chuva, mais vento ela crie e mais ela incline, com o vento da chuva afetando as folhas que caem.
- **Nuvens (`client/VoidCastleEffects`):** constante `TURN = -1` (horário visto de cima). O giro (`spin += TURN * ...`), o sinal dos braços da espiral (`- TURN * log(rad/EYE) * 1.35`, para continuarem arrastando atrás) e a cinza da arena usam essa constante.
- **Vento da chuva:**
  - `RainWeather.Strength` ganhou `wind` (fraca 0,15, média 0,4, forte 0,85).
  - Em `RainWeather.set`, se não houver Vento soprando, `WindWeather.turn` sorteia uma direção nova para o ar, sem começar um Vento. `WindWeather.angle(server)` devolve a direção.
  - No cliente, `RainClient.wind()` segue `serverRain × força.wind` (o nível do servidor, sem a escala da garoa; fora do Overworld usa a média), mudando até 0,005 por tick. `WindClient` sopra pelo menos isso: `max(WindWeather.strength, RainClient.wind())`. Com isso o balanço das plantas, os fiapos de vento, o som e as folhas seguem a chuva.
  - Inclinação: `RainClient.slantX/Z = dir × 0,65 × WindClient.strength`. A direção mostrada (`WindClient.shownAngle`) vira até 1,5° por tick até a do servidor, para uma chuva nova no meio de outra não fazer a chuva pular de lado.
  - O mixin novo `mixin/core/LevelRendererRainMixin` (`@WrapOperation` em `BufferBuilder.addVertex(FFF)` dentro de `renderSnowAndRain`, `require = 0`) soma `slant × y` a cada vértice. As colunas da chuva e da neve são desenhadas relativas à câmera, então cada coluna vira uma folha reta inclinada.
  - A cortina extra do aguaceiro usa o mesmo cisalhamento, então as duas chuvas ficam paralelas.
  - `LeafEffects`: a brisa da chuva agora sopra na direção do vento (antes ia sempre para +x) e caem mais folhas com vento (`0,6 × wind`).
- **Visual cinematográfico (`client/CinematicShader`):**
  - Opção de cliente `cinematicShader` (`ParticleSettings.Cinematic`: OFF (padrão), SIMPLE, HIGH), com um segundo botão na tela de efeitos do mod. Textos em `tools/otherside_153_assets.py`.
  - Roda um `PostChain` próprio em `AFTER_LEVEL` (prioridade LOWEST: o último passo `blit` limpa a profundidade da tela principal), antes da mão e da HUD. O que o mod desenha no mundo já está na imagem.
  - Recarregado em `RegisterClientReloadListenersEvent` e redimensionado quando a tela muda. Um erro ao carregar é registrado uma vez e o visual fica desligado.
  - Pulado quando `IrisApi.isShaderPackInUse()` é verdadeiro (por reflexão, sem depender do Iris).
  - `shaders/post/cinematic_simple.json`: o passo `cinematic_grade` faz as cores de filme (sombras frias, luzes quentes, curva S leve, saturação 1,12), a vinheta e o grão.
  - `shaders/post/cinematic_high.json`:
    - `cinematic_bright` separa o que brilha (o céu pesa 0,3).
    - Quatro passos de `cinematic_blur` gaussiano (raio 1,5 e depois 4).
    - `cinematic_rays` faz os raios de sol: 32 amostras até o sol na tela, somando o céu claro (profundidade 1) com decaimento.
    - `cinematic_high` junta tudo: AO por pares opostos em profundidade inversa (só vincos côncavos escurecem, saltos de profundidade são ignorados), névoa azulada pela cor da neblina, bloom, raios e as mesmas cores do Simples.
  - Uniformes vindos do Java:
    - `Near`/`Far`/`ProjScale` (para a AO).
    - `FogR/G/B` e `Haze` (0 com a câmera dentro de um fluido).
    - `SunX/SunY/SunVis`: o sol do céu (`-sin a, cos a, 0`) passa pelas matrizes do evento. `SunVis` cai com o sol baixo, a chuva e o sol fora da tela, e só vale em céus `NORMAL` com luz do céu.
  - Sombras projetadas de verdade e água com física não entram: não dá para fazê-las no pós-processamento.
- **Demo:** `runClient -PcutsceneDemo=rain` agora põe um carvalho no prado. Fotografa a chuva forte contra ele (inclinada, com folhas) e depois `cine_off`/`cine_simple`/`cine_high` contra o nascer do sol atrás da árvore, além de `cine_high_table`/`cine_off_table` e `cine_high_night`. O log mostra o vento, a inclinação, o modo desenhado e o `SunVis`.
- **Testes:** `testRainBringsWind` e `testCinematicShaderFiles` (cada passo aponta para um programa que existe, os samplers e uniformes estão declarados, os alvos existem e os textos estão nos dois idiomas).

Pedido de 2026-11-24 ("1.52.0") **concluído**: os 4 nós roxos ligados a "Adicione" em `Mods/Otherside/Adicionar.canvas`. Pediam um modelo novo da Mesa de Cirurgia Mecânica feito no Blockbench, forças de chuva diferentes (forte, média e fraca) com gráficos melhores, magias utilitárias para facilitar a construção, e tirar Nether, End e Dimensão Espiritual do item de teletransporte, refazendo o modelo dele "com o chatgpt". O ChatGPT não está ao meu alcance, então o modelo 3D foi feito em código.
- **Módulo comum `tools/ao_bake.py`:** reúne o que o escudo da 1.51.0 fazia.
  - `pack(elements, size, density)` dá a cada face o seu retângulo de texels.
  - `samples(..., reach, ground)` lança raios de oclusão (o chão em y=0 é opcional).
  - `json_elements` escreve os elementos do modelo do Minecraft e `bbmodel` gera o projeto do Blockbench com a textura embutida.
  - `guardian_shield_texture.py` agora usa esse módulo e produz exatamente a mesma textura.
- **Atlas Estelar:**
  - `StarAtlas.Place` só tem `OVERWORLD` e `VOID_CASTLE`. Saíram `nether()`/`safe()`, as texturas `planet_{spirit,nether,end}` e os textos desses lugares, inclusive em `void_castle_149_assets.py`.
  - `travel` para o Overworld usa `home()` (cama ou spawn), venha de onde vier.
  - Modelo 3D em `tools/star_atlas_model.py`: livro de 23 cubos, textura 128×128 com 2 texels por pixel, carta do céu e ametista brilhando por cima.
  - Também gera `blockbench/star_atlas.bbmodel`.
- **Mesa de Cirurgia (`tools/surgery_table_model.py`):**
  - 31 cubos, com a cabeça no norte como antes; as colunas dos braços ficam no mesmo lugar, para o `SurgeryTableRenderer` continuar servindo.
  - Peças: base, coluna com pistão, caixa com grade sob as pernas, assento, encosto a 45° com travesseiro, apoio de pernas a 22,5°, apoios de braço (botões à esquerda, tela inclinada à direita), cabos e colares cromados nas colunas.
  - O acolchoado tem gomos ao longo do comprimento de cada peça (o `b` da face de cima).
  - Textura `block/surgery_table.png` com sombra (chão incluído) e `_glow` desenhado com `neoforge_data` em luz 15. O modelo usa `render_type cutout` e `ambientocclusion false`.
  - As texturas `surgery_chair_{frame,pad,grille}` foram apagadas. O `surgery_chair_assets.py` agora só gera a tela do monitor, a marca nas costas e os textos.
  - A base começa em z 3, não em 2: um canto na diagonal fazia o `testNoBlockModelSwaysLikeAPlant` achar que era topo de planta.
- **Chuva (`world/RainWeather`, `client/RainClient`):**
  - Quando começa a chover no Overworld, o servidor sorteia a força (`pick`: 40% fraca, 40% média, 20% forte; trovoada é sempre forte). Se começar a trovejar no meio da chuva, ela vira forte.
  - A força fica salva em `otherside_rain` e é sincronizada pelo payload `otherside:rain`.
  - Comando `/weather rain light|medium|heavy [duração]`: o literal `rain` é mesclado ao comando vanilla.
  - Cliente, chuva fraca: o servidor só manda o nível de chuva quando ele muda, então o cliente guarda o valor do servidor (`serverRain`) e escreve `serverRain × 0,45` em `level.setRainLevel`. A escala vai mudando aos poucos.
  - Cliente, chuva forte: em `AFTER_WEATHER` desenha uma segunda cortina de chuva entre as colunas do jogo (nos cantos dos blocos), com a textura `rain.png`. Ela rola mais rápido e se inclina com o `WindClient`.
  - A neblina fecha até 52 blocos (`RenderFog`, cancelado para valer) e a cor da neblina fica mais cinza.
  - Há respingos extras (`RAIN`/`SPLASH`, na quantidade de `ParticleSettings.amount()`) e o som da chuva toca mais vezes.
  - Demo: `runClient -PcutsceneDemo=rain` (`RainDemo`) tira fotos da mesa (de dia, de lado e à noite), da chuva forte, fraca e média, e do Atlas na mão.
- **Magias (`magic/Shaping`):**
  - `EXCAVATE` (utilitária, vem da Transferência; prática 15): cubo de lado 3/4/5, ou túnel 3×3 com 3× o comprimento (agachar e lançar troca o modo de graça).
  - `SWAP` (utilitária, vem da Escavação; prática 25): busca em largura pelos blocos do mesmo tipo virados para a face mirada, até o raio 2/3/4. `keepShape` copia as propriedades do bloco antigo para o novo.
  - `FLATTEN` (utilitária avançada, vem da Escavação; prática 70): raio 3/5/7. Tira os blocos de até 10 acima dos pés e tapa os buracos de até 3 abaixo, os mais fundos primeiro, com o `fillItem` do chão (grama → terra, e a camada de cima volta a ser grama). O material é tirado do inventário na hora em que cada bloco é colocado.
  - O trabalho fica numa fila (`PENDING`) espalhada por cerca de 24 ticks.
  - Ao quebrar, os drops são calculados com uma picareta de netherite e vão para o inventário.
  - Os blocos aceitos (`breakable`) não podem ser de ar, líquido, block entity, dureza < 0 ou ≥ 50 nem área protegida, e é disparado um `BlockEvent.BreakEvent`.
  - Se nada for feito, a mana não é gasta.
- **Testes:** `testStarAtlasAndSurgeryTableModels` (com `checkBakedModel`), `testRainStrengths`, `testBuildingHelperSpells` e o `testStarAtlasKnowsTheWorlds` atualizado.

Pedido de 2026-11-23 ("1.51.0") **concluído**: fazer o mesmo (textura com oclusão de sombra) no modelo de escudo que o Marco fez no Blockbench para usar junto com a estátua, e trocar o escudo por ele.
- **Modelo:** o projeto `Documents/modelos blockbench/Modelos de mods/GuardianShieldItem.bbmodel` (29 cubos, formato Bloco/Item Java, 64×64) virou `blockbench/guardian_shield_item.bbmodel`. A textura antiga foi salva ao lado dele (`GuardianShieldItem_textura_antiga.png`), e o projeto agora aponta para `textures/item/guardian_shield.png` do repositório.
- **Textura (`tools/guardian_shield_texture.py`):** desta vez tudo é feito em Python, sem o Blockbench.
  - Antes, as partes espelhadas dividiam os mesmos pixels. Agora cada face ganha seu próprio retângulo (empacotamento em prateleiras, 1 texel por pixel).
  - Para cada texel, calcula o ponto e a normal (convenções de face do Minecraft, com a rotação de cada cubo) e lança 40 raios contra os cubos (numpy, até 8 px).
  - Pinta com as mesmas funções do `portal_guardian_texture.py`. A placa da frente leva a cruz ciano (com sulco escuro) e 4 rachaduras saindo dela; atrás ficam duas faixas entalhadas.
  - Escreve o .bbmodel (UVs novos + textura embutida) e `textures/item/guardian_shield_glow.png`.
  - Uso: `python tools/guardian_shield_texture.py <entrada.bbmodel> blockbench/guardian_shield_item.bbmodel`.
- **Brilho:** `tools/bbmodel_item_to_json.py` ganhou `--glow`. Para cada face com pixel brilhante, ele cria uma cópia plana 0,01 px à frente, com a textura `#glow`, `"shade": false` e `"neoforge_data": {"block_light": 15, "sky_light": 15}`.
- **Renderer:** o item agora tem 30 px de altura (1 a 31), então o ponto de apoio no antebraço passou de y −7 para −8 px (`StoneSentinelRenderer.ShieldLayer`). Os transforms de exibição (GUI, mão, chão) vêm do modelo novo, e a pose de defesa foi recalculada pelo conversor.
- **Testes:** `testGuardianShieldStatueTexture` verifica a textura 64×64 pintada, o brilho só na cruz e nas rachaduras (ciano), que cada face tem UV próprio e que a camada de brilho está em luz 15.
- **Verificado no cliente** (`runClient -PcutsceneDemo=sentinel`): o modelo carrega, a cruz brilha no escuro em 3ª pessoa, no ícone da hotbar e no braço do Guardião.

Pedido de 2026-11-23 ("1.50.0") **concluído**: refazer a textura (com oclusão de sombra) do modelo que o Marco fez no Blockbench, uma estátua com rachadura nas costas, e trocar o modelo do Guardião do Portal por ele.
- **Modelo:** o projeto aberto no Blockbench (`Documents/modelos blockbench/Modelos de mods/PortalGuardianEntity.bbmodel`) virou `blockbench/portal_guardian.bbmodel`. Ele tinha só 4 animações (levantando, parado, ataque escudo, cansado). As outras 4 (andar, correndo, pancada, espinhos) vieram do modelo antigo, com os ossos renomeados `leg3`/`bone5`/`pe3` → `leg2`/`bone4`/`pe2`. Depois rodei `python tools/bbmodel_to_java.py blockbench/portal_guardian.bbmodel PortalGuardian portal_guardian`. As texturas antigas que estavam no projeto foram salvas ao lado do .bbmodel do Marco (`PortalGuardianEntity_textura_antiga_0/1.png`).
- **Textura (`tools/portal_guardian_texture.py`):**
  - Um script no Blockbench (`risky_eval`) percorre cada texel de cada face, acha a posição e a normal no modelo e lança 40 raios no hemisfério (até 14 px) contra todos os cubos e o chão. O resultado vai para um JSON de amostras `[u, v, x, y, z, nx, ny, nz, ao, grupo, face, a, b, cubo]`.
  - O script em Python pinta a partir dessas amostras: pedra com ruído 3D (sem emenda entre faces), líquen nos topos, musgo onde a oclusão é alta, terra nos pés, rachaduras finas, luz de cima, AO (`0.30 + 0.70·ao^1.4`) e bisel nas bordas.
  - A rachadura nas costas é uma polilinha em (x, y) com galhos, aplicada nos texels de `up`/`body`/`down` virados para trás (+z). Tem núcleo ciano, borda escura e lábios claros.
  - Também pinta os olhos (3 losangos em y 54,5 na frente da cabeça) e as runas na barra do tecido (`bone`/`bone3`).
  - Escreve `portal_guardian.png`, `_glow.png` e `_glow_fury.png`. As cores de brilho seguem a mesma regra do `AssetGenerator.generateSentinelTextures`, então rodar o gerador dá o mesmo resultado.
  - Para refazer a textura depois de mudar o modelo, as amostras precisam ser geradas de novo no Blockbench (o JSON não fica no repositório).
- **Escudo:** o antebraço novo tem uma placa de 1 px no lado de fora, então o escudo passou de x 2,4 para 3,1 (`StoneSentinelRenderer.ShieldLayer`).
- **Testes:** `testPortalGuardianStatueTexture` verifica a pele de 128×128 toda pintada, que o brilho só aparece nos olhos, nas runas e na rachadura (ciano) e que o brilho de fúria fica vermelho nos mesmos lugares.
- **Não testado no cliente:** o Guardião em jogo (as animações antigas no modelo novo, a posição do escudo e o brilho).

Pedido de 2026-11-23 ("1.49.0") **concluído**: os nós verdes ligados a "Adicione" em `Mods/Otherside/Adicionar.canvas`. Pediam para arrumar as nuvens bugadas (imagem) e as escadas bugadas da biblioteca (imagem), adicionar o spawn do player na dimensão e tirar o portal perto do castelo, deixar a biblioteca gigante e procedural, fazer a Chave do Vazio não levar mais à dimensão e ser encontrada nos baús do castelo, e criar um item que leva a outras dimensões por um menu 3D de galáxia.
- **Nuvens (`client/VoidCastleEffects.renderClouds`):** quando as nuvens são desenhadas, a pilha de model-view já tem a rotação da câmera: o `LevelRenderer` dá `pushMatrix` + `mul(frustumMatrix)` antes das entidades e só dá `pop` depois do clima. O `stack.mul(modelViewMatrix)` da 1.48.0 girava tudo duas vezes, e as caixas apareciam tortas e espalhadas. Tirei o push/mul/pop.
- **Escadas da biblioteca:** a escada larga usava `step(Direction.SOUTH.getOpposite())` (virada para o norte) mas subia para o sul, então os fundos dos degraus formavam uma parede. A biblioteca foi reescrita:
  - `CastlePlan.Flight(x, z, up, base, rise, across, width)` descreve cada lance de escada. `flight()` coloca os degraus virados para `up`, com o corpo embaixo (estantes nos lados, tábuas no meio), e anota os buracos que precisam ficar abertos na galeria de cima, nos degraus `rise-3..rise-1`, para a cabeça passar.
  - `libraryFlights()` e `libraryBridges()` existem para os testes.
- **Biblioteca gigante e procedural:**
  - `LIB_I0` = IC-12, `LIB_J0` = JC-6, `LIB_W` = 9, `LIB_D` = 10, `LIB_K` = 4. As galerias ficam em `GALLERIES` = {6, 12, 18}, com `GALLERY_1` e `GALLERY_2` mantidos.
  - Escada larga (3 ou 5 de largura, com laterais de tronco e corrimão) do fim da nave até a 1ª galeria. 1 em 3 tem outra igual na cabeceira norte.
  - Um lance de 2 de largura na galeria leste ou oeste até cada galeria seguinte, alternando os lados e evitando portas. Tem corrimão na ponta do buraco.
  - Pontes de 4 de largura (70% por galeria de cima) em `b = 13 + 12m`, entre os lustres, que evitam os lances.
  - O chão dos lados da nave é dividido em trechos de 6 a 9 blocos: `shelfRows`, `shelfStacks`, `readingBay`, `bookTower` e `study`. Postes e corrimões ficam abertos onde chegam escadas e pontes.
- **Spawn e portal:**
  - `RETURN_PORTALS` agora tem só o portal ao lado da chegada, a 12 blocos. O da praça do portão foi retirado.
  - A chegada virou uma praça de raio `SPAWN_R` = 8: estrela dourada no meio, anéis de pedra entalhada e pilares com lanterna de alma a cada 45°. Não há pilares no rumo da estrada nem no do portal.
- **Chave do Vazio:**
  - `VoidKeyItem` não tem mais `use`.
  - A receita `recipe/void_key.json` foi apagada.
  - `CastlePlan.loot()` agora aponta para `otherside:chests/void_castle/<nome>`. Cada uma dessas tabelas, geradas por `tools/void_castle_149_assets.py`, inclui a tabela vanilla e tem um pool com a chave: 4% a 8% nas salas comuns, 20% na biblioteca e 50% no `ancient_city` do salão.
- **Atlas Estelar (`item/StarAtlasItem`, `world/StarAtlas`, `client/StarAtlasScreen`):**
  - O `use` no cliente chama `StarAtlas.clientOpen`, que abre a tela.
  - `StarAtlas.Place` define os mundos e a posição, o tamanho e a cor de cada planeta: OVERWORLD, SPIRIT, NETHER, END e VOID_CASTLE.
  - Ao clicar, o payload `Travel(place)` vai ao servidor, que confere se o jogador segura o atlas e se não há cooldown (100 ticks) e chama `travel()`:
    - Castelo: `VoidCastle.travel`.
    - Saindo do castelo para o mundo de origem: também `VoidCastle.travel`. Para outro mundo: `forgetReturn`.
    - Overworld: a cama, ou o spawn pelo heightmap. Da Dimensão Espiritual, o mesmo lugar.
    - Dimensão Espiritual: o mesmo lugar, vindo do Overworld; de outros mundos, o spawn.
    - Nether: `nether()` procura chão firme com 2 de ar perto de x/8 e z/8; se não achar, faz uma plataforma de obsidiana.
    - End: `EndPlatformFeature.createEndPlatform` em `END_SPAWN_POINT`.
  - A tela faz a própria projeção em perspectiva. Estrelas, nebulosas e órbitas são somadas com aditivo; os planetas são texturas ordenadas por profundidade.
  - A câmera chega voando quando a tela abre. Ao escolher um planeta, voa até ele em 26 ticks com clarão branco e então envia o pacote.
  - As texturas (`gui/star_atlas/*`, `item/star_atlas.png`) vêm de `tools/void_castle_149_assets.py`.
- **Testes:**
  - Novos: `testVoidCastleLibraryStairsCanBeClimbed`, `testVoidCastleLibraryIsProcedural`, `testVoidCastleHasASpawn`, `testVoidKeyIsFoundInTheCastle` e `testStarAtlasKnowsTheWorlds`.
  - Atualizados: `testVoidCastleHasAGreatLibrary` (gigante, 3 galerias) e `testVoidCastleHasPortalsHome` (um portal só, nenhum no portão).
- **Demo:** `VoidCastleDemo` ganhou as vistas `spawn`, `library_high` e `library_stair`.
- **Não visto no cliente:** a tela da galáxia, as nuvens corrigidas, a biblioteca nova e a praça de spawn.

Pedido de 2026-11-23 ("1.48.0") **concluído**: o nó roxo de `Mods/Otherside/Adicionar.canvas` no Obsidian. Pedia uma ilha maior com o castelo no alto de uma montanha (caminho dando a volta até o topo), uma cutscene de chegada com um laser azul do céu, partículas de vento próprias para o chefe, nuvens quadradas girando em volta do castelo (referência: vórtice com buraco no meio), um portal no chão de volta ao Overworld, uma biblioteca enorme e um mob cavaleiro no castelo.
- **Montanha (`CastlePlan`):**
  - `GROUND` = 103 e `F` = 104 (o castelo subiu); planície em `LOW` = 63. O centro da montanha fica em `MOUNT_X`/`MOUNT_Z` (0, -7), com topo plano de raio `TOP_R` = 140 e encosta `FLANK` = 40 (inclinação 1:1, rochosa). A ilha vai até raio ~262 e a peça é de -290 a 290.
  - Estrada em espiral: `ROAD_TURNS` = 0.9 volta, terminando ao sul (`ROAD_END`). `roadT(angle)`, `roadRadius(t)`, `roadStand2(t)` (altura em meio-blocos, ímpar = laje de baixo) e `roadPoint(t)`. Cada coluna é calculada uma vez em `ground(x,z)` (cache ThreadLocal do record `Ground`): topo, fundo, rachadura, altura da estrada e borda (1 = mureta, 2 = poste). O piso (`paving`) é de ladrilhos e tijolos de deepslate.
  - `ARRIVAL` fica na planície, a `TOP_R+FLANK+16` do centro, no começo da estrada, com um caminho plano até o pé dela (`atArrival`). `onWay` é o caminho reto no topo até o portão.
  - Pontas de pedra só na planície, além das pontas penduradas embaixo e das ilhotas a 300–345.
- **Portais de volta:** `block/VoidReturnPortalBlock` (sem colisão, 12 px, inquebrável, luz 12). `entityInside` chama `VoidCastle.travel` com cooldown de 60. `CastlePlan.RETURN_PORTALS` tem 2 portais 3×3 (ao lado da chegada e na praça em `(9, GROUND, ZGATE+11)`), com moldura de blackstone cinzelada, cantos dourados e postes com lanternas de alma.
- **Cutscene de chegada (`client/cutscene/ArrivalCutscene`):** o payload `ArrivalScene(pos, ticks)` sai de `VoidCastle.travel` (`ARRIVAL_TICKS` = 90). O jogador fica escondido até o impacto (40%). O feixe e os anéis usam `RenderType.lightning()`, a câmera se afasta para fora da montanha, e há letterbox, clarão e tremor.
- **Vento (`client/VoidWindParticle`, `WaterParticles.VOID_WIND`):** sprite animado de 4 quadros, girado na direção da velocidade em relação à câmera; 1 em 4 é escuro. Usado em `SilhouetteEntity` (helper `swirl`) e em `SilhouetteTornadoEntity`.
- **Nuvens (`client/VoidCastleEffects`):** `Cloud` são caixas achatadas (4 ou 8 de altura) em 5 braços de espiral logarítmica a partir do olho `EYE` = 90 até 470, mais um anel grosso em volta do olho e 70 nuvens embaixo da ilha. São desenhadas com `POSITION_COLOR` pela pilha de model-view (`stack.mul(modelViewMatrix)`, como as nuvens do jogo), com cull e faces viradas para fora.
- **Grande biblioteca:** `Kind.GRAND_LIBRARY` é a sala fixa de índice 3 (`library()`), células `LIB_I0`..+4 × `LIB_J0`..+5, andares 0 a 2. Tem teto de claraboia, galerias em `GALLERY_1` = 6 e `GALLERY_2` = 12, escada larga no fim da nave e escada estreita no lado oeste. Os móveis ficam em `grandLibrary()`.
- **Cavaleiro do Vazio (`entity/VoidKnightEntity`, `client/renderer/VoidKnightRenderer`, `world/VoidKnights`):**
  - 40 de vida, 7 de dano, 12 de armadura, espada de ferro (15% netherite) e escudo.
  - Estados GUARD/WINDUP/LUNGE/STAGGER. Defende de frente; com `GUARD_HOLDS` = 3 bloqueios seguidos, cambaleia por 40 ticks. A estocada acontece entre 4 e 7 blocos de distância.
  - Aparece a cada 100 ticks em salas a 14–44 blocos do jogador, até 5 por perto e 40 no nível.
  - Os assets vêm de `tools/void_castle_148_assets.py`, e o "Sobre" do bestiário de `tools/bestiary_texts.py`.
- **Testes:**
  - Novos: `testVoidCastleRoadWindsUpTheMountain`, `testVoidCastleHasPortalsHome`, `testVoidCastleHasAGreatLibrary`, `testVoidKnightBlocksFromTheFront`, `testVoidKnightStaggersAfterThreeBlocks`, `testVoidKnightLunges` e `testVoidWindParticleIsRegistered`.
  - Atualizados: `testVoidCastleIsWalkable` (caminho do topo até o portão), `testVoidCastleIslandIsCrackedStone` (montanha + planície) e `testVoidCastleNothingFloats` (escadas > 45, porque a biblioteca ocupa células). Total: 219 passando.
- **Demo:** `VoidCastleDemo` ganhou as vistas `mountain`, `road`, `portal` e `library`, e a `arrival` agora fica na planície.
- **Não visto no cliente:** a cutscene de chegada, as nuvens novas, a partícula de vento, o visual do cavaleiro e a textura do portal.

Pedido de 2026-11-23 ("1.47.0") **concluído**: o nó laranja de `Mods/Otherside/Adicionar.canvas` no Obsidian. Pedia paredes próprias por sala, paredes com profundidade, salas mais bonitas, tirar o corredor que avançava para a frente, escadas de verdade, a arena circular fechada no meio do castelo (aberta pela Chave do Vazio, com cutscene da chave na tranca), o chefe **The Silhouette** e nuvens que giram em volta do castelo.
- **`CastlePlan` (grade nova):**
  - `C` = 7, e cada célula tem o próprio anel de parede (local 0 e 6): entre duas salas há duas paredes, cada uma da sua paleta. `X0` = `Z0` = -129, `IC` = 18, `JC` = 17, `JG` = 28.
  - Profundidade: pilastras (`pilaster`) onde as células de uma sala se encontram, cornija de degraus invertidos sob o teto, portas largas em arco e, por fora, peitoril e verga nas janelas, contrafortes a 2 blocos (`buttress`) e bordas em cada andar.
  - Sala `ARENA` fixa (células `IC`±3, `JC`-4..`JC`+2, andares 0 a 3). `arenaAt` desenha a arena de raio `ARENA_R` = 21 com a cúpula (`DOME_AT`/`DOME_TOP`), o selo em `SEAL_Z` e a tranca em `LOCK`. A arena não tem portas nem escadas, e `inArena`/`arenaOpen` são públicos.
- **Escadas em caracol (`spiral`):**
  - São 6 degraus da paleta em volta de um poste no meio da célula, um por bloco de andar. O último fica no piso de cima, e os três antes dele sobem por um buraco nesse piso.
  - É montada de forma provisória e desfeita se `flows` (portas ainda ligadas) falhar em uma das salas. A faixa em volta do buraco fica reservada.
  - `ladders()` agrupa por par sala de baixo/sala de cima e anda **de baixo para cima** (no mesmo andar, as passagens apertadas por último). Primeiro tenta uma escada em caracol em qualquer célula do par, depois uma escada de mão.
  - A escada de mão também pode se apoiar no poste de uma espiral que chega na célula (assim torres de 1 célula sempre têm lugar para entrar e sair).
  - `flows`/`walkable` tratam o buraco como não andável. Se, depois de tirar os móveis do meio, as portas ainda não se ligam, os móveis das paredes também saem (`Room.placed`).
- **The Silhouette (`entity/SilhouetteEntity`):**
  - 650 de vida e barra roxa. Estados: chegada, parado, passo das sombras, combo, tempestade (raios marcados), tornado (`SilhouetteTornadoEntity`), dreno de vida, embaralhar a barra e rajada.
  - Sem knockback e sem animação de dano; cada golpe tem 10% de chance de `blink()`.
  - Ao zerar a vida, `die` solta o loot, a XP e a mensagem, chama `VoidArena.defeated` e o remove.
  - O tornado define a velocidade (para dentro e girando) em vez de somar empurrões, senão o alvo entra em órbita.
- **`world/VoidArena`:**
  - `unlock` faz a animação do selo (80 ticks) e manda `LockScene` para a cutscene `client/cutscene/LockCutscene`.
  - A cada 10 ticks verifica se um jogador entrou na arena e chama o chefe; há um cooldown depois que ele some (SavedData `otherside_void_arena`).
  - O pacote `Hud` alimenta `client/SilhouetteHud` (vinheta vermelha e corações voando; glitch na barra).
- **Cliente:**
  - `client/VoidCastleEffects` (efeitos `otherside:void_castle`) desenha montes de nuvem em anéis em volta da arena, que escurecem e giram mais rápido na luta, e partículas na arena.
  - `SilhouetteRenderer` usa o modelo do jogador com poses por estado e a camada de olhos.
- **Assets:** `tools/silhouette_assets.py` gera texturas, título da cutscene, blockstate e modelos do selo, loot table e lang. Bestiário, `Additions`, `MagicPower` e `bestiary_texts.py` foram atualizados.
- **Testes:**
  - `testVoidCastleRoomsHaveOwnWalls`, `testVoidArenaAndItsSeal`, `testSilhouetteNeitherFlinchesNorDies` e `testSilhouetteDrainScrambleTornado`;
  - os testes do castelo foram ajustados para `C` = 7 e para subir degraus;
  - quando `testVoidCastleIsWalkable` falha, `castleDump` desenha as camadas com `*` onde a caminhada chegou e mostra a ligação quebrada.
- **Não testado no cliente:** cutscene da tranca, poses do Silhouette, HUD de dreno e embaralhar, nuvens novas.

Pedido de 2026-11-22 ("1.46.0") **concluído**: "Leia os arquivos obsidian parar adicionar mais coisas".
- **Cofre do Obsidian:** fica em `F:\Coisas Do Obsidian\Cofre1`. As notas do mod estão em `Mods/Otherside/Adicionar.canvas` e `Mods/Otherside/Otherside ideias.canvas`.
  - Os nós vermelhos já foram feitos.
  - O nó "Adicione" (verde) pedia duas coisas, feitas nesta versão:
    - a parede do castelo em duas camadas;
    - uma skill de construção.
  - Em "ideias" seguem pendentes: forças de clima (chuva forte, média e fraca), um livro voador com dentes e língua, magia de construção, unificar a textura do portal e um mob de pedra camuflado.
- **Skill `construcao-minecraft`** (fora do repositório, em `~/.claude/skills/construcao-minecraft`):
  - tirada dos vídeos de Magicov (jZ8nizbRW3U) e KD Plays (eBIKfcQa21c);
  - ensina planta em retângulos e círculos, telhado antes da parede (alturas diferentes e ímpares), parede com moldura e profundidade, detalhes (regra 3×3, alçapões), degradês de textura e de cor, e textura aleatória (no máximo 1 a cada 3×3);
  - `references/receitas.md` traz paletas e código Java.
- **`CastlePlan`:**
  - `shell()` faz a casca: um bloco fora de toda parede de fora, em todo andar, e uma borda em volta dos telhados. É usado em `warrenAt` quando a posição não está `built()`.
  - A casca é pedra-negra com degradê: suja e rachada embaixo, tijolos no alto, faixa polida no `ly` 0.
  - Na frente de abertura (o bloco atrás não oclui, como vidro, barras ou ar de porta), a casca vira ar: a janela fica recuada.
  - A peça do castelo vai de -1 a `N*C+1`.
  - `Palette` perdeu `roof`. Há 10 paletas internas (novas: carvalho, tijolo, reboco de calcita e mangue), e `INNER` dá as opções de cada `Kind`.
  - Telhados (`roofAt`), parapeitos e ameias são de pedra preta.
- **Teste:** `testVoidCastleWallsHaveTwoLayers` (sementes 1 e -7) verifica que pelo menos 97% das paredes de fora têm pedra preta por fora ou ar na frente das aberturas, que mais da metade das paredes de dentro não é preta, que mais de 1000 blocos são de madeira e que mais de 300 janelas são recuadas.

Pedido de 2026-11-22 ("1.45.0") **concluído**: "Deixe bem maior o castelo. E em vez de fazer ele sendo uma construção pronta, faz ele sendo varios quadradinhos com salas, corredores apertados, corredores grandes, salas de jantar, quartos, etc. Faz sendo tipo uma favela, um monte de quadrado de salas juntas. Mude a Ilha também, deixe ela feita por pedra com detalhes, com rachaduras e espinhos."

**`worldgen/castle/CastlePlan` foi reescrito:**
- **Grade:** células de `C` = 6 blocos (linha de parede a cada 6, 5 de sala), andares de `H` = 6 (piso a cada 6, 5 de ar). Tem `N` = 36 células por lado, de `X0` = `Z0` = -111 até `ZGATE` = 105, e até `KMAX` = 16 andares.
- **Alturas:** `heights()` dá a altura de cada coluna. O contorno é um blob em volta de (`IC`, `JC`), mais alto no meio (9 a 11 andares), com ruído e 12 a 19 torres de +3 a +7. O salão e a avenida são forçados.
- **Salas:**
  - `packRooms()` monta dois cômodos fixos: o salão (`HALL`, 5×4 células, 2 andares, `rooms[0]`) e a avenida (`AVENUE`, 1×17, 2 andares, `rooms[1]`).
  - Depois enche cada andar com retângulos aleatórios: 1×1, 2×1, 1×(3..6), 2×2, 3×2, 3×3 ou 2×(4..6).
  - `kindFor` escolhe o tipo pela forma.
  - `grid[k][j][i]` guarda o id da sala.
- **Portas:**
  - `doors()` usa union-find e uma árvore geradora por andar, mais 14% de portas extras.
  - Só há porta entre salas que começam naquele andar (`k0`).
  - A porta avenida–salão é forçada.
  - Portas de 1 de largura se um lado é pequeno, senão de 3.
  - A casa na frente de cada porta fica em `reserved`.
- **Escadas de mão:**
  - `ladders()` faz Kruskal global sobre os pares sala de baixo / sala de cima.
  - Há 4 posições por célula (`LADDER_SPOTS`): um poste de apoio e a escada, que atravessa o piso de cima (o buraco).
  - Uma passagem apertada embaixo só recebe escada em último caso e vira `CORRIDOR`.
  - Em sala comprida de 1 célula a escada fica encostada na parede lateral; na avenida, só assim.
  - O portão e as portas laterais reservam o lugar antes das escadas (senão um poste caía na frente do portão).
- **Blocos:** `warrenAt` calcula tudo na hora, sem lista de peças por sala.
  - O `decor` (mapa pos → bloco) vem primeiro.
  - Depois vêm célula, linha de parede e canto.
  - **Pisos:** o piso de cada sala depende do tipo. Onde não há sala em cima, vira telhado (`Palette.roof`).
  - **Paredes:**
    - usam a `Palette` da sala de menor id;
    - as janelas variam por tipo, com vitral alto nas salas altas;
    - há faixas (`band`) em cada piso;
    - os cantos ganham poste (`post`);
    - os cantos internos de salão, galeria, capela e biblioteca viram pilares.
  - **Terraços:** na borda dos terraços sai parapeito (ly1) e ameias (ly2).
  - **Passagens apertadas (`NARROW`):**
    - pedra com caminho de 1 bloco que ondula (`narrowPath`) e ramais até cada porta ou escada;
    - teto em ly4.
- **Móveis:** `furnish` segue o tipo de sala.
  - A borda junto à parede recebe móveis.
  - A 2ª faixa fica sempre livre.
  - O miolo (`core`) leva mesas, bancos e estantes.
  - `flows()` confere com BFS se portas e escadas continuam ligadas. Se não, tira os móveis do miolo.
  - Lanterna pendurada no centro de cada célula, lustres nas salas altas.
  - Baús em `rm.chests`.
- **Telhados (`roofs`):** torre pontuda (`spire`, de ardósia ou cobre, com para-raios) nos picos locais e chaminés de tijolo com fogueira. O beiral não invade vizinho mais alto.
- **Ilha (`island`):**
  - **Forma:** raio por volta de 176, só pedra. `surface` é plano perto do castelo e no caminho, e acidentado no resto.
  - **Rachaduras:** `crack` usa as bordas de Voronoi (células de 20), mais fundas e largas perto da borda. O fundo é de pedra-negra, basalto e obsidiana chorona.
  - **Superfície:** espeleotemas, lajes e muretas soltas.
  - **Espinhos:** `spike` faz cones de pedra escura, inclinados para fora na borda, com espeleotema na ponta. São 70 a 100 em cima e 80 a 110 embaixo.
  - **Ilhotas:** com cone pontudo embaixo.
- **Desempenho:** `index` guarda as peças por chunk, e `fill`, `blockAt` e `column` só olham as do chunk.
- **Testes:**
  - `testVoidCastleIsWalkable` (3 sementes):
    - pelo menos 400 salas, 9 andares ou mais e todos os 12 tipos;
    - caminho da chegada ao portão e ao trono;
    - BFS de blocos a partir do portão (andar, cair, subir e descer escadas) alcança todas as salas;
    - passagens apertadas estreitas e baixas;
    - baús sobre piso;
    - mesma semente gera o mesmo castelo.
  - `testVoidCastleNothingFloats`: lanternas penduradas, escadas encostadas e camas inteiras.
  - `testVoidCastleIslandIsCrackedStone`: sem grama, com rachaduras e espinhos.
- **Demo:** `-PcutsceneDemo=castle` tira 21 prints: chegada, portão, aéreas, telhados, longe, de baixo, borda, rachaduras, avenida, salão e uma sala de cada tipo. Apague `run/saves/New World/dimensions/otherside/void_castle` antes, senão aparecem os chunks antigos. Numa semente de teste saíram 1105 salas, 14 andares, 125 escadas e 196 espinhos.
- **Dimensão:** `bed_works` agora é true. Chave do Vazio com texto novo e histórico 1.45.0.

Pedido de 2026-11-22 ("1.44.0") **concluído**: "Os braços estão entrando no chão quando abaixam arrume isso. Diminua as vezes que ela debocha do player, ela não para de falar a batalha toda. Leia os arquivos do obsidian para adicionar ao Mod". O cofre do Obsidian é `F:\Coisas Do Obsidian\Cofre1`. O canvas `Mods/Otherside/Adicionar.canvas` pede quatro coisas:
1. Acelerador Neural: mundo lento a 20 blocos, jogador mais rápido, ícone de recarga, marca de coluna nas costas.
2. Mesa de Cirurgia como cadeira de ripperdoc.
3. Holograma da Saf sem esticar.
4. Dimensão nova: ilha no vazio com um castelo gótico procedural enorme.

**Saf:**
- **Braços no chão:** `SafArmEntity.reachBelow(xRot)` dá quanto a mão desce abaixo da base do punho. Os alvos dos braços ficam acima de `floorY + reachBelow`. Caído, o braço fica deitado ao longo do chão (`forward.scale(2.2)`).
- **Menos falas:** `TAUNT_EVERY` passou de 320 para 900. As falas que são só provocação passam por `chatter(node)`: taunts, nomes de ataque, crítico e imune. `chatter` só fala se ela está quieta e já se passaram `CHATTER_GAP` (600 ticks) desde a última. As falas da história continuam com `say`: início, metade, sobrecarga e morte.
- **Holograma:** em `HologramRenderer`, a meia-largura passou de `h * 0.5` para `h * 0.25`, porque o sprite é 1:2.

**Acelerador Neural (`cyber/Cyber`, `cyber/CyberData`, `client/cyber/CyberClient`):**
- Ligado, ele desacelera o tempo num raio de 20 blocos: quem não é poupado vive 1 tick a cada `TIME_STEP` (4), e as flechas ficam paradas no ar. `spared(entity)` = jogador ciborgue com o acelerador.
- Velocidade extra: `ACCEL_SPEED`.
- Ícone de recarga no HUD: verde quando ligado, cinza com os segundos que faltam, ciano com a tecla quando está pronto (pisca e pula ao voltar).
- **Marca nas costas:**
  - na Mesa, `Action.SPINE_MARK` liga e desliga o bit `Sync.SPINE`;
  - `client/cyber/SpineMarkLayer` desenha `textures/entity/cyber_spine.png` e as luzes `cyber_spine_seams.png`, que pulsam com o acelerador ligado;
  - some sob um peitoral.

**Mesa de Cirurgia:**
- `models/block/surgery_table.json` foi refeito como cadeira reclinada de ripperdoc (`tools/surgery_chair_assets.py`), com as texturas `surgery_chair_{frame,grille,pad,screen}`.
- `SurgeryTableRenderer` e `SurgeryTableBlock` foram ajustados para a cadeira. O botão da marca fica em `SurgeryScreen`.

**Castelo no Vazio (dimensão `otherside:void_castle`):**
- `worldgen/castle/CastlePlan`:
  - o castelo é uma lista de `Piece` (caixa + função bloco-por-posição), em fases `mass` → `carve` → `mass2` → `carve2` → `detail`; vale a última peça não nula;
  - `CastlePlan.of(seed)` guarda o último plano em cache;
  - escolhas por semente: `bays`, `zN`/`zS`/`zc`, `xT`, altura das torres e agulhas, agulha do cruzamento, lado do claustro;
  - partes: ilha (raio ~108 com ruído) e ilhotas, nave com naves laterais, fachada, torres da frente, transepto, cruzamento com cúpula de cobre, abside com trono, arcobotantes, claustro com 4 torres redondas, biblioteca de 2 andares com torre, praça e círculo de chegada (`ARRIVAL` 0,64,76).
- `worldgen/castle/VoidCastleGenerator`:
  - `fillFromNoise` chama `plan.fill(chunk)`: blocos, heightmaps, pós-processamento de muros, cercas e líquidos, e NBT DUMMY de block entity;
  - `applyBiomeDecoration` põe os baús com loot table;
  - `getBaseHeight` e `getBaseColumn` usam `plan.column`;
  - a semente vem de `randomState.getOrCreateRandomFactory(otherside:void_castle)`.
- `world/VoidCastle`: registra o gerador. `travel(player)` entra (guarda a volta em `otherside_void_return`) e sai.
- `item/VoidKeyItem` (`OtherSide.VOID_KEY`): receita alma sólida + olho de ender + ferro.
- `tools/void_castle_assets.py` gera o sprite, o modelo, a receita, `dimension`, `dimension_type`, o bioma e o lang.

**Testes:**
- `testVoidCastleIsWalkable`, com 5 sementes. Anda da chegada até a abside, até as duas torres, até o claustro e pela biblioteca até a torre dela. Confere que os baús ficam livres sobre piso, que a mesma semente gera o mesmo castelo e que sementes diferentes geram castelos diferentes.
- `testVoidCastleNothingFloats`: toda lanterna pendurada se apoia em algo e toda escada tem parede atrás.
- `testSafArmsLieOnTheFloor`: a mão nunca fica abaixo do piso.
- Testes do acelerador, da marca e do holograma.
- Os testes acharam três problemas, já corrigidos:
  - uma fogueira de alma no caminho, agora nas diagonais do círculo;
  - as lanternas da abside paravam 1 bloco antes do teto, e a corrente agora vai até F+28;
  - o teste da Saf não baixava o escudo antes do golpe.

**Demo:** `./gradlew runClient -PcutsceneDemo=castle` (`client/cutscene/VoidCastleDemo`) tira 15 prints `run/screenshots/castle_*.png`: chegada, aéreas, de baixo da ilha, nave, cúpula, abside, transepto, biblioteca, claustro e torre.

Pedido de 2026-11-22 ("1.43.0") **concluído**: "adicione esse braços a boss fight da Saf. Aumente os detalhes da arena. Adicione ataques/habilidades usando os braços. Adicione cabos saindo do monitor da Saf na boss fight. Retire aquele tipo de dano (estilo undertale), e deixe o padrão do minecraft." O braço foi modelado na mesma sessão no Blockbench, pelo MCP do Blockbench: fios até o teto, textura de metal 128×128 com dobras escuras e oclusão de sombra calculada por raycast. O usuário pediu que toda animação use a skill `principios-animacao` (12 princípios); ela foi usada nos braços.

**Modelo:** `blockbench/saf_arm.bbmodel`, salvo pelo Blockbench aberto. `python tools/bbmodel_to_java.py blockbench/saf_arm.bbmodel SafArm saf_arm` gera `client/model/SafArmGeometry` e `textures/entity/saf_arm.png`. O conversor passou a aceitar modelos sem animações; o `SafArmAnimations` vazio foi apagado.

**Braços (`entity/SafArmEntity`, `OtherSide.SAF_ARM`):**
- Entidade MISC, `noSave`, `updateInterval(1)`, 1,8×1,8. A posição é a base do punho. A rotação aponta do ombro (onde entram os cabos) para o punho; `LENGTH` 4,7.
- O núcleo cria os dois braços em `tickArms` (`arms[0]` à direita, `side` 1; `arms[1]` à esquerda, `side` -1) e os recria se sumirem. Um braço sem núcleo some em 40 ticks.
- Movimento:
  - `steer`: mola amortecida, com ease-in/out e uma passada do ponto. O ângulo segue mais mole que o punho (overlap).
  - `dive`: acelera até o alvo sem desacelerar (impacto) e marca `arrived`.
  - `impact(recoil)`: para com um tranco.
- `POSE` sincronizado: IDLE, FIST, OPEN, GRIP, STUCK, LIMP. No cliente, `curl` (dedos) e `drag` (cabos) atrasam em relação ao braço; `anchor` (ponto do teto) segue o ombro com atraso.
- `EVENT_IMPACT` (60) chama `SafArmEntity.onImpact`, que faz `SafFightClient.onArmImpact` tremer a tela.
- `hurt` → `SafCoreEntity.armHit`:
  - quem está preso, depois de `GRAB_FREE_HITS` 3 golpes, se solta;
  - punho STUCK (ou a Saf tonta) passa `ARM_SHARE` 0,6 do dano (1,0 tonta);
  - fora isso o golpe ricocheteia.
- Repouso por estado (`rest`):
  - luta: ao lado da tela, balançando com fases e velocidades diferentes, sem twinning; fecha o punho da metade da vida em diante;
  - tonta, morrendo ou desligada: mole no chão;
  - esperando: pendurado.

**Ataques (`SafCoreEntity`):**
- A rotação agora é `attackStep % 6`: rajada, feixe, braço, rajada, anel, braço. Os ataques de braço se revezam por `armStep % 3` (soco, palmas, agarrão). O dado `ATTACK` ganhou os tipos 3/4/5.
- **Soco (`startSmash`/`tickSmash`):**
  - segue o jogador a 6,5 blocos de altura até `SMASH_AIM` 20;
  - sobe a 9 blocos e recua (antecipação) até `SMASH_RISE` 30;
  - mergulha com aceleração 0,3;
  - `smashImpact`: `SMASH_DAMAGE` 10 a até 1,6 bloco; onda de 5 a até 4 blocos, que pula quem está a mais de 0,55 do chão;
  - fica STUCK por `SMASH_STUCK` 50 ticks, dando trancos;
  - da metade em diante, 2 punhos com `SMASH_GAP` 22 entre eles.
- **Palmas:**
  - as mãos ficam a 6,5 blocos de cada lado do alvo, com uma linha vermelha no chão;
  - abrem mais 1,8 (antecipação) até `CLAP_RUSH` 32;
  - mergulham; `clap` dá `CLAP_DAMAGE` 9 a quem está a 1,4 da linha;
  - depois quicam para trás.
- **Agarrão:**
  - recua com a mão aberta até `GRAB_RUSH` 20 e avança com aceleração 0,55;
  - pegando, dá `GRAB_DAMAGE` 5, ergue 5 blocos e sacode por `GRAB_HOLD` 40;
  - `release(thrown)` arremessa para o meio da plataforma;
  - o jogador fica preso no punho a cada tick (`teleportTo`).
- Sobrecarga, morte, reset e troca de ataque chamam `endArmAttack`, que solta o jogador e devolve os braços ao repouso. `setDemoAim` serve para a demo mirar num ponto.

**Dano padrão:**
- Saíram `barStrike`, `strikeMultiplier`, `strikeBase`, `STRIKE_*`, o pacote `SafFight.Strike` e a barra inteira do `SafFightClient` (cursor, alvo, dano, corte), além das chaves de lang `saf.otherside.bar_hint`, `miss` e `crit`.
- Tonta, ela leva o dano do golpe como qualquer criatura. Um golpe ≥ `BIG_HIT` 12 dá faíscas a mais e a fala `boss_crit`.

**Cabos:** `client/renderer/SafCables` desenha um tubo quadrado numa curva Bézier cúbica (saindo do soquete, pendurado do teto, puxado por balanço e arrasto), mais a presilha do teto. Textura `saf_cable.png` (borracha com faixa ciano e anel de aço), feita por `tools/saf_arm_assets.py`.
- `SafArmRenderer`: escala 1,5 como o monitor, o esquerdo espelhado. Os 4 soquetes do modelo (`SafArmModel.SOCKETS`) vão ao teto (`home.y + ROOF` 13) acima do ombro.
- `SafArmModel` esconde as correntes `fio_*_0` do modelo e dobra os dedos em `zRot`, um dedo depois do outro.
- `SafRenderer.renderMonitorCables`: 6 cabos saem de trás da tela (`CABLE_SOCKETS`, z 8,2) para um anel no teto em volta da casa dela. Balançam e tremem com ela tonta.

**Arena (`AssetGenerator.safArenaDetails`):**
- 8 trilhas de cobre oxidado no chão (22,5° + k·45°, sem cortar o anel dourado), lanternas do mar nas pontas, trilha até cada servidor e base de ardósia polida 3×3 sob cada servidor.
- Lajes de ardósia no teto: anel de raio 5 e 8 vigas, sem cobrir as lâmpadas.
- 12 correntes com lanterna de alma a r 24.
- Na face da parede: conduítes de cobre a h 9 e 12; telas (vidro preto e ciano com lanterna do mar atrás) em `SAF_SCREENS`; cachoeiras de lava a h 7 em `SAF_LAVA_FALLS` (135° e 225°) com magma em cima.
- `./gradlew generateAssets` reescreveu só o `saf_castle_basement`.

**Demo `saf`:** prints novas `saf_boss_smash_windup`, `saf_boss_smash`, `saf_boss_clap_open`, `saf_boss_clap`, `saf_boss_grab_windup`, `saf_boss_grab` e `saf_boss_hit` (golpe comum). Saíram `saf_boss_bar` e `saf_boss_bar_hit`.

**Testes:**
- `testSafCoreFight` sem a barra (golpe comum tira o dano exato).
- `testSafCoreAttacksTakeTurns` agora tem 900 ticks e exige o soco.
- Novos: `testSafArmsSmash`, `testSafArmsClap` e `testSafArmsGrab`, cada um em lote próprio.
- **Verificado:** build OK e 202/202 GameTests passando na última rodada. O `testCombatGuardFromTheFront` é **instável**: falhou 3 de 5 vezes com esta versão e 1 de 3 no código da 1.42.0, sem mudança no combate (o jogador falso leva 2 de dano por trás, como se estivesse em guarda). Primeiro os testes da Saf atrapalhavam os vizinhos (os braços pegavam jogadores de outros testes): agora o `testSafCoreAttacksTakeTurns` roda num lote próprio. Nos testes, `isCreative()` do jogador falso é sempre verdadeiro; por isso os golpes dos braços poupam quem tem `abilities.instabuild`, não `isCreative()`. A demo `saf` foi conferida nas prints: arena nova, cabos do monitor, braços pendurados e caídos.
- **Não verificado no jogo de verdade:** o tempo e a sensação dos golpes, os dedos fechando e o balanço dos cabos em movimento (as prints são paradas e o painel da fala cobre parte da cena).

Pedido de 2026-11-22 ("##1.42.0", com print do projetor riscado) **concluído**: "Tite esse negocios em volta do bloco dela e aumente o tamanho do holograma para 2 blocos e meio. E leia os arquivos do Obsidian do que tem que adicionar no mod". O cofre do Obsidian está em `F:\Coisas Do Obsidian\Cofre1`. Em `Mods/Otherside/Adicionar.canvas` havia três cartões: a raça Cyber-human (implantes, mesa de cirurgia com braços robóticos, Sandevistan, animação de zoom no corpo com ossos e nervos), o sistema de Reencarnação, e tirar do bestiário os itens que não se conseguem no sobrevivência. Os três foram feitos. `Otherside ideias.canvas` ainda tem o "Mob/Boss Simples" (um livro voador com dentes e língua): **não feito**. O Mímico de Pedra já existia.
- **Projetor:** `HologramBlock` agora é só a base (`BASE` 0–5 px). A metade de cima (`HALF=upper`) ficou para os mundos antigos: modelo vazio, sem forma, some no `updateShape` e no `serverTick` (`dropOldTop`). `HologramBlockEntity.linked` procura só a partir da base. O item virou `BlockItem` (o `DoubleHighBlockItem` apagava o bloco de cima). `HologramRenderer.HEIGHT` = 2,5, caixa de render 3 blocos. Modelos e ícone em `tools/holo_projector_base.py` (a `projector()` do `race_holo_assets.py` não roda mais).
- **Bestiário:** `Bestiary.survivalItem` deixa de fora os `SpawnEggItem`, a tag `otherside:creative_only` e o marcador de seção. É usado pela lista de itens do `MagicScreen` (e pela contagem do cabeçalho) e por quais itens carregados contam como achados.
- **Ciber-humano (pacote novo `cyber/`):**
  - `Race.CYBER`. `Implant` traz 5 implantes, um por `Part` (EYES, NERVES, ARMS, TORSO, LEGS). Itens: `ImplantItem`, `OtherSide.CYBER_OPTICS` e os demais.
  - `CyberData`, anexo `otherside:cyber` com `copyOnDeath`: máscara de implantes, `active` (não salvo) e `cooldown`.
  - `Cyber.install(player, slot)`:
    - recusa vampiro;
    - gasta 1 item;
    - vira CYBER com `Races.setRace`.
  - `Cyber.remove`: devolve o item; sem implantes, volta a HUMAN.
  - `Action` (INSTALL/REMOVE com a posição da mesa, checada por `atTable` a 6 blocos; ACCELERATE).
  - `Sync` vai ao próprio jogador e a quem está a até 128 blocos com o canal (mock players não têm o canal).
  - Efeitos por modificadores a cada 10 ticks (`apply`):
    - braços: +3 de dano, +30% de `BLOCK_BREAK_SPEED`;
    - placas: +5 de armadura, +2 de resistência;
    - tendões: +0,1 de pulo, +5 em `SAFE_FALL_DISTANCE`;
    - acelerador ativo: +60% de velocidade (total), +100% de velocidade de ataque;
    - ótica: visão noturna.
  - Acelerador (tecla B da raça, `RaceClient` → `CyberClient.accelerate`): 120 ticks, espera de 600. `slowAround` age num raio de 20 blocos:
    - criaturas: lentidão 6, fadiga, fraqueza e velocidade ×0,4;
    - projéteis de outros: velocidade original guardada no `persistentData`, ×0,15 e sem gravidade; voltam ao normal no `LevelTickEvent` (`SLOWED`).
  - `Races.drink` recusa um CYBER, e a taça não é gasta.
  - `SurgeryTableBlock`:
    - virada para a direção de quem coloca;
    - pernas 2x4 nas bordas (por causa do teste da planta);
    - BE só para a animação.
  - Cliente:
    - `SurgeryTableRenderer`: 2 braços com base, braço, antebraço e ferramenta (agulha ou garra de 3 dedos), em duas passadas, uma para o metal e outra para as pontas que brilham. `busy` sobe enquanto o `SurgeryScreen` está aberto para aquela mesa.
    - `SurgeryScreen`:
      - zoom de 950 ms com `InventoryScreen.renderEntityInInventory`, o jogador virado para a frente;
      - scan de 800 ms: abaixo da linha o modelo, acima o raio-X, com tesoura;
      - raio-X desenhado nas coordenadas do modelo (px do modelo, pés em 24): contorno, crânio, coluna, costelas, bacia, braços e pernas, nervos (`nerves()`) com pulsos, coração batendo e os implantes instalados desenhados por cima;
      - etiquetas com linhas até o corpo;
      - painel à direita: instalar o primeiro implante da parte no inventário, ou remover;
      - "operação" de 1,5 s com faíscas.
    - `CyberClient`:
      - estados de todos e contagem regressiva local;
      - pós-imagens: a cada 2 ticks durante o acelerador, uma pose guardada, desenhada no `RenderLevelStageEvent.AFTER_ENTITIES` com o `PlayerModel` do próprio renderer, `entityTranslucentEmissive` da skin e cor do rastro (verde → amarelo → magenta → ciano), por 14 ticks;
      - HUD: tinta verde, bordas cromáticas, linhas, flash, barra do tempo e recarga;
      - painel da ótica: pick próprio a 32 blocos;
      - FOV maior no começo.
  - Aba Raça (`RacePage.cyber`) mostra os 5 implantes. Tecla `key.otherside.bat_form` renomeada para "Poder da raça".
- **Reencarnação (pacote novo `reincarnation/`):**
  - `Memory`, com o custo de cada memória:
    - RACE: 8;
    - SPELLS: 6;
    - MAGIC: 5;
    - COMBAT_POINTS: 4;
    - COMBAT_SKILLS: 5;
    - ITEM: 4.
  - `ReincarnationData`, anexo `otherside:reincarnation` com `copyOnDeath`, por mundo: pontos, monstros (`kills`), `awakened` e os chefes já contados.
  - `SoulArchive`: arquivo fora dos mundos, em `<pasta do jogo>/otherside/reincarnation/<uuid>.dat` (NBT comprimido). Guarda as memórias (NBT de cada uma), até 3 itens e `sealedIn` (o id do mundo).
  - `Reincarnation.worldId`: SavedData `otherside_world_id` com um UUID aleatório no Overworld.
  - Pontos: chefe de `Bestiary.BOSSES` dá 3 na 1ª vez por mundo; cada 50 `Enemy` dá 1.
  - `seal`/`sealItem`: tiram uma "foto" de cada memória.
    - RACE: NBT de `RaceData` + `CyberData`.
    - SPELLS: `Levels` do `MagicData`.
    - MAGIC: `MaxMana`, `Xp`, `Practice` e `Growth`.
    - COMBAT_POINTS: `points`.
    - COMBAT_SKILLS: `learned`, `dodge` e `passive*`, ignorando o Rolamento, que todo mundo tem.
    - O selamento é recusado se o arquivo tem memórias de outro mundo ainda não despertadas.
  - `awaken` só funciona em outro mundo e uma vez por mundo. Faz merge no NBT atual: os pontos de combate são somados e o resto substituído. Devolve os itens e apaga o arquivo.
  - Cliente: `ReincarnationClient` e `ReincarnationPage`, a aba 6 do `MagicScreen` (`TAB_SOUL`, ícone da Alma).
  - Comando `/ots reincarnation points set|add`.
- **Assets/textos:**
  - `tools/cyber_assets.py`: texturas da mesa, do braço, do brilho e dos 5 implantes; modelos; receitas; loot; tag de picareta; 84 textos.
  - Tags `otherside:creative_only` e `otherside:reincarnation_items`.
  - Bestiário: a mesa e os 5 implantes (1.42.0 = 2026-11-22) e a história nova do projetor.
- **GameTests:** novos `testProjectorIsOnlyTheBase`, `testBestiaryOnlySurvivalItems`, `testCyberImplants`, `testNeuralAccelerator`, `testReincarnation` e `testReincarnationPoints`. `testHologramNeedsServerAndSaf` agora confere que a metade de cima antiga some.
- **Verificado:** build OK, 199/199 GameTests e testes unitários.
- **Não verificado no cliente do jogo:**
  - a Saf de 2,5 blocos no projetor sem colunas;
  - a mesa e os braços animados;
  - a tela de cirurgia (zoom, scan, raio-X, etiquetas, instalar e remover);
  - as pós-imagens e o HUD do acelerador;
  - o painel da ótica;
  - a aba Reencarnação;
  - selar num mundo e despertar em outro de verdade.

Pedido de 2026-11-05 ("##1.41.1", com print do projetor no jogo) **concluído**: "Saf ta rebaixada, arrume isso, e tire esses negocios em volta do bloco". No print ela aparecia fraca, azulada e agachada (pose `crouch`), dentro de um "tubo" formado pelo cone, anéis e linhas de varredura.
- `client/computer/HologramRenderer`: tirados o cone (`cone`), os anéis (`ring`), as linhas de varredura e a aura (2ª imagem a 1,045×); tom da Saf de (150,235,255) para (215,245,255), alfa 0,82 → 0,95, cintilação menor; altura 1,55 → 1,5 (até a tampa).
- `computer/SafHoloDialogue.IDLE_POSES` sem `crouch` (a pose continua em `ALL_POSES`, sem uso).
- **Verificado:** build OK, 193/193 GameTests. **Não verificado no cliente do jogo:** como ela fica agora no projetor.

Pedido de 2026-11-05 ("##1.41.0") **concluído**: "Quando um Mob/boss te acerta no modo combate você precisa curar a parte especifica que recebeu dano (ex.: mãos, cabeça, pernas, pé) com bandagem, com efeitos visuais de sangue [...] mob/boss com modo de combate fazem estratégias e lutam desviando de alguns ataques. Tire a sincronia da Dimensão Espiritual dos blocos do overworld [...] Mude o holograma para algo 2D com as imagens que eu mandei da Saf, mude a voz dela também para o que estava antes. Adicione animação de quebrar e colocar bloco com o modo de combate. Adicione um slot de sub-armadura [...] cota de malha, e armadura de couro, adicione algumas outras sub-armaduras também. adicione o sistema de armaduras igual do mod cosmetic Armor Reworked". As "imagens" são a folha de 14 poses da Saf mandada na 1.40.2 (tirada do transcript da conversa; cópia em `F:\Mod\assets\saf_holo_poses.webp`).
- **Ferimentos (pacote novo `injury/`):**
  - `BodyPart` (HEAD, TORSO, ARMS, LEGS, FEET; `at(altura, sorteio)`: ≥0,8 cabeça; ≥0,5 braços 40% / tronco; ≥0,15 pernas; senão pés). `InjuryData` (anexo `otherside:injuries`, **sem** `copyOnDeath`: morrer cura): nível 0–3 por parte e tempo de faixa (2400 ticks).
  - `Injuries`: no `LivingDamageEvent.Post`, jogador no modo combate, fonte `LivingEntity` que não é jogador; chance 0,5 + 0,08 × dano; altura = olho do atacante − 0,25 (ou o projétil) ± 0,15; dano ≥ 6 fere 2 níveis. Efeitos por modificadores (a cada 10 ticks): tronco −2 de vida máx./nível; braços −12% dano, −8% vel. de ataque, −15% `BLOCK_BREAK_SPEED`/nível; pernas −8% vel./nível; pés −5% vel. e −0,06 pulo/nível. Cabeça ≥2: náusea a cada 240 − 40×nível ticks; 3: também escuridão. Nível 3 em qualquer parte: 1 de dano a cada 100 ticks (tipo novo `otherside:bleeding`, na tag `bypasses_armor`; não passa de 2 de vida; não no criativo).
  - Pacotes `Sync` (entidade, níveis 2 bits/parte, máscara de faixas; a todos por perto e no `StartTracking`) e `Bandage` (parte). `BandageItem`: botão direito abre `client/injury/BandageScreen` (corpo grande, tooltip do efeito, clique numa parte ferida → servidor gasta 1 bandagem, cooldown 20 ticks). Receita: lã branca + 2 linhas → 3.
  - Cliente: `InjuryLayer` (o próprio `PlayerModel` de novo com texturas no layout da skin: `entity/injury/blood_<parte>_<1-3>.png` translúcidas e `bandage_<parte>.png`), gotas de sangue (`InjuryClient.onClientTick`, nível ≥ 2, respeitam `ParticleSettings`), HUD `otherside:injuries` (bonequinho no canto inferior esquerdo, no modo combate ou ferido).
- **Táticas dos monstros (`combat/FighterGoal` reescrito + `combat/Tactics` novo):**
  - `FighterGoal`: táticas APPROACH/CIRCLE/RETREAT. O "bando" (armados com o mesmo alvo a 12 blocos, por id) se espalha em volta do alvo (`spot`); no máximo `MAX_ATTACKERS` = 2 golpeiam juntos. Depois do combo, CIRCLE (`MoveControl.strafe`). `opening`: alvo se recuperando do próprio golpe (passou do último hit) ou de costas (> 100° do monstro) → ataca na hora. Alvo em guarda e de frente → rodeia ou (35%) usa o último golpe do combo. Abaixo de 1/3 da vida → RETREAT (até 80 ticks).
  - `Tactics`: `Combat.startMove` de um jogador chama `threat` → monstros com o jogador como alvo, no alcance e no arco do golpe, tentam `tryDodge` (armado 30%, chefe 18%, +15% abaixo de 40% da vida; espera 50 ticks; não com o golpe próprio já comprometido; nunca com `isNoAi`). Fora do modo combate, `AttackEntityEvent` também (cancela o golpe). `dodge`: impulso para o lado (estocadas, ou ao acaso) ou para trás, `DODGE_TAG` 7 ticks em que `LivingIncomingDamageEvent` é cancelado, `Move.STEP` transmitido para animar; `countered` → contra-ataque. `Combat.tickMove` não dá mais o avanço do `lunge` num dodge de monstro.
- **Modo combate e blocos:** `CombatClient.onClick` deixa o clique passar quando a mira está num bloco (e não está no meio de um golpe) → minera. `CombatAnimator.poseWork` (com `model.attackTime`, só na guarda e sem golpe): minerar = braço sobe acima do ombro (0–0,35) e desce (0,35–0,65) com o corpo; colocar (bloco na mão e não `gameMode.isDestroying()`) = braço para a frente com passinho. Primeira pessoa usa `getAttackAnim`.
- **Guarda-roupa (pacote novo `armor/`):**
  - `Wardrobe` (anexo `otherside:wardrobe`, `copyOnDeath`, cai no `LivingDropsEvent` sem keepInventory): slots 0–3 sub-armadura, 4–7 cosmético, modos por parte COSMETIC/REAL/HIDDEN. `Wardrobes`: `fitsSub` = tag `otherside:sub_armor` (couro, malha, as 12 novas) e parte certa; `fitsCosmetic` = `ArmorItem` da parte (cabeça: qualquer `Equipable` de cabeça). Proteção: 60% (`SUB_SHARE`) do ARMOR/TOUGHNESS/KNOCKBACK_RESISTANCE (ADD_VALUE) de cada peça, modificador `otherside:sub_armor/<parte>/<atributo>`. Desgaste no `LivingDamageEvent.Post` (não `bypasses_armor`), max(1, dano/4). Pacotes `Sync`/`Click`/`CreativeSet`/`Mode`.
  - Cliente: `WardrobePanel` (à direita do inventário/criativo; some com o livro de receitas), `WardrobeClient` (o do jogador local é o próprio anexo), `SubArmorLayer` (um `HumanoidArmorLayer` com modelos 0,4/0,75, `drawingSub`), mixins `HumanoidArmorLayerMixin` e `CustomHeadLayerMixin` (`@WrapOperation` no `getItemBySlot`, MixinExtras).
  - `SubArmor`: materiais `padded` (1/3/2/1, lã), `bone_mail` (1/4/3/1, resistência 0,5, osso), `spirit_weave` (1/3/2/1, resistência 1, encantabilidade 22, Alma); 12 `ArmorItem`. Tags vanilla `head_armor`… para encantar.
- **Holograma 2D:** `tools/saf_holo_sprites.py` recorta a folha (fundo branco tirado por flood fill das bordas, linhas e colunas separadas, figuras encostadas cortadas na coluna mais fina, mesma escala) em `textures/entity/saf_holo/<pose>.png` (128x256, 14 poses). `HologramRenderer` reescrito: quadro virado para a câmera, em 24 faixas (a falha desliza faixas), tom ciano, aura, linhas de varredura, troca de pose com fade (`HologramBlockEntity.pose/lastPose/poseFade`). `SafHoloDialogue.POSES` (pose por fala), `IDLE_POSES` (troca a cada 7 s), "surprised" 2 s e "peace" quando alguém chega a 6 blocos. `HoloChatScreen.nodeAt`. `SafHoloModel` e `saf_holo.png` apagados.
- **Voz:** `GROUP_VOICES` vazio no `tools/saf_voice.py`; as 20 falas `holo` geradas de novo com `--voice 24522123b5804bf691a8450d9187f03e` (a 1ª rodada parou com `OSError 22` ao gravar o cache depois de 14 falas; a 2ª terminou as 6).
- **Dimensão Espiritual:** `LevelMixin` e `SignBlockEntityMixin` apagados; tirada a parte "Mirroring" do `SpiritDimension` (CHANGED/LOADED/MADE, `flush`, `mirrorChunk`, `Pending`). O SavedData antigo `otherside_spirit_mirror` fica nos mundos, sem uso. CLAUDE.md atualizado.
- **Assets/textos:** `tools/wounds_wardrobe_assets.py <pasta das texturas vanilla>` (sangue, faixas, ícones e camadas das sub-armaduras tingidas de couro/malha, modelos, receitas, tags); `tools/wounds_lang.py` (55 textos). Bestiário: Bandagem e as 12 sub-armaduras (1.41.0 = 2026-11-05), histórico novo no Projetor Holográfico e na Espada Longa.
- **GameTests:** `testOverworldChangesReachTheSpiritDimension` virou `testOverworldChangesStayInTheOverworld`; novos `testWoundsAndBandage`, `testWardrobeSubAndCosmeticArmor`, `testFightersDodge`, `testHologramPoses`.
- **Verificado:** build OK, 193/193 GameTests e testes unitários (no `testWardrobeSubAndCosmeticArmor` o jogador falso do GameTest não recebe tick, então os atributos da armadura vestida não mudam: o teste confere que o capacete escondido continua vestido). Prévia das texturas (poses da Saf, sangue, faixas, sub-armaduras).
- **Não verificado no cliente do jogo:** o holograma 2D desenhado, o sangue/faixas no corpo, a tela da bandagem e o bonequinho, o painel do guarda-roupa, a sub-armadura desenhada por baixo e a cosmética no lugar da armadura (mixins só rodam no cliente), as animações de minerar/colocar, os monstros cercando/rodeando/desviando numa luta de verdade.

Pedido de 2026-11-04 ("1.40.2") **concluído**: "Adicione um item novo, Sangue de Vampiro [...] vira um vampiro, com habilidades de raça [...] virar morcego por um curto período [...] Aba nova no menu f6 "Raça" [...] bloco de 2 de altura aonde aparece um holograma da Saf, mas so funcionar quando o computador esta conectado a um novo bloco de servidor e esta conectado no holograma [...] novos diálogos e voz [...] Id da voz da Saf: 779cbebcb4c04e74b73080a44bc98358 [...] Melhorar o Hud do modo combate, deixe na parte de baixo da tela. Melhorar o Hud da esquerda do inventario [...] quando dois golpes se batem em um tempo muito especifico ocorre uma faísca e nenhum [...] leva dano [...] Mob de pedra bem quadrado, ele se camufla como uma pedra [...] musica que toca na Dimensão Espiritual". Vieram junto uma imagem de referência da roupa nova da Saf e o mp3 `F:\Mod\assets\Som\endless dream - TaTa_Chan.mp3`.
- **Raças (pacote novo `race/`):**
  - `Race` (HUMAN, VAMPIRE), `RaceSkill` (raça, custo, inato): FANGS e NIGHT_SKIN de nascença; NIGHT_EYES 3, NIGHT_STRIDE 4, BAT_FORM 5, BLOOD_THIRST 8 de Sangue.
  - `RaceData` (anexo `otherside:race`, `copyOnDeath`): raça, Sangue, aprendidos, espera do morcego. Voltar a humano apaga dons e Sangue.
  - `Races`: pacotes `Sync`/`Action` (LEARN, BAT; só a quem tem o canal). `drink` faz o vampiro ou dá +5 de Sangue. `apply` a cada 10 ticks põe os modificadores (`addOrUpdateTransientModifier`): +3 dano, +4 armadura, +2 resistência, empurrão; Passos da Noite +20% à noite ou na Dimensão Espiritual. Sangue por morte (1 criatura / 3 jogador); Sede de Sangue cura 20% no `LivingDamageEvent.Post`.
  - `VampireBloodItem`: beber em 40 ticks, gasta a taça fora do criativo.
  - Forma de Morcego: `Morph.becomeFree` (novo: `Data.free`, salvo; sem colar, sem mana, sem a mensagem de fim) em `otherside:red_bat` por 200 ticks, depois 600 de espera. Tecla B (`client/race/RaceClient`).
  - F6: 5ª aba `TAB_RACE` em `MagicScreen` (`tabIcon(i)` no lugar de `TAB_ICONS`); página em `client/race/RacePage` (lua, morcegos, batimento, gotas; humano: taça e prévia; vampiro: cartas com Aprender e estouro).
  - `/ots reincarnation points set|add <n> [targets]` (pontos de reencarnação).
  - `/ots race set <human|vampire|cyber>`, `blood set|add`, `learn <dom>|all`, todos com `[targets]`.
- **Holograma da Saf:**
  - `computer/DataServerBlock` (LED verde) e `computer/HologramBlock` (2 de altura, HALF/FACING/ACTIVE, `DoubleHighBlockItem`; colisão e modelo com colunas 2x4: colunas 2x2 ficariam com o canto interno na diagonal e o shader do vento balançaria, ver `testNoBlockModelSwaysLikeAPlant`).
  - `HologramBlockEntity.linked`: BFS por `EnergyNetwork.neighbours`/linhas das duas metades até um Servidor de Dados, e do servidor (passando por outros servidores) até um Computador com `system() == SAF` (só o processador; não precisa estar ligado). Checa a cada 20 ticks e acende as duas metades.
  - Cliente: `HologramRenderer` (BER; cone e anéis com `CombatFx.GLOW`, modelo `SafHoloModel` 128x64 com `entityTranslucentEmissive`, vira para a câmera, aceno, falhas), `HoloChatScreen` (painel holográfico, texto digitado, opções por clique/número; fecha longe ou com o projetor apagado). Diálogo em `computer/SafHoloDialogue` (10 nós).
  - **Voz:** `tools/saf_voice.py` ganhou o grupo `holo` e `GROUP_VOICES` (`holo` → `779cbebcb4c04e74b73080a44bc98358`, a voz nova do pedido); os outros grupos continuam com `--voice 24522123b5804bf691a8450d9187f03e`. As 20 falas novas (pt/en) foram geradas com a chave `FISH_API_KEY` (variável de usuário do Windows, nunca impressa). `SafVoice.HOLO`. O `ModUnitTest.testSafVoiceLinesAndSounds` conta as falas `holo.otherside.saf.*`.
- **Combate:**
  - Choque: `Combat.strike` pergunta `moveOf(alvo)` (jogador no modo ou `FighterGoal`); se o golpe do outro está a ≤ `CLASH_WINDOW` (1,5 tick) de um acerto, o atacante está no alcance dele e ele olha para o atacante (arco ≥ 90°), `clash`: para os dois golpes, empurra 0,45, fúria aos dois, sons de bigorna/tridente, pacote `Clash` (agora `kind` BREAK/PARRY/CLASH + dois ids). No cliente, os dois corpos congelam e voltam a animação (`CombatAnimator.clash`), estrelas dourada e branca (`CombatFx.clash`), flash, faíscas e tremor.
  - HUD (`CombatClient`): duas asas de 96x18 ao lado da hotbar: stamina em células com o item na mão; fúria em chama com brilho e "Especial!". Em tela estreita sobem para cima da barra de vida.
- **Painel do inventário (`AccessoryPanel`):** "relicário" (borda teal com luz correndo, almas, joia, espaços com brilho por slot, corrente, itens flutuando) e embaixo raça/Sangue e Pontos de Combate com tooltip.
- **Mímico de Pedra (`entity/StoneMimicEntity`):** escondido (HIDDEN sincronizado) fica na grade, sólido (`canBeCollidedWith`), calado; acorda com jogador a 3,5 blocos ou ao levar dano; volta a se esconder depois de 160 ticks sem alvo. Spawn abaixo de y 50 em `BASE_STONE_OVERWORLD` (peso 12). Modelo 64x64 (base, tampa que abre, dentes, perninhas), textura feita da pedra e do pedregulho vanilla, olhos com `RenderType.eyes` só acordado.
- **Música:** `client/sound/SpiritMusic` (`SelectMusicEvent`, `Music(SPIRIT_MUSIC, 600, 2400, true)`), salvo música de chefe/castelo da Saf. O mp3 tem 2h45 (é um mix que repete); `sounds/music/spirit_dimension.ogg` é um ciclo de 323 s (achado por autocorrelação) com fades, 3,5 MB.
- **Assets:** `tools/race_holo_assets.py <pasta com as texturas vanilla>` gera texturas, modelos, blockstates, loot, receitas, biome modifier, tags; `tools/race_lang.py` escreve os 81 textos. Bestiário/`Additions`: Sangue de Vampiro, Servidor de Dados, Projetor Holográfico, Mímico de Pedra (1.40.2 = 2026-11-04).
- **GameTests novos (6):** `testVampireBloodMakesAVampire`, `testVampireBatForm`, `testRaceCommands`, `testHologramNeedsServerAndSaf`, `testCombatClashHurtsNobody` (jogador contra zumbi armado: o servidor de GameTest não tem PvP; ganchos `Combat.startMove`/`stepMove` para mover o golpe de um monstro sem IA), `testStoneMimicWakesUp` (acorda ao levar golpe; os jogadores falsos do GameTest contam como criativo e criativo não o acorda, então o "acorda com jogador perto" não tem teste). `testCombatPointsForDefeats` ficou estável: o zumbi "comum" às vezes nascia armado (3 pontos).
- **Verificado:** build OK, 189/189 GameTests e testes unitários; as 20 falas geradas (`sounds/voice/saf/<lang>/holo/*.ogg`). Prévia das texturas (taça, mímico, skin da Saf). Prévia das texturas (taça, mímico, skin da Saf).
- **Não verificado no cliente do jogo:** o holograma desenhado (modelo/pose/aura), a tela de conversa, a aba Raça, o HUD novo, o painel do inventário, o efeito do choque, o mímico animado e a música tocando. Vale abrir o jogo e olhar.

Pedido de 2026-11-04 ("##1.32.1", numerado 1.40.1) **concluído**: "melhore as animações do combate, baseando no Epic fight. Adicione efeitos nos ataques. Adicione animações dinâmica no menu do combate. Adicione animação dinâmica quando abre o menu F6. Adicione primeira pessoa igual do Epic fight." No meio veio outro pedido, feito na mesma versão: "adicione um comando novo para o modo combate e coloque o comando magic dentro do novo comando /ots". O vídeo do YouTube de novo não dá para assistir.
- **Animações (`client/combat/CombatAnimator`, reescrito):**
  - Fases: `coil` (o corpo recua/gira para trás na preparação; a lâmina vai 28° além do começo), `swing` (golpe rápido), `follow` (passa 16° do fim e volta em 3 ticks), `weight` (entra em 2,5 ticks e volta para a guarda).
  - Corpo inteiro por "rig" (`rigTwist`, `rigLean`, `rigLunge`, interpolados por golpe e aplicados uma vez em `finish`): torção do tronco; inclinação no pescoço com as pernas indo para trás/cima junto com o quadril; pernas em avanço; o corpo todo abaixa (`drop`) para os pés ficarem no chão.
  - `wholeYaw`: o corpo todo (pés incluídos) gira com o corte/estocada no `RenderLivingEvent.Pre`, e o giro do spin.
  - Guarda por arma em `poseStance` (Montante no ombro, Lança baixa com as duas mãos, Adagas no peito; respiração; pés afastados parado) e `poseGuard` (botão direito: lâmina atravessada; adagas cruzadas).
  - Hit-stop: `Active` virou classe com `stop(age, len)`; o tempo do golpe para por 1,7-3 ticks quando acerta (atacante e alvo).
  - Rastro: o mixin agora chama `CombatAnimator.render(model, entity, pt, poseStack, buffer)`. O rastro reposa o modelo em ~0,15 tick de intervalo nos últimos 2,6 ticks (`Snapshot` com `storePose/loadPose`), pega a ponta e o meio da lâmina no espaço do braço (eixo -z local, comprimento por estilo em `bladeLength`), corrige o `wholeYaw` de cada instante e desenha uma fita com `CombatFx.GLOW`. Branco (jogador), vermelho (monstro), dourado (especial).
  - Primeira pessoa (`onRenderHand`, cancela as duas mãos vanilla quando `firstPerson`): `setupAnim` do `PlayerModel` com a caminhada, mesma `apply` da terceira pessoa, e desenha só braços, mangas e itens (como o `ItemInHandLayer`) num frame preso à câmera: pescoço em (`fpY`, `fpZ`) = (-0,34, -0,3), inclinado `fpTilt` = 18°, `wholeYaw` aplicado (o giro passa pela tela). O rastro em primeira pessoa usa só a faixa de fora da lâmina (60–100%) e some perto dos olhos (alfa × clamp((dist − 0,45)/0,5)), senão vira um lençol sobre a tela. Volta ao vanilla fora do modo, usando outro item, mapa, luneta.
- **Efeitos (`client/combat/CombatFx`, novo):** render type `GLOW` (shader do raio, aditivo, sem cull, sem escrever profundidade). Pacote novo `CombatPayloads.Impact` (atacante, alvo ou -1 = chão, posição, força, tipo CUT/PIERCE/BLUNT/GROUND, golpe), enviado por `Combat.strike` a cada acerto e em todo Esmagar. No cliente:
  - marca na tela no ponto do acerto: risco (corte), estrela (estocada), explosão (soco), flash;
  - faíscas CRIT/poeira colorida, chamas nos especiais;
  - tremor de câmera (`ComputeCameraAngles`): forte para quem apanha, fraco para quem bate, por distância no anel;
  - anel que rola pelo chão no Esmagar/Terremoto.
- **Menu:**
  - `MagicScreen`: abertura em 420 ms (escala 0,9→1 com overshoot, sobe 18 px, fade por `RenderSystem.setShaderColor`; flush antes e depois); abas caem do topo; brilho cruzando a barra; trocar aba/sub-aba desliza a página (`switchedAt`, `switchDir`). A renderização das páginas foi para `renderPage`.
  - `CombatPage`: brasas, brilho de fundo, faísca correndo na linha, cortes de luz cruzando a página; cartas entram em sequência (`appear` + fade por cor do shader multiplicado pelo `baseAlpha` da abertura), sobem e brilham com o mouse (`LIFT`), luz correndo na borda das equipadas (`runner`), botão de aprender pulsando, estouro de faíscas ao aprender (`BURSTS`), pontos contando e piscando.
  - `CombatPreview` (novo): `RemotePlayer` com o perfil do jogador (skin), fora do mundo (y = -4000, sem nome), segurando a arma do estilo, fazendo o combo + especial em loop por `CombatAnimator.preview` (golpe fixado no tempo, só durante o desenho). Na página Armas e Golpes, à direita (largura ≥ 420), com o golpe atual aceso na linha do estilo; mouse em cima troca, clique fixa (`CombatPage.pick`).
- **Comando `/ots` (`command/OtsCommand`, novo):** `/ots magic ...` (o nó vem de `Magic.command()`; o `/magic` solto não existe mais) e `/ots combat mode on|off`, `points set|add`, `learn <skill>|all`, `forget`, `fill`, `arm <monstros>`, todos com `[targets]`. Novos em `CombatData`: `setPoints`, `grant`, `forget`, `fill`; `Combat.syncNow`, `Combat.pickWeapon` público.
- **GameTests:** `testMagicCommands` agora usa `ots magic`; novos `testOtsCombatCommands` e `testCombatImpacts`.
- **Demo:** `CombatDemo` refeita: espera o servidor (plataforma longe e fileira chegarem ao cliente; antes, a lentidão deixava a fileira vazia na hora dos `pin`); fotos da guarda de cada arma, preparação/meio/golpe com rastro, jogador em 3ª pessoa, primeira pessoa quadro a quadro (corte, Esmagar, estocada, guardas), luta com marcas, abertura do F6, cartas e o boneco.
- **Verificado:** build OK, 183/183 GameTests. Nos screenshots da `CombatDemo` (cliente): guarda, preparação e golpe de cada arma em 3ª pessoa com rastro (branco no jogador, vermelho nos mobs), a luta com marcas de acerto, a abertura do F6 (fade e escala), as cartas da aba Combate, o boneco na página Armas e Golpes com o golpe aceso, e a primeira pessoa (estocada na mira, rastro translúcido, guarda da Espada Longa no canto). **Não verificado:** tremor de câmera e hit-stop em jogo real (só por código/teste), o som, o deslize ao trocar de aba; na foto `fp_fight_1` aparecem blocos laranja grandes embaixo da tela (talvez os braços no especial de fúria ou chamas perto da câmera) e em `fp_strike` os braços quase saem da vista — vale olhar no jogo.

Pedido de 2026-11-03 ("##1.32.0", numerado 1.40.0) **concluído**: "Adicione um sistema de combate estilo Epic Fight [...] alguns mobs podem spawnar com armas e bater estilo Epic fight [...] apertando Z ativa o modo combate [...] uma aba do menu F6, do modo de combate adicionando habilidades e golpes novos [...] algumas armas novas no estilo de minecraft". O usuário mandou um vídeo do YouTube de exemplo (não dá para assistir; feito pelo que o Epic Fight é: combos com animação, stamina, esquiva, defesa, habilidades).
- **Pacote novo `combat/`:**
  - `Move`: cada golpe (anim, ângulo do corte, duração, ticks em que acerta, alcance, arco, multiplicador de dano, stamina, avanço, knockback). Esquivas `ROLL`/`STEP` também são Moves (sem acerto).
  - `Style`: combo e especial de cada jeito de lutar (punhos, espada, machado, espada longa, montante, lança, adagas); `Style.of(stack)`.
  - `CombatSkill`: esquivas (ROLL grátis, STEP), passivas (PARRY, ENDURANCE, BERSERKER, LIGHT_FEET; 2 espaços), golpes (DASH_STRIKE, AIR_STRIKE, EXTENDED_COMBO).
  - `CombatData` (anexo `otherside:combat`, salvo e copiado na morte): modo, pontos, skills aprendidas e equipadas; não salvos: stamina (10, 15 com Fôlego), fúria (0-100), `MoveState` (golpe em andamento, combo, clique guardado), ticks de invulnerabilidade da esquiva.
  - `Combat`: pacotes (`CombatPayloads`: Sync, Action, Moved, Stance, Clash; enviados só a quem tem o canal, por causa dos jogadores falsos dos GameTests), tick do jogador no servidor (`PlayerTickEvent.Post`), `attack` / `dodge` / `special`, `strike` (acerta cada criatura uma vez por golpe dentro do alcance e do arco, com encantamentos, durabilidade e fúria), `onIncomingDamage` (esquiva cancela; defesa de frente tira 75% e gasta stamina = metade do dano, sem stamina quebra; Aparar nos 6 primeiros ticks da defesa anula e atordoa via `otherside_stagger`), pontos por morte (1 / 3 armado / 10 chefe), mobs armados no `EntityJoinLevelEvent` (só os que nascem; marcados com `otherside_fighter`, que volta a ligar o `FighterGoal` ao carregar).
  - `FighterGoal` (prioridade 0, MOVE+LOOK; tira o `MeleeAttackGoal` com `removeAllGoals`): chega perto, combo de 2-3 golpes em `MOB_SPEED` = 0,7, depois espera 25-45 ticks.
  - `CombatWeaponItem` (SwordItem de ferro): Espada Longa, Montante, Lança (+1,5 de alcance), Adagas; botão direito no modo = defesa (UseAnim.BLOCK). Na tag `minecraft:swords`.
- **Cliente (`client/combat/`):**
  - `CombatClient`: teclas Z/R/G; no modo, o clique de ataque é cancelado e vira `ATTACK` (no máximo 1 a cada 3 ticks; não quebra blocos); passos mais lentos durante golpe; o próprio cliente aplica o avanço/esquiva do jogador ao receber o `Moved` (o movimento do jogador é do cliente); HUD embaixo da mira (stamina e fúria).
  - `CombatAnimator`: poses por direção (para onde o braço aponta e para onde a lâmina aponta, no espaço do corpo) convertidas em rotações ZYX do braço (`aim`); fases preparação → golpe → volta (`swing`, `weight`); giro do tronco, duas mãos, pernas em base; spin/roll/step giram o corpo todo no `RenderLivingEvent.Pre` (prioridade LOWEST, desfeito no Post); guarda dos jogadores no modo; primeira pessoa no `RenderHandEvent`.
  - Mixin `LivingEntityRendererCombatMixin` (logo depois do `setupAnim` de qualquer modelo humanoide, `require = 0`): vale para zumbis e esqueletos, que mexem os braços no próprio setupAnim. No PlayerModel copia mangas/calça/jaqueta de novo.
  - `CombatPage`: aba Combate do F6 (4ª aba, `MagicScreen`), sub-abas Habilidades (cards com Aprender/Equipar/Espaço 1-2) e Armas e Golpes.
- **Assets:** `tools/combat_weapons.py` gera as 4 texturas 16x16, os modelos (montante e lança maiores na mão), receitas e a tag; `tools/combat_lang.py` escreve os ~100 textos (pt_br/en_us). Bestiário: entradas das 4 armas (`bestiary_texts.py`, 1.40.0 = 2026-11-04) e `Additions`.
- **GameTests novos (9):** `testCombatComboStrikesInFront`, `testCombatOffDoesNothing`, `testCombatDodgeAvoidsDamage`, `testCombatGuardFromTheFront`, `testCombatParry`, `testCombatSkillsLearnAndEquip`, `testCombatWeaponsStyles`, `testCombatPointsForDefeats`, `testArmedMonstersFightInCombos`. Os jogadores falsos precisam de `endSpawnProtection` para levar dano.
- **Demo:** `./gradlew runClient -PcutsceneDemo=combat` (`CombatDemo`): fileira de zumbis congelados em cada golpe (`CombatAnimator.pin`), de frente e de lado, o jogador em guarda/golpe/rolamento, primeira pessoa com HUD, luta de verdade com zumbi armado, e a aba do F6 (`run/screenshots/combat_*.png`).
- **Verificado nas screenshots da demo:** poses da fileira (Espada Longa varrendo com as duas mãos, Montante esmagando por cima, Lança estocando, Adagas, espada de ferro cortando de cima, soco, giro, rolamento), torção do corpo e avanço; o jogador em guarda, golpe e rolamento em terceira pessoa; a lâmina em primeira pessoa fica na tela; a barra de stamina sob a mira; o zumbi armado lutando de Montante; as duas páginas da aba Combate do F6. Plataforma da demo no céu (x+3000, y=200) com Husks (não queimam de dia); alguns da fileira às vezes não posam porque o chunk vizinho ainda não chegou ao cliente (só a demo).
- **Não verificado:** a sensação de jogo de verdade (tempo dos combos, dano contra chefes), os sons e o equilíbrio de stamina/fúria; multiplayer com outro jogador vendo as animações.

Pedido de 2026-10-30 ("1.39.4") **concluído**: "os dialogos da boss fight estão cortando um ao outro. tente dar um tempo entre eles".
- **Causa:** o núcleo da Saf (`SafCoreEntity.say`) fala várias vezes seguidas na luta, e o cliente (`SafChat`, linha do greeter) tocava cada fala nova na hora, cortando a anterior.
- **Correção (`client/SafChat`):**
  - uma fala do servidor que chega enquanto a do greeter ainda não terminou vai para a fila `QUEUED` (no máximo `MAX_QUEUED` = 2; se encher, cai a mais antiga);
  - a próxima da fila só entra quando a atual foi digitada, a voz acabou e passaram `LINE_GAP` = 20 ticks de silêncio;
  - a fila é limpa quando a Saf some, quando abre a conversa ou ao sair do mundo; o greeting e o "bem-vinda de volta" passaram a usar o mesmo `show(saf, node)`.
- **Verificado na demo `saf`** (com um log temporário em `SafVoice.play`, já removido): antes, `boss_start` → `boss_bridge` em 2,5 s e → `boss_sweep` em 1 s; agora 7,5 s / 5,3 s / 3,6 s / 3,6 s, ou seja, a duração de cada voz (6,4 / 4,2 / 2,5 / 2,5 s) + 1 s.
- **Nota sobre "a voz não funciona" (mesmo dia):** o jogo do usuário tinha sido aberto às 21:01, antes de o jar com as vozes ser instalado (21:27). Não era bug. A demo `saf` fecha a conversa sozinha porque o jogador fica a mais de 16 blocos da Saf (coisa só da demo).
- Bestiário: sem entrada para mudar (a Saf chefe não tem entrada; `saf_processor` é o item do Computador).

Pedido de 2026-10-30 ("1.39.3") **concluído**. O que foi pedido:
- voz na Saf (só nela) com uma voz do Fish Audio;
- se o jogador pula a fala ou troca de fala rápido, ela para de falar e vai para a próxima frase.

O que foi feito:
- **`tools/saf_voice.py`** gera as vozes:
  - lê os ids das falas de `SafDialogue` (`node(...)`, constantes resolvidas) e de `SafPc` (`line(...)`), e os textos dos lang `pt_br` e `en_us`: 63 falas por idioma, ~9.600 letras ao todo;
  - manda cada uma para `https://api.fish.audio/v1/tts` (`reference_id` = a voz, header `model`, padrão `s1`) e converte o mp3 em `.ogg` mono com o ffmpeg do `imageio-ffmpeg`;
  - salva em `sounds/voice/saf/<lang>/<castle|pc>/<id>.ogg` e escreve os eventos `voice.saf.<lang>.<grupo>.<id>` no `sounds.json` (`stream: true`);
  - `tools/saf_voice_cache.json` guarda um hash de voz+modelo+texto, para só regerar o que mudou;
  - a chave vem de `FISH_API_KEY` (variável de ambiente, nunca no repositório) e a voz de `--voice` ou `FISH_VOICE_ID`; `--dry-run` lista o que seria enviado.
- **`client/SafVoice`** toca as vozes:
  - `play(grupo, id)` corta a fala anterior e toca a nova em `SoundSource.VOICE`, sem atenuação, no idioma do jogo, senão inglês, senão nada;
  - `stop()` e `speaking()`.
- **Onde a voz entra:**
  - `SafChat.go` (conversa), as falas do castelo e do núcleo na arena (greeter) e `ComputerScreen.say`;
  - corta ao pular a digitação (`SafChat.skip`, clique no balão do PC), ao fechar ou se afastar da conversa e ao dispensar um comentário do PC.
  - Enquanto ela fala, o painel do greeting e os comentários do PC não somem, e os bipes de digitação ficam quietos.
- **Teste:** `ModUnitTest.testSafVoiceLinesAndSounds` checa que toda fala do castelo tem texto nos dois idiomas e que todo evento `voice.saf` aponta para uma fala que existe e para um `.ogg` que existe.
- **Vozes geradas:** 126 `.ogg` (6 MB) com a voz `24522123b5804bf691a8450d9187f03e` do usuário, que está na variável `FISH_API_KEY` do Windows (usuário).
  - A conta não tem crédito de API: o modelo pago (`s1`) responde 402, então o padrão do script virou `s2.1-pro-free`, que é gratuito.
  - Para regerar depois de mudar um texto: `python tools/saf_voice.py --voice 24522123b5804bf691a8450d9187f03e`. No Git Bash a variável do Windows pode não aparecer; nesse caso, leia com `powershell -c '[Environment]::GetEnvironmentVariable("FISH_API_KEY","User")'`.
- **Verificado:** a demo `saf` abriu sem erro de som das vozes (nenhum "Missing sound"/"unknown soundEvent").
- **Não verificado:** a voz ouvida no jogo (a demo não tem áudio para mim).

Pedido de 2026-10-29 ("1.39.2") **concluído**. O que foi pedido:
- cutscene de chefe só volta a passar depois de 20 min;
- transparência na barra de vida do Agent-B75 (estava sem);
- tirar as rachaduras do título do Agent e pôr mais eletricidade;
- arrumar as animações dos textos da cutscene;
- o cabo funcionar igual ao fio de baixa tensão;
- título novo da Ancestral Sword (`F:\Mod\assets\Imagens\Ancestral_Sword.png`) que aparece com um corte e som;
- barra de vida nova dela (`Barra_ancestralSword.png`), transparente, com faíscas de metal e uma aura se mexendo.

O que foi feito:
- **Cutscenes a cada 20 min:**
  - `Bestiary.Data.cutscenes` virou `Map<String, Long>` (cutscene → game time em que foi vista), salvo em `#cutscene_times` (a lista antiga `#cutscenes` é ignorada: quem tinha visto vê de novo uma vez).
  - `watched(id, now)` / `watch(id, now)` e `Bestiary.recent(at, now)` com `CUTSCENE_COOLDOWN` = 24000 ticks.
  - O `Sync` leva também os tempos (`cutsceneTimes`); o cliente (`clientCutscenes`, agora um mapa) compara com `mc.level.getGameTime()` (o game time é o mesmo em todas as dimensões).
  - `introFor` usa o game time do jogador: o chefe volta a esperar a cutscene depois de 20 min.
- **Blend (a causa da "falta de transparência" e das animações dos textos):**
  - `GuiGraphics.setColor` e `flush` descarregam o buffer, e o `RenderType` do GUI **desliga o blend** ao terminar. Os `blit` logo depois saíam sem transparência: a moldura do Agent virava um bloco cinza, e o selo BOSS, os títulos e o fade de saída da cutscene apareciam/sumiam de uma vez.
  - Agora há `RenderSystem.enableBlend()` + `defaultBlendFunc()` logo antes de cada `blit` em `CutsceneOverlay.drawCentered`, `ElectricTitle`, `AgentBossBar` e nas classes novas.
  - Também nos textos: o subtítulo sobe até o lugar com a linha abrindo do meio, e na saída tudo sobe um pouco enquanto some (`lift`).
- **`ElectricTitle`:**
  - sem rachaduras (o último parâmetro virou `surge`, quanto os raios já se espalharam);
  - 18 tentáculos com 2 níveis de galhos;
  - `drawBolts`: raios longos nas batidas fortes (beat > 0,55);
  - arcos sobre as letras sempre (2 + até 4 na batida);
  - `drawHalo`: brilho atrás pulsando.
  - `GLOW`, `line` e `argb` ficaram visíveis no pacote (usados pela Lâmina).
- **Cabo:**
  - `EnergyNetwork.isLowVoltage` = qualquer linha (`isLine`);
  - `CableBlock.connects` inclui o `ComputerBlock`;
  - `LowVoltageWireBlock.joins` saiu (redundante).
  - O computador continua sem pegar energia direto de um painel encostado (só por uma linha).
- **Ancestral Sword:**
  - `tools/ancestral_sword_hud.py`:
    - recorta o título (`textures/gui/cutscene/ancient_blade_title.png`, 1024×105) e a barra (`textures/gui/ancient_blade_bar.png`, 656×170, sulco da lâmina x 55–525, y 74–92);
    - sintetiza `sounds/ui/blade_slash.ogg` (zunido de ar, o anel do aço e um raspado).
  - Som registrado como `OtherSide.BLADE_SLASH` (`ui.blade_slash`).
  - `SlashTitle`: lâmina de luz atravessando em 4 ticks; o título surge cortado em diagonal (dois quads `POSITION_TEX` com UV na linha do corte), metades afastadas que se encaixam em 12 ticks; brilho do corte e 28 faíscas determinísticas com gravidade.
  - `CutsceneOverlay` toca o som uma vez por cutscene (`slashed`).
  - `AncientBladeBossBar` (registrada no `OtherSideClient`):
    - largura min(240, tela−40), com o título em cima;
    - a vida no sulco a partir do cabo, com rastro, brilho correndo e borda;
    - aura em forma de lâmina atrás e 34 chamas que sobem, balançam e andam para a ponta;
    - faíscas com física (estado por UUID: emissão contínua na borda da vida e chuva de 22 a cada golpe);
    - laranja quando a barra fica vermelha (fúria).
- **Demo:** `-PcutsceneDemo=blade` tira fotos do corte (50–104) e da barra, com dois golpes (`setHealth` ×0,7 aos 130 e 170).
- **Testes:**
  - `testBestiaryBossesItemsAndCutscenes` checa os 20 min (19:59 ainda espera, 20:00 volta);
  - `testComputerTakesOnlyLowVoltage` virou `testComputerTakesCableAndWire` (o cabo liga; um painel encostado, não).
- **Não verificado:** os sons ouvidos no jogo (o corte e a música).

Pedido de 2026-10-28 ("1.39.1") **concluído**. O que foi pedido:
- animações dinâmicas nos sistemas do computador;
- sons diferentes para ligar e desligar;
- tentáculos de eletricidade e rachaduras saindo do título do Agent-B75, e o título novo (`F:\Mod\assets\Imagens\Agent-B75titulo.png`);
- intervalo maior entre os golpes, e alguns golpes que o cansam (com fumaça);
- uma barra de vida própria (`Barra_Agent-b75.png`);
- trocar o papel de parede;
- o modelo novo (`F:\Mod\assets\AgentB75Entity.bbmodel`) com animação de levantar e sentar, e as animações antigas refeitas;
- depois da cutscene, o título menor em cima da barra, com os raios piscando na batida da música.

O que foi feito:
- **Modelo:**
  - O `.bbmodel` novo tem a mesma geometria e a mesma textura do antigo. Mudaram as animações: `parado`, `Sentado` (3 s) e `cansado` (5 s, uma vez).
  - `tools/author_agent_animations.py` agora parte dele: mantém essas três (`Sentado` vira `sentado`) e escreve as outras.
  - `levantar` e `sentar` são poses inteiras, da pose sentada do usuário (`SIT`) até a postura do `parado` a 0 s (`STANCE`), passando por `SIT_LEAN`, `PLANT`, `CROUCH` e `RISE`, em catmull-rom.
  - Os golpes foram refeitos:
    - `soco` tem 1 s, e a pancada sai aos 0,6 s;
    - `laser` tem braço de apoio e trancos;
    - `emp` treme;
    - `orbital` aponta para baixo;
    - `andar` está mais pesado.
  - Para refazer: `python tools/author_agent_animations.py F:/Mod/assets/AgentB75Entity.bbmodel blockbench/agent_b75.bbmodel` e depois `python tools/bbmodel_to_java.py blockbench/agent_b75.bbmodel AgentB75 agent_b75`.
  - `AgentB75Model`: `levantar`, `sentar` e `cansado` tocam sozinhos (sem o `parado` por baixo, porque já incluem a postura). Os golpes continuam somados ao `parado`.
- **`AgentB75Entity`:**
  - Estados novos: `STATE_TIRED` (13) e `STATE_SITTING_DOWN` (14), com `tiredState` e `sitDownState`.
  - `tireOrIdle(chance)` decide se ele cansa depois de um golpe (furioso, a chance vezes 0,6):
    - pouso: 0,75;
    - laser: 0,5;
    - orbital: 1;
    - EMP: 0,3 (só o EMP comum, não a Sobrecarga).
  - Cansado (`tickTired`, `TIRED_TICKS` 100):
    - `LARGE_SMOKE` nas saídas das costas, mais `CAMPFIRE_COSY_SMOKE`, `SMOKE` nos joelhos e cotovelos e faíscas;
    - sons de `LAVA_EXTINGUISH` e `FIRE_EXTINGUISH`;
    - no `hurt`, sem escudo e com dano × `TIRED_DAMAGE` (1,3).
  - Sem alvo por 300 ticks em casa: passa a `STATE_SITTING_DOWN` (`SIT_DOWN_DURATION` 40) e depois `DORMANT`. Se ganhar um alvo no meio, volta a `IDLE`.
  - Recargas:
    - `ATTACK_COOLDOWN` 100 (era 65) e `_ENRAGED` 70 (era 40);
    - `MELEE_COOLDOWN` 40 (era 26) e `_ENRAGED` 30 (era 18);
    - `PUNCH_HIT_TICK` 12 (era 8), e o soco termina em 20.
  - Ganchos de teste: `forceTired` e `forceSitDown`.
- **Título e barra** (`tools/agent_b75_hud.py`):
  - Recorta as artes do usuário:
    - `textures/gui/cutscene/agent_b75_title.png`, 1024×179;
    - `textures/gui/agent_b75_bar.png`, 929×204, com o vão interno em x 94–856 e y 77–113.
  - Gera `client/sound/AgentB75Beats.java`: o envelope de ataques do tema a 40 Hz, por fluxo espectral com graves pesando mais, picos e decaimento de 0,82 por quadro. `at(segundos)` segue o jogo: a intro até 18,11 s, depois o loop de 118,18 s.
  - `BossMusicInstance` conta os ticks tocados. `BossMusicController.seconds(theme)` e `agentBeat(ticks, partial)` dão a batida; sem a música, a batida vem de um metrônomo no mesmo andamento.
  - **`client/cutscene/ElectricTitle`:**
    - Rachaduras fixas (semente 75), que crescem com `cracks` e brilham na batida.
    - Tentáculos ondulados com galhos, que mudam de forma a cada 2 ticks ou a cada batida, mais raios sobre as letras nas batidas fortes.
    - Os raios usam o tipo de render aditivo `otherside_gui_glow` (shader da GUI, `LIGHTNING_TRANSPARENCY`, sem escrever profundidade).
    - Atenção: os quads precisam seguir a ordem de vértices do `GuiGraphics.fill`, senão o culling da GUI some com eles.
  - **`CutsceneOverlay`:** para o Agent, o título entra batendo, com as rachaduras correndo para fora. Em `RETURN_AT - 0.04` ele encolhe e sobe até `AgentBossBar.titleRect`.
  - **`client/cutscene/AgentBossBar`:**
    - Escuta `CustomizeGuiOverlayEvent.BossEventProgress`. Reconhece o evento pela chave `entity.otherside.agent_b75` e cancela o vanilla.
    - Desenha o vão escuro, o rastro branco da vida perdida, o preenchimento (azul, ou vermelho com `BossBarColor.RED`) com o reflexo correndo e a borda piscando na batida, depois a moldura e o título por cima.
    - Ajusta o `increment`.
- **Computador:**
  - Sons de `tools/computer_sounds.py` (numpy e ffmpeg), em `sounds/block/computer/{boot,shutdown}_{basic,saf}.ogg`. Os eventos são `OtherSide.COMPUTER_BOOT_*` e `COMPUTER_SHUTDOWN_*`, tocados pelo `turnOn` e pelo `turnOff` de acordo com o sistema.
  - Papel de parede: `ComputerBlockEntity.wallpaper` (`WALLPAPERS` 6, NBT e snapshot `Wallpaper`) e a ação `wallpaper` em `Computers.act`.
  - `client/computer/Wallpapers` desenha os seis num retângulo qualquer: o do sistema (agora animado), pôr do sol, oceano, espaço, matrix e aurora.
  - O app Sistema tem o seletor, com miniaturas animadas e recortadas por scissor.
  - `ComputerScreen` tem um `render` próprio, que aplica o `windowPop` também aos widgets. As animações novas:
    - `drawClosing`;
    - `drawShutdown` (o fechamento estilo CRT);
    - a linha CRT do boot, só com `fromOff`;
    - os ícones (`iconLift`, `pressed`);
    - a aba da barra de tarefas;
    - o relógio;
    - o "pop" do balão da Saf.
  - Fala nova da Saf: `wallpaper`.
- **Testes:** `testAgentGetsTired`, `testAgentSitsBackDown`, `testAgentThemeBeats` e `testComputerWallpaperAndSounds`. Ficaram 172/172.
- **Demos:**
  - `-PcutsceneDemo=agent`:
    - renasce o jogador se o mundo foi salvo com ele morto;
    - limpa um pátio de pedra e põe o jogador no criativo;
    - esquece as cutscenes já vistas;
    - fotografa o título batendo e subindo, a barra, o Agent cansado e ele sentando.
  - `-PcutsceneDemo=computer`: tira também `computer_power_on`, `window_open` e `window_close`, `wall_*`, `shutting_down` e `crt_off`.

Pedido de 2026-10-28 ("1.34.4", numerado 1.39.0) **concluído**. O que foi pedido:
- os blocos "bugando por causa do clima" (prints do Rastreador de Mapa e do Computador);
- tirar a tela de carregamento do sistema quando o computador já está ligado;
- chip no GPS: alcance de 50 mil blocos;
- os fios pela referência (postes com fios pendurados), com a mecânica do Create: Power Grid;
- a arena da Saf 2 vezes maior.

O que foi feito:
- **Blocos tremendo com o vento:**
  - A causa: o shader do balanço das plantas (`PlantSway`: o pacote `plant_sway` no vanilla, o patch do Sodium) move um canto que está numa altura inteira, dentro do bloco, numa diagonal e perto de um canto. É assim que ele reconhece o topo de uma planta em X.
  - Os elementos quadrados e centralizados encostando em y 0 ou 16 tinham cantos assim (no Sodium, o shader é o mesmo para blocos sólidos):
    - `computer_base`: base [1,0,4]-[15,3,15];
    - `map_tracker`: base [2,0,2]-[14,6,14];
    - os pés da `electric_furnace_base`;
    - a base do `furnace_cooler_base`.
  - Eles foram mudados para não cair na regra: o z até 15,75; o rastreador com base 3,5–12,5; as bordas em 0,25/15,75.
  - Teste unitário novo: `ModUnitTest.testNoBlockModelSwaysLikeAPlant` varre todos os modelos de bloco com a mesma regra.
- **Sem boot com o PC ligado:**
  - `ComputerBlock.use` guarda `wasOn` antes do `turnOn` e passa para `Computers.open(player, computer, wasOn)`, que põe `WasOn` no snapshot.
  - No construtor, `ComputerScreen` com `WasOn` começa em `age = BOOT_TICKS`, com `safShown` 15 e `greeted` = `Met`.
- **Chip no GPS:**
  - `MapTrackerBlock` ganhou a propriedade `CHIP`:
    - `useItemOn` com o Chip de Eficiência coloca o chip;
    - `useWithoutItem` agachado tira (`takeChip`), e sem agachar mostra o alcance;
    - `onRemove` derruba o chip.
  - `range(state)` vale `GPS_RANGE` 10000 ou `GPS_CHIP_RANGE` 50000.
  - `ComputerBlockEntity.gpsRange()` lê o alcance do rastreador. `inRange(tracker, range, x, z)` agora recebe o alcance.
  - O snapshot leva `Range`. O alvo do `Gps` também leva `Range` (para o HUD funcionar longe do rastreador; alvos antigos usam 10000).
  - Modelo `map_tracker_chip` (o chip na lateral); blockstate `chip × facing`.
- **Fios pendurados (estilo Create: Power Grid):**
  - **`energy/WireConnectorBlock`:**
    - É um `DirectionalBlock` com `FACING` (a face clicada) e `POWERED`.
    - Cai sem o bloco de trás.
    - `tip(pos, state)` é onde o fio se prende.
    - `onRemove` chama `dropLinks`.
  - **`WireConnectorBlockEntity`:**
    - Guarda `Links`, um long array com as duas pontas.
    - Limites: `MAX_LINKS` 4, `MAX_LENGTH` 24, `BLOCKS_PER_WIRE` 4.
    - Métodos: `cost`, `problem` ("same"/"gone"/"too_far"/"full"), `link`, `unlink` e `dropLinks` (devolve o fio).
    - Sincroniza com o update packet.
  - **`LowVoltageWireItem`** (o item `low_voltage_wire`, agora com textura de carretel) é um `BlockItem`:
    - num conector, `clickConnector` (a primeira ponta fica em `CUSTOM_DATA`, `OthersideWireFrom`/`Dimension`; o item brilha);
    - de novo no mesmo par, tira o fio;
    - em qualquer outro lugar, coloca o fio de chão;
    - agachado no ar, solta a primeira ponta.
  - **`EnergyNetwork`:**
    - `neighbours(level, at)` são os 6 vizinhos mais as pontas dos fios de um conector;
    - `isLine` vale para cabo, fio e conector;
    - `isLowVoltage` vale para fio e conector.
    - `scan` e `ComputerBlockEntity.findDevices` usam esses métodos.
  - **Outros ajustes:**
    - `CableBlock.connects` aceita o conector.
    - `SolarPanelBlockEntity` acende o `POWERED` de qualquer bloco que tenha a propriedade.
  - **Cliente, `client/energy/WireRenderer`:**
    - Cada fio é um tubo quadrado com a textura `low_voltage_cable`, em `entityCutoutNoCull`.
    - Faz uma parábola com caimento `0,08 + 0,045·comprimento`, em 6 a 48 segmentos, com a luz de cada ponto.
    - O fio é desenhado pela ponta de menor posição.
    - `getRenderBoundingBox` cobre o fio todo; `shouldRenderOffScreen` é ligado.
    - `onRenderStage` desenha o fio de prévia, da primeira ponta até onde o jogador olha (vermelho se passar de 24).
  - **Assets:** `tools/computer_assets.py` gera:
    - as texturas `low_voltage_cable`, `wire_connector_porcelain` e `item/low_voltage_wire` (as novas são salvas no fim, para não mexer no ruído das outras);
    - o modelo e o blockstate do conector (6 direções);
    - a loot table;
    - a receita (terracota branca, terracota laranja e ferro em coluna, dá 4).
- **Arena da Saf 2× maior:**
  - **`AssetGenerator`:**
    - Raios: plataforma 20, lava 27, parede 31.
    - Centro em (1, 2), em coordenadas do prédio. O piso fica em −36 e o teto em −14.
    - Profundidade `SAF_BASEMENT_DEPTH` 40 e 37 degraus. As comportas ficam em (31, −36, 1).
    - Os racks ficam a ±10 do centro. Os anéis decorativos ficam em 12 e 5, e as luzes invisíveis num raio de 20.
    - O template do porão tem 67×41×75 e começa em `SAF_BASEMENT_OFFSET` (30, 29) a oeste e ao norte do canto do prédio.
  - **`LevelledJigsawStructure`:**
    - Campos novos: `basement_offset` (onde o canto da peça fica no template) e `basement_reach`.
    - `adjustBoundingBox` aumenta a caixa da estrutura pelo `basement_reach` e para baixo pela profundidade, para o `afterPlace` rodar nos chunks por onde o porão passa.
    - `placeBasement(..., offset, ...)` desconta o offset girado.
  - **`saf_castle.json`:** profundidade 40, offset [30, 0, 29], reach 34.
  - **`SafCoreEntity`:** `PLATFORM_RADIUS` 20, `ARENA_RADIUS` 27, `START_RADIUS` 19.
  - **`SafDemo`:** as câmeras da arena agora usam `arena(x, y, z)`, a partir do meio do piso.
- **Testes:**
  - novos: `testHangingWirePowersComputer`, `testWireConnectorNeedsSomethingBehind` e `testMapTrackerChipRaisesReach`;
  - `testSafCastleBasementIsARoundArena` usa o offset e os raios novos;
  - `testSafCoreDropsTheBridgeAndLocksBlocks` põe o meio dela no canto (0, 0) da área do teste, com a ponte no canto oposto (a uns 21 blocos, já fora da plataforma). Fora da área do teste ela nem acordava, porque o chunk não roda;
  - `testSafCoreLasersAndReset` e o da ponte rodam em lotes próprios (`saf_reset`, `saf_bridge`) e começam com `clearArena`, que manda para longe os jogadores de teste que sobraram de outros lotes. A arena de 27 blocos alcançava esses jogadores, e ela não resetava;
  - `testSafCastleAndTheAbandonedHouseGenerate` (profundidade 40).
- **Demo** (`-PcutsceneDemo=computer`): tira também `computer_reopen`, `computer_wires` e `computer_tracker_chip`.

Pedido de 2026-10-28 ("1.34.3", numerado 1.38.0) **concluído**. O que foi pedido:
- o crash ao jogar (crash-2026-10-28_01.12.21-server);
- a luta da Saf mais difícil;
- a Saf da entrada não olhar para o jogador (só a da luta);
- um Computador com processadores (onde o Processador da Saf entra), ligado na energia por um fio de baixa tensão novo (com a foto dos postes de referência);
- agachado + botão direito: a caixa dos processadores; botão direito: liga e abre o sistema, que depende do processador;
- o sistema da Saf: um "Windows" com a Saf em forma humana no canto (a folha de expressões que o usuário mandou), com expressões e diálogos, começando pelo diálogo dele (português corrigido);
- um Roteador Wi-Fi (chat e coordenadas entre computadores);
- um Rastreador de Mapa (GPS de 10 mil blocos, num programa do sistema da Saf);
- um sistema de txt.

O que foi feito:
- **Crash:**
  - A causa: `SafCoreEntity.tickLasers` percorria `lasers` com um iterador.
  - Se o golpe de um laser (`strike` → `overload` → `damage`) a vencia, `die` limpava a lista no meio do laço. Isso dava `ConcurrentModificationException`.
  - A correção: os golpes são guardados e aplicados depois do laço, e param se ela estiver morrendo.
  - Teste: `testSafCoreBeatenByHerOwnLaser`.
- **Luta mais difícil (`SafCoreEntity`):**
  - Vida: `MAX_HEALTH` 450.
  - Lasers:
    - `LASER_WARNING` 24 ticks e `LASER_DAMAGE` 8;
    - `VOLLEY` 4 a cada 8 ticks, e 7 a cada 5 na metade.
  - Feixe: `SWEEP_TICKS` 75 (55 na metade), com 3 braços na metade, `SWEEP_DAMAGE` 7.
  - Anel: `PULSE_SPEED` 0,3, `PULSE_GAP` 16, `PULSE_DAMAGE` 7, com 2 anéis no começo e 3 na metade.
  - Descanso e tontura: `REST` 25 / `REST_HALF` 12 e `STUN_TICKS` 110.
  - Fogo cruzado: na metade, um laser no jogador a cada `CROSSFIRE_EVERY` 30 ticks durante o feixe ou o anel.
- **Saf da entrada:**
  - `SafEntity.watch` virou `settle`: ela só volta para o `restYaw`, para mundos salvos com ela virada.
  - `WATCH_RANGE` e `WATCH_TURN` saíram.
  - Teste: `testSafUpstairsDoesNotTurn`.
- **Energia:**
  - `EnergyNetwork.Consumer.lowVoltage()` (padrão false). Um consumidor de baixa tensão só entra na rede se o bloco de onde a busca chega nele for um `LowVoltageWireBlock`.
  - `CableBlock` ganhou o construtor com espessura e `joins(state)`, que pode ser sobrescrito.
  - `LowVoltageWireBlock` estende `CableBlock` (apótema 0,0625) e também se liga ao `ComputerBlock`.
- **Pacote `computer`:**
  - **Processadores:**
    - `Processor` (interface) dá o `ComputerSystem`: BASIC usa 1 de energia por tick, SAF usa 2.
    - `BasicProcessorItem` é novo. `SafProcessorItem` agora implementa `Processor`.
  - **`ComputerBlock`:**
    - Propriedades `FACING` e `SCREEN` (off/basic/saf); a luz é 7 quando ligado.
    - `use`: agachado abre o menu, senão chama `turnOn` e depois `Computers.open`.
  - **`ComputerBlockEntity`:**
    - 2 slots, `CAPACITY` 2000, `BOOT_ENERGY` 20.
    - Guarda o nome, `met`, as notas (até 24, título com 32 caracteres, texto com 4000) e os pontos (até 32).
    - `findDevices` faz uma busca a partir do computador por blocos encostados, por cabos e fios (até 64) e por aparelhos encostados um no outro, e acha o roteador e o rastreador.
    - `reaches` / `inRange` limitam a 10 mil blocos do rastreador.
    - `snapshot(viewer)` monta o NBT que o cliente recebe.
  - **`ComputerMenu`:** os slots só aceitam processadores.
  - **`WifiRouterBlock` e `MapTrackerBlock`:** blocos simples, virados para um lado, com partículas.
  - **`WifiNetwork`:**
    - É um SavedData no overworld: um chat global de 60 mensagens, com até 120 caracteres cada e coordenadas opcionais.
    - `seen` / `online`: computadores ouvidos nos últimos 60 ticks (ligados com o sistema da Saf e um roteador).
  - **`Gps`:** o alvo fica no `getPersistentData` do jogador ("OthersideGps"). Chegar a até 4 blocos limpa o alvo e mostra uma mensagem.
  - **`Computers` (registros e pacotes):**
    - Registra o BE e o menu.
    - Pacotes:
      - `State`: servidor → cliente, abre ou atualiza;
      - `Action`: cliente → servidor;
      - `GpsTarget`: servidor → cliente.
    - Ações: refresh, close, off, met, rename, note_save/delete, chat/chat_coords, point_add/delete, follow/unfollow.
    - Mantém o mapa `VIEWERS`, para mandar as mensagens novas do Wi-Fi a quem está olhando um computador.
    - O evento `RightClickBlock` abre a caixa quando o jogador está agachado com um item na mão.
    - `sendTo` só envia se `connection.hasChannel`. Sem isso, os jogadores de teste dos GameTests quebravam no login.
- **Cliente (`client/computer`):**
  - **`ComputerScreen`:** o monitor bege.
    - Boot: o logo SafOS, ou a BIOS no sistema básico.
    - A área de trabalho com ícones, a barra de tarefas (Iniciar, app aberto, Wi-Fi, bateria, relógio do jogo) e uma janela por vez.
    - Notas: lista, título e `MultiLineEditBox`.
    - Wi-Fi: conectados, mensagens com "[Salvar no GPS]", e os botões Enviar e Local.
    - GPS: um `DynamicTexture` 128×128 feito a partir dos chunks carregados, com zoom 2^0 a 2^7, os pontos, o alcance do rastreador e a seta do jogador. Ao lado, a lista de pontos e os campos nome/X/Y/Z, Aqui, Salvar, Seguir e Apagar.
    - Sistema: nome, energia e aparelhos.
    - A Saf aparece deslizando no canto, balança e "pula" enquanto fala. O balão tem efeito de máquina de escrever, um som por letra e as respostas clicáveis.
  - **`SafPc`:** as falas, cada uma com um dos 20 rostos (`Face`), e as respostas. Também as falas avulsas: cutucar, abrir os apps, mensagem nova, energia baixa, salvo, apagado, longe demais e desligando.
  - **`ComputerCaseScreen`:** a caixa no visual `TechGui`.
  - **`GpsHud`:** uma camada acima da `BOSS_OVERLAY`, com nome, seta e distância, ou o aviso de fora de alcance ou de outra dimensão.
- **Assets:**
  - **Rostos:** `tools/saf_pc_faces.py` recorta `tools/art/saf_expressions.png` (a folha do usuário, cópia de `F:\Mod\assets\Saf\Cartela de Emojis da Garota CRT Pixel Art.png`) em 20 texturas 160×128 em `textures/gui/computer/saf/`.
  - **Blocos:** `tools/computer_assets.py` pinta as texturas e escreve os modelos, blockstates, loot tables, receitas e a tag de picareta. A referência dos postes está em `F:\Mod\assets\Saf\low_voltage_reference.webp`.
- **Demo:** `-PcutsceneDemo=computer` (`ComputerDemo`) tira as prints `computer_blocks`, `_boot`, `_saf_hello`, `_saf_talk`, `_notes`, `_chat`, `_gps`, `_info`, `_saf_poke`, `_case`, `_gps_hud` e `_basic`.
- **Testes (165/165):**
  - `testComputerTakesOnlyLowVoltage`;
  - `testComputerNeedsProcessorAndEnergy`;
  - `testComputerDevicesAndWifi`;
  - `testComputerNotesAndGps`;
  - `testSafCoreBeatenByHerOwnLaser`;
  - `testSafUpstairsDoesNotTurn`;
  - `testSafComputerTalkIsComplete`.
- **Não testado:**
  - jogar a luta nova de verdade, para ver se a dificuldade está boa;
  - o Wi-Fi entre dois jogadores reais no multiplayer;
  - seguir o GPS por uma distância longa.

Pedido de 2026-10-28 ("1.34.2", numerado 1.37.0) **concluído**. O que foi pedido:
- falar em português;
- lasers da Saf iguais aos da segunda fase desde o começo, e a segunda fase mais forte;
- servidores protegidos até ela usar os lasers;
- ela olhar para o jogador (só girava);
- mais golpes com a barra de acerto do Undertale;
- a música `System Malfunction.mp3`;
- arena pelo desenho do usuário (piso redondo, lava em volta, parede, ponte reta da entrada até o meio, 4 servidores em quadrado);
- na luta, sem colocar nem quebrar blocos, e a ponte cai;
- efeitos, partículas e animações na luta e no HUD da fala;
- o modelo novo da `abandoned_house` (o `.nbt` do save "Contrução").

O que foi feito:
- **Casa Abandonada:**
  - O `.nbt` do usuário foi copiado para `src/test/resources/structures/abandoned_house.nbt`.
  - `AssetGenerator.buildAbandonedHouse` lê esse arquivo. O concreto vermelho (o chão) e o ar sobre ele ficam de fora.
  - O baú em `HOUSE_CHEST` {3, 1, 8} ganha a loot table do livro.
  - Saíram as constantes `HOUSE_X`/`Y`/`Z`, porque o tamanho agora vem do arquivo (13×11×14).
- **Arena (`AssetGenerator.buildSafBasement`):**
  - O centro mudou para (17, 16), para a entrada ficar de frente para o meio.
  - O patamar no pé da escada tem z 15–17.
  - A porta tem 3 de largura, com as comportas em x 31 (`SAF_SHUTTER` {31, −22, 15}).
  - A ponte reta vai de x 27 a 30 em z 15–17, com lava embaixo.
- **Núcleo (`entity/SafCoreEntity`):**
  - **Ataques em turnos.** `fight` segue `attackStep % 4`: rajada de lasers, feixe, rajada, anel.
    - **Rajada:** `VOLLEY` 3 lasers a cada `VOLLEY_GAP` 10 ticks, mirando um pouco à frente do jogador. Na metade da vida, 5 a cada 7 ticks.
    - **Feixe (`startSweep`):** 25 ticks de aviso, depois uma volta em 90 ticks (70 na metade, com 2 braços). Queima 5 quem está a menos de `JUMP_CLEAR` 0,55 do chão quando o feixe passa (`sweptOver`).
    - **Anel (`startPulse`):** 20 ticks de carga, depois o anel cresce 0,25 bloco por tick. Na metade, 2 anéis 18 ticks um depois do outro.
    - O que está em andamento vai num dado sincronizado `ATTACK` {k, t, a, n, s, d}. `sweepAngle`/`pulseRadius` são usados pelo servidor e pelo cliente.
  - **Escudos:** `SHIELDS` fica sincronizado. `fireAt` desliga os escudos por `SHIELD_DOWN` (laser + 30 ticks). Com escudo ligado, um `strike` perto do rack não queima nada (dá som de escudo). `RACKS` guarda as posições dos racks, achadas no `start`/load, para o cliente desenhar.
  - **Barra de acerto:** `barStrike(player, accuracy)` vale só com ela tonta, a até 7 blocos, uma vez a cada 10 ticks por jogador. O dano é `strikeBase` (o atributo de ataque) × `strikeMultiplier`: 0,4 + 2,1·a², 3× com a ≥ 0,92 (crítico), 0 se errar. `STUN_TICKS` foi para 140.
  - **Olhar:** `face` gira até 10° por tick e inclina a tela (`xRot`, de −30 a 60) para os olhos do jogador mais perto. Já faz isso esperando, mais devagar. Morrendo, a tela tomba.
  - **Ponte:** `BRIDGE_DELAY` 50 ticks depois do começo da luta (depois da fala `boss_start`), `collapseBridge` pega os blocos na altura do piso, fora da plataforma, com lava embaixo. Eles caem 3 de cada vez como `FallingBlockEntity` (sem drop) e são apagados ao afundar na lava. `restoreBridge` os põe de volta no reset, no fim, no remove (destroy) e ao carregar. A lista vai salva no NBT (`Bridge`).
  - O conjunto estático `ACTIVE` guarda as lutas em andamento. `locks(level, player, pos)` vale quando o bloco está na área da luta ou o jogador está na arena (fora do criativo).
  - Detalhes: a barra de chefe fica vermelha na metade. `setQuiet` faz ela não atacar sozinha (usado na demo). Falas novas: `boss_bridge`, `boss_sweep`, `boss_pulse`, `boss_crit`.
- **`entity/SafFight`:**
  - Registra o pacote `Strike(entity, accuracy)` (cliente → servidor) e os eventos que cancelam `BreakEvent`, `EntityPlaceEvent` e balde (`RightClickBlock`/`RightClickItem`), com a mensagem `saf.otherside.locked`.
  - Registrado em `OtherSide`.
- **`SafEntity` (a de cima):** `watch()` vira até `WATCH_TURN` 50° do `restYaw` (salvo como `RestYaw`) e inclina para o visitante mais perto (até 24 blocos) enquanto ela está acordada. `SCREEN_HEIGHT` é o pivô da inclinação.
- **Cliente:**
  - **`client/SafFightClient`:**
    - Atacar a Saf tonta abre a barra (cancela o ataque normal); clicar de novo para o cursor. A barra cruza em 20 ticks e manda o `Strike`.
    - O HUD mostra o olho verde→amarelo→vermelho, o cursor, o dano (vermelho, dourado no crítico, "ERROU") e o corte, além da linha "Escudos dos servidores" embaixo da barra de chefe.
    - A tela treme com os lasers perto e com os golpes fortes (`ComputeCameraAngles`).
    - Partículas: fagulhas da tela, escudos (ciano) ou racks expostos (faíscas), feixe e anel.
    - A fala da Saf some enquanto a barra está aberta.
  - **`SafRenderer`:**
    - Rotação interpolada e inclinação (`xRot`) em volta de `SCREEN_HEIGHT`; flutua e balança lutando, treme e entorta tonta ou morrendo.
    - Os escudos (caixas ciano com uma faixa subindo), o feixe (desenhado com quads `RenderType.lightning`, com rastro; o `BeaconRenderer` deitado não aparecia) e os anéis são todos `RenderType.lightning`.
  - **`SafChat.drawPanel`:**
    - Painel vermelho quando ela está maligna, com letras tremendo.
    - O rosto se rasga em faixas quando ela falha ou sorri, com linhas de varredura e uma linha de luz descendo.
    - Medidor de sinal, cursor piscando, moldura pulsando enquanto digita e cantoneiras.
    - A saudação sobe deslizando (`greetingAge`).
- **Música:** `tools/make_boss_theme.py` ganhou o tema `saf_boss`, modo `ending`: a faixa toca até o fim e volta no "drop" em 26,73 s, uma batida (2,43 s) depois do último golpe em 264,94 s. Os arquivos são `sounds/music/saf_boss_intro.ogg` e `saf_boss_loop.ogg`, mais `music.saf_boss`, `OtherSide.SAF_BOSS_MUSIC` e `BossTheme.SAF_BOSS`.
- **Demo (`-PcutsceneDemo=saf`):**
  - Prints novas: `saf_boss_bridge`, `saf_boss_sweep`, `saf_boss_pulse`, `saf_boss_shields_down`, `saf_boss_bar` e `saf_boss_bar_hit`.
  - A arena aparece de frente pela porta.
  - Todas foram conferidas.
- **Testes (158/158):**
  - Atualizados:
    - `testSafCoreFight` (escudo segura; o laser derruba o escudo; barra: crítico 3×, uma por vez, multiplicador);
    - `testSafCastleBasementIsARoundArena` (porta de frente para o meio, ponte reta com lava embaixo).
  - Novos:
    - `testSafCoreDropsTheBridgeAndLocksBlocks`;
    - `testSafCoreAttacksTakeTurns`.
- **Não testado:** jogar a luta de verdade (dificuldade, pular o feixe e o anel, clicar na barra com o mouse); a casa nova num mundo gerado (só no molde de teste e na demo de magia).

Pedido de 2026-10-27 ("1.34.1", numerado 1.36.0: falas da Saf sem o papo de servidores e chamando o castelo de prédio de empresa; porta de vidro virada errado; arena redonda com lava no porão; a Saf instiga o jogador a descer para matá-lo e pegar os itens (só história); tirar o baú com magia e a casa abandonada voltar a nascer separada; luta de chefe no porão com a porta trancando; mecânica criativa de dano; laser do céu não muito forte; ao morrer ela só desliga e dropa um processador; usar as expressões novas do modelo; ela caçoa do jogador no começo da luta) **concluído**:
- **Expressões novas:** o usuário não salvou o `SafEntity.bbmodel` no Blockbench; as 3 texturas novas (`Safmalefica`, `SafmaleficaTalking1/2`) vieram do backup automático mais recente (`%APPDATA%\Blockbench\backups\backup_27.10.26_22.21_SafEntity.bbmodel`, comprimido com LZUTF8 "StorageBinaryString"; descompactado com um script próprio) e foram copiadas para `blockbench/saf.bbmodel`. `SafAssets` (lista `FACES`) gera `evil`, `evil_talk1`, `evil_talk2` (+ `_glow`).
- **Porta de vidro:** `GlassDoorBlock` não tinha `rotate`/`mirror`, então ficava com `facing=west` em qualquer rotação do prédio. Agora gira (e o espelho troca o `hinge`). `MonitorBlock` já herdava de `HorizontalDirectionalBlock`.
- **Falas (`entity/SafDialogue`, lang):** o prédio é a sede da "Synapse"; ela é a recepcionista virtual. Nós `who`, `creators`, `place`, `company`, `basement`, `why`, `bye`; saíram `servers`, `book`, `tests`. Mood novo `EVIL` (rosto maléfico; falando alterna `evil_talk1/2`). Falas da luta: `boss_start`, `boss_taunt1..4`, `boss_immune`, `boss_overload`, `boss_recover`, `boss_halfway`, `boss_player_died`, `boss_shutdown`.
- **`SafEntity`:**
  - Estados novos `STATE_DEAD` (salvo no NBT como `Dead`), `STATE_FIGHT`, `STATE_STUNNED`, `STATE_DYING`.
  - `say(node)`: dados sincronizados `SPEECH`/`SPEECH_COUNT`; o cliente (`SafChat`) mostra a fala no HUD para quem está na área quando o número muda.
  - `shutDown`: tela e monitores apagados para sempre; não acorda nem conversa.
  - A lógica de visitante foi para `serverTick` (o núcleo sobrescreve).
- **Chefe (`entity/SafCoreEntity`, tipo `saf_core`, MISC):**
  - Fica em `home` (o lugar dela no template), `HOVER` 10 acima do chão. Arena = círculo de raio 13,5 em volta; a luta começa com um jogador (sem `instabuild`) a até 11 blocos.
  - BOOTING (40) → FIGHT: fala `boss_start`, fecha as `saf_shutter` da área (busca por blocos na caixa da arena + 3), barra de chefe verde, tema do B-75 (`BossMusicController`; a música de jazz não toca em área de núcleo).
  - Laser (`fireAt`/`strike`): marca o chão por `LASER_WARNING` 30 ticks (anel de partículas + linha fina), cai por 10 ticks; 6 de dano em raio 1,5. Um a cada 55 ticks; com metade da vida, três (os outros dois a 3–6 blocos do alvo) a cada 65. Desenhado em `SafRenderer.renderLasers` com `BeaconRenderer.renderBeaconBeam` (lista sincronizada `LASERS` com a posição e o tempo de jogo de cada um).
  - **Mecânica de dano:** golpes em FIGHT não pegam (som de escudo). Um `strike` a até 2 blocos de um `server` o deixa `burnt` (`block/ServerBlock`, nova propriedade; volta em 400 ticks) → `OVERLOAD_DAMAGE` 30 e STUNNED 100 ticks: ela desce até 1 bloco do chão, e aí qualquer dano de entidade conta.
  - 300 de vida. Na morte: DYING 60 ticks (falha), depois `shutDown`, dropa `saf_processor` + 300 de XP, abre as comportas e desliga as Safs comuns a até 96 blocos. Não some.
  - Sem jogadores na arena por 100 ticks: reseta (vida cheia, comportas abertas, servidores religados). Ao carregar o chunk, abre as comportas.
- **Blocos/itens:** `block/SafShutterBlock` (`closed`; aberta é invisível e sem colisão; inquebrável; sem item), `item/SafProcessorItem` (troféu, brilho). Texturas em `SafAssets` (`server_burnt`, `saf_shutter`, `saf_processor`).
- **Arena (`AssetGenerator.buildSafBasement`):**
  - Círculo com centro (17, 22) do castelo, chão em y −22 (ficar em pé); plataforma de blackstone raio 10, fosso de lava (y −24) até 13,5, parede de tufo até 15,5 com pilastras iluminadas a cada 30°, teto em y −4.
  - 4 racks de 3 de altura em (±5, ±5); o núcleo em y −12.
  - Escada de 23 degraus num poço fechado (x 32–35), patamar em z 16–17, corredor para oeste com as comportas em x 30 e ponte sobre a lava.
- **Casa abandonada:** voltou ao worldgen (`structure`, `template_pool`, tag de bioma iguais aos de antes da 1.35.0). O `structure_set` tem salt próprio e `exclusion_zone` do `saf_castle` (4 chunks). O baú saiu do castelo.
- **Registros:** `OtherSide` (`SAF_CORE`, `SAF_SHUTTER`, `SAF_PROCESSOR` na aba, `SERVER` agora `ServerBlock`), renderer do núcleo, `Additions` (1.36.0), `tools/bestiary_texts.py` (processador; 1.36.0 de servidor, porta e livro; rodado).
- **Verificação no cliente:** `-PcutsceneDemo=saf` agora tira também `saf_boss_start` (fala + barra de chefe + rosto maléfico), `saf_boss_laser_marked`, `saf_boss_laser`, `saf_boss_stunned` (rack queimado, ela no chão, fala da sobrecarga) e `saf_boss_dead` (tela apagada, XP e processador). `saf_arena`/`saf_arena_floor` mostram a arena redonda.
- **Testes (156/156):**
  - `testSafCastleIsBuilt` (agora sem baú);
  - `testSafCastleBasementIsARoundArena`;
  - `testSafCastleAndTheAbandonedHouseGenerate`;
  - `testGlassDoorTurnsWithTheStructure`;
  - `testSafCoreFight`;
  - `testSafCoreLasersAndReset`.
- **Barra de progresso:** uma mensagem no meio do trabalho não zera mais a barra (`progress_hook.py`), e cada pedido novo abre a barra inteira mesmo se ela estava em pílula (`progress_overlay.pyw`).
- **Não testado:** a luta jogada de verdade (sobreviver aos lasers, equilíbrio da dificuldade); a arena num mundo gerado com rotação diferente de NONE.

Pedido de 2026-10-27 ("1.34.0", numerado 1.35.0: estrutura nova "Saf_Castle" a partir do `.nbt` do usuário, sem o concreto vermelho; feno vira servidores, cortadores de pedra viram monitores; Saf, uma IA com um monitor grande na entrada, que liga quando o jogador entra e conversa por um HUD; escada no buraco do canto levando a uma arena gigante no porão; porta de vidro automática de 3 blocos na entrada; o castelo substitui a casa abandonada; depois: "uma música quando o player entra", com o `Cozy Lounge Jazz.mp3`) **concluído**:
- **Estrutura (`AssetGenerator.buildSafCastle`):**
  - Lê `src/test/resources/structures/saf_castle.nbt` (cópia do save "Contrução", 37×15×46).
  - Tira o `red_concrete` (o terreno fica como está ali), troca `hay_block` por `otherside:server` e `stonecutter[facing=F]` por `otherside:monitor[facing=F,screen=off]`.
  - Põe a porta de vidro em (0, 1..3, 22/23), a Saf em `SAF_SPOT` (21,25; 2; 23) virada para oeste (yaw 90) e o baú com `chests/abandoned_house` (o Livro de Magia) em (5,1,14).
  - O `./gradlew generateAssets --args="<pasta> saf"` gera só o castelo; sem o `saf`, gera tudo, como antes.
- **Porão (`buildSafBasement`, template `saf_castle_basement`):** 37×26×46; a camada de cima é o chão do castelo (y 0 do castelo = y 25 do template).
  - Arena interna de x 2–34, z 2–43, y −24 a −4: paredes de pedra e quartzo com pilastras de tufo e lanternas, teto de andesito com lanternas, anel no chão e servidores em 3 cantos.
  - Luzes invisíveis (`light` 15) a cada 6 blocos, em duas alturas, para não nascer monstro.
  - A escada (25 degraus) começa em (33..34, 0, 40), no buraco embaixo da escada que sobe, e desce para o norte, colada na parede leste, com degraus invertidos por baixo e corrimão em x 32. O poço da escada é fechado com pedra.
- **Worldgen:**
  - `worldgen/structure/saf_castle.json` usa o `levelled_jigsaw` (raio 26, `max_rise` 10, `max_drop` 8, `beard_box`).
  - Spacing 28 / separation 10, mesma tag de bioma (`#minecraft:is_taiga`), renomeada para `has_structure/saf_castle`.
  - A casa abandonada saiu do worldgen. O template `abandoned_house`, o gerador dela e o GameTest dela ficaram (a `MagicDemo` usa).
- **`LevelledJigsawStructure`:** campos opcionais `basement` (template) e `basement_depth`.
  - No `afterPlace`, depois de encher os buracos, `placeBasement` põe o template `depth` blocos abaixo de cada `PoolElementStructurePiece`, com a mesma rotação e pivô 0 (fica alinhado), cortado no `chunkBox`.
  - O porão fica fora da adaptação de terreno: se fizesse parte do template, o `beard_box` cavaria uma cratera de 25 blocos em volta.
- **Blocos:**
  - `server`: cubo, luz 4, textura animada de 4 quadros.
  - `block/MonitorBlock`: `facing` + `screen` (off/desktop/saf), luz 7 quando ligado; o clique direito troca a tela. Modelos a partir de `blockbench/saf_monitor.bbmodel` (UV em 64 px ÷ 4).
  - `block/GlassDoorBlock` + `GlassDoorBlockEntity`:
    - propriedades `part` 0–2, `open`, `hinge` (LEFT desliza para `facing.getClockWise()`);
    - o block entity fica só no `part` 0 e, a cada 4 ticks, abre a porta se houver jogador a até 2,5 blocos;
    - quebrar uma parte some com as outras (`updateShape`), com um só drop;
    - modelos `glass_door_N[_open_left|_right]` com `render_type` translúcido.
- **Saf (`entity/SafEntity`, `MobCategory.MISC`, 2,6×3,0):**
  - Estados sincronizados `STATE` (OFF/BOOTING/ON), `TALKING` (ticks) e `AREA_MIN/MAX`.
  - A área é a caixa da peça do castelo (`getStructureWithPieceAt` com `HolderSet.direct`); fora de um castelo, ±20 blocos em volta dela. É salva no NBT; `setArea` serve aos testes.
  - A cada 5 ticks procura jogadores na área:
    - o primeiro liga a Saf (`BOOT_TICKS` 40);
    - quem chega depois ganha um cumprimento (`TALKING` 100).
    - Sem ninguém por `SLEEP_AFTER` 200 ticks, ela dorme.
  - Ao ligar, troca os monitores da área que não estão em `desktop` para `saf`; ao dormir (ou ser removida), volta esses para `off`.
  - Não leva dano; o golpe de um jogador no criativo a remove.
  - O clique direito chama `SafEntity.openChat` (definido pelo cliente).
- **Cliente:**
  - `SafModel` (5 cubos do `blockbench/saf.bbmodel`, 128×128) e `SafRenderer` (escala 1,5):
    - uma textura por rosto em `textures/entity/saf/` (idle, happy, talk1/2, glitch1/2, scary1/2, off);
    - uma camada `eyes` com `_glow` só nos pixels coloridos da tela.
  - `SafChat`:
    - máquina de escrever (2 letras por tick, bipe `note_block.bit`);
    - cumprimento como HUD (camada `saf_greeting`, acima do chat) quando o jogador entra na área: `greeting` na primeira vez da sessão, `welcome_back` depois.
  - `SafChatScreen`: painel com o rosto, a fala e as respostas (clique ou números; espaço pula a digitação); não pausa nem escurece o jogo.
  - Árvore de falas em `entity/SafDialogue`, com chaves `saf.otherside.*`.
  - Música: `client/sound/SafMusic` toca `music.saf_castle` em loop no canal de música enquanto o jogador está numa área de Saf, com fade, segurando a música do jogo. Cede ao tema de chefe (`BossMusicController.isPlaying()`).
- **Assets:**
  - `src/test/java/.../tools/SafAssets.java` (só JDK; rodar com o `java` 21, porque o do PATH é o 8) extrai os rostos e as telas dos `.bbmodel` e pinta a tela brilhante, o servidor e a porta.
  - A música é `sounds/music/saf_castle.ogg` (convertida do mp3 do usuário com o ffmpeg do `imageio-ffmpeg`, q3, 3:37, 2,9 MB).
- **Registros:**
  - `OtherSide`:
    - `SERVER`, `MONITOR`, `GLASS_DOOR` (com itens);
    - `BLOCK_ENTITIES` (novo `DeferredRegister`) com `GLASS_DOOR_ENTITY`;
    - `SAF` e `SAF_CASTLE_MUSIC`.
  - Também: `Additions` (1.35.0), `tools/bestiary_texts.py` (3 itens e a 1.35.0 do Livro de Magia, rodado), lang e a tag `mineable/pickaxe`.
- **Verificação no cliente:**
  - `-PcutsceneDemo=saf` (`SafDemo`) tira `saf_outside`, `saf_door_open`, `saf_booting`, `saf_greeting`, `saf_chat`, `saf_chat_scary`, `saf_servers`, `saf_monitors`, `saf_hole`, `saf_arena` e `saf_arena_floor`.
  - `-PcutsceneDemo=saf_world` acha um castelo gerado de verdade e confere:
    - a Saf presente;
    - o degrau e o centro do chão da arena nos lugares certos;
    - uma rodada com rotação NONE.
- **Testes (153/153, três rodadas):**
  - `testSafCastleIsBuilt`;
  - `testSafCastleBasementStairsReachTheArena`;
  - `testSafCastleReplacesTheAbandonedHouse`;
  - `testSafWakesForVisitors`;
  - `testGlassDoorOpensForPlayers`;
  - `testSafDialogueIsComplete`.

Pedido de 2026-10-22 ("1.33.2", numerado 1.34.0: chefe novo "Little Angel" com o Gabriel de ULTRAKILL como referência; segunda fase no céu com habilidades novas; ele rouba a Espada Ancestral equipada; 900 de vida; depois: "refaça o modelo, maior e mais ameaçador, batalha épica") **concluído**:
- **Entidade (`entity/LittleAngelEntity`):**
  - `Monster` voador, 900 de vida, `sized(1.6, 4.8)`.
  - A IA fica em `customServerAiStep`, com estados sincronizados (`STATE`, `SKY`, `STOLEN` = a pilha roubada, `THROWN` = posição da espada no ar).
  - Chamado por `summon(level, at, caller)`: nasce 26 blocos acima do chão e desce (`STATE_DESCENDING`, 60 ticks). A cutscene dispara nesse estado (`BossCutscene.scan`, `CutsceneKind.LITTLE_ANGEL`, `BossIntro.LITTLE_ANGEL_TICKS`).
  - **Fase 1:** `SLASH` (dois cortes), `TELEPORT` (some e reaparece atrás), `SPEARS` (lanças em leque, lista `bolts`), `SWORD_THROW` (vai e volta).
  - **`STEAL`:** se o alvo tem a espada (`carriesAncientSword`: slot `Accessories.BLADE` ou uma das mãos), ele mergulha e chama `steal`. A pilha fica em `stolen` (salva no NBT) e na mão esquerda; a chance de drop dela é 0. `returnStolen` devolve a espada ao inventário do dono (ou a deixa cair).
  - **No chão ele não morre:** o `hurt` limita o dano a metade da vida mais 1. Com vida ≤ 50%, o estado `ASCEND` (100 ticks) começa:
    - agarra o alvo e todos num raio de 24 (`captives`, com as posições de origem);
    - sobe, e no tick 80 `buildSkyArena` faz um disco de raio 14 de `heavenly_cloud` (só onde há ar), em chão + 100, limitado à altura máxima − 12.
  - **Fase 2:** `SPEAR_RAIN` (`strikes`), `JUDGMENT` (2 feixes girando na altura dos pés; pular desvia), `HALO_BURST` (anel que se expande), `FEATHERS`.
  - `catchFallers` põe de volta quem cai mais de 10 blocos abaixo das nuvens, com 4 de dano.
  - **`releaseAll`** (roda uma vez: na morte, ao ir embora com `LEAVING` depois de 300 ticks sem alvo, ou num `remove` que destrói):
    - devolve os jogadores à origem e traz os itens e o XP das nuvens;
    - apaga as nuvens e devolve a espada.
    - O loot e 600 de XP caem na origem do alvo atual (`lastLanding`).
  - **Épico:**
    - `setPlayBossMusic(true)` (música de chefe do jogo);
    - raios só visuais (`thunder`) ao pousar, ao subir, a cada 90 ticks em volta das nuvens e na morte;
    - rugido do dragão;
    - névoa (`setCreateWorldFog`) na fase do céu.
  - O alvo é checado por `getAbilities().instabuild` e não por `isCreative()`. **Cuidado:** o jogador falso do GameTest sempre diz `isCreative() == true`.
- **Bloco `block/HeavenlyCloudBlock`:**
  - Inquebrável, não dropa nada, luz 10, propriedade `rim` (borda dourada). Não tem item.
  - Se não houver um Little Angel a até 48 blocos, some sozinho por random tick, com chance de 1 em 4.
- **Item `item/CelestialFeatherItem`:** precisa de céu aberto (`canSeeSky`) e de nenhum anjo a até 128 blocos. Receita `recipe/celestial_feather.json` (GSG / GFG / _D_).
- **Visual:**
  - `client/model/LittleAngelModel`, textura 128×256, `ArmedModel` para a espada roubada (`ItemInHandLayer`).
  - Auréola e asas são planos só de brilho, transparentes na textura principal.
  - Renderizador `LittleAngelRenderer`: escala 1,6, camada de brilho `eyes`, mais clara no céu, e a espada arremessada girando (o item roubado ou a peça do modelo).
  - Texturas, ícones e título da cutscene gerados por `src/test/java/.../tools/LittleAngelAssets.java`, rodado com `java <arquivo> .` (só JDK). Ele imprime os `texOffs`.
- **Registros:**
  - `OtherSide`: `LITTLE_ANGEL`, ovo, `CELESTIAL_FEATHER`, `HEAVENLY_CLOUD`, atributos e aba criativa.
  - `Bestiary.BOSSES`, `MagicPower` (240), `Additions` (1.34.0), `tools/bestiary_texts.py` (rodado) e lang.
  - Não é missão: não tem estrutura.
- **Demos:**
  - `-PcutsceneDemo=angel` (`AngelDemo`): fotos de frente, de lado e de costas, com a espada roubada, no céu, na morte e na volta.
  - `-PcutsceneDemo=angel_intro`: cutscene.
- **Testes (147/147, várias rodadas):**
  - `testLittleAngelHalfOnTheGround`;
  - `testLittleAngelStealsAndReturnsTheSword`;
  - `testLittleAngelCarriesTheFightToTheSky`;
  - `testLittleAngelSpearsHit` (usa um husk: o jogador recém-criado é invulnerável por 60 ticks).

Pedido de 2026-10-21 ("1.33.2": o terreno se adapta à estrutura da Espada Ancestral; renomear a estrutura para `ancestral_sword`) **concluído**:
- **Renome:** `stone_temple` → `ancestral_sword` em `structure/*.nbt`, `worldgen/structure`, `structure_set`, `template_pool`, tag `has_structure`, `gameteststructures/*.snbt`, `AssetGenerator.TEMPLE_STRUCTURE`, `Missions`, `ArenaDemo` e no template do GameTest. O loot continua `chests/stone_temple`, para baús ainda fechados de mundos antigos não ficarem vazios.
- **Novo tipo `otherside:levelled_jigsaw` (`worldgen/LevelledJigsawStructure`):**
  - Usa um `JigsawStructure` montado em y 0 e depois move as peças.
  - Mede o chão de verdade (`getBaseColumn`, como o `SunkenJigsawStructure`) no meio e em 3 anéis de 16 pontos até `radius` 30.
  - O piso (camada de baixo do template) fica em mediana − 1, então o topo do piso fica na altura mediana do chão.
  - `groundFor` recusa o lugar se o meio for água, se mais de 25% dos pontos forem água, ou se algum ponto passar de mediana + `max_rise` 14 ou ficar abaixo de mediana − `max_drop` 10.
  - O `afterPlace` (como na mansão) enche com terra (3 primeiros) e pedra cada coluna do piso que ainda esteja sobre ar ou líquido.
  - O `terrain_adaptation` passou de `beard_thin` para `beard_box`, que corta e preenche a caixa inteira mais 12 blocos em rampa.
- **Cuidado:** `StructureStart.getBoundingBox()` vem inflado em 12 blocos quando há adaptação de terreno. Para a caixa real, use as peças.
- **Verificação:** ferramenta nova `client/cutscene/ArenaProbe` (`./gradlew runClient -ParenaProbe`), no mundo `ArenaProbe`, uma cópia do "New World" sem `region/`, `entities/`, `poi/`, `DIM*` e `data/`. Recrie a cópia antes de cada rodada.
  - Mede 8 arenas: colunas do piso sem chão embaixo, altura do chão a r 33 e r 40, e tira 5 fotos.
  - Antes: 5 de 8 com problema (até 294 colunas sobre buraco, queda de 36 na borda).
  - Depois: nenhuma coluna sobre buraco; borda entre −8 e +1.
  - Em planície nevada a neve cobre o piso, como já acontecia antes.
- **Testes:** `testAncestralSwordArenaFitsTheGround` (tipo, `BEARD_BOX`, mediana e recusas). Resultado: 143/143 GameTests, duas vezes.

Pedido de 2026-10-21 ("1.33.1": "Countdown maior pra Espada ancestral" — o usuário esclareceu que é o chefe, não o pet) **concluído**:
- `AncientBladeEntity`: as recargas viraram constantes públicas.
  - `ATTACK_COOLDOWN` 70 (era 40) e `ENRAGED_ATTACK_COOLDOWN` 40 (era 22), usadas em `chooseAttack`.
  - `RAIN_COOLDOWN` 400 (era 240) e `ENRAGED_RAIN_COOLDOWN` 280 (era 160), usadas em `tickRain`.
  - As esperas curtas depois do despertar (20) e da fúria (10) não mudaram.
- Primeiro mexi por engano no pet (`BladeFamiliarEntity`); isso foi desfeito e o pet está igual à 1.33.0.
- Histórico 1.33.1 da Lâmina no bestiário (`tools/bestiary_texts.py`, rodado).
- Testes: 142/142 GameTests, duas vezes; nenhum teste novo.

Pedido de 2026-10-21 ("1.33.0": mudar a arena da Lâmina Ancestral para a estrutura do usuário; partículas e efeitos azuis girando em volta dela; correção dos blocos da estrutura balançando como planta) **concluído**:
- **Balanço das plantas (`client/PlantSway.bend` para o Sodium e `resourcepacks/plant_sway/.../rendertype_cutout.vsh`):**
  - Causa: o critério só exigia um vértice no topo do bloco e fora das bordas. O poste do `deepslate_brick_wall` (x/z 0,25–0,75, topo em y inteiro) passava; no Sodium o patch vale para todos os passes, inclusive o sólido.
  - Agora também precisa estar numa diagonal do bloco, perto de um canto: `d = abs(fract(xz) - 0.5)`, `d.x > 0.3 && abs(d.x - d.y) < 0.06`. Os planos do modelo `cross` têm os cantos em 0,05/0,95.
  - Verificado com Sodium 0.8.13 e vento forçado: duas fotos do poste com velas, 7 ticks entre elas, ficaram iguais (`arena_wall_a/_b`).
- **Arena (`AssetGenerator.buildTemple`):**
  - Lê `src/test/resources/structures/ancestral_prison.nbt` (cópia de `F:\Modssets\Estruturas`, 63×8×63, DataVersion 3955). O nome continua `stone_temple`: worldgen, missão e loot não mudam.
  - Só entram as colunas com chão em y 0. O ar fora do círculo fica de fora, para não cortar o terreno em volta.
  - Altura `TEMPLE_HEIGHT` 16, com ar sobre o chão: limpa árvores e deixa a lâmina voar. Com 8 de altura, o teto de barreira do GameTest a prendia.
  - `BLADE_SPOT` (31,5; 2; 31,5) é o topo do altar. `lectern` da crônica em (31,1,25) virado ao norte; baús com `chests/stone_temple` em (29,1,26) e (33,1,26).
  - `TEMPLE_X/Y/Z` e os helpers do templo antigo foram removidos.
- **Centro da arena no cliente:**
  - `AncientBladeEntity` ganhou o dado sincronizado `HOME` (`OPTIONAL_BLOCK_POS`), escrito a cada `customServerAiStep`.
  - `getArenaCenter()` devolve esse valor, ou a posição da lâmina se ela está cravada e o servidor ainda não mandou nada.
- **Efeito (`client/BladeArena`):**
  - A cada tick pega as lâminas a até 96 blocos. `power` vai a 1 com ela acordada (passo 0,02/tick); o ângulo gira `0,006 + 0,016·power` rad/tick.
  - Desenho em `AFTER_PARTICLES` com `RenderType.lightning()`, usando `CataclysmRenderer.ring/quad/v` (agora `public`):
    - anéis no chão (borda 29,5; 18 traços em 27,5; 12 traços em 20 girando ao contrário; altar 3,6);
    - 3 cortinas de 0,9 rad na borda, com altura 2,5 + 2·power, sumindo nas pontas e no alto.
  - Partículas `Mote`:
    - `TextureSheetParticle` que orbita um centro, com sprites do atlas de partículas (`soul_fire_flame`, `glitter_N`) pegos pelo `TextureManager`; o `ModelManager` não tem esse atlas.
    - 4 + 4·power por tick × `amount`: 70% entre 26,5 e 30 de raio, 30% entre 17 e 22. Mais uma espiral subindo em volta do altar.
    - `amount` = max(0,4; nível das Configurações de Partículas) × partículas do jogo (Mínimo zera).
- **Bestiário:** histórico 1.33.0 da Lâmina Ancestral em `tools/bestiary_texts.py` (rodado).
- **Testes:** `testTempleBladeAwakensWhenPulled` agora confere:
  - a lâmina no meio do altar, em (31,3,31): as coordenadas do GameTest ficam 1 acima das do template;
  - o centro da arena sincronizado e parado no altar enquanto ela voa.
  - O `ModUnitTest` do templo continua valendo (baús, atril, tijolos). Resultado: 142/142 GameTests, duas vezes.
- **Demo `-PcutsceneDemo=arena` (nova, `ArenaDemo`):**
  - Põe o template ao lado do jogador, à noite, e apaga lâminas de rodadas anteriores (acordadas, elas cortam o voo).
  - Tira `arena_overview`, `arena_dais`, `arena_wall_a/_b` (vento forçado) e, depois da cutscene e já espectador, `arena_awake`.
  - Rodada sem e com Sodium.

Pedido de 2026-10-19 ("1.32.5", numerado 1.32.6: configuração de tamanho e distância do menu de seleção de magia (Alt), no menu de configurações do mod) **concluído**:
- `client/ParticleSettings` (config de cliente `otherside-client.toml`) ganhou `spellMenuScale` (0,5–2,0, padrão 1) e `spellMenuDistance` (0,8–4,0, padrão `SpellMenu.DISTANCE` 1,6), com `menuScale()`/`menuDistance()`. Aparecem sozinhas na `ConfigurationScreen` do NeoForge (Mods → Config), com nomes e dicas em `options.otherside.spell_menu_*`.
- `SpellMenu`: sobrecargas `center(eye, yaw, distance)` e `slotAt(eye, look, yaw, layout, distance, scale)` (o ponto mirado é dividido pela escala). As antigas usam os valores padrão (os GameTests não mudam).
- `SpellMenuRenderer`: centro na distância configurada, `pose.scale(-size, size, size)`, origem das cartas no peito corrigida pela escala; `pointed` usa os mesmos valores.
- Sem GameTests rodados nesta versão (pedido do usuário, para economizar); só compilado.

Pedido de 2026-10-19 ("1.32.5": Magia Utilitária Avançada de construção com animação dos blocos; Magia Avançada de Grimório de meteoro; mana máxima 3000; mana recarrega mais rápido com a prática) **concluído**:
- **Mana (`MagicData`):**
  - `MAX_MAX_MANA` 3000.
  - `regenPerTick()` = fórmula antiga × `regenBoost(practiceLevel())`, com `regenBoost(l) = 1 + sqrt(l)/25` (×1,4 em 100, ×2,3 em 1000, ×5 em 10000).
  - Uma barra de 3000 sem prática enche em uns 150 s.
  - A F6 mostra "Recarga da mana ×N pela Prática de Magia" embaixo da barra (`screen.otherside.magic.regen`).
- **Meteoro (`Spell.METEOR`, `magic/Meteor`):**
  - Enum: ordinal 13, bloco de magma, 300 de mana, recarga 1200, XP 400, Prática 150, pai FROST, árvore (−5,2; 1,3), `GRIMOIRE_ADVANCED`. `power` = dano 40/50/60 (× Grimório).
  - `cast` mira com clip até `RANGE` 64 mais queda até o chão; `castAt(player, level, at)` serve aos testes e à demo.
  - `Falling` sai de `at + away×35 + lado×12 + 75 para cima` (tamanho 4; os pequenos 1,8) e cai em `FALL` (40 ticks).
  - `smaller(level)` = 0/2/4 meteoros pequenos, a 7–15 blocos, 8+ ticks depois (dano ×0,4, explosão 3).
  - `impact`: dano com queda até a borda, fogo e empurrão; `world.explode` com `Cataclysm.sparing(caster)` (extraído do Cataclismo), potência `blast` 7/8/9.
  - `meteorite`: desce até o fundo e põe um caroço de magma com pedra-negra e basalto (o grande) ou um magma (o pequeno), só em bloco substituível.
  - `Shown(from, to, size, fall)` vai para quem está a até 256 blocos.
  - Cliente `client/magic/MeteorRenderer`:
    - Bloco de magma girando (`renderSingleBlock`, luz cheia) e bola de fogo de 3 discos virados para a câmera.
    - Cauda com 2 fitas cruzadas ao longo da direção, anel vermelho no alvo que se fecha, anel de choque no impacto.
    - Partículas de chama, fumaça e lava; tremor de câmera.
- **Construção (`Spell.BUILD`, `magic/Building`):**
  - Enum: ordinal 14, tijolos, 30 de mana, recarga 40, XP 120, Prática 60, pai TRANSFER, árvore (0; 3,8). Grupo novo `SpellGroup.UTILITY_ADVANCED` (moldura 0xFF1F8A8A, `advanced()`). `power` = tamanho 5/7/9, sem bônus do Grimório (`boosted`).
  - Formas `Shape` WALL/FLOOR/BRIDGE/STAIRS, guardadas por UUID em `SHAPES` (não salvas). Em `Magic.cast`, agachado chama `Building.cycle` antes da recarga (de graça).
  - `blocks(player)`: mão principal, mão secundária ou o primeiro bloco da barra. `buildable` recusa `EntityBlock`, `DOUBLE_BLOCK_HALF` e `BED_PART`.
  - `plan(player, shape, size)`, na ordem de construção:
    - Parede/piso: no `relative(face)` do bloco mirado (clip `OUTLINE` até 24). A parede vai de baixo para cima; o piso, do meio para fora.
    - Ponte: na camada sob os pés, `size × 3` à frente, 3 de largura.
    - Escada: degrau `i` em `pés + frente(i+1) + i para cima`, 3 de largura. `StairBlock` recebe `FACING` = frente.
  - `build`:
    - Filtra por `mayBuild`, `mayInteract` e `free` (dentro do mundo, carregado, substituível, `canSurvive`, `isUnobstructed`) e corta no que o inventário tem.
    - Tira os blocos (`take`: primeiro a pilha usada, depois o resto) e agenda `Pending` em `now + i/perTick + flightTicks`.
    - Retorna quantos foram; 0 não gasta.
  - `onServerTick`: coloca o bloco com som e partículas; se não couber mais, devolve o item ao dono (ou dropa).
  - `perTick` = ⌈n/30⌉; `flightTicks` = 0,8 × distância, entre 6 e 20.
  - `Built(from, stateId, positions, perTick)` vai para quem está a até 96 blocos.
  - Cliente `client/magic/BuildRenderer`: o bloco sai pequeno (0,3) e girando, em arco (altura 1 + 0,15 × distância), cresce até 1 e para de girar ao chegar. Continua desenhado até o bloco real aparecer (no máximo 10 ticks).
  - O menu Alt continua com 3 fileiras: comuns 4+2, Grimório 3+3, utilitárias 2+1.
- **Lang:** magias, grupo, formas e mensagens (`message.otherside.build.*`) em pt-BR e inglês. Histórico 1.32.5 do Livro de Magia e do Grimório em `tools/bestiary_texts.py`.
- **Demo `spells`:** depois da cratera do Julgamento, o jogador desce, um Meteoro nível 3 cai 35 blocos à frente, visto de 10 blocos acima das árvores (`spells_meteor_falling/_impact/_small/_crater`) e a Construção nível 2 ergue uma parede de tijolos 7 blocos à frente (`spells_build_flying/_wall`). Termina no tick 562.
- **Testes:**
  - `testManaGrowsTo1000` virou `testManaGrowsTo3000`.
  - Novos: `testPracticeRefillsMana`, `testMeteor` (batch próprio "meteor") e `testBuilding` (parede 5×5, troca de forma agachado, sem bloco não lança, ponte que acaba os blocos).
  - `testSpellMenu` aceita o grupo novo na fileira de baixo.
  - 142/142.

Pedido de 2026-10-19 ("1.32.4": magias separadas no menu; Magia Avançada de Grimório segurada com pentagramas amarelos e laser de 100×100 blocos; descrição avançada do bestiário só depois de matar; manequim que mostra o dano; Transferência de Itens de baú para baú com animação) **concluído**:
- **Julgamento Celestial (`Spell.JUDGMENT`, `magic/Judgment`):**
  - Fim do enum (ordinal 12): farol, 800 de mana, recarga 3600, XP 1000, Prática 300, pai CATACLYSM, árvore (−7; −1,3), `GRIMOIRE_ADVANCED`. `power` = dano 60/80/100 (× Grimório).
  - `Spell.held()`: só ele. No cliente, V com ele escolhido manda `CAST` e marca `holding`; ao soltar (ou abrir uma tela) manda `Action.RELEASE` (4).
  - `Magic.cast` faz as checagens de sempre e chama `Judgment.start` sem gastar nada. A parte do gasto saiu para `Magic.finish(player, spell, hit)` (mana, XP, Grimório, recargas, `castMotion`, sync), chamada por `Judgment.fire`.
  - `Judgment`:
    - `CHARGING` por UUID (dimensão, alvo de `aim`: clip até 96 + queda até o chão, início, nível, raio). `release` antes de `CHARGE` (60 ticks) desfaz.
    - Morte, espectador, outra dimensão ou sem Grimório também desfazem.
    - Em 60 ticks, `fire`: sem mana, desfaz; senão `finish`, e o `Strike` cai em `FALL` (12).
    - `impact`: dano com queda até a borda, fogo, empurrão; o lançador ganha Queda Lenta 10 s. Partículas e sons de alcance longo.
    - `Crater`: colunas (dx, dz) do raio, ordenadas pela distância, `CARVE_TICKS` (30) ticks para cavar todas.
      - `inCrater`: elipsoide, `DEPTH` 20 para baixo e `HEIGHT` 32 para cima, mais rasa na borda; borda irregular (seno do ângulo).
      - `setBlock` AIR com `UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE`. Pula blocos com `destroySpeed < 0` ou block entity, sem drops.
      - O fundo de cada coluna vira pedra-negra (25%), magma (8%) e às vezes fogo.
    - `RADIUS` 50 (100×100). `start(player, level, radius)`/`startAt` aceitam outro raio (testes e demo).
    - `Shown(entity, phase START/CANCEL/FIRE, x, y, z, ticks, radius)` vai para quem está a até 320 blocos.
  - Cliente `client/magic/JudgmentRenderer`:
    - Três pentagramas deitados no céu (`SKY` 28 + 0/14/28 blocos; raios 10/14/18 × raio/50), abrindo um após o outro e girando em sentidos opostos, mais uma linha de luz até o alvo.
    - Ao disparar: coluna de 8 faces descendo do pentagrama mais alto, que engrossa no impacto; disco de flash do tamanho da cratera; anel de choque até a borda em `CARVE_TICKS`; tremor de câmera.
    - Usa os helpers de `CataclysmRenderer` (agora package-private).
  - `CastAnimation.channel(entity, spell, on)`: dois braços erguidos o tempo todo enquanto carrega, com faíscas (`sparks`, extraído), e a mão avançada em primeira pessoa.
- **Menu Alt por grupo (`SpellMenu.layout`):**
  - `SpellMenu.ordered` ordena por grupo e depois pelo ordinal (o servidor em `spells` e o cliente em `openOwn`).
  - `layout(int[] spells)` devolve `Layout(count, rows, x[], y[], along[], row[], labels)`:
    - Cada grupo vira um bloco (dividido só se tiver mais de `PER_ROW`), e os blocos enchem fileiras de até 6 cartas, sem dividir grupo.
    - `GROUP_GAP` 0,16 entre grupos e `LABEL` 0,06 de espaço para o nome; `PITCH` = `CARD_H + ROW_GAP + LABEL`.
    - `top()`/`bottom()` do layout.
  - `slotAt`, `slotPos`, `cardYaw` e `cardPitch` recebem o `Layout` (as versões com `count` saíram). O `SpellMenuRenderer` guarda o layout no `Menu` e desenha o nome de cada grupo (`Label`) na cor da moldura clareada, dos dois lados.
  - Com as 13 magias: comuns (4+2) em cima, Grimório (3+2) no meio, utilitárias (2) embaixo.
- **Transferência de baú para baú (`UtilitySpells`):**
  - `aimTransfer(player, level)`, chamado em `Magic.cast` antes da recarga (de graça):
    - agachado: desmarca;
    - sem recipiente: avisa;
    - sem marca válida (outra dimensão, descarregado, sem handler, a mais de `LINK` 64 blocos): marca e faz `castMotion`;
    - no marcado (ou na outra metade do baú duplo, `same`): desmarca;
    - senão devolve o alvo.
  - `transfer(player, target)` move de slot em slot (`extractItem` simulado → `insertItemStacked` simulado → real; o que sobrar volta). Retorna quantos foram; 0 não gasta e mantém a marca.
  - `take`/`store` (para o inventário) saíram.
  - Tampas: `lid` usa `blockEvent(pos, bloco, 1, n)` para baú (as duas metades do duplo) e caixa de shulker (respeita `ChestBlockEntity.getOpenCount`), e `BarrelBlock.OPEN` para barril, com som.
    - Agenda em `LIDS`: a origem abre já e fecha no fim; o destino abre na chegada e fecha depois. `onServerTick` registrado no `Magic`.
  - `Moved(from, to, items, fly)` (codec com `ByteBufCodecs.registry(ITEM)`, até 16 itens, um por slot). `flightTicks` = 12 + 0,6 × distância (até 40).
  - Cliente `client/magic/TransferRenderer`: cada item sai a cada 2 ticks, em arco (altura 1 + 0,18 × distância), girando, crescendo e encolhendo nas pontas, com rastro dourado.
  - `Magic.castMotion` virou package-private.
- **Manequim de Treino (`entity/TrainingDummyEntity`, `item/TrainingDummyItem`):**
  - Entidade `LivingEntity` `MISC` 0,8×2,0, imune a fogo, vida 1024, resistência a empurrão 1, sem empurrar nem ser empurrado, sem poções.
    - `actuallyHurt` mede `vida antes − depois` e devolve a vida cheia. Afogamento e sufocamento são ignorados; `BYPASSES_INVULNERABILITY` (/kill, void) remove.
    - Golpe direto de jogador agachado: `breakApart` (dropa o item fora do criativo, partículas de feno, som de suporte de armadura).
    - Rodada: o total zera após `ROUND` (100) ticks sem golpe. `perSecond` = total / max(1 s, duração).
    - `Hit(entity, amount, byPlayer)` vai para quem acompanha a entidade. Quem bateu recebe na action bar "Dano · Total · por segundo".
  - Cliente:
    - `client/DamageNumbers`: números virados para a câmera (como nome), pulando para cima e para o lado, 1,1 s, cor e tamanho pelo dano.
    - `TrainingDummyModel`: base, poste, corpo com alvo, braços de palha e cabeça de saco; o corpo balança com o `hurtTime`.
    - `TrainingDummyRenderer` (`LivingEntityRenderer`).
  - O item coloca como o suporte de armadura (virado para o jogador, ângulos de 45°). Receita `training_dummy.json` (lã, fardo de feno, gravetos), aba do criativo depois do Gancho.
  - Texturas geradas pelo `AssetGenerator.generateDummyTextures` (entidade 64×64 e ícone 16×16). `Additions` 1.32.4, e "Sobre" e histórico no `bestiary_texts.py`.
- **Bestiário:**
  - `Bestiary.detailed(kills, id)`: só com pelo menos uma vitória.
  - No `MagicScreen.renderDetail`, uma criatura não derrotada mostra só tipo e "Visto"; no lugar do Sobre e do histórico aparece `screen.otherside.magic.locked`. Os itens não mudam.
- **Testes:**
  - Novos: `testJudgment` (batch próprio; cratera de raio 4 por `Judgment.start`; o lançamento real é solto no mesmo tick para nunca cair a cratera de 50), `testJudgmentCrater`, `testTrainingDummy`, `testBestiaryNeedsAKill`.
  - `testTransferSpell` (baú → barril, marcar/desmarcar, nada a mover) e `testSpellMenu` (grupos, nomes, 3 fileiras com todas as magias) foram reescritos.
  - Total: 139, todos passando.
- **Demo `spells`:**
  - Prática 300 (para o Julgamento).
  - Novas cenas: `spells_dummy_hits` e `spells_transfer_flying`/`_landing` (primeira pessoa, de dia, virado para trás, longe do fogo do Cataclismo), `spells_judgment_charging`/`_laser`/`_impact`/`_wave`/`_crater` (voando 30 blocos acima).
  - O Julgamento cai 70 blocos à frente e a cratera fica no mundo de testes.
- **Não testado:**
  - o Julgamento segurado de verdade pela tecla (no jogo, a demo chama `startAt` direto);
  - dois jogadores (os números do manequim e os braços erguidos vistos por outro);
  - o desempenho da cratera de 100×100 num mundo cheio de construções.

Pedido de 2026-10-19 ("1.32.3": animação de lançar magia; grupo de magias utilitárias com transferência de itens e voo; chefes cortam voo; magias inusáveis fora do menu Alt; bug das cartas; espaço entre as cartas; painel do Raio X transparente; mobs comuns com prática 0–20) **concluído**:
- **Bug das cartas (causas):**
  - **F6:** as cartas inclinam em 3D (`drawCard`: tilt Y/X). Com o z perto de 0, a metade que ia para trás ficava atrás do fundo da página no depth buffer (desenhado antes, em z 0) e era cortada; parecia uma moldura deslocada. `drawCard` agora usa z base 120 (300 quando sob o mouse).
  - **Alt:** no mundo, texto e ícones são de outros render types e saem do buffer depois dos retângulos (`textBackground`). Por isso a camada escura das cartas indisponíveis (camada 12) e a da recarga (camada 10) escondiam nome, texto e ícone pelo depth.
    - Agora não há nada por cima: `SpellCard.Dimmed` escurece as cores da carta.
    - A sombra da recarga ficou na camada 7, embaixo do ícone (camada 8).
    - `Canvas.item` ganhou `bright`: no `World` vira a luz do item (`LightTexture.pack`), no `Gui` vira `setShaderColor`.
  - **Alt (primeira pessoa):** o Grimório que orbita o dono (`GrimoireRenderer`, fantasma em primeira pessoa) passava na frente das cartas, provavelmente a "carta marrom em branco" da imagem do usuário. Ele não é desenhado para o dono em primeira pessoa enquanto `SpellMenuRenderer.ownOpen()`.
  - Isolado na demo: com a luz cheia no item, a forma translúcida continuava e mudava de lugar; era o livro, não a carta.
- **Mão de cartas (`SpellMenu`):**
  - Constantes: `CARD_H` 0,42, `GAP` 0,05 entre cartas, `ROW_GAP` 0,07, `PER_ROW` 6, `CURVE` 0,03, `LIFT` 0,06.
  - `rows`/`perRow` deixam as fileiras o mais iguais possível (7 → 4+3, 12 → 6+6), com `row`, `along`, `cardX` e `cardY` (a primeira fileira em cima), `top`/`bottom` e `cardPitch` pelo `cardY`.
  - `slotAt` escolhe a carta mais próxima: área de meia largura mais meio espaço de cada lado, de meia fileira abaixo até `H/2+LIFT` acima.
  - `SPREAD` e `step` saíram. As cartas saem do peito a 0,8 bloco do olho, não mais 0,35.
- **Magias inusáveis fora do Alt:**
  - `Magic.canUse(player, spell)` (os dois lados): as de Grimório pedem Grimório; a Metamorfose pede o colar ou já estar transformado.
  - `SpellMenu.spells(player, data)` e `SpellMenuRenderer.openOwn` filtram por ele. `MagicClient.castable` usa `canUse`.
- **Grupo `SpellGroup.UTILITY`** (moldura 0xFF3FAF7F), com magias no fim do enum (os ordinais antigos não mudam):
  - `TRANSFER` (baú, 10 de mana, recarga 40, XP 8, Prática 5, do livro, árvore (0; 2,2), alcance 8/12/16).
  - `FLIGHT` (pena, 15 de mana, recarga 20, XP 30, Prática 30, pai TRANSFER, (1,8; 2,2); `power` = mana/s 4/2/0).
  - `Spell.boosted()` é falso no Voo: o Grimório não multiplica o que ele gasta (`Magic.power` e `MagicScreen.boost`).
- **`magic/UtilitySpells` (novo):**
  - **Transferência:**
    - `container` faz `clip OUTLINE` até o alcance e pega `Capabilities.ItemHandler.BLOCK`. Recusa sem `mayInteract` ou com baú trancado (`canOpen`).
    - `take` passa tudo o que cabe para o inventário; `store`, agachado, passa os slots 9–35 (sem a barra de atalhos) com `insertItemStacked`.
    - Sem recipiente, `Magic.cast` não lança e não gasta.
  - **Voo:**
    - `startFlight` põe o modificador `CREATIVE_FLIGHT` "spell_flight", `flying` = true, velocidade 0,025 (fora da Forma Elétrica) e um empurrão para cima.
    - `stopFlight` tira o modificador, volta a velocidade para 0,05 e dá Queda Lenta 5 s no ar.
    - `tickFlight` (em `Magic.onPlayerTick`, antes da regeneração) reaplica, gasta `custo/20` por tick no ar, pousa sem mana e diz se a mana fica presa (níveis 1 e 2).
    - Lançar com o voo ligado pousa (de graça, mesmo recarregando). O estado é `MagicData.spellFlight` (não salvo) e vai no `Sync` (campo novo `flying`).
- **`magic/Grounding` (novo):**
  - A cada 20 ticks, para quem está voando (`flying` ou `isFallFlying`, fora do criativo), cada chefe (`Bestiary.BOSSES`) vivo a até 32 blocos e com linha de visão tem 1 chance em 8.
  - `ground` grava `OtherSideGroundedUntil` (+100 ticks) e põe o modificador `CREATIVE_FLIGHT` "grounded" (−1, `ADD_MULTIPLIED_TOTAL`; o atributo vai a 0 e o vanilla para o voo).
  - Também desliga o voo da magia, o planar das asas (`setGliding` recusa enquanto preso) e o elitro, dá Queda Lenta e desenha uma corrente de partículas.
  - `tick` reaplica e tira o modificador (ele não sobrevive a respawn ou login).
- **Animação de lançar:**
  - `MagicPayloads.Cast(entity, spell)` vai do servidor para quem está a até 96 blocos (e o próprio jogador), via `Magic.castMotion` no fim de `cast` (e no pouso do Voo).
  - `client/magic/CastAnimation` guarda o `tickCount` do início. Em 14 ticks o braço sobe (22%), segura até 55% e desce.
  - Pose: braço principal apontando para onde olha (como o arco) e o outro aberto. Nas magias de grupo avançado, os dois braços erguidos (−2,7 rad) e abertos.
  - Partículas na mão em terceira pessoa. Em primeira pessoa, `RenderHandEvent` avança a mão.
  - O mixin `mixin/core/HumanoidModelCastMixin` (lista `client` de `otherside.core.mixins.json`, obrigatório) chama `CastAnimation.pose` no `TAIL` de `HumanoidModel.setupAnim(LivingEntity…)`, antes de o `PlayerModel` copiar os braços para as mangas.
- **Prática dos mobs comuns:**
  - Em `MobSpells.onJoin`, todo `Mob` que não é chefe nem tem prática em `MagicPower.MOBS` sorteia uma vez 0–20 (`OtherSideMobPractice`, `rollPractice`).
  - `MagicPower.practice` usa o máximo entre esse valor, o tipo e o mago (15).
  - No servidor de GameTest não há sorteio, como nos magos.
- **Raio X nível 2:** painel com fundo `PANEL_ALPHA` 0x60 (era 0xD8), texto até 0xE0, bordas e barras mais claras.
- **Bestiário:** histórico 1.32.3 dos 5 chefes (cortam voo), fada, Asas de Morcego e Livro de Magia (`tools/bestiary_texts.py`, regenerado).
- **Testes:**
  - Novos: `testSpellMenuHidesUnusableSpells`, `testTransferSpell`, `testFlightSpell`, `testBossGroundsFlyers`, `testCommonMobsPractice`.
  - `testSpellMenu` foi reescrito para as fileiras e o espaço entre cartas (2 a 14 cartas sem sobreposição; 12 = 6+6, todas apontáveis; o vão aponta para a carta mais perto). `testSpellGroups` inclui o grupo utilitário.
  - Total: 135, todos passando.
- **Demo `spells`:**
  - Novas cenas: `spells_cast_rising`/`spells_cast_raised` (Cura vista de frente) e `spells_menu_no_grimoire` (primeira pessoa, sem Grimório: 7 cartas, 4+3).
  - O Grimório sai antes do F6, para as cartas de Grimório aparecerem escurecidas.
  - Conferido nas screenshots:
    - as duas fileiras com espaço e sem o livro na frente;
    - a Cura recarregando escurecida, com o ícone visível;
    - o painel do F6 inteiro, com o ramo utilitário na árvore;
    - o Raio X transparente;
    - o braço erguido ao lançar.
- **Não testado:**
  - dois jogadores de verdade (ver o braço de outro jogador, a corrente do chefe);
  - um chefe de verdade derrubando alguém em jogo: só por GameTest, com `ground` chamado direto;
  - transferência com baús de outros mods.

Pedido de 2026-10-19 ("1.32.2": Prática até 10000; comando que tira a recarga; recarga menor a cada 50 de Prática; Visão Raio X nível 2 que mostra nome/vida/mana/prática/item/magia de quem se olha; mobs raros com magias fracas; tema de carta nas magias do F6 e do Alt, com animação; chefes se adaptam à prática do atacante; grupos de magias, com o Cataclismo como Magia Avançada de Grimório) **concluído**:
- **Prática até 10000 (`MagicData`):**
  - `MAX_PRACTICE_LEVEL` = 10000 e `MAX_PRACTICE_POINTS` = `pointsFor(10000)` (25.025.000).
  - `pointsFor` agora é fórmula fechada: 3·L + ⌊L/2⌋·⌊(L−1)/2⌋. `practiceLevel` é busca binária, porque o laço antigo seria lento a 10000 e o dano chama isso a cada golpe.
  - Os pontos são limitados em `addPractice`, `buyPractice`, `setPracticeLevel` e ao carregar. `Magic.MAX_PRACTICE_LEVEL` aponta para o de `MagicData`.
- **Recarga:**
  - `Spell.cooldownAt(prática)` = recarga / (1 + 0,04·⌊p/50⌋), mínimo 1 tick: −14% em 200, metade em 1250, 1/9 em 10000.
  - `MagicData.cooldown(spell)` usa isso e dá 0 com `noCooldown`. `Magic.cast` usa `data.cooldown` e, com `noCooldown`, pula também a recarga global de 8 ticks.
  - `/magic cooldown off|on [alvos]` (`Magic.setCooldown`) liga `noCooldown`, que é salvo (`NoCooldown`) e vai no `Sync` (campo novo `noCooldown`).
  - No cliente, `MagicClient.cooldownOf(spell)` dá a recarga efetiva. O tooltip `practice_power` ganhou o 3º número (% mais curta).
- **Grupos (`magic/SpellGroup`, novo):**
  - BASIC, ADVANCED, GRIMOIRE_BASIC e GRIMOIRE_ADVANCED, cada um com a cor da moldura da carta e a flag `grimoire`.
  - `Spell` recebe o grupo no lugar do boolean, e `grimoire` = `group.grimoire`.
  - Básicas: Disparo, Escudo, Passo, Cura. Avançadas: Raízes, Metamorfose. Básicas de Grimório: Chama, Rajada, Toque Gélido. Avançada de Grimório: Cataclismo.
  - As de Grimório ficaram mais fortes: Chama e Toque 5/7/9 (antes 3/4/5); Rajada empurra 1,3/1,8/2,3 e causa 1+nível de dano (antes 1).
  - Cataclismo: pai GUST, posição na árvore (−5,2; −1,3), precisa de Grimório. Mantém Prática 200 e 500 de mana; o ordinal não mudou, então o save continua valendo.
- **Chefes se adaptam (`MagicPower`):**
  - Em `LivingIncomingDamageEvent`, se o atacante é jogador e a vítima é chefe, `adapt` grava em `PersistentData["OtherSideAdaptedPractice"]` o valor base + 0,1·(prática do jogador − base), só se o jogador tiver mais e só subindo.
  - `practice(entity)` devolve o máximo entre base e adaptado (e `MobSpells.PRACTICE` para os mobs magos).
  - Em `scale`, o chefe tem (1 − bossResistance)·(1 − `adaptResistance(adaptado − base)`), com `adaptResistance` = x/(x+1600). A magia do chefe usa a prática adaptada.
- **Mobs que usam magias (`magic/MobSpells`, novo):**
  - Em `EntityJoinLevelEvent`, cada `Monster` do minecraft/otherside que não é chefe e não tem prática própria (bruxa e evocador ficam de fora) sorteia uma vez (`OtherSideMobSpellRolled`) 1 em 30 para virar mago (`OtherSideMobSpell` = 1..3: Disparo, Toque Gélido, Chama).
  - Ganha um `CastGoal` sem flags: partículas da cor da magia a cada 12 ticks e um lançamento a cada 3–5 s no alvo visível a até 14 blocos. O dano é 2 do tipo `spell`; o Toque deixa lento 2 s e a Chama põe fogo por 2 s.
  - **No servidor de GameTest não há sorteio:** os husks dos testes atacavam e um mago aleatório deixava testes intermitentes (aconteceu com `testMagicPractice`). Os testes fazem os magos com `makeCaster`.
- **Visão Raio X nível 2:**
  - `AccessoryLevel`: `maxLevel(monóculo)` = 2 e `XRAY_REVEALS_TO_LEVEL_2` = 25. `XRayVision.pulse` dá 1 de XP quando encontra algo (`train`, com `celebrate`); o Suborno também sobe.
  - `XRayVision.tick` (chamado em `Accessories.tick`) a cada 4 ticks, com nível 2: `lookedAt` (raio de 32 blocos, ignora paredes) e manda `AccessoryPayloads.XRayInspect` (entidade, prática, mana/máx ou −1, magia ou −1). "Nada" é mandado uma vez só.
  - O cliente (`XRayClient.renderInspect`, camada acima de `CROSSHAIR`) desenha o painel ao lado da mira: nome, vida e barra, mana ou "Sem mana", prática, item na mão e magia. Aparece e some em 5 ticks. O item brilha (`isFoil`) no nível 2 e a dica mostra o nível 2.
- **Cartas (`client/magic/SpellCard`, novo):**
  - Layout em unidades de carta 63×88: borda, moldura do grupo (borda dourada no Avançado de Grimório), barra de título com nome e gema de mana, arte (degradê, anéis de brilho que respiram, faíscas subindo, ícone flutuando, brilho que passa quando acesa, escurece de cima conforme a recarga), linha de tipo (grupo e pips), caixa de pergaminho (efeito e descrição cortada com "…", ou custo e recarga) e rodapé (nível e recarga).
  - Desenha por um `Canvas` com duas implementações:
    - `Gui`: quads `RenderType.gui()` com `flush` a cada um; camadas de z 0,5. O item é achatado (escala z 0,05): sem isso, o escudo 3D atravessava as camadas e sumia.
    - `World`: quads `textBackground` dos dois lados, buffer pedido de novo a cada fill, camadas de −0,12 unidade.
- **F6:**
  - "Magias compradas" virou uma grade de cartas centrada (`cardScale` cabe 2 fileiras, 1,5–2,6 px por unidade), dadas de baixo girando. Cada uma balança, flutua e inclina sozinha; a do mouse sobe, cresce, inclina para o mouse, vem por cima (z +300) e mostra tooltip com a descrição inteira. Embaixo, a etiqueta "Em uso" ou "Só com Grimório".
  - O painel da Loja de XP mostra a magia como carta (escala 0,5–3,2 para caber), com Agora/Próximo e os requisitos embaixo.
  - O tooltip da árvore mostra o grupo.
- **Alt (`SpellMenu` + `SpellMenuRenderer`):**
  - Mão de cartas: `CARD_H` 0,5, `CARD_W` = 0,5·63/88, `SPREAD` 1,55, passo ≤ largura+0,04, `DROP` 0,14, `LIFT` 0,08.
  - `slotAt` escolhe o centro mais próximo dentro de meia largura, numa altura de −H/2 até H/2+LIFT. Para a demo há `cardYaw` e `cardPitch`, e `right(yaw)` = `forward(yaw+90)`.
  - Desenho: leque (mais baixo nas pontas, inclinado ±7°), cada carta mais perto do dono (`SPACING` 0,018, maior que as duas faces de 0,008), balanço próprio, carta apontada sobe/chega 0,09/cresce 10%. As cartas são dadas do peito girando. A escolhida dá uma volta em Y em 420 ms (`pickedAt`).
  - Cada carta tem a mesma face dos dois lados (girada 180° em Y). Título e dica ficam centralizados.
- **Testes novos:** `testPracticeCap`, `testCooldownShrinksWithPractice`, `testCooldownCommand`, `testSpellGroups`, `testBossAdapts`, `testMobCasters`, `testXRayLevel2Inspects`. `testSpellMenu` foi adaptado à mão (inclusive 10 cartas sobrepostas) e `testCataclysm` agora precisa de Rajada e de Grimório. Total: 130, todos passando.
- **Demo `spells`:** treina todas as magias com Grimório, mira a 2ª carta com `cardYaw`/`cardPitch` e tira screenshots de `spells_cards`, `spells_card_panel` e `spells_xray_inspect` (zumbi mago com Toque Gélido e espada, monóculo nível 2). Acessórios restaurados no fim. Conferido nas screenshots: a mão, a vista de frente, a grade, o painel e o painel do Raio X.
- **Não testado:** dois jogadores de verdade (inspecionar outro jogador e ver a mão dele); um mob mago lutando de verdade (só por GameTest); o texto das cartas no mundo é pequeno em janela baixa (a demo roda a 854×480).

Pedido de 2026-10-19 ("1.32.1": chefes resistem à magia conforme a Prática de quem ataca; Prática de jogador/mob dá mais dano e mais resistência mágica; magias não ferem chefes de outros mods; menu de magias em lista, como o bestiário, mas físico) **concluído**:
- **Força mágica (`magic/MagicPower`, novo):**
  - Escuta `LivingIncomingDamageEvent`. Dano com a tag `otherside:magic` (`magic`, `indirect_magic`, `otherside:spell`) passa por `scale(atacante, vítima, valor)`.
  - Fórmula: `damageFactor` = 1 + prática/400. Vítima comum: `resistance` = p/(p+400). Chefe (`Bestiary.BOSSES`): `bossResistance` = 0,75·max(0, 1 − prática do atacante/prática do chefe), sem a resistência comum.
  - Prática: jogador = `MagicData.practiceLevel()`; mob = mapa `MOBS` por id (chefes do mod 40/80/120/160/200, vanilla 60/100/120/150, bruxa/fada 20, evocador/ilusionista 40; o resto 0). O atacante de poção/projétil é o dono (`source.getEntity()`).
  - Tipo de dano novo `otherside:spell` (`data/otherside/damage_type/spell.json`, mensagem `death.attack.otherside.spell`). Está nas tags vanilla `bypasses_armor`, `bypasses_wolf_armor`, `panic_causes`, `witch_resistant_to` e `avoids_guardian_thorns`, e em `neoforge:is_magic`. `MagicPower.spell(caster)` substituiu `indirectMagic` em todas as magias e no Cataclismo.
  - Imunes: `immune(entity)` = tag `otherside:spell_immune` (padrão `#c:bosses`, opcional) **e** namespace diferente de `minecraft`/`otherside`. O dano `spell` neles é cancelado; a Chama não acende; o Cataclismo os pula e o `ExplosionDamageCalculator` não os fere nem empurra.
  - Os golpes mágicos do Agente B-75 e da Lâmina Ancestral (`indirectMagic`) agora também ganham o bônus da prática deles (×1,2 e ×1,3).
- **F6:** tooltip na Prática (`practice_power`: bônus de dano e resistência). A página de criatura mostra `stat_practice` (prática e quanto resiste das magias do jogador, contando a prática dele no caso dos chefes). O histórico dos 5 chefes e da Fada ganhou a entrada 1.32.1 (`tools/bestiary_texts.py`).
- **Menu em lista (`SpellMenu` + `SpellMenuRenderer`, refeitos):**
  - Geometria: painel plano a `DISTANCE` 1,6 na direção ao abrir (`forward(yaw)`), largura `WIDTH` 1,5, linhas `ROW` 0,15 (`rowY`; centro `DROP` 0,12 abaixo dos olhos), título `HEADER` 0,17.
  - `slotAt` intersecta o olhar com o plano (linha inteira conta). `rowPitch` é usado pela demo.
  - `Shown` agora leva também os níveis (`levels`).
  - Desenho: fundo `textBackground` quase opaco, título dourado ("Magias" / "Magias de X"), linhas com ícone, nome cortado com "…", 3 pips de nível, custo de mana, barra na cor da escolhida, linha acesa e adiantada, recarga como linha fina embaixo (só o dono), dica no rodapé (só o dono).
  - Animação: sai do peito, desdobra (escala Y) e as linhas entram deslizando.
  - **Pegadinha:** virado para o dono, o +x local fica à esquerda dele. Por isso há `scale(-1, 1, 1)`; sem isso o texto do dono sai espelhado e é cortado pelo culling. Os quads são desenhados dos dois lados, e o resto fica 0,01 à frente do fundo para a outra face não aparecer por trás.
  - **Outra pegadinha:** depois de desenhar item ou texto, o `VertexConsumer` do `textBackground` antigo não vale mais ("Not building!"). Peça o buffer de novo.
- **Testes:** `testMagicPractice` (novo: tipo de dano e tags, ×2 com prática 400, bruxa contra prática 400, chefe 25%/meio/110%, nenhum chefe vanilla/do mod imune). `testSpellMenu` adaptado à lista. Total: 123, todos passando.
- **Demo `spells`:** limpa um espaço de 7×6×13 em volta do jogador, para nenhuma árvore tapar o menu, e mira a 2ª linha com `rowPitch`.
- **Não testado:** chefe de outro mod de verdade (não há nenhum no ambiente; a regra é testada só pelo lado "não imune"); dois jogadores de verdade.

Pedido de 2026-10-19 ("1.32.0": menu de seleção de magia físico, magia muito forte de Prática 200 com 500 de mana, explosão e pentagrama, comando de Prática; no meio, "explosão maior e destruir") **concluído**:
- **Menu físico (`magic/SpellMenu` + `client/magic/SpellMenuRenderer`):**
  - Alt segurado → `MagicClient` manda `SpellMenu.Toggle` e já mostra o próprio menu (`openOwn`).
  - O servidor guarda `OPEN` (UUID → yaw ao abrir) e manda `SpellMenu.Shown` (entidade, aberto, yaw, magias, escolhida) a todos a até 64 blocos, inclusive ao dono.
  - A geometria é compartilhada: `slotYaw`/`slotPos` (arco a `RADIUS` 1,7, `BELOW` 0,25, passo ≤26°, arco ≤150°) e `slotAt` (olhar a menos de 0,2 rad).
  - Desenho em `RenderLevelStageEvent.AFTER_PARTICLES`: painel `textBackground` + moldura + ícone `ItemDisplayContext.GUI` + nome. As duas faces são desenhadas (os outros veem de frente). A linha do arco usa `lightning`.
  - Clique direito: `InputEvent.InteractionKeyMappingTriggered` (só o dono; cancela o uso) → `MagicClient.pick` → `SELECT` → `SpellMenu.chosen` reenvia aos outros.
  - O menu é fechado ao sair, morrer ou trocar de dimensão (`forget`).
  - A roda antiga (`renderSelector`, `onScroll`, campos `wheel*`) foi removida. `showSelector(boolean)` e `turnSelector` ficaram como ajuda de demo.
- **Cataclismo (`Spell.CATACLYSM`, `magic/Cataclysm`):**
  - Prática 200, 500 de mana, 500 de XP, recarga 1200 ticks; nasce de HEAL na árvore (7,0; −1,3). `power` = raio 12/15/18.
  - O alvo é a mira até 32 blocos, caindo até 24 para o chão. `CHARGING` é tickado em `ServerTickEvent`; estoura após `FUSE` (36).
  - No estouro: dano `(24+8·nível)·grimório` com queda até 50% na borda, fogo 4 s e empurrão.
  - Também `world.explode(..., blast(nível) = 8/10/12, fogo, ExplosionInteraction.TNT)`, com `ExplosionDamageCalculator` que poupa o lançador (sem dano nem empurrão).
  - O cliente recebe `Cataclysm.Shown`, desenhado em `client/magic/CataclysmRenderer` (`lightning`, quads dos dois lados):
    - círculos, estrela que se desenha, runas e colunas;
    - no estouro: clarão, onda de choque e partículas;
    - tremor de câmera (`ViewportEvent.ComputeCameraAngles`).
- **Comando:** `/magic practice set|add <nível> [alvos]` (`Magic.setPractice`, `MagicData.setPracticeLevel`/`pointsFor`, máximo `MAX_PRACTICE_LEVEL` 1000).
- **Testes novos:**
  - `testPracticeCommand`.
  - `testCataclysm`: batch próprio `cataclysm`, porque a cratera alcançaria os testes vizinhos; usa husk, que não queima no sol.
  - `testSpellMenu`.
  - Total: 122.
- **Demo nova `-PcutsceneDemo=spells` (`SpellDemo`):**
  - Vai 400+ blocos para longe do spawn (procura chão seco, espera o terreno carregar), porque a cratera fica no mundo.
  - Fotos `spells_*.png`: menu abrindo, de trás, de frente, apontando/escolhendo, fechando; Cataclismo abrindo/estrela/carregado/estouro/onda/depois.
  - `MagicDemo` foi adaptada.
- **Não testado:** dois jogadores de verdade vendo o menu um do outro (só a visão de frente do próprio jogador foi verificada).

Pedido de 2026-10-19 ("1.31.1": versão específica de cada mob/item, página ao clicar, Dimensão Espiritual espelho do Overworld, mais animações no F6, "Suborno do Pode" → "Suborno do Poder", mudanças de cada versão dos mobs/itens; no meio, "temas do F6 mais minimalistas e escuros") **concluído**:
- **Espelho (`world/SpiritDimension`):** agora toda mudança de bloco no Overworld é marcada pelo mixin `mixin/core/LevelMixin` (`Level.setBlock` → `SpiritDimension.changed`, só no thread do servidor), em vez dos eventos de quebrar/colocar/clicar/explodir (removidos). Também foi criado `SignBlockEntityMixin` (`setText`/`setWaxed`). Config nova `otherside.core.mixins.json` (`required: true`), declarada no `neoforge.mods.toml`. `copy` copia o estado e os dados de placa/estandarte/cabeça (`copyData`, nunca contêineres). `Pending` agora guarda só **posições** por chunk (o bloco é lido do Overworld quando o chunk espiritual carrega, que é carregado do disco se preciso). Acima de `WHOLE_CHUNK` (4096) posições, o chunk inteiro é comparado. Saves antigos (`Chunks`/`Blocks` com estados) são convertidos para posições. Chunk espiritual **novo** (`ChunkEvent.Load#isNewChunk`) com o do Overworld carregado → `mirrorChunk` (compara seção a seção pela altura e copia só o que difere). Limite de `CHUNKS_PER_TICK` (6) chunks por tick.
- **Bestiário (`client/magic/MagicScreen`):** página de detalhe (`renderDetail`) com `detail`/`detailItem`. Clique esquerdo num cartão conhecido abre, e `‹ Voltar`/Esc/troca de subguia fecha. O clique direito é a forma da Metamorfose; a página tem o botão `form_use`. `BeastCard` ganhou tamanho e `item` (itens também clicáveis). A página mostra modelo/item, tipo (`kindLine`, `category`), vida/dano/tamanho ou pilha/durabilidade/raridade, `added_on` com data, receita de crafting (`recipe`, via `RecipeManager` do cliente), "Sobre" e uma linha do tempo do histórico. Nome do item em até 2 linhas (`ITEM_W` 120, `ITEM_H` 44): era isso que cortava "Suborno do Poder" (a tradução já estava certa).
- **Histórico:** `magic/Additions` ganhou `HISTORY` (versões que mudaram cada entrada, a 1ª é a de chegada), `DATES`, `history(kind, id)`, `described`, `date`. Os textos ficam nos lang: `about.otherside.<creature|item>.<id>` e `history.otherside.<kind>.<id>.<versão>`. **Tudo isso é gerado por `tools/bestiary_texts.py`** (rodar da raiz: escreve os dois lang e o bloco `HISTORY`/`DATES` do `Additions`). Para item/criatura nova, ou mudança num existente, edite o `DATA` (e `DATES`) lá e rode o script.
- **Temas:** paleta escura em constantes (`INK` claro, `PAGE`, `BOOK_BAND`, `MAGIC_BAND`, `MAP_BAND`, `PANEL`). Saíram o pergaminho, as manchas, as tachinhas, as tábuas e a borda escurecida. Subguias são texto com sublinhado que desliza (`underX0/underX1`).
- **Animações:** `appear(n)` (0→1 com leve overshoot, 38 ms entre cada coisa, 280 ms cada) e `popIn` (cresce de 60% e sobe 8 px). Contador `pops` por frame. São usados em cartões (com elevação ao passar o mouse), nós da árvore, medalhas, trilha que se desenha (`trail(..., reach)`), painel de missão deslizando e partes da página. A página vira (escala X a partir da margem, 260 ms).
- **Testes:** `testOverworldChangesReachTheSpiritDimension` agora também cobre mudança sem marcar à mão (mixin), texto de placa e chunk novo copiado inteiro (`chunkMade`, `dropMarks`). `testEverythingHasItsUpdate` checa o histórico (`checkHistory`: começa na versão de chegada, em ordem, com data, textos nos dois idiomas).
- **Demo `menu`:** novas fotos `menu_page_turning/boss/creature/vanilla/item`, `menu_items_popping/after`, `menu_missions_popping`, `menu_magic_popping` (restore e comparação de buscas foram para os ticks 600/602; fim em 900). Dev aid `MagicScreen.showPage(id, item)`.
- **Não testado:** o espelho numa Dimensão Espiritual de verdade no cliente (os GameTests usam o Nether no lugar dela). Também não foi medido o custo de entrar pela primeira vez numa área grande (até 6 chunks comparados por tick).

Pedido de 2026-10-19 ("1.31.0": 16 itens — escudo bloqueia magia, mana até 1000, HUD só com o número do XP, magia a cada 5 níveis de Prática, F6 sem o livro, temas das guias, cutscene uma vez por chefe, magias compradas como subguia, guia de missões, subguia de derrotados, Grimório transparente só em 1ª pessoa, Alma Sólida, loot do Templo de Pedra, letras animadas no F6, gancho, atualização de cada mob/item no bestiário) **concluído**:
- **Magia:** `Spell.practice` agora 5/10/15/20/25 (Grimório 0/5/10); `MagicData.MAX_MAX_MANA` 1000, `regenPerTick` cresce mais devagar acima de 100 (≈7,8/s em 1000). `Magic.defending(player)` (usando item com `ItemAbilities.SHIELD_BLOCK`) bloqueia `cast` (mensagem `no_magic_shield`) e escurece o ícone no HUD (`MagicClient.castable`). HUD: barra de XP removida, texto `hud.otherside.magic_xp`.
- **F6 (`client/magic/MagicScreen`, reescrito):** abre sempre (`MagicClient` não exige mais o livro); guias `TAB_MAGIC/BESTIARY/MISSIONS`, subguias `SUB_KEYS` (Magia: shop/spells; Bestiário: met/defeated/items). Temas em `magicBackground`/`bookBackground`/`mapBackground`. `show(tab, sub)` para as demos (`showTab` antigo mapeado). Letras: `text(...)` desenha letra a letra enquanto `Util.getMillis() - shownAt < REVEAL_ALL` (atraso por posição `letterStart` + 14 ms por letra, fade 180 ms subindo 5 px); `reveal()` reinicia ao abrir/trocar de guia. `small`/`para`/`smallPara` passam por ele.
- **Bestiário (`magic/Bestiary`):** `Data` ganhou `items` (itens do mod carregados, varridos 1×/s no `tickCount % 20 == 10`) e `cutscenes` (vistas); salvos em `#items`/`#cutscenes` (chaves com `#` são ignoradas como ids, saves antigos leem igual). `Sync` leva os dois. Chefe morto conta para todo jogador a até `BOSS_CREDIT` (64) blocos. `magic/Additions`: versão de cada criatura/item (adicionar os novos a cada atualização; o teste `testEverythingHasItsUpdate` falha se faltar).
- **Cutscene uma vez:** `CutsceneKind.id`; `BossCutscene.start` não toca se `Bestiary.clientCutscenes` tem o id; `stop()` (fim ou pulo) manda `Bestiary.Watched`. No servidor, `BossIntro.hold(boss, id, ticks)` (usado nos 4 chefes) zera o `introHold` se todos os jogadores a 40 blocos já viram (`Bestiary.introFor`; ninguém perto = como antes, para os GameTests).
- **Missões (`magic/Missions`):** `ALL` (chefe, estrutura, ícone); `current(bestiário)` = primeiro não derrotado. `Locate`→`Located` (FOUND/NOT_FOUND/NOT_OVERWORLD/LOCKED; x/z arredondados a 50). `find` não usa o `findNearestMapStructure` vanilla (gerava chunks e travava o servidor por segundos): percorre os chunks candidatos do `RandomSpreadStructurePlacement` em anéis até 128 chunks, filtra pelo bioma na superfície e confirma com `Structure.findValidGenerationPoint` (nada é gerado). Roda em `Util.backgroundExecutor()` e responde no thread do servidor; 1 busca por jogador, cache de 2 s. Na demo, deu as mesmas posições do `/locate` (stone_temple e nightmare_pit); o Fosso leva ~2,3 s (em segundo plano).
- **Grimório:** `GrimoireRenderer` usa `ALPHA` só para o dono em 1ª pessoa; senão opaco.
- **Alma Sólida:** `OtherSide.SOLID_SOUL`, receitas `solid_soul.json` (3×3 almas) e `soul_from_solid_soul.json` (volta 9).
- **Gancho:** `item/GrapplingHookItem` (durabilidade 256, recarga 8 ticks, usar de novo recolhe), `entity/GrapplingHookEntity` (projétil sem save; voa a 2,4 b/t com queda leve até 32 blocos; ao bater num bloco fica `CAUGHT`; o puxão é feito no cliente do dono (`isLocalPlayer`), via `pull()`; o servidor zera o dano de queda e solta ao chegar a 1,6 bloco, agachar, trocar de item ou após 80 ticks), `client/renderer/GrapplingHookRenderer` (modelo do gancho de armadilha + corda `lineStrip`, frouxa voando e esticada presa). Receita `grappling_hook.json`. Texturas `solid_soul.png`/`grappling_hook.png` desenhadas por código (placeholder).
- **Loot:** `chests/stone_temple.json` refeito (3–5 rolagens, sem espada de diamante, raros: diamante/maçã dourada/livro encantado; netherite 1/20).
- **Testes novos:** `testNoMagicWhileBlocking`, `testManaGrowsTo1000`, `testSolidSoulRecipes`, `testStoneTempleLootIsModest`, `testBestiaryBossesItemsAndCutscenes`, `testEverythingHasItsUpdate`, `testMissionsInOrder`, `testGrapplingHookCatches`; `testMagicPracticeGatesSpells` atualizado.
- **Demo:** `-PcutsceneDemo=menu` (nova, `MenuDemo`): F6 sem o livro (letras aparecendo e depois), bestiário (encontrados/derrotados/itens), missões, loja de XP, magias compradas, HUD, Grimório em 3ª e 1ª pessoa, gancho (voando, preso, puxando, chegando); no fim compara a busca das missões com o `/locate` no log. Verificado por screenshots em `run/screenshots/menu_*.png` (janela 854×480).
- **Não testado:** multiplayer real (dois jogadores) para o crédito de chefe e a cutscene única; busca de missões com estrutura achada na tela (no mundo de teste não havia deserto por perto: a tela mostrou "nenhuma estrutura perto").

Correção de 2026-10-17 (1.30.3, crash do usuário na instância "gatito modrinte (1)") **concluída**:
- **Causa:** `GhostBuffers` trocava também o tipo do brilho de encantamento (`ENCHANTED_GLINT_ENTITY/ITEM`) por `entityTranslucent`. O `VertexMultiConsumer.Double` preenche brilho e item vértice por vértice, e dois buffers não fixos ao mesmo tempo se encerram ("Not building!").
- **Correção:** o brilho vira `NO_SHINE` e vai para um `VertexConsumer` que não desenha nada.
- **Demo:** `-PcutsceneDemo=ghosts` (nova, `GhostDemo`): esqueleto com arco encantado e zumbi com espada e capacete encantados na Espiritual (`ghosts_enchanted.png`). Antes da correção o crash se reproduzia sem Sodium; depois, nem com nem sem Sodium.

Pedido de 2026-10-17 ("1.30.2": receita dos Óculos Etéreos com 1 ouro, 2 vidros e 1 alma; alma em baús da Dimensão Espiritual e muito raramente no Overworld) **concluído**:
- **Receita:** `data/otherside/recipe/ethereal_goggles.json` (`G#G` / ` S `).
- **Loot:** modificador global `world/SoulLoot` (`otherside:soul_in_chests`, listado em `data/neoforge/loot_modifiers/global_loot_modifiers.json`): tabelas `chests/...`; Espiritual 35% (1–2), Overworld 2% (1), outras dimensões nada. As chances ficam em `data/otherside/loot_modifiers/soul_in_chests.json`.
- **Testes:** `testEtherealGogglesRecipe`, `testSoulsInChests` (baú de masmorra rolado 1000 vezes no Overworld e 300 no Nether; o servidor de GameTest não tem a Dimensão Espiritual, então ali o teste lê a chance do JSON).

Pedido de 2026-10-17 ("1.30.1": "configurações de partículas" com Otimizado / Padrão / Desativado, padrão Desativado, compatível com multiplayer) **concluído**:
- **`client/ParticleSettings`:** config CLIENT (`otherside-client.toml`, `particleEffects`, padrão `OFF`); `amount()` = 0 / 0,5 / 1 vezes a opção de partículas do jogo; `forced` para as demos (toda demo menos `particles` força `DEFAULT`).
  - Usado em `WaterEffects.onClientTick` e `splash` (menos anéis e gotas), `LeafEffects`, `WindClient` (limite `MAX_ALIVE*amount`) e no balanço das plantas (`WindClient.onRenderStage`: 0 / 0,6 / 1).
- **`client/ParticleSettingsScreen`:** `ScreenEvent.Init.Post` põe um botão de 20×20 com a folha à esquerda de "Video Settings..." (procura o `TranslatableContents` `options.video`) e em (6, 6) na `VideoSettingsScreen` vanilla.
- **Demo:** `-PcutsceneDemo=particles` (nova, `ParticleDemo`): `particles_options`, `particles_screen`; no log, partículas no vento: Desativado 123 (só vanilla), Otimizado 269, Padrão 380.

Pedido de 2026-10-17 ("1.30.0": menos folhas no vento, neve some ao tocar bloco, otimizar o vento; pedido no meio: "movimento das gramas") **concluído**:
- **Vento:**
  - `WindClient.alive`/`MAX_ALIVE` 220; `Wisp`, `SnowPuff` e as folhas levadas pelo vento (`LeafEffects.Leaf.counted`) contam e descontam no `remove()`.
  - `scanGround` (grade de 4 em 4 blocos, 32 de largura, a cada 40 ticks) liga `snowNear`/`grassNear`.
  - `TAIL` 3; pedacinhos `strength*1,5`; folhas `110*(1+chuva+0,35*vento)`.
  - `SnowPuff.move` remove a partícula se a colisão mudou o movimento.
- **Balanço das plantas:** `client/PlantSway`.
  - `BREEZE` 0,22 sempre, mais com vento; valores setados em `WindClient.onRenderStage`.
  - Vanilla: pacote `plant_sway` (só sem Sodium/Iris).
  - Sodium: mixins opcionais `@Pseudo` em `mixin/sodium` (`otherside.mixins.json`, `required:false`, declarado no `neoforge.mods.toml`):
    - `ShaderLoader.getShaderSource` → `PlantSway.patchSodium` (no `block_layer_opaque.vsh`, o topo é `_vert_tex_diffuse_coord_bias.y > 0`);
    - `DefaultShaderInterface.setupState` → `glUniform4f` em `u_OthersideWind`.
  - Sem Sodium, o log mostra um WARN inofensivo do mixin ("Error loading class ... ShaderLoader").
- **Demo `wind`:** as fotos das flores esperam a câmera parar (`wind_flowers_1/2` em 530/534).

Pedido de 2026-10-17 ("1.29.0": efeitos de nadar e andar na água, barcos, e (pedido no meio) neve voando no vento) **concluído**:
- **`WaterEffects.wakes`:** percorre `LivingEntity` e `Boat` a até 48 blocos que estão na superfície da água (a superfície entre os pés e o topo da caixa).
  - `wade`: anel a cada 4 ticks; passo por `walkDist`.
  - `swim`: `isSwimming` ou boiando; anéis a cada 3 ticks, espuma lateral, braçada a cada 10 ticks.
  - `boat`: espuma na proa, borrifo acima de 0,15 bloco/tick, rastro na popa; remos por `getPaddleState`/`getRowingTime` (respingo quando a fase passa de π).
  - Contador `WaterEffects.wakes` para a demo.
- **Neve:** `WindClient.snow` + partícula `SnowPuff` (sprite `wind_wisp`) sobre blocos da tag `minecraft:snow`, usando o heightmap `WORLD_SURFACE`.
- **Demo:** `-PcutsceneDemo=swim` (nova, `SwimDemo`, move o jogador apertando `keyUp`/`keyJump`): `swim_wading_1/2`, `swim_swimming_1/2`, `swim_boat_1/2`, `swim_snow_wind_1/2`.

Correção de 2026-10-17 (1.28.10) **concluída**:
- **Sodium:** o `rendertype_cutout.vsh/.json` saiu de `assets/minecraft/shaders/core` e foi para `resources/resourcepacks/plant_sway`.
  - Pacote embutido adicionado por `AddPackFindersEvent` em `OtherSideClient`, sempre ativo, só se `WindClient.swayAvailable()` (sem sodium/iris/embeddium/oculus).
  - Testado copiando o sodium e o iris da instância para `run/mods`: nenhum aviso do `Sodium-ResourcePackScanner`. Depois foram removidos de `run/mods`.
- **Folhas azuis:** `WindClient` ignora blocos com fluido (a água está na tag `replaceable_by_trees`).
- **Demo `wind`:** agora tem um lago (`wind_pond`).

Pedido de 2026-10-17 ("1.28.9": correção do respingo na água corrente, efeitos na beira da lava, respingo na lava, mobs espirrando água) **concluído**:
- **`WaterEffects` generalizado** para água e lava (`TagKey<Fluid>`).
  - `falls` acompanha todo `LivingEntity` a até 48 blocos (`IN_FLUID`: bit 1 água, 2 lava).
  - `splash(..., size, lava)`:
    - `surfaceBlock`/`nearbySurface` acham o bloco de líquido;
    - `room()` (0–3 blocos de superfície aberta em volta) limita o raio dos anéis;
    - espuma só onde há o líquido; não-fonte → força ×0,6.
  - Partículas com `.lava()` (brilho total; crosta esfriando de amarelo a quase preto; gota que solta fumaça).
  - `edges` também para lava (crosta, fumaça, brasa `LAVA`, anel).
- **Demo:** `-PcutsceneDemo=splash` (nova, `SplashDemo`): `splash_lava_edges`, `splash_cow_1/4/8`, `splash_zombie_lava_1/4/8`, `splash_stream_hop1..3_*` (pulos na água corrente).

Pedido de 2026-10-17 ("1.26.8", numerada 1.28.7: mana da Metamorfose, sem chefes, menu segurando V, clima vento, mais folhas, vento no `/weather`) **concluído**:
- **Metamorfose:**
  - `Morph.DRAIN` = 1 mana/s (contador `drainTicks`); a mana não regenera enquanto `Morph.isMorphed` (em `Magic.onPlayerTick`).
  - `canBecome` exclui `Bestiary.BOSSES`.
  - Payload `Morph.Become` → `becomeFromMenu` (troca de forma sem recarga).
  - `Sync` agora leva o tempo restante (`clientLeft`).
- **Menu:** `client/magic/MorphMenuScreen`. `MagicClient` abre o menu após segurar o V por `MORPH_HOLD` (6 ticks) com MORPH escolhida; um toque lança. `MorphMenuScreen(false)` é o modo da demo (escolhe só por clique).
- **Vento:**
  - `world/WindWeather`: SavedData no Overworld; payload `Sync`; `/weather wind [duração]`. `SpiritWeather.setWeather` chama `WindWeather.calm` no `/weather clear` fora da Espiritual.
  - Cliente `client/WindClient`: rajadas `wind_wisp`, pedacinhos de grama, som e o uniform `OthersideWind` setado em `AFTER_SKY`.
- **Shader:** `assets/minecraft/shaders/core/rendertype_cutout.vsh/.json` substituem os do vanilla.
  - Dobram o topo dos modelos em X: canto 0 ou 3 do quad (`gl_VertexID % 4`), y inteiro, x e z fora das bordas.
  - **Atenção:** Sodium/Iris trocam o shader de terreno, então lá as plantas não balançam (não testado).
- **Folhas:** `LeafEffects` com 110 tentativas e chance 0,45, mais com vento; o `Leaf` recebe a força do vento.
- **Testes:** `testShapeshiftCostsMana`, `testWindWeather`.
- **Demo:** `-PcutsceneDemo=wind` (nova, `WindDemo`): `wind_calm`, `wind_meadow_1/2`, `wind_flowers_1/2`, `wind_morph_menu`, `wind_morph_pig`; o log mostra a mana caindo.

Pedido de 2026-10-17 ("1.26.7", numerada 1.28.6: Grimório transparente, vida da criatura na Metamorfose, Prática comprada com XP, comandos `/magic`, mais custo de mana) **concluído**:
- **Grimório:** `GrimoireRenderer.ALPHA` = 40 com `RenderType.entityTranslucent`. O usuário pediu "quase invisível".
- **Vida:** `Morph.setHealth` usa o modificador permanente `otherside:morph_health` (ADD_VALUE até a vida máxima do mob) e mantém a proporção de vida.
- **Prática:**
  - `MagicData.PRACTICE_COST` 10, `buyPractice`; `Magic.buyPractice`; ação `MagicPayloads.Action.PRACTICE` (o campo `spell` leva os pontos, 1 a 10).
  - `Magic.cast` não soma mais prática.
  - Botão desenhado em `MagicScreen.renderHeader` (`buyX/buyY/buyW`), com tooltip.
- **Comandos:** `Magic.registerCommands` (`/magic xp set|add`, `/magic mana set`); `MagicData.setXp` e `setManaRaising`.
- **Mana:** custos ×1,5 em `Spell`.
- **Testes:** `testMagicCommands`; `testShapeshift` checa a vida; `testMagicPracticeGatesSpells` checa a compra.
- **Demo:** `-PcutsceneDemo=druid` agora tira também `druid_morph_health` (HUD com 5 corações como vaca) e `druid_practice_shop`.

Pedido de 2026-10-17 ("1.26.6", numerada 1.28.5: Metamorfose + Colar de Gema de Druída, folhas caindo, Grimório voando, sprites da Seiva Mística e da Chave do Portal) **concluído**:
- **Metamorfose:** `magic/Morph`.
  - Anexo `morph` (forma, escolhida, tempo, voa/nada/à prova de fogo), sem `copyOnDeath`.
  - Payloads `Sync` (forma de cada jogador para quem vê) e `Choose` (nos dois sentidos).
  - `EntityEvent.Size` aplica `type.getDimensions()`.
  - `Spell.MORPH` é o último ordinal (saves antigos mantêm os níveis); `Magic.cast` reverte de graça antes da recarga e checa o colar.
- **Cliente:** `client/MorphClient`.
  - Um dublê (`type.create`, `setNoAi`) segue o jogador a cada tick, com `calculateEntityAnimation`, e é desenhado no `RenderPlayerEvent.Pre`, que é cancelado.
  - A mão é escondida em primeira pessoa.
  - Bestiário: `MagicScreen.beastCards`; o clique envia `Morph.Choose`.
- **Colar:** `DRUID_NECKLACE` (`item/DruidNecklaceItem`), na tag `accessories/head`; drop no `BoneNightmareEntity.dropCustomDeathLoot`.
- **Grimório:** `Magic.grimoirePos(player, at, time)` usa o game time (igual no servidor e nos clientes), com fase pelo UUID. `GrimoireRenderer` vira o livro para o dono.
- **Folhas:** `client/LeafEffects`, partícula `falling_leaf` (registrada em `WaterParticles`); 60 tentativas por tick, o dobro na chuva.
- **Sprites:** `AssetGenerator` desenha a Seiva Mística e a Chave do Portal com os pixels das imagens do usuário; `generateDruidParts` faz o colar e as folhas.
- **Teste:** `testShapeshift`.
- **Demo:** `-PcutsceneDemo=druid` (nova, `DruidDemo`): `druid_leaves`, `druid_leaves_close`, `druid_inventory`, `druid_grimoire_1..3`, `druid_bestiary`, `druid_morph_spider`, `druid_morph_spider_view`, `druid_morph_cow`.

Pedido de 2026-10-17 ("1.26.5", numerada 1.28.4: efeitos de água, modelo novo da fornalha, esfriador em laje, roda de magias) **concluído**:
- **Água:** `client/WaterEffects` (só cliente).
  - Partículas `water_ripple`, `water_foam` e `water_droplet` (`world/WaterParticles`); texturas em `AssetGenerator.generateWaterParticles`.
  - `FlatParticle` deita o quad na água (desenhado dos dois lados).
  - Bordas: 60 colunas por tick a até 12 blocos; topo de água aberta (heightmap) com bloco sólido ao lado → espuma e, às vezes, anel e gotas.
  - Queda: `isInWater` passa a true com `y - yo < -0,28` → `splash()`, com força até queda de 1,2 bloco/tick.
  - Chuva: `isRainingAt` em cima da água → anéis pequenos e gotas.
- **Modelos:** `electric_furnace_base.json` refeito (pés, colunas, tubos, lâmpada `#window`, chaminés até y 16); a fornalha agora é `noOcclusion` (os pés mostravam o mundo embaixo). `furnace_cooler_base.json` com 8 de altura; `FurnaceCoolerBlock` tem `SHAPE` de laje e é `noOcclusion`.
- **Roda:** `MagicClient.renderSelector`.
  - `wheelAt` gira com tempo real e `wrap()` escolhe o caminho curto; `wheelOpen` controla o afastamento.
  - `WHEEL_RADIUS` 80, `WHEEL_STEP` 0,55 rad, `WHEEL_LIMIT` 1,25 rad.
  - `turnSelector()` é usado pela demo.
- **Testes:** `testCoolerIsSlab`, `testWaterParticles`.
- **Demos:**
  - `-PcutsceneDemo=water` (nova, `WaterDemo`): piscina no céu, `water_edges`, `water_edges_close`, `water_rain`, `water_rain_close`, e `water_splash_0/3/6/10/16` (queda de 10 blocos);
  - `-PcutsceneDemo=magic` agora tira `magic_selector_opening`, `magic_selector`, `magic_selector_turning`, `magic_selector_turned`;
  - `-PcutsceneDemo=machines` agora tira `machines_furnace_close`.

Pedido de 2026-10-17 ("1.26.4", numerada 1.28.3: modelos da fornalha e do esfriador, chips da fornalha, resistências em 3 níveis, abas no menu de magia) **concluído**:
- **Fornalha:** `ElectricFurnaceBlockEntity` reescrita.
  - 6 slots (`INPUT`, `OUTPUT`, `HEATER`, `CHIP`..+2). Saves antigos são redimensionados no `deserializeNBT`.
  - `SPEED` / `ENERGY` / `HEAT` por nível; `computeStats()` aplica os chips (`FurnaceChipItem` SPEED/THERMAL/ECONOMY e o criativo). Progresso e calor em float.
  - `DATA_TIER`/`SPEED`/`USE`/`HEATING` aparecem na tela. `ElectricFurnaceBlock.TIER` (0–3) é atualizado pelo tick.
  - Itens `HEATER_1..3` (`energy/HeaterItem`) e `SPEED_CHIP` / `THERMAL_CHIP` / `ECONOMY_CHIP`.
  - Menu: `HEATER` em (56,50), chips em (80..116,62), inventário em y 94; tela com 176 de altura.
- **Modelos:** `models/block/electric_furnace_base.json` (elementos: base, corpo, tampa, moldura, janela `#window`, painel, chaminé, porta). As variantes `electric_furnace_t{0-3}[_on]` trocam a janela (`ef_window_t*`, animadas quando acesas) e o blockstate tem facing × lit × tier. `furnace_cooler_base.json` (base, corpo, carcaça com `#top`, colunas, 12 aletas). Texturas em `AssetGenerator.generateFurnaceParts`.
- **Bestiário:** `magic/Bestiary`.
  - Anexo `bestiary` (tipo → derrotados) com `copyOnDeath`.
  - Uma vez por segundo marca os `Mob` em linha de visão a até 24 blocos; `LivingDeathEvent` conta as mortes.
  - Payload `Sync` → `Bestiary.client`. `BOSSES` = 5 do mod + 4 do vanilla.
- **Abas:** `MagicScreen`.
  - Faixa de abas (`STRIP` 22) com 3 abas e botões de janela (o ✕ fecha), e a barra de endereço no lugar do título.
  - `renderSpells` (cartões; clicar → `SELECT`), a árvore na aba 1 (botões só nela) e `renderBestiary` (cartões com `InventoryScreen.renderEntityInInventoryFollowsMouse`; rolagem com a rodinha).
  - `showTab()` é usado pela demo.
- **Testes:** `testFurnaceHeatersAndChips`, `testBestiary`; testes antigos da fornalha agora colocam a resistência de Cobre.
- **Demos:**
  - `-PcutsceneDemo=magic` agora fotografa as abas (`magic_tab_spells`, `magic_tab_bestiary`, `magic_tab_bestiary_creatures`);
  - `-PcutsceneDemo=machines` usa resistência nível 2 + Chip Térmico na fornalha principal.

Pedido de 2026-10-17 ("1.26.3", numerada 1.28.2: telas de tecnologia e seções na aba do criativo) **concluído**:
- **Telas:** `client/energy/TechGui` tem `panel`, `trace`, `slot`, `ghost`, `ledBar`, `divider` e `small`, todos animados pelo tempo real (`Util.getMillis`). `SolarPanelScreen` e `ElectricFurnaceScreen` foram reescritas com eles, e os rótulos foram redesenhados em cores claras (`renderLabels`).
- **Seções do criativo:** `item/SectionMarkerItem`, um marcador invisível (componente `OtherSide.SECTION`, textura vazia), e `fill()`, que monta cada seção (faixa + 8 vazios, itens, completa a linha), todos `PARENT_TAB_ONLY` e com números diferentes. O marcador some se cair num inventário.
  - `client/CreativeSections` desenha a faixa (`textures/gui/creative/banner_<id>.png`, 162x18) com o nome numa placa, sem tooltip, e bloqueia clique e teclas sobre marcadores.
  - Faixas geradas em `AssetGenerator.generateCreativeBanners`.
- **Teste:** `testCreativeSections`.
- **Demo:** `-PcutsceneDemo=creative` (aba no topo e rolada até Tecnologia). As telas aparecem em `-PcutsceneDemo=machines`.

Pedido de 2026-10-17 ("1.26.2", numerada 1.28.1: Grimório em pé, calor da fornalha e Esfriador, Cabo de Itens, efeitos no cabo de energia) **concluído**:
- **Grimório:** `GrimoireRenderer`: `Y(-bodyYaw - 60)` + `Z(10)` (antes `Z 80`, deitado).
- **Calor:**
  - `ElectricFurnaceBlockEntity`: `heat` (`MAX_HEAT` 1200, `WARNING` 900, `HEATING` 2, `IDLE_COOLING` 1, `COOLING` 2 por esfriador em cima/lados).
  - `breakDown()` solta o conteúdo, toca efeitos e remove o bloco sem drop. `DATA_HEAT` / `DATA_COOLERS` aparecem na tela.
  - `FurnaceCoolerBlock` (`ACTIVE`, ligado pela fornalha a cada 10 ticks; vapor no `animateTick`; hélice animada).
- **Cabo de Itens:** `ItemCableBlock` (`PipeBlock` 0,3125 + `EntityBlock`; liga em cabos e em blocos com `Capabilities.ItemHandler.BLOCK`) e `ItemCableBlockEntity`.
  - Viajantes com `from`/`to`/`progress`, `SPEED` 0,125, máximo 6.
  - `route()` faz uma busca até o recipiente mais próximo que aceite, ignorando a origem e os funis virados para o cabo (`feeds`).
  - Sincronização pelo pacote do BE; o cliente anima entre as atualizações.
  - `client/energy/ItemCableRenderer` (BER) desenha os itens. Capacidades registradas em `Energy.registerCapabilities` (cabo e fornalha, `handler()`). A fornalha empurra a saída para um cabo com rota (`pushOutput`).
- **Cabo de energia:** `CableBlock.POWERED`, ligado pelo painel a cada 10 ticks (`EnergyNetwork.scan` agora lista os cabos). Modelos `_powered` com `cable_powered.png` animado; faíscas no `animateTick`.
- **Assets:** `AssetGenerator.generateMachines2` (cabo energizado, vidro animado, esfriador com hélice). Receitas `furnace_cooler` e `item_cable` (8).
- **Testes:** `testFurnaceHeatAndCooler`, `testItemCableCarriesItems`, `testFurnaceOutputThroughItemCable`, `testEnergyCableGlows`.
- **Demo:** `-PcutsceneDemo=machines`:
  - esfriador, funil → cabo → fornalha → cabo → baú;
  - uma fornalha quente sem esfriador (quebra);
  - no log: lingotes chegando ao baú, calor 0 na fornalha com esfriador.
- **Comportamento conhecido:** um item sem destino espera no cabo (por exemplo, ouro esperando a fornalha terminar o ferro); com 6 itens parados o cabo enche e o funil espera.

Pedido de 2026-10-17 (v1.28.0; o usuário pulou a 1.27: cabo e Fornalha Elétrica) **concluído**:
- **Rede:** `energy/EnergyNetwork`.
  - `consumers()` faz uma busca a partir do painel (vizinhos diretos + cabos, até 256), refeita a cada tick.
  - `share()` reparte por igual, respeitando o espaço de cada um.
  - Interface `EnergyNetwork.Consumer` (`energySpace`, `receiveEnergy`).
- **Painel:** o `serverTick` reparte a geração entre as máquinas e a mochila (`PackTaker`). O Chip do Criativo enche tudo. `DATA_MACHINES` aparece na tela.
- **Cabo:** `energy/CableBlock` (`PipeBlock` com apótema 0,125), que liga em cabos, painéis e fornalhas (`connects`). Blockstate multipart (`cable_core` + `cable_side` girado) e modelo de item próprio.
- **Fornalha:** `ElectricFurnaceBlock` (`FACING`, `LIT`, luz 12, faíscas em `animateTick`).
  - `ElectricFurnaceBlockEntity`: entrada e saída, energia 4000, 4/tick, 100 ticks por item, receitas de `SMELTING`, XP guardado e entregue no `onTake` do slot de saída.
  - `ElectricFurnaceMenu` e `client/energy/ElectricFurnaceScreen`.
- **Assets:** `AssetGenerator.generateMachines` (cabo, lados, topo, frente e frente acesa da fornalha). Receitas `cable` (8) e `electric_furnace`; tabelas de loot; picareta.
- **Testes:** `testCablesCarryPanelEnergy`, `testElectricFurnaceSmelts`.
- **Demo:** `-PcutsceneDemo=machines` (painel + cabos subindo um degrau + 2 fornalhas acesas; telas da fornalha e do painel com "Máquinas: 2").

Pedido de 2026-10-17 (v1.26.1: nível 2 da Mochila com Bateria, Bola Elétrica) **concluído**:
- **Níveis:** `AccessoryLevel.maxLevel` / `xpToNext` agora incluem a mochila (`BATTERY_XP_TO_LEVEL_2` = 30). O XP vem de `ElectricForm.gainXp`, 1 a cada `XP_TICKS` (400) na forma, contados em `AccessoryInventory.electricTicks`. `AccessoryLeveling.celebrate` tem a mensagem `message.otherside.battery_ball`. As linhas do painel de nível são `accessory_level.otherside.battery_pack.*`.
- **Bola Elétrica (servidor):**
  - `ElectricForm.isBall` (forma + nível ≥ 2).
  - `shock()` a cada `SHOCK_EVERY` (10) ticks: 1 de dano (tipo `LIGHTNING_BOLT`, causado pelo jogador) em tudo a até `BALL_RADIUS` (3) blocos. `shocks()` poupa animais do próprio dono, aliados, armor stands e jogadores protegidos.
  - Velocidade +200% e voo 0,15. `setModifier` troca o valor do modificador quando o nível muda.
- **Cliente:** `ElectricClient.onRenderPlayer` / `onRenderHand` escondem o corpo e a mão. `ball()` desenha discos virados para a câmera, arcos na superfície e arcos até os alvos logo após cada choque, e há mais faíscas.
- **Teste:** `testElectricBall`.
- **Demo:** `-PcutsceneDemo=energy` agora termina com a Bola Elétrica entre 3 husks (no log, cada um perde ~4,7 de vida em ~2 s) e uma vaca fora do alcance (intacta).

Pedido de 2026-10-17 (v1.26.0: Mochila com Bateria, Painel Solar com HUD e chips, Forma de Energia no G) **concluído**:
- **Pacote `energy/`:**
  - `Energy` registra o block entity e o menu (primeiros do mod).
  - `SolarPanelBlock` + `SolarPanelBlockEntity`:
    - `ItemStackHandler` de 4 slots (mochila + 3 chips);
    - `sunlight()` (dia, céu aberto, chuva ×0,6, trovoada ×0,3) e `rate()` = 4/tick × sol × (1 + chips);
    - Chip do Criativo enche na hora;
    - `ContainerData` com carga, taxa, sol e criativo.
  - `SolarPanelMenu` (`IMenuTypeExtension`); `BatteryPackItem` (componente `OtherSide.CHARGE`, capacidade 6000, barra); `ChipItem` (`boost` e `creative`).
- **Forma de Energia:** `accessory/ElectricForm`.
  - Velocidade +120% (`ADD_MULTIPLIED_BASE`), voo pelo atributo `CREATIVE_FLIGHT` e velocidade de voo 0,1. Gasta 2/tick, tirados a cada 10 ticks.
  - Sem dano de queda; queda lenta ao terminar no ar. O servidor corta o voo acima de 13 blocos.
  - Estado `electric` no `AccessoryInventory`, sincronizado no `AccessoryPayloads.Sync` (novo campo). Payload `Electric` do cliente para o servidor.
- **Cliente:**
  - `client/accessory/ElectricClient`:
    - tecla: o G dos tentáculos chama `onBackKey` quando a mochila é a de bateria;
    - trava de altura em 10 blocos (no `PlayerTickEvent.Pre`), faíscas, estalos, zumbido (`Hum`);
    - raios desenhados com `RenderType.lightning` no `AFTER_ENTITIES`;
    - HUD da bateria e borda elétrica.
  - `client/renderer/ElectricAuraLayer`: mochila 3D nas costas (`renderStatic` FIXED) e a aura (`energySwirl` com `textures/entity/electric_aura.png` sobre o modelo `PLAYER_INNER_ARMOR`).
  - `client/energy/SolarPanelScreen`, desenhada sem textura.
- **Assets:** `AssetGenerator.generateEnergy` (topo, lado e base do painel, chips, peças da mochila, aura). Modelos `block/solar_panel.json` e `item/battery_pack.json` (3D). Receitas `solar_panel`, `battery_pack` e `efficiency_chip`; tabela de loot; tag de picareta.
- **Testes:** `testSolarPanelChargesBatteryPack`, `testEnergyForm`.
- **Demo:** `-PcutsceneDemo=energy` (painel no mundo, tela, Chip do Criativo, mochila nas costas, forma de costas e de frente, voo travado em 10,12 blocos, HUD).

Pedido de 2026-10-17 (v1.25.0: sem névoa; slot do livro; Grimório: A Verdade do Potencial; magias de Grimório) **concluído**:
- **Névoa removida:** `client/SpiritMist.java`, a partícula `spirit_mist`, as texturas e o gerador foram apagados.
- **Slot:** `Accessories.GRIMOIRE` (índice 3, `SLOTS` = 4) e a tag `accessories/grimoire`. No `AccessoryPanel`, `HEIGHT` 98 e o slot fica em {7, 74}, com o ícone `textures/gui/accessory/grimoire.png`.
- **Item:** `item/GrimoireItem` (campo `power` 1.3), `OtherSide.GRIMOIRE`, receita `recipe/grimoire.json`.
  - Modelo 3D escrito à mão: `models/item/grimoire.json`.
  - Texturas de `AssetGenerator.generateGrimoire`: `grimoire_cover`, `grimoire_parts`, `entity/grimoire_book` (layout do livro da mesa de encantamento) e o ícone do slot.
- **Poder:**
  - `Magic.power(player, spell, level)` = `spell.power(level) * grimoirePower`; o Escudo usa o amplificador a partir do poder.
  - Treino: `Magic.GRIMOIRE_TRAINING` = 2 (XP e Prática por lançamento).
- **Origem das magias:** `Magic.grimoirePos` (à direita 0,95, à frente 0,2, altura 1,35, girando com o corpo) e `castOrigin`. `fromGrimoire` solta partículas e manda o payload `MagicPayloads.GrimoireCast` (só para quem tem o canal; o jogador simulado do GameTest não tem).
- **Livro flutuando:** `client/GrimoireRenderer.java` (RenderLevelStageEvent AFTER_ENTITIES, `BookModel` vanilla com a textura própria, de pé com Z 80°, página virada e brilho `eyes` ao lançar). Desenhado para todos os jogadores.
- **Magias novas:** `Spell.FLAME`, `GUST` e `FROST` com `grimoire = true` (ramo à esquerda: FLAME → GUST / FROST). `Magic.cast` recusa sem Grimório (`message.otherside.no_grimoire`). Os helpers `aim` e `beam` são compartilhados.
- **Tela e HUD:** marca do Grimório nos nós, linha "Só com um Grimório equipado" e bônus no painel, valores com o bônus. O HUD e o seletor escurecem magias sem Grimório.
- **Testes:** `testGrimoireBoostsMagic` (novo); o teste do slot de cabeça agora conta 4 slots.
- **Falha intermitente da Espada Ancestral resolvida (só nos testes):** `testPetStrikesFiveTimesOnly` (e às vezes `testPetAttacksWhatOwnerHits`) falhava com `left=4` porque a espada, ao circular o alvo a 2,2 blocos, saía da área `empty3x3` para um chunk vizinho que o servidor de GameTest não atualiza, e congelava ali (`tickCount` parado em 35). No jogo isso não acontece, porque os chunks em volta do jogador são atualizados. Os 4 testes da espada agora rodam no centro da `flat17`; foram 5 rodadas seguidas com 91/91. O código da espada não mudou.
- **Demo:** `-PcutsceneDemo=magic` agora também tira `grimoire_back`, `grimoire_front`, `grimoire_cast`, `grimoire_first_person`, `grimoire_inventory` e `grimoire_tree`.

Pedido de 2026-10-16 (v1.24.3: Alma; receita da tesoura; Guardião fora da Espiritual; névoa; Grimório em árvore; HUD que se esconde; sprites da Mochila e do Grimório) **concluído**:
- **Alma:** `OtherSide.SOUL`. O drop está em `SpiritDimension.onDrops` (LivingDropsEvent, qualquer `Mob` morto na Espiritual: 1, ou 2 com chance de 1/4). A receita é `data/otherside/recipe/otherside_from_souls.json` (sem forma). A textura vem de `AssetGenerator.generateSoul`.
- **Guardião:** `SpiritDimension.keptOut` / `onJoin` cancelam o `EntityJoinLevelEvent` do `StoneSentinelEntity` na Espiritual.
- **Névoa:** `client/SpiritMist.java` (partícula `otherside:spirit_mist`, registrada em `SpiritWeather.PARTICLES`). Texturas em `AssetGenerator.generateSpiritMist`. São 3 nuvens por tick com "Todas" e 1 com "Reduzidas".
- **Árvore de magias:**
  - `Spell` ganhou `parent()`, `treeX` e `treeY`; `MagicData.rooted` bloqueia aprender sem a magia-mãe.
  - `MagicScreen` foi reescrita: árvore com arrastar e zoom, grade, ramos com fluxo de luz, nós em disco, a raiz (livro) com dentes girando, tooltip e painel à direita. As linhas de requisito ficam reservadas logo acima dos botões.
- **HUD:** em `MagicClient.tickHud`, o HUD desce depois de `HUD_IDLE_TICKS` (100) sem uso. Conta como uso: seletor aberto, mana não cheia, alguma recarga ativa ou mudança de XP, magia, nível ou Prática.
- **Sprites:** `textures/item/tentacle_pack.png` e `magic_book.png` agora são desenhos do usuário; o AssetGenerator não gera mais esses dois.
- **Testes:** `testSpellTreeNeedsParent`, `testSoulsAndScissorsRecipe` (inclui `keptOut`).
- **Demos:**
  - `-PcutsceneDemo=magic` agora inclui `magic_hud_after_use`, `magic_hud_hidden` e `magic_tree`, com os sprites novos na hotbar.
  - `-PcutsceneDemo=portal` agora mata um husk e registra no log as almas e os Guardiões; inclui também `portal_mist` em terra firme.

Pedido de 2026-10-16 (v1.24.2: `/weather` na Espiritual com chuva e Força das Almas; raízes com mais movimento e textura; todos os mobs ciano e transparentes) **concluído**:
- **`/weather`:**
  - O `/weather` do vanilla sempre muda o clima do Overworld (`server.overworld()`), então o que a 1.24.1 dizia estava errado.
  - `SpiritWeather.registerCommands` (RegisterCommandsEvent) registra de novo os ramos clear/rain/thunder e adiciona `soul_force`. O Brigadier funde as árvores e o comando novo substitui o vanilla.
  - Na Espiritual: `setExact` grava o clima direto no `Data`, sem a escala ÷4 / ×1,5. `clear` chama `calm`. Fora dela, o comportamento é o do vanilla.
- **Raízes:** `AssetGenerator.generateSpiritRoots` reescrito (borda, grão, veio, raízes médias, radículas, capilares, nós e esporos, `putRoot`). O shader `rendertype_spirit_roots.fsh` tem balanço duplo, contorção, pulsos e nós pulsando; os pixels com mais vermelho em relação ao verde contam como nós.
- **Fantasmas:** `SpiritDimension.isSpiritGhost` = qualquer `Mob` (substitui `isSpiritMonster`). Os animais continuam escondidos sem os óculos. Tinta ciano em `GhostBuffers.Tint`, e luz mínima de bloco 12 (`SpiritClient.glow`) para continuarem visíveis no escuro.
- **Testes:** `testWeatherCommandInSpirit` (novo); o teste dos fantasmas passou a cobrir todos os mobs. `testPetStrikesFiveTimesOnly` agora checa o resultado várias vezes até passar, em vez de num tick fixo (falhava às vezes quando o servidor estava lento).
- **Demo:** `-PcutsceneDemo=portal` agora põe aldeão, husk, borboleta e golem à frente e liga chuva e Força das Almas via `/weather` (`portal_ghosts_rain`).

Pedido de 2026-10-16 (v1.24.1: seletor Alt+rodinha, Grimório em tela cheia, Prática de Magia, custos maiores; Chave do Portal e portal do templo; templo sem neve; raízes animadas; mais chuva e Força das Almas na Espiritual) **concluído**:
- **Magia:**
  - **Prática:** `MagicData.practice`, níveis via `pointsToNext(l) = 3 + l/2`. `Spell.practice` (0/10/20/30/40) e `practiceFor(level)` (+5 por nível). XP: `costFrom` = aprender + 10 por nível.
  - **Seletor:** `MagicClient.onScroll` (Alt + rodinha, cancela a rolagem da hotbar) e `renderSelector`.
  - **Grimório:** `MagicScreen` em tela cheia, com cabeçalho, linhas e ícones que se ajustam à altura.
- **Portal:**
  - `block/SpiritPortalBlock` (eixo, sem colisão, quebra sem moldura) e `item/PortalKeyItem` (drop garantido do `StoneSentinelEntity`).
  - `world/GuardianTemple.openPortal` preenche a abertura fechada (até 64 blocos) aqui e no mundo gêmeo. A viagem é `SpiritDimension.travelByPortal` (sem fenda; cooldown enquanto o jogador continua no portal).
  - O arco do templo fica no lado norte: x 14–18, y 1–7, z 2 do NBT.
- **Neve:** o templo não tinha neve no NBT; ela vem da geração do mundo. `GuardianTemple` limpa neve e neve fofa na caixa do templo (+3 de altura) no `ChunkEvent.Load` e a cada 600 ticks.
- **Raízes animadas:** shader próprio `assets/otherside/shaders/core/rendertype_spirit_roots.*` (cópia do translúcido vanilla com balanço e brilho por `GameTime`), registrado em `OtherSideClient.registerShaders`. Não substitui nenhum shader do vanilla.
- **Clima da Espiritual:** `world/SpiritWeather.java`.
  - Troca `levelData`/`serverLevelData` da dimensão (access transformer `public-f`) por `SpiritLevelData`, com clima próprio salvo em `otherside_spirit_weather`.
  - Períodos secos ÷4, chuvas ×1,5.
  - Força das Almas: `startWind` / `blow`, payload `WindSync`, partícula `otherside:soul_wisp`. No cliente, `client/SoulWindClient.java` (rastros, chamas de alma, som).
- **Verificação:** `-PcutsceneDemo=portal` (novo: templo, portal fechado/aberto, travessia, Força das Almas, raízes em dois momentos); `-PcutsceneDemo=magic` agora mostra o Grimório novo e o seletor.
- **Testes:** `testMagicPracticeGatesSpells`, `testPortalOpensClosedFrame`, `testTempleSnowIsCleared`, `testSpiritRainIsMoreFrequent`, `testSoulForceDragsAnimals`; o drop do Guardião agora checa a chave.
- **Pendente:** a textura do portal se repete bloco a bloco (dá para fazer uma maior e contínua).

Pedido de 2026-10-16 (v1.24.0: sistema de magia, Casa Abandonada, raízes ciano e biomas cinza na Espiritual) **concluído**:
- **Magia (servidor):** pacote `magic/`.
  - `Spell` (enum: custo, recarga, preço, `power(level)`).
  - `MagicData` (attachment `otherside:magic`, `copyOnDeath`: mana, mana máxima e crescimento, XP, níveis, magia escolhida).
  - `Magic`: lançar, treinar, regenerar mana, sincronizar.
  - `MagicPayloads`: `Sync` e `Action` (CAST / TRAIN / SELECT).
- **Livro:** `item/MagicBookItem.java` (`otherside:magic_book`), textura em `AssetGenerator.generateMagicBook`.
- **Cliente:** `client/magic/MagicClient.java` (teclas F6 e V, cópia dos dados, camada de HUD `magic_hud` acima da hotbar) e `client/magic/MagicScreen.java` (Grimório).
- **Casa Abandonada:** `AssetGenerator.buildAbandonedHouse` gera `structure/abandoned_house.nbt` (11x9x9).
  - Estrutura `sunken_jigsaw` em `#minecraft:is_taiga` (spacing 24, separation 8).
  - Baú com o loot `chests/abandoned_house` (Livro de Magia garantido).
- **Espiritual:**
  - raízes em ciano com alfa até 0,45 (`generateSpiritRoots`);
  - `client/SpiritColors.java` registra de novo as cores de grama, plantas e folhas do vanilla, deixando-as cinza quando o jogador está na Espiritual.
- **Verificação:** `-PcutsceneDemo=magic` (novo, `MagicDemo`): casa por fora e por dentro, leitura do livro (HUD), Grimório, Disparo Arcano e Raízes Espirituais em husks.
- **Testes:**
  - GameTests: `testMagicBookUnlocksMagic`, `testArcaneBoltSpendsManaAndGivesXp`, `testSpellTrainingAndManaGrowth`, `testAbandonedHouseHoldsMagicBook`;
  - unitário: `testAbandonedHouseIsUpToDate`;
  - `testPetStrikesFiveTimesOnly` ficou mais robusto (falhou uma vez de forma intermitente).
- **Atenção:** depois de `generateAssets`, rode os testes de novo se uma estrutura nova não for achada (o `processResources` roda antes do gerador).

Pedido de 2026-10-16 (v1.23.2: raízes da Espiritual, spawn do Morcego Vermelho, mobs hostis fantasmas) **concluído**:
- **Raízes:** `client/SpiritRoots.java` substitui os shaders de terreno (o pacote `resourcepacks/spirit_roots` e o `SpiritRoots` uniform foram removidos).
  - **Malha:** uma malha por seção de 16³ perto da câmera (3 seções para os lados, 2 para cima e para baixo), com quads sobre as faces de blocos cheios abertas para o ar.
  - **Atualização:** reconstruídas aos poucos no tick do cliente (as 27 seções em volta do jogador com mais frequência), e de novo no `ChunkEvent.Load`.
  - **Desenho:** no estágio `AFTER_BLOCK_ENTITIES` (antes da água), com o shader `rendertype_translucent` do vanilla, então segue luz e neblina.
  - **Textura:** `textures/environment/spirit_roots.png`, um bloco de 8x8 blocos sem emenda, gerado em `AssetGenerator.generateSpiritRoots`.
  - **Verificado com o Sodium 0.8.13 no cliente de dev** (jar copiado para `run/mods`, depois removido): sem erro e com as raízes visíveis.
- **Morcego Vermelho:** `biome_modifier/red_bat_spawns.json` com peso 6 e grupos de 2 a 5.
  - **Diagnóstico:** `-PcutsceneDemo=bats` (novo, `BatProbe`) conta morcegos e morcegos vermelhos por 2 minutos. Antes: cerca de 8 morcegos para 1 vermelho.
- **Mobs hostis:** `SpiritDimension.isSpiritMonster` (`Enemy`). O `SpiritClient.onRenderLiving` sempre os desenha pelo `GhostBuffers`.
- **Verificação:** `-PcutsceneDemo=spirit` agora tira `spirit_roots.png` (olhando para o chão) e põe um husk entre os animais.

Pedido de 2026-10-16 (v1.23.1: correções do Sodium, escudo, espada, rato, arena do Guardião; textura do tronco; cutscenes novas) **concluído**:
- **Sodium:** os shaders de terreno das raízes foram movidos para `resources/resourcepacks/spirit_roots/` (pacote interno).
  - `SpiritClient.addPackFinders` só o adiciona se `sodium`, `embeddium`, `iris` e `oculus` não estiverem carregados (`terrainRendererLoaded`).
  - O erro era do `Sodium-ResourcePackScanner` ("replaces terrain shaders, which are not supported"), visto no log da instância de teste.
- **Parry:** `SentinelShieldItem.PARRY_TICKS = 4` (0,2 s) e `RAISE_COOLDOWN = 20`, aplicado em `releaseUsing`.
- **Pose de defesa do escudo:** `tools/bbmodel_item_to_json.py` calcula o `sentinel_shield_blocking.json` a partir da pose do escudo vanilla (`VANILLA_BLOCKING`, `vanilla_pose()`), com o modelo em 0,75 do tamanho.
- **Espada Ancestral:** `BladeFamiliarEntity.STRIKES_PER_HIT = 5`, `strikeAt(target)`. O `HurtByTargetGoal` e a reação ao jogador ferido foram removidos.
- **Flesh Rat:** `FleshRatModel` usa `RenderType::entityCutout` (com culling) em vez do padrão sem culling.
- **Tronco Seivoso:** `textures/block/sap_log.png` é a textura desenhada à mão. O `AssetGenerator.generateSapTextures` tira dela o `sap_log_vein.png` (pixels azuis e roxos), que brilha por cima.
- **Cutscenes:** `CutsceneKind.PORTAL_GUARDIAN` e `BONE_NIGHTMARE` (títulos em `textures/gui/cutscene/`), detectadas em `BossCutscene.scan`.
  - No servidor, `introHold` segura os ataques até o fim (`BossIntro.PORTAL_GUARDIAN_TICKS` / `BONE_NIGHTMARE_TICKS`).
- **Guardião:** `RETURN_AFTER_NO_HIT` = 1 minuto, qualquer mob conta (`onLandedHit`). Tem `keepInArena` (`ARENA_RADIUS` 20, `ARENA_HEIGHT` 10).
- **Verificação:**
  - `-PcutsceneDemo=guardian_intro` e `-PcutsceneDemo=nightmare_intro` (novos);
  - `-PcutsceneDemo=guardian` agora termina com o Flesh Rat de perto.
- **Testes:** `testPetStrikesFiveTimesOnly`, `testGuardianStaysInArena`, `testGuardianAnyHitCountsAndIntroHold`; o do parry agora checa a recarga.

Pedido de 2026-10-16 (v1.23.0: modelo do Guardião do Portal, escudo novo, raízes/neblina/animais na Espiritual, Óculos Etéreos) **concluído**:
- **Guardião do Portal** = o `StoneSentinelEntity` (o id continua `stone_sentinel`; só o nome exibido mudou).
  - **Modelo:** `blockbench/portal_guardian.bbmodel`, convertido por `tools/bbmodel_to_java.py` em `PortalGuardianGeometry`, `PortalGuardianAnimations` e `portal_guardian.png`. O brilho é derivado no `AssetGenerator.generateSentinelTextures`.
  - **Animações novas:** `tools/author_guardian_animations.py` grava `andar`, `correndo`, `pancada` e `espinhos` dentro do .bbmodel. Para refazer, rode o autor e depois o conversor.
  - **Estados × animações:** `client/model/PortalGuardianModel.java`.
    - Despertar esticado em 40 ticks.
    - Investida por trechos (impacto no tick 10).
    - Cansaço com o meio esticado pelo `TIRED_LENGTH`, que agora é sincronizado (`getTiredTicks`).
    - Andar via `animateWalk`, misturado ao `parado`.
  - **Escudo no antebraço:** `StoneSentinelRenderer.ShieldLayer`.
    - Desenha o item com `ItemDisplayContext.NONE`, preso pela face de trás ao lado externo do antebraço (base `STRAP` calculada para a pose de guarda), em escala 1.9.
    - Os antigos `StoneSentinelModel` e `SentinelShieldItemRenderer` foram removidos.
- **Escudo (item):** `tools/bbmodel_item_to_json.py` converte `blockbench/guardian_shield_item.bbmodel` em `models/item/sentinel_shield.json`, `sentinel_shield_blocking.json` e `textures/item/guardian_shield.png`.
  - As poses de primeira pessoa foram ajustadas no script (`HELD` / `BLOCKING`), porque a do arquivo deixava o escudo fora da tela.
- **Espiritual — raízes:** os shaders `rendertype_solid`, `cutout` e `cutout_mipped` foram sobrescritos em `assets/minecraft/shaders/core/`, com o padrão em `include/otherside_spirit_roots.glsl`.
  - O padrão é procedural, em pixels de 1/16 e preso à posição dentro da seção (repete a cada 16 blocos).
  - Liga pelo uniform `SpiritRoots`, definido em `client/SpiritClient`.
  - Incompatível com Sodium/Iris: eles trocam os shaders de terreno, então as raízes não aparecem, mas nada quebra.
- **Espiritual — neblina e animais:**
  - Neblina: `SpiritClient.onRenderFog`, até 40 blocos.
  - Animais: `SpiritDimension.isSpiritCreature` define quais somem (no cliente, `setInvisible` a cada tick e o render cancelado).
  - Com os óculos, `client/GhostBuffers.java` redesenha cada camada como `entityTranslucent` da mesma textura, tingida de azul. Os campos do `RenderType` foram abertos no access transformer.
- **Óculos Etéreos:** `item/EtherealGogglesItem.java` (tag `accessories/head`), `client/renderer/EtherealGogglesLayer.java`, texturas em `AssetGenerator.generateEtherealGoggles`.
- **Verificação:**
  - `-PcutsceneDemo=guardian` (novo): estados de perto, de lado, andando e o escudo na mão.
  - `-PcutsceneDemo=spirit`: agora também mostra os animais sem e com os óculos.
- **Testes:** `testEtherealGogglesAndHiddenSpiritAnimals`, `testGuardianTiredLengthIsSynced`.
- **Pendente:**
  - com o escudo enorme, em algumas poses (cansado, impacto da pancada) ele fica de lado atrás do corpo, pelas poses das animações prontas;
  - a tesoura, o Suborno e os óculos ainda não têm receita nem drop.

Pedido de 2026-10-16 (v1.22.0: Dimensão Espiritual + correções) **concluído**:
- **Dimensão:**
  - `data/otherside/dimension/spirit.json` usa o gerador `noise` com `minecraft:overworld` + `multi_noise` overworld, então o mundo sai igual com a mesma semente.
  - `dimension_type/spirit.json` é igual ao do Overworld, com `effects` = `otherside:spirit`.
- **Espelho:** `world/SpiritDimension.java`.
  - **Eventos que marcam posições:** quebra, colocação (inclusive múltipla), ferramenta, clique direito em bloco (o bloco, os de cima e de baixo e o da face) e explosão.
  - **Fim do tick:** `flush` copia o estado final com flags `UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE`. Se o chunk espiritual não está carregado, guarda em `SpiritDimension.Pending` (SavedData `otherside_spirit_mirror` no Overworld).
  - **Carregamento:** `ChunkEvent.Load` da Espiritual põe o chunk na fila, e o que esperava é aplicado no próximo `flush`.
- **Viagem:**
  - `SpiritDimension.travel` / `arrival`: mesmo x/z/y ou o espaço livre mais próximo, via `changeDimension` + `DimensionTransition`.
  - A primeira visita a uma área gera os chunks lá na hora, como os portais do Nether.
- **Rasgo:** `entity/SpiritRiftEntity.java` (não é salvo).
  - Abre em 14 ticks, dura 12 s e fecha em 16 ticks; o de saída dura 2 s.
  - Leva o jogador que entrar na caixa dele.
  - Desenho: `client/renderer/SpiritRiftRenderer.java` (halo, vórtice translúcido + aditivo girando ao contrário, borda crepitante).
  - Texturas `spirit_rift_void` / `spirit_rift_glow`.
- **Tesoura:** `item/OthersideItem.java` (id `otherside:otherside`); pixel art em `AssetGenerator.generateSpiritTextures`.
- **Visual escuro:** `client/SpiritEffects.java`.
  - Lightmap × (0.6, 0.55, 0.78) e neblina violeta.
  - Céu próprio: domo e 1800 estrelas em VertexBuffer feitos uma vez, sol e lua violeta, sem nuvens e sem nascer do sol.
- **Correções:**
  - `butterfly_spawns` (peso 80, 3–6, mais biomas);
  - `flesh_lab` com `otherside:sunken_jigsaw` (raio 13–19, ±3) e sem pântano;
  - `fallen_tree` com `rarity_filter` 64;
  - `Accessories.equipFromHand` removido, e os itens não equipam no `use`.
- **Testes:**
  - `testOverworldChangesReachTheSpiritDimension`: o servidor de GameTest (mundo plano) não carrega dimensões de datapack, então o Nether faz o papel de destino em y=64.
  - `testOthersideCutsARiftInFront` e `testRightClickDoesNotEquipAccessories`.
- **Verificação:** `./gradlew runClient -PcutsceneDemo=spirit`.
  - Procura uma clareira, constrói um pilar de ouro e cava como jogador, corta o rasgo, entra, fotografa e volta.
  - Confirmado: o pilar aparece na Espiritual.
  - Fotos em `run/screenshots/spirit_*.png`.
- **Pendente:**
  - mudanças naturais do Overworld não são copiadas;
  - a tesoura e o Suborno ainda não têm receita nem drop;
  - não testei num servidor dedicado com vários jogadores.

Pedido de 2026-10-16 (v1.21.2: sprites, modelo e animação das asas, bolinha de carregamento) **concluído**:
- **Sprites:** grades de pixel art no `AssetGenerator`, usando `pixelArt(grade, palette(...))` e `blitGrid`.
  - Fada e Fada Sombria (mesma grade, paletas diferentes), Corpo de Borboleta, Asas de Morcego e Asa de Morcego Vermelho.
  - Os rascunhos em Python que geraram as grades não ficaram no projeto; a grade no Java é a fonte.
- **Asas no corpo:** `client/model/BatWingsModel.java`.
  - Partes: `left_wing`/`right_wing` (braço + membrana interna 8x13 + nó do pulso) e `left_hand`/`right_hand` (dedo principal + garra + membrana 12x14).
  - Textura 64x32: as membranas vêm das grades `inner` e `hand`; a face sul é o espelho da norte (as duas caem nos mesmos texels).
  - Animação em `setupAnim(state, partial, limbSwing, limbSwingAmount, age)`: `elevation(t)` com `DOWNSTROKE` = 0.42, a mão dobra na subida e a borda gira (`xRot`).
  - `WingState` ganhou `amp`/`bank` e passou a contar a fase em batidas; a velocidade vem de `x - xo` (vale para outros jogadores).
- **Bolinha de carregamento:** `client/accessory/AccessoryHud.java` (camada de GUI `accessory_timers`).
  - Fada: payload `AccessoryPayloads.FairyStatus`, enviado por `FairyFlight.sync` só quando a fase muda.
  - Raio X: cooldown do item.
  - `FairyFlight.setForTesting` serve para demos e testes.
- **Verificação:**
  - `./gradlew runClient -PcutsceneDemo=hud` (novo): anéis voando, recarregando, brilho de pronto e inventário com os sprites. Fotos em `run/screenshots/hud_*.png`.
  - `-PcutsceneDemo=wings`: fotos das poses novas.
- **Pendente:**
  - a Visão Raio X e o Suborno do Poder ainda não têm receita nem drop;
  - as asas em primeira pessoa continuam sem aparecer.

Pedido de 2026-10-16 (v1.21.0: slot Cabeça, Visão Raio X, aba do criativo) **concluído**:
- **Slot Cabeça:** `Accessories.HEAD` = 2 (índice novo no fim, para os saves antigos manterem Costas = 0 e Lâmina = 1), com `SLOTS` = 3.
  - Tag `tags/item/accessories/head.json`.
  - O `AccessoryPanel` desenha Cabeça, Costas e Lâmina (`SLOT_POS` por índice; `HEIGHT` = 76) e usa o ícone `minecraft:textures/item/empty_armor_slot_helmet.png`.
  - O `AccessoryInventory.deserializeNBT` já redimensiona inventários salvos com 2 slots.
- **Visão Raio X:** `item/XRayMonocleItem.java` (id `xray_monocle`).
  - Servidor: `accessory/XRayVision.pulse` — raio de 24 blocos, revelação de 2 s, recarga de 15 s guardada como cooldown do item.
  - Payloads `XRayPulse` (cliente → servidor) e `XRayReveal` (servidor → quem usa).
  - Cliente: `client/accessory/XRayClient.java`.
    - Tecla Shift+R (`KeyModifier.SHIFT`, IN_GAME).
    - Acende o contorno só neste cliente, pela flag 6 com `setSharedFlag`, liberado no `accesstransformer.cfg`.
    - O roxo vem de um time no placar do cliente.
    - Pisca 6 ticks aceso, 2 apagado, e tem a camada de GUI `xray_flash`.
  - Modelo na cabeça: `client/renderer/XRayMonocleLayer.java` (armação, toco da ponte, haste, gema e lente com brilho em `RenderType.eyes`).
  - Texturas geradas em `AssetGenerator.generateXRayMonocle`.
- **Aba do criativo:** `OtherSide.OTHERSIDE_TAB` (id `otherside:otherside`), agrupada e com comentários. Os itens e o bloco de exemplo foram removidos, junto com os testes e os textos deles.
- **Verificação:** `client/cutscene/XRayDemo.java` (`./gradlew runClient -PcutsceneDemo=xray`).
  - Fotos em `run/screenshots/xray_*.png`: monóculo no rosto, painel com o slot Cabeça, contornos através de uma parede de pedra, contornos sumindo e recarga.
- **Testes:** `testHeadSlotHoldsXRayVision` e `testXRayRevealsCreaturesThenRecharges`.
- **Pendente:**
  - a Visão Raio X e o Suborno do Poder ainda não têm receita nem drop;
  - não verifiquei os contornos num servidor dedicado com vários jogadores (devem aparecer só para quem usa).

Pedido de 2026-10-16 (v1.20.0: níveis dos acessórios, Fada Sombria, Suborno do Poder) **concluído**:
- **Nível no item:** componente `otherside:accessory_level` (`accessory/AccessoryLevel.java`, um record com `level` e `xp`).
  - As regras ficam em `maxLevel`/`xpToNext`: a Fada vai até o nível 2 com `FAIRY_FLIGHTS_TO_LEVEL_2` = 20; os outros acessórios ficam no nível 1.
  - O registro está em `OtherSide.DATA_COMPONENTS`.
- **Servidor:** `accessory/AccessoryLeveling.java`.
  - `flightSpent`: chamado pela `FairyFlight` quando os 30 s acabam.
  - `grantXp`: grava na pilha do slot se a companheira estiver equipada, ou nela mesma se estiver solta.
  - `bribe` (Suborno) e `celebrate` (efeitos da subida de nível).
- **Companheiras:** `CompanionEntity` ganhou o nível sincronizado (`LEVEL`), o progresso salvo em NBT e o `toItem` devolvendo o componente.
  - O `CompanionItem.useOn` copia o nível do item para a entidade.
  - O `Accessories.tickCompanion` espelha o nível do slot a cada tick. Novo `Accessories.slotOf`.
- **Fada Sombria:**
  - Voo: `FairyFlight.tickDark` (sem contagem).
  - Partículas e aura: `FairyEntity.isDark` / `spawnAura`, no cliente.
  - Visual: paleta escura no `FairyRenderer`, com uma esfera translúcida escura em volta do núcleo.
  - Ícone: `fairy_dark.png`, trocado pela propriedade `otherside:level` registrada no `OtherSideClient`.
- **Suborno do Poder:** `item/PowerBribeItem.java`; textura gerada em `AssetGenerator.generatePowerBribe`. O brilho vem de `ENCHANTMENT_GLINT_OVERRIDE`.
- **HUD:** `client/accessory/LevelHud.java`.
  - Tecla `KEY` (G, contexto GUI); a tecla dos tentáculos passou para o contexto IN_GAME.
  - Lê a tecla direto com `InputConstants.isKeyDown`, porque as KeyMappings não atualizam com uma tela aberta.
  - Cancela o tooltip (`RenderTooltipEvent.Pre`) e usa `AccessoryPanel.hoveredStack` para os slots do painel.
- **Verificação:** `client/cutscene/LevelDemo.java` (`./gradlew runClient -PcutsceneDemo=levels`). Fotos `run/screenshots/level_*.png`: Fada nível 1 e 2, HUD antes e depois do Suborno, subida de nível e aura de frente e de costas.
- **Testes:**
  - `testFairyEvolvesAfterTwentyFlights`, `testDarkFairyFlightHasNoLimit`, `testPowerBribeRaisesWornAccessory`, `testPlacedFairyKeepsItsLevel`;
  - o teste de voo da Fada agora também confere 1 de XP por voo gasto.
- **Pendente:**
  - o Suborno do Poder ainda não tem como ser obtido no survival (sem receita nem drop);
  - os outros acessórios ainda não têm níveis;
  - o HUD só foi visto pela demo (renderização forçada); falta segurar G com o mouse de verdade.

Pedido de 2026-10-16 (v1.19.0: Asas de Morcego) **concluído**:
- **Bug da animação:** a asa direita era uma cópia espelhada (`.mirror()`) que recebia a guinada (`yRot`) com o sinal trocado, então batia para dentro do corpo.
  - Agora ela usa as mesmas peças da esquerda, presas a uma base `right_base` girada 180°, e recebe os **mesmos ângulos** (`client/model/BatWingsModel.java`).
- **Pose dobrada nova:** a envergadura encolhe com `xScale`, as membranas descem pelas costas e as pontas dobram para cima, acima dos ombros.
- **Voo:**
  - Modificador próprio `Accessories.WINGS_FLIGHT`, ativo enquanto as asas estão nas costas. Não usa mais a `FairyFlight`.
  - O timer da Fada fica parado enquanto as asas estão equipadas.
  - Saiu o `hadWings` do `AccessoryInventory`.
- **Planar:**
  - `Accessories.glideBoost` (+0,7 ao abrir) e `glideThrust` (+0,04 por tick, até `GLIDE_TOP_SPEED` = 1,6 bloco/tick).
  - Rodam no cliente, em `BatWingsClient.toggleGlide` e `onClientTick`, porque é o cliente que move o jogador.
- **Efeitos** (só no cliente, para todo jogador com asas à vista), em `BatWingsClient.animate`:
  - poeira `DustColorTransitionOptions` carmesim → preto;
  - rastro nas pontas;
  - explosões ao abrir a planada e ao levantar voo.
  - As veias brilham pela `BatWingsLayer`, com `RenderType.eyes` e a textura `bat_wings_glow.png` (gerada no `AssetGenerator`).
- **Verificação:** `client/cutscene/BatWingsDemo.java` (`./gradlew runClient -PcutsceneDemo=wings`).
  - Usa uma plataforma de barreira no alto, que é removida no final.
  - Tira fotos das asas dobradas, batendo e planando: `run/screenshots/wings_*.png`.
  - O log registra a velocidade: 0,75 → 1,6 em cerca de 20 ticks.
- **Testes:** `testBatWingsFlightAndGlide` (voo continua depois de 30 s) e `testBatWingsGlideSpeedsUp` (novo).
- **Não testado:** asas em primeira pessoa (continuam sem aparecer); planar num servidor dedicado.

Pedido de 2026-10-16 (v1.18.1: geração natural do Fosso do Pesadelo) **concluído**:
- **Verificação:** `client/cutscene/PitProbe.java` (`./gradlew runClient -PpitProbe`).
  - Abre o mundo `PitProbe`, que é uma cópia do "New World" sem `region/`, `entities/`, `poi/`, `DIM*` e `data/`, para tudo gerar do zero. Recrie a cópia antes de cada rodada.
  - Localiza fossos em 49 pontos, mede água e terreno em volta da borda e visita 4. Em cada visita confere a água dentro e o boss dormindo no altar, e tira um screenshot.
  - Resultados e fotos: `run/screenshots/pit_probe_report.txt` e `pit_probe_*.png`.
- **Problemas achados na v1.18.0:**
  - Fosso dentro de rio: as velas, lanternas e escadas viravam fontes de água (waterlogging).
  - Encostas: o morro cobria o fosso ou a parede ficava exposta.
  - Água acima da borda: 1 caso em 41.
- **Correção:** `worldgen/SunkenJigsawStructure.java`, tipo `otherside:sunken_jigsaw`, registrado em `OtherSide.STRUCTURE_TYPES`.
  - Envolve um `JigsawStructure` com `LiquidSettings.IGNORE_WATERLOGGING`.
  - Rejeita o lugar se as colunas de ruído em anéis de raio 17, 20 e 23 (16 pontos cada) tiverem água, chão mais de `max_rise` (2) acima ou mais de `max_drop` (4) abaixo do chão no centro.
  - Parâmetros em `worldgen/structure/nightmare_pit.json`. O `structure_set` passou para spacing 20 / separation 8.
  - Teste: `testNightmarePitNeedsDryLevelGround`.
- **Limitação:** riachos de 2 a 3 blocos de largura podem passar entre os pontos checados. Foi visto um passando abaixo da borda, sem inundar.

Pedido de 2026-10-16 (v1.18.0: boss voador + Morcego Vermelho + Asas de Morcego) **concluído**:
- **Boss:** `entity/BoneNightmareEntity.java`.
  - Crânio voador: atravessa blocos e paira em `HOVER_HEIGHT` acima do altar.
  - Mãos: `BoneNightmarePart` (PartEntity), com a posição sincronizada em `HAND_L`/`HAND_R`. Acertar uma mão não causa dano (`hurtHand`); projéteis no crânio fazem 50%.
  - Estados: dormindo, acordando, pairando, Chuva de Ossos, Mão Esmagadora, Palmas, Investida (só na fúria), voltando e morrendo.
  - Blocos arremessados: `entity/ConjuredBlockEntity.java`.
  - Visual: `client/model/BoneNightmareModel.java` (crânio e mão) e `client/renderer/BoneNightmareRenderer.java` (poses das mãos por estado; mão esquerda espelhada). Os blocos usam `ConjuredBlockRenderer`.
- **Estrutura:** `AssetGenerator.buildNightmarePit()` gera o `nightmare_pit.nbt`.
  - Cilindro de 33x14x33, com o boss em `NIGHTMARE_SPOT` (16,2,16).
  - Worldgen em `worldgen/*/nightmare_pit.json`: `start_height` -11 (afundado), `terrain_adaptation` none.
- **Morcego Vermelho:** `entity/RedBatEntity.java` (estende `Bat`) e `client/renderer/RedBatRenderer.java`.
  - Spawn: `neoforge/biome_modifier/red_bat_spawns.json`. Loot: `loot_table/entities/red_bat.json`.
  - A textura é o morcego vanilla recolorido (`AssetGenerator.generateBatTextures`).
- **Asas de Morcego:** `item/BatWingsItem.java`; tag `accessories/back`; receita `recipe/bat_wings.json`.
  - Voo: o `FairyFlight` agora aceita qualquer fonte (Fada ou Asas), via `Accessories.tickBatWings` (na v1.19.0 as Asas passaram a ter voo próprio, sem limite).
  - Planar: payload `AccessoryPayloads.Glide` e `Accessories.setGliding`. O servidor religa a flag de elytra a cada tick, porque o vanilla a desliga sem elytra no peito.
  - Cliente: `client/accessory/BatWingsClient.java` (tecla de correr no ar e estado da animação) e `client/renderer/BatWingsLayer.java` + `client/model/BatWingsModel.java` (camada no corpo do jogador).
- **Demo:** `client/cutscene/NightmareDemo.java` (`-PcutsceneDemo=nightmare`): procura um lugar seco, coloca o fosso e tira as screenshots.
- **Não testado:**
  - planar num servidor dedicado;
  - asas em primeira pessoa (não aparecem).
- **Risco** (resolvido na v1.18.1): um fosso gerado ao lado de um lago ou rio mais alto que a borda podia encher de água.

Pedido anterior (estrutura do usuário + modelo só com escudo) concluído em v1.17.0:
- **Estrutura:** é o `portal_temple.nbt` do usuário (cópia em `src/test/resources/structures/`). `AssetGenerator.buildSentinelTemple` o lê, grava como DataVersion 3955 e coloca o boss em `SENTINEL_SPOT` (16,2,18), em cima do estrado. O portal fica na borda norte, atrás do boss.
- **Modelo:** `StoneSentinelModel` refeito só com o escudo (filho do corpo, as duas mãos seguram; `holdShield`), com elmo de chifres e ombreiras. A textura nova sai de `generateSentinelTextures`.

Pedido anterior (novo boss + estrutura) concluído em v1.16.0:
- **Boss:** `entity/StoneSentinelEntity.java`.
  - Escudo: só as costas tomam dano, e mesmo assim 20% são bloqueados (`hurt`/`isFromBehind`).
  - Estado cansado: `STATE_TIRED`.
  - Habilidades: pancada, investida, golpe sísmico e espinhos (`EvokerFangs`).
  - Fúria abaixo de 50% de vida.
  - Volta para casa depois de 5 min sem acertar um jogador; o contador é zerado em `OtherSide.onLivingDamaged`.
- **Visual:** `client/model/StoneSentinelModel.java` (poses procedurais) e `client/renderer/StoneSentinelRenderer.java` (camada de brilho).
- **Estrutura:** JSONs em `worldgen/*/sentinel_temple.json` (substituída na v1.17.0 pela estrutura do usuário). Bioma: só picos (`tags/worldgen/biome/has_structure/sentinel_temple.json`).
- **Escudo:** `item/SentinelShieldItem.java` (parry em `onIncomingDamage`) e `client/renderer/SentinelShieldItemRenderer.java` (modelo vanilla com textura própria).

Pedido anterior (Fada como orbe) concluído em v1.15.0: `client/renderer/FairyRenderer.java` desenha o orbe (núcleo, casca, 2 anéis, halo, faíscas); as partículas ficam em `FairyEntity.spawnOrbParticles`; texturas `fairy_orb`/`fairy_glow` geradas no `AssetGenerator`. O `FairyModel` foi removido.

Pedido anterior (ajustes) concluído em v1.14.0:
- **Tentáculos estilo Dr. Octopus:** pular duas vezes ergue o jogador. A altura vai de 1 a 5 blocos (segure pulo para subir, agache para descer), e pular duas vezes de novo desce devagar até o chão. Código em `client/accessory/TentacleClient.java`; as pernas em arco ficam em `TentaclePackRenderer`.
- **Clique direito equipa:** `Accessories.equipFromHand`, chamado em `CompanionItem.use/useOn` e `TentaclePackItem.use`. Agachado + clique no chão solta o companheiro.
- **Ícones do painel:** a mochila é gerada no `AssetGenerator` (`gui/accessory/back.png`); a espada usa o `minecraft:textures/item/empty_slot_sword.png`.

Pedido anterior (painel de acessórios) concluído em v1.13.0:
- **Painel de acessórios** (`accessory/`):
  - `Accessories`: slots, tags `tags/item/accessories/back|blade.json`, ticks, sync, rede e drops ao morrer.
  - `AccessoryInventory`: attachment do jogador.
  - `AccessoryPayloads`.
  - Desenho e cliques no cliente: `client/accessory/AccessoryPanel.java`. Não são slots do menu: o clique vai por payload, e no criativo vai por `CreativeSet`.
- **Companheiros equipados:** `CompanionEntity.isEquipped()`. O slot invoca o companheiro e ele some ao desequipar. Não é salvo e não toma dano.
- **Fada:** o estado do voo foi para o jogador (`accessory/FairyFlight.java`): READY -> FLYING (30s desde a decolagem) -> LANDING (espera tocar o chão) -> RECHARGING (15s).
- **Espada equipada:** Ciclone Ancestral (`BladeFamiliarEntity.cyclone`), com giro em `BladeFamiliarRenderer.setupRotations`.
- **Agente B-75:** estado `STATE_TENTACLES` (`tickTentacles`) e drop da `TENTACLE_PACK`. Os tentáculos são desenhados em `AgentB75Renderer.renderTentacles` com `client/renderer/TentacleRenderer.java`.
- **Mochila de Tentáculos:**
  - Item: `item/TentaclePackItem.java`.
  - Bônus no servidor: `Accessories.tickTentaclePack`.
  - Movimento (erguer com G, escalar): `client/accessory/TentacleClient.java`.
  - Visual nas costas: `client/renderer/TentaclePackRenderer.java`.

Pendente / ideias:
- **Testar no cliente:**
  - enquadramento da cutscene no templo/acampamento;
  - ouvir os dois temas numa luta real;
  - a árvore caída gerando em mundo novo;
  - escalar e se erguer com a mochila num servidor dedicado (no singleplayer foi visto pela demo);
  - os tentáculos em primeira pessoa não aparecem (só em terceira pessoa ou para outros jogadores).
- Texturas são placeholders geradas por código (borboleta, fada, caldeirão, seiva, tentáculos, mochila, ícones do painel); dá para trocar por arte própria nos mesmos arquivos.
- Templo do Sentinela: ver gerando de verdade num pico de montanha (só foi colocado pela demo e pelo GameTest); não tem cutscene nem música de boss ainda.
- Bug antigo encontrado (não corrigido): o Altar das Dunas exige ferramenta correta, mas não está na tag de picareta, então não dropa ao quebrar.

Ferramentas de verificação no cliente (abrem o mundo "New World"):
- `./gradlew runClient -PcutsceneDemo=blade` / `agent` -> screenshots da cutscene.
- `./gradlew runClient -PcutsceneDemo=saf` -> castelo da Saf posto ao lado: porta, Saf acordando, HUD, conversa, servidores, escada e arena. `saf_world` -> acha um castelo gerado e confere a Saf e o porão.
- `./gradlew runClient -PcutsceneDemo=angel` -> (num piso de quartzo em y 150 desde a 1.62.0) Little Angel posado (frente, lado, costas, com a espada roubada), depois a luta: subida ao céu, arena de nuvens, morte e volta ao chão. `angel_intro` -> a cutscene.
- `./gradlew runClient -PcutsceneDemo=showcase` -> screenshots de borboletas, seiva, caldeirão e fada + voo (restaura os blocos depois).
- `./gradlew runClient -PcutsceneDemo=sentinel` -> coloca o templo do Sentinela ao lado do jogador, fotos das poses do boss e do escudo, e restaura os blocos.
- `./gradlew runClient -PcutsceneDemo=guardian` -> o Guardião do Portal de perto (estátua, despertar, guarda, investida, pancada, espinhos, cansado, de lado, andando), o escudo na mão (segurando e defendendo) e o Flesh Rat de perto.
- `./gradlew runClient -PcutsceneDemo=creative` -> aba do criativo com as faixas Other Side e Tecnologia.
- `./gradlew runClient -PcutsceneDemo=arena` -> arena da Lâmina Ancestral ao lado do jogador, à noite: vista de cima e do altar com as luzes azuis, poste de muro no vento (não pode balançar) e a arena com a lâmina acordada.
- `./gradlew runClient -ParenaProbe` -> mundo `ArenaProbe` (cópia sem chunks do "New World"): localiza arenas da Lâmina Ancestral geradas naturalmente, mede o chão embaixo e em volta e tira screenshots.
- `./gradlew runClient -PcutsceneDemo=ghosts` -> esqueleto e zumbi com itens encantados como fantasmas na Dimensão Espiritual (verifica o crash do brilho).
- `./gradlew runClient -PcutsceneDemo=particles` -> tela de Opções com o botão das Configurações de Partículas, a tela delas, e a contagem de partículas no vento em cada nível (log `[particles demo]`).
- `./gradlew runClient -PcutsceneDemo=swim` -> jogador andando em água rasa, nadando, remando um barco, e neve voando no vento.
- `./gradlew runClient -PcutsceneDemo=splash` -> piscinas de água e lava e um riacho: beira da lava, vaca caindo na água, zumbi caindo na lava, pulos na água corrente.
- `./gradlew runClient -PcutsceneDemo=wind` -> campo com flores: calmo, com vento (plantas balançando), menu da Metamorfose e transformação em porco gastando mana.
- `./gradlew runClient -PcutsceneDemo=druid` -> ilha com árvores: folhas caindo, colar na cabeça, sprites novos, Grimório voando, Bestiário com a forma escolhida e a Metamorfose em aranha e vaca.
- `./gradlew runClient -PcutsceneDemo=water` -> piscina no céu: espuma nas bordas, anéis da chuva e o respingo de uma queda de 10 blocos (restaura os blocos depois).
- `./gradlew runClient -PcutsceneDemo=machines` -> Painel Solar, cabos (inclusive subindo um degrau) e duas Fornalhas Elétricas acesas; telas da fornalha e do painel.
- `./gradlew runClient -PcutsceneDemo=energy` -> Painel Solar (mundo, tela, Chip do Criativo), Mochila com Bateria nas costas, Forma de Energia de costas, de frente e voando no limite de 10 blocos, HUD da bateria.
- `./gradlew runClient -PcutsceneDemo=portal` -> templo do Guardião, portal fechado e aberto com a chave, travessia para a Espiritual, Força das Almas e as raízes animadas.
- `./gradlew runClient -PcutsceneDemo=magic` -> Casa Abandonada, leitura do Livro de Magia, HUD de mana/XP de Magia, Grimório e duas magias.
- `./gradlew runClient -PcutsceneDemo=castle` -> vai ao Castelo no Vazio e tira 21 prints `run/screenshots/castle_*.png` (apague antes `run/saves/New World/dimensions/otherside/void_castle` se o castelo mudou).
- `./gradlew runClient -PcutsceneDemo=bats` -> conta morcegos e morcegos vermelhos no mundo carregado por 2 minutos (log `[bat probe]`).
- `./gradlew runClient -PcutsceneDemo=guardian_intro` / `nightmare_intro` -> a cutscene de entrada do Guardião do Portal / do Bone Nightmare.
- `./gradlew runClient -PcutsceneDemo=spirit` -> constrói um pilar no Overworld, corta um rasgo com a Otherside, entra na Dimensão Espiritual (o pilar está lá), volta e desfaz tudo; fotos `spirit_*.png`.
- `./gradlew runClient -PcutsceneDemo=hud` -> fotos da bolinha de carregamento (Fada e Visão Raio X) e dos sprites novos no inventário (devolve tudo depois).
- `./gradlew runClient -PcutsceneDemo=xray` -> fotos da Visão Raio X no rosto, do slot Cabeça e dos contornos roxos através de uma parede (devolve tudo depois).
- `./gradlew runClient -PcutsceneDemo=levels` -> fotos da Fada nível 1 e Sombria, do painel de nível antes e depois do Suborno do Poder e da aura em voo (devolve tudo depois).
- `./gradlew runClient -PcutsceneDemo=wings` -> fotos das Asas de Morcego dobradas, batendo e planando, e velocidade da planada no log (devolve modo de jogo, acessório e posição).
- `./gradlew runClient -PpitProbe` -> mundo `PitProbe` (cópia sem chunks do "New World"): localiza Fossos do Pesadelo gerados naturalmente, mede água/terreno na borda, confere o boss e tira screenshots.
- `./gradlew runClient -PcutsceneDemo=accessories` -> screenshots do painel, da mochila erguida e dos tentáculos do Agente (devolve modo de jogo e acessórios depois).

Antes (v1.10.0 -> v1.12.0): tema do Agente B-75; Borboleta, árvore caída, Seiva Mística, Caldeirão Místico, Cristal Feérico; Fada; base comum `CompanionEntity`.

Antes (v1.9.1): câmera da cutscene corrigida (posição aplicada no `ComputeFov`, depois do `Camera.setup`) e verificada no cliente.

Antes (v1.9.0):
- **Cutscenes de entrada** do Agente B-75 e da Lâmina Ancestral (`client/cutscene/`):
  - `BossCutscene`: detecta o boss acordando, controla a câmera e trava os controles.
  - `CutsceneOverlay`: barras pretas, vinheta, flash e títulos.
  - `CutsceneKind`: configuração de cada boss.
  - Artes em `textures/gui/cutscene/`.
  - A câmera usa um Access Transformer (`META-INF/accesstransformer.cfg`: `Camera.setPosition` e `Camera.detached`).
  - O servidor segura os ataques do boss pela duração da cutscene (`entity/BossIntro.java`, campo `introHold` nos dois bosses).
- **Pet Espada Ancestral:**
  - Atravessa paredes e o jogador (`noPhysics` quando não está cravada).
  - Não empurra ninguém.
  - Alvo do dono com lógica própria (`followOwnersFight`).

Pendente / ideias:
- Testar no cliente: enquadramento da cutscene dentro do templo e no acampamento (só foi vista em campo aberto), animações, tema musical e o pet.
- Ver uma cutscene sem jogar: `./gradlew runClient -PcutsceneDemo=blade` ou `agent` (screenshots em `run/screenshots`).
- Opcional: modelo/texturas feitos no Blockbench para a Lâmina e para a Espada Ancestral.

Para recriar os OGGs do tema (precisa de `pip install numpy imageio-ffmpeg`):
`python tools/make_boss_theme.py` (gera os dois temas; ou passe `agent_b75` / `ancient_blade`)

## Conteúdo do mod

| Conteúdo | Arquivos principais |
|---|---|
| Guardião das Dunas (boss) + Santuário do Deserto | `entity/DuneGuardianEntity.java`, `block/DuneAltarBlock.java`, `block/SandSealBlock.java` |
| Agente B-75 (boss) + Acampamento no deserto + Drones | `entity/AgentB75Entity.java`, `entity/AgentDroneEntity.java`, `blockbench/agent_b75.bbmodel` |
| Flesh Fish (cresce 3x, duplica/muta na 4ª presa) | `entity/FleshFishEntity.java`, `blockbench/flesh_fish.bbmodel` |
| Flesh Rat (mutação) | `entity/FleshRatEntity.java`, `blockbench/flesh_rat.bbmodel` |
| Laboratório de Carne + cartão de acesso | `block/CageGlassBlock.java`, `block/KeycardReaderBlock.java`, `AssetGenerator.buildLab()` (src/test) |
| Castelo da Saf (estrutura, porão com arena) + Saf (IA, conversa, música) + Servidor, Monitor e Porta de Vidro | `entity/SafEntity.java`, `entity/SafDialogue.java`, `client/SafChat.java`, `client/SafChatScreen.java`, `client/sound/SafMusic.java`, `client/renderer/SafRenderer.java`, `block/MonitorBlock.java`, `block/GlassDoorBlock.java`, `worldgen/LevelledJigsawStructure.java`, `AssetGenerator.buildSafCastle/buildSafBasement`, `tools/SafAssets.java` (testes) |
| Castelo no Vazio (dimensão `otherside:void_castle`) + Chave do Vazio | `worldgen/castle/CastlePlan.java`, `worldgen/castle/VoidCastleGenerator.java`, `worldgen/castle/Piece.java`, `world/VoidCastle.java`, `item/VoidKeyItem.java`, `tools/void_castle_assets.py`, demo `client/cutscene/VoidCastleDemo.java` |
| Little Angel (boss) + Pena Celestial + arena de nuvens no céu | `entity/LittleAngelEntity.java`, `client/model/LittleAngelModel.java`, `client/model/LittleAngelGeometry.java` (1.62.0, de `blockbench/little_angel.bbmodel` via `tools/little_angel_162_model.py`), `client/renderer/LittleAngelRenderer.java`, `block/HeavenlyCloudBlock.java`, `item/CelestialFeatherItem.java`, `tools/LittleAngelAssets.java` (testes) |
| Lâmina Ancestral (boss) + Templo de Pedra (arena: `src/test/resources/structures/ancestral_prison.nbt`) + luzes da arena + tema musical | `entity/AncientBladeEntity.java`, `client/model/AncientBladeModel.java`, `client/BladeArena.java`, `client/sound/*`, `AssetGenerator.buildTemple()` |
| Cutscenes de entrada dos bosses | `client/cutscene/*`, `entity/BossIntro.java`, `META-INF/accesstransformer.cfg` |
| Borboleta, árvore caída, Seiva Mística, Caldeirão Místico, Cristal Feérico | `entity/ButterflyEntity.java`, `worldgen/FallenTreeFeature.java`, `block/SapLogBlock.java`, `block/MysticCauldronBlock.java` |
| Painel de acessórios, Mochila de Tentáculos | `accessory/Accessories.java`, `client/accessory/AccessoryPanel.java`, `client/accessory/TentacleClient.java`, `item/TentaclePackItem.java` |
| Fada (pet, voo de 30s) | `entity/FairyEntity.java`, `entity/CompanionEntity.java`, `item/CompanionItem.java` |
| Espada Ancestral (pet) | `item/AncientSwordItem.java`, `entity/BladeFamiliarEntity.java`, `client/model/BladeFamiliarModel.java` |
| Manequim de Treino (números de dano) | `entity/TrainingDummyEntity.java`, `item/TrainingDummyItem.java`, `client/DamageNumbers.java`, `client/model/TrainingDummyModel.java` |
| Julgamento Celestial (magia segurada, cratera 100×100) | `magic/Judgment.java`, `client/magic/JudgmentRenderer.java` |
| Meteoro (magia de Grimório) | `magic/Meteor.java`, `client/magic/MeteorRenderer.java` |
| Construção (magia utilitária avançada, blocos voando) | `magic/Building.java`, `client/magic/BuildRenderer.java` |
| Tentáculos Arcanos (magia avançada: segurar, esmagar, chicotear) | `magic/Tentacles.java`, `client/magic/TentacleSpellRenderer.java`, `tools/spell_tentacle_163_assets.py` |
| Laço Mágico (magia utilitária: puxar e prender criaturas) | `magic/Lasso.java`, `client/magic/LassoRenderer.java` |

## Comandos úteis

- Build + exportar jar e changelog para `F:\Mod\libs`: `./gradlew build`
- GameTests: `./gradlew runGameTestServer`
- Publicar os jars de `F:\Mod\libs` nas Releases do GitHub (só o que falta, depois do push): `python tools/publish_releases.py`. Todas as versões desde a 1.0.0 estão lá; as anteriores à 1.30.3 são mais antigas que o repositório, então a etiqueta delas aponta para o primeiro commit
- No jogo (operador): `/ots magic xp|mana|practice|cooldown ...` (o antigo `/magic`) e `/ots combat mode|points|learn|forget|fill|arm ...` (desde a 1.40.1)
- Regerar estruturas/texturas placeholder: `./gradlew generateAssets`
- Modelo Blockbench → Java: `python tools/bbmodel_to_java.py blockbench/<arquivo>.bbmodel <Prefixo> <textura>`
- Animações do Agente B-75: `python tools/author_agent_animations.py F:/Mod/assets/AgentB75Entity.bbmodel blockbench/agent_b75.bbmodel`
- Título, barra e batidas do Agente B-75: `python tools/agent_b75_hud.py`; sons do computador: `python tools/computer_sounds.py`
- Barra de progresso do Claude no Windows (`tools/progress_bar/`): hooks em `.claude/settings.local.json` (local, fora do Git) chamam `progress_hook.py` a cada evento da sessão; ele grava o estado em `%LOCALAPPDATA%\OtherSideProgress\sessions\` e abre `progress_overlay.pyw` (tkinter, canto inferior direito, sempre por cima; — vira pílula, ♪ tira o som, × esconde até o próximo pedido). A porcentagem vem das etapas do `update_plan` (+ uma fração da etapa atual que cresce a cada ferramenta); o texto pequeno vem do comando (Gradle, Git…) ou da `description` dele — **escreva as etapas do plano e as descrições de comandos em pt-BR**, elas aparecem na barra. Prévia sem sessão: `python tools/progress_bar/simulate.py`. Erros do hook: `%LOCALAPPDATA%\OtherSideProgress\hook_errors.log`.

Nota (Windows): se o Gradle falhar com "Unable to establish loopback connection", rodar com
`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=F:\Mod\.gradle-tmp`.

## Histórico de etapas

| Data | Versão | Etapa |
|---|---|---|
| 2026-10-14 | 1.2.0 | Guardião das Dunas refeito (estrutura, modelo, habilidades) |
| 2026-10-14 | 1.3.0 | Agente B-75 + acampamento no deserto |
| 2026-10-14 | 1.4.0 | Agente sentado de pernas cruzadas, morte de joelhos com efeitos; Flesh Fish duplica na 4ª presa |
| 2026-10-14 | 1.4.1 | Correção do modelo do Flesh Fish (gerado do .bbmodel) |
| 2026-10-14 | 1.5.0 | Flesh Rat + mutação com efeitos visuais |
| 2026-10-14 | 1.6.0 | Laboratório de Carne com jaulas, livros de teste e sistema de cartão |
| 2026-10-14 | 1.7.0 | Templo de Pedra + boss Lâmina Ancestral (espada voadora) + Espada Ancestral |
| 2026-10-15 | 1.8.0 | Tema musical da Lâmina Ancestral (fade in/out + loop sem corte); Espada Ancestral vira pet |
| 2026-10-15 | 1.9.0 | Cutscenes de entrada dos bosses; pet atravessa paredes/jogador e ataca de verdade o alvo do dono |
| 2026-10-15 | 1.9.1 | Cutscene: câmera não fica mais dentro do personagem; verificada no cliente |
| 2026-10-15 | 1.10.0 | Tema musical do Agente B-75 (fade in/out + loop sem corte) |
| 2026-10-15 | 1.11.0 | Borboleta; árvore caída com Seiva Mística; Caldeirão Místico; Cristal Feérico |
| 2026-10-15 | 1.12.0 | Fada (pet que segue e dá 30s de voo); base comum dos companheiros |
| 2026-10-15 | 1.13.0 | Painel de acessórios (Fada/Mochila nas costas, Espada na lâmina); recarga da Fada após pousar; Ciclone Ancestral; tentáculos do Agente; Mochila de Tentáculos |
| 2026-10-15 | 1.14.0 | Tentáculos estilo Dr. Octopus (pulo duplo); clique direito equipa; ícones de mochila e espada no painel |
| 2026-10-15 | 1.15.0 | Fada vira um orbe de luz (giro, anéis, halo, faíscas, partículas) |
| 2026-10-15 | 1.16.0 | Templo do Guardião do Portal no topo de montanhas (com portal desligado); boss Sentinela de Pedra; Escudo do Sentinela com parry |
| 2026-10-15 | 1.17.0 | Estrutura do usuário (portal_temple) como templo do Sentinela; boss refeito só com escudo |
| 2026-10-16 | 1.18.0 | Boss voador Pesadelo Ósseo + Fosso do Pesadelo; Morcego Vermelho; Asas de Morcego (voo + planar) |
| 2026-10-16 | 1.18.1 | Fosso do Pesadelo verificado na geração natural; só nasce em chão seco e plano (sem inundar nem ficar coberto por morro) |
| 2026-10-16 | 1.19.0 | Asas de Morcego: as duas asas aparecem (animação corrigida), voo sem limite, planar acelera, efeitos carmesim e veias brilhando |
| 2026-10-16 | 1.20.0 | Níveis dos acessórios (HUD com G e barra de XP); Fada Sombria no nível 2 (voo infinito, tom escuro, aura); Suborno do Poder |
| 2026-10-16 | 1.21.0 | Slot Cabeça no painel; Visão Raio X (Shift+R revela criaturas por 2s, recarga 15s); aba do criativo organizada sem os itens de exemplo |
| 2026-10-16 | 1.21.2 | Sprites novos (Fada nv1/nv2, Corpo de Borboleta, asas); modelo e animação novos das Asas de Morcego; bolinha de carregamento dos equipados |
| 2026-10-16 | 1.22.0 | Dimensão Espiritual (cópia escura do Overworld, espelha mudanças) + tesoura Otherside com rasgo; mais borboletas; Laboratório fora da água; árvore com seiva rara; equipar só no inventário |
| 2026-10-16 | 1.23.0 | Guardião do Portal com o modelo do Blockbench, escudo grande no antebraço e animações novas; escudo com modelo novo; raízes, neblina e animais invisíveis na Espiritual; Óculos Etéreos |
| 2026-10-16 | 1.23.1 | Correção do Sodium, parry 0,2 s com recarga, pose de defesa do escudo, Espada Ancestral com 5 ataques, orelha do Flesh Rat, arena e retorno de 1 min do Guardião; textura do Tronco Seivoso; cutscenes do Bone Nightmare e do Guardião do Portal |
| 2026-10-16 | 1.23.2 | Raízes da Espiritual desenhadas pelo mod (funcionam com Sodium); Morcego Vermelho em grupos maiores nas cavernas; mobs hostis como fantasmas na Espiritual |
| 2026-10-16 | 1.24.0 | Sistema de magia (Livro de Magia, Grimório no F6, 5 magias, barras de Mana e XP de Magia); Casa Abandonada na taiga; raízes ciano e biomas cinza na Espiritual |
| 2026-10-16 | 1.24.1 | Seletor de magia (Alt+rodinha), Grimório em tela cheia, Prática de Magia, custos maiores; Chave do Portal e portal do templo para a Espiritual; templo sem neve; raízes animadas; mais chuva e Força das Almas na Espiritual |
| 2026-10-16 | 1.24.2 | `/weather` na Espiritual (chuva, trovoada, `soul_force`); raízes com mais textura e movimento; todos os mobs fantasmas ciano |
| 2026-10-16 | 1.24.3 | Alma (drop de todo mob da Espiritual); tesoura com 2 ferros + 5 almas; Guardião fora da Espiritual; névoa de partículas; Grimório em árvore; HUD de magia que se esconde; sprites da Mochila e do Grimório |
| 2026-10-17 | 1.25.0 | Grimório: A Verdade do Potencial (slot do livro, +30% de poder, treino x2, flutua ao lado, magias saem dele); Chama Arcana, Rajada e Toque Gélido (só com Grimório); névoa removida |
| 2026-10-17 | 1.26.0 | Painel Solar (tela, sol, 3 slots de chip; Chip de Eficiência e Chip do Criativo); Mochila com Bateria (slot das costas, carga 6000); Forma de Energia no G (brilho elétrico, raios, muito rápido, voo até 10 blocos) |
| 2026-10-17 | 1.26.1 | Mochila com Bateria sobe de nível (20 s de forma = 1 XP, 30 XP); nível 2: Bola Elétrica (choque de 1 de dano a 3 blocos, +200% de velocidade) |
| 2026-10-17 | 1.28.0 | Cabo (liga painéis e máquinas, até 256); o Painel Solar alimenta máquinas encostadas ou por cabo; Fornalha Elétrica (2× mais rápida, 4 de energia por tick) |
| 2026-10-17 | 1.28.1 | Grimório em pé; calor da Fornalha Elétrica (quebra no máximo) e Esfriador de Fornalha; Cabo de Itens transparente; efeitos no cabo de energia |
| 2026-10-17 | 1.28.2 | Telas de tecnologia (neon, LEDs, circuitos) no Painel Solar e na Fornalha Elétrica; aba do criativo com seções Other Side e Tecnologia |
| 2026-10-17 | 1.28.3 | Fornalha precisa de resistência (3 níveis) e tem 3 slots de chip (Velocidade/Térmico/Economia); modelos 3D da fornalha e do esfriador; menu de magia com abas estilo Chrome (Minhas Magias, Loja de XP, Bestiário) |
| 2026-10-17 | 1.28.4 | Água com espuma nas bordas, respingo ao cair e anéis da chuva; modelo novo da fornalha; esfriador em laje; seletor de magias em roda (abre se afastando, gira suave) |
| 2026-10-17 | 1.28.5 | Metamorfose (vira criaturas derrotadas, precisa do Colar de Gema de Druída que o Bone Nightmare dropa, só na cabeça); folhas caindo; Grimório voando em volta do jogador; sprites novos da Seiva Mística e da Chave do Portal |
| 2026-10-17 | 1.28.6 | Grimório quase invisível; vida da criatura na Metamorfose; Prática de Magia comprada com XP (10 por ponto); `/magic xp set/add` e `/magic mana set`; magias custam 1,5× mana |
| 2026-10-17 | 1.28.7 | Metamorfose gasta 1 mana/s e não vira chefes; menu da Metamorfose segurando V; clima novo Vento (`/weather wind`) com grama e flores balançando; mais folhas caindo |
| 2026-10-17 | 1.28.9 | Respingo na água corrente corrigido (fica dentro da água); mobs também espirram água; crosta e fumaça na beira da lava; respingo de lava para jogador e mobs |
| 2026-10-17 | 1.28.10 | Correção: erro com o Sodium (shader das plantas só sem Sodium/Iris); pedacinhos azuis do vento sobre a água |
| 2026-10-17 | 1.29.0 | Efeitos de andar e nadar na água (jogador e mobs); efeitos dos barcos (proa, rastro, remos); neve voando no vento |
| 2026-10-17 | 1.30.0 | Menos folhas no vento; neve some ao tocar blocos; vento otimizado (limite de 220 partículas, busca por neve/grama só quando há); grama e flores balançam sempre, agora também com Sodium (mixin opcional) |
| 2026-10-17 | 1.30.1 | Configurações de Partículas (Desativado / Otimizado / Padrão, padrão Desativado) para vento, água, folhas e balanço das plantas; config do cliente, cada jogador escolhe a sua |
| 2026-10-17 | 1.30.2 | Receita dos Óculos Etéreos (2 vidros, 1 ouro, 1 alma); Almas em baús da Dimensão Espiritual (35%) e muito raramente no Overworld (2%) |
| 2026-10-17 | 1.30.3 | Correção: crash na Dimensão Espiritual com mobs segurando/vestindo itens encantados (brilho não é mais desenhado nos fantasmas) |
| 2026-10-19 | 1.31.0 | F6 abre sem o livro; guias com temas (Magia, Bestiário como livro antigo, Missões como mapa) e subguias; letras animadas; missões com coordenadas; bestiário com derrotados, itens e versão; cutscene só uma vez; magia bloqueada com escudo; mana até 1000; magia a cada 5 níveis; HUD só com o número do XP; Grimório opaco para os outros; Alma Sólida; Gancho; loot do Templo de Pedra mais modesto |
| 2026-10-19 | 1.31.1 | Dimensão Espiritual espelha toda mudança do Overworld (mixin no setBlock, placas, chunk novo copiado inteiro); página de cada criatura/item no bestiário (Sobre, números, receita, versão com data e histórico de versões); temas do F6 escuros e minimalistas; mais animações no F6; nomes de item inteiros (Suborno do Poder) |
| 2026-10-19 | 1.32.0 | Menu de magias físico (Alt: arco de magias na frente do jogador, escolha com clique direito, visível para os outros); Cataclismo do Pentagrama (Prática 200, 500 de mana, pentagrama e explosão que destrói o terreno); `/magic practice set/add` |
| 2026-10-19 | 1.32.1 | Prática de Magia dá mais dano e resistência mágica (jogadores e mobs); chefes resistem à magia de quem tem menos prática que eles; magias não ferem chefes de outros mods (tipo de dano `otherside:spell`); menu de magias em lista, como o bestiário |
| 2026-10-19 | 1.32.2 | Magias em cartas no F6 e no Alt (animadas; mão de cartas em leque); grupos de magias (Básica, Avançada, de Grimório) com o Cataclismo como Avançada de Grimório; Prática até 10000 e recarga menor a cada 50 níveis; `/magic cooldown off/on`; chefes se adaptam à prática de quem ataca; 1 em 30 monstros usa magia fraca; Visão Raio X nível 2 inspeciona quem você olha |
| 2026-10-19 | 1.32.4 | Julgamento Celestial (segurado; pentagramas amarelos no céu e laser que abre cratera de 100×100); menu Alt separado por grupo; Transferência de Itens de baú para baú com itens voando; Manequim de Treino com números de dano; bestiário só mostra a descrição completa depois de derrotar a criatura |
| 2026-10-19 | 1.32.3 | Animação de lançar magia (braço erguido; os dois nas avançadas); grupo Magias Utilitárias com Transferência de Itens e Voo (mana por segundo, de graça no nível 3); chefes cortam o voo por 5 s; magias inusáveis fora do menu Alt; cartas com espaço e em fileiras; correções das cartas (F6 cortada pelo fundo, texto/ícone sumindo nas escurecidas, Grimório na frente); painel do Raio X transparente; mobs comuns com Prática 0–20 |
| 2026-10-19 | 1.32.5 | Meteoro (Magia Avançada de Grimório: meteoro em chamas, cratera e meteorito; menores em volta nos níveis 2 e 3); Construção (Magia Utilitária Avançada: parede, piso, ponte ou escada com os blocos voando até o lugar); mana máxima 3000; mana recarrega mais rápido com a Prática (até ×5) |
| 2026-10-19 | 1.32.6 | Configuração de tamanho e distância do menu de magias (Alt) nas configurações do mod |
| 2026-10-21 | 1.33.0 | Arena da Lâmina Ancestral trocada pela prisão ancestral do usuário (arena redonda a céu aberto); luzes e partículas azuis girando em volta dela; correção de muros, velas e lanternas balançando como plantas no Sodium |
| 2026-10-21 | 1.33.1 | Lâmina Ancestral (chefe) com recarga maior entre ataques (3,5 s; 2 s na fúria) e entre chuvas de lâminas (20 s; 14 s na fúria) |
| 2026-10-21 | 1.33.2 | Terreno se adapta à arena da Lâmina Ancestral (piso na altura mediana do chão, `beard_box`, buracos preenchidos, lugares íngremes recusados); estrutura renomeada para `ancestral_sword` |
| 2026-10-22 | 1.34.0 | Novo chefe Little Angel (Gabriel de ULTRAKILL): 900 de vida, rouba a Espada Ancestral, segunda fase numa arena de nuvens no céu; Pena Celestial para chamá-lo |
| 2026-10-27 | 1.35.0 | Castelo da Saf no lugar da Casa Abandonada: Saf (IA que acorda, conversa por HUD e acende os monitores), música ao entrar, porta de vidro automática, servidores e monitores, arena gigante no porão |
| 2026-10-28 | 1.38.0 | Crash ao vencer a Saf com o próprio laser corrigido; luta da Saf mais difícil; a Saf da entrada não vira mais; Computador (processadores, Fio de Baixa Tensão, sistema básico e sistema da Saf com ela em forma humana, Bloco de Notas, Chat Wi-Fi, GPS de 10 mil blocos), Roteador Wi-Fi e Rastreador de Mapa |
| 2026-10-28 | 1.39.0 | Blocos não tremem mais com o vento; o PC já ligado abre sem carregar; chip no Rastreador de Mapa (GPS de 50 mil blocos); fios pendurados entre Conectores de Fio (estilo Create: Power Grid); arena da Saf 2× maior |
| 2026-10-28 | 1.39.1 | Agente B-75 com modelo e animações novos (levantar/sentar/cansado), cansaço com fumaça, golpes mais espaçados, título novo com raios e rachaduras no ritmo da música, barra de vida própria; computador com sistemas animados, sons de ligar/desligar e papéis de parede |
| 2026-10-29 | 1.39.2 | Cutscenes de chefe a cada 20 min; transparência das barras e dos textos da cutscene (blend); título do Agent sem rachaduras e com mais raios; cabo liga o computador; Ancestral Sword com título novo cortado com som e barra em forma de espada (aura e faíscas de metal) |
| 2026-10-30 | 1.39.3 | Voz da Saf com Fish Audio (126 falas em pt-BR e inglês geradas por `tools/saf_voice.py`; `SafVoice` toca e corta ao pular ou trocar de fala) |
| 2026-10-30 | 1.39.4 | Falas da Saf na luta não se cortam mais: fila no cliente, a próxima espera a voz acabar + 1 s |
| 2026-11-04 | 1.40.0 | Modo de combate estilo Epic Fight (Z): combos por arma, stamina, esquiva, defesa, fúria e especiais; mobs armados lutando em combos; aba Combate no F6 com habilidades; Espada Longa, Montante, Lança e Adagas |
| 2026-11-04 | 1.40.1 | Combate estilo Epic Fight melhorado: preparação/continuação, corpo inteiro, guarda por arma, rastro, marcas, hit-stop e tremor; primeira pessoa com os braços do corpo; F6 abre animado, aba Combate animada com boneco lutando; comando /ots (magic e combat) |
| 2026-11-04 | 1.40.2 | Sangue de Vampiro (raça vampiro, dons com Sangue, Forma de Morcego no B) e aba Raça no F6; Servidor de Dados + Projetor Holográfico com a Saf em holograma, roupa nova, diálogos e voz nova; choque de lâminas no combate; HUD do combate embaixo; painel do inventário relicário; Mímico de Pedra; música da Dimensão Espiritual |
| 2026-11-05 | 1.41.0 | Ferimentos por parte do corpo e Bandagem; monstros com estratégia e esquivas; quebrar/colocar bloco no modo combate; guarda-roupa com sub-armadura e armadura cosmética; holograma 2D da Saf com a voz antiga; fim do espelho da Dimensão Espiritual |
| 2026-11-05 | 1.41.1 | Holograma da Saf nítido, de pé e sem o cone/anéis/linhas em volta |
| 2026-11-22 | 1.42.0 | Projetor só com a base (Saf de 2,5 blocos); raça Ciber-humano (Mesa de Cirurgia, 5 implantes, Acelerador Neural); Reencarnação (pontos, selar na alma, despertar em outro mundo); bestiário sem itens só do criativo |
| 2026-11-22 | 1.43.0 | Braços mecânicos da Saf na luta (soco no chão, palmas, agarrão; punho preso pode ser golpeado) com cabos até o teto; cabos saindo do monitor; dano padrão do Minecraft no lugar da barra estilo Undertale; arena com trilhas de cobre, telas, conduítes, vigas, lanternas e cachoeiras de lava |
| 2026-11-23 | 1.50.0 | Guardião do Portal com o modelo novo de estátua: textura com oclusão de sombra, líquen e musgo, rachadura brilhante nas costas; escudo ajustado ao antebraço novo |
| 2026-11-23 | 1.51.0 | Escudo do Guardião com o modelo novo de pedra (coroa, colunas inclinadas): UV próprio por face, textura com oclusão de sombra calculada em Python, cruz ciano entalhada que brilha no escuro (camada `neoforge_data` com luz 15) |
| 2026-11-24 | 1.52.0 | Chuva fraca/média/forte (sorteada; trovoada é forte; `/weather rain light|medium|heavy`; aguaceiro com cortina inclinada, neblina cinza, respingos); magias Escavação, Troca e Aplainar; Mesa de Cirurgia remodelada (cadeira de ripperdoc com sombra e luzes); Atlas Estelar em 3D e só com Overworld e Castelo no Vazio |
| 2026-11-24 | 1.53.0 | Vento da chuva (mais forte, mais vento: chuva e neve inclinadas, folhas levadas na direção dele); visual cinematográfico opcional (Simples: cores de filme e vinheta; Alto: bloom, raios de sol, sombras de contato e névoa; desligado com shaders do Iris); nuvens do Castelo no Vazio girando ao contrário |
| 2026-11-24 | 1.54.0 | Pacote de shaders próprio para o Iris (sombras, água com reflexos e ondas, parallax, raios de sol, bloom, plantas balançando; perfis Simples e Alto; instalado sozinho e ligado pelo botão na tela de efeitos); chuva cai a favor do vento; chuva fraca vira chuvisco |
| 2026-11-24 | 1.55.0 | Água dos shaders refeita (cristalina, refração, mais azul com a profundidade, cáusticas, ondas novas, reflexo do céu de verdade; desenhada no próprio passe a partir da cópia do passe deferred); perfis Médio e Ultra e mais de 40 opções em quatro telas |
| 2026-11-25 | 1.56.0 | Shaders: borda da grama e relevo só com mapas de relevo; reflexo sem pontos pretos; superfície da água que se mexe; luz colorida (grade de blocos marcada no passe de sombra e espalhada por compute); sombra nas partículas; efeitos debaixo d'água; nuvens volumétricas/suaves (também no Castelo no Vazio); racks da Saf opacos |
| 2026-11-25 | 1.57.0 | Santuário Celeste (dimensão com ilha e templo do Little Angel) aberto no Atlas Estelar com a Chave Celestial (drop de The Silhouette) e HUD de desbloqueio; Asa Serafim (modelo no Blockbench) com tempestade de penas, meias-luas, abismo e batida de asas |
| 2026-11-25 | 1.58.0 | Asa Serafim como acessório das costas (deixada pelo Little Angel): voo, planar rápido com rastros de luz, Investida Serafim e Coroa de Cristal; Construção numa magia só com 8 modos e roda para escolher; vento das plantas do shader não acelera mais na troca de tempo |
| 2026-11-25 | 1.59.0 | Asa de luta do Little Angel removida: a Asa Serafim só existe como item das costas |
| 2026-11-25 | 1.60.0 | Asa Serafim nas costas desenhada sólida (sem ver as penas por trás, com e sem shader); halo só nos poderes |
| 2026-11-25 | 1.61.0 | Construção como no Effortless Building: 12 formas marcadas com toques de V e prévia fantasma; cheio/oco/esqueleto, construir ou escavar, só ar / ar e blocos / só blocos; espelhos X/Z, radial e repetir; desfazer e refazer (Ctrl+Z/Ctrl+Y); mana pelos blocos |
| 2026-11-25 | 1.62.0 | Little Angel refeito no Blockbench (armadura branca e dourada, elmo alado sob capuz, auréola azul, capa rasgada, espada de luz e escudo, asas de penas); rastros da Asa Serafim saindo das pontas das penas e efeitos novos (espirais, penas caindo, estrelas, anéis de ar, raios na Investida) |
| 2026-11-25 | 1.63.0 | Magias novas: Tentáculos Arcanos (seguram a criatura, esmagam no chão ao lançar de novo, chicoteiam agachado) e Laço Mágico (laça uma criatura, arrasta até você e a mantém presa como numa guia) |
| 2026-11-27 | 1.64.0 | Shader: debaixo d'água refeito, camada alta de nuvens, sombra das nuvens, luz volumétrica, poças com reflexo na chuva e luz na mão |
| 2026-11-27 | 1.65.0 | Arena redonda do Guardião do Portal (pilares que racham com a Investida, portão entre obeliscos); portal abrindo devagar com cutscene; shader: fantasmas no chão da Dimensão Espiritual, água com ondas de verdade e espuma |
| 2026-11-27 | 1.66.0 | Armas do modo de combate em 3D (Blockbench): Espada Longa, Montante, Lança e Adagas (a segunda adaga na mão livre) |
| 2026-11-29 | 1.68.0 | Praça da Fonte (ilha nova no Atlas: praça, fonte gigante, 6 barracas com vendedores, torre do sino) e a Mit (modelo de meshes do Blockbench, flutua, diálogo; dá a Chave Astral do Castelo no Vazio, agora selado, e a Chave Celestial depois do The Silhouette, que não a dropa mais) |
| 2026-11-29 | 1.69.0 | Mit: animação arrumada (sinais das rotações), pose de voo, aceno novo e sem sombra; ninguém bate na Mit nem nos vendedores; Praça da Fonte refeita como ilha bem maior (dimensão `fountain_island`), cheia de árvores, com fonte de 3 bacias, bicas, mirantes e torre mais alta, protegida contra quebrar blocos; Overworld do Atlas parecido com a Terra |
| 2026-11-29 | 1.70.0 | Mit: animações feitas no Blockbench (`flutuar` e `acenar`, salvas no `Mit.bbmodel` e assadas em `mesh/mit_anim.json` por `tools/mit_animations_170.js`, tocadas por `MeshAnimation`) e sem sombreado no modelo; tela de loja própria e animada para os vendedores da Praça da Fonte (`PlazaShopScreen`) |
| 2026-11-29 | 1.71.0 | Mit: modelo e animações novos do Blockbench, estrelas ciano (`MitStarParticle`), brilho (`GlowRenderTypes`, sem sombras em shaders) e luz; Ilha da Fonte: sem colocar blocos nem baldes, aurora boreal (`FountainAurora`); Atlas Estelar: ilhas em 3D (`AtlasIslands`) e animação de abertura; `testMitStarsAuroraAndAtlasIslands` |
| 2026-11-29 | 1.72.0 | Ilha da Fonte dentro de um castelo (`PlazaCastle`: muralha com 12 torres e portão, 4 castelinhos, 4 castelos ao fundo; dimensão `fountain_castle`), sempre de noite, aurora em volta, chuva fraca própria (`PlazaRain`), sem voo nem pérola; Mit corrigida com shaders (beacon no nosso pacote, sólida + eyes nos outros); poças mais fracas; chuva sem piscar ao parar (`RenderFrameEvent`); chaves gastas no criativo; animação de entrada nas ilhas (`IslandIntro`); `testFountainCastleAndIslandEntry` |
| 2026-11-30 | 1.73.0 | Palácio do Little Angel refeito numa ilha muito maior com arena redonda (`SanctuaryPlan`, dimensão `sky_palace`); laser de chegada em todas as ilhas; renascer na ilha e voltar ao mesmo lugar do Overworld (`IslandTravel`); voz da Mit pelo Fish Audio (`tools/mit_voice.py`); estrelas menores; Atlas visto de cima (`AtlasView`); grades, vidros e caminho do portão (`Connections`, `fountain_keep`) |
| 2026-11-30 | 1.74.0 | O Little Angel virou o anjo de armadura do Blockbench (animações com key smooth, chegada do céu com as asas abrindo em vento e luz amarela, luta mais imponente: `AngelPose`, `AngelEffects`, `tools/angel_*_174.js`); diálogo da Mit sem retângulos pretos; blocos e magia de construção na Ilha da Fonte; opacidade das poças no shader |
| 2026-11-30 | 1.75.0 | Little Angel não renasce mais e ficou bem mais forte, com raio, auréolas, cruz, golpes fantasmas, gravidade e ira (`AngelFx`, `AngelSpells`, partículas próprias); asa nova no Blockbench (`seraph_wing_175_*`, `SeraphWingPose`); Altar das Almas, Selo Anti-Divino e Proteção Anti-Divina |
| 2026-11-29 | 1.67.0 | Shader: água rasa sobre o gelo vira película translúcida (sem linhas pretas nem "buraco" escuro); onda não afunda a superfície abaixo do bloco |
| 2026-11-23 | 1.49.0 | Atlas Estelar (galáxia em 3D para viajar entre Overworld, Dimensão Espiritual, Nether, End e Castelo no Vazio); Chave do Vazio só abre o selo e vem dos baús do castelo; praça de spawn no castelo e portal do portão retirado; biblioteca gigante e procedural (4 andares, 3 galerias, trechos variados, pontes); escadas da biblioteca e nuvens corrigidas |
| 2026-11-23 | 1.48.0 | Castelo no Vazio no topo de uma montanha numa ilha maior, com estrada em espiral até o portão; cutscene de chegada com raio de luz azul; portais de volta no chão; grande biblioteca de três andares com galerias; Cavaleiro do Vazio (escudo, cambaleia após 3 bloqueios, estocada); partículas de vento do The Silhouette; nuvens quadradas em vórtice com buraco no meio |
| 2026-11-23 | 1.47.0 | Chefe The Silhouette (sombra de olhos brancos, controla o tempo: raios, tornado, rajada; rouba vida e embaralha a barra; 10% de teleporte por golpe; sem knockback; não morre, some e dropa) na arena circular fechada no meio do castelo, aberta pela Chave do Vazio com cutscene da tranca; cada sala com a própria parede, paredes com profundidade, escadas em caracol, fachada reta; nuvens que giram em volta do castelo |
| 2026-11-22 | 1.46.0 | Paredes do castelo em duas camadas (casca de pedra preta por fora, parede de cada sala por dentro: pedra, tijolo, reboco ou madeira); janelas recuadas; telhados e ameias pretos; skill `construcao-minecraft` a partir de dois vídeos |
| 2026-11-22 | 1.45.0 | Castelo no Vazio refeito como favela de salas (mais de mil salas de 10 tipos em até ~14 andares, portas, escadas de mão, avenida até o grande salão com trono, telhados com torres e chaminés; todas as salas alcançáveis); ilha de pedra com rachaduras e espinhos em cima e embaixo; camas funcionam na dimensão |
| 2026-11-22 | 1.44.0 | Castelo no Vazio (nova dimensão: ilha com castelo gótico procedural pela semente, Chave do Vazio); Acelerador Neural desacelera o mundo a 20 blocos, deixa mais rápido, ícone de recarga e marca de coluna nas costas; Mesa de Cirurgia virou cadeira de ripperdoc; braços da Saf não entram mais no chão; Saf provoca bem menos; holograma sem esticar |
| 2026-10-28 | 1.37.0 | Luta da Saf refeita: arena pelo desenho (entrada de frente, ponte reta que cai), sem construir na luta, rajadas de lasers desde o começo, feixe giratório e anel de fogo para pular, servidores com escudo (só caem com os lasers), barra de acerto do Undertale, ela olha para o jogador, música System Malfunction, efeitos e HUD da fala animado; Casa Abandonada com o modelo do usuário |
| 2026-10-27 | 1.36.0 | Chefe Saf na arena redonda com lava do porão: comportas trancam, lasers do teto, sobrecarga dos servidores dela a deixa tonta e vulnerável, desliga e dropa o Processador da Saf; falas novas (prédio da Synapse, instiga a descer, caçoa na luta) e rosto maléfico; Casa Abandonada de volta; porta de vidro gira com a estrutura |
| 2026-11-30 | 1.76.0 | Barra, música e cutscene de morte do Little Angel; lago e vendedores animados na Praça da Fonte; telas de carregamento das ilhas; Atlas preso nas ilhas; selo só em baús |
| 2026-11-30 | 1.77.0 | Poço, chave, escada e sala do mago com o Traje do Arquimago; voo da Asa Serafim estilo Do a Barrel Roll; voz nova da Mit; Atlas que sumia, caminhos e vendedores corrigidos |
| 2026-12-01 | 1.78.0 | Ilha do Colosso com o Colosso Andarilho (uma ilha nas costas, escalável); animações de combate refeitas com quadros-chave; barra do Little Angel compacta |
| 2026-12-01 | 1.79.0 | Colosso 3x maior e detalhado, com sombras e efeitos, olhos brancos sem boca nem água, sólido por inteiro; blocos colocáveis em cima dele; raízes retiradas |
| 2026-12-01 | 1.80.0 | Colosso: sem pegadas, esmaga com o pé, TNT e itens funcionam, olhos fundos, folhas arrumadas; hotel por dentro com recepção e vendedores; parkour numa perna com garras |
| 2026-12-02 | 1.81.0 | Colosso: hotel enorme de quatro andares (saguão, suítes, cinema, spa, jardim com piscina), porta na parede da ilha, parkour discreto, pisca devagar, novo som de respiração |
| 2026-12-26 | 1.93.0 | Tigre na selva das Terras do Lar, árvores de lá refeitas (20 formas), espuma e ondas sem tremeluzir |
| 2026-12-26 | 1.94.0 | Sistema de Corda (molas, tambores, geradores, eixos, cames, braço, 5 máquinas); mancha da baleia no shader corrigida |
| 2026-12-27 | 1.95.0 | Vilas refeitas por dentro e sem terra nas paredes; Espinhos Congelados no Nether, monstro de gelo, dragões vermelho e de neve; tigre e grama do shader corrigidos |
| 2026-12-27 | 1.96.0 | Dragão Colossal (evolução montável, gelo e vermelho), nome para o dragão, Bastião Gelado; cartas só na primeira entrada e sem piscar, renascer nas Terras do Lar em terra firme, corpo montado por partículas, portais do Nether lá |
| 2026-12-28 | 1.97.0 | Dragões nascem só filhotes, adulto menor (16 blocos); menus e cartas com animação dinâmica (`client/gui/`), demo `screens` |
| 2026-12-28 | 1.98.0 | Guardião das Areias refeito (modelo, rosto, golpes, sons), Pirâmide do Sol gigante, Mit mais velha em blocos, filhotes de dragão dançam com música; ouro verde no shader corrigido |
| 2026-12-28 | 1.100.0 | Agente B-75 refeito (modelo, golpes, barra) com uma base militar, Terras do Lar no lugar do Overworld em mundos novos, Guardiã sem revanche e pirâmide protegida, areia em volta dela, ícones em 16×16 |
| 2027-01-02 | 1.107.0 | Jardim Secreto (ilha voadora de vegetação dourada, com título na chegada) sobre o oceano novo do Éden Rubro; noite, nuvens e sombra no Éden; nado e mergulho dos crocodilos; Espada de Vesperita fora do meio da tela |
| 2027-01-02 | 1.106.0 | Bunker de Carne de três andares no lugar do laboratório, com o chefe Amálgama de Carne (cutscene, trilha, barra); Bússola da Fenda; Folha da Terra Oca num alfabeto novo; Asas de Morcego só planam até serem despertadas; espada e caldeirão refeitos; correções do shader, da bancada e das cercas |
| 2027-01-01 | 1.105.0 | 38 conquistas e o capítulo delas no Livro de Aventuras; Éden Rubro dentro da terra, com abóbada de rocha no céu, cavernas e minérios; Brejo em Brasa com água fervente e vapor; crocodilos, e o Rubro que cospe fogo |
| 2027-01-01 | 1.104.0 | Dimensão Éden Rubro e a Fenda Rubra nos bosques violeta, com cutscenes de queda; Lâmina Ancestral com modelo e barra novos; cadeira e menu cyber refeitos; nascimento longe de vilas e nada voando nelas; bananeiras novas, só na selva; sons da Guardiã com gravações do jogo; atributos sem limite |
| 2026-12-30 | 1.103.0 | Bancada das Almas refeita pela folha de referência, com luzes, painel no HUD e capítulo no Livro de Aventuras; Vesperita Bruta fundida em barra e minério novo; Espada de Vesperita com guarda própria, três golpes e cortes de luz; gola do Arquimago mais baixa |
| 2026-12-30 | 1.102.0 | Cavernas Exuberantes Violeta com bagas que pingam veneno, Vesperita, Bancada das Almas de quatro blocos, Espada de Vesperita, magia Recrutar, traje do Arquimago e Asas de Morcego refeitos, muros das vilas grossos com torres, Tranca como primeira magia; saem a Pena Celestial, o escudo do Guardião e os outros mobs da noite espiritual |
| 2026-12-29 | 1.101.0 | Bruto de Carne (rato após 10 presas), Espreitador Oco e Veado Oco nas noites da Dimensão Espiritual, bananeiras, abacaxi, grama rasteira, fogo do dragão pela boca, dragão domado obediente, reencarnação só em mundo justo; sai o sistema de sangue |
| 2026-12-28 | 1.99.0 | Livro de Aventuras no lugar do F6, Guardiã das Areias no trono e do tamanho do jogador, pirâmide maior, barra egípcia, 98 ícones novos; saem o combate e a raça vampiro |
| 2026-12-26 | 1.92.0 | Baleia-jubarte: nada nos oceanos e na Dimensão Espiritual, dá para andar nas costas dela, efeitos de água ao emergir |
| 2026-12-23 | 1.91.1 | Mit mais velha com voz nova em português e outra em inglês, escolhida pelo idioma do jogo |
| 2026-12-23 | 1.91.0 | Mit mais velha no jogo (gruta secreta, voz, conversa), cutscene que faz o Atlas Radiante, Jardim de Cristal, Observatório das Estrelas, Terras do Lar pelo Atlas, folhas do livro, modelos novos dos dois Atlas |
| 2026-12-23 | 1.90.8 | Mit mais velha: pose T, chave reta, coroa do cabelo fechada, mãos refeitas e texturas desenhadas (`ink.py`, `gold.py`); ainda fora do jogo |
| 2026-12-23 | 1.90.7 | Mit mais velha traçada da folha, dedos articulados e exportada no formato do mod (`tools/mit_adult_export.js`); ainda fora do jogo |
| 2026-12-23 | 1.90.6 | Mit mais velha (Blockbench): cabelo, mangas, chave e sapatos mais fiéis ao desenho; jogo sem mudanças |
| 2026-12-23 | 1.90.5 | Mit mais velha (Blockbench) do zero pela folha de cinco vistas (`tools/mit_adult`); jogo sem mudanças |
| 2026-12-22 | 1.90.4 | Mit mais velha (Blockbench): rosto pelas bases do Marco, cabelo em mechas, roupa sem mangas, piscar e falar; jogo sem mudanças |
| 2026-12-22 | 1.90.3 | Mit mais velha refeita do zero no Blockbench, low poly, com três animações; jogo sem mudanças |
| 2026-12-22 | 1.90.2 | Mit mais velha (Blender) com corpo, olhos e pose refeitos pelos desenhos do Marco; jogo sem mudanças |
| 2026-12-22 | 1.90.1 | Parallax do shader não some mais de perto; construtores das vilas voltam todos a trabalhar; modelo da Mit mais velha no Blender (fora do jogo) |
| 2026-12-22 | 1.90.0 | Other Side Shaders refeito: PBR e parallax das próprias texturas, reflexos, sombras e luz novas, TAA, água, nuvens e céu; efeitos do mod brilham e as raízes espirituais aparecem com shader |
| 2026-12-21 | 1.89.0 | Escolha do mundo em cartas ao entrar, renascer da luz nas Terras do Lar, painel dos aldeões animado e fala só na troca, baús das vilas com itens, mato não voa mais, verde amarelado nas Terras do Lar |
| 2026-12-21 | 1.88.0 | Bosque violeta com mato, arbustos, cristais gigantes, flores próprias, folhas que brilham e aura; painel dos comerciantes com nome, emoção e fala; guardas e construtor no corpo de aldeão; vários construtores indo a cada obra; terreno da vila aplainado em rampa; bairros de fora |
| 2026-12-21 | 1.87.0 | Vilas pela seed e prontas fora de vista, sem vilas vanilla, terreno suave, três tipos de casa e casarão, construtor com martelo, guardas-aldeões de armadura, bosque lilás claro com partículas |
| 2026-12-21 | 1.86.0 | Terras do Lar (dimensão por comando), Bosque de Bétulas Violeta, vilas que crescem com economia, postes, guardas, muralhas e aldeões com personalidade |
| 1.85.0 | 2026-12-03 | Robô-coração, reconstrução do corpo, telas de venda animadas, cidade sem carros sobre rocha |
| 2026-12-03 | 1.84.0 | Cidade Futurista muito maior (estilo Night City), árvore de magias 3D, quatro Portas Arcanas, robozinho quadrado e corpo que se remonta |
| 2026-12-03 | 1.83.0 | Cidade retro-futurista com ponte, Bytecoins e sucata, armas tecnológicas, Olho Escâner, Núcleo de Renascimento, Escudo Arcano, Porta Arcana com Tranca Arcana |
| 2026-12-02 | 1.82.0 | Colosso: hotel por dentro muito mais detalhado (átrio com escadaria grande e lustres, escadas com tapete e grades, quadros, lareira, piano, jardim com pérgolas), garras do pé finas e apoios do pé arrumados, sem névoa de chuva dentro do hotel |
