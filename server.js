// ============================================================
//  MAMA KIJELZŐ – Backend szerver
//  Node.js + Express
//  Deploy: Railway vagy Render (ingyenes)
//
//  Végpontok:
//    POST /send-love     → te küldesz szeretlek üzenetet
//    POST /reply         → anyukád megnyomja a gombot
//    GET  /status        → ESP8266 lekérdezi az állapotot
//    GET  /              → webes UI (szeretlek gomb)
// ============================================================

const express = require('express');
const app = express();
app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// --- Konfiguráció ---
// Ezeket állítsd be Railway/Render environment variable-ként!
const PORT          = process.env.PORT || 3000;
const NTFY_TOPIC    = process.env.NTFY_TOPIC || 'mama-kijelzo-teszt-123';  // egyedi név!
const SAJAT_NEV     = process.env.SAJAT_NEV  || 'A fiad';

// --- Állapot tárolás (memóriában, szerver újrainduláskor nullázódik) ---
let allapot = {
  ujUzenet: false,          // van-e olvasatlan szeretlek üzenet
  uzenetKuldo: '',          // ki küldte
  uzenetIdeje: null,        // mikor küldte (timestamp)
  anyukaValasz: false,      // anyukád válaszolt-e
  anyukaValaszSzoveg: '',   // mit válaszolt
  anyukaValaszIdeje: null,  // mikor válaszolt
};

// ============================================================
//  GET / – Webes UI (telefonos gomb)
// ============================================================
app.get('/', (req, res) => {
  res.send(`<!DOCTYPE html>
<html lang="hu">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
  <title>Mama kijelző</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
      background: linear-gradient(135deg, #1a0828 0%, #0d0018 100%);
      min-height: 100vh;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 24px;
      color: #fff;
    }
    h1 {
      font-size: 22px;
      color: #ffd700;
      margin-bottom: 6px;
      letter-spacing: 1px;
    }
    .subtitle {
      font-size: 13px;
      color: #9060a8;
      margin-bottom: 40px;
    }
    .card {
      background: rgba(255,255,255,0.06);
      border: 1px solid rgba(255,215,0,0.2);
      border-radius: 20px;
      padding: 28px 24px;
      width: 100%;
      max-width: 340px;
      text-align: center;
    }
    .btn-love {
      width: 100%;
      padding: 18px;
      font-size: 20px;
      font-weight: bold;
      border: none;
      border-radius: 50px;
      background: linear-gradient(135deg, #e8006a, #ff6fa3);
      color: #fff;
      cursor: pointer;
      letter-spacing: 0.5px;
      box-shadow: 0 4px 20px rgba(232,0,106,0.5);
      transition: transform 0.1s, box-shadow 0.1s;
      margin-bottom: 16px;
    }
    .btn-love:active { transform: scale(0.97); box-shadow: 0 2px 10px rgba(232,0,106,0.4); }
    .btn-love:disabled { opacity: 0.5; cursor: not-allowed; transform: none; }
    .status {
      font-size: 13px;
      color: #c47ec0;
      min-height: 20px;
      margin-top: 8px;
    }
    .status.ok  { color: #7ecfaa; }
    .status.err { color: #ff6060; }
    .valasz-box {
      margin-top: 24px;
      padding: 16px;
      background: rgba(255,215,0,0.08);
      border: 1px solid rgba(255,215,0,0.25);
      border-radius: 14px;
      display: none;
    }
    .valasz-box.lathato { display: block; }
    .valasz-szoveg {
      color: #ffd700;
      font-size: 16px;
      font-weight: bold;
    }
    .valasz-ido {
      color: #9060a8;
      font-size: 11px;
      margin-top: 6px;
    }
    .info {
      margin-top: 32px;
      font-size: 11px;
      color: #4a3058;
      line-height: 1.6;
    }
  </style>
</head>
<body>
  <h1>♥ Mama kijelző</h1>
  <p class="subtitle">Küldj üzenetet anyukádnak</p>

  <div class="card">
    <button class="btn-love" id="btnLove" onclick="kuldjSzeretlek()">
      ♥ Szeretlek, anyukám!
    </button>
    <div class="status" id="status">Kész a küldésre</div>

    <div class="valasz-box" id="valaszBox">
      <div style="font-size:11px;color:#9060a8;margin-bottom:6px;">✦ ANYUKÁD VÁLASZA</div>
      <div class="valasz-szoveg" id="valaszSzoveg"></div>
      <div class="valasz-ido" id="valaszIdo"></div>
    </div>
  </div>

  <div class="info">
    Az üzenet megjelenik anyukád kijelzőjén.<br>
    Ha visszajelez, értesítést kapsz a telefonodra.
  </div>

  <script>
    // Anyukád válaszát 10 másodpercenként lekérdezi
    async function kuldjSzeretlek() {
      const btn = document.getElementById('btnLove');
      const status = document.getElementById('status');
      btn.disabled = true;
      status.className = 'status';
      status.textContent = 'Küldés...';
      try {
        const r = await fetch('/send-love', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ kuldo: '${SAJAT_NEV}' })
        });
        if (r.ok) {
          status.className = 'status ok';
          status.textContent = '✓ Elküldve! Anyukád kijelzője mutatja.';
          setTimeout(() => {
            btn.disabled = false;
            status.className = 'status';
            status.textContent = 'Kész a küldésre';
          }, 30000); // 30mp után újra küldhető
        } else {
          throw new Error('Szerver hiba');
        }
      } catch(e) {
        status.className = 'status err';
        status.textContent = '✗ Hiba! Próbáld újra.';
        btn.disabled = false;
      }
    }

    // Válasz lekérdezése
    async function lekerdezValasz() {
      try {
        const r = await fetch('/status');
        const d = await r.json();
        if (d.anyukaValasz && d.anyukaValaszSzoveg) {
          document.getElementById('valaszBox').className = 'valasz-box lathato';
          document.getElementById('valaszSzoveg').textContent = d.anyukaValaszSzoveg;
          const ido = d.anyukaValaszIdeje
            ? new Date(d.anyukaValaszIdeje).toLocaleTimeString('hu-HU', {hour:'2-digit',minute:'2-digit'})
            : '';
          document.getElementById('valaszIdo').textContent = ido ? ido + '-kor válaszolt' : '';
        }
      } catch(e) {}
    }
    setInterval(lekerdezValasz, 10000);
    lekerdezValasz();
  </script>
</body>
</html>`);
});

