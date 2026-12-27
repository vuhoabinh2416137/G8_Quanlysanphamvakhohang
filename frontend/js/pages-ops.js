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

  // ==================== UC05: IMPORTS & TRANSFERS ====================
  async function renderImports(container, ctx) {
    const canCreate = hasRole(ctx.user, 'ROLE_WAREHOUSE_STAFF');
    const [imports, warehouses, items] = await Promise.all([
      Api.getImports().then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList),
      Api.getItems({ trangThai: 'DANG_SU_DUNG' }).then(Ui.extractList).catch(() => [])
    ]);

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>UC05 — Quản lý Nhập kho &amp; Điều chuyển đến</h1>
          <p>Lập phiếu <code>PNK-YYYYMMDD-XXX</code>, ghi nhận vị trí kệ 4 tầng và cập nhật Sổ cái Thẻ kho (+).</p>
        </div>
        <div class="page-actions">
          ${canCreate ? `<button type="button" class="btn btn-primary" id="btn-new-import">${Ui.icon('plus')} Lập phiếu nhập kho</button>` : ''}
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Danh sách Phiếu nhập kho (${imports.length})</h2>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã phiếu nhập</th>
                <th>Kho nhận</th>
                <th>Kho nguồn</th>
                <th>Lý do nhập</th>
                <th>Thủ kho</th>
                <th>Ngày nhập</th>
                <th>Trạng thái</th>
                <th class="text-right">Chi tiết</th>
              </tr>
            </thead>
            <tbody>
              ${imports.length === 0 ? '<tr><td colspan="8" class="empty-mini">Chưa có phiếu nhập kho</td></tr>' : imports.map((p) => `
                <tr>
                  <td class="mono fw-600">${E(p.maPhieuNhap || p.maPhieu)}</td>
                  <td>${E(p.tenKho || p.maKho)}</td>
                  <td class="mono">${E(p.tenKhoNguon || p.maKhoNguon || '—')}</td>
                  <td>${Ui.renderBadge(p.lyDoNhap)}</td>
                  <td>${E(p.tenNvNhap || p.maNvNhap || '—')}</td>
                  <td class="text-sm">${Ui.formatDateTime(p.ngayNhap || p.ngayLap)}</td>
                  <td>${Ui.renderBadge(p.trangThai)}</td>
                  <td class="text-right">
                    <button type="button" class="btn btn-outline btn-sm btn-view-pnk" data-id="${A(p.maPhieuNhap || p.maPhieu)}">Xem</button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelectorAll('.btn-view-pnk').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        try {
          const p = await Api.getImport(ma);
          const lines = p.items || [];
          Ui.openModal({
            title: `Phiếu nhập kho — ${p.maPhieuNhap || p.maPhieu}`,
            size: 'lg',
            bodyHtml: `
              <div class="form-grid-3 mb-12">
                <div><span class="text-xs text-muted">Kho nhận</span><div class="fw-600">${E(p.tenKho || p.maKho)}</div></div>
                <div><span class="text-xs text-muted">Lý do nhập</span><div>${Ui.renderBadge(p.lyDoNhap)}</div></div>
                <div><span class="text-xs text-muted">Ngày nhập</span><div>${Ui.formatDateTime(p.ngayNhap || p.ngayLap)}</div></div>
                <div><span class="text-xs text-muted">Kho nguồn</span><div class="mono">${E(p.tenKhoNguon || p.maKhoNguon || '—')}</div></div>
                <div><span class="text-xs text-muted">Người lập</span><div>${E(p.tenNvNhap || p.maNvNhap || '—')}</div></div>
                <div><span class="text-xs text-muted">Trạng thái</span><div>${Ui.renderBadge(p.trangThai)}</div></div>
              </div>
              ${p.ghiChu ? `<div class="mb-12 text-sm"><strong>Ghi chú:</strong> ${E(p.ghiChu)}</div>` : ''}
              <div class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr><th>Mã VT</th><th>Tên vật tư</th><th>Vị trí 4 tầng</th><th class="text-right">SL Giao</th><th class="text-right">SL Thực nhận</th><th>Ghi chú</th></tr>
                  </thead>
                  <tbody>
                    ${lines.map((l) => `
                      <tr>
                        <td class="mono fw-600">${E(l.maVt)}</td>
                        <td>${E(l.tenVt || l.maVt)}</td>
                        <td>${l.maViTri ? `<span class="shelf-pill">${E(l.maViTri)}</span>` : '—'}</td>
                        <td class="text-right">${Ui.formatNumber(l.soLuongGiao)}</td>
                        <td class="text-right fw-700 text-success">${Ui.formatNumber(l.soLuongThucNhan)}</td>
                        <td class="text-sm text-muted">${E(l.ghiChu || '—')}</td>
                      </tr>
                    `).join('')}
                  </tbody>
                </table>
              </div>
            `,
            footerHtml: '<button type="button" class="btn btn-outline" id="pnk-d-print">In / Lưu PDF</button><button type="button" class="btn btn-outline" id="pnk-d-close">Đóng</button>',
            onMount: () => {
              document.getElementById('pnk-d-close').addEventListener('click', () => Ui.closeModal());
              document.getElementById('pnk-d-print').addEventListener('click', () => {
                const code = p.maPhieuNhap || p.maPhieu;
                Ui.printDocument(
                  `Phiếu Nhập Kho — ${code}`,
                  `<div class="meta">
                    <div><strong>Mã phiếu:</strong> <span class="mono">${E(code)}</span></div>
                    <div><strong>Ngày nhập:</strong> ${Ui.formatDateTime(p.ngayNhap || p.ngayLap)}</div>
                    <div><strong>Kho nhận:</strong> ${E(p.tenKho || p.maKho)}</div>
                    <div><strong>Lý do nhập:</strong> ${E(p.lyDoNhap)}</div>
                    <div><strong>Kho nguồn:</strong> ${E(p.tenKhoNguon || p.maKhoNguon || '—')}</div>
                    <div><strong>Người lập:</strong> ${E(p.tenNvNhap || p.maNvNhap || '—')}</div>
                  </div>
                  <table><thead><tr><th>Mã VT</th><th>Tên vật tư</th><th>Vị trí</th><th class="text-right">SL Giao</th><th class="text-right">Thực nhận</th></tr></thead>
                  <tbody>${lines.map((l) => `<tr><td class="mono">${E(l.maVt)}</td><td>${E(l.tenVt || l.maVt)}</td><td class="mono">${E(l.maViTri || '—')}</td><td class="text-right">${Ui.formatNumber(l.soLuongGiao)}</td><td class="text-right">${Ui.formatNumber(l.soLuongThucNhan)}</td></tr>`).join('')}</tbody></table>
                  <div class="sign-row"><div><strong>Người giao hàng</strong><br><br><br>Ký tên</div><div><strong>Thủ kho nhận</strong><br><br><br>${E(p.tenNvNhap || '')}</div></div>`
                );
              });
            }
          });
        } catch (err) {
          Ui.toast('danger', 'Lỗi tải phiếu nhập', err.message);
        }
      });
    });

    if (!canCreate) return;
    document.getElementById('btn-new-import').addEventListener('click', () => {
      function locsForKho(maKho) {
        const w = warehouses.find((x) => x.maKho === maKho);
        return (w && (w.locations || w.viTriKho)) || [];
      }

      Ui.openModal({
        title: 'Lập Phiếu nhập kho mới (UC05)',
        size: 'lg',
        bodyHtml: `
          <form id="pnk-form">
            <div class="form-grid-3">
              <div class="form-group">
                <label>Kho nhập *</label>
                <select name="maKho" id="pnk-kho" class="form-control" required>
                  ${warehouses.map((w) => `<option value="${A(w.maKho)}">${E(w.maKho)} - ${E(w.tenKho)}</option>`).join('')}
                </select>
              </div>
              <div class="form-group">
                <label>Lý do nhập *</label>
                <select name="lyDoNhap" id="pnk-reason" class="form-control" required>
                  <option value="PHAN_BO_CAP_TREN">PHAN_BO_CAP_TREN — Phân bổ cấp trên</option>
                  <option value="HOAN_NHAP_PHONG_BAN">HOAN_NHAP_PHONG_BAN — Hoàn nhập phòng ban</option>
                  <option value="CHUYEN_KHO_DEN">CHUYEN_KHO_DEN — Chuyển kho đến</option>
                </select>
              </div>
              <div class="form-group hidden" id="pnk-src-wrap">
                <label>Kho nguồn (khi chuyển kho đến) *</label>
                <select name="maKhoNguon" id="pnk-src-kho" class="form-control">
                  <option value="">-- Chọn kho nguồn --</option>
                  ${warehouses.map((w) => `<option value="${A(w.maKho)}">${E(w.maKho)} - ${E(w.tenKho)}</option>`).join('')}
                </select>
              </div>
            </div>
            <div class="form-group">
              <label>Ghi chú chứng từ</label>
              <input name="ghiChu" class="form-control" placeholder="Diễn giải lô hàng / nguồn phân bổ nội bộ...">
            </div>
            <div class="flex items-center justify-between mb-8">
              <strong>Danh sách vật tư nhập (BR16: chỉ vật tư DANG_SU_DUNG)</strong>
              <button type="button" class="btn btn-outline btn-sm" id="pnk-add-line">${Ui.icon('plus')} Thêm dòng</button>
            </div>
            <div id="pnk-lines"></div>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="pnk-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="pnk-save">Xác nhận nhập kho</button>
        `,
        onMount: () => {
          const khoSel = document.getElementById('pnk-kho');
          const reasonSel = document.getElementById('pnk-reason');
          const srcWrap = document.getElementById('pnk-src-wrap');
          const linesEl = document.getElementById('pnk-lines');

          function locOptionsHtml(maKho) {
            const locs = locsForKho(maKho);
            return '<option value="">-- Vị trí kệ --</option>' + locs.map((l) => `<option value="${A(l.maViTri)}">${E(l.maViTri)}</option>`).join('');
          }

          function addLine() {
            const row = document.createElement('div');
            row.className = 'form-grid-4 mb-8 pnk-line-row';
            row.innerHTML = `
              <select class="form-control pnk-vt" required>
                ${items.map((it) => `<option value="${A(it.maVt)}">${E(it.maVt)} - ${E(it.tenVt)}</option>`).join('')}
              </select>
              <select class="form-control pnk-loc">${locOptionsHtml(khoSel.value)}</select>
              <input type="number" min="1" value="1" class="form-control pnk-giao" title="Số lượng giao" placeholder="SL giao" required>
              <div class="flex gap-8">
                <input type="number" min="1" value="1" class="form-control pnk-nhan" title="SL thực nhận" placeholder="Thực nhận" required>
                <button type="button" class="btn btn-outline btn-sm text-danger pnk-rm">&times;</button>
              </div>
            `;
            row.querySelector('.pnk-rm').addEventListener('click', () => {
              if (linesEl.querySelectorAll('.pnk-line-row').length > 1) row.remove();
            });
            linesEl.appendChild(row);
          }

          addLine();
          reasonSel.addEventListener('change', () => {
            srcWrap.classList.toggle('hidden', reasonSel.value !== 'CHUYEN_KHO_DEN');
          });
          khoSel.addEventListener('change', () => {
            const opts = locOptionsHtml(khoSel.value);
            linesEl.querySelectorAll('.pnk-loc').forEach((sel) => { sel.innerHTML = opts; });
          });
          document.getElementById('pnk-add-line').addEventListener('click', addLine);
          document.getElementById('pnk-cancel').addEventListener('click', () => Ui.closeModal());

          document.getElementById('pnk-save').addEventListener('click', async () => {
            const form = document.getElementById('pnk-form');
            if (!form.reportValidity()) return;
            const srcKho = document.getElementById('pnk-src-kho').value;
            if (reasonSel.value === 'CHUYEN_KHO_DEN') {
              if (!srcKho) {
                Ui.toast('warning', 'Thiếu kho nguồn (BR14)', 'Nhập điều chuyển bắt buộc chọn kho nguồn');
                return;
              }
              if (srcKho === khoSel.value) {
                Ui.toast('warning', 'Trùng kho', 'Kho nhập và kho nguồn không được trùng nhau');
                return;
              }
            }
            const itemRows = Array.from(linesEl.querySelectorAll('.pnk-line-row')).map((r) => ({
              maVt: r.querySelector('.pnk-vt').value,
              maViTri: r.querySelector('.pnk-loc').value || null,
              soLuongGiao: Number(r.querySelector('.pnk-giao').value),
              soLuongThucNhan: Number(r.querySelector('.pnk-nhan').value),
              ghiChu: ''
            }));
            try {
              const res = await Api.createImport({
                maKho: khoSel.value,
                maKhoNguon: reasonSel.value === 'CHUYEN_KHO_DEN' ? (document.getElementById('pnk-src-kho').value || null) : null,
                lyDoNhap: reasonSel.value,
                ghiChu: form.ghiChu.value.trim(),
                items: itemRows
              });
              Ui.closeModal(true);
              Ui.toast('success', 'Đã nhập kho', `Phiếu ${res && (res.maPhieuNhap || res.maPhieu) ? (res.maPhieuNhap || res.maPhieu) : 'PNK'} đã ghi nhận tồn kho`);
              await renderImports(container, ctx);
              if (ctx.refreshNotifications) ctx.refreshNotifications();
            } catch (err) {
              Ui.toast('danger', 'Lỗi lập phiếu nhập', err.message);
            }
          });
        }
      });
    });
  }

  // ==================== UC06: EXPORTS & BBBG HANDOVER ====================
  async function renderExports(container, ctx) {
    const canCreate = hasRole(ctx.user, 'ROLE_WAREHOUSE_STAFF');
    const canHandover = hasAnyRole(ctx.user, ['ROLE_WAREHOUSE_STAFF', 'ROLE_DEPT_STAFF']);

    const [exportsList, warehouses, depts, items] = await Promise.all([
      Api.getExports().then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList),
      Api.getLookupDepartments().then(Ui.extractList).catch(() => []),
      Api.getItems({ trangThai: 'DANG_SU_DUNG' }).then(Ui.extractList).catch(() => [])
    ]);

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>UC06 — Quản lý Xuất kho &amp; Bàn giao (BBBG)</h1>
          <p>Lập phiếu <code>PXK-YYYYMMDD-XXX</code> theo yêu cầu đã duyệt, giải phóng giữ chỗ và ký nhận BBBG hai bên.</p>
        </div>
        <div class="page-actions">
          ${canCreate ? `<button type="button" class="btn btn-primary" id="btn-new-export">${Ui.icon('plus')} Lập phiếu xuất kho</button>` : ''}
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Danh sách Phiếu xuất kho (${exportsList.length})</h2>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã PXK</th>
                <th>Kho xuất</th>
                <th>Lý do xuất</th>
                <th>YC / Đích nhận</th>
                <th>Mã BBBG</th>
                <th>Ký nhận 2 bên</th>
                <th>Ngày xuất</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              ${exportsList.length === 0 ? '<tr><td colspan="8" class="empty-mini">Chưa có phiếu xuất kho</td></tr>' : exportsList.map((p) => {
                const code = p.maPhieuXuat || p.maPhieu;
                const dest = p.maYeuCau ? `${p.maYeuCau} (${p.maPhongBanNhan || ''})` : (p.maKhoNhan || p.maPhongBanNhan || '—');
                const needHandover = p.lyDoXuat === 'CAP_PHAT_NOI_BO' && p.trangThai === 'MOI_TAO' && !p.xacNhanHaiBen;
                return `
                  <tr>
                    <td class="mono fw-600">${E(code)}</td>
                    <td>${E(p.tenKho || p.maKho)}</td>
                    <td>${Ui.renderBadge(p.lyDoXuat)}</td>
                    <td class="mono text-sm">${E(dest)}</td>
                    <td class="mono">${E(p.maBbbg || '—')}</td>
                    <td>${p.trangThai === 'DA_HUY' ? '<span class="badge badge-danger">Đã hủy</span>' : (p.xacNhanHaiBen ? '<span class="badge badge-success">Đã ký nhận</span>' : (p.lyDoXuat === 'CAP_PHAT_NOI_BO' ? '<span class="badge badge-warning">Chờ ký BBBG</span>' : '—'))}</td>
                    <td class="text-sm">${Ui.formatDateTime(p.ngayXuat || p.ngayLap)}</td>
                    <td class="text-right">
                      <button type="button" class="btn btn-outline btn-sm btn-view-pxk" data-id="${A(code)}">Xem</button>
                      ${needHandover && canHandover ? `<button type="button" class="btn btn-success btn-sm btn-handover-pxk" data-id="${A(code)}">Ký nhận BBBG</button>` : ''}
                      ${needHandover && canCreate ? `<button type="button" class="btn btn-outline btn-sm text-danger btn-cancel-pxk" data-id="${A(code)}">Hủy giao</button>` : ''}
                    </td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelectorAll('.btn-view-pxk').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        try {
          const p = await Api.getExport(ma);
          const lines = p.items || [];
          Ui.openModal({
            title: `Phiếu xuất kho — ${p.maPhieuXuat || p.maPhieu}`,
            size: 'lg',
            bodyHtml: `
              <div class="form-grid-3 mb-12">
                <div><span class="text-xs text-muted">Kho xuất</span><div class="fw-600">${E(p.tenKho || p.maKho)}</div></div>
                <div><span class="text-xs text-muted">Lý do xuất</span><div>${Ui.renderBadge(p.lyDoXuat)}</div></div>
                <div><span class="text-xs text-muted">Ngày xuất</span><div>${Ui.formatDateTime(p.ngayXuat || p.ngayLap)}</div></div>
                <div><span class="text-xs text-muted">Yêu cầu liên kết</span><div class="mono">${E(p.maYeuCau || '—')}</div></div>
                <div><span class="text-xs text-muted">Biên bản bàn giao</span><div class="mono fw-600">${E(p.maBbbg || '—')}</div></div>
                <div><span class="text-xs text-muted">Xác nhận hai bên</span><div>${p.xacNhanHaiBen ? `<span class="badge badge-success">Đã ký (${Ui.formatDateTime(p.thoiGianKyNhan)})</span>` : '<span class="badge badge-warning">Chưa ký</span>'}</div></div>
              </div>
              <div class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr><th>Mã VT</th><th>Tên vật tư</th><th>Vị trí</th><th class="text-right">SL Duyệt</th><th class="text-right">SL Thực xuất</th><th>Ghi chú</th></tr>
                  </thead>
                  <tbody>
                    ${lines.map((l) => `
                      <tr>
                        <td class="mono fw-600">${E(l.maVt)}</td>
                        <td>${E(l.tenVt || l.maVt)}</td>
                        <td>${l.maViTri ? `<span class="shelf-pill">${E(l.maViTri)}</span>` : '—'}</td>
                        <td class="text-right">${Ui.formatNumber(l.soLuongDuyet)}</td>
                        <td class="text-right fw-700">${Ui.formatNumber(l.soLuongThucXuat)}</td>
                        <td class="text-sm text-muted">${E(l.ghiChu || '—')}</td>
                      </tr>
                    `).join('')}
                  </tbody>
                </table>
              </div>
            `,
            footerHtml: '<button type="button" class="btn btn-outline" id="pxk-d-print">In PXK &amp; BBBG</button><button type="button" class="btn btn-outline" id="pxk-d-close">Đóng</button>',
            onMount: () => {
              document.getElementById('pxk-d-close').addEventListener('click', () => Ui.closeModal());
              document.getElementById('pxk-d-print').addEventListener('click', () => {
                const code = p.maPhieuXuat || p.maPhieu;
                Ui.printDocument(
                  `Phiếu Xuất Kho & BBBG — ${code}`,
                  `<div class="meta">
                    <div><strong>Mã PXK:</strong> <span class="mono">${E(code)}</span></div>
                    <div><strong>Mã BBBG:</strong> <span class="mono">${E(p.maBbbg || '—')}</span></div>
                    <div><strong>Kho xuất:</strong> ${E(p.tenKho || p.maKho)}</div>
                    <div><strong>Lý do xuất:</strong> ${E(p.lyDoXuat)}</div>
                    <div><strong>Đơn vị nhận:</strong> ${E(p.tenPhongBanNhan || p.maPhongBanNhan || p.tenKhoNhan || p.maKhoNhan || '—')}</div>
                    <div><strong>Ngày xuất:</strong> ${Ui.formatDateTime(p.ngayXuat || p.ngayLap)}</div>
                  </div>
                  <table><thead><tr><th>Mã VT</th><th>Tên vật tư</th><th>Vị trí</th><th class="text-right">SL Duyệt</th><th class="text-right">Thực xuất</th></tr></thead>
                  <tbody>${lines.map((l) => `<tr><td class="mono">${E(l.maVt)}</td><td>${E(l.tenVt || l.maVt)}</td><td class="mono">${E(l.maViTri || '—')}</td><td class="text-right">${Ui.formatNumber(l.soLuongDuyet)}</td><td class="text-right">${Ui.formatNumber(l.soLuongThucXuat)}</td></tr>`).join('')}</tbody></table>
                  <div class="sign-row"><div><strong>Thủ kho xuất</strong><br><br><br>${E(p.tenNvXuat || '')}</div><div><strong>Đại diện bên nhận</strong><br><br><br>${p.xacNhanHaiBen ? 'Đã ký nhận ' + Ui.formatDateTime(p.thoiGianKyNhan) : 'Ký tên'}</div></div>`
                );
              });
            }
          });
        } catch (err) {
          Ui.toast('danger', 'Lỗi tải phiếu xuất', err.message);
        }
      });
    });

    container.querySelectorAll('.btn-handover-pxk').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        const ok = await Ui.confirmDialog({
          title: 'Xác nhận ký nhận Biên bản Bàn giao (BBBG)',
          message: `Xác nhận đại diện phòng ban & thủ kho đã ký nhận đủ vật tư trên phiếu ${ma}? Hệ thống sẽ trừ tồn kho nguyên tử và chuyển yêu cầu sang HOAN_THANH.`,
          confirmText: 'Ký nhận BBBG'
        });
        if (!ok) return;
        try {
          await Api.handoverExport(ma);
          Ui.toast('success', 'Hoàn tất bàn giao', `Phiếu ${ma} đã trừ tồn và xác nhận ký nhận hai bên`);
          await renderExports(container, ctx);
          if (ctx.refreshNotifications) ctx.refreshNotifications();
        } catch (err) {
          Ui.toast('danger', 'Lỗi ký nhận BBBG', err.message);
        }
      });
    });

    container.querySelectorAll('.btn-cancel-pxk').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        const ok = await Ui.confirmDialog({
          title: 'Hủy phiếu xuất chờ bàn giao (UC06 E4)',
          message: `Xác nhận hủy phiếu ${ma}? Toàn bộ số lượng đã giữ chỗ sẽ được giải phóng.`,
          confirmText: 'Hủy phiếu xuất',
          danger: true
        });
        if (!ok) return;
        try {
          await Api.cancelExport(ma);
          Ui.toast('success', 'Đã hủy giao nhận', `Đã hủy ${ma} và giải phóng giữ chỗ tồn kho`);
          await renderExports(container, ctx);
          if (ctx.refreshNotifications) ctx.refreshNotifications();
        } catch (err) {
          Ui.toast('danger', 'Không thể hủy phiếu xuất', err.message);
        }
      });
    });

    if (!canCreate) return;
    document.getElementById('btn-new-export').addEventListener('click', async () => {
      const approvedReqs = Ui.extractList(await Api.getRequests({ trangThai: 'DA_DUYET' }).catch(() => []));

      function locsForKho(maKho) {
        const w = warehouses.find((x) => x.maKho === maKho);
        return (w && (w.locations || w.viTriKho)) || [];
      }

      Ui.openModal({
        title: 'Lập Phiếu xuất kho mới (UC06)',
        size: 'lg',
        bodyHtml: `
          <form id="pxk-form">
            <div class="form-grid-2">
              <div class="form-group">
                <label>Kho xuất *</label>
                <select name="maKho" id="pxk-kho" class="form-control" required>
                  ${warehouses.map((w) => `<option value="${A(w.maKho)}">${E(w.maKho)} - ${E(w.tenKho)}</option>`).join('')}
                </select>
              </div>
              <div class="form-group">
                <label>Lý do xuất *</label>
                <select name="lyDoXuat" id="pxk-reason" class="form-control" required>
                  <option value="CAP_PHAT_NOI_BO">CAP_PHAT_NOI_BO — Cấp phát theo Yêu cầu đã duyệt</option>
                  <option value="CHUYEN_KHO_DI">CHUYEN_KHO_DI — Điều chuyển đi kho khác</option>
                  <option value="THANH_LY_HUY">THANH_LY_HUY — Thanh lý / Hủy vật tư hỏng</option>
                </select>
              </div>
            </div>

            <div id="pxk-yc-wrap" class="form-grid-2">
              <div class="form-group">
                <label>Yêu cầu cấp phát (DA_DUYET, BR22) *</label>
                <select name="maYeuCau" id="pxk-yc" class="form-control">
                  <option value="">-- Chọn phiếu YC đã duyệt --</option>
                  ${approvedReqs.map((r) => `<option value="${A(r.maYeuCau)}">${E(r.maYeuCau)} (${E(r.maPhongBan)})</option>`).join('')}
                </select>
              </div>
              <div class="form-group">
                <label>Phòng ban nhận</label>
                <select name="maPhongBanNhan" id="pxk-pb" class="form-control">
                  <option value="">-- Chọn phòng ban --</option>
                  ${depts.map((d) => `<option value="${A(d.maPhongBan)}">${E(d.maPhongBan)} - ${E(d.tenPhongBan)}</option>`).join('')}
                </select>
              </div>
            </div>

            <div id="pxk-dest-kho-wrap" class="form-group hidden">
              <label>Kho nhận điều chuyển *</label>
              <select name="maKhoNhan" id="pxk-dest-kho" class="form-control">
                <option value="">-- Chọn kho nhận --</option>
                ${warehouses.map((w) => `<option value="${A(w.maKho)}">${E(w.maKho)} - ${E(w.tenKho)}</option>`).join('')}
              </select>
            </div>

            <div class="form-group">
              <label>Ghi chú phiếu xuất</label>
              <input name="ghiChu" class="form-control" placeholder="Thông tin bàn giao / phương tiện vận chuyển...">
            </div>

            <div class="flex items-center justify-between mb-8">
              <strong>Chi tiết xuất kho (BR38: Thực xuất &le; Duyệt)</strong>
              <button type="button" class="btn btn-outline btn-sm" id="pxk-add-line">${Ui.icon('plus')} Thêm dòng</button>
            </div>
            <div id="pxk-lines"></div>

            <label class="flex items-center gap-8 mt-12" id="pxk-sign-wrap" style="cursor:pointer">
              <input type="checkbox" id="pxk-sign-now"> Ký xác nhận bàn giao hai bên ngay (chuyển YC sang <code>HOAN_THANH</code>)
            </label>
          </form>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="pxk-cancel">Hủy</button>
          <button type="button" class="btn btn-primary" id="pxk-save">Xác nhận xuất kho</button>
        `,
        onMount: () => {
          const khoSel = document.getElementById('pxk-kho');
          const reasonSel = document.getElementById('pxk-reason');
          const ycWrap = document.getElementById('pxk-yc-wrap');
          const ycSel = document.getElementById('pxk-yc');
          const pbSel = document.getElementById('pxk-pb');
          const destKhoWrap = document.getElementById('pxk-dest-kho-wrap');
          const linesEl = document.getElementById('pxk-lines');

          function locOptionsHtml(maKho) {
            const locs = locsForKho(maKho);
            return '<option value="">-- Vị trí --</option>' + locs.map((l) => `<option value="${A(l.maViTri)}">${E(l.maViTri)}</option>`).join('');
          }

          function addLine(prefill) {
            const row = document.createElement('div');
            row.className = 'form-grid-4 mb-8 pxk-line-row';
            const approvedQty = prefill ? (Number(prefill.soLuongDuyet) || 0) : 1;
            const exportQty = prefill ? Math.max(1, Number(prefill.soLuongDuyet) || 1) : 1;
            row.innerHTML = `
              <select class="form-control pxk-vt" required>
                ${items.map((it) => `<option value="${A(it.maVt)}" ${prefill && prefill.maVt === it.maVt ? 'selected' : ''}>${E(it.maVt)} - ${E(it.tenVt)}</option>`).join('')}
              </select>
              <select class="form-control pxk-loc">${locOptionsHtml(khoSel.value)}</select>
              <input type="number" min="0" value="${approvedQty}" class="form-control pxk-duyet" title="Số lượng duyệt" placeholder="SL duyệt">
              <div class="flex gap-8">
                <input type="number" min="1" value="${exportQty}" class="form-control pxk-xuat" title="SL thực xuất" placeholder="Thực xuất" required>
                <button type="button" class="btn btn-outline btn-sm text-danger pxk-rm">&times;</button>
              </div>
            `;
            row.querySelector('.pxk-rm').addEventListener('click', () => {
              if (linesEl.querySelectorAll('.pxk-line-row').length > 1) row.remove();
            });
            linesEl.appendChild(row);
          }

          addLine(null);

          const signWrap = document.getElementById('pxk-sign-wrap');
          const signCheckbox = document.getElementById('pxk-sign-now');
          reasonSel.addEventListener('change', () => {
            const r = reasonSel.value;
            ycWrap.classList.toggle('hidden', r !== 'CAP_PHAT_NOI_BO');
            destKhoWrap.classList.toggle('hidden', r !== 'CHUYEN_KHO_DI');
            signWrap.classList.toggle('hidden', r !== 'CAP_PHAT_NOI_BO');
            if (r !== 'CAP_PHAT_NOI_BO') {
              signCheckbox.checked = false;
            }
          });

          ycSel.addEventListener('change', async () => {
            const maYc = ycSel.value;
            if (!maYc) return;
            try {
              const detail = await Api.getRequest(maYc);
              if (detail.maKhoDuyet) {
                khoSel.value = detail.maKhoDuyet;
                const opts = locOptionsHtml(khoSel.value);
                linesEl.querySelectorAll('.pxk-loc').forEach((s) => { s.innerHTML = opts; });
              }
              if (detail.maPhongBan) pbSel.value = detail.maPhongBan;
              const approvedLines = (detail.chiTiet || []).filter((c) => Number(c.soLuongDuyet) > 0);
              if (approvedLines.length > 0) {
                linesEl.innerHTML = '';
                approvedLines.forEach((c) => addLine({ maVt: c.maVt, soLuongDuyet: c.soLuongDuyet }));
              }
            } catch (err) {
              Ui.toast('warning', 'Không tải được chi tiết YC', err.message);
            }
          });

          khoSel.addEventListener('change', () => {
            const opts = locOptionsHtml(khoSel.value);
            linesEl.querySelectorAll('.pxk-loc').forEach((s) => { s.innerHTML = opts; });
          });

          document.getElementById('pxk-add-line').addEventListener('click', () => addLine(null));
          document.getElementById('pxk-cancel').addEventListener('click', () => Ui.closeModal());

          document.getElementById('pxk-save').addEventListener('click', async () => {
            const form = document.getElementById('pxk-form');
            if (!form.reportValidity()) return;
            const lyDo = reasonSel.value;
            if (lyDo === 'CAP_PHAT_NOI_BO' && !ycSel.value) {
              Ui.toast('warning', 'Thiếu yêu cầu (BR22)', 'Xuất cấp phát nội bộ bắt buộc chọn Yêu cầu đã duyệt');
              return;
            }
            const destKho = document.getElementById('pxk-dest-kho').value;
            if (lyDo === 'CHUYEN_KHO_DI') {
              if (!destKho) {
                Ui.toast('warning', 'Thiếu kho nhận (BR14)', 'Xuất điều chuyển bắt buộc chọn kho nhận');
                return;
              }
              if (destKho === khoSel.value) {
                Ui.toast('warning', 'Trùng kho', 'Kho xuất và kho nhận không được trùng nhau');
                return;
              }
            }
            const itemRows = Array.from(linesEl.querySelectorAll('.pxk-line-row')).map((r) => ({
              maVt: r.querySelector('.pxk-vt').value,
              maViTri: r.querySelector('.pxk-loc').value || null,
              soLuongDuyet: Number(r.querySelector('.pxk-duyet').value || 0),
              soLuongThucXuat: Number(r.querySelector('.pxk-xuat').value || 0),
              ghiChu: ''
            }));

            try {
              const res = await Api.createExport({
                maKho: khoSel.value,
                maYeuCau: lyDo === 'CAP_PHAT_NOI_BO' ? ycSel.value : null,
                maKhoNhan: lyDo === 'CHUYEN_KHO_DI' ? (document.getElementById('pxk-dest-kho').value || null) : null,
                maPhongBanNhan: lyDo === 'CAP_PHAT_NOI_BO' ? (pbSel.value || null) : null,
                lyDoXuat: lyDo,
                xacNhanHaiBen: document.getElementById('pxk-sign-now').checked,
                ghiChu: form.ghiChu.value.trim(),
                items: itemRows
              });
              Ui.closeModal(true);
              Ui.toast('success', 'Đã xuất kho', `Phiếu ${res && (res.maPhieuXuat || res.maPhieu) ? (res.maPhieuXuat || res.maPhieu) : 'PXK'} đã hoàn tất`);
              await renderExports(container, ctx);
              if (ctx.refreshNotifications) ctx.refreshNotifications();
            } catch (err) {
              Ui.toast('danger', 'Không thể xuất kho', err.message);
            }
          });
        }
      });
    });
  }

  // ==================== UC07: INVENTORY AUDITS ====================
  async function renderAudits(container, ctx) {
    const isMgr = hasRole(ctx.user, 'ROLE_WAREHOUSE_MGR');
    const canCount = hasAnyRole(ctx.user, ['ROLE_WAREHOUSE_STAFF', 'ROLE_WAREHOUSE_MGR']);

    const [audits, warehouses] = await Promise.all([
      Api.getAudits().then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList)
    ]);

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>UC07 — Kiểm kê Kho hàng &amp; Phiếu Cân bằng (PCB)</h1>
          <p>Mở phiên <code>PKK-</code> (khóa kho BR27), kiểm đếm mù (Blind Count Sheet), giải trình chênh lệch (BR28) &amp; tự sinh phiếu cân bằng <code>PCB-</code>.</p>
        </div>
        <div class="page-actions">
          ${isMgr ? `<button type="button" class="btn btn-primary" id="btn-open-audit">${Ui.icon('plus')} Mở phiên kiểm kê</button>` : ''}
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Danh sách Phiên kiểm kê (${audits.length})</h2>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Mã phiên</th>
                <th>Kho kiểm kê</th>
                <th>Trưởng ban &amp; Thành viên</th>
                <th>Phạm vi</th>
                <th>Bắt đầu</th>
                <th>Hoàn tất</th>
                <th>Trạng thái</th>
                <th class="text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              ${audits.length === 0 ? '<tr><td colspan="8" class="empty-mini">Chưa có phiên kiểm kê</td></tr>' : audits.map((a) => `
                <tr>
                  <td class="mono fw-600">${E(a.maPhien)}</td>
                  <td>${E(a.tenKho || a.maKho)}</td>
                  <td class="text-sm"><strong>${E(a.tenTruongBanKk || a.truongBanKk)}</strong><br><span class="text-muted">${E(a.thanhVienBanKk || '')}</span></td>
                  <td class="text-sm">${E(a.phamVi || '—')}</td>
                  <td class="text-sm">${Ui.formatDateTime(a.ngayBatDau)}</td>
                  <td class="text-sm">${Ui.formatDateTime(a.ngayHoanTat)}</td>
                  <td>${Ui.renderBadge(a.trangThai)}</td>
                  <td class="text-right">
                    ${a.trangThai === 'MOI_TAO' && isMgr ? `<button type="button" class="btn btn-primary btn-sm btn-start-audit" data-id="${A(a.maPhien)}">Bắt đầu</button>` : ''}
                    ${a.trangThai === 'DANG_KIEM_DEM' && canCount ? `<button type="button" class="btn btn-warning btn-sm btn-blind-count" data-id="${A(a.maPhien)}">Phiếu kiểm đếm mù</button>` : ''}
                    ${(a.trangThai === 'MOI_TAO' || a.trangThai === 'DANG_KIEM_DEM') && isMgr ? `<button type="button" class="btn btn-outline btn-sm text-danger btn-cancel-audit" data-id="${A(a.maPhien)}">Hủy</button>` : ''}
                    ${(isMgr || a.trangThai !== 'DANG_KIEM_DEM') ? `<button type="button" class="btn btn-outline btn-sm btn-audit-detail" data-id="${A(a.maPhien)}">${a.trangThai === 'CHO_DUYET_KQ' && isMgr ? 'Đối soát &amp; Duyệt' : 'Chi tiết'}</button>` : ''}
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;

    if (isMgr) {
      document.getElementById('btn-open-audit').addEventListener('click', () => {
        Ui.openModal({
          title: 'Mở Phiên kiểm kê mới (BR26 / BR27)',
          size: 'sm',
          bodyHtml: `
            <form id="audit-open-form">
              <div class="alert-inline alert-warning">Mở phiên sẽ tự động <strong>khóa xuất/nhập kho</strong> cho đến khi phê duyệt kết quả (BR27).</div>
              <div class="form-group">
                <label>Kho kiểm kê *</label>
                <select name="maKho" class="form-control" required>
                  ${warehouses.map((w) => `<option value="${A(w.maKho)}">${E(w.maKho)} - ${E(w.tenKho)}</option>`).join('')}
                </select>
              </div>
              <div class="form-group">
                <label>Thành viên Ban kiểm kê *</label>
                <input name="thanhVienBanKk" class="form-control" required placeholder="VD: NV006 (Đỗ Duy Đức), NV007 (Hồ Hà An Nam)">
              </div>
              <div class="form-group">
                <label>Phạm vi kiểm kê *</label>
                <textarea name="phamVi" class="form-control" required placeholder="Kiểm kê định kỳ toàn bộ kho..."></textarea>
              </div>
            </form>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="ao-cancel">Hủy</button>
            <button type="button" class="btn btn-primary" id="ao-save">Mở phiên &amp; Khóa kho</button>
          `,
          onMount: () => {
            document.getElementById('ao-cancel').addEventListener('click', () => Ui.closeModal());
            document.getElementById('ao-save').addEventListener('click', async () => {
              const form = document.getElementById('audit-open-form');
              if (!form.reportValidity()) return;
              const fd = new FormData(form);
              try {
                const res = await Api.createAudit(Object.fromEntries(fd.entries()));
                Ui.closeModal(true);
                Ui.toast('success', 'Đã mở phiên kiểm kê', `Phiên ${res && res.maPhien ? res.maPhien : 'PKK'} đang kiểm đếm & đã khóa kho`);
                await renderAudits(container, ctx);
              } catch (err) {
                Ui.toast('danger', 'Không thể mở phiên (BR26)', err.message);
              }
            });
          }
        });
      });
    }

    async function openAuditModal(maPhien, requestedBlindMode) {
      try {
        const useBlindQuery = Boolean(requestedBlindMode) || !isMgr;
        const audit = await Api.getAudit(maPhien, useBlindQuery);
        const blindMode = Boolean(requestedBlindMode) || (!isMgr && audit.trangThai === 'DANG_KIEM_DEM');
        const items = audit.items || [];
        const pcbCodes = audit.phieuCanBangCodes || [];
        const editable = audit.trangThai === 'DANG_KIEM_DEM' && canCount;
        const canApprove = audit.trangThai === 'CHO_DUYET_KQ' && isMgr;

        Ui.openModal({
          title: `${blindMode ? 'Phiếu kiểm đếm mù (Blind Count)' : 'Đối soát Phiên kiểm kê'} — ${audit.maPhien}`,
          size: 'lg',
          bodyHtml: `
            <div class="form-grid-3 mb-12">
              <div><span class="text-xs text-muted">Kho</span><div class="fw-600">${E(audit.tenKho || audit.maKho)}</div></div>
              <div><span class="text-xs text-muted">Trạng thái</span><div>${Ui.renderBadge(audit.trangThai)}</div></div>
              <div><span class="text-xs text-muted">Trưởng ban</span><div>${E(audit.tenTruongBanKk || audit.truongBanKk)}</div></div>
            </div>
            ${blindMode ? '<div class="alert-inline alert-info">Chế độ <strong>Đếm mù (Blind Count Sheet)</strong>: Số lượng sổ sách được ẩn để bảo đảm kiểm đếm khách quan.</div>' : ''}
            ${pcbCodes.length ? `<div class="alert-inline alert-success">Phiếu cân bằng đã sinh: ${pcbCodes.map((c) => `<code>${E(c)}</code>`).join(' ')}</div>` : ''}

            <div class="table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>Mã VT</th>
                    <th>Tên vật tư</th>
                    ${blindMode ? '' : '<th class="text-right">SL Sổ sách</th>'}
                    <th class="text-right" style="width:130px">SL Thực tế</th>
                    ${blindMode ? '' : '<th class="text-right">Chênh lệch</th>'}
                    <th>Lý do chênh lệch (Bắt buộc nếu lệch, BR28)</th>
                  </tr>
                </thead>
                <tbody id="audit-items-body">
                  ${items.map((it) => {
                    const rawDelta = it.chenhLech != null ? it.chenhLech : (it.soLuongSoSach != null ? (Number(it.soLuongThucTe || 0) - Number(it.soLuongSoSach || 0)) : null);
                    const delta = rawDelta === null ? null : Number(rawDelta);
                    const deltaBadge = (delta === null || Number.isNaN(delta)) ? '' : delta === 0 ? Ui.renderBadge('KHOP') : delta > 0 ? `<span class="badge badge-info">+${Ui.formatNumber(delta)}</span>` : `<span class="badge badge-danger">${Ui.formatNumber(delta)}</span>`;
                    const actualQty = it.soLuongThucTe != null ? (Number(it.soLuongThucTe) || 0) : 0;
                    return `
                      <tr data-vt="${A(it.maVt)}">
                        <td class="mono fw-600">${E(it.maVt)}</td>
                        <td>${E(it.tenVt || it.maVt)}</td>
                        ${blindMode ? '' : `<td class="text-right mono">${it.soLuongSoSach != null ? Ui.formatNumber(it.soLuongSoSach) : '—'}</td>`}
                        <td class="text-right">
                          ${editable ? `<input type="number" min="0" value="${actualQty}" class="form-control text-right aud-qty">` : `<span class="fw-700">${Ui.formatNumber(it.soLuongThucTe)}</span>`}
                        </td>
                        ${blindMode ? '' : `<td class="text-right">${deltaBadge}</td>`}
                        <td>
                          ${(editable || canApprove) ? `<input type="text" value="${A(it.lyDoChenhLech || '')}" class="form-control aud-reason" placeholder="Ghi chú / giải trình chênh lệch...">` : `<span class="text-sm">${E(it.lyDoChenhLech || '—')}</span>`}
                        </td>
                      </tr>
                    `;
                  }).join('')}
                </tbody>
              </table>
            </div>
          `,
          footerHtml: `
            <button type="button" class="btn btn-outline" id="aud-print">${blindMode ? 'In Count Sheet' : 'In Biên bản'}</button>
            ${isMgr && !blindMode ? '<button type="button" class="btn btn-outline" id="aud-xlsx">Xuất Excel</button>' : ''}
            <button type="button" class="btn btn-outline" id="aud-close">Đóng</button>
            ${editable ? '<button type="button" class="btn btn-primary" id="aud-save-counts">Ghi nhận số liệu đếm</button>' : ''}
            ${canApprove ? '<button type="button" class="btn btn-outline" id="aud-save-reasons">Lưu giải trình (BR28)</button><button type="button" class="btn btn-warning" id="aud-recount">Yêu cầu đếm lại</button><button type="button" class="btn btn-success" id="aud-approve">Phê duyệt &amp; Sinh PCB</button>' : ''}
          `,
          onMount: () => {
            document.getElementById('aud-close').addEventListener('click', () => Ui.closeModal());
            document.getElementById('aud-print').addEventListener('click', () => {
              Ui.printDocument(
                `${blindMode ? 'Phiếu kiểm đếm mù' : 'Biên bản kiểm kê'} — ${audit.maPhien}`,
                `<div class="meta">
                  <div><strong>Mã phiên:</strong> <span class="mono">${E(audit.maPhien)}</span></div>
                  <div><strong>Kho:</strong> ${E(audit.tenKho || audit.maKho)}</div>
                  <div><strong>Trưởng ban:</strong> ${E(audit.tenTruongBanKk || audit.truongBanKk)}</div>
                  <div><strong>Trạng thái:</strong> ${E(audit.trangThai)}</div>
                </div>
                <table><thead><tr><th>Mã VT</th><th>Tên vật tư</th>${blindMode ? '' : '<th class="text-right">SL Sổ sách</th>'}<th class="text-right">SL Thực tế</th>${blindMode ? '' : '<th class="text-right">Lệch</th>'}<th>Giải trình</th></tr></thead>
                <tbody>${items.map((it) => `<tr><td class="mono">${E(it.maVt)}</td><td>${E(it.tenVt || it.maVt)}</td>${blindMode ? '' : `<td class="text-right">${Ui.formatNumber(it.soLuongSoSach)}</td>`}<td class="text-right">${blindMode ? '' : Ui.formatNumber(it.soLuongThucTe)}</td>${blindMode ? '' : `<td class="text-right">${it.chenhLech != null ? Ui.formatNumber(it.chenhLech) : ''}</td>`}<td>${E(it.lyDoChenhLech || '')}</td></tr>`).join('')}</tbody></table>`
              );
            });
            const xlsxBtn = document.getElementById('aud-xlsx');
            if (xlsxBtn) {
              xlsxBtn.addEventListener('click', async () => {
                try {
                  const fname = await Api.exportAuditReport(maPhien, 'xlsx');
                  Ui.toast('success', 'Đã xuất Excel', `Tệp ${fname} đã được tải xuống`);
                } catch (err) {
                  Ui.toast('danger', 'Lỗi xuất Excel', err.message);
                }
              });
            }
            if (editable) {
              document.getElementById('aud-save-counts').addEventListener('click', async () => {
                const rows = Array.from(document.querySelectorAll('#audit-items-body tr'));
                if (rows.length === 0) {
                  Ui.toast('warning', 'Không có vật tư', 'Phiên kiểm kê chưa có danh sách vật tư để ghi nhận');
                  return;
                }
                const countItems = [];
                for (const tr of rows) {
                  const rawQty = tr.querySelector('.aud-qty').value.trim();
                  const qty = Number(rawQty);
                  if (rawQty === '' || !Number.isFinite(qty) || qty < 0) {
                    Ui.toast('warning', 'Số lượng không hợp lệ', `Vui lòng nhập số lượng thực tế >= 0 cho ${tr.getAttribute('data-vt')}`);
                    return;
                  }
                  countItems.push({
                    maVt: tr.getAttribute('data-vt'),
                    soLuongThucTe: qty,
                    lyDoChenhLech: tr.querySelector('.aud-reason').value.trim()
                  });
                }
                try {
                  await Api.updateAuditCounts(maPhien, { items: countItems });
                  Ui.closeModal(true);
                  Ui.toast('success', 'Đã ghi nhận kiểm đếm', `Phiên ${maPhien} chuyển sang CHO_DUYET_KQ`);
                  await renderAudits(container, ctx);
                } catch (err) {
                  Ui.toast('danger', 'Lỗi ghi nhận kiểm đếm', err.message);
                }
              });
            }
            if (canApprove) {
              function collectExplanations() {
                return Array.from(document.querySelectorAll('#audit-items-body tr')).map((tr) => ({
                  maVt: tr.getAttribute('data-vt'),
                  lyDoChenhLech: tr.querySelector('.aud-reason').value.trim()
                }));
              }
              document.getElementById('aud-save-reasons').addEventListener('click', async () => {
                const explanations = collectExplanations();
                if (explanations.length === 0) {
                  Ui.toast('warning', 'Không có dữ liệu', 'Phiên kiểm kê không có dòng vật tư');
                  return;
                }
                try {
                  await Api.updateAuditExplanations(maPhien, { items: explanations });
                  Ui.toast('success', 'Đã lưu giải trình', `Đã cập nhật giải trình chênh lệch cho ${maPhien}`);
                } catch (err) {
                  Ui.toast('danger', 'Lỗi lưu giải trình', err.message);
                }
              });
              document.getElementById('aud-recount').addEventListener('click', async () => {
                try {
                  await Api.recountAudit(maPhien);
                  Ui.closeModal(true);
                  Ui.toast('warning', 'Trả lại đếm lại', `Phiên ${maPhien} quay về DANG_KIEM_DEM`);
                  await renderAudits(container, ctx);
                } catch (err) {
                  Ui.toast('danger', 'Lỗi', err.message);
                }
              });
              document.getElementById('aud-approve').addEventListener('click', async () => {
                try {
                  const explanations = collectExplanations();
                  if (explanations.length > 0) {
                    await Api.updateAuditExplanations(maPhien, { items: explanations });
                  }
                  const approved = await Api.approveAudit(maPhien);
                  Ui.closeModal(true);
                  const pcbs = (approved && approved.phieuCanBangCodes) || [];
                  Ui.toast('success', 'Đã phê duyệt kiểm kê', pcbs.length ? `Đã sinh phiếu cân bằng: ${pcbs.join(', ')} & mở khóa kho` : 'Đã cân bằng và mở khóa kho');
                  await renderAudits(container, ctx);
                } catch (err) {
                  Ui.toast('danger', 'Không thể phê duyệt (BR28)', err.message);
                }
              });
            }
          }
        });
      } catch (err) {
        Ui.toast('danger', 'Lỗi tải phiên kiểm kê', err.message);
      }
    }

    container.querySelectorAll('.btn-start-audit').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        try {
          await Api.startAudit(ma);
          Ui.toast('success', 'Đã bắt đầu kiểm đếm', `Phiên ${ma} đã chụp snapshot và khóa kho (BR27)`);
          await renderAudits(container, ctx);
        } catch (err) {
          Ui.toast('danger', 'Lỗi bắt đầu kiểm kê', err.message);
        }
      });
    });
    container.querySelectorAll('.btn-cancel-audit').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ma = btn.getAttribute('data-id');
        const ok = await Ui.confirmDialog({
          title: 'Hủy phiên kiểm kê (UC07 Alt A2)',
          message: `Xác nhận hủy phiên ${ma} và mở khóa kho?`,
          confirmText: 'Hủy phiên',
          danger: true
        });
        if (!ok) return;
        try {
          await Api.cancelAudit(ma);
          Ui.toast('success', 'Đã hủy phiên', `Phiên ${ma} đã hủy và kho đã mở khóa`);
          await renderAudits(container, ctx);
        } catch (err) {
          Ui.toast('danger', 'Không thể hủy phiên', err.message);
        }
      });
    });
    container.querySelectorAll('.btn-blind-count').forEach((btn) => {
      btn.addEventListener('click', () => openAuditModal(btn.getAttribute('data-id'), true));
    });
    container.querySelectorAll('.btn-audit-detail').forEach((btn) => {
      btn.addEventListener('click', () => openAuditModal(btn.getAttribute('data-id'), false));
    });
  }

  // ==================== UC07: REPORTS (XNT, STOCK CARDS, LOW STOCK, DEPT ALLOCATIONS) ====================
  let reportTab = 'xnt';
  let xntFilters = { maKho: '', kyBaoCao: '' };
  let cardFilters = { maKho: '', maVt: '' };

  async function renderReports(container, ctx) {
    const canXnt = hasRole(ctx.user, 'ROLE_WAREHOUSE_MGR');
    if (!canXnt && (reportTab === 'xnt' || reportTab === 'dept')) {
      reportTab = 'cards';
    }

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1>Báo cáo Thống kê &amp; Sổ cái Thẻ kho</h1>
          <p>Đối soát bất biến XNT (<code>Cuối = Đầu + Nhập - Xuất</code>), Thẻ kho, Cảnh báo tồn thấp &amp; Cấp phát phòng ban.</p>
        </div>
      </div>

      <div class="tabs-bar" id="report-tabs">
        ${canXnt ? `<button type="button" class="tab-btn ${reportTab === 'xnt' ? 'active' : ''}" data-tab="xnt">Báo cáo Xuất-Nhập-Tồn</button>` : ''}
        <button type="button" class="tab-btn ${reportTab === 'cards' ? 'active' : ''}" data-tab="cards">Thẻ kho (Ledger)</button>
        <button type="button" class="tab-btn ${reportTab === 'low' ? 'active' : ''}" data-tab="low">Cảnh báo tồn thấp</button>
        ${canXnt ? `<button type="button" class="tab-btn ${reportTab === 'dept' ? 'active' : ''}" data-tab="dept">Cấp phát theo Phòng ban</button>` : ''}
      </div>
      <div id="report-tab-content"></div>
    `;

    container.querySelectorAll('#report-tabs .tab-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        reportTab = btn.getAttribute('data-tab');
        renderReports(container, ctx);
      });
    });

    const target = document.getElementById('report-tab-content');
    if (reportTab === 'xnt') await renderReportXnt(target);
    else if (reportTab === 'cards') await renderReportCards(target);
    else if (reportTab === 'low') await renderReportLowStock(target);
    else await renderReportDept(target);
  }

  async function renderReportXnt(target) {
    const [rows, warehouses] = await Promise.all([
      Api.getXntReport(xntFilters).then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList)
    ]);

    const chartRows = rows.map((r) => ({
      label: `${r.maVt}`,
      dau: r.tongTonDau || 0,
      nhap: r.tongNhap || 0,
      xuat: r.tongXuat || 0,
      cuoi: r.tongTonCuoi || 0
    }));

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Báo cáo Xuất - Nhập - Tồn (<code>v_bao_cao_xnt</code>)</h2>
          <div class="flex gap-8">
            <button type="button" class="btn btn-success btn-sm" id="btn-export-xnt-xlsx">${Ui.icon('download')} Xuất Excel (.xlsx)</button>
            <button type="button" class="btn btn-outline btn-sm" id="btn-export-xnt-csv">${Ui.icon('download')} Xuất CSV</button>
            <button type="button" class="btn btn-outline btn-sm" id="btn-print-xnt">In / Lưu PDF</button>
          </div>
        </div>
        <div class="card-body">
          <form id="xnt-filter-form" class="filter-bar">
            <select name="maKho" class="form-control">
              <option value="">-- Tất cả kho --</option>
              ${warehouses.map((w) => `<option value="${A(w.maKho)}" ${xntFilters.maKho === w.maKho ? 'selected' : ''}>${E(w.tenKho)} (${E(w.maKho)})</option>`).join('')}
            </select>
            <input name="kyBaoCao" type="date" class="form-control" value="${A(xntFilters.kyBaoCao)}" title="Kỳ báo cáo (tùy chọn)">
            <button type="submit" class="btn btn-outline btn-sm">Lọc báo cáo</button>
          </form>

          <div class="mb-16">
            ${Ui.renderGroupedBarChart(chartRows, [
              { key: 'dau', label: 'Tồn đầu', color: '#5f6368' },
              { key: 'nhap', label: 'Tổng nhập', color: '#137333' },
              { key: 'xuat', label: 'Tổng xuất', color: '#F09300' },
              { key: 'cuoi', label: 'Tồn cuối', color: '#1a73e8' }
            ])}
          </div>

          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Kỳ</th>
                  <th>Kho</th>
                  <th>Mã VT</th>
                  <th>Tên vật tư</th>
                  <th>ĐVT</th>
                  <th class="text-right">Tồn đầu</th>
                  <th class="text-right">Tổng nhập</th>
                  <th class="text-right">Tổng xuất</th>
                  <th class="text-right">Tồn cuối</th>
                  <th class="text-center">Đối soát BR41</th>
                </tr>
              </thead>
              <tbody>
                ${rows.length === 0 ? '<tr><td colspan="10" class="empty-mini">Chưa có dữ liệu XNT</td></tr>' : rows.map((r) => {
                  const ok = Number(r.tongTonCuoi) === Number(r.tongTonDau) + Number(r.tongNhap) - Number(r.tongXuat);
                  return `
                    <tr>
                      <td class="mono">${Ui.formatDate(r.kyBaoCao)}</td>
                      <td class="mono">${E(r.maKho)}</td>
                      <td class="mono fw-600">${E(r.maVt)}</td>
                      <td>${E(r.tenVt || r.maVt)}</td>
                      <td>${E(r.donViTinh || '')}</td>
                      <td class="text-right">${Ui.formatNumber(r.tongTonDau)}</td>
                      <td class="text-right text-success">+${Ui.formatNumber(r.tongNhap)}</td>
                      <td class="text-right text-warning">-${Ui.formatNumber(r.tongXuat)}</td>
                      <td class="text-right fw-700">${Ui.formatNumber(r.tongTonCuoi)}</td>
                      <td class="text-center">${ok ? '<span class="badge badge-success">Khớp</span>' : '<span class="badge badge-danger">Lệch</span>'}</td>
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    document.getElementById('xnt-filter-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      xntFilters = {
        maKho: e.target.maKho.value,
        kyBaoCao: e.target.kyBaoCao.value
      };
      await renderReportXnt(target);
    });

    document.getElementById('btn-export-xnt-xlsx').addEventListener('click', async () => {
      try {
        const fname = await Api.exportXntXlsx(xntFilters);
        Ui.toast('success', 'Đã xuất Excel', `Tệp ${fname} đã được tải xuống`);
      } catch (err) {
        Ui.toast('danger', 'Lỗi xuất Excel', err.message);
      }
    });

    document.getElementById('btn-export-xnt-csv').addEventListener('click', async () => {
      try {
        const fname = await Api.exportXntCsv(xntFilters);
        Ui.toast('success', 'Đã xuất CSV', `Tệp ${fname} đã được tải xuống`);
      } catch (err) {
        Ui.toast('danger', 'Lỗi xuất CSV', err.message);
      }
    });

    document.getElementById('btn-print-xnt').addEventListener('click', () => {
      Ui.printDocument(
        'Báo cáo Xuất - Nhập - Tồn (XNT)',
        `<table><thead><tr><th>Kỳ</th><th>Kho</th><th>Mã VT</th><th>Tên vật tư</th><th>ĐVT</th><th class="text-right">Tồn đầu</th><th class="text-right">Tổng nhập</th><th class="text-right">Tổng xuất</th><th class="text-right">Tồn cuối</th></tr></thead>
        <tbody>${rows.map((r) => `<tr><td class="mono">${Ui.formatDate(r.kyBaoCao)}</td><td class="mono">${E(r.maKho)}</td><td class="mono">${E(r.maVt)}</td><td>${E(r.tenVt || r.maVt)}</td><td>${E(r.donViTinh || '')}</td><td class="text-right">${Ui.formatNumber(r.tongTonDau)}</td><td class="text-right">${Ui.formatNumber(r.tongNhap)}</td><td class="text-right">${Ui.formatNumber(r.tongXuat)}</td><td class="text-right"><strong>${Ui.formatNumber(r.tongTonCuoi)}</strong></td></tr>`).join('')}</tbody></table>`
      );
    });
  }

  async function renderReportCards(target) {
    const [cards, warehouses, items] = await Promise.all([
      Api.getStockCards(cardFilters).then(Ui.extractList),
      Api.getWarehouses().then(Ui.extractList),
      Api.getItems().then(Ui.extractList).catch(() => [])
    ]);

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Sổ cái Thẻ kho bất biến (<code>the_kho</code>)</h2>
        </div>
        <div class="card-body">
          <form id="cards-filter-form" class="filter-bar">
            <select name="maKho" class="form-control">
              <option value="">-- Tất cả kho --</option>
              ${warehouses.map((w) => `<option value="${A(w.maKho)}" ${cardFilters.maKho === w.maKho ? 'selected' : ''}>${E(w.tenKho)}</option>`).join('')}
            </select>
            <select name="maVt" class="form-control">
              <option value="">-- Tất cả vật tư --</option>
              ${items.map((it) => `<option value="${A(it.maVt)}" ${cardFilters.maVt === it.maVt ? 'selected' : ''}>${E(it.maVt)} - ${E(it.tenVt)}</option>`).join('')}
            </select>
            <button type="submit" class="btn btn-outline btn-sm">Xem thẻ kho</button>
          </form>

          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Thời điểm</th>
                  <th>Kho</th>
                  <th>Mã VT</th>
                  <th>Loại giao dịch</th>
                  <th class="text-right">Phát sinh</th>
                  <th class="text-right">Tồn sau GD</th>
                  <th>Chứng từ tham chiếu</th>
                </tr>
              </thead>
              <tbody>
                ${cards.length === 0 ? '<tr><td colspan="7" class="empty-mini">Chưa có phát sinh thẻ kho</td></tr>' : cards.map((c) => {
                  const delta = Number(c.soLuongPhatSinh || 0);
                  return `
                    <tr>
                      <td class="text-sm">${Ui.formatDateTime(c.thoiDiem)}</td>
                      <td class="mono">${E(c.maKho)}</td>
                      <td class="mono fw-600">${E(c.maVt)}</td>
                      <td>${Ui.renderBadge(c.loaiGiaoDich)}</td>
                      <td class="text-right fw-700 ${delta >= 0 ? 'text-success' : 'text-danger'}">${delta >= 0 ? `+${Ui.formatNumber(delta)}` : Ui.formatNumber(delta)}</td>
                      <td class="text-right mono fw-600">${Ui.formatNumber(c.tonSauGiaoDich)}</td>
                      <td class="mono">${E(c.maChungTu)}</td>
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    document.getElementById('cards-filter-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      cardFilters = {
        maKho: e.target.maKho.value,
        maVt: e.target.maVt.value
      };
      await renderReportCards(target);
    });
  }

  async function renderReportLowStock(target) {
    const rows = Ui.extractList(await Api.getLowStock());
    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Cảnh báo Tồn kho dưới ngưỡng Min (<code>v_canh_bao_ton_kho</code>)</h2>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Kho</th>
                <th>Mã VT</th>
                <th>Tên vật tư</th>
                <th>ĐVT</th>
                <th class="text-right">Thực tế</th>
                <th class="text-right">Giữ chỗ</th>
                <th class="text-right">Khả dụng</th>
                <th class="text-right">Ngưỡng Min</th>
                <th class="text-right">Ngưỡng Max</th>
              </tr>
            </thead>
            <tbody>
              ${rows.length === 0 ? '<tr><td colspan="9" class="empty-mini">Không có vật tư nào dưới ngưỡng Min</td></tr>' : rows.map((r) => `
                <tr class="row-danger">
                  <td class="mono">${E(r.maKho)}</td>
                  <td class="mono fw-600">${E(r.maVt)}</td>
                  <td>${E(r.tenVt || r.maVt)}</td>
                  <td>${E(r.donViTinh || '')}</td>
                  <td class="text-right fw-700 text-danger">${Ui.formatNumber(r.soLuongThucTe)}</td>
                  <td class="text-right">${Ui.formatNumber(r.soLuongDaGiuCho)}</td>
                  <td class="text-right fw-600">${Ui.formatNumber(r.soLuongKhaDung)}</td>
                  <td class="text-right">${Ui.formatNumber(r.nguongToiThieu)}</td>
                  <td class="text-right">${Ui.formatNumber(r.nguongToiDa)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    `;
  }

  async function renderReportDept(target) {
    const rows = Ui.extractList(await Api.getAllocationsByDept());
    const chartRows = rows.map((r) => ({
      label: r.maPhongBan || r.tenPhongBan || 'PB',
      yeuCau: Number(r.tongSoLuongYeuCau || r.tongYeuCau || r.soPhieu || 0),
      daDuyet: Number(r.tongSoLuongDuyet || r.tongDuyet || r.tongDaXuat || 0)
    }));

    target.innerHTML = `
      <div class="card">
        <div class="card-header">
          <h2 class="card-title">Thống kê Cấp phát theo Phòng ban</h2>
          <div class="flex gap-8">
            <button type="button" class="btn btn-success btn-sm" id="btn-export-dept-xlsx">${Ui.icon('download')} Xuất Excel (.xlsx)</button>
            <button type="button" class="btn btn-outline btn-sm" id="btn-print-dept">In / Lưu PDF</button>
          </div>
        </div>
        <div class="card-body">
          <div class="mb-16">
            ${Ui.renderGroupedBarChart(chartRows, [
              { key: 'yeuCau', label: 'Yêu cầu', color: '#1a73e8' },
              { key: 'daDuyet', label: 'Đã duyệt / Cấp phát', color: '#137333' }
            ])}
          </div>
          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Mã PB</th>
                  <th>Tên phòng ban</th>
                  <th class="text-right">Số yêu cầu</th>
                  <th class="text-right">SL Yêu cầu</th>
                  <th class="text-right">SL Duyệt</th>
                  <th class="text-right">SL Thực xuất</th>
                </tr>
              </thead>
              <tbody>
                ${rows.length === 0 ? '<tr><td colspan="6" class="empty-mini">Chưa có thống kê phòng ban</td></tr>' : rows.map((r) => `
                  <tr>
                    <td class="mono fw-600">${E(r.maPhongBan)}</td>
                    <td>${E(r.tenPhongBan || r.maPhongBan)}</td>
                    <td class="text-right">${Ui.formatNumber(r.soYeuCau != null ? r.soYeuCau : (r.soPhieu || 0))}</td>
                    <td class="text-right">${Ui.formatNumber(r.tongSoLuongYeuCau != null ? r.tongSoLuongYeuCau : (r.tongYeuCau || 0))}</td>
                    <td class="text-right text-success fw-600">${Ui.formatNumber(r.tongSoLuongDuyet != null ? r.tongSoLuongDuyet : (r.tongDuyet || 0))}</td>
                    <td class="text-right fw-700">${Ui.formatNumber(r.tongSoLuongDaXuat != null ? r.tongSoLuongDaXuat : (r.tongSoLuongXuat != null ? r.tongSoLuongXuat : (r.tongDaXuat || 0)))}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    document.getElementById('btn-export-dept-xlsx').addEventListener('click', async () => {
      try {
        const fname = await Api.exportAllocationsByDept('xlsx');
        Ui.toast('success', 'Đã xuất Excel', `Tệp ${fname} đã được tải xuống`);
      } catch (err) {
        Ui.toast('danger', 'Lỗi xuất Excel', err.message);
      }
    });

    document.getElementById('btn-print-dept').addEventListener('click', () => {
      Ui.printDocument(
        'Thống kê Cấp phát theo Phòng ban',
        `<table><thead><tr><th>Mã PB</th><th>Tên phòng ban</th><th class="text-right">Số YC</th><th class="text-right">SL Yêu cầu</th><th class="text-right">SL Duyệt</th><th class="text-right">SL Thực xuất</th></tr></thead>
        <tbody>${rows.map((r) => `<tr><td class="mono">${E(r.maPhongBan)}</td><td>${E(r.tenPhongBan || r.maPhongBan)}</td><td class="text-right">${Ui.formatNumber(r.soYeuCau || 0)}</td><td class="text-right">${Ui.formatNumber(r.tongSoLuongYeuCau || 0)}</td><td class="text-right">${Ui.formatNumber(r.tongSoLuongDuyet || 0)}</td><td class="text-right"><strong>${Ui.formatNumber(r.tongSoLuongDaXuat || 0)}</strong></td></tr>`).join('')}</tbody></table>`
      );
    });
  }

  // ==================== PDA BARCODE / QR QUICK MODE (>= 360x640) ====================
  let lastScanCode = 'VT-GIAY-A4';

  async function renderPdaMode(container, ctx) {
    const canImport = hasAnyRole(ctx.user, ['ROLE_WAREHOUSE_STAFF', 'ROLE_WAREHOUSE_MGR']);
    const canExport = hasAnyRole(ctx.user, ['ROLE_WAREHOUSE_STAFF', 'ROLE_WAREHOUSE_MGR', 'ROLE_DEPT_STAFF']);
    const canAudit = hasAnyRole(ctx.user, ['ROLE_WAREHOUSE_MGR', 'ROLE_WAREHOUSE_STAFF']);

    const [warehouses, items, stocks, audits] = await Promise.all([
      Api.getWarehouses().then(Ui.extractList).catch(() => []),
      Api.getItems().then(Ui.extractList).catch(() => []),
      Api.getStocks().then(Ui.extractList).catch(() => []),
      canAudit ? Api.getAudits().then(Ui.extractList).catch(() => []) : Promise.resolve([])
    ]);

    const activeAudit = canAudit ? audits.find((a) => a.trangThai === 'DANG_KIEM_DEM') : null;

    function findMatches(query) {
      const q = String(query || '').trim().toUpperCase();
      if (!q) return { item: null, locMatch: null };
      const item = items.find((i) => i.maVt.toUpperCase() === q || (i.tenVt && i.tenVt.toUpperCase().includes(q)));
      let locMatch = null;
      warehouses.forEach((w) => {
        (w.locations || w.viTriKho || []).forEach((l) => {
          if (l.maViTri.toUpperCase() === q) {
            locMatch = { warehouse: w, location: l };
          }
        });
      });
      return { item, locMatch };
    }

    const { item, locMatch } = findMatches(lastScanCode);
    const itemStocks = item ? stocks.filter((s) => s.maVt === item.maVt) : [];

    container.innerHTML = `
      <div class="pda-shell-card mb-12">
        <div class="flex items-center justify-between mb-8">
          <strong style="color:var(--navy)">PDA Quét mã Barcode / QR</strong>
          <span class="badge badge-info">Viewport &ge; 360px</span>
        </div>
        <form id="pda-scan-form">
          <input id="pda-scan-input" class="form-control pda-scan-input" value="${A(lastScanCode)}" placeholder="Quét hoặc nhập ma_vt / ma_vi_tri..." autofocus>
          <div class="pda-action-grid">
            <button type="submit" class="btn btn-primary">${Ui.icon('pda')} Tra cứu nhanh</button>
            <button type="button" class="btn btn-outline" id="pda-clear">Xóa ô quét</button>
          </div>
        </form>
        <div class="flex flex-wrap gap-8 mt-12">
          ${['VT-GIAY-A4', 'VT-MUC-HP85A', 'VT-CANON-2900', 'A-01-2-03'].map((code) => `
            <button type="button" class="btn btn-outline btn-sm pda-quick-code" data-code="${code}">${code}</button>
          `).join('')}
        </div>
      </div>

      ${item ? `
        <div class="pda-shell-card mb-12">
          <div class="flex items-center justify-between">
            <span class="mono fw-700" style="font-size:15px;color:var(--navy)">${E(item.maVt)}</span>
            ${Ui.renderBadge(item.trangThai)}
          </div>
          <div class="fw-600 mt-4">${E(item.tenVt)}</div>
          <div class="text-xs text-muted mt-4">ĐVT: ${E(item.donViTinh)} · Danh mục: ${E(item.maDanhMuc)}</div>
          <div class="mt-12">
            <div class="text-xs fw-600 text-muted mb-4">Tồn kho theo từng kho:</div>
            ${itemStocks.length === 0 ? '<div class="text-sm text-muted">Chưa có tồn kho</div>' : itemStocks.map((s) => {
              const avail = s.soLuongKhaDung != null ? s.soLuongKhaDung : Math.max(0, (s.soLuongThucTe || 0) - (s.soLuongDaGiuCho || 0));
              return `
                <div class="flex justify-between items-center" style="padding:6px 0;border-bottom:1px solid var(--border-light)">
                  <span class="mono fw-600">${E(s.maKho)}</span>
                  <span>Thực tế: <strong>${Ui.formatNumber(s.soLuongThucTe)}</strong> · Khả dụng: <strong class="text-success">${Ui.formatNumber(avail)}</strong></span>
                </div>
              `;
            }).join('')}
          </div>
          ${(canImport || canExport) ? `
            <div class="pda-action-grid mt-12">
              ${canImport ? `<button type="button" class="btn btn-outline" data-nav="imports">${Ui.icon('import')} Nhập kho</button>` : ''}
              ${canExport ? `<button type="button" class="btn btn-outline" data-nav="exports">${Ui.icon('export')} Xuất kho</button>` : ''}
            </div>
          ` : ''}
        </div>
      ` : locMatch ? `
        <div class="pda-shell-card mb-12">
          <div class="mono fw-700" style="font-size:15px;color:var(--navy)">Vị trí: ${E(locMatch.location.maViTri)}</div>
          <div class="text-sm mt-4">Kho: <strong>${E(locMatch.warehouse.tenKho)}</strong> (${E(locMatch.warehouse.maKho)})</div>
          <div class="mt-8">
            <span class="shelf-pill">${E(locMatch.location.dayKe)}</span>
            <span class="shelf-pill">${E(locMatch.location.ke)}</span>
            <span class="shelf-pill">${E(locMatch.location.tang)}</span>
            <span class="shelf-pill">${E(locMatch.location.oKe)}</span>
          </div>
        </div>
      ` : `<div class="pda-shell-card text-muted">Không tìm thấy vật tư hoặc vị trí khớp mã <code>${E(lastScanCode)}</code>.</div>`}

      ${activeAudit ? `
        <div class="pda-shell-card">
          <div class="flex items-center justify-between">
            <strong>Phiên kiểm kê đang mở: <span class="mono">${E(activeAudit.maPhien)}</span></strong>
            ${Ui.renderBadge(activeAudit.trangThai)}
          </div>
          <div class="text-xs text-muted mt-4">Kho: ${E(activeAudit.tenKho || activeAudit.maKho)}</div>
          <button type="button" class="btn btn-warning btn-block mt-12" data-nav="audits">Mở phiếu kiểm đếm mù</button>
        </div>
      ` : ''}
    `;

    document.getElementById('pda-scan-form').addEventListener('submit', (e) => {
      e.preventDefault();
      lastScanCode = document.getElementById('pda-scan-input').value.trim();
      renderPdaMode(container, ctx);
    });
    document.getElementById('pda-clear').addEventListener('click', () => {
      lastScanCode = '';
      renderPdaMode(container, ctx);
    });
    container.querySelectorAll('.pda-quick-code').forEach((btn) => {
      btn.addEventListener('click', () => {
        lastScanCode = btn.getAttribute('data-code');
        renderPdaMode(container, ctx);
      });
    });
    container.querySelectorAll('[data-nav]').forEach((btn) => {
      btn.addEventListener('click', () => ctx.navigate(btn.getAttribute('data-nav')));
    });
  }

  global.WmsPagesOps = {
    renderImports,
    renderExports,
    renderAudits,
    renderReports,
    renderPdaMode
  };
})(window);
