package com.example.btl_nhom1;

import java.text.Normalizer;
import java.util.Locale;

/** Quy tắc nhập liệu cho ví và danh mục. Tất cả số tiền nhập theo đồng. */
final class WalletRules {
    static final long LIMIT = 999_999_999_999_999L;

    static String cleanName(String raw) {
        String text = Normalizer.normalize(raw == null ? "" : raw, Normalizer.Form.NFC)
                .replaceAll("[\\s\\p{Z}]+", " ").trim();
        if (text.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập tên.");
        if (text.length() > 50) throw new IllegalArgumentException("Tên chỉ được dài tối đa 50 ký tự.");
        return text;
    }

    static String key(String name) {
        return cleanName(name).toLowerCase(Locale.ROOT);
    }

    static long parseMoney(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (!s.matches("[0-9]+|[0-9]{1,3}(\\.[0-9]{3})+")) {
            throw new IllegalArgumentException("Nhập số tiền bằng đồng, ví dụ 500000 hoặc 500.000.");
        }
        try {
            long value = Long.parseLong(s.replace(".", ""));
            if (value <= LIMIT) return value;
        } catch (NumberFormatException ignored) {
            // Số vượt giới hạn long.
        }
        throw new IllegalArgumentException("Số tiền tối đa là 999.999.999.999.999 đ.");
    }

    static void checkAmount(long value, boolean transfer) {
        if (value < 0 || value > LIMIT || (transfer && value == 0)) {
            throw new IllegalArgumentException(transfer
                    ? "Số tiền chuyển phải lớn hơn 0 và không quá 15 chữ số."
                    : "Số dư ban đầu phải từ 0 đến 999.999.999.999.999 đ.");
        }
    }

    static void checkType(String type) {
        if (!"INCOME".equals(type) && !"EXPENSE".equals(type))
            throw new IllegalArgumentException("Vui lòng chọn thu nhập hoặc chi tiêu.");
    }
}
