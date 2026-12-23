# RailCatenary Studio
    python3 server.py          # http://127.0.0.1:8080
    python3 test_studio.py     # test

Online prevádzka: spusti na vlastnom serveri za HTTPS reverzným proxy (napr. Caddy, nginx) a nastav `RC_HTTPS=1`.
Limit prihlásení je podľa IP, za proxy ho nastav aj v proxy. Databázu `studio.db` zálohuj.

Export skopíruj do `config/RailCatenary/Projekty/` a v hre zadaj `/rc import nazov.rcproj`
alebo v počítači `print(rc.import("nazov.rcproj"))` (ten načíta aj Lua programy).

## Nasadenie (Docker, neotestované)
Server s Dockerom a doménou nasmerovanou na jeho IP: `DOMAIN=studio.example.sk docker compose up -d`.
Caddy vybaví HTTPS. Za proxy majú všetci rovnakú IP, takže limit 20 prihlásení za minútu je spoločný.
