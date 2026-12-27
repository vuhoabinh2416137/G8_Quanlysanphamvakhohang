import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');

function readText(relPath) {
  return fs.readFileSync(path.join(ROOT, relPath), 'utf8');
}

function normalizePath(p) {
  return p
    .replace(/\$\{encodeURIComponent\([^}]+\)\}/g, '{param}')
    .replace(/\{[^}]+\}/g, '{param}')
    .replace(/\/+/g, '/');
}

function parseBackendRoutes() {
  const controllerDir = path.join(ROOT, 'backend/src/main/java/vn/edu/hust/g8/wms/hci/controller');
  const files = fs.readdirSync(controllerDir).filter((f) => f.endsWith('.java'));
  const routes = new Set();

  const mappingRegex = /@(GetMapping|PostMapping|PutMapping|PatchMapping|DeleteMapping)(?:\(([^)]*)\))?/g;

  for (const file of files) {
    const src = fs.readFileSync(path.join(controllerDir, file), 'utf8');
    const classReqMatch = /@RequestMapping\(\s*"([^"]+)"\s*\)/.exec(src);
    const basePath = classReqMatch ? classReqMatch[1] : '';

    let m;
    while ((m = mappingRegex.exec(src)) !== null) {
      const annotation = m[1];
      const method = annotation.replace('Mapping', '').toUpperCase();
      const args = m[2] || '';
      const strMatch = /"([^"]+)"/.exec(args);
      const subPath = strMatch ? strMatch[1] : '';
      const fullPath = normalizePath(`${basePath}${subPath}`);
      routes.add(`${method} ${fullPath}`);
    }
  }
  return routes;
}

