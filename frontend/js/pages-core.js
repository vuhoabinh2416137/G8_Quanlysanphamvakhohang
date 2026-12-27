(function (global) {
  'use strict';

  const Api = global.WmsApi;
  const Ui = global.WmsUi;
  const E = Ui.escapeHtml;
  const A = Ui.escapeAttr;

  function hasRole(user, role) {
    return Boolean(user && Array.isArray(user.roles) && user.roles.includes(role));
  }

  function hasAnyRole(user, roles) {
    return Boolean(user && Array.isArray(user.roles) && roles.some((r) => user.roles.includes(r)));
  }

  // ==================== DASHBOARD ====================
  async function renderDashboard(container, ctx) {
    container.innerHTML = '<div class="card"><div class="card-body text-muted">Đang tải dữ liệu tổng quan...</div></div>';
    try {
      const summary = (await Api.dashboardSummary()) || {};
      const lowAlerts = Ui.extractList(summary.canhBaoTonKho);
      const activities = Ui.extractList(summary.hoatDongGanDay);

      const quickActions = [];
      if (hasRole(ctx.user, 'ROLE_DEPT_STAFF')) {
        quickActions.push('<button type="button" class="btn btn-primary btn-sm" data-nav="requests">Lập yêu cầu cấp phát</button>');
      }
      if (hasRole(ctx.user, 'ROLE_WAREHOUSE_MGR')) {
        quickActions.push('<button type="button" class="btn btn-navy btn-sm" data-nav="approvals">Hàng đợi phê duyệt</button>');
      }
      if (hasRole(ctx.user, 'ROLE_WAREHOUSE_STAFF')) {
        quickActions.push('<button type="button" class="btn btn-outline btn-sm" data-nav="imports">Nhập kho</button>');
        quickActions.push('<button type="button" class="btn btn-outline btn-sm" data-nav="exports">Xuất kho &amp; BBBG</button>');
      }

      container.innerHTML = `
        <div class="page-header">
          <div>
            <h1>Tổng quan Hệ thống G8 Internal WMS</h1>
            <p>Xin chào <strong>${E(ctx.user.hoTen || ctx.user.tenDangNhap)}</strong> — Theo dõi tồn kho, cấp phát &amp; kiểm toán thời gian thực.</p>
          </div>
          <div class="page-actions">${quickActions.join('')}</div>
        </div>

        <div class="kpi-grid">
          <div class="kpi-card">
            <div class="kpi-label">Tổng danh mục Vật tư</div>
            <div class="kpi-value">${Ui.formatNumber(summary.tongVatTu || 0)}</div>
            <div class="kpi-sub">Vật tư / Thiết bị nội bộ</div>
          </div>
          <div class="kpi-card kpi-success">
            <div class="kpi-label">Số lượng Kho nội bộ</div>
            <div class="kpi-value">${Ui.formatNumber(summary.tongKho || 0)}</div>
            <div class="kpi-sub">Kho trung tâm &amp; chi nhánh</div>
          </div>
          <div class="kpi-card kpi-warning">
            <div class="kpi-label">Yêu cầu chờ phê duyệt</div>
            <div class="kpi-value">${Ui.formatNumber(summary.yeuCauChoDuyet || 0)}</div>
            <div class="kpi-sub">Trạng thái CHO_DUYET</div>
          </div>
          <div class="kpi-card kpi-danger">
            <div class="kpi-label">Cảnh báo tồn thấp (Min)</div>
            <div class="kpi-value">${Ui.formatNumber(summary.soCanhBaoTonThap != null ? summary.soCanhBaoTonThap : lowAlerts.length)}</div>
            <div class="kpi-sub">Nguồn: <code>v_canh_bao_ton_kho</code></div>
          </div>
        </div>

        <div class="grid-2">
          <div class="card">
            <div class="card-header">
              <h2 class="card-title">Cảnh báo Tồn kho dưới ngưỡng Min</h2>
              <button type="button" class="btn btn-outline btn-sm" data-nav="catalog">Xem tồn kho</button>
            </div>
            <div class="table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>Kho</th>
                    <th>Mã VT</th>
                    <th>Tên vật tư</th>
                    <th class="text-right">Thực tế</th>
                    <th class="text-right">Ngưỡng Min</th>
                  </tr>
                </thead>
                <tbody>
                  ${lowAlerts.length === 0 ? '<tr><td colspan="5" class="empty-mini">Không có vật tư dưới ngưỡng tối thiểu</td></tr>' : lowAlerts.map((a) => `
                    <tr class="row-danger">
                      <td class="mono">${E(a.maKho)}</td>
                      <td class="mono fw-600">${E(a.maVt)}</td>
                      <td>${E(a.tenVt || a.maVt)}</td>
                      <td class="text-right fw-700 text-danger">${Ui.formatNumber(a.soLuongThucTe)}</td>
                      <td class="text-right">${Ui.formatNumber(a.nguongToiThieu)}</td>
                    </tr>
                  `).join('')}
                </tbody>
              </table>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2 class="card-title">${hasRole(ctx.user, 'ROLE_ADMIN') ? 'Nhật ký hoạt động gần đây' : 'Phân quyền truy cập hệ thống'}</h2>
              ${hasRole(ctx.user, 'ROLE_ADMIN') ? '<button type="button" class="btn btn-outline btn-sm" data-nav="admin">Nhật ký đầy đủ</button>' : ''}
            </div>
            <div class="card-body">
              ${!hasRole(ctx.user, 'ROLE_ADMIN')
                ? '<div class="empty-mini">Nhật ký kiểm toán (<code>PERM_AUDIT_VIEW</code>) chỉ hiển thị cho vai trò <code>ROLE_ADMIN</code> theo nguyên tắc đặc quyền tối thiểu (BR02).</div>'
                : (activities.length === 0 ? '<div class="empty-mini">Chưa có hoạt động được ghi nhận</div>' : `
                <div class="timeline">
                  ${activities.slice(0, 8).map((log) => `
                    <div class="timeline-item">
                      <div class="timeline-title">${E(log.hanhDong)} · <span class="mono">${E(log.tenDangNhap || 'system')}</span></div>
                      <div class="timeline-meta">${E(log.doiTuong || '')} · ${Ui.formatDateTime(log.thoiDiem)}</div>
                    </div>
                  `).join('')}
                </div>
              `)}
            </div>
          </div>
        </div>
      `;

      container.querySelectorAll('[data-nav]').forEach((btn) => {
        btn.addEventListener('click', () => ctx.navigate(btn.getAttribute('data-nav')));
      });
    } catch (err) {
      container.innerHTML = `<div class="alert-inline alert-danger">${E(err.message)}</div>`;
    }
  }

  // ==================== UC01: ADMIN & RBAC ====================
  let adminTab = 'departments';

  async function renderAdmin(container, ctx) {
    if (!hasRole(ctx.user, 'ROLE_ADMIN')) {
      container.innerHTML = '<div class="alert-inline alert-danger">Phân hệ UC01 yêu cầu quyền ROLE_ADMIN.</div>';
      return;
    }

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>UC01 — Quản trị Hệ thống &amp; Phân quyền RBAC</h1>
          <p>Quản lý Phòng ban, Nhân sự, Tài khoản, Ma trận 4 vai trò và Nhật ký kiểm toán an toàn.</p>
        </div>
      </div>
      <div class="tabs-bar" id="admin-tabs">
        <button type="button" class="tab-btn ${adminTab === 'departments' ? 'active' : ''}" data-tab="departments">Phòng ban &amp; Hạn mức</button>
        <button type="button" class="tab-btn ${adminTab === 'employees' ? 'active' : ''}" data-tab="employees">Nhân viên</button>
        <button type="button" class="tab-btn ${adminTab === 'users' ? 'active' : ''}" data-tab="users">Tài khoản &amp; RBAC</button>
        <button type="button" class="tab-btn ${adminTab === 'audit' ? 'active' : ''}" data-tab="audit">Nhật ký kiểm toán</button>
      </div>
      <div id="admin-tab-content"></div>
    `;

    container.querySelectorAll('#admin-tabs .tab-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        adminTab = btn.getAttribute('data-tab');
        renderAdmin(container, ctx);
      });
    });

    const target = document.getElementById('admin-tab-content');
    if (adminTab === 'departments') await renderAdminDepartments(target);
    else if (adminTab === 'employees') await renderAdminEmployees(target);
    else if (adminTab === 'users') await renderAdminUsers(target);
    else await renderAdminAuditLogs(target);
  }

  async function renderAdminDepartments(target) {
    const depts = Ui.extractList(await Api.getDepartments());
    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Danh sách Phòng ban nội bộ (${depts.length})</h2>
          <button type="button" class="btn btn-primary btn-sm" id="btn-add-dept">${Ui.icon('plus')} Thêm phòng ban</button>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã PB</th>
                <th>Tên phòng ban</th>
                <th>Điện thoại</th>
                <th>Địa điểm</th>
                <th class="text-right">Hạn mức kỳ</th>
                <th>Trạng thái</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              ${depts.length === 0 ? '<tr><td colspan="7" class="empty-mini">Chưa có phòng ban</td></tr>' : depts.map((d) => `
                <tr>
                  <td class="mono fw-600">${E(d.maPhongBan)}</td>
                  <td>${E(d.tenPhongBan)}</td>
                  <td>${E(d.dienThoai || '—')}</td>
                  <td>${E(d.diaDiem || '—')}</td>
                  <td class="text-right mono">${Ui.formatCurrency(d.hanMucKy)}</td>
                  <td>${Ui.renderBadge(d.trangThai)}</td>
                  <td class="text-right">
                    <button type="button" class="btn btn-outline btn-sm btn-edit-dept" data-id="${A(d.maPhongBan)}">Sửa</button>
                    <button type="button" class="btn btn-outline btn-sm text-danger btn-del-dept" data-id="${A(d.maPhongBan)}">Xóa</button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    function openDeptModal(existing) {
      const isEdit = Boolean(existing);
      Ui.openModal({
        title: isEdit ? `Cập nhật Phòng ban ${existing.maPhongBan}` : 'Thêm Phòng ban mới',
        bodyHtml: `
          <form id="dept-form">
            <div class="form-grid-2">
              <div class="form-group">
                <label>Mã phòng ban *</label>
                <input name="maPhongBan" class="form-control" value="${A(existing ? existing.maPhongBan : '')}" ${isEdit ? 'readonly' : 'required'} placeholder="VD: PB-CNTT">
              </div>
              <div class="form-group">
                <label>Tên phòng ban *</label>
                <input name="tenPhongBan" class="form-control" value="${A(existing ? existing.tenPhongBan : '')}" required>
              </div>
            </div>
            <div class="form-grid-2">
              <div class="form-group">
                <label>Điện thoại</label>
                <input name="dienThoai" class="form-control" value="${A(existing ? existing.dienThoai : '')}">
              </div>
              <div class="form-group">
                <label>Hạn mức kỳ (VNĐ) *</label>
                <input name="hanMucKy" type="number" min="0" step="10000" class="form-control" value="${A(existing ? existing.hanMucKy : 10000000)}" required>
              </div>
            </div>
            <div class="form-grid-2">
              <div class="form-group">
                <label>Địa điểm</label>
                <input name="diaDiem" class="form-control" value="${A(existing ? existing.diaDiem : '')}">
              </div>
              <div class="form-group">
                <label>Trạng thái</label>
                <select name="trangThai" class="form-control">
                  <option value="HOAT_DONG" ${!existing || existing.trangThai === 'HOAT_DONG' ? 'selected' : ''}>Hoạt động</option>
                  <option value="NGUNG_HOAT_DONG" ${existing && existing.trangThai === 'NGUNG_HOAT_DONG' ? 'selected' : ''}>Ngừng hoạt động</option>
                </select>
              </div>
            </div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="dept-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="dept-save">Lưu thông tin</button>
        `,
        onMount: () => {
          document.getElementById('dept-cancel').addEventListener('click', () => Ui.closeModal());
          document.getElementById('dept-save').addEventListener('click', async () => {
            const form = document.getElementById('dept-form');
            if (!form.reportValidity()) return;
            const fd = new FormData(form);
            const body = {
              maPhongBan: String(fd.get('maPhongBan') || '').trim(),
              tenPhongBan: String(fd.get('tenPhongBan') || '').trim(),
              dienThoai: String(fd.get('dienThoai') || '').trim(),
              diaDiem: String(fd.get('diaDiem') || '').trim(),
              hanMucKy: Number(fd.get('hanMucKy') || 0),
              trangThai: String(fd.get('trangThai') || 'HOAT_DONG')
            };
            try {
              if (isEdit) await Api.updateDepartment(existing.maPhongBan, body);
              else await Api.createDepartment(body);
              Ui.closeModal(true);
              Ui.toast('success', 'Thành công', isEdit ? 'Đã cập nhật phòng ban' : 'Đã tạo phòng ban mới');
              await renderAdminDepartments(target);
            } catch (err) {
              Ui.toast('danger', 'Không thể lưu phòng ban', err.message);
            }
          });
        }
      });
    }

    document.getElementById('btn-add-dept').addEventListener('click', () => openDeptModal(null));
    target.querySelectorAll('.btn-edit-dept').forEach((btn) => {
      btn.addEventListener('click', () => {
        const d = depts.find((x) => x.maPhongBan === btn.getAttribute('data-id'));
        if (d) openDeptModal(d);
      });
    });
    target.querySelectorAll('.btn-del-dept').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        const ok = await Ui.confirmDialog({
          title: 'Xóa phòng ban',
          message: `Bạn có chắc muốn xóa phòng ban ${ma}? (Nếu đã có nhân viên hoặc yêu cầu sẽ bị chặn theo BR31)`,
          confirmText: 'Xóa phòng ban',
          danger: true
        });
        if (!ok) return;
        try {
          await Api.deleteDepartment(ma);
          Ui.toast('success', 'Đã xóa', `Đã xóa phòng ban ${ma}`);
          await renderAdminDepartments(target);
        } catch (err) {
          Ui.toast('danger', 'Bị từ chối (BR31)', err.message);
        }
      });
    });
  }

  async function renderAdminEmployees(target) {
    const [emps, depts] = await Promise.all([
      Api.getEmployees().then(Ui.extractList),
      Api.getDepartments().then(Ui.extractList)
    ]);

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Danh sách Nhân viên cơ quan (${emps.length})</h2>
          <button type="button" class="btn btn-primary btn-sm" id="btn-add-emp">${Ui.icon('plus')} Thêm nhân viên</button>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã NV</th>
                <th>Họ tên</th>
                <th>CCCD</th>
                <th>Email</th>
                <th>Điện thoại</th>
                <th>Chức vụ</th>
                <th>Phòng ban</th>
                <th>Trạng thái</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              ${emps.length === 0 ? '<tr><td colspan="9" class="empty-mini">Chưa có nhân viên</td></tr>' : emps.map((e) => `
                <tr>
                  <td class="mono fw-600">${E(e.maNv)}</td>
                  <td class="fw-600">${E(e.hoTen)}</td>
                  <td class="mono">${E(e.cccd)}</td>
                  <td>${E(e.email)}</td>
                  <td>${E(e.dienThoai)}</td>
                  <td>${E(e.chucVu || '—')}</td>
                  <td class="mono">${E(e.maPhongBan || '—')}</td>
                  <td>${Ui.renderBadge(e.trangThai)}</td>
                  <td class="text-right">
                    <button type="button" class="btn btn-outline btn-sm btn-edit-emp" data-id="${A(e.maNv)}">Sửa</button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    function openEmpModal(existing) {
      const isEdit = Boolean(existing);
      Ui.openModal({
        title: isEdit ? `Cập nhật Nhân viên ${existing.maNv}` : 'Thêm Nhân viên mới',
        bodyHtml: `
          <form id="emp-form">
            <div class="form-grid-2">
              <div class="form-group">
                <label>Mã nhân viên *</label>
                <input name="maNv" class="form-control" value="${A(existing ? existing.maNv : '')}" ${isEdit ? 'readonly' : 'required'} placeholder="VD: NV008">
              </div>
              <div class="form-group">
                <label>Họ và tên *</label>
                <input name="hoTen" class="form-control" value="${A(existing ? existing.hoTen : '')}" required>
              </div>
            </div>
            <div class="form-grid-2">
              <div class="form-group">
                <label>CCCD (duy nhất BR39) *</label>
                <input name="cccd" class="form-control" value="${A(existing ? existing.cccd : '')}" required>
              </div>
              <div class="form-group">
                <label>Email (duy nhất BR39) *</label>
                <input name="email" type="email" class="form-control" value="${A(existing ? existing.email : '')}" required>
              </div>
            </div>
            <div class="form-grid-2">
              <div class="form-group">
                <label>Điện thoại *</label>
                <input name="dienThoai" class="form-control" value="${A(existing ? existing.dienThoai : '')}" required>
              </div>
              <div class="form-group">
                <label>Chức vụ</label>
                <input name="chucVu" class="form-control" value="${A(existing ? existing.chucVu : '')}">
              </div>
            </div>
            <div class="form-grid-2">
              <div class="form-group">
                <label>Phòng ban *</label>
                <select name="maPhongBan" class="form-control" required>
                  ${depts.map((d) => `<option value="${A(d.maPhongBan)}" ${existing && existing.maPhongBan === d.maPhongBan ? 'selected' : ''}>${E(d.maPhongBan)} - ${E(d.tenPhongBan)}</option>`).join('')}
                </select>
              </div>
              <div class="form-group">
                <label>Trạng thái</label>
                <select name="trangThai" class="form-control">
                  <option value="DANG_LAM_VIEC" ${!existing || existing.trangThai === 'DANG_LAM_VIEC' ? 'selected' : ''}>Đang làm việc</option>
                  <option value="TAM_NGHI" ${existing && existing.trangThai === 'TAM_NGHI' ? 'selected' : ''}>Tạm nghỉ</option>
                  <option value="NGHI_VIEC" ${existing && existing.trangThai === 'NGHI_VIEC' ? 'selected' : ''}>Nghỉ việc</option>
                </select>
              </div>
            </div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="emp-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="emp-save">Lưu nhân viên</button>
        `,
        onMount: () => {
          document.getElementById('emp-cancel').addEventListener('click', () => Ui.closeModal());
          document.getElementById('emp-save').addEventListener('click', async () => {
            const form = document.getElementById('emp-form');
            if (!form.reportValidity()) return;
            const fd = new FormData(form);
            const body = Object.fromEntries(fd.entries());
            try {
              if (isEdit) await Api.updateEmployee(existing.maNv, body);
              else await Api.createEmployee(body);
              Ui.closeModal(true);
              Ui.toast('success', 'Thành công', isEdit ? 'Đã cập nhật nhân viên' : 'Đã thêm nhân viên mới');
              await renderAdminEmployees(target);
            } catch (err) {
              Ui.toast('danger', 'Lỗi dữ liệu nhân viên', err.message);
            }
          });
        }
      });
    }

    document.getElementById('btn-add-emp').addEventListener('click', () => openEmpModal(null));
    target.querySelectorAll('.btn-edit-emp').forEach((btn) => {
      btn.addEventListener('click', () => {
        const e = emps.find((x) => x.maNv === btn.getAttribute('data-id'));
        if (e) openEmpModal(e);
      });
    });
  }

  async function renderAdminUsers(target) {
    const [users, roles, emps, allPerms] = await Promise.all([
      Api.getUsers().then(Ui.extractList),
      Api.getRoles().then(Ui.extractList),
      Api.getEmployees().then(Ui.extractList),
      Api.getPermissions().then(Ui.extractList).catch(() => [])
    ]);

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Quản lý Tài khoản &amp; Phân quyền RBAC (${users.length})</h2>
          <button type="button" class="btn btn-primary btn-sm" id="btn-add-user">${Ui.icon('plus')} Cấp tài khoản</button>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Tên đăng nhập</th>
                <th>Mã NV / Họ tên</th>
                <th>Vai trò RBAC</th>
                <th class="text-center">Số lần sai</th>
                <th>Đổi MK lần đầu</th>
                <th>Trạng thái</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              ${users.length === 0 ? '<tr><td colspan="7" class="empty-mini">Chưa có tài khoản</td></tr>' : users.map((u) => {
                const emp = emps.find((e) => e.maNv === u.maNv);
                const roleList = Array.isArray(u.roles) ? u.roles : [];
                return `
                  <tr>
                    <td class="mono fw-600">${E(u.tenDangNhap)}</td>
                    <td><span class="mono">${E(u.maNv)}</span>${emp ? ` · ${E(emp.hoTen)}` : (u.hoTen ? ` · ${E(u.hoTen)}` : '')}</td>
                    <td>${roleList.map((r) => Ui.renderBadge(r)).join(' ') || '<span class="text-muted">Chưa gán</span>'}</td>
                    <td class="text-center mono">${Ui.formatNumber(u.soLanSai || 0)}</td>
                    <td>${u.batBuocDoiMk ? '<span class="badge badge-warning">Bắt buộc</span>' : '<span class="badge badge-neutral">Không</span>'}</td>
                    <td>${Ui.renderBadge(u.trangThai)}</td>
                    <td class="text-right">
                      <button type="button" class="btn btn-outline btn-sm btn-user-roles" data-user="${A(u.tenDangNhap)}">Vai trò</button>
                      <button type="button" class="btn btn-outline btn-sm btn-user-status" data-user="${A(u.tenDangNhap)}">${u.trangThai === 'BI_KHOA' ? 'Mở khóa' : 'Trạng thái'}</button>
                      <button type="button" class="btn btn-outline btn-sm btn-user-reset" data-user="${A(u.tenDangNhap)}">Đặt lại MK</button>
                    </td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Ma trận Vai trò — Quyền chi tiết (RBAC)</h2>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã vai trò</th>
                <th>Tên vai trò</th>
                <th>Mô tả</th>
                <th>Danh sách Quyền được gán</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              ${roles.map((r) => {
                const perms = Array.isArray(r.permissions) ? r.permissions : [];
                return `
                  <tr>
                    <td>${Ui.renderBadge(r.maVaiTro)}</td>
                    <td class="fw-600">${E(r.tenVaiTro)}</td>
                    <td class="text-sm text-muted">${E(r.moTa || '')}</td>
                    <td>${perms.map((p) => `<span class="shelf-pill">${E(typeof p === 'string' ? p : p.maQuyen)}</span>`).join('') || '—'}</td>
                    <td class="text-right">
                      <button type="button" class="btn btn-outline btn-sm btn-role-perms" data-role="${A(r.maVaiTro)}">Sửa quyền</button>
                    </td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    document.getElementById('btn-add-user').addEventListener('click', () => {
      const assignedMvs = new Set(users.map((u) => u.maNv));
      const availableEmps = emps.filter((e) => !assignedMvs.has(e.maNv));
      Ui.openModal({
        title: 'Cấp Tài khoản hệ thống mới',
        bodyHtml: `
          <form id="user-create-form">
            <div class="form-grid-2">
              <div class="form-group">
                <label>Tên đăng nhập *</label>
                <input name="tenDangNhap" class="form-control" required placeholder="VD: minhtq.kho">
              </div>
              <div class="form-group">
                <label>Mật khẩu khởi tạo *</label>
                <input name="matKhau" type="password" class="form-control" value="Wms@2026" required>
              </div>
            </div>
            <div class="form-group">
              <label>Nhân viên sở hữu *</label>
              <select name="maNv" class="form-control" required>
                ${(availableEmps.length ? availableEmps : emps).map((e) => `<option value="${A(e.maNv)}">${E(e.maNv)} - ${E(e.hoTen)}</option>`).join('')}
              </select>
            </div>
            <div class="form-group">
              <label>Gán vai trò RBAC *</label>
              <div class="flex flex-wrap gap-8">
                ${roles.map((r) => `
                  <label class="flex items-center gap-8" style="font-weight:400;border:1px solid var(--border);padding:6px 10px;border-radius:6px;cursor:pointer">
                    <input type="checkbox" name="roles" value="${A(r.maVaiTro)}"> ${E(r.tenVaiTro)} (${E(r.maVaiTro)})
                  </label>
                `).join('')}
              </div>
            </div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="uc-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="uc-save">Tạo tài khoản</button>
        `,
        onMount: () => {
          document.getElementById('uc-cancel').addEventListener('click', () => Ui.closeModal());
          document.getElementById('uc-save').addEventListener('click', async () => {
            const form = document.getElementById('user-create-form');
            if (!form.reportValidity()) return;
            const fd = new FormData(form);
            const selectedRoles = Array.from(form.querySelectorAll('input[name="roles"]:checked')).map((el) => el.value);
            if (selectedRoles.length === 0) {
              Ui.toast('warning', 'Thiếu vai trò', 'Vui lòng chọn ít nhất 1 vai trò RBAC');
              return;
            }
            try {
              await Api.createUser({
                tenDangNhap: String(fd.get('tenDangNhap') || '').trim(),
                matKhau: String(fd.get('matKhau') || ''),
                maNv: String(fd.get('maNv') || ''),
                roles: selectedRoles
              });
              Ui.closeModal(true);
              Ui.toast('success', 'Thành công', 'Đã tạo tài khoản (yêu cầu đổi mật khẩu lần đầu)');
              await renderAdminUsers(target);
            } catch (err) {
              Ui.toast('danger', 'Không thể tạo tài khoản', err.message);
            }
          });
        }
      });
    });

    target.querySelectorAll('.btn-user-roles').forEach((btn) => {
      btn.addEventListener('click', () => {
        const username = btn.getAttribute('data-user');
        const u = users.find((x) => x.tenDangNhap === username);
        const curRoles = new Set(u && u.roles ? u.roles : []);
        Ui.openModal({
          title: `Phân quyền vai trò: ${username}`,
          size: 'sm',
          bodyHtml: `
            <form id="ur-form">
              ${roles.map((r) => `
                <label class="flex items-center gap-8 mb-8" style="cursor:pointer">
                  <input type="checkbox" name="roles" value="${A(r.maVaiTro)}" ${curRoles.has(r.maVaiTro) ? 'checked' : ''}>
                  <span><strong>${E(r.tenVaiTro)}</strong> <span class="mono text-xs text-muted">(${E(r.maVaiTro)})</span></span>
                </label>
              `).join('')}
            </form>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="ur-cancel">Hủy</button>
            <button type="button" class="btn btn-primary" id="ur-save">Cập nhật vai trò</button>
          `,
          onMount: () => {
            document.getElementById('ur-cancel').addEventListener('click', () => Ui.closeModal());
            document.getElementById('ur-save').addEventListener('click', async () => {
              const selected = Array.from(document.querySelectorAll('#ur-form input[name="roles"]:checked')).map((el) => el.value);
              if (selected.length === 0) {
                Ui.toast('warning', 'Thiếu vai trò', 'Phải chọn ít nhất 1 vai trò');
                return;
              }
              try {
                await Api.updateUserRoles(username, { roles: selected });
                Ui.closeModal(true);
                Ui.toast('success', 'Thành công', `Đã cập nhật vai trò cho ${username}`);
                await renderAdminUsers(target);
              } catch (err) {
                Ui.toast('danger', 'Lỗi cập nhật vai trò', err.message);
              }
            });
          }
        });
      });
    });

    target.querySelectorAll('.btn-user-status').forEach((btn) => {
      btn.addEventListener('click', () => {
        const username = btn.getAttribute('data-user');
        const u = users.find((x) => x.tenDangNhap === username);
        Ui.openModal({
          title: `Cập nhật trạng thái tài khoản: ${username}`,
          size: 'sm',
          bodyHtml: `
            <div class="form-group">
              <label>Trạng thái mới</label>
              <select id="us-status" class="form-control">
                <option value="HOAT_DONG" ${u && u.trangThai === 'HOAT_DONG' ? 'selected' : ''}>HOAT_DONG (Hoạt động / Mở khóa)</option>
                <option value="BI_KHOA" ${u && u.trangThai === 'BI_KHOA' ? 'selected' : ''}>BI_KHOA (Khóa tài khoản)</option>
                <option value="NGUNG_HOAT_DONG" ${u && u.trangThai === 'NGUNG_HOAT_DONG' ? 'selected' : ''}>NGUNG_HOAT_DONG (Ngừng hoạt động)</option>
              </select>
            </div>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="us-cancel">Hủy</button>
            <button type="button" class="btn btn-primary" id="us-save">Áp dụng</button>
          `,
          onMount: () => {
            document.getElementById('us-cancel').addEventListener('click', () => Ui.closeModal());
            document.getElementById('us-save').addEventListener('click', async () => {
              const trangThai = document.getElementById('us-status').value;
              try {
                await Api.updateUserStatus(username, { trangThai });
                Ui.closeModal(true);
                Ui.toast('success', 'Đã cập nhật', `Tài khoản ${username} -> ${trangThai}`);
                await renderAdminUsers(target);
              } catch (err) {
                Ui.toast('danger', 'Lỗi', err.message);
              }
            });
          }
        });
      });
    });

    target.querySelectorAll('.btn-user-reset').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const username = btn.getAttribute('data-user');
        const ok = await Ui.confirmDialog({
          title: 'Đặt lại mật khẩu',
          message: `Đặt lại mật khẩu tạm thời cho tài khoản ${username} về Wms@2026 và bật cờ bắt buộc đổi mật khẩu?`,
          confirmText: 'Đặt lại MK'
        });
        if (!ok) return;
        try {
          await Api.resetUserPassword(username, { matKhauMoi: 'Wms@2026' });
          Ui.toast('success', 'Đã đặt lại MK', `Mật khẩu tạm của ${username}: Wms@2026`);
          await renderAdminUsers(target);
        } catch (err) {
          Ui.toast('danger', 'Lỗi đặt lại MK', err.message);
        }
      });
    });

    target.querySelectorAll('.btn-role-perms').forEach((btn) => {
      btn.addEventListener('click', () => {
        const maVaiTro = btn.getAttribute('data-role');
        const role = roles.find((r) => r.maVaiTro === maVaiTro);
        const current = new Set(((role && role.permissions) || []).map((p) => (typeof p === 'string' ? p : p.maQuyen)));
        Ui.openModal({
          title: `Ma trận quyền RBAC — ${maVaiTro}`,
          bodyHtml: `
            <form id="rp-form">
              <div class="grid-2" style="gap:8px">
                ${allPerms.map((p) => `
                  <label class="flex items-center gap-8" style="border:1px solid var(--border);padding:8px 10px;border-radius:6px;cursor:pointer">
                    <input type="checkbox" name="permissions" value="${A(p.maQuyen)}" ${current.has(p.maQuyen) ? 'checked' : ''}>
                    <span><strong class="mono text-xs">${E(p.maQuyen)}</strong><br><span class="text-xs text-muted">${E(p.tenQuyen)}</span></span>
                  </label>
                `).join('')}
              </div>
            </form>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="rp-cancel">Hủy</button>
            <button type="button" class="btn btn-primary" id="rp-save">Lưu ma trận quyền</button>
          `,
          onMount: () => {
            document.getElementById('rp-cancel').addEventListener('click', () => Ui.closeModal());
            document.getElementById('rp-save').addEventListener('click', async () => {
              const selected = Array.from(document.querySelectorAll('#rp-form input[name="permissions"]:checked')).map((el) => el.value);
              try {
                await Api.updateRolePermissions(maVaiTro, { permissions: selected });
                Ui.closeModal(true);
                Ui.toast('success', 'Đã cập nhật', `Đã lưu ${selected.length} quyền cho ${maVaiTro}`);
                await renderAdminUsers(target);
              } catch (err) {
                Ui.toast('danger', 'Lỗi cập nhật quyền', err.message);
              }
            });
          }
        });
      });
    });
  }

  async function renderAdminAuditLogs(target, filters = {}) {
    const logs = Ui.extractList(await Api.getAuditLogs({
      tenDangNhap: filters.tenDangNhap || '',
      hanhDong: filters.hanhDong || '',
      limit: filters.limit || 50
    }));

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Nhật ký kiểm toán an toàn (Audit Logs)</h2>
        </div>
        <div class="card-body">
          <form id="audit-filter-form" class="filter-bar">
            <input name="tenDangNhap" class="form-control" value="${A(filters.tenDangNhap || '')}" placeholder="Lọc tài khoản...">
            <input name="hanhDong" class="form-control" value="${A(filters.hanhDong || '')}" placeholder="Lọc hành động...">
            <select name="limit" class="form-control">
              <option value="25" ${String(filters.limit) === '25' ? 'selected' : ''}>25 dòng</option>
              <option value="50" ${!filters.limit || String(filters.limit) === '50' ? 'selected' : ''}>50 dòng</option>
              <option value="100" ${String(filters.limit) === '100' ? 'selected' : ''}>100 dòng</option>
            </select>
            <button type="submit" class="btn btn-primary btn-sm">Lọc nhật ký</button>
          </form>
          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Mã tham chiếu</th>
                  <th>Thời điểm</th>
                  <th>Tài khoản</th>
                  <th>Hành động</th>
                  <th>Đối tượng tác động</th>
                  <th>Địa chỉ IP</th>
                </tr>
              </thead>
              <tbody>
                ${logs.length === 0 ? '<tr><td colspan="6" class="empty-mini">Không tìm thấy bản ghi kiểm toán</td></tr>' : logs.map((l) => `
                  <tr>
                    <td class="mono">${E(l.maThamChieu || `LOG-${l.maLog}`)}</td>
                    <td class="text-sm">${Ui.formatDateTime(l.thoiDiem)}</td>
                    <td class="mono fw-600">${E(l.tenDangNhap || '—')}</td>
                    <td><span class="badge badge-navy">${E(l.hanhDong)}</span></td>
                    <td class="text-sm">${E(l.doiTuong || '—')}</td>
                    <td class="mono text-xs">${E(l.diaChiIp || '—')}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    document.getElementById('audit-filter-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      await renderAdminAuditLogs(target, Object.fromEntries(fd.entries()));
    });
  }

  // ==================== UC02: CATALOG, ITEMS, WAREHOUSES, STOCKS ====================
  let catalogTab = 'items';
  let catalogFilters = { q: '', maDanhMuc: '', trangThai: '', maKho: '' };
  let stockFilters = { maKho: '', lowOnly: false };

  async function renderCatalog(container, ctx) {
    const canWrite = hasRole(ctx.user, 'ROLE_WAREHOUSE_MGR');
    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>UC02 — Danh mục, Vật tư, Kho &amp; Định mức Tồn</h1>
          <p>Quản lý cây danh mục, hồ sơ <code>vat_tu</code>, vị trí kệ 4 tầng và ngưỡng tồn Min/Max.</p>
        </div>
      </div>
      <div class="tabs-bar" id="catalog-tabs">
        <button type="button" class="tab-btn ${catalogTab === 'items' ? 'active' : ''}" data-tab="items">Hồ sơ Vật tư</button>
        <button type="button" class="tab-btn ${catalogTab === 'categories' ? 'active' : ''}" data-tab="categories">Cây Danh mục</button>
        <button type="button" class="tab-btn ${catalogTab === 'warehouses' ? 'active' : ''}" data-tab="warehouses">Kho &amp; Vị trí 4 tầng</button>
        <button type="button" class="tab-btn ${catalogTab === 'stocks' ? 'active' : ''}" data-tab="stocks">Tồn kho &amp; Ngưỡng Min/Max</button>
      </div>
      <div id="catalog-tab-content"></div>
    `;

    container.querySelectorAll('#catalog-tabs .tab-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        catalogTab = btn.getAttribute('data-tab');
        renderCatalog(container, ctx);
      });
    });

    const target = document.getElementById('catalog-tab-content');
    if (catalogTab === 'items') await renderCatalogItems(target, canWrite);
    else if (catalogTab === 'categories') await renderCatalogCategories(target, canWrite);
    else if (catalogTab === 'warehouses') await renderCatalogWarehouses(target, canWrite);
    else await renderCatalogStocks(target, canWrite);
  }

  async function renderCatalogItems(target, canWrite) {
    const [items, cats, warehouses] = await Promise.all([
      Api.getItems(catalogFilters).then(Ui.extractList),
      Api.getCategories().then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList)
    ]);

    const catMap = new Map(cats.map((c) => [c.maDanhMuc, c.tenDanhMuc]));

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Danh sách Vật tư / Thiết bị (${items.length})</h2>
          ${canWrite ? `<button type="button" class="btn btn-primary btn-sm" id="btn-add-item">${Ui.icon('plus')} Thêm vật tư</button>` : ''}
        </div>
        <div class="card-body">
          <form id="items-filter-form" class="filter-bar">
            <input name="q" class="form-control search-input" value="${A(catalogFilters.q)}" placeholder="Tìm theo mã VT hoặc tên vật tư...">
            <select name="maDanhMuc" class="form-control">
              <option value="">-- Tất cả danh mục --</option>
              ${cats.map((c) => `<option value="${A(c.maDanhMuc)}" ${catalogFilters.maDanhMuc === c.maDanhMuc ? 'selected' : ''}>${E(c.tenDanhMuc)}</option>`).join('')}
            </select>
            <select name="trangThai" class="form-control">
              <option value="">-- Tất cả trạng thái --</option>
              ${['DU_THAO', 'DANG_SU_DUNG', 'TAM_KHOA_KIEM_KE', 'NGUNG_SU_DUNG', 'CHO_THANH_LY'].map((st) => `<option value="${st}" ${catalogFilters.trangThai === st ? 'selected' : ''}>${E(Ui.statusLabel(st))}</option>`).join('')}
            </select>
            <select name="maKho" class="form-control">
              <option value="">-- Lọc theo kho --</option>
              ${warehouses.map((w) => `<option value="${A(w.maKho)}" ${catalogFilters.maKho === w.maKho ? 'selected' : ''}>${E(w.tenKho)}</option>`).join('')}
            </select>
            <button type="submit" class="btn btn-outline btn-sm">Áp dụng</button>
          </form>

          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Mã VT</th>
                  <th>Tên vật tư</th>
                  <th>ĐVT</th>
                  <th>Danh mục</th>
                  <th>Quy cách</th>
                  <th>Trạng thái</th>
                  <th class="text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody>
                ${items.length === 0 ? '<tr><td colspan="7" class="empty-mini">Không có vật tư phù hợp</td></tr>' : items.map((it) => `
                  <tr>
                    <td class="mono fw-600">${E(it.maVt)}</td>
                    <td class="fw-600">${E(it.tenVt)}</td>
                    <td>${E(it.donViTinh)}</td>
                    <td>${E(catMap.get(it.maDanhMuc) || it.maDanhMuc || '—')}</td>
                    <td class="text-sm text-muted">${E(it.quyCach || '—')}</td>
                    <td>${Ui.renderBadge(it.trangThai)}</td>
                    <td class="text-right">
                      <button type="button" class="btn btn-outline btn-sm btn-qr-item" data-id="${A(it.maVt)}">Nhãn QR</button>
                      ${canWrite ? `
                        <button type="button" class="btn btn-outline btn-sm btn-edit-item" data-id="${A(it.maVt)}">Sửa</button>
                        <button type="button" class="btn btn-outline btn-sm btn-status-item" data-id="${A(it.maVt)}">Trạng thái</button>
                      ` : ''}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    document.getElementById('items-filter-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      catalogFilters = {
        q: String(fd.get('q') || '').trim(),
        maDanhMuc: String(fd.get('maDanhMuc') || ''),
        trangThai: String(fd.get('trangThai') || ''),
        maKho: String(fd.get('maKho') || '')
      };
      await renderCatalogItems(target, canWrite);
    });

    target.querySelectorAll('.btn-qr-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        const it = items.find((x) => x.maVt === btn.getAttribute('data-id'));
        if (!it) return;
        const barcodeSvg = Ui.renderBarcodeSvg(it.maVt);
        Ui.openModal({
          title: `Nhãn Barcode / QR — ${it.maVt}`,
          size: 'sm',
          bodyHtml: `
            <div style="text-align:center;padding:12px;border:1px dashed var(--border);border-radius:8px;">
              <div class="fw-700" style="color:var(--navy);font-size:15px;">${E(it.tenVt)}</div>
              <div class="text-xs text-muted mb-8">ĐVT: ${E(it.donViTinh)} · Danh mục: ${E(catMap.get(it.maDanhMuc) || it.maDanhMuc)}</div>
              ${barcodeSvg}
            </div>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="qr-close">Đóng</button>
            <button type="button" class="btn btn-primary" id="qr-print">In nhãn</button>
          `,
          onMount: () => {
            document.getElementById('qr-close').addEventListener('click', () => Ui.closeModal());
            document.getElementById('qr-print').addEventListener('click', () => {
              Ui.printDocument(
                `Nhãn vật tư ${it.maVt}`,
                `<div style="text-align:center;padding:24px;border:1px solid #202124;max-width:340px;margin:20px auto;">
                  <div style="font-weight:700;font-size:16px;margin-bottom:4px;">${E(it.tenVt)}</div>
                  <div style="font-size:12px;margin-bottom:12px;">ĐVT: ${E(it.donViTinh)} | Danh mục: ${E(it.maDanhMuc)}</div>
                  ${barcodeSvg}
                </div>`
              );
            });
          }
        });
      });
    });

    if (!canWrite) return;

    function openItemModal(existing) {
      const isEdit = Boolean(existing);
      const leafCats = cats.filter((c) => !c.hasChildren || (existing && existing.maDanhMuc === c.maDanhMuc));
      Ui.openModal({
        title: isEdit ? `Cập nhật Vật tư ${existing.maVt}` : 'Thêm Vật tư mới',
        bodyHtml: `
          <form id="item-form">
            <div class="form-grid-2">
              <div class="form-group">
                <label>Mã vật tư *</label>
                <input name="maVt" class="form-control" value="${A(existing ? existing.maVt : '')}" ${isEdit ? 'readonly' : 'required'} placeholder="VD: VT-BUT-TL027">
              </div>
              <div class="form-group">
                <label>Đơn vị tính *</label>
                <input name="donViTinh" class="form-control" value="${A(existing ? existing.donViTinh : '')}" required placeholder="Ram, Hộp, Bộ, Chiếc...">
              </div>
            </div>
            <div class="form-group">
              <label>Tên vật tư / thiết bị *</label>
              <input name="tenVt" class="form-control" value="${A(existing ? existing.tenVt : '')}" required>
            </div>
            <div class="form-grid-2">
              <div class="form-group">
                <label>Danh mục lá (BR05) *</label>
                <select name="maDanhMuc" class="form-control" required>
                  ${leafCats.map((c) => `<option value="${A(c.maDanhMuc)}" ${existing && existing.maDanhMuc === c.maDanhMuc ? 'selected' : ''}>${E(c.maDanhMuc)} - ${E(c.tenDanhMuc)}</option>`).join('')}
                </select>
              </div>
              <div class="form-group">
                <label>Trạng thái</label>
                <select name="trangThai" class="form-control" ${isEdit ? 'disabled' : ''}>
                  ${['DANG_SU_DUNG', 'DU_THAO', 'NGUNG_SU_DUNG', 'CHO_THANH_LY'].map((st) => `<option value="${st}" ${(existing ? existing.trangThai : 'DANG_SU_DUNG') === st ? 'selected' : ''}>${E(Ui.statusLabel(st))}</option>`).join('')}
                </select>
              </div>
            </div>
            <div class="form-group">
              <label>Quy cách kỹ thuật</label>
              <textarea name="quyCach" class="form-control">${E(existing ? existing.quyCach : '')}</textarea>
            </div>
            <div class="form-group">
              <label>URL hình ảnh</label>
              <input name="hinhAnhUrl" class="form-control" value="${A(existing ? existing.hinhAnhUrl : '')}">
            </div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="it-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="it-save">Lưu vật tư</button>
        `,
        onMount: () => {
          document.getElementById('it-cancel').addEventListener('click', () => Ui.closeModal());
          document.getElementById('it-save').addEventListener('click', async () => {
            const form = document.getElementById('item-form');
            if (!form.reportValidity()) return;
            const fd = new FormData(form);
            const body = {
              maVt: String(fd.get('maVt') || '').trim(),
              tenVt: String(fd.get('tenVt') || '').trim(),
              donViTinh: String(fd.get('donViTinh') || '').trim(),
              maDanhMuc: String(fd.get('maDanhMuc') || ''),
              quyCach: String(fd.get('quyCach') || '').trim(),
              hinhAnhUrl: String(fd.get('hinhAnhUrl') || '').trim(),
              trangThai: isEdit ? existing.trangThai : String(fd.get('trangThai') || 'DANG_SU_DUNG')
            };
            try {
              if (isEdit) await Api.updateItem(existing.maVt, body);
              else await Api.createItem(body);
              Ui.closeModal(true);
              Ui.toast('success', 'Thành công', isEdit ? 'Đã cập nhật vật tư' : 'Đã tạo vật tư mới');
              await renderCatalogItems(target, canWrite);
            } catch (err) {
              Ui.toast('danger', 'Lỗi lưu vật tư', err.message);
            }
          });
        }
      });
    }

    document.getElementById('btn-add-item').addEventListener('click', () => openItemModal(null));
    target.querySelectorAll('.btn-edit-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        const it = items.find((x) => x.maVt === btn.getAttribute('data-id'));
        if (it) openItemModal(it);
      });
    });

    target.querySelectorAll('.btn-status-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        const maVt = btn.getAttribute('data-id');
        const it = items.find((x) => x.maVt === maVt);
        Ui.openModal({
          title: `Chuyển trạng thái mềm: ${maVt}`,
          size: 'sm',
          bodyHtml: `
            <div class="form-group">
              <label>Trạng thái mới (BR09)</label>
              <select id="it-new-status" class="form-control">
                ${['DU_THAO', 'DANG_SU_DUNG', 'NGUNG_SU_DUNG', 'CHO_THANH_LY'].map((st) => `<option value="${st}" ${it && it.trangThai === st ? 'selected' : ''}>${E(st)} — ${E(Ui.statusLabel(st))}</option>`).join('')}
              </select>
            </div>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="its-cancel">Hủy</button>
            <button type="button" class="btn btn-primary" id="its-save">Cập nhật</button>
          `,
          onMount: () => {
            document.getElementById('its-cancel').addEventListener('click', () => Ui.closeModal());
            document.getElementById('its-save').addEventListener('click', async () => {
              try {
                await Api.updateItemStatus(maVt, { trangThai: document.getElementById('it-new-status').value });
                Ui.closeModal(true);
                Ui.toast('success', 'Đã cập nhật', `Cập nhật trạng thái ${maVt}`);
                await renderCatalogItems(target, canWrite);
              } catch (err) {
                Ui.toast('danger', 'Không thể đổi trạng thái', err.message);
              }
            });
          }
        });
      });
    });
  }

  async function renderCatalogCategories(target, canWrite) {
    const cats = Ui.extractList(await Api.getCategories());

    const byParent = {};
    cats.forEach((c) => {
      const p = c.maDanhMucCha || '__ROOT__';
      if (!byParent[p]) byParent[p] = [];
      byParent[p].push(c);
    });

    const ordered = [];
    function walk(parentId, depth) {
      (byParent[parentId] || []).forEach((node) => {
        ordered.push({ cat: node, depth });
        if (depth < 8) walk(node.maDanhMuc, depth + 1);
      });
    }
    walk('__ROOT__', 0);
    cats.forEach((c) => {
      if (!ordered.some((o) => o.cat.maDanhMuc === c.maDanhMuc)) {
        ordered.push({ cat: c, depth: 0 });
      }
    });

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Cây Danh mục Vật tư (${cats.length})</h2>
          ${canWrite ? `<button type="button" class="btn btn-primary btn-sm" id="btn-add-cat">${Ui.icon('plus')} Thêm danh mục</button>` : ''}
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã danh mục</th>
                <th>Tên danh mục (Phân cấp)</th>
                <th>Danh mục cha</th>
                <th>Mô tả</th>
                ${canWrite ? '<th class="text-right">Thao tác</th>' : ''}
              </tr>
            </thead>
            <tbody>
              ${ordered.length === 0 ? `<tr><td colspan="${canWrite ? 5 : 4}" class="empty-mini">Chưa có danh mục</td></tr>` : ordered.map(({ cat, depth }) => `
                <tr>
                  <td class="mono fw-600">${E(cat.maDanhMuc)}</td>
                  <td style="padding-left:${12 + depth * 22}px">${depth > 0 ? '↳ ' : ''}<strong>${E(cat.tenDanhMuc)}</strong></td>
                  <td class="mono text-muted">${E(cat.maDanhMucCha || 'Gốc')}</td>
                  <td class="text-sm text-muted">${E(cat.moTa || '—')}</td>
                  ${canWrite ? `
                    <td class="text-right">
                      <button type="button" class="btn btn-outline btn-sm btn-edit-cat" data-id="${A(cat.maDanhMuc)}">Sửa</button>
                      <button type="button" class="btn btn-outline btn-sm text-danger btn-del-cat" data-id="${A(cat.maDanhMuc)}">Xóa</button>
                    </td>
                  ` : ''}
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    if (!canWrite) return;

    function openCatModal(existing) {
      const isEdit = Boolean(existing);
      Ui.openModal({
        title: isEdit ? `Cập nhật Danh mục ${existing.maDanhMuc}` : 'Thêm Danh mục mới',
        bodyHtml: `
          <form id="cat-form">
            <div class="form-grid-2">
              <div class="form-group">
                <label>Mã danh mục *</label>
                <input name="maDanhMuc" class="form-control" value="${A(existing ? existing.maDanhMuc : '')}" ${isEdit ? 'readonly' : 'required'} placeholder="VD: DM-CAPMANG">
              </div>
              <div class="form-group">
                <label>Danh mục cha (BR11 chống vòng lặp)</label>
                <select name="maDanhMucCha" class="form-control">
                  <option value="">-- Danh mục gốc --</option>
                  ${cats.filter((c) => !existing || c.maDanhMuc !== existing.maDanhMuc).map((c) => `<option value="${A(c.maDanhMuc)}" ${existing && existing.maDanhMucCha === c.maDanhMuc ? 'selected' : ''}>${E(c.maDanhMuc)} - ${E(c.tenDanhMuc)}</option>`).join('')}
                </select>
              </div>
            </div>
            <div class="form-group">
              <label>Tên danh mục *</label>
              <input name="tenDanhMuc" class="form-control" value="${A(existing ? existing.tenDanhMuc : '')}" required>
            </div>
            <div class="form-group">
              <label>Mô tả</label>
              <textarea name="moTa" class="form-control">${E(existing ? existing.moTa : '')}</textarea>
            </div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="cat-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="cat-save">Lưu danh mục</button>
        `,
        onMount: () => {
          document.getElementById('cat-cancel').addEventListener('click', () => Ui.closeModal());
          document.getElementById('cat-save').addEventListener('click', async () => {
            const form = document.getElementById('cat-form');
            if (!form.reportValidity()) return;
            const fd = new FormData(form);
            const body = {
              maDanhMuc: String(fd.get('maDanhMuc') || '').trim(),
              tenDanhMuc: String(fd.get('tenDanhMuc') || '').trim(),
              moTa: String(fd.get('moTa') || '').trim(),
              maDanhMucCha: String(fd.get('maDanhMucCha') || '').trim() || null
            };
            try {
              if (isEdit) await Api.updateCategory(body);
              else await Api.createCategory(body);
              Ui.closeModal(true);
              Ui.toast('success', 'Thành công', isEdit ? 'Đã cập nhật danh mục' : 'Đã tạo danh mục mới');
              await renderCatalogCategories(target, canWrite);
            } catch (err) {
              Ui.toast('danger', 'Lỗi danh mục (BR11)', err.message);
            }
          });
        }
      });
    }

    document.getElementById('btn-add-cat').addEventListener('click', () => openCatModal(null));
    target.querySelectorAll('.btn-edit-cat').forEach((btn) => {
      btn.addEventListener('click', () => {
        const c = cats.find((x) => x.maDanhMuc === btn.getAttribute('data-id'));
        if (c) openCatModal(c);
      });
    });
    target.querySelectorAll('.btn-del-cat').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        const ok = await Ui.confirmDialog({
          title: 'Xóa danh mục',
          message: `Xác nhận xóa danh mục ${ma}? (Chặn xóa nếu còn danh mục con hoặc vật tư theo BR12)`,
          confirmText: 'Xóa',
          danger: true
        });
        if (!ok) return;
        try {
          await Api.deleteCategory(ma);
          Ui.toast('success', 'Đã xóa', `Đã xóa danh mục ${ma}`);
          await renderCatalogCategories(target, canWrite);
        } catch (err) {
          Ui.toast('danger', 'Bị chặn (BR12)', err.message);
        }
      });
    });
  }

  async function renderCatalogWarehouses(target, canWrite) {
    const warehouses = Ui.extractList(await Api.getWarehouses());
    target.innerHTML = `
      <div class="flex justify-between items-center mb-12">
        <h2 class="card-title" style="margin:0">Danh sách Kho nội bộ (${warehouses.length})</h2>
        ${canWrite ? `<button type="button" class="btn btn-primary btn-sm" id="btn-add-kho">${Ui.icon('plus')} Thêm kho mới</button>` : ''}
      </div>
      <div class="grid-2">
        ${warehouses.length === 0 ? '<div class="empty-mini">Chưa có dữ liệu kho</div>' : warehouses.map((w) => {
          const locs = w.locations || w.viTriKho || [];
          return `
            <div class="card">
              <div class="card-header">
                <div>
                  <h2 class="card-title">${E(w.tenKho)} <span class="mono text-sm text-muted">(${E(w.maKho)})</span></h2>
                  <div class="text-xs text-muted">${E(w.diaChi)} · ĐT: ${E(w.soDienThoai || '—')} · Quản lý: <span class="mono">${E(w.maQuanLy || '—')}</span></div>
                </div>
                ${canWrite ? `
                  <div class="flex gap-8">
                    <button type="button" class="btn btn-outline btn-sm btn-edit-kho" data-kho="${A(w.maKho)}">Sửa kho</button>
                    <button type="button" class="btn btn-outline btn-sm text-danger btn-del-kho" data-kho="${A(w.maKho)}">Xóa</button>
                    <button type="button" class="btn btn-primary btn-sm btn-add-loc" data-kho="${A(w.maKho)}">${Ui.icon('plus')} Vị trí</button>
                  </div>
                ` : ''}
              </div>
              <div class="card-body">
                <div class="text-xs fw-600 text-muted mb-8">Vị trí lưu kho 4 cấp (Dãy kệ - Kệ - Tầng - Ô kệ): ${locs.length} ô</div>
                ${locs.length === 0 ? '<div class="empty-mini">Chưa khai báo vị trí kệ</div>' : `
                  <div class="table-wrap">
                    <table class="data-table">
                      <thead>
                        <tr><th>Mã vị trí</th><th>Dãy kệ</th><th>Kệ</th><th>Tầng</th><th>Ô kệ</th>${canWrite ? '<th class="text-right">Thao tác</th>' : ''}</tr>
                      </thead>
                      <tbody>
                        ${locs.map((l) => `
                          <tr>
                            <td><span class="shelf-pill">${E(l.maViTri)}</span></td>
                            <td>${E(l.dayKe)}</td>
                            <td>${E(l.ke)}</td>
                            <td>${E(l.tang)}</td>
                            <td>${E(l.oKe)}</td>
                            ${canWrite ? `
                              <td class="text-right">
                                <button type="button" class="btn btn-outline btn-sm btn-edit-loc" data-kho="${A(w.maKho)}" data-loc="${A(l.maViTri)}">Sửa</button>
                                <button type="button" class="btn btn-outline btn-sm text-danger btn-del-loc" data-kho="${A(w.maKho)}" data-loc="${A(l.maViTri)}">Xóa</button>
                              </td>
                            ` : ''}
                          </tr>
                        `).join('')}
                      </tbody>
                    </table>
                  </div>
                `}
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;

    if (!canWrite) return;

    function openKhoModal(existing) {
      const isEdit = Boolean(existing);
      Ui.openModal({
        title: isEdit ? `Cập nhật Kho ${existing.maKho}` : 'Thêm Kho nội bộ mới',
        bodyHtml: `
          <form id="kho-form">
            <div class="form-grid-2">
              <div class="form-group">
                <label>Mã kho *</label>
                <input name="maKho" class="form-control" value="${A(existing ? existing.maKho : '')}" ${isEdit ? 'readonly' : 'required'} placeholder="VD: KHO-CN-02">
              </div>
              <div class="form-group">
                <label>Tên kho *</label>
                <input name="tenKho" class="form-control" value="${A(existing ? existing.tenKho : '')}" required>
              </div>
            </div>
            <div class="form-group">
              <label>Địa chỉ *</label>
              <input name="diaChi" class="form-control" value="${A(existing ? existing.diaChi : '')}" required>
            </div>
            <div class="form-grid-2">
              <div class="form-group">
                <label>Số điện thoại</label>
                <input name="soDienThoai" class="form-control" value="${A(existing ? existing.soDienThoai : '')}">
              </div>
              <div class="form-group">
                <label>Mã NV Quản lý</label>
                <input name="maQuanLy" class="form-control" value="${A(existing ? existing.maQuanLy : '')}" placeholder="VD: NV003">
              </div>
            </div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="kho-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="kho-save">Lưu kho</button>
        `,
        onMount: () => {
          document.getElementById('kho-cancel').addEventListener('click', () => Ui.closeModal());
          document.getElementById('kho-save').addEventListener('click', async () => {
            const form = document.getElementById('kho-form');
            if (!form.reportValidity()) return;
            const fd = new FormData(form);
            const body = Object.fromEntries(fd.entries());
            try {
              if (isEdit) await Api.updateWarehouse(existing.maKho, body);
              else await Api.createWarehouse(body);
              Ui.closeModal(true);
              Ui.toast('success', 'Thành công', isEdit ? 'Đã cập nhật kho' : 'Đã tạo kho mới');
              await renderCatalogWarehouses(target, canWrite);
            } catch (err) {
              Ui.toast('danger', 'Lỗi lưu kho', err.message);
            }
          });
        }
      });
    }

    function openLocModal(maKho, existing) {
      const isEdit = Boolean(existing);
      Ui.openModal({
        title: isEdit ? `Sửa Vị trí ${existing.maViTri} — ${maKho}` : `Thêm Vị trí kệ 4 cấp — ${maKho}`,
        bodyHtml: `
          <form id="loc-form">
            <div class="form-group">
              <label>Mã vị trí duy nhất *</label>
              <input name="maViTri" class="form-control" value="${A(existing ? existing.maViTri : '')}" ${isEdit ? 'readonly' : 'required'} placeholder="VD: D-01-1-02">
            </div>
            <div class="form-grid-2">
              <div class="form-group"><label>Dãy kệ *</label><input name="dayKe" class="form-control" value="${A(existing ? existing.dayKe : '')}" required placeholder="Dãy D"></div>
              <div class="form-group"><label>Kệ *</label><input name="ke" class="form-control" value="${A(existing ? existing.ke : '')}" required placeholder="Kệ 01"></div>
            </div>
            <div class="form-grid-2">
              <div class="form-group"><label>Tầng *</label><input name="tang" class="form-control" value="${A(existing ? existing.tang : '')}" required placeholder="Tầng 1"></div>
              <div class="form-group"><label>Ô kệ *</label><input name="oKe" class="form-control" value="${A(existing ? existing.oKe : '')}" required placeholder="Ô 02"></div>
            </div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="loc-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="loc-save">Lưu vị trí</button>
        `,
        onMount: () => {
          document.getElementById('loc-cancel').addEventListener('click', () => Ui.closeModal());
          document.getElementById('loc-save').addEventListener('click', async () => {
            const form = document.getElementById('loc-form');
            if (!form.reportValidity()) return;
            const fd = new FormData(form);
            const body = Object.fromEntries(fd.entries());
            try {
              if (isEdit) await Api.updateLocation(maKho, existing.maViTri, body);
              else await Api.createLocation(maKho, body);
              Ui.closeModal(true);
              Ui.toast('success', 'Thành công', isEdit ? 'Đã cập nhật vị trí lưu kho' : `Đã thêm vị trí lưu kho tại ${maKho}`);
              await renderCatalogWarehouses(target, canWrite);
            } catch (err) {
              Ui.toast('danger', 'Lỗi lưu vị trí', err.message);
            }
          });
        }
      });
    }

    document.getElementById('btn-add-kho').addEventListener('click', () => openKhoModal(null));
    target.querySelectorAll('.btn-edit-kho').forEach((btn) => {
      btn.addEventListener('click', () => {
        const w = warehouses.find((x) => x.maKho === btn.getAttribute('data-kho'));
        if (w) openKhoModal(w);
      });
    });
    target.querySelectorAll('.btn-del-kho').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const maKho = btn.getAttribute('data-kho');
        const ok = await Ui.confirmDialog({
          title: 'Xóa kho',
          message: `Xác nhận xóa kho ${maKho}? (Chỉ xóa được khi không còn dữ liệu tham chiếu)`,
          confirmText: 'Xóa kho',
          danger: true
        });
        if (!ok) return;
        try {
          await Api.deleteWarehouse(maKho);
          Ui.toast('success', 'Đã xóa', `Đã xóa kho ${maKho}`);
          await renderCatalogWarehouses(target, canWrite);
        } catch (err) {
          Ui.toast('danger', 'Không thể xóa kho', err.message);
        }
      });
    });

    target.querySelectorAll('.btn-add-loc').forEach((btn) => {
      btn.addEventListener('click', () => openLocModal(btn.getAttribute('data-kho'), null));
    });
    target.querySelectorAll('.btn-edit-loc').forEach((btn) => {
      btn.addEventListener('click', () => {
        const maKho = btn.getAttribute('data-kho');
        const maLoc = btn.getAttribute('data-loc');
        const w = warehouses.find((x) => x.maKho === maKho);
        const loc = w && (w.locations || w.viTriKho || []).find((x) => x.maViTri === maLoc);
        if (loc) openLocModal(maKho, loc);
      });
    });
    target.querySelectorAll('.btn-del-loc').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const maKho = btn.getAttribute('data-kho');
        const maLoc = btn.getAttribute('data-loc');
        const ok = await Ui.confirmDialog({
          title: 'Xóa vị trí kệ',
          message: `Xác nhận xóa vị trí ${maLoc} tại kho ${maKho}?`,
          confirmText: 'Xóa',
          danger: true
        });
        if (!ok) return;
        try {
          await Api.deleteLocation(maKho, maLoc);
          Ui.toast('success', 'Đã xóa', `Đã xóa vị trí ${maLoc}`);
          await renderCatalogWarehouses(target, canWrite);
        } catch (err) {
          Ui.toast('danger', 'Không thể xóa vị trí', err.message);
        }
      });
    });
  }

  async function renderCatalogStocks(target, canWrite) {
    const [stocks, warehouses] = await Promise.all([
      Api.getStocks({
        maKho: stockFilters.maKho,
        lowOnly: stockFilters.lowOnly ? 'true' : ''
      }).then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList)
    ]);

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Tồn kho &amp; Định mức Min/Max (${stocks.length})</h2>
        </div>
        <div class="card-body">
          <form id="stock-filter-form" class="filter-bar">
            <select name="maKho" class="form-control">
              <option value="">-- Tất cả kho --</option>
              ${warehouses.map((w) => `<option value="${A(w.maKho)}" ${stockFilters.maKho === w.maKho ? 'selected' : ''}>${E(w.tenKho)} (${E(w.maKho)})</option>`).join('')}
            </select>
            <label class="flex items-center gap-8" style="cursor:pointer">
              <input type="checkbox" name="lowOnly" ${stockFilters.lowOnly ? 'checked' : ''}> Chỉ hiện cảnh báo tồn thấp (&le; Min)
            </label>
            <button type="submit" class="btn btn-outline btn-sm">Lọc tồn kho</button>
          </form>

          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Kho</th>
                  <th>Mã VT</th>
                  <th>Tên vật tư</th>
                  <th class="text-right">Thực tế</th>
                  <th class="text-right">Giữ chỗ</th>
                  <th class="text-right">Khả dụng</th>
                  <th class="text-right">Min / Max</th>
                  <th>Khóa kiểm kê</th>
                  ${canWrite ? '<th class="text-right">Thao tác</th>' : ''}
                </tr>
              </thead>
              <tbody>
                ${stocks.length === 0 ? `<tr><td colspan="${canWrite ? 9 : 8}" class="empty-mini">Không có dữ liệu tồn kho</td></tr>` : stocks.map((s) => {
                  const avail = s.soLuongKhaDung != null ? s.soLuongKhaDung : Math.max(0, (s.soLuongThucTe || 0) - (s.soLuongDaGiuCho || 0));
                  const isLow = Number(s.soLuongThucTe || 0) <= Number(s.nguongToiThieu || 0);
                  return `
                    <tr class="${isLow ? 'row-danger' : ''}">
                      <td class="mono">${E(s.maKho)}</td>
                      <td class="mono fw-600">${E(s.maVt)}</td>
                      <td>${E(s.tenVt || s.maVt)} ${isLow ? '<span class="badge badge-danger">Tồn thấp</span>' : ''}</td>
                      <td class="text-right fw-700">${Ui.formatNumber(s.soLuongThucTe)}</td>
                      <td class="text-right text-warning">${Ui.formatNumber(s.soLuongDaGiuCho)}</td>
                      <td class="text-right fw-700 text-success">${Ui.formatNumber(avail)}</td>
                      <td class="text-right mono">${Ui.formatNumber(s.nguongToiThieu)} / ${Ui.formatNumber(s.nguongToiDa)}</td>
                      <td>${s.dangKhoaKiemKe ? '<span class="badge badge-danger">Đang khóa</span>' : '<span class="badge badge-success">Mở</span>'}</td>
                      ${canWrite ? `
                        <td class="text-right">
                          <button type="button" class="btn btn-outline btn-sm btn-edit-threshold" data-kho="${A(s.maKho)}" data-vt="${A(s.maVt)}">Sửa Min/Max</button>
                        </td>
                      ` : ''}
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    document.getElementById('stock-filter-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const form = e.target;
      stockFilters = {
        maKho: form.maKho.value,
        lowOnly: form.lowOnly.checked
      };
      await renderCatalogStocks(target, canWrite);
    });

    if (!canWrite) return;
    target.querySelectorAll('.btn-edit-threshold').forEach((btn) => {
      btn.addEventListener('click', () => {
        const maKho = btn.getAttribute('data-kho');
        const maVt = btn.getAttribute('data-vt');
        const row = stocks.find((x) => x.maKho === maKho && x.maVt === maVt);
        Ui.openModal({
          title: `Cập nhật Ngưỡng Min/Max — ${maKho} / ${maVt}`,
          size: 'sm',
          bodyHtml: `
            <form id="th-form">
              <div class="alert-inline alert-info">Quy tắc BR06 / INV-04: <code>0 &le; Min &lt; Max</code></div>
              <div class="form-group">
                <label>Ngưỡng tối thiểu (Min) *</label>
                <input name="nguongToiThieu" type="number" min="0" class="form-control" value="${A(row ? row.nguongToiThieu : 0)}" required>
              </div>
              <div class="form-group">
                <label>Ngưỡng tối đa (Max) *</label>
                <input name="nguongToiDa" type="number" min="1" class="form-control" value="${A(row ? row.nguongToiDa : 100)}" required>
              </div>
            </form>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="th-cancel">Hủy</button>
            <button type="button" class="btn btn-primary" id="th-save">Lưu định mức</button>
          `,
          onMount: () => {
            document.getElementById('th-cancel').addEventListener('click', () => Ui.closeModal());
            document.getElementById('th-save').addEventListener('click', async () => {
              const form = document.getElementById('th-form');
              if (!form.reportValidity()) return;
              const min = Number(form.nguongToiThieu.value);
              const max = Number(form.nguongToiDa.value);
              if (min < 0 || min >= max) {
                Ui.toast('warning', 'Sai định mức (BR06)', 'Ngưỡng tối thiểu phải >= 0 và nhỏ hơn ngưỡng tối đa');
                return;
              }
              try {
                await Api.updateStockThresholds({ maKho, maVt, nguongToiThieu: min, nguongToiDa: max });
                Ui.closeModal(true);
                Ui.toast('success', 'Thành công', 'Đã cập nhật ngưỡng tồn Min/Max');
                await renderCatalogStocks(target, canWrite);
              } catch (err) {
                Ui.toast('danger', 'Lỗi cập nhật ngưỡng', err.message);
              }
            });
          }
        });
      });
    });
  }

  function localIsoDate(offsetDays = 0) {
    const d = new Date(Date.now() + offsetDays * 86400000);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  // ==================== UC03: REQUESTS & TIMELINE ====================
  let reqFilters = { trangThai: '', maPhongBan: '' };

  async function renderRequests(container, ctx) {
    const canCreate = hasRole(ctx.user, 'ROLE_DEPT_STAFF');
    const isDeptStaffOnly = canCreate && !hasAnyRole(ctx.user, ['ROLE_WAREHOUSE_MGR', 'ROLE_WAREHOUSE_STAFF']);
    const [requests, depts, items] = await Promise.all([
      Api.getRequests(reqFilters).then(Ui.extractList),
      Api.getLookupDepartments().then(Ui.extractList).catch(() => []),
      Api.getItems({ trangThai: 'DANG_SU_DUNG' }).then(Ui.extractList).catch(() => [])
    ]);

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>UC03 — Lập &amp; Theo dõi Yêu cầu Cấp phát Vật tư</h1>
          <p>Lập phiếu <code>YC-YYYYMMDD-XXX</code>, kiểm tra hạn mức phòng ban và theo dõi tiến độ phê duyệt.</p>
        </div>
        <div class="page-actions">
          ${canCreate ? `<button type="button" class="btn btn-primary" id="btn-create-req">${Ui.icon('plus')} Lập yêu cầu mới</button>` : ''}
        </div>
      </div>

      <div class="card">
        <div class="card-body">
          <form id="req-filter-form" class="filter-bar">
            <select name="trangThai" class="form-control">
              <option value="">-- Tất cả trạng thái --</option>
              ${['MOI_TAO', 'CHO_DUYET', 'DA_DUYET', 'TU_CHOI', 'DANG_CAP_PHAT', 'HOAN_THANH', 'DA_HUY'].map((st) => `<option value="${st}" ${reqFilters.trangThai === st ? 'selected' : ''}>${E(Ui.statusLabel(st))}</option>`).join('')}
            </select>
            ${depts.length && !isDeptStaffOnly ? `
              <select name="maPhongBan" class="form-control">
                <option value="">-- Tất cả phòng ban --</option>
                ${depts.map((d) => `<option value="${A(d.maPhongBan)}" ${reqFilters.maPhongBan === d.maPhongBan ? 'selected' : ''}>${E(d.tenPhongBan)}</option>`).join('')}
              </select>
            ` : ''}
            <button type="submit" class="btn btn-outline btn-sm">Lọc yêu cầu</button>
          </form>

          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Mã yêu cầu</th>
                  <th>Phòng ban</th>
                  <th>Người đề nghị</th>
                  <th>Ngày lập</th>
                  <th>Ngày cần</th>
                  <th>Mục đích sử dụng</th>
                  <th>Trạng thái</th>
                  <th class="text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody>
                ${requests.length === 0 ? '<tr><td colspan="8" class="empty-mini">Chưa có yêu cầu cấp phát</td></tr>' : requests.map((r) => `
                  <tr>
                    <td class="mono fw-600">${E(r.maYeuCau)}</td>
                    <td>${E(r.tenPhongBan || r.maPhongBan)}</td>
                    <td>${E(r.tenNvYeuCau || r.maNvYeuCau)}</td>
                    <td class="text-sm">${Ui.formatDateTime(r.ngayYeuCau)}</td>
                    <td class="text-sm">${Ui.formatDate(r.ngayMongMuonNhan)}</td>
                    <td class="text-sm">${E(r.mucDichSuDung)}</td>
                    <td>${Ui.renderBadge(r.trangThai)}</td>
                    <td class="text-right">
                      <button type="button" class="btn btn-outline btn-sm btn-view-req" data-id="${A(r.maYeuCau)}">Chi tiết</button>
                      ${canCreate && r.trangThai === 'MOI_TAO' ? `<button type="button" class="btn btn-outline btn-sm btn-edit-req" data-id="${A(r.maYeuCau)}">Sửa nháp</button>` : ''}
                      ${canCreate && r.trangThai === 'MOI_TAO' ? `<button type="button" class="btn btn-primary btn-sm btn-submit-req" data-id="${A(r.maYeuCau)}">Gửi duyệt</button>` : ''}
                      ${canCreate && (r.trangThai === 'MOI_TAO' || r.trangThai === 'CHO_DUYET') ? `<button type="button" class="btn btn-outline btn-sm text-danger btn-cancel-req" data-id="${A(r.maYeuCau)}">Hủy</button>` : ''}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    document.getElementById('req-filter-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      reqFilters = {
        trangThai: String(fd.get('trangThai') || ''),
        maPhongBan: String(fd.get('maPhongBan') || '')
      };
      await renderRequests(container, ctx);
    });

    if (canCreate) {
      function openRequestFormModal(existing) {
        const isEdit = Boolean(existing);
        const tomorrow = localIsoDate(1);
        const today = localIsoDate(0);
        const defaultDept = (existing && existing.maPhongBan) || ctx.user.maPhongBan || (depts[0] && depts[0].maPhongBan) || 'PB-KT';
        const deptObj = depts.find((d) => d.maPhongBan === defaultDept);
        const hasZeroQuota = deptObj && Number(deptObj.hanMucKy || 0) <= 0;
        const defaultDate = (existing && existing.ngayMongMuonNhan) ? String(existing.ngayMongMuonNhan).slice(0, 10) : tomorrow;

        Ui.openModal({
          title: isEdit ? `Chỉnh sửa Yêu cầu nháp ${existing.maYeuCau}` : 'Lập Yêu cầu Cấp phát Vật tư (UC03)',
          size: 'lg',
          bodyHtml: `
            <form id="req-create-form">
              <div class="form-grid-2">
                <div class="form-group">
                  <label>Phòng ban nhận *</label>
                  ${depts.length ? `
                    <select name="maPhongBan" class="form-control" disabled>
                      ${depts.map((d) => `<option value="${A(d.maPhongBan)}" ${d.maPhongBan === defaultDept ? 'selected' : ''}>${E(d.tenPhongBan)} (Hạn mức: ${Ui.formatCurrency(d.hanMucKy)})</option>`).join('')}
                    </select>
                  ` : `<input name="maPhongBan" class="form-control" value="${A(defaultDept)}" readonly>`}
                </div>
                <div class="form-group">
                  <label>Ngày mong muốn nhận (&ge; hôm nay, BR36) *</label>
                  <input name="ngayMongMuonNhan" type="date" min="${today}" value="${A(defaultDate)}" class="form-control" required>
                </div>
              </div>
              ${deptObj ? `<div class="alert-inline ${hasZeroQuota ? 'alert-warning' : 'alert-info'}">Hạn mức kỳ hiện tại của <strong>${E(deptObj.tenPhongBan)}</strong>: <strong>${Ui.formatCurrency(deptObj.hanMucKy)}</strong> (BR35)${hasZeroQuota ? ' — Chưa có hạn mức khả dụng, vui lòng bổ sung giải trình bên dưới.' : ''}</div>` : ''}
              <div class="form-group">
                <label>Mục đích sử dụng *</label>
                <textarea name="mucDichSuDung" class="form-control" required placeholder="Mô tả rõ mục đích sử dụng vật tư nội bộ...">${E(existing ? existing.mucDichSuDung : '')}</textarea>
              </div>
              <div class="form-group">
                <label>Giải trình vượt hạn mức (BR35, nếu có)</label>
                <input name="giaiTrinhVuotHanMuc" class="form-control" value="${A(existing && existing.giaiTrinhVuotHanMuc ? existing.giaiTrinhVuotHanMuc : '')}" placeholder="Nhập lý do đề xuất bổ sung / vượt hạn mức kỳ...">
              </div>
              <div class="flex items-center justify-between mb-8">
                <strong>Danh sách vật tư yêu cầu (&ge; 1 dòng, không trùng mã VT)</strong>
                <button type="button" class="btn btn-outline btn-sm" id="btn-add-req-line">${Ui.icon('plus')} Thêm dòng</button>
              </div>
              <div id="req-lines-wrap"></div>
              <label class="flex items-center gap-8 mt-12" style="cursor:pointer">
                <input type="checkbox" name="guiNgay" ${isEdit ? '' : 'checked'}> Gửi phê duyệt ngay (trạng thái <code>CHO_DUYET</code>)
              </label>
            </form>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="rc-cancel">Đóng</button>
            <button type="button" class="btn btn-primary" id="rc-save">${isEdit ? 'Lưu thay đổi' : 'Lưu yêu cầu'}</button>
          `,
          onMount: () => {
            const linesWrap = document.getElementById('req-lines-wrap');
            function addLine(prefill) {
              const row = document.createElement('div');
              row.className = 'form-grid-3 mb-8 req-line-row';
              const qtyVal = prefill ? (Number(prefill.soLuongYeuCau) || 1) : 1;
              row.innerHTML = `
                <select class="form-control line-vt" required>
                  ${items.map((it) => `<option value="${A(it.maVt)}" ${prefill && prefill.maVt === it.maVt ? 'selected' : ''}>${E(it.maVt)} - ${E(it.tenVt)} (${E(it.donViTinh)})</option>`).join('')}
                </select>
                <input type="number" min="1" value="${qtyVal}" class="form-control line-qty" placeholder="Số lượng" required>
                <div class="flex gap-8">
                  <input type="text" class="form-control line-note" value="${A(prefill && prefill.ghiChu ? prefill.ghiChu : '')}" placeholder="Ghi chú dòng">
                  <button type="button" class="btn btn-outline btn-sm text-danger btn-rm-line">&times;</button>
                </div>
              `;
              row.querySelector('.btn-rm-line').addEventListener('click', () => {
                if (linesWrap.querySelectorAll('.req-line-row').length > 1) row.remove();
              });
              linesWrap.appendChild(row);
            }
            if (existing && Array.isArray(existing.chiTiet) && existing.chiTiet.length > 0) {
              existing.chiTiet.forEach((c) => addLine(c));
            } else {
              addLine(null);
            }
            document.getElementById('btn-add-req-line').addEventListener('click', () => addLine(null));
            document.getElementById('rc-cancel').addEventListener('click', () => Ui.closeModal());
            document.getElementById('rc-save').addEventListener('click', async () => {
              const form = document.getElementById('req-create-form');
              if (!form.reportValidity()) return;
              const lineEls = Array.from(linesWrap.querySelectorAll('.req-line-row'));
              const reqItems = lineEls.map((el) => ({
                maVt: el.querySelector('.line-vt').value,
                soLuongYeuCau: Number(el.querySelector('.line-qty').value),
                ghiChu: el.querySelector('.line-note').value.trim()
              }));
              const payload = {
                maPhongBan: defaultDept,
                ngayMongMuonNhan: form.ngayMongMuonNhan.value,
                mucDichSuDung: form.mucDichSuDung.value.trim(),
                giaiTrinhVuotHanMuc: form.giaiTrinhVuotHanMuc.value.trim(),
                guiNgay: form.guiNgay.checked,
                items: reqItems
              };
              try {
                const saved = isEdit
                  ? await Api.updateRequest(existing.maYeuCau, payload)
                  : await Api.createRequest(payload);
                Ui.closeModal(true);
                Ui.toast('success', isEdit ? 'Đã cập nhật nháp' : 'Đã lập yêu cầu', `Mã phiếu: ${saved && saved.maYeuCau ? saved.maYeuCau : 'Thành công'}`);
                if (saved && saved.canhBaoHanMuc) {
                  Ui.toast('warning', 'Cảnh báo hạn mức (BR35)', saved.canhBaoHanMuc, 7000);
                }
                await renderRequests(container, ctx);
              } catch (err) {
                Ui.toast('danger', 'Không thể lưu yêu cầu', err.message);
              }
            });
          }
        });
      }

      document.getElementById('btn-create-req').addEventListener('click', () => openRequestFormModal(null));
      container.querySelectorAll('.btn-edit-req').forEach((btn) => {
        btn.addEventListener('click', async () => {
          try {
            const detail = await Api.getRequest(btn.getAttribute('data-id'));
            openRequestFormModal(detail);
          } catch (err) {
            Ui.toast('danger', 'Lỗi tải yêu cầu nháp', err.message);
          }
        });
      });
    }

    container.querySelectorAll('.btn-view-req').forEach((btn) => {
      btn.addEventListener('click', () => openRequestDetailModal(btn.getAttribute('data-id')));
    });

    container.querySelectorAll('.btn-submit-req').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        try {
          await Api.submitRequest(ma);
          Ui.toast('success', 'Đã gửi duyệt', `Yêu cầu ${ma} đã chuyển sang CHO_DUYET`);
          await renderRequests(container, ctx);
        } catch (err) {
          Ui.toast('danger', 'Lỗi gửi duyệt', err.message);
        }
      });
    });

    container.querySelectorAll('.btn-cancel-req').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        const ok = await Ui.confirmDialog({
          title: 'Hủy yêu cầu cấp phát',
          message: `Xác nhận hủy phiếu yêu cầu ${ma}?`,
          confirmText: 'Hủy phiếu',
          danger: true
        });
        if (!ok) return;
        try {
          await Api.cancelRequest(ma);
          Ui.toast('success', 'Đã hủy', `Yêu cầu ${ma} đã chuyển sang DA_HUY`);
          await renderRequests(container, ctx);
        } catch (err) {
          Ui.toast('danger', 'Không thể hủy phiếu', err.message);
        }
      });
    });
  }

  async function openRequestDetailModal(maYeuCau) {
    try {
      const req = await Api.getRequest(maYeuCau);
      const chiTiet = req.chiTiet || req.items || [];
      const history = req.lichSuPheDuyet || [];
      Ui.openModal({
        title: `Chi tiết Yêu cầu Cấp phát — ${req.maYeuCau}`,
        size: 'lg',
        bodyHtml: `
          <div class="form-grid-3 mb-12">
            <div><span class="text-xs text-muted">Phòng ban</span><div class="fw-600">${E(req.tenPhongBan || req.maPhongBan)}</div></div>
            <div><span class="text-xs text-muted">Người đề nghị</span><div class="fw-600">${E(req.tenNvYeuCau || req.maNvYeuCau)}</div></div>
            <div><span class="text-xs text-muted">Trạng thái</span><div>${Ui.renderBadge(req.trangThai)}</div></div>
            <div><span class="text-xs text-muted">Ngày lập</span><div>${Ui.formatDateTime(req.ngayYeuCau)}</div></div>
            <div><span class="text-xs text-muted">Ngày mong muốn nhận</span><div>${Ui.formatDate(req.ngayMongMuonNhan)}</div></div>
          </div>
          <div class="mb-12"><strong>Mục đích:</strong> ${E(req.mucDichSuDung)}</div>
          ${req.canhBaoHanMuc ? `<div class="alert-inline alert-warning"><strong>Cảnh báo hạn mức (BR35):</strong> ${E(req.canhBaoHanMuc)}</div>` : ''}
          ${req.lyDoTuChoi ? `<div class="alert-inline alert-danger"><strong>Lý do từ chối:</strong> ${E(req.lyDoTuChoi)}</div>` : ''}

          <h4 class="mb-8">Chi tiết vật tư yêu cầu</h4>
          <div class="table-wrap mb-16">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Mã VT</th>
                  <th>Tên vật tư</th>
                  <th class="text-right">SL Yêu cầu</th>
                  <th class="text-right">SL Duyệt</th>
                  <th class="text-right">Tồn khả dụng</th>
                  <th>Ghi chú</th>
                </tr>
              </thead>
              <tbody>
                ${chiTiet.map((c) => `
                  <tr>
                    <td class="mono fw-600">${E(c.maVt)}</td>
                    <td>${E(c.tenVt || c.maVt)}</td>
                    <td class="text-right">${Ui.formatNumber(c.soLuongYeuCau)}</td>
                    <td class="text-right fw-700 text-success">${Ui.formatNumber(c.soLuongDuyet)}</td>
                    <td class="text-right mono">${Ui.formatNumber(c.tonKhaDung)}</td>
                    <td class="text-sm text-muted">${E(c.ghiChu || '—')}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>

          <h4 class="mb-8">Tiến trình &amp; Lịch sử phê duyệt</h4>
          ${history.length === 0 ? '<div class="empty-mini">Chưa có quyết định phê duyệt</div>' : `
            <div class="timeline">
              ${history.map((h) => `
                <div class="timeline-item">
                  <div class="timeline-title">${Ui.renderBadge(h.quyetDinh)} · ${E(h.tenNvDuyet || h.maNvDuyet)}</div>
                  <div class="timeline-meta">${Ui.formatDateTime(h.thoiDiem)} — ${E(h.ghiChu || '')}</div>
                </div>
              `).join('')}
            </div>
          `}
        `,
        footerHtml: '<button type="button" class="btn btn-outline" id="rd-close">Đóng</button>',
        onMount: () => document.getElementById('rd-close').addEventListener('click', () => Ui.closeModal())
      });
    } catch (err) {
      Ui.toast('danger', 'Lỗi tải chi tiết yêu cầu', err.message);
    }
  }

  // ==================== UC04: APPROVAL QUEUE ====================
  async function renderApprovals(container, ctx) {
    if (!hasRole(ctx.user, 'ROLE_WAREHOUSE_MGR')) {
      container.innerHTML = '<div class="alert-inline alert-danger">Phân hệ UC04 yêu cầu quyền ROLE_WAREHOUSE_MGR.</div>';
      return;
    }

    const [pending, warehouses] = await Promise.all([
      Api.getPendingApprovals().then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList)
    ]);

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>UC04 — Thẩm định &amp; Phê duyệt Yêu cầu Cấp phát</h1>
          <p>Hàng đợi trạng thái <code>CHO_DUYET</code> — Hỗ trợ duyệt toàn phần, duyệt một phần (giữ chỗ ACID) hoặc từ chối (BR37).</p>
        </div>
        <button type="button" class="btn btn-outline btn-sm" id="btn-refresh-approvals">${Ui.icon('refresh')} Làm mới</button>
      </div>

      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Hàng đợi chờ thẩm định (${pending.length})</h2>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã YC</th>
                <th>Phòng ban</th>
                <th>Người đề nghị</th>
                <th>Ngày cần</th>
                <th>Mục đích sử dụng</th>
                <th>Trạng thái</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              ${pending.length === 0 ? '<tr><td colspan="7" class="empty-mini">Không có yêu cầu nào đang chờ phê duyệt</td></tr>' : pending.map((r) => `
                <tr>
                  <td class="mono fw-600">${E(r.maYeuCau)}</td>
                  <td>${E(r.tenPhongBan || r.maPhongBan)}</td>
                  <td>${E(r.tenNvYeuCau || r.maNvYeuCau)}</td>
                  <td>${Ui.formatDate(r.ngayMongMuonNhan)}</td>
                  <td class="text-sm">${E(r.mucDichSuDung)}</td>
                  <td>${Ui.renderBadge(r.trangThai)}</td>
                  <td class="text-right">
                    <button type="button" class="btn btn-primary btn-sm btn-decide-req" data-id="${A(r.maYeuCau)}">Thẩm định / Duyệt</button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    document.getElementById('btn-refresh-approvals').addEventListener('click', () => renderApprovals(container, ctx));

    container.querySelectorAll('.btn-decide-req').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        try {
          const req = await Api.getRequest(ma);
          const chiTiet = req.chiTiet || req.items || [];
          const defaultKho = (warehouses[0] && warehouses[0].maKho) || 'KHO-TT-01';
          let stocksInKho = Ui.extractList(await Api.getStocks({ maKho: defaultKho }).catch(() => []));

          function getAvail(maVt, fallback) {
            const st = stocksInKho.find((x) => x.maVt === maVt);
            if (!st) return fallback || 0;
            return st.soLuongKhaDung != null ? st.soLuongKhaDung : Math.max(0, (st.soLuongThucTe || 0) - (st.soLuongDaGiuCho || 0));
          }

          Ui.openModal({
            title: `Thẩm định Yêu cầu ${req.maYeuCau}`,
            size: 'lg',
            bodyHtml: `
              <form id="decide-form">
                <div class="form-grid-2">
                  <div class="form-group">
                    <label>Kho xuất cấp phát (để giữ chỗ tồn kho) *</label>
                    <select name="maKho" id="dec-kho" class="form-control" required>
                      ${warehouses.map((w) => `<option value="${A(w.maKho)}" ${w.maKho === defaultKho ? 'selected' : ''}>${E(w.maKho)} - ${E(w.tenKho)}</option>`).join('')}
                    </select>
                  </div>
                  <div class="form-group">
                    <label>Quyết định thẩm định *</label>
                    <select name="quyetDinh" id="dec-type" class="form-control" required>
                      <option value="DUYET_TOAN_PHAN">DUYET_TOAN_PHAN — Duyệt toàn phần</option>
                      <option value="DUYET_MOT_PHAN">DUYET_MOT_PHAN — Duyệt một phần</option>
                      <option value="TU_CHOI">TU_CHOI — Từ chối yêu cầu</option>
                    </select>
                  </div>
                </div>

                <div class="table-wrap mb-12">
                  <table class="data-table">
                    <thead>
                      <tr>
                        <th>Mã VT</th>
                        <th>Tên vật tư</th>
                        <th class="text-right">SL Yêu cầu</th>
                        <th class="text-right">Tồn khả dụng</th>
                        <th class="text-right" style="width:140px">SL Phê duyệt</th>
                      </tr>
                    </thead>
                    <tbody id="dec-lines-body">
                      ${chiTiet.map((c) => {
                        const avail = getAvail(c.maVt, c.tonKhaDung);
                        const reqQty = Number(c.soLuongYeuCau) || 0;
                        return `
                          <tr data-vt="${A(c.maVt)}">
                            <td class="mono fw-600">${E(c.maVt)}</td>
                            <td>${E(c.tenVt || c.maVt)}</td>
                            <td class="text-right fw-600">${Ui.formatNumber(reqQty)}</td>
                            <td class="text-right mono dec-avail">${Ui.formatNumber(avail)}</td>
                            <td class="text-right">
                              <input type="number" min="0" max="${reqQty}" value="${reqQty}" class="form-control dec-qty text-right" data-req="${reqQty}">
                            </td>
                          </tr>
                        `;
                      }).join('')}
                    </tbody>
                  </table>
                </div>

                <div class="form-group hidden" id="dec-reject-wrap">
                  <label>Lý do từ chối (Bắt buộc khi TU_CHOI theo BR37) *</label>
                  <textarea name="lyDoTuChoi" id="dec-reject-reason" class="form-control" placeholder="Nêu rõ lý do từ chối..."></textarea>
                </div>
                <div class="form-group">
                  <label>Ghi chú phê duyệt</label>
                  <input name="ghiChu" class="form-control" placeholder="Ghi chú lưu lịch sử phê duyệt">
                </div>
              </form>
            `,
            footerHtml: `
              <button type="button" class="btn btn-outline" id="dec-cancel">Hủy</button>
              <button type="button" class="btn btn-primary" id="dec-submit">Xác nhận quyết định</button>
            `,
            onMount: () => {
              const decType = document.getElementById('dec-type');
              const rejectWrap = document.getElementById('dec-reject-wrap');
              const qtyInputs = Array.from(document.querySelectorAll('.dec-qty'));

              function syncMode() {
                const mode = decType.value;
                rejectWrap.classList.toggle('hidden', mode !== 'TU_CHOI');
                qtyInputs.forEach((inp) => {
                  if (mode === 'DUYET_TOAN_PHAN') {
                    inp.value = inp.getAttribute('data-req');
                    inp.readOnly = true;
                  } else if (mode === 'TU_CHOI') {
                    inp.value = '0';
                    inp.readOnly = true;
                  } else {
                    inp.readOnly = false;
                  }
                });
              }
              syncMode();
              decType.addEventListener('change', syncMode);

              document.getElementById('dec-kho').addEventListener('change', async (e) => {
                stocksInKho = Ui.extractList(await Api.getStocks({ maKho: e.target.value }).catch(() => []));
                document.querySelectorAll('#dec-lines-body tr').forEach((tr) => {
                  const vt = tr.getAttribute('data-vt');
                  tr.querySelector('.dec-avail').textContent = Ui.formatNumber(getAvail(vt, 0));
                });
              });

              document.getElementById('dec-cancel').addEventListener('click', () => Ui.closeModal());
              document.getElementById('dec-submit').addEventListener('click', async () => {
                const mode = decType.value;
                const lyDoTuChoi = document.getElementById('dec-reject-reason').value.trim();
                if (mode === 'TU_CHOI' && !lyDoTuChoi) {
                  Ui.toast('warning', 'Thiếu lý do (BR37)', 'Vui lòng nhập lý do từ chối');
                  return;
                }
                const itemsPayload = Array.from(document.querySelectorAll('#dec-lines-body tr')).map((tr) => ({
                  maVt: tr.getAttribute('data-vt'),
                  soLuongDuyet: Number(tr.querySelector('.dec-qty').value || 0)
                }));
                try {
                  await Api.decideRequest(ma, {
                    maKho: document.getElementById('dec-kho').value,
                    quyetDinh: mode,
                    lyDoTuChoi: mode === 'TU_CHOI' ? lyDoTuChoi : null,
                    ghiChu: document.querySelector('#decide-form [name="ghiChu"]').value.trim(),
                    items: itemsPayload
                  });
                  Ui.closeModal(true);
                  Ui.toast('success', 'Đã xử lý', `Đã lưu quyết định ${mode} cho ${ma}`);
                  await renderApprovals(container, ctx);
                  if (ctx.refreshNotifications) ctx.refreshNotifications();
                } catch (err) {
                  Ui.toast('danger', 'Không thể phê duyệt', err.message);
                }
              });
            }
          });
        } catch (err) {
          Ui.toast('danger', 'Lỗi tải phiếu yêu cầu', err.message);
        }
      });
    });
  }

  global.WmsPagesCore = {
    renderDashboard,
    renderAdmin,
    renderCatalog,
    renderRequests,
    renderApprovals
  };
})(window);
