(function (global) {
  'use strict';

  const BASE_URL = '/api/v1';
  const TOKEN_KEY = 'g8_wms_token';
  let unauthorizedHandler = null;

  function getToken() {
    try {
      return localStorage.getItem(TOKEN_KEY) || '';
    } catch (_) {
      return '';
    }
  }

  function setToken(token) {
    try {
      if (token) {
        localStorage.setItem(TOKEN_KEY, token);
      } else {
        localStorage.removeItem(TOKEN_KEY);
      }
    } catch (_) {
      // Ignore storage quota errors
    }
  }

  function onUnauthorized(fn) {
    unauthorizedHandler = typeof fn === 'function' ? fn : null;
  }

  function buildQuery(params) {
    if (!params) return '';
    const sp = new URLSearchParams();
    Object.keys(params).forEach((k) => {
      const v = params[k];
      if (v !== undefined && v !== null && String(v).trim() !== '') {
        sp.append(k, String(v));
      }
    });
    const qs = sp.toString();
    return qs ? `?${qs}` : '';
  }

  async function request(method, path, options = {}) {
    const { body, params, skipAuthRedirect = false } = options;
    const url = `${BASE_URL}${path}${buildQuery(params)}`;
    const headers = { Accept: 'application/json' };
    const token = getToken();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }

    const fetchOpts = { method, headers };
    if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
      fetchOpts.body = JSON.stringify(body);
    }

    let res;
    try {
      res = await fetch(url, fetchOpts);
    } catch (networkErr) {
      const err = new Error('Không thể kết nối tới máy chủ API');
      err.status = 0;
      throw err;
    }

    if (res.status === 401 && !skipAuthRedirect) {
      setToken('');
      if (unauthorizedHandler) {
        unauthorizedHandler();
      }
    }

    const text = await res.text();
    let payload = null;
    if (text) {
      try {
        payload = JSON.parse(text);
      } catch (_) {
        payload = null;
      }
    }

    if (!res.ok) {
      const msg = (payload && payload.message) || `Lỗi HTTP ${res.status}`;
      const err = new Error(msg);
      err.status = res.status;
      err.payload = payload;
      throw err;
    }

    if (payload && typeof payload === 'object' && Object.prototype.hasOwnProperty.call(payload, 'success')) {
      if (!payload.success) {
        const err = new Error(payload.message || 'Thao tác thất bại');
        err.status = res.status;
        err.payload = payload;
        throw err;
      }
      return payload.data;
    }

    return payload;
  }

  function parseContentDispositionFilename(disp, fallbackName) {
    let filename = fallbackName || 'bao-cao.csv';
    if (!disp) return filename;

    let raw = '';
    const extMatch = /filename\*\s*=\s*(?:UTF-8''|utf-8'')?"?([^";\r\n]+)"?/i.exec(disp);
    if (extMatch && extMatch[1]) {
      raw = extMatch[1].trim();
    } else {
      const basicMatch = /filename\s*=\s*"?([^";\r\n]+)"?/i.exec(disp);
      if (basicMatch && basicMatch[1]) {
        raw = basicMatch[1].trim();
      }
    }

    if (raw) {
      try {
        raw = decodeURIComponent(raw);
      } catch (_) {
        // Keep raw filename if not valid percent-encoding
      }
      const sanitized = raw.replace(/[\\/:*?"<>|\r\n]+/g, '_').trim();
      if (sanitized) filename = sanitized;
    }
    return filename;
  }

  async function downloadFile(path, params, fallbackName) {
    const url = `${BASE_URL}${path}${buildQuery(params)}`;
    const headers = {};
    const token = getToken();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }

    let res;
    try {
      res = await fetch(url, { method: 'GET', headers });
    } catch (_) {
      const err = new Error('Không thể kết nối tới máy chủ API');
      err.status = 0;
      throw err;
    }

    if (res.status === 401) {
      setToken('');
      if (unauthorizedHandler) unauthorizedHandler();
      const err = new Error('Phiên đăng nhập đã hết hạn');
      err.status = 401;
      throw err;
    }
    if (!res.ok) {
      let msg = `Không thể xuất tệp (${res.status})`;
      try {
        const errJson = await res.json();
        if (errJson && errJson.message) msg = errJson.message;
      } catch (_) {
        // Ignore parse failure
      }
      const err = new Error(msg);
      err.status = res.status;
      throw err;
    }

    const blob = await res.blob();
    const filename = parseContentDispositionFilename(res.headers.get('Content-Disposition'), fallbackName);

    const objUrl = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = objUrl;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(objUrl), 1000);
    return filename;
  }

  function downloadCsv(path, params, fallbackName) {
    return downloadFile(path, params, fallbackName || 'bao-cao-xnt.csv');
  }

  const WmsApi = {
    getToken,
    setToken,
    onUnauthorized,

    // Health & Dashboard
    health: () => request('GET', '/health', { skipAuthRedirect: true }),
    dashboardSummary: () => request('GET', '/dashboard/summary'),

    // Auth
    login: (body) => request('POST', '/auth/login', { body, skipAuthRedirect: true }),
    me: () => request('GET', '/auth/me'),
    changePassword: (body) => request('POST', '/auth/change-password', { body }),

    // UC01 Admin & RBAC
    getDepartments: () => request('GET', '/admin/departments'),
    createDepartment: (body) => request('POST', '/admin/departments', { body }),
    updateDepartment: (ma, body) => request('PUT', `/admin/departments/${encodeURIComponent(ma)}`, { body }),
    deleteDepartment: (ma) => request('DELETE', `/admin/departments/${encodeURIComponent(ma)}`),

    getEmployees: () => request('GET', '/admin/employees'),
    createEmployee: (body) => request('POST', '/admin/employees', { body }),
    updateEmployee: (ma, body) => request('PUT', `/admin/employees/${encodeURIComponent(ma)}`, { body }),

    getUsers: () => request('GET', '/admin/users'),
    createUser: (body) => request('POST', '/admin/users', { body }),
    updateUserRoles: (u, body) => request('PUT', `/admin/users/${encodeURIComponent(u)}/roles`, { body }),
    updateUserStatus: (u, body) => request('PATCH', `/admin/users/${encodeURIComponent(u)}/status`, { body }),
    resetUserPassword: (u, body) => request('POST', `/admin/users/${encodeURIComponent(u)}/reset-password`, { body }),
    getRoles: () => request('GET', '/admin/roles'),
    getPermissions: () => request('GET', '/admin/permissions'),
    updateRolePermissions: (maVaiTro, body) => request('PUT', `/admin/roles/${encodeURIComponent(maVaiTro)}/permissions`, { body }),
    getAuditLogs: (params) => request('GET', '/admin/audit-logs', { params }),

    // UC02 Catalog, Warehouses, 4-level Locations & Stocks
    getLookupDepartments: () => request('GET', '/catalog/departments'),
    getCategories: () => request('GET', '/catalog/categories'),
    createCategory: (body) => request('POST', '/catalog/categories', { body }),
    updateCategory: (body) => request('PUT', '/catalog/categories', { body }),
    deleteCategory: (ma) => request('DELETE', `/catalog/categories/${encodeURIComponent(ma)}`),

    getItems: (params) => request('GET', '/catalog/items', { params }),
    getItem: (ma) => request('GET', `/catalog/items/${encodeURIComponent(ma)}`),
    createItem: (body) => request('POST', '/catalog/items', { body }),
    updateItem: (ma, body) => request('PUT', `/catalog/items/${encodeURIComponent(ma)}`, { body }),
    updateItemStatus: (ma, body) => request('PATCH', `/catalog/items/${encodeURIComponent(ma)}/status`, { body }),

    getWarehouses: () => request('GET', '/catalog/warehouses'),
    createWarehouse: (body) => request('POST', '/catalog/warehouses', { body }),
    updateWarehouse: (maKho, body) => request('PUT', `/catalog/warehouses/${encodeURIComponent(maKho)}`, { body }),
    deleteWarehouse: (maKho) => request('DELETE', `/catalog/warehouses/${encodeURIComponent(maKho)}`),
    createLocation: (maKho, body) => request('POST', `/catalog/warehouses/${encodeURIComponent(maKho)}/locations`, { body }),
    updateLocation: (maKho, maViTri, body) => request('PUT', `/catalog/warehouses/${encodeURIComponent(maKho)}/locations/${encodeURIComponent(maViTri)}`, { body }),
    deleteLocation: (maKho, maViTri) => request('DELETE', `/catalog/warehouses/${encodeURIComponent(maKho)}/locations/${encodeURIComponent(maViTri)}`),
    getStocks: (params) => request('GET', '/catalog/stocks', { params }),
    updateStockThresholds: (body) => request('PUT', '/catalog/stocks/thresholds', { body }),

    // UC03 & UC04 Allocations
    getRequests: (params) => request('GET', '/allocations/requests', { params }),
    getRequest: (ma) => request('GET', `/allocations/requests/${encodeURIComponent(ma)}`),
    createRequest: (body) => request('POST', '/allocations/requests', { body }),
    updateRequest: (ma, body) => request('PUT', `/allocations/requests/${encodeURIComponent(ma)}`, { body }),
    submitRequest: (ma) => request('POST', `/allocations/requests/${encodeURIComponent(ma)}/submit`),
    cancelRequest: (ma) => request('POST', `/allocations/requests/${encodeURIComponent(ma)}/cancel`),
    getPendingApprovals: () => request('GET', '/allocations/approvals/pending'),
    decideRequest: (ma, body) => request('PUT', `/allocations/requests/${encodeURIComponent(ma)}/decision`, { body }),

    // UC05 Imports
    getImports: () => request('GET', '/warehouse/imports'),
    getImport: (ma) => request('GET', `/warehouse/imports/${encodeURIComponent(ma)}`),
    createImport: (body) => request('POST', '/warehouse/imports', { body }),

    // UC06 Exports & BBBG Handover
    getExports: () => request('GET', '/warehouse/exports'),
    getExport: (ma) => request('GET', `/warehouse/exports/${encodeURIComponent(ma)}`),
    createExport: (body) => request('POST', '/warehouse/exports', { body }),
    handoverExport: (ma) => request('POST', `/warehouse/exports/${encodeURIComponent(ma)}/handover`),
    cancelExport: (ma) => request('POST', `/warehouse/exports/${encodeURIComponent(ma)}/cancel`),

    // UC07 Audits & Reports
    getAudits: () => request('GET', '/inventory/audits'),
    getAudit: (ma, blind) => request('GET', `/inventory/audits/${encodeURIComponent(ma)}`, {
      params: blind ? { blind: 'true' } : undefined
    }),
    createAudit: (body) => request('POST', '/inventory/audits', { body }),
    startAudit: (ma) => request('POST', `/inventory/audits/${encodeURIComponent(ma)}/start`),
    updateAuditCounts: (ma, body) => request('PUT', `/inventory/audits/${encodeURIComponent(ma)}/counts`, { body }),
    updateAuditExplanations: (ma, body) => request('PATCH', `/inventory/audits/${encodeURIComponent(ma)}/explanations`, { body }),
    recountAudit: (ma) => request('POST', `/inventory/audits/${encodeURIComponent(ma)}/recount`),
    cancelAudit: (ma) => request('POST', `/inventory/audits/${encodeURIComponent(ma)}/cancel`),
    approveAudit: (ma) => request('PUT', `/inventory/audits/${encodeURIComponent(ma)}/approve`),
    exportAuditReport: (ma, format = 'xlsx') => downloadFile(`/inventory/audits/${encodeURIComponent(ma)}/export`, { format }, `kiem-ke-${ma}.${format}`),

    getXntReport: (params) => request('GET', '/reports/xnt', { params }),
    exportXntCsv: (params) => downloadCsv('/reports/xnt/export', Object.assign({ format: 'csv' }, params || {}), 'bao-cao-xnt.csv'),
    exportXntXlsx: (params) => downloadFile('/reports/xnt/export', Object.assign({ format: 'xlsx' }, params || {}), 'bao-cao-xnt.xlsx'),
    getStockCards: (params) => request('GET', '/reports/stock-cards', { params }),
    getLowStock: () => request('GET', '/reports/low-stock'),
    getAllocationsByDept: () => request('GET', '/reports/allocations-by-dept'),
    exportAllocationsByDept: (format = 'xlsx', maPhongBan = '') => downloadFile('/reports/allocations-by-dept/export', { format, maPhongBan }, `cap-phat-phong-ban.${format}`)
  };

  global.WmsApi = WmsApi;
})(window);
