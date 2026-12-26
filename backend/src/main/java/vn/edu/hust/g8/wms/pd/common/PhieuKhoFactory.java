package vn.edu.hust.g8.wms.pd.common;

import org.springframework.stereotype.Component;
import vn.edu.hust.g8.wms.foundation.IdGenerator;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuNhapKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuXuatKho;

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

    public PhieuNhapKho createPhieuNhap(
            String maKho,
            String maKhoNguon,
            LyDoNhap lyDoNhap,
            String maNvNhap,
            String maPhienKiemKe,
            String ghiChu
    ) {
        LyDoNhap effectiveReason = lyDoNhap != null ? lyDoNhap : LyDoNhap.PHAN_BO_CAP_TREN;
        String prefix = (effectiveReason == LyDoNhap.KIEM_KE_THUA) ? "PCB" : "PNK";
        PhieuNhapKho phieu = createPhieu(
                PhieuNhapKho::new,
                prefix,
                "phieu_nhap_kho",
                "ma_phieu_nhap",
                maKho,
                maNvNhap,
                maPhienKiemKe,
                ghiChu
        );
        phieu.setMaKhoNguon(maKhoNguon);
        phieu.setLyDoNhap(effectiveReason.name());
        return phieu;
    }

    public PhieuXuatKho createPhieuXuat(
            String maKho,
            String maYeuCau,
            String maKhoNhan,
            String maPhongBanNhan,
            LyDoXuat lyDoXuat,
            String maNvXuat,
            String maPhienKiemKe,
            boolean xacNhanHaiBen,
            String ghiChu
    ) {
        LyDoXuat effectiveReason = lyDoXuat != null ? lyDoXuat : LyDoXuat.CAP_PHAT_NOI_BO;
        String prefix = (effectiveReason == LyDoXuat.KIEM_KE_THIEU) ? "PCB" : "PXK";
        PhieuXuatKho phieu = createPhieu(
                PhieuXuatKho::new,
                prefix,
                "phieu_xuat_kho",
                "ma_phieu_xuat",
                maKho,
                maNvXuat,
                maPhienKiemKe,
                ghiChu
        );
        phieu.setMaYeuCau(maYeuCau);
        phieu.setMaKhoNhan(maKhoNhan);
        phieu.setMaPhongBanNhan(maPhongBanNhan);
        phieu.setLyDoXuat(effectiveReason.name());
        if (effectiveReason == LyDoXuat.CAP_PHAT_NOI_BO) {
            phieu.setMaBbbg(nextBbbgCode());
            phieu.setXacNhanHaiBen(xacNhanHaiBen);
            if (xacNhanHaiBen) {
                phieu.setTrangThai("DA_XAC_NHAN");
                phieu.setThoiGianKyNhan(phieu.getNgayXuat());
            } else {
                // Chờ ký nhận BBBG hai bên mới xác nhận và trừ tồn kho
                phieu.setTrangThai("MOI_TAO");
                phieu.setThoiGianKyNhan(null);
            }
        } else {
            phieu.setMaBbbg(null);
            phieu.setXacNhanHaiBen(false);
            phieu.setTrangThai("DA_XAC_NHAN");
        }
        return phieu;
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
