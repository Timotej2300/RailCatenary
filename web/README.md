# RailCatenary web
## Nasadenie na Vercel
1. vercel.com → Add New → Project → import repozitára, **Root Directory: web**.
2. V projekte: Storage / Marketplace → Upstash Redis (free) a prepoj s projektom. Vzniknú premenné
   `KV_REST_API_URL` a `KV_REST_API_TOKEN`. Potom Redeploy.
3. Meno projektu `railcatenary` dá adresu railcatenary.vercel.app (ak je voľné). Inú adresu zapíš
   v `config/railcatenary.cfg` do `web.url`.

## Lokálne
`node dev.js` (Node 20+), v configu hry `web.url = http://127.0.0.1:3000`.

Mod vyžaduje Javu 8 update 101 alebo novšiu, staršia nedôveruje certifikátu webu.
Free databáza má mesačný limit príkazov; pri dlhom behu servera zvýš `web.seconds`.
