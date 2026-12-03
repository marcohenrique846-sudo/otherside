"""1.85.0: the city shops' words and the rebirth core's new description. Run from the project root."""
import json

TEXT = {
    'screen.otherside.city.greet.scrapper': ('Traz a sucata, choom. Metal velho vira Bytecoin na hora.', 'Bring the scrap, choom. Old metal turns to Bytecoins on the spot.'),
    'screen.otherside.city.greet.armory': ('Escolhe com calma. Aqui toda arma já vem calibrada.', 'Take your time. Every gun here comes calibrated.'),
    'screen.otherside.city.greet.clinic': ('Bem-vindo à clínica. O que vamos instalar em você hoje?', 'Welcome to the clinic. What are we installing in you today?'),
    'screen.otherside.city.thanks': ('Negócio fechado. Volte sempre.', 'Deal done. Come back any time.'),
    'screen.otherside.city.refused': ('Não dá: falta saldo ou sucata.', 'No can do: not enough coins or scrap.'),
    'cyber.otherside.implant.rebirth_core.desc': ('Ao morrer, você vira um coração mecânico de duas pernas. Sobreviva 30 segundos e seu corpo se refaz em volta dele. Só para Cyber-human.',
                                                  'On death you become a mechanical heart on two legs. Last 30 seconds and your body grows back round it. Cyber-humans only.'),
}
for i, name in enumerate(('pt_br', 'en_us')):
    path = 'src/main/resources/assets/otherside/lang/%s.json' % name
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    for key, value in TEXT.items():
        lang[key] = value[i]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(lang, f, ensure_ascii=False, indent=2)
        f.write('\n')
print('ok')