function parseApiJsEndpoints() {
  const apiSrc = readText('frontend/js/api.js');
  const calls = [];

  const reqRegex = /request\(\s*'([A-Z]+)'\s*,\s*(['"`])([^'"`]+)\2/g;
  let m;
  while ((m = reqRegex.exec(apiSrc)) !== null) {
    calls.push({
      method: m[1],
      path: normalizePath(`/api/v1${m[3]}`),
      raw: m[3]
    });
  }

  const dlRegex = /download(?:File|Csv)\(\s*(['"`])([^'"`]+)\1/g;
  while ((m = dlRegex.exec(apiSrc)) !== null) {
    if (m[2].startsWith('/')) {
      calls.push({
        method: 'GET',
        path: normalizePath(`/api/v1${m[2]}`),
        raw: m[2]
      });
    }
  }
  return calls;
}

function loadScriptInSandbox(relPath, extraGlobals = {}) {
  const code = readText(relPath);
  const openFn = (extraGlobals.window && extraGlobals.window.open) || extraGlobals.open || (() => null);
  const context = vm.createContext({
    addEventListener() {},
    removeEventListener() {},
    innerWidth: 1280,
    open: openFn,
    document: extraGlobals.document || {
      readyState: 'complete',
      addEventListener() {},
      getElementById: () => null,
      querySelector: () => null,
      querySelectorAll: () => [],
      createElement: () => ({
        className: '',
        innerHTML: '',
        style: {},
        setAttribute() {},
        querySelector: () => ({ addEventListener() {} }),
        addEventListener() {},
        appendChild() {},
        remove() {},
        click() {}
      }),
      body: { appendChild() {} }
    },
    localStorage: extraGlobals.localStorage || {
      _map: new Map(),
      getItem(k) { return this._map.has(k) ? this._map.get(k) : null; },
      setItem(k, v) { this._map.set(k, String(v)); },
      removeItem(k) { this._map.delete(k); }
    },
    fetch: extraGlobals.fetch,
    URL: extraGlobals.URL || URL,
    URLSearchParams,
    Intl,
    Number,
    String,
    Array,
    Object,
    Map,
    Set,
    Math,
    Date,
    Promise,
    Error,
    RegExp,
    JSON,
    setTimeout,
    clearTimeout,
    decodeURIComponent,
    encodeURIComponent,
    ...extraGlobals
  });
  context.open = openFn;
  context.window = context;
  vm.runInContext(code, context, { filename: relPath });
  return context;
}

// 1. JS Syntax Check for all frontend/js/*.js
test('all frontend JS modules parse cleanly without syntax errors', () => {
  const jsDir = path.join(ROOT, 'frontend/js');
  const files = fs.readdirSync(jsDir).filter((f) => f.endsWith('.js'));
  assert.ok(files.length >= 5);
  for (const file of files) {
    const src = fs.readFileSync(path.join(jsDir, file), 'utf8');
    assert.doesNotThrow(() => new vm.Script(src, { filename: file }), `${file} has syntax error`);
  }
});

// 2. API Contract Parity: every endpoint in api.js must exist in Spring Controllers
test('every endpoint and HTTP method in frontend/js/api.js matches backend REST controllers', () => {
  const backendRoutes = parseBackendRoutes();
  const apiCalls = parseApiJsEndpoints();

  assert.ok(backendRoutes.size >= 35, `Expected >= 35 backend routes, got ${backendRoutes.size}`);
  assert.ok(apiCalls.length >= 35, `Expected >= 35 frontend API calls, got ${apiCalls.length}`);

  const mismatches = [];
  for (const call of apiCalls) {
    const sig = `${call.method} ${call.path}`;
    if (!backendRoutes.has(sig)) {
      mismatches.push(sig);
    }
  }
  assert.deepEqual(mismatches, [], `Frontend API calls missing from backend controllers: ${mismatches.join(', ')}`);
});

// 3. DTO Field Parity checks
test('request payload fields in frontend match backend DTO classes', () => {
  const pagesCore = readText('frontend/js/pages-core.js');
  const pagesOps = readText('frontend/js/pages-ops.js');
  const appJs = readText('frontend/js/app.js');

  // CreateUserRequest fields (must not send stale batBuocDoiMk property)
  const createUserBlock = /Api\.createUser\(\{([\s\S]*?)\}\)/.exec(pagesCore);
  assert.ok(createUserBlock, 'Api.createUser call found');
  assert.ok(!createUserBlock[1].includes('batBuocDoiMk'), 'CreateUserRequest does not accept batBuocDoiMk');
  assert.ok(createUserBlock[1].includes('tenDangNhap') && createUserBlock[1].includes('maNv') && createUserBlock[1].includes('roles'));

  // ThresholdRequest fields (BR06)
  assert.ok(pagesCore.includes('nguongToiThieu') && pagesCore.includes('nguongToiDa'));

  // CreateRequestBody includes BR35 field giaiTrinhVuotHanMuc
  assert.ok(pagesCore.includes('giaiTrinhVuotHanMuc'), 'Request form must send giaiTrinhVuotHanMuc');
  assert.ok(pagesCore.includes('canhBaoHanMuc'), 'Request form/detail must handle canhBaoHanMuc');

  // ChangePasswordRequest fields
  assert.ok(appJs.includes('matKhauCu') && appJs.includes('matKhauMoi'));

  // TaoPhieuNhapRequest & TaoPhieuXuatRequest fields
  assert.ok(pagesOps.includes('maKhoNguon') && pagesOps.includes('soLuongGiao') && pagesOps.includes('soLuongThucNhan'));
  assert.ok(pagesOps.includes('maKhoNhan') && pagesOps.includes('maPhongBanNhan') && pagesOps.includes('xacNhanHaiBen') && pagesOps.includes('soLuongDuyet') && pagesOps.includes('soLuongThucXuat'));
});

// 4. WmsApi runtime & Content-Disposition / 401 / query tests
test('WmsApi handles token, query params, ApiResponse unwrap, 401 callback, and Content-Disposition safely', async () => {
  const fetchCalls = [];
  let mockResponseFactory = () => ({
    ok: true,
    status: 200,
    headers: { get: () => null },
    text: async () => JSON.stringify({ success: true, data: { ok: true } })
  });

  const clickedDownloads = [];
  const ctx = loadScriptInSandbox('frontend/js/api.js', {
    fetch: async (url, opts) => {
      fetchCalls.push({ url, opts });
      return mockResponseFactory(url, opts);
    },
    URL: {
      createObjectURL: () => 'blob:mock-url',
      revokeObjectURL: () => {}
    },
    document: {
      createElement: () => ({
        href: '',
        download: '',
        click() { clickedDownloads.push(this.download); },
        remove() {}
      }),
      body: { appendChild() {} }
    }
  });

  const Api = ctx.WmsApi;
  assert.equal(Api.getToken(), '');
  Api.setToken('jwt-test-123');
  assert.equal(Api.getToken(), 'jwt-test-123');

  // Query builder omits empty/null/undefined
  await Api.getItems({ q: 'giay', maDanhMuc: '', trangThai: null, maKho: undefined });
  assert.equal(fetchCalls[0].url, '/api/v1/catalog/items?q=giay');
  assert.equal(fetchCalls[0].opts.headers.Authorization, 'Bearer jwt-test-123');

  // ApiResponse { success: false } throws Error
  mockResponseFactory = () => ({
    ok: true,
    status: 200,
    headers: { get: () => null },
    text: async () => JSON.stringify({ success: false, message: 'Vi phạm BR38' })
  });
  await assert.rejects(() => Api.getWarehouses(), /Vi phạm BR38/);

  // 401 triggers onUnauthorized and clears token
  let unauthorizedFired = 0;
  Api.onUnauthorized(() => { unauthorizedFired += 1; });
  mockResponseFactory = () => ({
    ok: false,
    status: 401,
    headers: { get: () => null },
    text: async () => JSON.stringify({ success: false, message: 'Hết phiên' })
  });
  await assert.rejects(() => Api.me(), /Hết phiên/);
  assert.equal(unauthorizedFired, 1);
  assert.equal(Api.getToken(), '');

  // health() uses skipAuthRedirect on 401
  await assert.rejects(() => Api.health());
  assert.equal(unauthorizedFired, 1);

  // Content-Disposition RFC 5987 filename* priority & sanitization
  mockResponseFactory = () => ({
    ok: true,
    status: 200,
    headers: {
      get: (h) => (h.toLowerCase() === 'content-disposition'
        ? 'attachment; filename="fallback.xlsx"; filename*=UTF-8\'\'bao-cao-%20xnt%2F..xlsx'
        : null)
    },
    blob: async () => new Blob(['test'])
  });
  const downloaded = await Api.exportXntXlsx();
  assert.equal(downloaded, 'bao-cao- xnt_..xlsx');
  assert.equal(clickedDownloads[0], 'bao-cao- xnt_..xlsx');

  // Malformed percent-encoding should not crash downloadFile
  mockResponseFactory = () => ({
    ok: true,
    status: 200,
    headers: {
      get: () => 'attachment; filename="report%ZZ.csv"'
    },
    blob: async () => new Blob(['a,b'])
  });
  const malformedName = await Api.exportXntCsv();
  assert.equal(malformedName, 'report%ZZ.csv');

  // Network error on downloadFile produces friendly Vietnamese message
  mockResponseFactory = () => { throw new TypeError('network down'); };
  await assert.rejects(() => Api.exportXntCsv(), /Không thể kết nối tới máy chủ API/);
});

// 5. WmsUi XSS Escaping, Barcode SVG, Prototype Safety & Print Popup tests
test('WmsUi escapes XSS payloads, handles prototype keys safely, and avoids inline JS handlers', () => {
  let printedHtml = '';
  let printListenerAttached = false;
  const mockWin = {
    document: {
      open() {},
      write(html) { printedHtml = html; },
      close() {},
      getElementById(id) {
        if (id === 'wms-print-btn') {
          return {
            addEventListener(ev) {
              if (ev === 'click') printListenerAttached = true;
            }
          };
        }
        return null;
      }
    },
    print() {}
  };

  const ctx = loadScriptInSandbox('frontend/js/ui.js', {
    window: { open: () => mockWin }
  });
  const Ui = ctx.WmsUi;

  const payload = `<script>alert("x'&\`)</script>`;
  const escaped = Ui.escapeHtml(payload);
  assert.ok(!escaped.includes('<script>'));
  assert.ok(escaped.includes('&lt;script&gt;'));
  assert.ok(escaped.includes('&quot;'));
  assert.ok(escaped.includes('&#39;'));
  assert.ok(escaped.includes('&amp;'));

  const attrEscaped = Ui.escapeAttr('a`b"c\'<d>&');
  assert.ok(attrEscaped.includes('&#96;') && attrEscaped.includes('&quot;') && attrEscaped.includes('&#39;'));

  // Prototype-pollution safety on renderBadge / statusLabel / icon
  assert.equal(Ui.renderBadge('__proto__'), '<span class="badge badge-neutral">__proto__</span>');
  assert.equal(Ui.renderBadge('constructor'), '<span class="badge badge-neutral">constructor</span>');
  assert.equal(Ui.renderBadge('toString'), '<span class="badge badge-neutral">toString</span>');
  assert.equal(Ui.icon('constructor'), '');
  assert.equal(Ui.icon('toString'), '');

  // Unknown badge XSS payload escaped
  const badge = Ui.renderBadge('<img src=x onerror=alert(1)>');
  assert.ok(!badge.includes('<img'), 'Badge must escape HTML tags');

  // Barcode SVG escapes code in <text> and aria-label
  const svg = Ui.renderBarcodeSvg(`VT-"'><script>alert(1)</script>`);
  assert.ok(svg.includes('<svg') && svg.includes('role="img"'));
  assert.ok(!svg.includes('<script>alert(1)</script>'));
  assert.ok(svg.includes('&lt;script&gt;'));

  // Grouped bar chart escapes labels
  const chart = Ui.renderGroupedBarChart(
    [{ label: '<svg onload=alert(1)>', x: 5 }],
    [{ key: 'x', label: '<b onclick=alert(1)>X</b>', color: '#1a73e8' }]
  );
  assert.ok(!chart.includes('<svg onload='));
  assert.ok(!chart.includes('<b onclick='));

  // printDocument escapes title and attaches listener without inline onclick=
  Ui.printDocument('<script>xss</script>', '<p>Safe content</p>');
  assert.ok(printedHtml.includes('&lt;script&gt;xss&lt;/script&gt;'));
  assert.ok(!/onclick\s*=/i.test(printedHtml), 'printDocument must not contain inline onclick handler (CSP)');
  assert.equal(printListenerAttached, true);

  // Formatters & extractList helpers
  assert.equal(Ui.formatDate(null), '—');
  assert.ok(Ui.formatDate('<script>').includes('&lt;script&gt;'));
  assert.ok(Ui.formatDateTime('bad<tag>').includes('&lt;tag&gt;'));
  assert.equal(Ui.formatNumber('NaN'), '0');
  assert.ok(Ui.formatCurrency(10000).includes('đ'));
  assert.deepEqual(Array.from(Ui.extractList([1, 2])), [1, 2]);
  assert.deepEqual(Array.from(Ui.extractList({ items: [3] })), [3]);
  assert.deepEqual(Array.from(Ui.extractList({ content: [4] })), [4]);
  assert.deepEqual(Array.from(Ui.extractList(null)), []);
});

// 6. Static XSS Scan across all frontend HTML & JS files
test('frontend HTML and JS files have zero inline event handlers or javascript: URLs', () => {
  const files = [
    'frontend/index.html',
    'frontend/js/api.js',
    'frontend/js/ui.js',
    'frontend/js/app.js',
    'frontend/js/pages-core.js',
    'frontend/js/pages-ops.js'
  ];

  for (const f of files) {
    const src = readText(f);
    assert.ok(!/<[a-zA-Z][^>]*\bon(?:click|error|load|mouseover|change|submit)\s*=/i.test(src), `${f} must not use inline HTML event attributes`);
    assert.ok(!/javascript\s*:/i.test(src), `${f} must not contain javascript: URIs`);
  }

  // Ensure prototype-safe lookups in pages-core.js
  const pagesCore = readText('frontend/js/pages-core.js');
  assert.ok(pagesCore.includes('new Map(cats.map('), 'catMap should use Map instead of plain object lookup');
});

// 7. HTML & CSS Structural Validation
test('index.html has unique element IDs, valid script load order, and styles.css has balanced braces and responsive rules', () => {
  const html = readText('frontend/index.html');
  const idMatches = [...html.matchAll(/\bid="([^"]+)"/g)].map((m) => m[1]);
  const dupIds = idMatches.filter((id, idx) => idMatches.indexOf(id) !== idx);
  assert.deepEqual(dupIds, [], `Duplicate HTML IDs found: ${dupIds.join(', ')}`);

  const scriptOrder = [...html.matchAll(/<script\s+src="([^"]+)"/g)].map((m) => m[1]);
  assert.deepEqual(scriptOrder, [
    '/js/api.js',
    '/js/ui.js',
    '/js/pages-core.js',
    '/js/pages-ops.js',
    '/js/app.js'
  ]);

  const css = readText('frontend/css/styles.css');
  let depth = 0;
  for (const ch of css) {
    if (ch === '{') depth += 1;
    else if (ch === '}') depth -= 1;
    assert.ok(depth >= 0, 'Unmatched closing brace in styles.css');
  }
  assert.equal(depth, 0, 'Unclosed CSS block in styles.css');
  assert.ok(css.includes('@media print'));
  assert.ok(css.includes('.pda-mode'));
  assert.ok(css.includes('@media (max-width: 768px)'));
  assert.ok(css.includes('@media (max-width: 480px)'));
});

// 8. RBAC & Business Flow Guards (BR40, Blind Count, UC06 BBBG, BR14)
test('frontend enforces RBAC nav matrix, BR40 forced password lock, and UC07 blind count for warehouse staff', () => {
  const appJs = readText('frontend/js/app.js');
  const pagesOps = readText('frontend/js/pages-ops.js');

  // Verify NAV_ITEMS role matrix in app.js
  assert.ok(appJs.includes("id: 'admin'") && appJs.includes("roles: ['ROLE_ADMIN']"));
  assert.ok(appJs.includes("id: 'approvals'") && appJs.includes("roles: ['ROLE_WAREHOUSE_MGR']"));
  assert.ok(appJs.includes("id: 'requests'") && appJs.includes("['ROLE_DEPT_STAFF', 'ROLE_WAREHOUSE_MGR']"));
  assert.ok(appJs.includes("id: 'imports'") && appJs.includes("['ROLE_WAREHOUSE_STAFF', 'ROLE_WAREHOUSE_MGR']"));
  assert.ok(appJs.includes("id: 'exports'") && appJs.includes("['ROLE_WAREHOUSE_STAFF', 'ROLE_WAREHOUSE_MGR', 'ROLE_DEPT_STAFF']"));
  assert.ok(appJs.includes("id: 'audits'") && appJs.includes("['ROLE_WAREHOUSE_MGR', 'ROLE_WAREHOUSE_STAFF']"));
  assert.ok(appJs.includes("id: 'reports'") && appJs.includes("['ROLE_WAREHOUSE_MGR', 'ROLE_WAREHOUSE_STAFF']"));

  // BR40: navigate() and keydown shortcuts check state.user.batBuocDoiMk
  assert.match(appJs, /async function navigate\(routeId\)\s*\{\s*if \(!state\.user\) return;\s*if \(state\.user\.batBuocDoiMk\)/);
  assert.match(appJs, /if \(state\.user && state\.user\.batBuocDoiMk\)\s*\{\s*return;\s*\}/);

  // Blind count: non-managers cannot open non-blind detail when DANG_KIEM_DEM
  assert.ok(pagesOps.includes("(isMgr || a.trangThai !== 'DANG_KIEM_DEM')"));
  assert.ok(pagesOps.includes('const useBlindQuery = Boolean(requestedBlindMode) || !isMgr;'));
  assert.ok(pagesOps.includes("const blindMode = Boolean(requestedBlindMode) || (!isMgr && audit.trangThai === 'DANG_KIEM_DEM');"));

  // UC06: 2-step BBBG handover & cancel buttons + same-warehouse checks
  assert.ok(pagesOps.includes('btn-handover-pxk') && pagesOps.includes('btn-cancel-pxk'));
  assert.ok(pagesOps.includes('srcKho === khoSel.value') && pagesOps.includes('destKho === khoSel.value'));

  // PDA mode gates audit/import/export actions by role
  assert.ok(pagesOps.includes('canAudit ? Api.getAudits()'));
  assert.ok(pagesOps.includes('${canImport ?'));
  assert.ok(pagesOps.includes('${canExport ?'));
});

// 9. Infrastructure, Nginx, Docker Compose, Dockerfile, and Backup Script Validation
test('infra configuration, Dockerfile, and scripts match backend and deployment requirements', () => {
  const nginx = readText('infra/nginx/default.conf');
  assert.ok(nginx.includes('listen 80;'));
  assert.ok(nginx.includes('return 301 https://$host$request_uri;'));
  assert.ok(nginx.includes('listen 443 ssl;'));
  assert.ok(nginx.includes('ssl_protocols TLSv1.3;'));
  assert.ok(nginx.includes('ssl_certificate /etc/nginx/certs/server.crt;'));
  assert.ok(nginx.includes('ssl_certificate_key /etc/nginx/certs/server.key;'));
  assert.ok(nginx.includes('proxy_pass http://backend:8080/api/;'));
  assert.ok(nginx.includes('client_max_body_size 10m;'));
  for (const hdr of [
    'Strict-Transport-Security',
    'X-Frame-Options',
    'X-Content-Type-Options',
    'Referrer-Policy',
    'Content-Security-Policy'
  ]) {
    assert.ok(nginx.includes(hdr), `Nginx config missing security header: ${hdr}`);
  }
  assert.ok(nginx.includes("script-src 'self'") && !nginx.includes("script-src 'self' 'unsafe-inline'"));

  const compose = readText('infra/docker-compose.yml');
  const envExample = readText('infra/.env.example');
  const appYml = readText('backend/src/main/resources/application.yml');

  // Verify mounted SQL files actually exist
  assert.ok(fs.existsSync(path.join(ROOT, 'database/schema.sql')));
  assert.ok(fs.existsSync(path.join(ROOT, 'database/seed-data.sql')));
  assert.ok(compose.includes('../database/schema.sql:/docker-entrypoint-initdb.d/01-schema.sql:ro'));
  assert.ok(compose.includes('../database/seed-data.sql:/docker-entrypoint-initdb.d/02-seed-data.sql:ro'));
  assert.ok(compose.includes('./nginx/certs:/etc/nginx/certs:ro'));
  assert.ok(compose.includes('./scripts/backup-db.sh:/usr/local/bin/backup-db.sh:ro'));
  assert.ok(compose.includes('condition: service_healthy'));

  // Required env vars from application.yml must be wired in docker-compose.yml and .env.example
  const requiredEnvVars = [
    'SPRING_PROFILES_ACTIVE',
    'DB_NAME',
    'DB_USER',
    'DB_PASSWORD',
    'JWT_SECRET',
    'JWT_EXPIRATION_MS',
    'WMS_MAIL_ENABLED',
    'WMS_MAIL_FROM',
    'SMTP_HOST',
    'SMTP_PORT',
    'SMTP_USER',
    'SMTP_PASSWORD',
    'CORS_ALLOWED_ORIGINS'
  ];
  for (const key of requiredEnvVars) {
    assert.ok(appYml.includes(key), `application.yml should reference ${key}`);
    assert.ok(compose.includes(`${key}:`), `docker-compose.yml missing env ${key}`);
    assert.ok(envExample.includes(`${key}=`), `infra/.env.example missing ${key}`);
  }

  // Dockerfile consistency with backend/pom.xml
  const dockerfile = readText('backend/Dockerfile');
  const pom = readText('backend/pom.xml');
  assert.ok(pom.includes('<finalName>warehouse-app</finalName>'));
  assert.ok(dockerfile.includes('/build/target/warehouse-app.jar'));
  assert.ok(dockerfile.includes('USER wms'));
  assert.ok(dockerfile.includes('EXPOSE 8080'));
  assert.ok(dockerfile.includes('HEALTHCHECK'));

  // Shell scripts must have LF line endings and POSIX /bin/sh compatibility (for Alpine BusyBox ash)
  const gitattributes = readText('.gitattributes');
  assert.ok(/\*\.sh\s+text\s+eol=lf/.test(gitattributes), '.gitattributes must enforce LF for *.sh files');
  for (const scriptPath of ['infra/scripts/backup-db.sh', 'infra/scripts/gen-self-signed-cert.sh']) {
    const raw = readText(scriptPath);
    assert.ok(!raw.includes('\r\n'), `${scriptPath} must use LF line endings, not CRLF`);
    assert.ok(raw.startsWith('#!/bin/sh\n'), `${scriptPath} must start with #!/bin/sh`);
    assert.ok(!raw.includes('BASH_SOURCE'), `${scriptPath} must not use bash-only BASH_SOURCE`);
    assert.ok(!raw.includes('pipefail'), `${scriptPath} must not use pipefail (unsupported in BusyBox ash)`);
  }

  // PowerShell backup script must work in Windows PowerShell 5.1 and check $LASTEXITCODE
  const ps1 = readText('infra/scripts/backup-db.ps1');
  assert.ok(!ps1.includes('-AsByteStream'), 'backup-db.ps1 must not use -AsByteStream (invalid in PS 5.1 and corrupts binary stream)');
  assert.ok(ps1.includes('$LASTEXITCODE'), 'backup-db.ps1 must check $LASTEXITCODE after pg_dump / docker');
});
