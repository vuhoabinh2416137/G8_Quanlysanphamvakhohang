package vn.edu.hust.g8.wms.pd.common;

public enum LoaiChenhLech {
    KHOP,
    THUA,
    THIEU;

    public static LoaiChenhLech fromDelta(int chenhLech) {
        if (chenhLech > 0) {
            return THUA;
        }
        if (chenhLech < 0) {
            return THIEU;
        }
        return KHOP;
    }
}
