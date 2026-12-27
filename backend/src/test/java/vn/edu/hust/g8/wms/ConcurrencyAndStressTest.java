package vn.edu.hust.g8.wms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.ConflictException;
import vn.edu.hust.g8.wms.foundation.IdGenerator;
import vn.edu.hust.g8.wms.foundation.InsufficientStockException;
import vn.edu.hust.g8.wms.pa.security.WmsUserPrincipal;
import vn.edu.hust.g8.wms.pd.capphat.CapPhatDtos;
import vn.edu.hust.g8.wms.pd.capphat.YeuCauCapPhat;
import vn.edu.hust.g8.wms.pd.capphat.YeuCauCapPhatService;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;
import vn.edu.hust.g8.wms.pd.vanhanhkho.NhapKhoService;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuXuatKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.XuatKhoService;
import vn.edu.hust.g8.wms.pd.vanhanhkho.dto.TaoPhieuNhapRequest;
import vn.edu.hust.g8.wms.pd.vanhanhkho.dto.TaoPhieuXuatRequest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcurrencyAndStressTest {

    @Autowired
    private IdGenerator idGenerator;

    @Autowired
    private TonKhoService tonKhoService;

    @Autowired
    private YeuCauCapPhatService yeuCauCapPhatService;

    @Autowired
    private NhapKhoService nhapKhoService;

    @Autowired
    private XuatKhoService xuatKhoService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private <T> T asUser(WmsUserPrincipal principal, Callable<T> action) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
        try {
            return action.call();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private WmsUserPrincipal deptStaffPrincipal() {
        return new WmsUserPrincipal("hieulc.kt", "", "NV002", "Lý Công Hiếu", "PB-KT",
                false, true, true, List.of("ROLE_DEPT_STAFF"), List.of("PERM_REQUEST_CREATE"));
    }

    private WmsUserPrincipal mgrPrincipal() {
        return new WmsUserPrincipal("hieupd.qlk", "", "NV003", "Phạm Duy Hiếu", "PB-KHOVAN",
                false, true, true, List.of("ROLE_WAREHOUSE_MGR"), List.of("PERM_REQUEST_APPROVE"));
    }

    private WmsUserPrincipal staffPrincipal() {
        return new WmsUserPrincipal("ducdd.kho", "", "NV006", "Đỗ Duy Đức", "PB-KHOVAN",
                false, true, true, List.of("ROLE_WAREHOUSE_STAFF"), List.of("PERM_NHAP_KHO", "PERM_XUAT_KHO"));
    }

    private void seedItem(String maVt, int stockTT, int stockCN) {
        jdbcTemplate.update(
                "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, ma_danh_muc, trang_thai) VALUES (?, ?, 'Cái', 'DM-TBTH', 'DANG_SU_DUNG')",
                maVt, "VT Stress " + maVt
        );
        if (stockTT >= 0) {
            jdbcTemplate.update(
                    "INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke) " +
                            "VALUES ('KHO-TT-01', ?, ?, 0, 5, 1000, FALSE)",
                    maVt, stockTT
            );
        }
        if (stockCN >= 0) {
            jdbcTemplate.update(
                    "INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke) " +
                            "VALUES ('KHO-CN-01', ?, ?, 0, 5, 1000, FALSE)",
                    maVt, stockCN
            );
        }
    }

    @Test
    void idGenerator_concurrentStressUniquenessDayRolloverAndDbHighWaterSync() throws Exception {
        int threads = 32;
        int perThread = 40;
        LocalDate testDate = LocalDate.of(2099, 1, 15);
        Set<String> generated = ConcurrentHashMap.newKeySet();
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                for (int i = 0; i < perThread; i++) {
                    generated.add(idGenerator.nextCode("PNK", "phieu_nhap_kho", "ma_phieu_nhap", testDate));
                }
                return null;
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            try {
                f.get(30, TimeUnit.SECONDS);
            } catch (Throwable ex) {
                errors.add(ex);
            }
        }
        pool.shutdownNow();

        assertThat(errors).isEmpty();
        assertThat(generated).hasSize(threads * perThread);
        assertThat(generated).allMatch(code -> code.matches("^PNK-20990115-\\d{3,}$"));

        // Day rollover resets sequence to 001
        String nextDayCode = idGenerator.nextCode("PNK", "phieu_nhap_kho", "ma_phieu_nhap", testDate.plusDays(1));
        assertThat(nextDayCode).isEqualTo("PNK-20990116-001");

        // DB high-water mark > in-memory map sync: insert 5000 directly into DB
        jdbcTemplate.update(
                "INSERT INTO phieu_nhap_kho (ma_phieu_nhap, ma_kho, ma_nv_nhap, ly_do_nhap, trang_thai) " +
                        "VALUES ('PNK-20990115-5000', 'KHO-TT-01', 'NV006', 'PHAN_BO_CAP_TREN', 'DA_XAC_NHAN')"
        );
        String afterDbJump = idGenerator.nextCode("PNK", "phieu_nhap_kho", "ma_phieu_nhap", testDate);
        assertThat(afterDbJump).isEqualTo("PNK-20990115-5001");
    }

    @Test
    void concurrentFirstTimeImports_sameNewItem_zeroPkCollisionsAndExactBalance() throws Exception {
        String maVt = "VT-CONC-NEW1";
        jdbcTemplate.update(
                "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, ma_danh_muc, trang_thai) VALUES (?, 'New Concurrent Item', 'Cái', 'DM-TBTH', 'DANG_SU_DUNG')",
                maVt
        );

        int threads = 16;
        int qtyPerThread = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());
        WmsUserPrincipal staff = staffPrincipal();

        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            final int idx = t;
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                asUser(staff, () -> {
                    TaoPhieuNhapRequest req = new TaoPhieuNhapRequest();
                    req.setMaKho("KHO-TT-01");
                    req.setLyDoNhap("PHAN_BO_CAP_TREN");
                    req.setGhiChu("Concurrent first import #" + idx);
                    TaoPhieuNhapRequest.MucNhapRequest item = new TaoPhieuNhapRequest.MucNhapRequest();
                    item.setMaVt(maVt);
                    item.setSoLuongGiao(qtyPerThread);
                    item.setSoLuongThucNhan(qtyPerThread);
                    req.setItems(List.of(item));
                    return nhapKhoService.createImport(req);
                });
                return null;
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            try {
                f.get(30, TimeUnit.SECONDS);
            } catch (Throwable ex) {
                errors.add(ex);
            }
        }
        pool.shutdownNow();

        assertThat(errors).isEmpty();
        Integer finalStock = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        Integer ledgerSum = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(so_luong_phat_sinh), 0) FROM the_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        assertThat(finalStock).isEqualTo(threads * qtyPerThread);
        assertThat(ledgerSum).isEqualTo(threads * qtyPerThread);
    }

    @Test
    void concurrentExports_competingForLimitedStock_zeroOversellAndExactLedger() throws Exception {
        String maVt = "VT-CONC-EXP1";
        seedItem(maVt, 25, -1);
        jdbcTemplate.update(
                "INSERT INTO the_kho (ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu) " +
                        "VALUES ('KHO-TT-01', ?, 'NHAP_KHO', 25, 25, 'PNK-SEED-CONC')",
                maVt
        );

        int threads = 20;
        int exportQty = 3; // 25 / 3 => strictly 8 succeed (24 deducted, 1 remaining), 12 fail
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger(0);
        AtomicInteger insufficient = new AtomicInteger(0);
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());
        WmsUserPrincipal staff = staffPrincipal();

        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    asUser(staff, () -> {
                        TaoPhieuXuatRequest req = new TaoPhieuXuatRequest();
                        req.setMaKho("KHO-TT-01");
                        req.setMaKhoNhan("KHO-CN-01");
                        req.setLyDoXuat("CHUYEN_KHO_DI");
                        TaoPhieuXuatRequest.MucXuatRequest item = new TaoPhieuXuatRequest.MucXuatRequest();
                        item.setMaVt(maVt);
                        item.setSoLuongThucXuat(exportQty);
                        req.setItems(List.of(item));
                        return xuatKhoService.createExport(req);
                    });
                    succeeded.incrementAndGet();
                } catch (InsufficientStockException ex) {
                    insufficient.incrementAndGet();
                } catch (Throwable ex) {
                    unexpected.add(ex);
                }
                return null;
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertThat(unexpected).isEmpty();
        assertThat(succeeded.get()).isEqualTo(8);
        assertThat(insufficient.get()).isEqualTo(12);

        Integer finalStock = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        Integer ledgerSum = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(so_luong_phat_sinh), 0) FROM the_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        assertThat(finalStock).isEqualTo(1);
        assertThat(ledgerSum).isEqualTo(1);
    }

    @Test
    void concurrentApprovals_competingForLimitedStock_zeroOverReservation() throws Exception {
        String maVt = "VT-CONC-RES1";
        seedItem(maVt, 15, -1);

        int numRequests = 12; // each requests 2 -> total 24 > 15 -> strictly 7 succeed (14 reserved), 5 fail
        WmsUserPrincipal dept = deptStaffPrincipal();
        WmsUserPrincipal mgr = mgrPrincipal();
        List<String> ycIds = new ArrayList<>();
        for (int i = 0; i < numRequests; i++) {
            YeuCauCapPhat yc = asUser(dept, () -> {
                CapPhatDtos.CreateRequestBody body = new CapPhatDtos.CreateRequestBody();
                body.setMaPhongBan("PB-KT");
                body.setNgayMongMuonNhan(LocalDate.now().plusDays(1));
                body.setMucDichSuDung("Stress test approval");
                body.setGuiNgay(true);
                CapPhatDtos.RequestItemLine line = new CapPhatDtos.RequestItemLine();
                line.setMaVt(maVt);
                line.setSoLuongYeuCau(2);
                body.setItems(List.of(line));
                return yeuCauCapPhatService.createRequest(body);
            });
            ycIds.add(yc.getMaYeuCau());
        }

        ExecutorService pool = Executors.newFixedThreadPool(numRequests);
        CountDownLatch ready = new CountDownLatch(numRequests);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger approved = new AtomicInteger(0);
        AtomicInteger rejectedInsufficient = new AtomicInteger(0);
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (String maYc : ycIds) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    asUser(mgr, () -> {
                        CapPhatDtos.DecisionBody decision = new CapPhatDtos.DecisionBody();
                        decision.setMaKho("KHO-TT-01");
                        decision.setQuyetDinh("DUYET_TOAN_PHAN");
                        return yeuCauCapPhatService.decideRequest(maYc, decision);
                    });
                    approved.incrementAndGet();
                } catch (InsufficientStockException ex) {
                    rejectedInsufficient.incrementAndGet();
                } catch (Throwable ex) {
                    unexpected.add(ex);
                }
                return null;
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertThat(unexpected).isEmpty();
        assertThat(approved.get()).isEqualTo(7);
        assertThat(rejectedInsufficient.get()).isEqualTo(5);

        Integer reserved = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        assertThat(reserved).isEqualTo(14);
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", maVt)).isEqualTo(1);
    }

    @Test
    void concurrentDoubleApprovalOnSameRequest_onlyOneWinsZeroDoubleReservation() throws Exception {
        String maVt = "VT-CONC-DBL1";
        seedItem(maVt, 50, -1);

        WmsUserPrincipal dept = deptStaffPrincipal();
        WmsUserPrincipal mgr = mgrPrincipal();
        YeuCauCapPhat yc = asUser(dept, () -> {
            CapPhatDtos.CreateRequestBody body = new CapPhatDtos.CreateRequestBody();
            body.setMaPhongBan("PB-KT");
            body.setNgayMongMuonNhan(LocalDate.now().plusDays(1));
            body.setMucDichSuDung("Double approval race test");
            body.setGuiNgay(true);
            CapPhatDtos.RequestItemLine line = new CapPhatDtos.RequestItemLine();
            line.setMaVt(maVt);
            line.setSoLuongYeuCau(5);
            body.setItems(List.of(line));
            return yeuCauCapPhatService.createRequest(body);
        });

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger(0);
        AtomicInteger rejectedState = new AtomicInteger(0);
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    asUser(mgr, () -> {
                        CapPhatDtos.DecisionBody decision = new CapPhatDtos.DecisionBody();
                        decision.setMaKho("KHO-TT-01");
                        decision.setQuyetDinh("DUYET_TOAN_PHAN");
                        return yeuCauCapPhatService.decideRequest(yc.getMaYeuCau(), decision);
                    });
                    succeeded.incrementAndGet();
                } catch (BusinessException ex) {
                    rejectedState.incrementAndGet();
                } catch (Throwable ex) {
                    unexpected.add(ex);
                }
                return null;
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertThat(unexpected).isEmpty();
        assertThat(succeeded.get()).isEqualTo(1);
        assertThat(rejectedState.get()).isEqualTo(9);

        Integer reserved = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        Integer historyCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lich_su_phe_duyet WHERE ma_yeu_cau=?", Integer.class, yc.getMaYeuCau());
        assertThat(reserved).isEqualTo(5);
        assertThat(historyCount).isEqualTo(1);
    }

    @Test
    void concurrentHandoverAndCancelRace_exactlyOneWinsNoDoubleDeduction() throws Exception {
        String maVt = "VT-CONC-HND1";
        seedItem(maVt, 50, -1);
        WmsUserPrincipal dept = deptStaffPrincipal();
        WmsUserPrincipal mgr = mgrPrincipal();
        WmsUserPrincipal staff = staffPrincipal();

        // Part A: 10 threads race confirmHandover on same PXK -> strictly 1 succeeds
        YeuCauCapPhat ycA = asUser(dept, () -> {
            CapPhatDtos.CreateRequestBody body = new CapPhatDtos.CreateRequestBody();
            body.setMaPhongBan("PB-KT");
            body.setNgayMongMuonNhan(LocalDate.now().plusDays(1));
            body.setMucDichSuDung("Handover race A");
            body.setGuiNgay(true);
            CapPhatDtos.RequestItemLine line = new CapPhatDtos.RequestItemLine();
            line.setMaVt(maVt);
            line.setSoLuongYeuCau(4);
            body.setItems(List.of(line));
            return yeuCauCapPhatService.createRequest(body);
        });
        asUser(mgr, () -> {
            CapPhatDtos.DecisionBody d = new CapPhatDtos.DecisionBody();
            d.setMaKho("KHO-TT-01");
            d.setQuyetDinh("DUYET_TOAN_PHAN");
            return yeuCauCapPhatService.decideRequest(ycA.getMaYeuCau(), d);
        });
        PhieuXuatKho pxkA = asUser(staff, () -> {
            TaoPhieuXuatRequest req = new TaoPhieuXuatRequest();
            req.setMaKho("KHO-TT-01");
            req.setMaYeuCau(ycA.getMaYeuCau());
            req.setLyDoXuat("CAP_PHAT_NOI_BO");
            req.setXacNhanHaiBen(false);
            TaoPhieuXuatRequest.MucXuatRequest item = new TaoPhieuXuatRequest.MucXuatRequest();
            item.setMaVt(maVt);
            item.setSoLuongThucXuat(4);
            req.setItems(List.of(item));
            return xuatKhoService.createExport(req);
        });

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch readyA = new CountDownLatch(threads);
        CountDownLatch startA = new CountDownLatch(1);
        AtomicInteger handoverOk = new AtomicInteger(0);
        AtomicInteger handoverConflict = new AtomicInteger(0);
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futuresA = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            futuresA.add(pool.submit(() -> {
                readyA.countDown();
                startA.await();
                try {
                    asUser(dept, () -> xuatKhoService.confirmHandover(pxkA.getMaPhieuXuat()));
                    handoverOk.incrementAndGet();
                } catch (ConflictException ex) {
                    handoverConflict.incrementAndGet();
                } catch (Throwable ex) {
                    unexpected.add(ex);
                }
                return null;
            }));
        }
        assertThat(readyA.await(10, TimeUnit.SECONDS)).isTrue();
        startA.countDown();
        for (Future<?> f : futuresA) {
            f.get(30, TimeUnit.SECONDS);
        }
        assertThat(unexpected).isEmpty();
        assertThat(handoverOk.get()).isEqualTo(1);
        assertThat(handoverConflict.get()).isEqualTo(9);

        // Part B: 5 iterations of 1 confirmHandover vs 1 cancelExport simultaneously on the same PXK
        int expectedStock = 46;
        for (int round = 0; round < 5; round++) {
            YeuCauCapPhat ycB = asUser(dept, () -> {
                CapPhatDtos.CreateRequestBody body = new CapPhatDtos.CreateRequestBody();
                body.setMaPhongBan("PB-KT");
                body.setNgayMongMuonNhan(LocalDate.now().plusDays(1));
                body.setMucDichSuDung("Handover vs Cancel race");
                body.setGuiNgay(true);
                CapPhatDtos.RequestItemLine line = new CapPhatDtos.RequestItemLine();
                line.setMaVt(maVt);
                line.setSoLuongYeuCau(3);
                body.setItems(List.of(line));
                return yeuCauCapPhatService.createRequest(body);
            });
            asUser(mgr, () -> {
                CapPhatDtos.DecisionBody d = new CapPhatDtos.DecisionBody();
                d.setMaKho("KHO-TT-01");
                d.setQuyetDinh("DUYET_TOAN_PHAN");
                return yeuCauCapPhatService.decideRequest(ycB.getMaYeuCau(), d);
            });
            PhieuXuatKho pxkB = asUser(staff, () -> {
                TaoPhieuXuatRequest req = new TaoPhieuXuatRequest();
                req.setMaKho("KHO-TT-01");
                req.setMaYeuCau(ycB.getMaYeuCau());
                req.setLyDoXuat("CAP_PHAT_NOI_BO");
                req.setXacNhanHaiBen(false);
                TaoPhieuXuatRequest.MucXuatRequest item = new TaoPhieuXuatRequest.MucXuatRequest();
                item.setMaVt(maVt);
                item.setSoLuongThucXuat(3);
                req.setItems(List.of(item));
                return xuatKhoService.createExport(req);
            });

            CountDownLatch readyB = new CountDownLatch(2);
            CountDownLatch startB = new CountDownLatch(1);
            AtomicInteger winCount = new AtomicInteger(0);
            AtomicInteger conflictCount = new AtomicInteger(0);
            AtomicInteger handoverWon = new AtomicInteger(0);

            Future<?> f1 = pool.submit(() -> {
                readyB.countDown();
                startB.await();
                try {
                    asUser(dept, () -> xuatKhoService.confirmHandover(pxkB.getMaPhieuXuat()));
                    winCount.incrementAndGet();
                    handoverWon.incrementAndGet();
                } catch (ConflictException ex) {
                    conflictCount.incrementAndGet();
                }
                return null;
            });
            Future<?> f2 = pool.submit(() -> {
                readyB.countDown();
                startB.await();
                try {
                    asUser(staff, () -> xuatKhoService.cancelExport(pxkB.getMaPhieuXuat()));
                    winCount.incrementAndGet();
                } catch (ConflictException ex) {
                    conflictCount.incrementAndGet();
                }
                return null;
            });
            assertThat(readyB.await(10, TimeUnit.SECONDS)).isTrue();
            startB.countDown();
            f1.get(30, TimeUnit.SECONDS);
            f2.get(30, TimeUnit.SECONDS);

            assertThat(winCount.get()).isEqualTo(1);
            assertThat(conflictCount.get()).isEqualTo(1);
            if (handoverWon.get() == 1) {
                expectedStock -= 3;
            }
        }
        pool.shutdownNow();

        Integer actualStock = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        Integer reserved = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        assertThat(actualStock).isEqualTo(expectedStock);
        assertThat(reserved).isZero();
    }

    @Test
    void concurrentTwoWayTransferImports_enforcesBr25ZeroOverReceipt() throws Exception {
        String maVt = "VT-CONC-TRN1";
        seedItem(maVt, 30, 0);
        WmsUserPrincipal staff = staffPrincipal();

        // Export 10 from KHO-TT-01 -> KHO-CN-01
        asUser(staff, () -> {
            TaoPhieuXuatRequest exp = new TaoPhieuXuatRequest();
            exp.setMaKho("KHO-TT-01");
            exp.setMaKhoNhan("KHO-CN-01");
            exp.setLyDoXuat("CHUYEN_KHO_DI");
            TaoPhieuXuatRequest.MucXuatRequest item = new TaoPhieuXuatRequest.MucXuatRequest();
            item.setMaVt(maVt);
            item.setSoLuongThucXuat(10);
            exp.setItems(List.of(item));
            return xuatKhoService.createExport(exp);
        });

        int threads = 10;
        int qtyEach = 3; // 10 / 3 => max 3 succeed (9 imported <= 10), 7 fail BR25
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger(0);
        AtomicInteger rejectedBr25 = new AtomicInteger(0);
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    asUser(staff, () -> {
                        TaoPhieuNhapRequest imp = new TaoPhieuNhapRequest();
                        imp.setMaKho("KHO-CN-01");
                        imp.setMaKhoNguon("KHO-TT-01");
                        imp.setLyDoNhap("CHUYEN_KHO_DEN");
                        TaoPhieuNhapRequest.MucNhapRequest item = new TaoPhieuNhapRequest.MucNhapRequest();
                        item.setMaVt(maVt);
                        item.setSoLuongGiao(qtyEach);
                        item.setSoLuongThucNhan(qtyEach);
                        imp.setItems(List.of(item));
                        return nhapKhoService.createImport(imp);
                    });
                    succeeded.incrementAndGet();
                } catch (BusinessException ex) {
                    rejectedBr25.incrementAndGet();
                } catch (Throwable ex) {
                    unexpected.add(ex);
                }
                return null;
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertThat(unexpected).isEmpty();
        assertThat(succeeded.get()).isEqualTo(3);
        assertThat(rejectedBr25.get()).isEqualTo(7);
        assertThat(tonKhoService.layTonKhaDung("KHO-CN-01", maVt)).isEqualTo(9);
    }

    @Test
    void concurrentMixedImportsAndExports_finalStockMatchesTheKhoLedgerSum() throws Exception {
        String maVt = "VT-CONC-MIX1";
        seedItem(maVt, 50, -1);
        jdbcTemplate.update(
                "INSERT INTO the_kho (ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu) " +
                        "VALUES ('KHO-TT-01', ?, 'NHAP_KHO', 50, 50, 'PNK-SEED-MIX')",
                maVt
        );

        int importers = 8;
        int exporters = 8;
        int rounds = 3;
        ExecutorService pool = Executors.newFixedThreadPool(importers + exporters);
        CountDownLatch ready = new CountDownLatch(importers + exporters);
        CountDownLatch start = new CountDownLatch(1);
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());
        WmsUserPrincipal staff = staffPrincipal();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < importers; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                for (int r = 0; r < rounds; r++) {
                    asUser(staff, () -> {
                        TaoPhieuNhapRequest imp = new TaoPhieuNhapRequest();
                        imp.setMaKho("KHO-TT-01");
                        imp.setLyDoNhap("PHAN_BO_CAP_TREN");
                        TaoPhieuNhapRequest.MucNhapRequest item = new TaoPhieuNhapRequest.MucNhapRequest();
                        item.setMaVt(maVt);
                        item.setSoLuongGiao(4);
                        item.setSoLuongThucNhan(4);
                        imp.setItems(List.of(item));
                        return nhapKhoService.createImport(imp);
                    });
                }
                return null;
            }));
        }
        for (int e = 0; e < exporters; e++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                for (int r = 0; r < rounds; r++) {
                    try {
                        asUser(staff, () -> {
                            TaoPhieuXuatRequest exp = new TaoPhieuXuatRequest();
                            exp.setMaKho("KHO-TT-01");
                            exp.setMaKhoNhan("KHO-CN-01");
                            exp.setLyDoXuat("CHUYEN_KHO_DI");
                            TaoPhieuXuatRequest.MucXuatRequest item = new TaoPhieuXuatRequest.MucXuatRequest();
                            item.setMaVt(maVt);
                            item.setSoLuongThucXuat(3);
                            exp.setItems(List.of(item));
                            return xuatKhoService.createExport(exp);
                        });
                    } catch (InsufficientStockException ignored) {
                        // Hợp lệ nếu tại thời điểm đó tồn < 3
                    }
                }
                return null;
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            try {
                f.get(30, TimeUnit.SECONDS);
            } catch (Throwable ex) {
                unexpected.add(ex);
            }
        }
        pool.shutdownNow();

        assertThat(unexpected).isEmpty();
        Integer finalStock = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        Integer reserved = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);
        Integer ledgerSum = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(so_luong_phat_sinh), 0) FROM the_kho WHERE ma_kho='KHO-TT-01' AND ma_vt=?", Integer.class, maVt);

        assertThat(finalStock).isGreaterThanOrEqualTo(0);
        assertThat(finalStock - reserved).isGreaterThanOrEqualTo(0);
        assertThat(finalStock).isEqualTo(ledgerSum);
    }
}
