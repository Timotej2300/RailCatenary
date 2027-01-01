# RailCatenary CZ/SK 0.0.21-ALPHA
Autor: **X4yl0n** · Minecraft 1.7.10, Forge 10.13.4.1614

## Zostavenie
Potrebuješ internet a JDK 25 na spustenie Gradle (mod sa kompiluje pre Javu 8).

    Windows:     set VERSION=0.0.21-ALPHA && gradlew.bat build
    Linux/macOS: VERSION=0.0.21-ALPHA ./gradlew build

Výsledok je v `build/libs/` (do hry daj jar bez prípony -dev/-sources). Spustenie vo vývoji: `./gradlew runClient`.
Bez lokálnej inštalácie: nahraj priečinok na GitHub, workflow `build` vytvorí jar.

## Použitie
- Blueprint (kreatív): klik na vrch bloku postaví stožiar s konzolou a izolátorom.
- Wire Tool: klik na dva izolátory; Shift + pravý klik do vzduchu mení typ.
- Pult RCCS: pravý klik, číslo vlaku, VYHLÁSIŤ VLAK. Súbory: `config/RailCatenary/Hlasenia/12345.ogg` na serveri.
- Zariadenia: `/rc device add Q1 breaker`, `/rc device add QS1 disconnector Q1`, `/rc device on QS1`, `/rc device list`.

## Počítač a tabule
    /rc sign <x> <y> <z> kosice
V počítači (uložiť a spustiť):

    print(rc.setTrain("kosice", "605", "Bratislava", "14:10", "2", "5", ""))
    print(rc.announce("605"))
    print(rc.device("on", "Q1"))
    print(rc.devices())

Ďalej: `rc.removeTrain(stanica, vlak)`, `rc.device("tech", "Q1", "Novak")`.
Limity: 100 000 inštrukcií, súbor 5000 znakov; pamäť programu nie je tvrdo obmedzená, preto má prístup iba dispečer.

## Projekty
`studio/` je webový editor. Export `.rcproj` patrí do `config/RailCatenary/Projekty/`; `/rc import subor.rcproj`
stavia od bodu 2 bloky východne a južne od hráča.

## Trakcia
Blueprint: Shift + pravý klik do vzduchu prepína konzolu, portál a napínací stožiar.
Wire Tool: `/rc wire sag 1.5`, `/rc wire color FF0000`, `/rc wire width 3`, `/rc wire reset`.
Trasa vodiča sa vedie reťazením konektorov. Prechodový úsek: dva napínacie stožiare s prekrývajúcimi sa vodičmi.

## Nákres a reproduktory
`/rc speaker x y z kosice`; v pulte zadaj stanicu. Nahrávka `kosice_605.ogg` má prednosť pred `605.ogg`.
Nákres: pult → Nákres. Do poľa vľavo dole píš typ poruchy, meno technika alebo číslo výluky.
Miesto zariadenia: `/rc device loc Q1 usek-A:120,64,30`.

## Dizajn a ComputerCraft
`/rc design kosice 000000 FFFFFF Košice hlavná stanica` alebo v Studiu.
ComputerCraft: v `config/railcatenary.cfg` zapni `computercraft.enabled`; pult je potom periféria `rccs`.

## Neurobené
TrainCraft integrácia, priama OpenComputers integrácia, výber písma tabúľ, textúry vo vyššej kvalite,
Studio mapa rozvodní, spustené nasadenie Studia na internet.

## Bonder, displeje a konzola
Bonderom klikni na počítač a potom na tabuľu. Tabule rovnakého typu vedľa seba tvoria jeden displej (max 8 x 6).
V počítači: `print(rc.train("605", "Bratislava", "14:10", "2", "5", ""))`, zrušenie `rc.untrain("605")`.
Nastaviteľná konzola: polož na bok stožiara, pravý klik otvorí nastavenie.

## Trakcia 0.0.13
Konzola v ruke + pravý klik do vzduchu: nastavenia pred položením. Pravý klik na položenú konzolu: úprava.
Wire Tool: napínadlo + konzola = napínacie lano. Shift + pravý klik na konzolu/izolátor/napínadlo zmaže jeho vodiče.

## Dispečing vlakov (0.0.14)
1. Postav Dispečerský počítač, pravým klikom ho zapni. 2. Bonder: počítač, potom monitor. 3. Bonder: počítač, potom tabule.
4. Renamer premenovaný v nákove na Nast1 / Kol0 až Kol60, klik na tabuľu. Tabuľa bez mena je odchodová.
5. Na monitore: Ďalšie stanice, Vytváranie vlakov, Priradenie, Odchodové tabule...
Wire Tool: pravý klik do vzduchu otvorí výber kábla. Druhá konzola: klik konzolou na položenú konzolu.

## Live vedenie a elektroskrine (0.0.15)
Wire Tool (klik do vzduchu): Live mód. Pretrhnutie je náhodné (config `live.meanMinutes`) alebo `/rc break`.
Oprava: opravárenským nástrojom klikni na oba konce, potom Wire Toolom natiahni nový drôt.
Elektroskriňa: Wire Toolom ju spoj s konzolou. Po oprave ju pravým klikom nástrojom zapni.

## Električky (0.0.18)
1. Električkový počítač zapni, bonderom prepoj monitor a tabule.
2. Na monitore vytvor konečné, prípadne typy, a potom linky.
3. Renamer premenovaný v nákove napr. Hlavní-Nádraží.1.A, klik na tabuľu; do četu príde kód zastávky.
4. Vodič po odchode: `/rc tram exit <kód>`. Stanice na monitore: predchádzajúca zastávka a čas od nej.
Semafor: body zvislo voľno, vodorovne stoj; prepína sa sám po 20 až 40 sekundách.

## Web (0.0.19)
Dispečerský počítač → Prepojiť s webom → kód zadaj na stránke. Nasadenie stránky: `web/README.md`.
Koľaje môžu mať písmená (3V); v nákove `Kol3V`. Dizajny tabúľ sa menia na webe.

## Nové 3 fázy
1. Kód hotový: modely stožiarov, portály, napínanie, nastavenie vodičov.
2. Kód hotový: nákres RCCS, poruchy a technici v okne, reproduktory staníc, hlasitosť.
3. Kód hotový: dizajn a animácia tabúľ, kontrola a zvýrazňovanie Lua, ComputerCraft periféria.

Herná časť nebola skompilovaná. Testy: `LUAJ=<zdrojaky luaj> sh test-core.sh`, `cd studio && python3 test_studio.py`.
Stavebný základ pochádza zo šablóny GTNewHorizons/ExampleMod1.7.10.
