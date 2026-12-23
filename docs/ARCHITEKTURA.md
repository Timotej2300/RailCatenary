# Architektúra

## Dva projekty
- **mód** (tento repozitár), Java 8
- **RailCatenary Studio** (samostatný repozitár), web
- spoločný formát `.rcproj`: ZIP s `manifest.json` (formatVersion, hash každého súboru), `network.json`,
  `stations.json`, `signs/`, `rccs.json`, `lua/`, `sounds/*.ogg`

## Moduly módu
| Balík | Obsah | Stav |
|---|---|---|
| core | model siete, blokovania, vyhľadanie hlásení; bez závislosti na MC | otestované |
| block, item, world, net, client | stožiare, Wire Tool, ukladanie, synchronizácia, vykresľovanie | napísané, neskompilované |
| announce | prehrávanie, reproduktory, história | plán |
| rccs | zariadenia vo svete, GUI dispečera | plán (logika v core) |
| computer | vlastný Lua počítač | plán |
| signs | tabule | plán |
| project | import `.rcproj` | plán |
| compat | TrainCraft, ComputerCraft, OpenComputers (iba ak sú nainštalované) | plán |

## Kľúčové rozhodnutia a riziká
- **Autorita servera:** klient vodiče iba kreslí. Teraz sa posiela celý zoznam dimenzie; neskôr rozdiely po chunkoch.
- **Zvuk v multiplayeri:** klienti súbory zo servera nemajú. Server pošle ID a hash, klient si chýbajúci OGG
  stiahne po častiach do vyrovnávacej pamäte (limit 5 MB) a prehrá cez SoundSystem (Paulscode).
  Treba prototyp. Zatiaľ iba OGG; MP3 nie.
- **Lua:** vstavaný Lua interpreter v Jave (kandidáti LuaJ, Cobalt). Beží iba na serveri, bez `io`, `os`,
  `luajava`, `load` bajtkódu; limit inštrukcií a pamäte, virtuálny súborový systém. Pamäťový limit je v JVM
  ťažký, preto ho treba overiť pred implementáciou.
- **Import:** iba z priečinka `config/RailCatenary/Projekty`, kontrola ciest v ZIP, veľkostí a hashov.
  Lua API `rc.project.import` bude volať tú istú službu ako `/rc import`.

Fázy vývoja sú v README.md.
