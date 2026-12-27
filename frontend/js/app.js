(function (global) {
  'use strict';

  const Api = global.WmsApi;
  const Ui = global.WmsUi;
  const Core = global.WmsPagesCore;
  const Ops = global.WmsPagesOps;
  const E = Ui.escapeHtml;

  const state = {
    user: null,
    route: 'dashboard',
    pdaMode: false
  };

  const NAV_ITEMS = [
    { id: 'dashboard', section: 'Tổng quan', label: 'Tổng quan hệ thống', icon: 'dashboard', roles: null },
    { id: 'admin', section: 'Phân hệ 1 · Quản trị', label: 'Quản trị & RBAC (UC01)', icon: 'admin', roles: ['ROLE_ADMIN'] },
    { id: 'catalog', section: 'Phân hệ 2 · Danh mục', label: 'Danh mục & Tồn kho (UC02)', icon: 'catalog', roles: null },
    { id: 'requests', section: 'Phân hệ 3 · Cấp phát', label: 'Yêu cầu cấp phát (UC03)', icon: 'request', roles: ['ROLE_DEPT_STAFF', 'ROLE_WAREHOUSE_MGR'] },
    { id: 'approvals', section: 'Phân hệ 3 · Cấp phát', label: 'Phê duyệt yêu cầu (UC04)', icon: 'approval', roles: ['ROLE_WAREHOUSE_MGR'], badgeKey: 'pending' },
    { id: 'imports', section: 'Phân hệ 4 · Kho vận', label: 'Nhập kho & Điều chuyển (UC05)', icon: 'import', roles: ['ROLE_WAREHOUSE_STAFF', 'ROLE_WAREHOUSE_MGR'] },
    { id: 'exports', section: 'Phân hệ 4 · Kho vận', label: 'Xuất kho & BBBG (UC06)', icon: 'export', roles: ['ROLE_WAREHOUSE_STAFF', 'ROLE_WAREHOUSE_MGR', 'ROLE_DEPT_STAFF'] },
    { id: 'audits', section: 'Phân hệ 5 · Kiểm kê & BC', label: 'Kiểm kê kho (UC07)', icon: 'audit', roles: ['ROLE_WAREHOUSE_MGR', 'ROLE_WAREHOUSE_STAFF'] },
    { id: 'reports', section: 'Phân hệ 5 · Kiểm kê & BC', label: 'Báo cáo XNT & Thẻ kho', icon: 'report', roles: ['ROLE_WAREHOUSE_MGR', 'ROLE_WAREHOUSE_STAFF'] },
    { id: 'pda', section: 'Thiết bị di động', label: 'Chế độ PDA Barcode', icon: 'pda', roles: null }
  ];

  function canAccessNav(item, user) {
    if (!item.roles) return true;
    const roles = (user && user.roles) || [];
    return item.roles.some((r) => roles.includes(r));
  }

  function showLoginView(message) {
    state.user = null;
    document.getElementById('app-shell').classList.add('hidden');
    document.getElementById('login-view').classList.remove('hidden');
    const errEl = document.getElementById('login-error');
    if (message) {
      errEl.textContent = message;
      errEl.classList.remove('hidden');
    } else {
      errEl.classList.add('hidden');
      errEl.textContent = '';
    }
    checkHealth();
  }

  async function checkHealth() {
    const pill = document.getElementById('api-health-pill');
    const txt = document.getElementById('api-health-text');
    if (!pill || !txt) return;
    pill.className = 'health-pill health-checking';
    txt.textContent = 'Đang kiểm tra kết nối máy chủ API...';
    try {
      const res = await Api.health();
      pill.className = 'health-pill health-up';
      txt.textContent = `API ${res && res.status ? res.status : 'UP'} · DB ${res && res.db ? res.db : 'connected'} · v${(res && res.version) || '1.0.0'}`;
    } catch (_) {
      pill.className = 'health-pill health-down';
      txt.textContent = 'Không kết nối được /api/v1/health';
    }
  }

  function renderUserChrome() {
    const u = state.user;
    if (!u) return;
    const hoTen = u.hoTen || u.tenDangNhap;
    const initials = String(hoTen)
      .trim()
      .split(/\s+/)
      .slice(-2)
      .map((s) => s[0] || '')
      .join('')
      .toUpperCase() || 'NV';

    document.getElementById('user-avatar').textContent = initials;
    document.getElementById('user-fullname').textContent = hoTen;
    document.getElementById('user-role-label').textContent = (u.roles && u.roles[0]) ? Ui.statusLabel(u.roles[0]) : 'Nội bộ';
    document.getElementById('user-dd-name').textContent = hoTen;
    document.getElementById('user-dd-sub').textContent = `${u.tenDangNhap} · ${u.maNv || ''} ${u.maPhongBan ? `(${u.maPhongBan})` : ''}`;
    document.getElementById('user-dd-roles').innerHTML = (u.roles || []).map((r) => Ui.renderBadge(r)).join(' ');
  }

  function renderSidebar(pendingCount) {
    const nav = document.getElementById('sidebar-nav');
    const visible = NAV_ITEMS.filter((it) => canAccessNav(it, state.user));
    let lastSection = '';
    nav.innerHTML = visible.map((it) => {
      let header = '';
      if (it.section !== lastSection) {
        lastSection = it.section;
        header = `<div class="nav-section-label">${E(it.section)}</div>`;
      }
      const active = state.route === it.id ? 'active' : '';
      const badge = it.badgeKey === 'pending' && pendingCount > 0 ? `<span class="nav-item-badge">${pendingCount}</span>` : '';
      return `${header}<button type="button" class="nav-item ${active}" data-route="${it.id}">${Ui.icon(it.icon)}<span>${E(it.label)}</span>${badge}</button>`;
    }).join('');

    nav.querySelectorAll('.nav-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        navigate(btn.getAttribute('data-route'));
        closeMobileSidebar();
      });
    });
  }

  async function refreshNotifications() {
    if (!state.user) return;
    try {
      const summary = (await Api.dashboardSummary()) || {};
      const alerts = Ui.extractList(summary.canhBaoTonKho);
      const pending = Number(summary.yeuCauChoDuyet || 0);
      const total = alerts.length + (canAccessNav(NAV_ITEMS.find((i) => i.id === 'approvals'), state.user) ? pending : 0);

      const badge = document.getElementById('notification-badge');
      if (total > 0) {
        badge.textContent = total > 99 ? '99+' : String(total);
        badge.classList.remove('hidden');
      } else {
        badge.classList.add('hidden');
      }

      const listEl = document.getElementById('notification-list');
      const itemsHtml = [];
      if (pending > 0 && canAccessNav(NAV_ITEMS.find((i) => i.id === 'approvals'), state.user)) {
        itemsHtml.push(`
          <div class="notif-item" data-jump="approvals">
            <div class="fw-600 text-warning">${pending} yêu cầu cấp phát chờ phê duyệt</div>
            <div class="text-xs text-muted">Nhấn để mở hàng đợi UC04</div>
          </div>
        `);
      }
      alerts.forEach((a) => {
        itemsHtml.push(`
          <div class="notif-item" data-jump="catalog">
            <div class="fw-600 text-danger">Tồn thấp: ${E(a.maVt)} (${E(a.maKho)})</div>
            <div class="text-xs text-muted">${E(a.tenVt || '')} · Thực tế ${Ui.formatNumber(a.soLuongThucTe)} &le; Min ${Ui.formatNumber(a.nguongToiThieu)}</div>
          </div>
        `);
      });

      listEl.innerHTML = itemsHtml.length ? itemsHtml.join('') : '<div class="empty-mini">Không có cảnh báo mới</div>';
      listEl.querySelectorAll('[data-jump]').forEach((el) => {
        el.addEventListener('click', () => {
          document.getElementById('notification-popover').classList.add('hidden');
          navigate(el.getAttribute('data-jump'));
        });
      });

      renderSidebar(pending);
    } catch (_) {
      // Ignore notification poll errors silently
    }
  }

  function openChangePasswordModal(forced) {
    Ui.openModal({
      title: forced ? 'Bắt buộc đổi mật khẩu lần đầu (BR40)' : 'Đổi mật khẩu tài khoản',
      size: 'sm',
      locked: forced,
      bodyHtml: `
        <form id="cpw-form">
          ${forced ? '<div class="alert-inline alert-warning">Tài khoản mới cấp hoặc vừa đặt lại mật khẩu cần đổi mật khẩu mới trước khi thao tác.</div>' : ''}
          <div class="form-group">
            <label>Mật khẩu hiện tại *</label>
            <input name="matKhauCu" type="password" class="form-control" required placeholder="Nhập mật khẩu cũ">
          </div>
          <div class="form-group">
            <label>Mật khẩu mới (&ge; 6 ký tự) *</label>
            <input name="matKhauMoi" type="password" minlength="6" class="form-control" required placeholder="Nhập mật khẩu mới">
          </div>
          <div class="form-group">
            <label>Xác nhận mật khẩu mới *</label>
            <input name="xacNhan" type="password" minlength="6" class="form-control" required placeholder="Nhập lại mật khẩu mới">
          </div>
        </form>
      `,
      footerHtml: `
        ${forced ? '<button type="button" class="btn btn-outline text-danger" id="cpw-logout">Đăng xuất</button>' : '<button type="button" class="btn btn-outline" id="cpw-cancel">Hủy</button>'}
        <button type="button" class="btn btn-primary" id="cpw-save">Cập nhật mật khẩu</button>
      `,
      onMount: () => {
        const cancelBtn = document.getElementById('cpw-cancel');
        if (cancelBtn) cancelBtn.addEventListener('click', () => Ui.closeModal());
        const logoutBtn = document.getElementById('cpw-logout');
        if (logoutBtn) {
          logoutBtn.addEventListener('click', () => {
            Api.setToken('');
            Ui.closeModal(true);
            showLoginView('');
          });
        }

        document.getElementById('cpw-save').addEventListener('click', async () => {
          const form = document.getElementById('cpw-form');
          if (!form.reportValidity()) return;
          const oldPw = form.matKhauCu.value;
          const newPw = form.matKhauMoi.value;
          const confirmPw = form.xacNhan.value;
          if (newPw !== confirmPw) {
            Ui.toast('warning', 'Không khớp', 'Mật khẩu xác nhận không khớp');
            return;
          }
          if (newPw === oldPw) {
            Ui.toast('warning', 'Mật khẩu không hợp lệ', 'Mật khẩu mới phải khác mật khẩu hiện tại');
            return;
          }
          try {
            await Api.changePassword({ matKhauCu: oldPw, matKhauMoi: newPw });
            if (state.user) state.user.batBuocDoiMk = false;
            Ui.closeModal(true);
            Ui.toast('success', 'Đã đổi mật khẩu', 'Mật khẩu tài khoản đã được cập nhật');
            if (forced) {
              navigate(state.route || 'dashboard');
            }
          } catch (err) {
            Ui.toast('danger', 'Đổi mật khẩu thất bại', err.message);
          }
        });
      }
    });
  }

  async function navigate(routeId) {
    if (!state.user) return;
    if (state.user.batBuocDoiMk) {
      openChangePasswordModal(true);
      return;
    }
    let targetItem = NAV_ITEMS.find((i) => i.id === routeId);
    if (!targetItem || !canAccessNav(targetItem, state.user)) {
      targetItem = NAV_ITEMS[0];
    }
    state.route = targetItem.id;

    const shell = document.getElementById('app-shell');
    state.pdaMode = targetItem.id === 'pda';
    shell.classList.toggle('pda-mode', state.pdaMode);
    document.getElementById('pda-toggle-label').textContent = state.pdaMode ? 'Thoát PDA' : 'Chế độ PDA';

    document.getElementById('topbar-title').textContent = targetItem.label;
    document.getElementById('topbar-breadcrumb').textContent = `G8 WMS / ${targetItem.section}`;

    renderSidebar(0);
    refreshNotifications();

    const main = document.getElementById('main-content');
    const ctx = {
      user: state.user,
      navigate,
      refreshNotifications
    };

    try {
      switch (targetItem.id) {
        case 'dashboard': await Core.renderDashboard(main, ctx); break;
        case 'admin': await Core.renderAdmin(main, ctx); break;
        case 'catalog': await Core.renderCatalog(main, ctx); break;
        case 'requests': await Core.renderRequests(main, ctx); break;
        case 'approvals': await Core.renderApprovals(main, ctx); break;
        case 'imports': await Ops.renderImports(main, ctx); break;
        case 'exports': await Ops.renderExports(main, ctx); break;
        case 'audits': await Ops.renderAudits(main, ctx); break;
        case 'reports': await Ops.renderReports(main, ctx); break;
        case 'pda': await Ops.renderPdaMode(main, ctx); break;
        default: await Core.renderDashboard(main, ctx);
      }
    } catch (err) {
      main.innerHTML = `<div class="alert-inline alert-danger">${E(err.message)}</div>`;
    }
  }

  function enterApp(user) {
    state.user = user;
    document.getElementById('login-view').classList.add('hidden');
    document.getElementById('app-shell').classList.remove('hidden');
    renderUserChrome();
    if (user.batBuocDoiMk) {
      renderSidebar(0);
      document.getElementById('main-content').innerHTML = '<div class="alert-inline alert-warning">Vui lòng đổi mật khẩu lần đầu (BR40) để tiếp tục sử dụng hệ thống.</div>';
      openChangePasswordModal(true);
      return;
    }
    navigate('dashboard');
  }

  function closeMobileSidebar() {
    document.getElementById('sidebar').classList.remove('open');
    document.getElementById('sidebar-backdrop').classList.add('hidden');
  }

  function bindEvents() {
    Api.onUnauthorized(() => {
      if (state.user) {
        Ui.toast('warning', 'Phiên hết hạn', 'Vui lòng đăng nhập lại');
        showLoginView('Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.');
      }
    });

    // Login form
    document.getElementById('login-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('btn-login-submit');
      const errEl = document.getElementById('login-error');
      errEl.classList.add('hidden');
      btn.disabled = true;
      btn.textContent = 'Đang đăng nhập...';

      try {
        const res = await Api.login({
          tenDangNhap: document.getElementById('login-username').value.trim(),
          matKhau: document.getElementById('login-password').value
        });
        if (!res || !res.token) {
          throw new Error('Phản hồi đăng nhập không hợp lệ');
        }
        Api.setToken(res.token);
        Ui.toast('success', 'Đăng nhập thành công', `Chào mừng ${res.hoTen || res.tenDangNhap}`);
        enterApp(res);
      } catch (err) {
        errEl.textContent = err.message || 'Đăng nhập thất bại';
        errEl.classList.remove('hidden');
      } finally {
        btn.disabled = false;
        btn.textContent = 'Đăng nhập';
      }
    });

    // Toggle login password visibility
    document.getElementById('toggle-login-pw').addEventListener('click', () => {
      const pw = document.getElementById('login-password');
      const btn = document.getElementById('toggle-login-pw');
      if (pw.type === 'password') {
        pw.type = 'text';
        btn.textContent = 'Ẩn';
      } else {
        pw.type = 'password';
        btn.textContent = 'Hiện';
      }
    });

    // Demo quick-fill chips
    document.querySelectorAll('.demo-chip').forEach((chip) => {
      chip.addEventListener('click', () => {
        document.getElementById('login-username').value = chip.getAttribute('data-user');
        document.getElementById('login-password').value = chip.getAttribute('data-pass');
        document.getElementById('login-error').classList.add('hidden');
      });
    });

    // PDA toggle icon & click
    const pdaIconEl = document.getElementById('pda-toggle-icon');
    if (pdaIconEl) pdaIconEl.innerHTML = Ui.icon('pda');
    document.getElementById('btn-pda-toggle').addEventListener('click', () => {
      if (state.route === 'pda') navigate('dashboard');
      else navigate('pda');
    });

    // Sidebar mobile & desktop toggles
    document.getElementById('btn-sidebar-toggle').addEventListener('click', () => {
      const sb = document.getElementById('sidebar');
      const bd = document.getElementById('sidebar-backdrop');
      if (window.innerWidth <= 768) {
        sb.classList.toggle('open');
        bd.classList.toggle('hidden', !sb.classList.contains('open'));
      } else {
        sb.classList.toggle('sidebar-collapsed');
      }
    });
    document.getElementById('btn-sidebar-close').addEventListener('click', closeMobileSidebar);
    document.getElementById('sidebar-backdrop').addEventListener('click', closeMobileSidebar);

    // Notifications & User dropdowns
    document.getElementById('btn-notifications').addEventListener('click', (e) => {
      e.stopPropagation();
      document.getElementById('user-dropdown').classList.add('hidden');
      document.getElementById('notification-popover').classList.toggle('hidden');
    });
    document.getElementById('btn-refresh-notif').addEventListener('click', (e) => {
      e.stopPropagation();
      refreshNotifications();
    });

    document.getElementById('btn-user-menu').addEventListener('click', (e) => {
      e.stopPropagation();
      document.getElementById('notification-popover').classList.add('hidden');
      document.getElementById('user-dropdown').classList.toggle('hidden');
    });

    document.addEventListener('click', () => {
      document.getElementById('notification-popover').classList.add('hidden');
      document.getElementById('user-dropdown').classList.add('hidden');
    });

    document.getElementById('btn-open-change-pw').addEventListener('click', () => {
      document.getElementById('user-dropdown').classList.add('hidden');
      openChangePasswordModal(false);
    });

    document.getElementById('btn-logout').addEventListener('click', () => {
      Api.setToken('');
      document.getElementById('user-dropdown').classList.add('hidden');
      showLoginView('');
      Ui.toast('info', 'Đã đăng xuất', 'Hẹn gặp lại');
    });

    // Keyboard shortcuts
    document.addEventListener('keydown', (e) => {
      if (state.user && state.user.batBuocDoiMk) {
        return;
      }
      if (e.key === 'Escape') {
        Ui.closeModal();
        document.getElementById('notification-popover').classList.add('hidden');
        document.getElementById('user-dropdown').classList.add('hidden');
      } else if (e.altKey && (e.key === 'p' || e.key === 'P') && state.user) {
        e.preventDefault();
        if (state.route === 'pda') navigate('dashboard');
        else navigate('pda');
      } else if (e.key === '/' && state.user && !['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement.tagName)) {
        const search = document.querySelector('#main-content .search-input, #main-content input[type="text"]');
        if (search) {
          e.preventDefault();
          search.focus();
        }
      }
    });
  }

  async function boot() {
    bindEvents();
    const token = Api.getToken();
    if (!token) {
      showLoginView('');
      return;
    }
    try {
      const me = await Api.me();
      enterApp(me);
    } catch (_) {
      Api.setToken('');
      showLoginView('');
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})(window);
