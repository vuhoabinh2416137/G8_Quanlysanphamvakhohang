package vn.edu.hust.g8.wms.pd.common;

import org.springframework.stereotype.Component;
import vn.edu.hust.g8.wms.foundation.IdGenerator;

import java.time.LocalDateTime;
import java.util.function.Supplier;

/**
 * GoF Factory Method Pattern: Khởi tạo thống nhất các chứng từ kho nội bộ
 * (PNK-YYYYMMDD-XXX, PXK-YYYYMMDD-XXX, BBBG-YYYYMMDD-XXX, PCB-YYYYMMDD-XXX).
 */
@Component
public class PhieuKhoFactory {

    public record PhieuHeader(
            String maPhieu,
            String loaiPhieu,
            String maKho,
            String lyDo,
            String maNguoiLap,
            String maPhienKiemKe,
            LocalDateTime ngayLap,
            String trangThai,
            String maBbbg
    ) {
    }

    private final IdGenerator idGenerator;

    public PhieuKhoFactory(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    public PhieuHeader createPhieuNhapHeader(
            String maKho,
            LyDoNhap lyDoNhap,
            String maNvNhap,
            String maPhienKiemKe
    ) {
        String prefix = (lyDoNhap == LyDoNhap.KIEM_KE_THUA) ? "PCB" : "PNK";
        String maPhieu = idGenerator.nextCode(prefix, "phieu_nhap_kho", "ma_phieu_nhap");
        return new PhieuHeader(
                maPhieu,
                "NHAP_KHO",
                maKho,
                lyDoNhap != null ? lyDoNhap.name() : LyDoNhap.PHAN_BO_CAP_TREN.name(),
                maNvNhap,
                maPhienKiemKe,
                LocalDateTime.now(),
                "DA_XAC_NHAN",
                null
        );
    }

    public PhieuHeader createPhieuXuatHeader(
            String maKho,
            LyDoXuat lyDoXuat,
            String maNvXuat,
            String maPhienKiemKe
    ) {
        String prefix = (lyDoXuat == LyDoXuat.KIEM_KE_THIEU) ? "PCB" : "PXK";
        String maPhieu = idGenerator.nextCode(prefix, "phieu_xuat_kho", "ma_phieu_xuat");
        String maBbbg = (lyDoXuat == LyDoXuat.CAP_PHAT_NOI_BO) ? nextBbbgCode() : null;
        return new PhieuHeader(
                maPhieu,
                "XUAT_KHO",
                maKho,
                lyDoXuat != null ? lyDoXuat.name() : LyDoXuat.CAP_PHAT_NOI_BO.name(),
                maNvXuat,
                maPhienKiemKe,
                LocalDateTime.now(),
                "DA_XAC_NHAN",
                maBbbg
        );
    }

    public <T extends PhieuKho> T createPhieu(
            Supplier<T> constructor,
            String prefix,
            String tableName,
            String pkColumn,
            String maKho,
            String maNvThucHien,
            String maPhienKiemKe,
            String ghiChu
    ) {
        T phieu = constructor.get();
        phieu.setMaPhieu(idGenerator.nextCode(prefix, tableName, pkColumn));
        phieu.setMaKho(maKho);
        phieu.setMaNvThucHien(maNvThucHien);
        phieu.setMaPhienKiemKe(maPhienKiemKe);
        phieu.setNgayLap(LocalDateTime.now());
        phieu.setGhiChu(ghiChu);
        phieu.setTrangThai("DA_XAC_NHAN");
        return phieu;
    }

    public String nextBbbgCode() {
        return idGenerator.nextCode("BBBG", "phieu_xuat_kho", "ma_bbbg");
    }
}
