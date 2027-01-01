# RailCatenary Central
## Vercel (Root Directory: web)
Premenné: `KV_REST_API_URL`, `KV_REST_API_TOKEN` (Upstash Redis) a **`OWNER_SETUP_KEY`** (dlhý náhodný reťazec,
potrebný na vytvorenie prvého účtu Owner). Po pridaní premenných daj Redeploy.
Voliteľne e-maily cez Resend: `RESEND_API_KEY`, `MAIL_FROM` (overená doména). Iná adresa webu: `APP_URL`.
Bez e-mailu aplikácia zobrazí jednorazový odkaz, ktorý pošleš používateľovi sám.

## Oprávnenia (kontroluje server, `lib/auth.js`)
Owner: všetko. Admin: všetko okrem správy účtov Owner/Admin. Dispečer: operácie s vlakmi. Mapy upravuje Owner, Admin a Technik, ostatní ich vidia.
Výpravca: operácie, priraďovanie, koľaje. Priraďovač: vytváranie a priraďovanie.
Rušňovodič, Technik, Stavbár: zatiaľ iba prehľad a služby.

## Skúšanie
`node dev.js` (inštalačný kľúč `dev-setup-key`, dáta iba v pamäti), `node test.js`.

## Ešte chýba
Živý stav na mape, senzory v hre a traťové úseky, staničná a traťová mapa, jazdy rušňovodičov, napájanie,
poruchy, stavebné úlohy.
