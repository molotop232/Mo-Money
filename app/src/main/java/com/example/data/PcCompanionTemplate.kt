package com.example.data

/**
 * Generates a standalone PC web companion HTML file wired dynamically to the active Firebase project
 * and named Firestore database for real-time Android <-> PC financial monitoring across all collections
 * (including v1.5.0 features: Yape/Plin debit wallet + editable bank/last4/expiry, S/ & $ split balances with real deltas, custom categories,
 * recurring rules with 1-click confirmation, and month-over-month comparison).
 */
object PcCompanionTemplate {
    fun buildHtml(
        apiKey: String,
        projectId: String,
        storageBucket: String,
        messagingSenderId: String,
        databaseId: String
    ): String = """<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Mo Money · Monitor PC en Tiempo Real</title>
<style>
  :root {
    --ink:#17171A; --muted:#6B7280; --glass:rgba(255,255,255,0.78); --chip:rgba(255,255,255,0.68);
    --border:rgba(255,255,255,0.92); --line:rgba(23,23,26,0.08);
    --green:#059669; --green-bg:rgba(5,150,105,0.12); --red:#DC2626; --red-bg:rgba(220,38,38,0.12);
    --bg:radial-gradient(circle at 10% 10%,#DBEAFE,transparent 45%),radial-gradient(circle at 90% 12%,#EDE9FE,transparent 42%),radial-gradient(circle at 30% 45%,#FFEDD5,transparent 48%),radial-gradient(circle at 88% 70%,#FCE7F3,transparent 45%),#F7F4F9;
    --on-ink:#FFFFFF;
  }
  body.dark {
    --ink:#F4F4F6; --muted:#A1A1AA; --glass:rgba(24,24,30,0.76); --chip:rgba(36,36,44,0.82);
    --border:rgba(255,255,255,0.12); --line:rgba(255,255,255,0.08);
    --green:#34D399; --green-bg:rgba(52,211,153,0.16); --red:#F87171; --red-bg:rgba(248,113,113,0.16);
    --bg:radial-gradient(circle at 12% 10%,rgba(49,46,129,0.45),transparent 46%),radial-gradient(circle at 88% 12%,rgba(19,78,74,0.38),transparent 44%),radial-gradient(circle at 35% 78%,rgba(112,26,117,0.32),transparent 46%),#0B0B10;
    --on-ink:#0E0E12;
  }
  * { box-sizing:border-box; font-family:Inter,system-ui,-apple-system,sans-serif; }
  body { margin:0; min-height:100vh; color:var(--ink); background:var(--bg); padding:22px; transition:background 0.25s,color 0.25s; }
  .wrap { max-width:1200px; margin:0 auto; }
  .glass { background:var(--glass); border:1px solid var(--border); backdrop-filter:blur(20px); border-radius:22px; padding:18px; box-shadow:0 12px 32px rgba(0,0,0,0.08); }
  header { display:flex; align-items:center; justify-content:space-between; gap:12px; margin-bottom:14px; flex-wrap:wrap; }
  .brand { display:flex; align-items:center; gap:12px; }
  .logo { width:42px; height:42px; border-radius:14px; background:var(--ink); color:var(--on-ink); display:flex; align-items:center; justify-content:center; font-weight:800; font-size:17px; letter-spacing:-0.05em; }
  h1 { margin:0; font-size:22px; letter-spacing:-0.03em; }
  .sub { font-size:12px; color:var(--muted); font-weight:500; }
  .pill { display:inline-flex; align-items:center; gap:6px; padding:8px 13px; border-radius:999px; border:1px solid var(--border); background:var(--chip); color:var(--ink); font-weight:600; font-size:12.5px; cursor:pointer; }
  .pill.active, .pill.dark { background:var(--ink); color:var(--on-ink); border-color:var(--ink); }
  .dot { width:8px; height:8px; border-radius:50%; background:var(--green); }
  .tabs { display:flex; gap:8px; flex-wrap:wrap; margin-bottom:16px; }
  .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(210px,1fr)); gap:13px; margin-bottom:16px; }
  .kpi-lbl { font-size:12px; color:var(--muted); font-weight:600; }
  .kpi-val { font-size:26px; font-weight:700; margin-top:4px; letter-spacing:-0.03em; }
  .kpi-note { font-size:11.5px; color:var(--muted); margin-top:4px; }
  .cols { display:grid; grid-template-columns:1.55fr 1fr; gap:16px; align-items:start; }
  .cols-eq { display:grid; grid-template-columns:repeat(auto-fit,minmax(320px,1fr)); gap:16px; }
  @media(max-width:860px){ .cols { grid-template-columns:1fr; } }
  table { width:100%; border-collapse:collapse; font-size:13px; }
  th { text-align:left; font-size:11px; color:var(--muted); padding:8px 6px; border-bottom:1px solid var(--line); text-transform:uppercase; letter-spacing:0.04em; }
  td { padding:10px 6px; border-bottom:1px solid var(--line); }
  input, select { width:100%; padding:10px 12px; border-radius:12px; border:1px solid var(--line); background:var(--chip); color:var(--ink); font-size:13px; margin-bottom:8px; }
  .row { display:flex; align-items:center; justify-content:space-between; gap:10px; }
  .pos { color:var(--green); font-weight:700; }
  .neg { color:var(--ink); font-weight:600; }
  .badge { font-size:11px; font-weight:700; padding:3px 8px; border-radius:999px; background:var(--chip); color:var(--muted); }
  .badge.ok { background:var(--green-bg); color:var(--green); }
  .badge.warn { background:var(--red-bg); color:var(--red); }
  .btn-sm { background:var(--chip); color:var(--ink); border:1px solid var(--line); border-radius:10px; padding:5px 9px; cursor:pointer; font-weight:600; font-size:11.5px; }
  .btn-del { background:var(--red-bg); color:var(--red); border:none; border-radius:8px; padding:5px 8px; cursor:pointer; font-weight:700; font-size:11.5px; }
  .bar-bg { position:relative; height:8px; background:var(--line); border-radius:999px; overflow:hidden; margin-top:5px; }
  .bar-fill { height:100%; background:var(--ink); border-radius:999px; transition:width 0.2s; }
  .bar-fill.over { background:var(--red); }
  .bar-prev { position:absolute; left:0; top:0; height:100%; background:rgba(107,114,128,0.32); border-radius:999px; }
  .empty { padding:20px 10px; text-align:center; font-size:13px; color:var(--muted); }
  #loginBox { max-width:480px; margin:72px auto; text-align:center; padding:30px 26px; }
  .hint { font-size:12.5px; color:var(--muted); margin-top:10px; line-height:1.5; }
  .section { display:none; }
  .section.active { display:block; }
  .card-vis { border-radius:20px; padding:20px; color:#fff; background:linear-gradient(135deg,#1E1B4B,#4C1D95,#0F172A); margin-bottom:12px; }
  .card-debit-yape { background:linear-gradient(135deg,#1B1B21,#312D3D,#17171A); }
  .card-debit-plin { background:linear-gradient(135deg,#0F2233,#163A4D,#101720); }
  .cmp-box { padding:12px; border-radius:14px; background:var(--chip); border:1px solid var(--line); }
  footer { text-align:center; margin-top:22px; font-size:11.5px; color:var(--muted); }
</style>
</head>
<body>
<div class="wrap">
  <div id="loginBox" class="glass">
    <div class="logo" style="margin:0 auto 14px auto;width:58px;height:58px;font-size:22px;border-radius:18px;">Mo</div>
    <h1>Mo Money · Monitor PC</h1>
    <p class="hint">Inicia sesión con tu misma cuenta de Google para monitorear y editar tus finanzas reales en vivo junto con tu celular Android.</p>
    <button id="btnLogin" class="pill dark" style="margin-top:14px;padding:12px 24px;font-size:14px;">Continuar con Google</button>
    <p id="loginErr" class="hint" style="color:var(--red);"></p>
    <p class="hint">Consejo: para que la ventana de Google funcione en navegador local, abre esta carpeta con <code>python -m http.server 8080</code> y visita <code>http://localhost:8080</code>.</p>
  </div>

  <div id="app" style="display:none;">
    <header>
      <div class="brand">
        <div class="logo">Mo</div>
        <div>
          <h1>Mo Money</h1>
          <div class="sub">Nube privada en tiempo real · Android ↔ PC</div>
        </div>
      </div>
      <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
        <span class="pill"><span class="dot"></span><span id="userEmail">Conectado</span></span>
        <span class="pill" id="versionPill">v1.5.1</span>
        <button id="btnCheckUpdate" class="pill">Buscar actualizaciones</button>
        <button id="btnPen" class="pill active">S/ PEN</button>
        <button id="btnUsd" class="pill">$ USD</button>
        <button id="btnRate" class="pill">TC: 3.49</button>
        <button id="btnCsv" class="pill">CSV</button>
        <button id="btnTheme" class="pill">Nocturno</button>
        <button id="btnLogout" class="pill">Salir</button>
      </div>
    </header>

    <div id="updateBanner" class="glass" style="display:none;margin-bottom:14px;padding:12px 16px;">
      <div class="row" style="flex-wrap:wrap;">
        <div>
          <span style="font-weight:700;font-size:13.5px;" id="updateBannerTitle">Nueva versión disponible</span>
          <span class="sub" id="updateBannerNotes" style="margin-left:8px;"></span>
        </div>
        <button id="btnApplyPcUpdate" class="pill dark">Actualizar</button>
      </div>
    </div>

    <div class="tabs">
      <button class="pill active" data-tab="overview">Resumen</button>
      <button class="pill" data-tab="activity">Movimientos</button>
      <button class="pill" data-tab="budgets">Presupuestos</button>
      <button class="pill" data-tab="subs">Suscripciones y Fijos</button>
      <button class="pill" data-tab="goals">Metas y Préstamos</button>
      <button class="pill" data-tab="cards">Tarjetas</button>
      <div style="margin-left:auto;display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
        <button id="btnPrevMonth" class="pill" aria-label="Mes anterior">‹</button>
        <span class="pill active" id="monthLabelPill">Mes actual</span>
        <button id="btnNextMonth" class="pill" aria-label="Mes siguiente">›</button>
        <button id="btnToggleAccounts" class="pill">Ajustar saldos</button>
      </div>
    </div>

    <div id="editAccountsBox" class="glass" style="display:none;margin-bottom:16px;">
      <div class="row" style="margin-bottom:10px;flex-wrap:wrap;">
        <div>
          <div style="font-weight:700;font-size:15px;">Ajustar saldos de cuentas</div>
          <div class="sub">Edita tus saldos totales o separa saldos reales en S/ y $; se actualizan en Android y en tu nube.</div>
        </div>
        <button id="btnCloseAccounts" class="btn-sm">Cerrar</button>
      </div>
      <label style="display:inline-flex;align-items:center;gap:8px;font-size:12.5px;font-weight:600;margin-bottom:10px;cursor:pointer;">
        <input id="eSplit" type="checkbox" style="width:auto;margin:0;" />
        Separar saldos reales en S/ (PEN) y $ (USD)
      </label>
      <div id="singleAccountsGrid" class="grid" style="margin-bottom:8px;">
        <div><div class="sub" style="margin-bottom:4px;">Saldo Diario</div><input id="eEveryday" type="number" step="0.01" /></div>
        <div><div class="sub" style="margin-bottom:4px;">Ahorros</div><input id="eSavings" type="number" step="0.01" /></div>
        <div><div class="sub" style="margin-bottom:4px;">Invertido</div><input id="eInvested" type="number" step="0.01" /></div>
      </div>
      <div id="splitAccountsGrid" class="grid" style="display:none;margin-bottom:8px;">
        <div>
          <div class="sub" style="margin-bottom:4px;font-weight:700;">Diario (S/ · $)</div>
          <input id="eEverydayPen" type="number" step="0.01" placeholder="S/ PEN" />
          <input id="eEverydayUsd" type="number" step="0.01" placeholder="$ USD" />
        </div>
        <div>
          <div class="sub" style="margin-bottom:4px;font-weight:700;">Ahorros (S/ · $)</div>
          <input id="eSavingsPen" type="number" step="0.01" placeholder="S/ PEN" />
          <input id="eSavingsUsd" type="number" step="0.01" placeholder="$ USD" />
        </div>
        <div>
          <div class="sub" style="margin-bottom:4px;font-weight:700;">Invertido (S/ · $)</div>
          <input id="eInvestedPen" type="number" step="0.01" placeholder="S/ PEN" />
          <input id="eInvestedUsd" type="number" step="0.01" placeholder="$ USD" />
        </div>
      </div>
      <button id="btnSaveAccounts" class="pill dark">Guardar saldos</button>
    </div>

    <div id="emptyCfgBanner" class="glass" style="display:none;margin-bottom:16px;">
      <div class="row" style="flex-wrap:wrap;">
        <div>
          <div style="font-weight:700;font-size:15px;">Tu cuenta en la nube está vacía</div>
          <div class="sub">Inicializa tu cuenta personal desde aquí o completa el asistente en tu celular Android.</div>
        </div>
        <button id="btnInitClean" class="pill dark">Crear cuenta limpia (en cero)</button>
      </div>
    </div>

    <div class="grid">
      <div class="glass"><div class="kpi-lbl">Patrimonio Total</div><div class="kpi-val" id="kWorth">S/ 0.00</div><div class="kpi-note" id="kNetMonth">Neto del mes: —</div></div>
      <div class="glass"><div class="kpi-lbl">Saldo Diario</div><div class="kpi-val" id="kEveryday">S/ 0.00</div><div class="kpi-note" id="kEverydaySub">Disponible inmediato</div></div>
      <div class="glass"><div class="kpi-lbl">Ahorros</div><div class="kpi-val" id="kSavings">S/ 0.00</div><div class="kpi-note" id="kSavingsSub">0 metas</div></div>
      <div class="glass"><div class="kpi-lbl">Invertido</div><div class="kpi-val" id="kInvested">S/ 0.00</div><div class="kpi-note" id="kInvestedSub">Suscripciones: 0</div></div>
    </div>

    <!-- OVERVIEW -->
    <div id="tab-overview" class="section active">
      <div class="glass" style="margin-bottom:16px;">
        <div class="row" style="margin-bottom:10px;flex-wrap:wrap;">
          <div>
            <h3 style="margin:0;">Comparativa mes actual vs mes anterior</h3>
            <div class="sub" id="cmpSubtitle">—</div>
          </div>
          <span class="badge" id="cmpNetBadge">—</span>
        </div>
        <div class="grid" style="margin-bottom:10px;">
          <div class="cmp-box">
            <div class="row"><span class="sub" style="font-weight:700;">Ingresos</span><span class="badge" id="cmpIncPct">—</span></div>
            <div style="font-size:20px;font-weight:700;margin-top:4px;" id="cmpIncCur">S/ 0.00</div>
            <div class="sub" id="cmpIncPrev">Anterior: S/ 0.00</div>
          </div>
          <div class="cmp-box">
            <div class="row"><span class="sub" style="font-weight:700;">Gastos</span><span class="badge" id="cmpExpPct">—</span></div>
            <div style="font-size:20px;font-weight:700;margin-top:4px;" id="cmpExpCur">S/ 0.00</div>
            <div class="sub" id="cmpExpPrev">Anterior: S/ 0.00</div>
          </div>
          <div class="cmp-box">
            <div class="row"><span class="sub" style="font-weight:700;">Balance neto</span><span class="badge" id="cmpNetPct">—</span></div>
            <div style="font-size:20px;font-weight:700;margin-top:4px;" id="cmpNetCur">S/ 0.00</div>
            <div class="sub" id="cmpNetPrev">Anterior: S/ 0.00</div>
          </div>
        </div>
        <div id="cmpCatsBox" class="cols-eq"></div>
      </div>

      <div class="cols">
        <div class="glass">
          <div class="row" style="margin-bottom:10px;">
            <h3 style="margin:0;">Últimos movimientos</h3>
            <span class="badge" id="txCountBadge">0</span>
          </div>
          <table>
            <thead><tr><th>Fecha</th><th>Concepto</th><th>Categoría</th><th>Cuenta</th><th style="text-align:right;">Monto</th><th></th></tr></thead>
            <tbody id="overviewTxBody"></tbody>
          </table>
        </div>
        <div style="display:flex;flex-direction:column;gap:14px;">
          <div class="glass">
            <h3 style="margin:0 0 10px 0;">Registrar movimiento</h3>
            <select id="fType"><option value="expense">Gasto (−)</option><option value="income">Ingreso (+)</option></select>
            <input id="fAmount" type="number" step="0.01" placeholder="Monto en divisa activa" />
            <input id="fName" type="text" placeholder="Concepto (ej. Almuerzo, Salario)" />
            <select id="fCat"></select>
            <select id="fAcc"></select>
            <input id="fNotes" type="text" placeholder="Nota opcional" />
            <button id="btnAdd" class="pill dark" style="width:100%;justify-content:center;padding:11px;">Guardar y sincronizar</button>
          </div>
          <div class="glass">
            <h3 style="margin:0 0 10px 0;">Resumen de presupuestos</h3>
            <div id="overviewBudgetsBox"></div>
          </div>
        </div>
      </div>
    </div>

    <!-- ACTIVITY -->
    <div id="tab-activity" class="section">
      <div class="glass">
        <div class="row" style="margin-bottom:12px;flex-wrap:wrap;">
          <h3 style="margin:0;">Historial completo</h3>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <input id="fSearch" placeholder="Buscar..." style="width:200px;margin:0;" />
            <select id="fFilterType" style="width:140px;margin:0;">
              <option value="all">Todos</option>
              <option value="expense">Gastos</option>
              <option value="income">Ingresos</option>
              <option value="transfer">Transferencias</option>
            </select>
          </div>
        </div>
        <table>
          <thead><tr><th>Fecha</th><th>Hora</th><th>Concepto</th><th>Categoría</th><th>Cuenta</th><th>Nota</th><th style="text-align:right;">Monto</th><th></th></tr></thead>
          <tbody id="fullTxBody"></tbody>
        </table>
      </div>
    </div>

    <!-- BUDGETS -->
    <div id="tab-budgets" class="section">
      <div class="glass">
        <div class="row" style="margin-bottom:6px;flex-wrap:wrap;">
          <h3 style="margin:0;">Presupuestos mensuales (<span id="budgetsMonthLbl"></span>)</h3>
          <span class="badge" id="budgetsCompareBadge">—</span>
        </div>
        <div class="sub" style="margin-bottom:14px;">Incluye categorías personalizadas, gastos reales del mes seleccionado y suscripciones activas pendientes.</div>
        <div id="budgetsEditBox" class="cols-eq"></div>
      </div>
    </div>

    <!-- SUBSCRIPTIONS & RECURRING RULES -->
    <div id="tab-subs" class="section">
      <div class="glass" style="margin-bottom:16px;">
        <div class="row" style="margin-bottom:12px;flex-wrap:wrap;">
          <div>
            <h3 style="margin:0;">Sueldos y pagos fijos automáticos</h3>
            <div class="sub">Confirma con un clic para registrar el movimiento del mes en tu nube y celular.</div>
          </div>
          <span class="badge" id="recurringCountBadge">0 reglas</span>
        </div>
        <table>
          <thead><tr><th>Concepto</th><th>Tipo</th><th>Día</th><th>Cuenta</th><th>Estado</th><th style="text-align:right;">Monto</th><th>Acciones</th></tr></thead>
          <tbody id="recurringBody"></tbody>
        </table>
      </div>

      <div class="glass">
        <div class="row" style="margin-bottom:12px;flex-wrap:wrap;">
          <div>
            <h3 style="margin:0;">Suscripciones y recibos</h3>
            <div class="sub">Pausa, reactiva o registra el cobro del mes directamente en tu nube.</div>
          </div>
          <span class="badge ok" id="subsTotalBadge">0/mes</span>
        </div>
        <table>
          <thead><tr><th>Servicio</th><th>Categoría</th><th>Día</th><th>Cuenta</th><th>Estado</th><th style="text-align:right;">Monto</th><th>Acciones</th></tr></thead>
          <tbody id="subsBody"></tbody>
        </table>
      </div>
    </div>

    <!-- GOALS & LOANS -->
    <div id="tab-goals" class="section">
      <div class="cols-eq">
        <div class="glass">
          <h3 style="margin:0 0 12px 0;">Metas de ahorro</h3>
          <div id="goalsBox"></div>
        </div>
        <div class="glass">
          <h3 style="margin:0 0 10px 0;">Préstamos (me deben / yo debo)</h3>
          <div style="padding:12px;border-radius:14px;background:var(--chip);border:1px solid var(--line);margin-bottom:12px;">
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
              <select id="lType"><option value="lent">Me deben (Presté)</option><option value="borrowed">Yo debo</option></select>
              <input id="lPerson" type="text" placeholder="Persona o entidad" />
            </div>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
              <input id="lAmount" type="number" step="0.01" placeholder="Monto" />
              <input id="lDueDate" type="date" />
            </div>
            <input id="lNote" type="text" placeholder="Nota opcional" />
            <button id="btnAddLoan" class="pill dark" style="width:100%;justify-content:center;padding:9px;">Registrar préstamo</button>
          </div>
          <div id="loansBox"></div>
        </div>
      </div>
    </div>

    <!-- CARDS -->
    <div id="tab-cards" class="section">
      <div class="glass" style="margin-bottom:16px;">
        <div class="row" style="margin-bottom:12px;flex-wrap:wrap;">
          <h3 style="margin:0;">Tarjeta de débito principal</h3>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button id="btnWalletYape" class="pill">Yape</button>
            <button id="btnWalletPlin" class="pill">Plin</button>
            <button id="btnEditDebit" class="pill">Editar datos</button>
          </div>
        </div>
        <div id="debitCardBox"></div>
      </div>
      <div class="glass">
        <h3 style="margin:0 0 12px 0;">Tarjetas vinculadas</h3>
        <div id="cardsBox" class="cols-eq"></div>
      </div>
    </div>

    <footer>Mo Money · v1.5.1 · Autor: Novoa</footer>
  </div>
</div>

<script type="module">
  import { initializeApp } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js";
  import { getAuth, GoogleAuthProvider, signInWithPopup, onAuthStateChanged, signOut } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-auth.js";
  import { getFirestore, doc, collection, onSnapshot, setDoc, updateDoc, deleteDoc, serverTimestamp } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js";

  const app = initializeApp({
    apiKey: ${jsString(apiKey)},
    authDomain: ${jsString("$projectId.firebaseapp.com")},
    projectId: ${jsString(projectId)},
    storageBucket: ${jsString(storageBucket)},
    messagingSenderId: ${jsString(messagingSenderId)}
  });
  const auth = getAuth(app);
  const db = getFirestore(app, ${jsString(databaseId)});
  const provider = new GoogleAuthProvider();

  const APP_VERSION = '1.5.1';
  const SCHEMA_VERSION = 5;
  const CACHE_KEY = 'momoney_pc_state_v1';
  const DEFAULT_BUDGETS = { hogar: 1800, comida: 900, grifo: 120, compras: 500, ocio: 400, transporte: 240, suscripciones: 100 };

  const BASE_EXPENSE_LABELS = {
    hogar: 'Hogar', comida: 'Comida', grifo: 'Grifo', compras: 'Compras',
    ocio: 'Ocio', transporte: 'Transporte', suscripciones: 'Suscripciones'
  };
  const BASE_INCOME_LABELS = {
    salario: 'Salario', estudio: 'Estudio / Extra', prestamo: 'Préstamo'
  };
  const BASE_BUDGET_KEYS = Object.keys(BASE_EXPENSE_LABELS);

  const MONTHS_ES = ['Enero','Febrero','Marzo','Abril','Mayo','Junio','Julio','Agosto','Septiembre','Octubre','Noviembre','Diciembre'];
  const MONTHS_SHORT_ES = ['Ene','Feb','Mar','Abr','May','Jun','Jul','Ago','Sep','Oct','Nov','Dic'];

  function localTodayIso() {
    const d = new Date();
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }
  function localTimeHm() {
    const d = new Date();
    return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
  }
  function curMonth() {
    const d = new Date();
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0');
  }
  function shiftYm(ym, delta) {
    const parts = String(ym || curMonth()).split('-');
    let y = parseInt(parts[0], 10) || new Date().getFullYear();
    let m0 = (parseInt(parts[1], 10) || (new Date().getMonth() + 1)) - 1 + delta;
    while (m0 < 0) { m0 += 12; y--; }
    while (m0 > 11) { m0 -= 12; y++; }
    return String(y).padStart(4, '0') + '-' + String(m0 + 1).padStart(2, '0');
  }
  function monthLabelEs(ym) {
    const parts = String(ym || curMonth()).split('-');
    const y = parts[0] || String(new Date().getFullYear());
    const m0 = Math.max(0, Math.min(11, (parseInt(parts[1], 10) || 1) - 1));
    return MONTHS_ES[m0] + ' ' + y;
  }
  function monthShortEs(ym) {
    const parts = String(ym || curMonth()).split('-');
    const m0 = Math.max(0, Math.min(11, (parseInt(parts[1], 10) || 1) - 1));
    return MONTHS_SHORT_ES[m0];
  }
  function addDaysIso(days) {
    const d = new Date();
    d.setDate(d.getDate() + days);
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }

  let activeYm = curMonth();
  let user = null, cfg = null, txs = [], goals = [], loans = [], cards = [], subs = [], unsubs = [];

  function customCategories() {
    return Array.isArray(cfg?.customCategories) ? cfg.customCategories : [];
  }
  function recurringRules() {
    return Array.isArray(cfg?.recurringRules) ? cfg.recurringRules : [];
  }
  function allCategoryLabels() {
    const out = { ...BASE_EXPENSE_LABELS, ...BASE_INCOME_LABELS, ahorro: 'Ahorro' };
    customCategories().forEach(c => { if (c && c.id) out[c.id] = c.label || c.id; });
    return out;
  }
  function allExpenseKeys() {
    const keys = [...BASE_BUDGET_KEYS];
    customCategories().forEach(c => { if (c && c.id && !c.isIncome && !keys.includes(c.id)) keys.push(c.id); });
    return keys;
  }
  function allIncomeKeys() {
    const keys = Object.keys(BASE_INCOME_LABELS);
    customCategories().forEach(c => { if (c && c.id && c.isIncome && !keys.includes(c.id)) keys.push(c.id); });
    return keys;
  }

  function migrateState(savedState) {
    const base = savedState && typeof savedState === 'object' ? { ...savedState } : {};
    const fromVersion = Number(base.schemaVersion || 0);
    if (fromVersion < 1) {
      base.currency = base.currency === 'USD' ? 'USD' : 'PEN';
      base.exchangeRate = Number(base.exchangeRate) >= 0.5 ? Number(base.exchangeRate) : 3.49;
      base.budgetLimits = { ...DEFAULT_BUDGETS, ...(base.budgetLimits || {}) };
    }
    if (fromVersion < 2) {
      base.budgetLimits = { ...DEFAULT_BUDGETS, ...(base.budgetLimits || {}) };
      base.darkMode = Boolean(base.darkMode);
    }
    if (fromVersion < 3) {
      base.selectedMonth = base.selectedMonth || curMonth();
    }
    if (fromVersion < 5) {
      base.splitByCurrency = Boolean(base.splitByCurrency);
      base.customCategories = Array.isArray(base.customCategories) ? base.customCategories : [];
      base.recurringRules = Array.isArray(base.recurringRules) ? base.recurringRules : [];
    }
    base.debitWallet = base.debitWallet === 'plin' ? 'plin' : 'yape';
    base.debitBank = (base.debitBank || 'Banco principal').slice(0, 60);
    base.debitLast4 = /^\d{4}$/.test(String(base.debitLast4 || '')) ? String(base.debitLast4) : '4821';
    base.debitExpiry = String(base.debitExpiry || '').slice(0, 8);
    base.schemaVersion = SCHEMA_VERSION;
    return base;
  }

  function everydayDeltaPatch(deltaUsd) {
    const rate = Math.min(20, Math.max(0.5, Number(cfg?.exchangeRate || 3.49)));
    const savings = Number(cfg?.savings || 0);
    const invested = Number(cfg?.invested || 0);
    if (!cfg?.splitByCurrency) {
      const ev = Math.max(0, Number(cfg?.everyday || 0) + deltaUsd);
      return { everyday: ev, worthData: recomputeWorth(ev, savings, invested), updatedAt: serverTimestamp() };
    }
    const isPen = (cfg?.currency || 'PEN') === 'PEN';
    const nextPen = isPen ? Math.max(0, Number(cfg?.everydayPen || 0) + deltaUsd * rate) : Number(cfg?.everydayPen || 0);
    const nextUsd = !isPen ? Math.max(0, Number(cfg?.everydayUsd || 0) + deltaUsd) : Number(cfg?.everydayUsd || 0);
    const ev = (nextPen / rate) + nextUsd;
    return {
      everydayPen: nextPen, everydayUsd: nextUsd, everyday: ev,
      worthData: recomputeWorth(ev, savings, invested), updatedAt: serverTimestamp()
    };
  }

  function loadLocalCache() {
    try {
      const raw = localStorage.getItem(CACHE_KEY);
      if (!raw) return null;
      const migrated = migrateState(JSON.parse(raw));
      localStorage.setItem(CACHE_KEY, JSON.stringify(migrated));
      return migrated;
    } catch (_) { return null; }
  }

  function saveLocalCache(partial) {
    try {
      const prev = loadLocalCache() || {};
      const next = migrateState({ ...prev, ...partial, schemaVersion: SCHEMA_VERSION });
      localStorage.setItem(CACHE_KEY, JSON.stringify(next));
    } catch (_) {}
  }

  function compareSemver(a, b) {
    const pa = String(a || '').replace(/^v/, '').split('.').map(n => parseInt(n, 10) || 0);
    const pb = String(b || '').replace(/^v/, '').split('.').map(n => parseInt(n, 10) || 0);
    const len = Math.max(pa.length, pb.length);
    for (let i = 0; i < len; i++) {
      const d = (pa[i] || 0) - (pb[i] || 0);
      if (d !== 0) return d;
    }
    return 0;
  }

  async function checkPcUpdates(manual = false) {
    const cached = loadLocalCache() || {};
    const manifestUrl = cached.updateManifestUrl || './version.json';
    try {
      const res = await fetch(manifestUrl + (manifestUrl.includes('?') ? '&' : '?') + 't=' + Date.now(), { cache: 'no-store' });
      if (!res.ok) throw new Error('HTTP ' + res.status);
      const data = await res.json();
      const remoteVer = data.pcCompanionVersion || data.version || APP_VERSION;
      if (compareSemver(remoteVer, APP_VERSION) > 0) {
        document.getElementById('updateBannerTitle').textContent = 'Nueva versión disponible (v' + remoteVer + ')';
        document.getElementById('updateBannerNotes').textContent = data.notes || '';
        document.getElementById('updateBanner').style.display = 'block';
      } else if (manual) {
        alert('Estás en la última versión (v' + APP_VERSION + ' · Esquema v' + SCHEMA_VERSION + ').');
      }
    } catch (_) {
      if (manual) alert('Versión actual: v' + APP_VERSION + ' (Esquema v' + SCHEMA_VERSION + '). Para chequear en línea publica version.json junto a este HTML.');
    }
  }

  const toUsd = (disp) => {
    const cur = cfg?.currency || 'PEN';
    const rate = cfg?.exchangeRate || 3.49;
    return cur === 'PEN' ? disp / rate : disp;
  };
  const toDisp = (usd) => {
    const cur = cfg?.currency || 'PEN';
    const rate = cfg?.exchangeRate || 3.49;
    return cur === 'PEN' ? usd * rate : usd;
  };
  const recomputeWorth = (ev, sav, inv) => {
    const series = Array.isArray(cfg?.worthData) && cfg.worthData.length >= 2 ? cfg.worthData.slice(0, -1) : [0];
    const tail = Math.max(0, (ev + sav + inv) / 1000);
    const out = [...series, tail];
    return out.length >= 2 ? out : [tail, tail];
  };
  const fmt = (usd) => {
    const cur = cfg?.currency || 'PEN';
    const rate = cfg?.exchangeRate || 3.49;
    const val = cur === 'PEN' ? usd * rate : usd;
    const sym = cur === 'PEN' ? 'S/ ' : '$';
    return (val < 0 ? '-' : '') + sym + Math.abs(val).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  };
  const splitLabel = (pen, usd) => {
    if (!cfg?.splitByCurrency) return null;
    const p = Number(pen || 0);
    const u = Number(usd || 0);
    if (p <= 0 && u <= 0) return null;
    return 'S/' + Math.round(p).toLocaleString('en-US') + ' · $' + Math.round(u).toLocaleString('en-US');
  };
  const el = (tag, props = {}, text = null) => {
    const node = document.createElement(tag);
    Object.entries(props).forEach(([k, v]) => {
      if (k === 'className') node.className = v;
      else if (k === 'style') node.style.cssText = v;
      else node.setAttribute(k, v);
    });
    if (text !== null) node.textContent = text;
    return node;
  };
  const clear = (node) => { while (node.firstChild) node.removeChild(node.firstChild); };

  function isSubBilledInMonth(sub, ym) {
    if (Array.isArray(sub.paidMonths) && sub.paidMonths.includes(ym)) return true;
    return txs.some(t => t.subscriptionId === sub.id && (t.dateISO || '').startsWith(ym));
  }

  function spentByCategory(ym) {
    const out = {};
    allExpenseKeys().forEach(k => out[k] = 0);
    txs.forEach(t => {
      if ((t.dateISO || '').startsWith(ym) && t.amount < 0 && t.txType !== 'transfer' && out[t.cat] !== undefined) {
        out[t.cat] += Math.abs(t.amount);
      }
    });
    subs.forEach(s => {
      if (s.active === false) return;
      const monthIdx = parseInt(ym.slice(5, 7), 10);
      const due = s.billingCycle === 'yearly' ? s.billingMonth === monthIdx : true;
      if (due && !isSubBilledInMonth(s, ym)) out.suscripciones = (out.suscripciones || 0) + Number(s.amount || 0);
    });
    return out;
  }

  function refreshCategoryOptions() {
    const sel = document.getElementById('fCat');
    const prev = sel.value;
    const isExp = document.getElementById('fType').value === 'expense';
    const labels = allCategoryLabels();
    const keys = isExp ? allExpenseKeys() : allIncomeKeys();
    clear(sel);
    keys.forEach(k => sel.appendChild(el('option', { value: k }, labels[k] || k)));
    if (prev && keys.includes(prev)) sel.value = prev;
  }

  function refreshAccountOptions() {
    const sel = document.getElementById('fAcc');
    const prev = sel.value;
    const isPlin = cfg?.debitWallet === 'plin';
    const walletName = isPlin ? 'Plin' : 'Yape';
    clear(sel);
    const opts = isPlin
      ? [
          { value: 'Plin', label: 'Plin', cardId: '' },
          { value: 'Yape', label: 'Yape', cardId: '' },
          { value: 'Efectivo', label: 'Efectivo', cardId: '' },
          { value: 'Débito', label: 'Débito (Afiliada a Plin)', cardId: '' }
        ]
      : [
          { value: 'Yape', label: 'Yape', cardId: '' },
          { value: 'Plin', label: 'Plin', cardId: '' },
          { value: 'Efectivo', label: 'Efectivo', cardId: '' },
          { value: 'Débito', label: 'Débito (Afiliada a ' + walletName + ')', cardId: '' }
        ];
    cards.forEach(c => opts.push({ value: 'Crédito •• ' + c.last4, label: c.alias + ' (Crédito •• ' + c.last4 + ')', cardId: c._docId }));
    opts.forEach(o => sel.appendChild(el('option', { value: o.value, 'data-card-id': o.cardId }, o.label)));
    if (prev && [...sel.options].some(o => o.value === prev)) sel.value = prev;
  }

  function renderTxRow(t, full) {
    const labels = allCategoryLabels();
    const tr = el('tr');
    tr.appendChild(el('td', {}, t.dateISO || ''));
    if (full) tr.appendChild(el('td', {}, t.time || ''));
    tr.appendChild(el('td', { style: 'font-weight:600;' }, t.name || ''));
    tr.appendChild(el('td', {}, labels[t.cat] || t.cat || ''));
    tr.appendChild(el('td', {}, t.account || ''));
    if (full) tr.appendChild(el('td', { style: 'color:var(--muted);font-size:12px;' }, t.notes || ''));
    tr.appendChild(el('td', {
      className: t.amount > 0 ? 'pos' : 'neg',
      style: 'text-align:right;white-space:nowrap;'
    }, (t.amount > 0 ? '+' : '') + fmt(Number(t.amount || 0))));
    const act = el('td', { style: 'text-align:right;' });
    const del = el('button', { className: 'btn-del' }, '✕');
    del.onclick = async () => {
      if (!user || !cfg) return;
      await deleteDoc(doc(db, 'users', user.uid, 'transactions', t._docId));
      const isCreditExp = t.amount < 0 && t.txType !== 'transfer' && (t.cardId || (t.account || '').startsWith('Crédito'));
      if (isCreditExp) {
        const card = cards.find(c => c._docId === t.cardId || (t.account || '').includes(c.last4));
        if (card) {
          await updateDoc(doc(db, 'users', user.uid, 'creditCards', card._docId), {
            balance: Math.max(0, Number(card.balance || 0) - Math.abs(t.amount)),
            updatedAt: serverTimestamp()
          });
        }
      } else if (t.txType !== 'transfer') {
        await updateDoc(doc(db, 'users', user.uid), everydayDeltaPatch(-Number(t.amount || 0)));
      }
    };
    act.appendChild(del);
    tr.appendChild(act);
    return tr;
  }

  function render() {
    document.getElementById('emptyCfgBanner').style.display = cfg ? 'none' : 'block';
    document.getElementById('versionPill').textContent = 'v' + APP_VERSION;
    refreshCategoryOptions();
    refreshAccountOptions();

    const cur = cfg?.currency || 'PEN';
    const rate = cfg?.exchangeRate || 3.49;
    const isPlin = cfg?.debitWallet === 'plin';
    const walletName = isPlin ? 'Plin' : 'Yape';
    document.getElementById('btnPen').className = cur === 'PEN' ? 'pill active' : 'pill';
    document.getElementById('btnUsd').className = cur === 'USD' ? 'pill active' : 'pill';
    document.getElementById('btnRate').textContent = 'TC: ' + Number(rate).toFixed(2);
    document.getElementById('btnWalletYape').className = !isPlin ? 'pill active' : 'pill';
    document.getElementById('btnWalletPlin').className = isPlin ? 'pill active' : 'pill';

    const everyday = Number(cfg?.everyday || 0);
    const savings = Number(cfg?.savings || 0);
    const invested = Number(cfg?.invested || 0);
    const ym = activeYm;
    const prevYm = shiftYm(ym, -1);
    document.getElementById('monthLabelPill').textContent = monthLabelEs(ym);
    document.getElementById('budgetsMonthLbl').textContent = monthLabelEs(ym);

    const monthIncome = (targetYm) => txs
      .filter(t => (t.dateISO || '').startsWith(targetYm) && t.txType !== 'transfer' && Number(t.amount || 0) > 0)
      .reduce((a, t) => a + Number(t.amount || 0), 0);
    const spent = spentByCategory(ym);
    const prevSpentMap = spentByCategory(prevYm);
    const expKeys = allExpenseKeys();
    const curTotalSpent = expKeys.reduce((acc, k) => acc + Number(spent[k] || 0), 0);
    const prevTotalSpent = expKeys.reduce((acc, k) => acc + Number(prevSpentMap[k] || 0), 0);
    const curIncome = monthIncome(ym);
    const prevIncome = monthIncome(prevYm);
    const netMonth = curIncome - curTotalSpent;
    const prevNet = prevIncome - prevTotalSpent;

    document.getElementById('kWorth').textContent = fmt(everyday + savings + invested);
    document.getElementById('kNetMonth').textContent = 'Neto (' + monthShortEs(ym) + '): ' + (netMonth >= 0 ? '+' : '') + fmt(netMonth) + ' · ' + monthShortEs(prevYm) + ': ' + (prevNet >= 0 ? '+' : '') + fmt(prevNet);
    document.getElementById('kEveryday').textContent = fmt(everyday);
    document.getElementById('kEverydaySub').textContent = splitLabel(cfg?.everydayPen, cfg?.everydayUsd) || ('Disponible (' + walletName + ' & Débito)');
    document.getElementById('kSavings').textContent = fmt(savings);
    document.getElementById('kSavingsSub').textContent = splitLabel(cfg?.savingsPen, cfg?.savingsUsd) || (goals.length + (goals.length === 1 ? ' meta' : ' metas'));
    document.getElementById('kInvested').textContent = fmt(invested);
    const activeSubs = subs.filter(s => s.active !== false);
    const subsMonthly = activeSubs.reduce((sum, s) => sum + (s.billingCycle === 'yearly' ? Number(s.amount || 0) / 12 : Number(s.amount || 0)), 0);
    document.getElementById('kInvestedSub').textContent = splitLabel(cfg?.investedPen, cfg?.investedUsd) || (activeSubs.length + ' activas · ' + fmt(subsMonthly) + '/mes');

    // Month-over-Month Comparison card
    document.getElementById('cmpSubtitle').textContent = monthLabelEs(ym) + ' frente a ' + monthLabelEs(prevYm);
    const netDiff = netMonth - prevNet;
    const netBadge = document.getElementById('cmpNetBadge');
    netBadge.className = netDiff >= -0.01 ? 'badge ok' : 'badge warn';
    netBadge.textContent = (netDiff >= 0 ? '+' : '') + fmt(netDiff) + ' neto';

    const setPct = (id, curV, prevV, higherGood) => {
      const node = document.getElementById(id);
      if (prevV <= 0.01) {
        node.className = 'badge';
        node.textContent = 'Nuevo';
        return;
      }
      const p = Math.round(((curV - prevV) / prevV) * 100);
      const good = higherGood ? p >= 0 : p <= 0;
      node.className = good ? 'badge ok' : 'badge warn';
      node.textContent = (p > 0 ? '+' : '') + p + '%';
    };
    document.getElementById('cmpIncCur').textContent = fmt(curIncome);
    document.getElementById('cmpIncPrev').textContent = monthShortEs(prevYm) + ': ' + fmt(prevIncome);
    setPct('cmpIncPct', curIncome, prevIncome, true);
    document.getElementById('cmpExpCur').textContent = fmt(curTotalSpent);
    document.getElementById('cmpExpPrev').textContent = monthShortEs(prevYm) + ': ' + fmt(prevTotalSpent);
    setPct('cmpExpPct', curTotalSpent, prevTotalSpent, false);
    document.getElementById('cmpNetCur').textContent = (netMonth >= 0 ? '+' : '') + fmt(netMonth);
    document.getElementById('cmpNetPrev').textContent = monthShortEs(prevYm) + ': ' + (prevNet >= 0 ? '+' : '') + fmt(prevNet);
    const np = document.getElementById('cmpNetPct');
    np.className = netDiff >= -0.01 ? 'badge ok' : 'badge warn';
    np.textContent = netDiff >= 0 ? 'Mejoró' : 'Bajó';

    const labels = allCategoryLabels();
    const cmpCats = expKeys
      .map(k => ({ key: k, label: labels[k] || k, curV: Number(spent[k] || 0), prevV: Number(prevSpentMap[k] || 0) }))
      .filter(r => r.curV > 0.01 || r.prevV > 0.01)
      .sort((a, b) => Math.max(b.curV, b.prevV) - Math.max(a.curV, a.prevV))
      .slice(0, 4);
    const cmpCatsBox = document.getElementById('cmpCatsBox');
    clear(cmpCatsBox);
    const maxCat = Math.max(1, ...cmpCats.map(r => Math.max(r.curV, r.prevV)));
    cmpCats.forEach(r => {
      const box = el('div', { style: 'padding:10px 12px;border-radius:14px;background:var(--chip);border:1px solid var(--line);' });
      const pctStr = r.prevV > 0.01 ? (((r.curV - r.prevV) / r.prevV) * 100 >= 0 ? '+' : '') + Math.round(((r.curV - r.prevV) / r.prevV) * 100) + '%' : 'Nuevo';
      const head = el('div', { className: 'row', style: 'font-size:12.5px;font-weight:700;' });
      head.append(el('span', {}, r.label), el('span', { className: r.curV <= r.prevV + 0.01 ? 'badge ok' : 'badge warn' }, pctStr));
      const bg = el('div', { className: 'bar-bg' });
      bg.appendChild(el('div', { className: 'bar-prev', style: 'width:' + Math.min(100, Math.round((r.prevV / maxCat) * 100)) + '%;' }));
      bg.appendChild(el('div', { className: 'bar-fill', style: 'position:relative;width:' + Math.min(100, Math.round((r.curV / maxCat) * 100)) + '%;' }));
      const sub = el('div', { className: 'sub', style: 'margin-top:4px;' }, monthShortEs(ym) + ': ' + fmt(r.curV) + ' · ' + monthShortEs(prevYm) + ': ' + fmt(r.prevV));
      box.append(head, bg, sub);
      cmpCatsBox.appendChild(box);
    });

    const sorted = txs.slice().sort((a, b) => ((b.dateISO || '') + (b.time || '')).localeCompare((a.dateISO || '') + (a.time || '')));
    document.getElementById('txCountBadge').textContent = sorted.length;

    const ob = document.getElementById('overviewTxBody');
    clear(ob);
    if (sorted.length === 0) {
      const tr = el('tr');
      tr.appendChild(el('td', { colspan: '6', className: 'empty' }, 'Sin movimientos aún. Registra tu primer gasto o ingreso.'));
      ob.appendChild(tr);
    } else {
      sorted.slice(0, 10).forEach(t => ob.appendChild(renderTxRow(t, false)));
    }

    const q = (document.getElementById('fSearch').value || '').toLowerCase().trim();
    const fType = document.getElementById('fFilterType').value;
    const filtered = sorted.filter(t => {
      const type = t.txType || (t.amount > 0 ? 'income' : 'expense');
      if (fType !== 'all' && type !== fType) return false;
      if (q && !((t.name || '').toLowerCase().includes(q) || (t.account || '').toLowerCase().includes(q) || (t.notes || '').toLowerCase().includes(q))) return false;
      return true;
    });
    const fb = document.getElementById('fullTxBody');
    clear(fb);
    if (filtered.length === 0) {
      const tr = el('tr');
      tr.appendChild(el('td', { colspan: '8', className: 'empty' }, 'No hay movimientos que coincidan con el filtro.'));
      fb.appendChild(tr);
    } else {
      filtered.forEach(t => fb.appendChild(renderTxRow(t, true)));
    }

    // Budgets
    const cmpBadge = document.getElementById('budgetsCompareBadge');
    if (prevTotalSpent <= 0.01) {
      cmpBadge.className = 'badge';
      cmpBadge.textContent = 'Sin datos en ' + monthShortEs(prevYm);
    } else {
      const diffPct = Math.round(((curTotalSpent - prevTotalSpent) / prevTotalSpent) * 100);
      cmpBadge.className = diffPct > 0 ? 'badge warn' : 'badge ok';
      cmpBadge.textContent = (diffPct > 0 ? '+' : '') + diffPct + '% vs ' + monthShortEs(prevYm);
    }
    const limits = cfg?.budgetLimits || {};
    const ovB = document.getElementById('overviewBudgetsBox');
    const edB = document.getElementById('budgetsEditBox');
    clear(ovB); clear(edB);
    expKeys.forEach(k => {
      const lbl = labels[k] || k;
      const lim = Number(limits[k] || 0);
      const sp = Number(spent[k] || 0);
      const pct = lim > 0 ? Math.min(100, Math.round((sp / lim) * 100)) : 0;
      const over = lim > 0 && sp > lim;
      const mini = el('div', { style: 'margin-bottom:10px;' });
      const head = el('div', { className: 'row', style: 'font-size:12.5px;font-weight:600;' });
      head.append(el('span', {}, lbl), el('span', { className: over ? 'badge warn' : '' }, fmt(sp) + ' / ' + fmt(lim)));
      const bg = el('div', { className: 'bar-bg' });
      bg.appendChild(el('div', { className: over ? 'bar-fill over' : 'bar-fill', style: 'width:' + pct + '%;' }));
      mini.append(head, bg);
      ovB.appendChild(mini);

      const card = el('div', { style: 'padding:14px;border-radius:16px;background:var(--chip);border:1px solid var(--line);' });
      const ch = el('div', { className: 'row', style: 'margin-bottom:6px;' });
      ch.append(el('strong', {}, lbl), el('span', { className: over ? 'badge warn' : 'badge ok' }, pct + '%'));
      const cbg = el('div', { className: 'bar-bg', style: 'margin-bottom:8px;' });
      cbg.appendChild(el('div', { className: over ? 'bar-fill over' : 'bar-fill', style: 'width:' + pct + '%;' }));
      const det = el('div', { className: 'sub', style: 'margin-bottom:8px;' }, 'Gastado: ' + fmt(sp) + ' · Límite: ' + fmt(lim));
      const editBtn = el('button', { className: 'btn-sm' }, 'Editar límite');
      editBtn.onclick = async () => {
        if (!user || !cfg) return;
        const valStr = prompt('Nuevo límite mensual en ' + cur + ' para ' + lbl + ':', String((lim * (cur === 'PEN' ? rate : 1)).toFixed(0)));
        if (valStr === null) return;
        const parsed = parseFloat(valStr.replace(',', '.'));
        if (isNaN(parsed) || parsed < 0) return;
        const nextUsd = cur === 'PEN' ? parsed / rate : parsed;
        const nextLimits = { ...(cfg.budgetLimits || {}), [k]: nextUsd };
        await updateDoc(doc(db, 'users', user.uid), { budgetLimits: nextLimits, updatedAt: serverTimestamp() });
      };
      card.append(ch, cbg, det, editBtn);
      edB.appendChild(card);
    });

    // Recurring rules (Sueldos y pagos fijos)
    const rules = recurringRules();
    document.getElementById('recurringCountBadge').textContent = rules.length + (rules.length === 1 ? ' regla' : ' reglas');
    const rb = document.getElementById('recurringBody');
    clear(rb);
    if (rules.length === 0) {
      const tr = el('tr');
      tr.appendChild(el('td', { colspan: '7', className: 'empty' }, 'No tienes reglas de sueldos o pagos fijos todavía. Créalas desde tu celular Android.'));
      rb.appendChild(tr);
    } else {
      rules.forEach((rule, idx) => {
        const applied = rule.lastAppliedMonth === ym;
        const active = rule.active !== false;
        const tr = el('tr');
        tr.appendChild(el('td', { style: 'font-weight:700;' }, rule.title || 'Regla'));
        tr.appendChild(el('td', {}, rule.isIncome ? 'Ingreso (+)' : 'Gasto (−)'));
        tr.appendChild(el('td', {}, 'Día ' + (rule.dayOfMonth || 1)));
        tr.appendChild(el('td', {}, rule.account || walletName));
        const stTd = el('td');
        stTd.appendChild(el('span', { className: !active ? 'badge' : (applied ? 'badge ok' : 'badge warn') }, !active ? 'Pausada' : (applied ? 'Registrada' : 'Pendiente')));
        tr.appendChild(stTd);
        tr.appendChild(el('td', { className: rule.isIncome ? 'pos' : 'neg', style: 'text-align:right;' }, (rule.isIncome ? '+' : '−') + fmt(Number(rule.amount || 0))));
        const actTd = el('td', { style: 'display:flex;gap:6px;flex-wrap:wrap;' });
        const toggleBtn = el('button', { className: 'btn-sm' }, active ? 'Pausar' : 'Activar');
        toggleBtn.onclick = async () => {
          const next = rules.map((r, i) => i === idx ? { ...r, active: !active } : r);
          await updateDoc(doc(db, 'users', user.uid), { recurringRules: next, updatedAt: serverTimestamp() });
        };
        actTd.appendChild(toggleBtn);
        if (active && !applied) {
          const regBtn = el('button', { className: 'btn-sm', style: 'background:var(--ink);color:var(--on-ink);' }, 'Registrar');
          regBtn.onclick = async () => {
            const id = Date.now();
            const signedAmt = (rule.isIncome ? 1 : -1) * Math.abs(Number(rule.amount || 0));
            const next = rules.map((r, i) => i === idx ? { ...r, lastAppliedMonth: ym } : r);
            await setDoc(doc(db, 'users', user.uid, 'transactions', 'tx-' + id), {
              userId: user.uid, txIdNum: id, name: rule.title || 'Movimiento fijo',
              cat: rule.categoryId || (rule.isIncome ? 'salario' : 'hogar'),
              dateISO: localTodayIso(), time: localTimeHm(), amount: signedAmt,
              account: rule.account || walletName, txType: rule.isIncome ? 'income' : 'expense',
              notes: rule.note || 'Confirmado desde PC', subscriptionFlag: false,
              subscriptionId: '', cardId: '', goalId: '', loanId: '',
              createdAt: serverTimestamp(), updatedAt: serverTimestamp()
            });
            await updateDoc(doc(db, 'users', user.uid), {
              recurringRules: next,
              ...everydayDeltaPatch(signedAmt)
            });
          };
          const skipBtn = el('button', { className: 'btn-sm' }, 'Omitir');
          skipBtn.onclick = async () => {
            const next = rules.map((r, i) => i === idx ? { ...r, lastAppliedMonth: ym } : r);
            await updateDoc(doc(db, 'users', user.uid), { recurringRules: next, updatedAt: serverTimestamp() });
          };
          actTd.append(regBtn, skipBtn);
        }
        tr.appendChild(actTd);
        rb.appendChild(tr);
      });
    }

    // Subscriptions
    document.getElementById('subsTotalBadge').textContent = fmt(subsMonthly) + '/mes';
    const sb = document.getElementById('subsBody');
    clear(sb);
    if (subs.length === 0) {
      const tr = el('tr');
      tr.appendChild(el('td', { colspan: '7', className: 'empty' }, 'No tienes suscripciones registradas todavía.'));
      sb.appendChild(tr);
    } else {
      subs.slice().sort((a, b) => (a.billingDay || 1) - (b.billingDay || 1)).forEach(s => {
        const billed = isSubBilledInMonth(s, ym);
        const active = s.active !== false;
        const tr = el('tr');
        tr.appendChild(el('td', { style: 'font-weight:700;' }, s.name || ''));
        tr.appendChild(el('td', {}, s.category || ''));
        tr.appendChild(el('td', {}, 'Día ' + (s.billingDay || 1)));
        tr.appendChild(el('td', {}, s.account || ''));
        const stTd = el('td');
        stTd.appendChild(el('span', { className: !active ? 'badge' : (billed ? 'badge ok' : 'badge warn') }, !active ? 'Pausada' : (billed ? 'Pagada' : 'Pendiente')));
        tr.appendChild(stTd);
        tr.appendChild(el('td', { style: 'text-align:right;font-weight:700;' }, fmt(Number(s.amount || 0))));
        const actTd = el('td', { style: 'display:flex;gap:6px;flex-wrap:wrap;' });
        const toggleBtn = el('button', { className: 'btn-sm' }, active ? 'Pausar' : 'Activar');
        toggleBtn.onclick = () => updateDoc(doc(db, 'users', user.uid, 'subscriptions', s._docId), { active: !active, updatedAt: serverTimestamp() });
        actTd.appendChild(toggleBtn);
        if (active && !billed) {
          const payBtn = el('button', { className: 'btn-sm', style: 'background:var(--ink);color:var(--on-ink);' }, 'Cobrar');
          payBtn.onclick = async () => {
            const id = Date.now();
            const now = new Date();
            const paidMonths = Array.isArray(s.paidMonths) ? [...new Set([...s.paidMonths, ym])] : [ym];
            await updateDoc(doc(db, 'users', user.uid, 'subscriptions', s._docId), { paidMonths, updatedAt: serverTimestamp() });
            await setDoc(doc(db, 'users', user.uid, 'transactions', 'tx-' + id), {
              userId: user.uid, txIdNum: id, name: s.name, cat: 'suscripciones',
              dateISO: now.toISOString().slice(0, 10), time: now.toTimeString().slice(0, 5),
              amount: -Math.abs(Number(s.amount || 0)), account: s.account || 'Débito',
              txType: 'expense', notes: 'Cobro desde PC', subscriptionFlag: true,
              subscriptionId: s._docId, cardId: s.cardId || '', goalId: '', loanId: '',
              createdAt: serverTimestamp(), updatedAt: serverTimestamp()
            });
            if (s.cardId) {
              const c = cards.find(x => x._docId === s.cardId);
              if (c) await updateDoc(doc(db, 'users', user.uid, 'creditCards', c._docId), { balance: Number(c.balance || 0) + Number(s.amount || 0), updatedAt: serverTimestamp() });
            } else {
              await updateDoc(doc(db, 'users', user.uid), everydayDeltaPatch(-Number(s.amount || 0)));
            }
          };
          actTd.appendChild(payBtn);
        }
        tr.appendChild(actTd);
        sb.appendChild(tr);
      });
    }

    // Goals
    const gbox = document.getElementById('goalsBox');
    clear(gbox);
    if (goals.length === 0) gbox.appendChild(el('div', { className: 'empty' }, 'Sin metas creadas aún. Agrégalas desde tu celular.'));
    goals.forEach(g => {
      const pct = Math.min(100, Math.round((Number(g.current || 0) / Math.max(1, Number(g.target || 1))) * 100));
      const div = el('div', { style: 'margin-bottom:14px;padding-bottom:12px;border-bottom:1px solid var(--line);' });
      const head = el('div', { className: 'row', style: 'font-size:13.5px;font-weight:700;' });
      const actions = el('div', { style: 'display:flex;align-items:center;gap:8px;' });
      const contribBtn = el('button', { className: 'btn-sm', style: 'background:var(--ink);color:var(--on-ink);' }, 'Aportar');
      contribBtn.onclick = async () => {
        if (!user || !cfg) return;
        const valStr = prompt('¿Cuánto aportar en ' + cur + ' a "' + (g.name || 'Meta') + '"?', '');
        if (!valStr) return;
        const disp = parseFloat(valStr.replace(',', '.'));
        if (!disp || disp <= 0) return;
        const usd = toUsd(disp);
        const id = Date.now();
        const dateISO = localTodayIso();
        const hhmm = localTimeHm();
        const existingContribs = Array.isArray(g.contributions) ? g.contributions : [];
        const nextContribs = [...existingContribs, { id: 'tx-' + id, dateISO, amount: usd, note: 'Aporte desde PC' }].slice(-100);
        await updateDoc(doc(db, 'users', user.uid, 'goals', g._docId), {
          current: Number(g.current || 0) + usd,
          contributions: nextContribs,
          updatedAt: serverTimestamp()
        });
        await setDoc(doc(db, 'users', user.uid, 'transactions', 'tx-' + id), {
          userId: user.uid, txIdNum: id, name: 'Aporte meta: ' + (g.name || 'Meta'), cat: 'ahorro',
          dateISO, time: hhmm, amount: -usd, account: 'Débito •• 4821', txType: 'transfer',
          notes: 'Transferencia a ahorros desde PC', subscriptionFlag: false,
          subscriptionId: '', cardId: '', goalId: g._docId, loanId: '',
          createdAt: serverTimestamp(), updatedAt: serverTimestamp()
        });
        const newEv = Math.max(0, everyday - usd);
        const newSav = savings + usd;
        await updateDoc(doc(db, 'users', user.uid), {
          everyday: newEv, savings: newSav,
          sankeyAhorro: Number(cfg.sankeyAhorro || 0) + usd,
          worthData: recomputeWorth(newEv, newSav, invested),
          updatedAt: serverTimestamp()
        });
      };
      actions.append(el('span', {}, pct + '%'), contribBtn);
      head.append(el('span', {}, g.name || ''), actions);
      const bg = el('div', { className: 'bar-bg' });
      bg.appendChild(el('div', { className: 'bar-fill', style: 'width:' + pct + '%;' }));
      div.append(head, bg, el('div', { className: 'sub', style: 'margin-top:4px;' }, fmt(Number(g.current || 0)) + ' de ' + fmt(Number(g.target || 0)) + (g.note ? ' · ' + g.note : '')));
      gbox.appendChild(div);
    });

    // Loans
    const lbox = document.getElementById('loansBox');
    clear(lbox);
    if (loans.length === 0) lbox.appendChild(el('div', { className: 'empty' }, 'Sin préstamos activos.'));
    loans.forEach(l => {
      const rem = Math.max(0, Number(l.amount || 0) - Number(l.paid || 0));
      const row = el('div', { className: 'row', style: 'padding:10px 0;border-bottom:1px solid var(--line);flex-wrap:wrap;' });
      const left = el('div');
      left.append(
        el('div', { style: 'font-weight:700;font-size:13.5px;' }, l.person || ''),
        el('div', { className: 'sub' }, (l.type === 'lent' ? 'Me deben' : 'Yo debo') + ' · Vence ' + (l.dueDate || '—'))
      );
      const right = el('div', { style: 'display:flex;align-items:center;gap:8px;' });
      const amtWrap = el('div', { style: 'text-align:right;' });
      amtWrap.append(
        el('div', { className: l.settled ? 'pos' : '', style: 'font-weight:700;' }, l.settled ? 'Pagado' : fmt(rem)),
        el('div', { className: 'sub' }, 'de ' + fmt(Number(l.amount || 0)))
      );
      right.appendChild(amtWrap);
      if (!l.settled && rem > 0.01) {
        const payBtn = el('button', { className: 'btn-sm', style: 'background:var(--ink);color:var(--on-ink);' }, 'Abonar');
        payBtn.onclick = async () => {
          if (!user || !cfg) return;
          const valStr = prompt('Abono en ' + cur + ' para ' + (l.person || 'préstamo') + ':', String(toDisp(rem).toFixed(2)));
          if (!valStr) return;
          const disp = parseFloat(valStr.replace(',', '.'));
          if (!disp || disp <= 0) return;
          const payUsd = Math.min(rem, toUsd(disp));
          const nextPaid = Math.min(Number(l.amount || 0), Number(l.paid || 0) + payUsd);
          const nextSettled = nextPaid >= Number(l.amount || 0) - 0.01;
          await updateDoc(doc(db, 'users', user.uid, 'loans', l._docId), { paid: nextPaid, settled: nextSettled, updatedAt: serverTimestamp() });
          const id = Date.now();
          const signedDelta = l.type === 'lent' ? payUsd : -payUsd;
          await setDoc(doc(db, 'users', user.uid, 'transactions', 'tx-' + id), {
            userId: user.uid, txIdNum: id, name: 'Abono préstamo: ' + (l.person || 'Contacto'), cat: 'prestamo',
            dateISO: localTodayIso(), time: localTimeHm(), amount: signedDelta,
            account: 'Débito •• 4821', txType: l.type === 'lent' ? 'income' : 'expense',
            notes: l.note || '', subscriptionFlag: false, subscriptionId: '', cardId: '', goalId: '', loanId: l._docId,
            createdAt: serverTimestamp(), updatedAt: serverTimestamp()
          });
          await updateDoc(doc(db, 'users', user.uid), everydayDeltaPatch(signedDelta));
        };
        const settleBtn = el('button', { className: 'btn-sm' }, 'Pagado');
        settleBtn.onclick = () => user && updateDoc(doc(db, 'users', user.uid, 'loans', l._docId), { paid: Number(l.amount || 0), settled: true, updatedAt: serverTimestamp() });
        right.append(payBtn, settleBtn);
      }
      row.append(left, right);
      lbox.appendChild(row);
    });

    // Debit Card with Yape / Plin affiliation and editable metadata (no full number or CVV)
    const dbox = document.getElementById('debitCardBox');
    clear(dbox);
    const debitBank = cfg?.debitBank || 'Banco principal';
    const debitLast4 = /^\d{4}$/.test(String(cfg?.debitLast4 || '')) ? String(cfg.debitLast4) : '4821';
    const debitExpiry = cfg?.debitExpiry || '—';
    const dVis = el('div', { className: 'card-vis ' + (isPlin ? 'card-debit-plin' : 'card-debit-yape'), style: cfg?.debitFrozen ? 'opacity:0.6;' : '' });
    const dTop = el('div', { className: 'row' });
    dTop.append(
      el('span', { style: 'font-size:13px;opacity:0.9;font-weight:600;' }, debitBank + ' · Afiliada a ' + walletName),
      el('span', { className: 'badge', style: 'background:' + (isPlin ? '#007FC6' : '#742284') + ';color:#fff;' }, walletName.toUpperCase())
    );
    const dFoot = el('div', { className: 'row', style: 'margin-top:8px;align-items:flex-end;' });
    const dBal = el('div');
    dBal.append(
      el('div', { style: 'font-size:10px;opacity:0.65;' }, 'SALDO DISPONIBLE (' + walletName.toUpperCase() + ' & DÉBITO)'),
      el('div', { style: 'font-size:19px;font-weight:700;' }, fmt(everyday))
    );
    const dExp = el('div', { style: 'text-align:right;' });
    dExp.append(
      el('div', { style: 'font-size:10px;opacity:0.6;' }, 'VENCE'),
      el('div', { style: 'font-size:13px;font-weight:600;' }, debitExpiry)
    );
    dFoot.append(dBal, dExp);
    dVis.append(
      dTop,
      el('div', { style: 'font-size:19px;letter-spacing:2px;margin:16px 0;' }, '•••• •••• •••• ' + debitLast4),
      dFoot
    );
    dbox.appendChild(dVis);

    // Credit / extra cards
    const cbox = document.getElementById('cardsBox');
    clear(cbox);
    if (cards.length === 0) {
      cbox.appendChild(el('div', { className: 'empty' }, 'Sin tarjetas adicionales registradas todavía.'));
    } else {
      cards.forEach(c => {
        const util = c.limit > 0 ? Math.min(100, Math.round((Number(c.balance || 0) / Number(c.limit)) * 100)) : 0;
        const wrap = el('div');
        const vis = el('div', { className: 'card-vis' });
        vis.append(
          el('div', { style: 'font-size:11px;opacity:0.75;text-transform:uppercase;' }, c.bank || 'Banco'),
          el('div', { style: 'font-size:17px;font-weight:700;margin:2px 0 18px 0;' }, c.alias || 'Tarjeta'),
          el('div', { style: 'font-size:18px;letter-spacing:2px;margin-bottom:16px;' }, '•••• •••• •••• ' + (c.last4 || '0000')),
          el('div', { className: 'row', style: 'font-size:12px;' })
        );
        vis.lastChild.append(
          el('span', {}, (c.cardType === 'debit' ? 'Disponible: ' : 'Usado: ') + fmt(Number(c.cardType === 'debit' ? Math.max(0, c.limit - c.balance) : c.balance || 0))),
          el('span', {}, 'Corte ' + (c.cutoffDay || 1) + ' · Pago ' + (c.dueDay || 1))
        );
        const bar = el('div', { className: 'bar-bg' });
        bar.appendChild(el('div', { className: util > 70 ? 'bar-fill over' : 'bar-fill', style: 'width:' + util + '%;' }));
        wrap.append(vis, el('div', { className: 'row sub' }), bar);
        wrap.children[1].append(
          el('span', {}, 'Utilización: ' + util + '%'),
          el('span', {}, 'Límite: ' + fmt(Number(c.limit || 0)))
        );
        cbox.appendChild(wrap);
      });
    }
  }

  // Tab navigation
  document.querySelectorAll('[data-tab]').forEach(btn => {
    btn.onclick = () => {
      document.querySelectorAll('[data-tab]').forEach(b => b.classList.remove('active'));
      document.querySelectorAll('.section').forEach(s => s.classList.remove('active'));
      btn.classList.add('active');
      document.getElementById('tab-' + btn.dataset.tab).classList.add('active');
    };
  });

  const syncSplitVisibility = () => {
    const on = document.getElementById('eSplit').checked;
    document.getElementById('singleAccountsGrid').style.display = on ? 'none' : 'grid';
    document.getElementById('splitAccountsGrid').style.display = on ? 'grid' : 'none';
  };
  document.getElementById('eSplit').onchange = syncSplitVisibility;
  document.getElementById('fType').onchange = refreshCategoryOptions;
  document.getElementById('lDueDate').value = addDaysIso(30);
  document.getElementById('btnPrevMonth').onclick = () => { activeYm = shiftYm(activeYm, -1); render(); };
  document.getElementById('btnNextMonth').onclick = () => { activeYm = shiftYm(activeYm, 1); render(); };
  document.getElementById('btnWalletYape').onclick = () => user && cfg && updateDoc(doc(db, 'users', user.uid), { debitWallet: 'yape', updatedAt: serverTimestamp() });
  document.getElementById('btnWalletPlin').onclick = () => user && cfg && updateDoc(doc(db, 'users', user.uid), { debitWallet: 'plin', updatedAt: serverTimestamp() });
  document.getElementById('btnEditDebit').onclick = async () => {
    if (!user || !cfg) return;
    const bank = prompt('Banco o entidad:', cfg.debitBank || 'Banco principal');
    if (bank === null) return;
    const last4Raw = prompt('Últimos 4 dígitos (no ingreses el número completo):', cfg.debitLast4 || '4821');
    if (last4Raw === null) return;
    const digits = last4Raw.replace(/\D/g, '');
    const last4 = digits.length >= 4 ? digits.slice(-4) : (cfg.debitLast4 || '4821');
    const expiry = prompt('Fecha de vencimiento opcional (MM/AA):', cfg.debitExpiry || '');
    if (expiry === null) return;
    await updateDoc(doc(db, 'users', user.uid), {
      debitBank: (bank.trim() || 'Banco principal').slice(0, 60),
      debitLast4: last4,
      debitExpiry: expiry.trim().slice(0, 8),
      updatedAt: serverTimestamp()
    });
  };

  document.getElementById('btnToggleAccounts').onclick = () => {
    const box = document.getElementById('editAccountsBox');
    const opening = box.style.display === 'none';
    if (opening && cfg) {
      document.getElementById('eSplit').checked = Boolean(cfg.splitByCurrency);
      document.getElementById('eEveryday').value = toDisp(Number(cfg.everyday || 0)).toFixed(2);
      document.getElementById('eSavings').value = toDisp(Number(cfg.savings || 0)).toFixed(2);
      document.getElementById('eInvested').value = toDisp(Number(cfg.invested || 0)).toFixed(2);
      document.getElementById('eEverydayPen').value = Number(cfg.everydayPen || 0).toFixed(2);
      document.getElementById('eEverydayUsd').value = Number(cfg.everydayUsd || 0).toFixed(2);
      document.getElementById('eSavingsPen').value = Number(cfg.savingsPen || 0).toFixed(2);
      document.getElementById('eSavingsUsd').value = Number(cfg.savingsUsd || 0).toFixed(2);
      document.getElementById('eInvestedPen').value = Number(cfg.investedPen || 0).toFixed(2);
      document.getElementById('eInvestedUsd').value = Number(cfg.investedUsd || 0).toFixed(2);
      syncSplitVisibility();
    }
    box.style.display = opening ? 'block' : 'none';
  };
  document.getElementById('btnCloseAccounts').onclick = () => { document.getElementById('editAccountsBox').style.display = 'none'; };
  document.getElementById('btnSaveAccounts').onclick = async () => {
    if (!user || !cfg) return;
    const rate = Number(cfg.exchangeRate || 3.49);
    const split = document.getElementById('eSplit').checked;
    if (split) {
      const ep = Math.max(0, parseFloat(document.getElementById('eEverydayPen').value) || 0);
      const eu = Math.max(0, parseFloat(document.getElementById('eEverydayUsd').value) || 0);
      const sp = Math.max(0, parseFloat(document.getElementById('eSavingsPen').value) || 0);
      const su = Math.max(0, parseFloat(document.getElementById('eSavingsUsd').value) || 0);
      const ip = Math.max(0, parseFloat(document.getElementById('eInvestedPen').value) || 0);
      const iu = Math.max(0, parseFloat(document.getElementById('eInvestedUsd').value) || 0);
      const ev = ep / rate + eu;
      const sav = sp / rate + su;
      const inv = ip / rate + iu;
      await updateDoc(doc(db, 'users', user.uid), {
        splitByCurrency: true,
        everydayPen: ep, everydayUsd: eu, savingsPen: sp, savingsUsd: su, investedPen: ip, investedUsd: iu,
        everyday: ev, savings: sav, invested: inv,
        worthData: recomputeWorth(ev, sav, inv),
        updatedAt: serverTimestamp()
      });
    } else {
      const ev = Math.max(0, toUsd(parseFloat(document.getElementById('eEveryday').value) || 0));
      const sav = Math.max(0, toUsd(parseFloat(document.getElementById('eSavings').value) || 0));
      const inv = Math.max(0, toUsd(parseFloat(document.getElementById('eInvested').value) || 0));
      await updateDoc(doc(db, 'users', user.uid), {
        splitByCurrency: false, everyday: ev, savings: sav, invested: inv,
        worthData: recomputeWorth(ev, sav, inv), updatedAt: serverTimestamp()
      });
    }
    document.getElementById('editAccountsBox').style.display = 'none';
  };

  document.getElementById('btnAddLoan').onclick = async () => {
    if (!user || !cfg) return;
    const person = document.getElementById('lPerson').value.trim();
    const disp = parseFloat(document.getElementById('lAmount').value);
    if (!person || !disp || disp <= 0) return;
    const usd = Math.max(0.01, toUsd(disp));
    const dueDate = document.getElementById('lDueDate').value || addDaysIso(30);
    const note = document.getElementById('lNote').value.trim();
    const type = document.getElementById('lType').value === 'borrowed' ? 'borrowed' : 'lent';
    await setDoc(doc(db, 'users', user.uid, 'loans', 'ln-' + Date.now()), {
      userId: user.uid, type, person: person.slice(0, 100), amount: usd, paid: 0,
      dueDate: dueDate.slice(0, 20), note: note.slice(0, 160), settled: false,
      personAvatar: 'neutral', createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });
    document.getElementById('lPerson').value = '';
    document.getElementById('lAmount').value = '';
    document.getElementById('lNote').value = '';
  };

  document.getElementById('fSearch').oninput = render;
  document.getElementById('fFilterType').onchange = render;
  document.getElementById('btnTheme').onclick = () => {
    const dark = document.body.classList.toggle('dark');
    document.getElementById('btnTheme').textContent = dark ? 'Claro' : 'Nocturno';
    saveLocalCache({ darkMode: dark });
  };
  document.getElementById('btnCheckUpdate').onclick = () => checkPcUpdates(true);
  document.getElementById('btnApplyPcUpdate').onclick = async () => {
    if ('caches' in window) {
      const keys = await caches.keys();
      await Promise.all(keys.map(k => caches.delete(k)));
    }
    window.location.reload();
  };
  document.getElementById('btnLogin').onclick = async () => {
    try { await signInWithPopup(auth, provider); } catch (e) { document.getElementById('loginErr').textContent = e.message; }
  };
  document.getElementById('btnLogout').onclick = () => { unsubs.forEach(u => u()); unsubs = []; signOut(auth); };
  document.getElementById('btnPen').onclick = () => user && cfg && updateDoc(doc(db, 'users', user.uid), { currency: 'PEN', updatedAt: serverTimestamp() });
  document.getElementById('btnUsd').onclick = () => user && cfg && updateDoc(doc(db, 'users', user.uid), { currency: 'USD', updatedAt: serverTimestamp() });
  document.getElementById('btnRate').onclick = async () => {
    if (!user || !cfg) return;
    const next = prompt('Nuevo tipo de cambio (1 USD = ? PEN):', String(cfg.exchangeRate || 3.49));
    if (!next) return;
    const val = parseFloat(next.replace(',', '.'));
    if (!isNaN(val) && val >= 0.5 && val <= 20) {
      await updateDoc(doc(db, 'users', user.uid), { exchangeRate: val, updatedAt: serverTimestamp() });
    }
  };
  document.getElementById('btnCsv').onclick = () => {
    const cur = cfg?.currency || 'PEN';
    const rate = cfg?.exchangeRate || 3.49;
    const factor = cur === 'PEN' ? rate : 1;
    const rows = [['Fecha', 'Hora', 'Concepto', 'Categoria', 'Cuenta', 'Nota', 'Monto (' + cur + ')']];
    txs.forEach(t => rows.push([t.dateISO || '', t.time || '', t.name || '', t.cat || '', t.account || '', t.notes || '', (Number(t.amount || 0) * factor).toFixed(2)]));
    const csv = '\uFEFF' + rows.map(r => r.map(v => '"' + String(v).replace(/"/g, '""') + '"').join(',')).join('\n');
    const a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8;' }));
    a.download = 'MoMoney_' + cur + '_' + activeYm + '.csv';
    a.click();
  };
  document.getElementById('btnInitClean').onclick = async () => {
    if (!user) return;
    await setDoc(doc(db, 'users', user.uid), {
      userId: user.uid, currency: 'PEN', exchangeRate: 3.49,
      displayName: user.displayName || '', email: user.email || '',
      everyday: 0, savings: 0, invested: 0, sankeyAhorro: 0, sankeyInvested: 0,
      splitByCurrency: false, everydayPen: 0, everydayUsd: 0, savingsPen: 0, savingsUsd: 0, investedPen: 0, investedUsd: 0,
      customCategories: [], recurringRules: [],
      budgetLimits: { hogar: 1800, comida: 900, grifo: 120, compras: 500, ocio: 400, transporte: 240, suscripciones: 100 },
      worthData: [0, 0],
      whatIfFlightsMarch: false, whatIfTenLessDay: false, whatIfStopGym: false, whatIfNoStudioWork: false,
      debitFrozen: false, debitWallet: 'yape', debitBank: 'Banco principal', debitLast4: '4821', debitExpiry: '', schemaVersion: SCHEMA_VERSION, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });
  };
  document.getElementById('btnAdd').onclick = async () => {
    if (!user || !cfg) return;
    const raw = parseFloat(document.getElementById('fAmount').value);
    if (!raw || raw <= 0) return;
    const isExp = document.getElementById('fType').value === 'expense';
    const rate = cfg.exchangeRate || 3.49;
    const baseUsd = (cfg.currency === 'PEN' ? raw / rate : raw) * (isExp ? -1 : 1);
    const id = Date.now();
    const accSel = document.getElementById('fAcc');
    const selectedOpt = accSel.options[accSel.selectedIndex];
    const cardId = selectedOpt ? (selectedOpt.getAttribute('data-card-id') || '') : '';
    const account = accSel.value || 'Efectivo';
    const name = document.getElementById('fName').value.trim() || (isExp ? 'Gasto PC' : 'Ingreso PC');
    const cat = document.getElementById('fCat').value;
    const notes = document.getElementById('fNotes').value.trim();

    await setDoc(doc(db, 'users', user.uid, 'transactions', 'tx-' + id), {
      userId: user.uid, txIdNum: id, name, cat,
      dateISO: localTodayIso(), time: localTimeHm(),
      amount: baseUsd, account, txType: isExp ? 'expense' : 'income', notes,
      subscriptionFlag: cat === 'suscripciones', subscriptionId: '',
      cardId: isExp ? cardId : '', goalId: '', loanId: '',
      createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });

    if (isExp && cardId) {
      const card = cards.find(c => c._docId === cardId);
      if (card) {
        await updateDoc(doc(db, 'users', user.uid, 'creditCards', cardId), {
          balance: Number(card.balance || 0) + Math.abs(baseUsd),
          updatedAt: serverTimestamp()
        });
      }
    } else {
      await updateDoc(doc(db, 'users', user.uid), everydayDeltaPatch(baseUsd));
    }
    document.getElementById('fAmount').value = '';
    document.getElementById('fName').value = '';
    document.getElementById('fNotes').value = '';
  };

  const bootCache = loadLocalCache();
  if (bootCache?.darkMode) {
    document.body.classList.add('dark');
    document.getElementById('btnTheme').textContent = 'Claro';
  }
  checkPcUpdates(false);

  onAuthStateChanged(auth, (u) => {
    unsubs.forEach(fn => fn()); unsubs = [];
    user = u;
    document.getElementById('loginBox').style.display = u ? 'none' : 'block';
    document.getElementById('app').style.display = u ? 'block' : 'none';
    if (!u) return;
    document.getElementById('userEmail').textContent = u.email || u.displayName || 'Conectado';
    unsubs.push(onSnapshot(doc(db, 'users', u.uid), (snap) => { cfg = snap.exists() ? migrateState(snap.data()) : null; if (cfg) saveLocalCache(cfg); render(); }));
    unsubs.push(onSnapshot(collection(db, 'users', u.uid, 'transactions'), (qs) => { txs = qs.docs.map(d => ({ ...d.data(), _docId: d.id })); render(); }));
    unsubs.push(onSnapshot(collection(db, 'users', u.uid, 'goals'), (qs) => { goals = qs.docs.map(d => ({ ...d.data(), _docId: d.id })); render(); }));
    unsubs.push(onSnapshot(collection(db, 'users', u.uid, 'loans'), (qs) => { loans = qs.docs.map(d => ({ ...d.data(), _docId: d.id })); render(); }));
    unsubs.push(onSnapshot(collection(db, 'users', u.uid, 'creditCards'), (qs) => { cards = qs.docs.map(d => ({ ...d.data(), _docId: d.id })); render(); }));
    unsubs.push(onSnapshot(collection(db, 'users', u.uid, 'subscriptions'), (qs) => { subs = qs.docs.map(d => ({ ...d.data(), _docId: d.id })); render(); }));
  });
</script>
</body>
</html>"""

    private fun jsString(raw: String): String {
        val escaped = raw
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")
            .replace("</", "<\\/")
        return "\"$escaped\""
    }
}