// ============================================================
//  POST /send-love – Szeretlek üzenet küldése
//  Hívja: a webes gomb VAGY az ESP8266 gomb 1
// ============================================================
app.post('/send-love', async (req, res) => {
  const kuldo = req.body.kuldo || SAJAT_NEV;
  console.log(`[send-love] Küldő: ${kuldo}`);

  allapot.ujUzenet      = true;
  allapot.uzenetKuldo   = kuldo;
  allapot.uzenetIdeje   = new Date().toISOString();
  allapot.anyukaValasz  = false;  // új üzenetnél töröljük a régi választ
  allapot.anyukaValaszSzoveg = '';

  res.json({ ok: true, kuldo });
});

// ============================================================
//  POST /reply – Anyukád gomb 2 megnyomása
//  Hívja: az ESP8266 amikor anyukád megnyomja a gombot
// ============================================================
app.post('/reply', async (req, res) => {
  const szoveg = req.body.szoveg || 'Én is szeretlek! ♥';
  console.log(`[reply] Anyukád válasza: ${szoveg}`);

  allapot.anyukaValasz       = true;
  allapot.anyukaValaszSzoveg = szoveg;
  allapot.anyukaValaszIdeje  = new Date().toISOString();
  allapot.ujUzenet           = false;  // elolvasottnak jelöljük

  // --- Push értesítés ntfy.sh-n keresztül ---
  try {
    // Headerben csak ASCII mehet, ékezetmentesítünk
    const tisztaSzoveg = szoveg
      .replace(/♥/g, '<3')
      .replace(/✿/g, '*')
      .replace(/á/g,'a').replace(/é/g,'e').replace(/í/g,'i')
      .replace(/ó/g,'o').replace(/ö/g,'o').replace(/ő/g,'o')
      .replace(/ú/g,'u').replace(/ü/g,'u').replace(/ű/g,'u')
      .replace(/Á/g,'A').replace(/É/g,'E').replace(/Í/g,'I')
      .replace(/Ó/g,'O').replace(/Ö/g,'O').replace(/Ő/g,'O')
      .replace(/Ú/g,'U').replace(/Ü/g,'U').replace(/Ű/g,'U');
    const response = await fetch(`https://ntfy.sh/${NTFY_TOPIC}`, {
      method: 'POST',
      headers: {
        'Title': 'Anyukad visszajelzett! <3',
        'Priority': 'high',
        'Tags': 'heart,tada',
        'Content-Type': 'text/plain',
      },
      body: tisztaSzoveg,
    });
    if (response.ok) {
      console.log('[reply] Push értesítés elküldve ntfy.sh-ra');
    }
  } catch (e) {
    console.error('[reply] Push hiba:', e.message);
    // Nem állítjuk le a választ, push hiba nem blokkoló
  }

  res.json({ ok: true });
});

// ============================================================
//  GET /status – ESP8266 lekérdezi az állapotot
//  30 másodpercenként hívja a NodeMCU
// ============================================================
app.get('/status', (req, res) => {
  res.json(allapot);

  // Ha az ESP8266 lekérdezte az új üzenetet, töröljük az újság-jelzőt
  // (de magát az üzenet adatát megtartjuk)
  if (allapot.ujUzenet) {
    allapot.ujUzenet = false;
    console.log('[status] ESP8266 lekérdezte az új üzenetet');
  }
});

// ============================================================
//  GET /health – Railway/Render health check
// ============================================================
app.get('/health', (req, res) => {
  res.json({ ok: true, uptime: process.uptime() });
});

// ============================================================
//  Szerver indítás
// ============================================================
app.listen(PORT, () => {
  console.log(`\n=== MAMA KIJELZŐ BACKEND ===`);
  console.log(`Port: ${PORT}`);
  console.log(`ntfy.sh topic: ${NTFY_TOPIC}`);
  console.log(`Webes UI: http://localhost:${PORT}`);
  console.log(`============================\n`);
});
