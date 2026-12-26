package vn.edu.hust.g8.wms.pd.quantri;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.KhoDAM;
import vn.edu.hust.g8.wms.dm.dam.NhatKyKiemToanDAM;
import vn.edu.hust.g8.wms.dm.dam.TonKhoDAM;
import vn.edu.hust.g8.wms.dm.dam.VatTuDAM;
import vn.edu.hust.g8.wms.dm.dam.YeuCauCapPhatDAM;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.common.TrangThaiYeuCau;
import vn.edu.hust.g8.wms.pd.danhmuc.CanhBaoTonKho;

import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final KhoDAM khoDAM;
    private final VatTuDAM vatTuDAM;
    private final TonKhoDAM tonKhoDAM;
    private final YeuCauCapPhatDAM yeuCauCapPhatDAM;
    private final NhatKyKiemToanDAM nhatKyKiemToanDAM;

    public DashboardService(
            KhoDAM khoDAM,
            VatTuDAM vatTuDAM,
            TonKhoDAM tonKhoDAM,
            YeuCauCapPhatDAM yeuCauCapPhatDAM,
            NhatKyKiemToanDAM nhatKyKiemToanDAM
    ) {
        this.khoDAM = khoDAM;
        this.vatTuDAM = vatTuDAM;
        this.tonKhoDAM = tonKhoDAM;
        this.yeuCauCapPhatDAM = yeuCauCapPhatDAM;
        this.nhatKyKiemToanDAM = nhatKyKiemToanDAM;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> checkHealth() {
        boolean dbOk = khoDAM.ping();
        return Map.of(
                "status", dbOk ? "UP" : "DEGRADED",
                "db", dbOk ? "connected" : "disconnected",
                "version", "1.0.0"
        );
    }

    @Transactional(readOnly = true)
    public QuantriDtos.DashboardSummaryResponse getSummary() {
        List<CanhBaoTonKho> alerts = tonKhoDAM.findLowStockAlerts();
        // BR02 / PERM_AUDIT_VIEW: chỉ ROLE_ADMIN được xem nhật ký kiểm toán trên Dashboard
        List<NhatKyKiemToan> recentLogs = SecurityUtils.hasRole("ROLE_ADMIN")
                ? nhatKyKiemToanDAM.search(null, null, 10)
                : List.of();

        QuantriDtos.DashboardSummaryResponse resp = new QuantriDtos.DashboardSummaryResponse();
        resp.setTongVatTu(vatTuDAM.countAll());
        resp.setTongKho(khoDAM.countAll());
        resp.setYeuCauChoDuyet(yeuCauCapPhatDAM.countByTrangThai(TrangThaiYeuCau.CHO_DUYET));
        resp.setSoCanhBaoTonThap(alerts.size());
        resp.setCanhBaoTonKho(alerts);
        resp.setHoatDongGanDay(recentLogs);
        return resp;
    }
}
