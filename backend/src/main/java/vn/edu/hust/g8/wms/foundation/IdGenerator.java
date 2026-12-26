package vn.edu.hust.g8.wms.foundation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Bộ sinh mã chứng từ chuẩn theo quy ước G8 Internal WMS:
 * YC-YYYYMMDD-XXX, PNK-YYYYMMDD-XXX, PXK-YYYYMMDD-XXX,
 * BBBG-YYYYMMDD-XXX, PKK-YYYYMMDD-XXX, PCB-YYYYMMDD-XXX, LOG-YYYYMMDD-XXX.
 */
@Component
public class IdGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[a-z_]+$");
    private static final Pattern PREFIX_PATTERN = Pattern.compile("^[A-Z0-9]+$");

    private static final Map<String, Set<String>> ALLOWED_TARGETS = Map.of(
            "yeu_cau_cap_phat", Set.of("ma_yeu_cau"),
            "phieu_nhap_kho", Set.of("ma_phieu_nhap"),
            "phieu_xuat_kho", Set.of("ma_phieu_xuat", "ma_bbbg"),
            "phien_kiem_ke", Set.of("ma_phien"),
            "nhat_ky_kiem_toan", Set.of("ma_tham_chieu")
    );

    private final JdbcTemplate jdbcTemplate;
    private final ConcurrentHashMap<String, AtomicInteger> highWaterMarks = new ConcurrentHashMap<>();

    public IdGenerator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public synchronized String nextCode(String prefix, String tableName, String pkColumn) {
        return nextCode(prefix, tableName, pkColumn, LocalDate.now());
    }

    public synchronized String nextCode(String prefix, String tableName, String pkColumn, LocalDate date) {
        validateInputs(prefix, tableName, pkColumn);

        String dayPart = (date != null ? date : LocalDate.now()).format(DATE_FMT);
        String codePrefix = prefix + "-" + dayPart + "-";

        int dbMax = queryMaxSeq(tableName, pkColumn, codePrefix);

        // PCB có thể xuất hiện trên cả phieu_nhap_kho và phieu_xuat_kho
        String counterKey;
        if ("PCB".equals(prefix)) {
            counterKey = "PCB:" + dayPart;
            if ("phieu_nhap_kho".equals(tableName)) {
                dbMax = Math.max(dbMax, queryMaxSeq("phieu_xuat_kho", "ma_phieu_xuat", codePrefix));
            } else if ("phieu_xuat_kho".equals(tableName)) {
                dbMax = Math.max(dbMax, queryMaxSeq("phieu_nhap_kho", "ma_phieu_nhap", codePrefix));
            }
        } else {
            counterKey = tableName + ":" + pkColumn + ":" + codePrefix;
        }

        AtomicInteger counter = highWaterMarks.computeIfAbsent(counterKey, k -> new AtomicInteger(0));
        int nextSeq = Math.max(dbMax, counter.get()) + 1;
        counter.set(nextSeq);

        return String.format("%s%03d", codePrefix, nextSeq);
    }

    private int queryMaxSeq(String tableName, String pkColumn, String codePrefix) {
        String sql = "SELECT " + pkColumn + " FROM " + tableName + " WHERE " + pkColumn + " LIKE ?";
        List<String> existingCodes = jdbcTemplate.queryForList(sql, String.class, codePrefix + "%");
        int maxSeq = 0;
        for (String code : existingCodes) {
            if (code == null || !code.startsWith(codePrefix)) {
                continue;
            }
            String tail = code.substring(codePrefix.length());
            try {
                int parsed = Integer.parseInt(tail);
                if (parsed > maxSeq) {
                    maxSeq = parsed;
                }
            } catch (NumberFormatException ignored) {
                // Bỏ qua các mã không đúng hậu tố số
            }
        }
        return maxSeq;
    }

    private void validateInputs(String prefix, String tableName, String pkColumn) {
        if (prefix == null || !PREFIX_PATTERN.matcher(prefix).matches()) {
            throw new IllegalArgumentException("Tiền tố mã chứng từ không hợp lệ: " + prefix);
        }
        if (tableName == null || !IDENTIFIER_PATTERN.matcher(tableName).matches()
                || pkColumn == null || !IDENTIFIER_PATTERN.matcher(pkColumn).matches()) {
            throw new IllegalArgumentException("Tên bảng hoặc cột không hợp lệ");
        }
        Set<String> allowedCols = ALLOWED_TARGETS.get(tableName);
        if (allowedCols == null || !allowedCols.contains(pkColumn)) {
            throw new IllegalArgumentException("Cặp bảng/cột không nằm trong danh sách cho phép: " + tableName + "." + pkColumn);
        }
    }
}
