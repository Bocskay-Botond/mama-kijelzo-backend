# Mama Kijelző – Backend

## Helyi tesztelés
```bash
npm install
npm start
```
Majd nyisd meg: http://localhost:3000

## Railway deploy
1. GitHub repo-ba töltsd fel
2. Railway.app → New Project → Deploy from GitHub
3. Environment variables beállítása:
   - NTFY_TOPIC = (egyedi neved, pl. mama-kijelzo-pistike-2024)
   - SAJAT_NEV  = (a te neved, pl. "Pistike")

## Végpontok
- GET  /          → webes UI (szeretlek gomb)
- POST /send-love → üzenet küldése
- POST /reply     → anyukád válasza (ESP8266 hívja)
- GET  /status    → ESP8266 lekérdezés
- GET  /health    → health check
