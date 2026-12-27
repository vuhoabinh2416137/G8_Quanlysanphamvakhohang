(function (global) {
  'use strict';

  function escapeHtml(value) {
    if (value === null || value === undefined) return '';
    return String(value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function escapeAttr(value) {
    return escapeHtml(value).replace(/`/g, '&#96;');
  }

  function formatNumber(val) {
    const n = Number(val);
    if (!Number.isFinite(n)) return '0';
    return new Intl.NumberFormat('vi-VN').format(n);
  }

  function formatCurrency(val) {
    const n = Number(val);
    if (!Number.isFinite(n)) return '0 đ';
    return `${new Intl.NumberFormat('vi-VN').format(n)} đ`;
  }

  function formatDate(val) {
    if (!val) return '—';
    const d = new Date(val);
    if (Number.isNaN(d.getTime())) return escapeHtml(String(val));
    return d.toLocaleDateString('vi-VN', { year: 'numeric', month: '2-digit', day: '2-digit' });
  }

  function formatDateTime(val) {
    if (!val) return '—';
    const d = new Date(val);
    if (Number.isNaN(d.getTime())) return escapeHtml(String(val));
    return d.toLocaleString('vi-VN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  const STATUS_META = {
    // 1. TrangThaiTaiKhoan & PhongBan
    HOAT_DONG: { label: 'Hoạt động', cls: 'badge-success' },
    BI_KHOA: { label: 'Bị khóa', cls: 'badge-danger' },
    NGUNG_HOAT_DONG: { label: 'Ngừng hoạt động', cls: 'badge-neutral' },
    DANG_LAM_VIEC: { label: 'Đang làm việc', cls: 'badge-success' },
    TAM_NGHI: { label: 'Tạm nghỉ', cls: 'badge-warning' },
    NGHI_VIEC: { label: 'Nghỉ việc', cls: 'badge-neutral' },

    // 2. TrangThaiVT
    DU_THAO: { label: 'Dự thảo', cls: 'badge-neutral' },
    DANG_SU_DUNG: { label: 'Đang sử dụng', cls: 'badge-success' },
    TAM_KHOA_KIEM_KE: { label: 'Tạm khóa kiểm kê', cls: 'badge-warning' },
    NGUNG_SU_DUNG: { label: 'Ngừng sử dụng', cls: 'badge-neutral' },
    CHO_THANH_LY: { label: 'Chờ thanh lý', cls: 'badge-danger' },

    // 3. TrangThaiYeuCau
    MOI_TAO: { label: 'Mới tạo', cls: 'badge-neutral' },
    CHO_DUYET: { label: 'Chờ duyệt', cls: 'badge-warning' },
    DA_DUYET: { label: 'Đã duyệt', cls: 'badge-info' },
    TU_CHOI: { label: 'Từ chối', cls: 'badge-danger' },
    DANG_CAP_PHAT: { label: 'Đang cấp phát', cls: 'badge-navy' },
    HOAN_THANH: { label: 'Hoàn thành', cls: 'badge-success' },
    DA_HUY: { label: 'Đã hủy', cls: 'badge-neutral' },

    // 4. LoaiQuyetDinh
    DUYET_TOAN_PHAN: { label: 'Duyệt toàn phần', cls: 'badge-success' },
    DUYET_MOT_PHAN: { label: 'Duyệt một phần', cls: 'badge-warning' },

    // 5. LyDoNhap
    PHAN_BO_CAP_TREN: { label: 'Phân bổ cấp trên', cls: 'badge-info' },
    HOAN_NHAP_PHONG_BAN: { label: 'Hoàn nhập phòng ban', cls: 'badge-navy' },
    CHUYEN_KHO_DEN: { label: 'Chuyển kho đến', cls: 'badge-info' },
    KIEM_KE_THUA: { label: 'Kiểm kê thừa', cls: 'badge-success' },

    // 6. LyDoXuat
    CAP_PHAT_NOI_BO: { label: 'Cấp phát nội bộ', cls: 'badge-info' },
    CHUYEN_KHO_DI: { label: 'Chuyển kho đi', cls: 'badge-navy' },
    THANH_LY_HUY: { label: 'Thanh lý / Hủy', cls: 'badge-danger' },
    KIEM_KE_THIEU: { label: 'Kiểm kê thiếu', cls: 'badge-warning' },

    // 7. TrangThaiKiemKe
    DANG_KIEM_DEM: { label: 'Đang kiểm đếm', cls: 'badge-warning' },
    CHO_DUYET_KQ: { label: 'Chờ duyệt kết quả', cls: 'badge-info' },
    DA_PHE_DUYET: { label: 'Đã phê duyệt', cls: 'badge-success' },

    // 8. LoaiChenhLech
    KHOP: { label: 'Khớp sổ sách', cls: 'badge-success' },
    THUA: { label: 'Thừa (+)', cls: 'badge-info' },
    THIEU: { label: 'Thiếu (-)', cls: 'badge-danger' },

    // Phieu & TheKho extras
    DA_XAC_NHAN: { label: 'Đã xác nhận', cls: 'badge-success' },
    NHAP_KHO: { label: 'Nhập kho (+)', cls: 'badge-success' },
    XUAT_KHO: { label: 'Xuất kho (-)', cls: 'badge-warning' },

    // Roles
    ROLE_ADMIN: { label: 'Quản trị (ADMIN)', cls: 'badge-navy' },
    ROLE_WAREHOUSE_MGR: { label: 'Quản lý kho', cls: 'badge-info' },
    ROLE_DEPT_STAFF: { label: 'Phòng ban', cls: 'badge-success' },
    ROLE_WAREHOUSE_STAFF: { label: 'Thủ kho', cls: 'badge-warning' }
  };

  function statusLabel(code) {
    if (!code) return '—';
    return Object.prototype.hasOwnProperty.call(STATUS_META, code) ? STATUS_META[code].label : String(code);
  }

  function renderBadge(code, fallbackText) {
    if (!code && !fallbackText) return '<span class="badge badge-neutral">—</span>';
    const meta = Object.prototype.hasOwnProperty.call(STATUS_META, code)
      ? STATUS_META[code]
      : { label: fallbackText || code, cls: 'badge-neutral' };
    return `<span class="badge ${meta.cls}">${escapeHtml(meta.label)}</span>`;
  }

  const ICONS = {
    dashboard: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="9" rx="1"/><rect x="14" y="3" width="7" height="5" rx="1"/><rect x="14" y="12" width="7" height="9" rx="1"/><rect x="3" y="16" width="7" height="5" rx="1"/></svg>',
    admin: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>',
    catalog: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/><polyline points="3.27 6.96 12 12.01 20.73 6.96"/><line x1="12" y1="22.08" x2="12" y2="12"/></svg>',
    request: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>',
    approval: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="9 11 12 14 22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>',
    import: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>',
    export: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>',
    audit: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2"/><rect x="9" y="3" width="6" height="4" rx="1"/><path d="M9 14l2 2 4-4"/></svg>',
    report: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/></svg>',
    pda: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 7V5a2 2 0 0 1 2-2h2"/><path d="M17 3h2a2 2 0 0 1 2 2v2"/><path d="M21 17v2a2 2 0 0 1-2 2h-2"/><path d="M7 21H5a2 2 0 0 1-2-2v-2"/><line x1="7" y1="8" x2="7" y2="16"/><line x1="11" y1="8" x2="11" y2="16"/><line x1="15" y1="8" x2="15" y2="16"/><line x1="17" y1="8" x2="17" y2="16"/></svg>',
    plus: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>',
    download: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>',
    refresh: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/></svg>',
    lock: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>',
    check: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"/></svg>'
  };

  function icon(name) {
    return Object.prototype.hasOwnProperty.call(ICONS, name) ? ICONS[name] : '';
  }

  function toast(type, title, message, duration = 4200) {
    const container = document.getElementById('toast-container');
    if (!container) return;
    const el = document.createElement('div');
    const safeType = ['success', 'warning', 'danger', 'info'].includes(type) ? type : 'info';
    el.className = `toast toast-${safeType}`;
    el.innerHTML = `
      <div>
        <div class="toast-title">${escapeHtml(title)}</div>
        ${message ? `<div class="toast-msg">${escapeHtml(message)}</div>` : ''}
      </div>
      <button type="button" class="btn-icon-ghost" aria-label="Đóng" style="width:24px;height:24px">&times;</button>
    `;
    const closeBtn = el.querySelector('button');
    closeBtn.addEventListener('click', () => el.remove());
    container.appendChild(el);
    if (duration > 0) {
      setTimeout(() => {
        if (el.parentNode) el.remove();
      }, duration);
    }
  }

  let modalLocked = false;

  function closeModal(force = false) {
    if (modalLocked && !force) return;
    modalLocked = false;
    const root = document.getElementById('modal-root');
    if (root) {
      root.classList.add('hidden');
      root.innerHTML = '';
    }
  }

  function openModal({ title, bodyHtml, footerHtml = '', size = '', locked = false, onMount }) {
    const root = document.getElementById('modal-root');
    if (!root) return;
    modalLocked = Boolean(locked);
    const sizeCls = size === 'lg' ? 'modal-lg' : size === 'sm' ? 'modal-sm' : '';
    root.innerHTML = `
      <div class="modal-card ${sizeCls}">
        <div class="modal-header">
          <h3 id="modal-title">${escapeHtml(title)}</h3>
          ${locked ? '' : '<button type="button" class="modal-close" id="modal-close-x" aria-label="Đóng">&times;</button>'}
        </div>
        <div class="modal-body">${bodyHtml}</div>
        ${footerHtml ? `<div class="modal-footer">${footerHtml}</div>` : ''}
      </div>
    `;
    root.setAttribute('aria-labelledby', 'modal-title');
    root.classList.remove('hidden');

    if (!locked) {
      const closeX = document.getElementById('modal-close-x');
      if (closeX) closeX.addEventListener('click', () => closeModal());
      root.onclick = (e) => {
        if (e.target === root) closeModal();
      };
    } else {
      root.onclick = null;
    }

    if (typeof onMount === 'function') {
      onMount(root);
    }
  }

  function confirmDialog({ title, message, confirmText = 'Xác nhận', danger = false }) {
    return new Promise((resolve) => {
      openModal({
        title: title || 'Xác nhận thao tác',
        size: 'sm',
        bodyHtml: `<p style="margin:0;color:var(--text)">${escapeHtml(message)}</p>`,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="confirm-cancel">Hủy</button>
          <button type="button" class="btn ${danger ? 'btn-danger' : 'btn-primary'}" id="confirm-ok">${escapeHtml(confirmText)}</button>
        `,
        onMount: () => {
          document.getElementById('confirm-cancel').addEventListener('click', () => {
            closeModal(true);
            resolve(false);
          });
          document.getElementById('confirm-ok').addEventListener('click', () => {
            closeModal(true);
            resolve(true);
          });
        }
      });
    });
  }

  function extractList(data) {
    if (Array.isArray(data)) return data;
    if (data && Array.isArray(data.items)) return data.items;
    if (data && Array.isArray(data.content)) return data.content;
    return [];
  }

  function renderGroupedBarChart(rows, series) {
    if (!rows || rows.length === 0) {
      return '<div class="empty-mini">Chưa có dữ liệu biểu đồ</div>';
    }
    const displayRows = rows.slice(0, 8);
    const maxVal = Math.max(
      1,
      ...displayRows.flatMap((r) => series.map((s) => Math.max(0, Number(r[s.key] || 0))))
    );
    const groupW = 92;
    const width = Math.max(520, displayRows.length * groupW + 60);
    const height = 210;
    const chartBottom = 172;
    const chartTop = 18;
    const usableH = chartBottom - chartTop;
    const barW = Math.max(10, Math.floor(56 / series.length));

    const legendHtml = series
      .map((s) => `<span class="legend-item"><span class="legend-dot" style="background:${escapeAttr(s.color)}"></span>${escapeHtml(s.label)}</span>`)
      .join('');

    let barsSvg = '';
    displayRows.forEach((row, idx) => {
      const gx = 42 + idx * groupW;
      series.forEach((s, si) => {
        const val = Math.max(0, Number(row[s.key] || 0));
        const bh = Math.round((val / maxVal) * usableH);
        const bx = gx + si * (barW + 3);
        const by = chartBottom - bh;
        barsSvg += `<rect x="${bx}" y="${by}" width="${barW}" height="${bh}" rx="2" fill="${escapeAttr(s.color)}"><title>${escapeHtml(row.label)}: ${escapeHtml(s.label)} = ${formatNumber(val)}</title></rect>`;
      });
      const lbl = String(row.label || '').slice(0, 12);
      barsSvg += `<text x="${gx + 22}" y="${height - 12}" font-size="11" text-anchor="middle" fill="#5f6368">${escapeHtml(lbl)}</text>`;
    });

    return `
      <div class="chart-legend">${legendHtml}</div>
      <div class="chart-wrap">
        <svg viewBox="0 0 ${width} ${height}" width="100%" height="${height}" style="min-width:${width}px">
          <line x1="32" y1="${chartBottom}" x2="${width - 12}" y2="${chartBottom}" stroke="#dadce0" stroke-width="1" />
          <line x1="32" y1="${chartTop}" x2="${width - 12}" y2="${chartTop}" stroke="#f1f3f4" stroke-dasharray="4 4" />
          <text x="26" y="${chartTop + 6}" font-size="10" text-anchor="end" fill="#80868b">${formatNumber(maxVal)}</text>
          <text x="26" y="${chartBottom}" font-size="10" text-anchor="end" fill="#80868b">0</text>
          ${barsSvg}
        </svg>
      </div>
    `;
  }

  function renderBarcodeSvg(code) {
    const str = String(code || 'G8-WMS');
    let x = 8;
    let bars = '';
    for (let i = 0; i < str.length; i++) {
      const c = str.charCodeAt(i);
      for (let b = 0; b < 5; b++) {
        const w = ((c >> b) & 1) ? 3 : 1.5;
        if (b % 2 === 0 || ((c + b) % 3 === 0)) {
          bars += `<rect x="${x}" y="8" width="${w}" height="46" fill="#202124"/>`;
        }
        x += w + 1.5;
      }
      x += 1;
    }
    const totalW = Math.max(180, Math.ceil(x + 8));
    return `
      <svg viewBox="0 0 ${totalW} 74" width="${totalW}" height="74" role="img" aria-label="Barcode ${escapeAttr(str)}" xmlns="http://www.w3.org/2000/svg">
        <rect x="0" y="0" width="${totalW}" height="74" fill="#ffffff" stroke="#dadce0"/>
        ${bars}
        <text x="${totalW / 2}" y="66" font-family="Consolas, monospace" font-size="11" text-anchor="middle" fill="#202124">${escapeHtml(str)}</text>
      </svg>
    `;
  }

  function printDocument(title, htmlContent) {
    const win = window.open('', '_blank', 'width=960,height=720');
    if (!win) {
      toast('warning', 'Trình duyệt chặn popup', 'Vui lòng cho phép popup để in / xuất PDF chứng từ');
      return;
    }
    win.document.open();
    win.document.write(`<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <title>${escapeHtml(title)}</title>
  <style>
    body { font-family: Arial, "Segoe UI", sans-serif; color: #202124; margin: 24px; font-size: 13px; }
    h1 { font-size: 18px; color: #1E2761; margin: 0 0 6px; }
    .meta { display: grid; grid-template-columns: repeat(2, 1fr); gap: 6px 24px; margin: 12px 0 16px; }
    table { width: 100%; border-collapse: collapse; margin-top: 10px; }
    th, td { border: 1px solid #999; padding: 6px 8px; text-align: left; }
    th { background: #f1f3f4; }
    .text-right { text-align: right; }
    .mono { font-family: Consolas, monospace; }
    .sign-row { display: grid; grid-template-columns: repeat(2, 1fr); gap: 24px; margin-top: 32px; text-align: center; }
    @media print { button.no-print { display: none; } }
  </style>
</head>
<body>
  <div style="display:flex;justify-content:space-between;align-items:center;border-bottom:2px solid #1E2761;padding-bottom:8px;margin-bottom:12px;">
    <div>
      <h1>${escapeHtml(title)}</h1>
      <div style="font-size:12px;color:#5f6368;">G8 Internal WMS — Hệ thống Quản lý Vật tư &amp; Kho hàng Nội bộ</div>
    </div>
    <button type="button" id="wms-print-btn" class="no-print" style="padding:6px 12px;cursor:pointer;">In / Lưu PDF</button>
  </div>
  ${htmlContent}
</body>
</html>`);
    win.document.close();
    const printBtn = win.document.getElementById('wms-print-btn');
    if (printBtn) {
      printBtn.addEventListener('click', () => win.print());
    }
  }

  global.WmsUi = {
    escapeHtml,
    escapeAttr,
    formatNumber,
    formatCurrency,
    formatDate,
    formatDateTime,
    statusLabel,
    renderBadge,
    icon,
    toast,
    openModal,
    closeModal,
    confirmDialog,
    extractList,
    renderGroupedBarChart,
    renderBarcodeSvg,
    printDocument
  };
})(window);
