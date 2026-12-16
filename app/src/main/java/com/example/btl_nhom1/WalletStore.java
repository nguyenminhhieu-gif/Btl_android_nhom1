package com.example.btl_nhom1;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/** Phần 4 dùng chung SQLite với trang chủ và giao dịch. */
public final class WalletStore {
    static final String INCOME = "INCOME";
    static final String EXPENSE = "EXPENSE";

    static final class WalletRow {
        final int id;
        final String name;
        final double balance, opening;

        WalletRow(int id, String name, double balance, double opening) {
            this.id = id;
            this.name = name;
            this.balance = balance;
            this.opening = opening;
        }
    }

    static final class CategoryRow {
        final int id;
        final String name, type;
        final double total;
        final int count;

        CategoryRow(int id, String name, String type, double total, int count) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.total = total;
            this.count = count;
        }
    }

    private final SQLiteDatabase db;
    WalletStore(SQLiteDatabase db) {
        this.db = db;
    }

    // Chạy một lần khi cài mới hoặc nâng cấp từ phiên bản 1.
    public static void createSchema(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE wallet_transfers (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "source_id INTEGER NOT NULL, target_id INTEGER NOT NULL, " +
                "amount INTEGER NOT NULL CHECK(amount > 0), created_at INTEGER NOT NULL, " +
                "CHECK(source_id <> target_id))");
        // Số dư hiện tại của nhóm đã bao gồm các giao dịch mẫu.
        // Suy ngược số dư ban đầu một lần, không cộng các giao dịch mẫu lần thứ hai.
        db.execSQL("ALTER TABLE tbl_wallets ADD COLUMN opening_balance REAL NOT NULL DEFAULT 0");
        db.execSQL("UPDATE tbl_wallets SET opening_balance = balance - COALESCE((" +
                "SELECT SUM(CASE WHEN type='INCOME' THEN amount ELSE -amount END) " +
                "FROM tbl_transactions WHERE wallet_id=tbl_wallets.id), 0)");
    }

    List<WalletRow> wallets() {
        List<WalletRow> rows = new ArrayList<>();
        String sql = "SELECT id,name,balance,opening_balance FROM tbl_wallets ORDER BY id";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                rows.add(new WalletRow(c.getInt(0), c.getString(1), c.getDouble(2), c.getDouble(3)));
            }
        }
        return rows;
    }

    List<CategoryRow> categories(String type) {
        WalletRules.checkType(type);
        List<CategoryRow> rows = new ArrayList<>();
        String sql = "SELECT c.id,c.name,COALESCE(SUM(t.amount),0),COUNT(t.id) " +
                "FROM tbl_categories c LEFT JOIN tbl_transactions t ON t.category_id=c.id " +
                "WHERE c.type=? GROUP BY c.id,c.name ORDER BY c.id";
        try (Cursor c = db.rawQuery(sql, new String[]{type})) {
            while (c.moveToNext()) {
                rows.add(new CategoryRow(c.getInt(0), c.getString(1), type, c.getDouble(2), c.getInt(3)));
            }
        }
        return rows;
    }

    // id = 0 khi thêm. Khi sửa, chỉ thay đổi phần chênh lệch số dư ban đầu.
    void saveWallet(int id, String raw, long opening) {
        String name = WalletRules.cleanName(raw);
        WalletRules.checkAmount(opening, false);
        db.beginTransaction();
        try {
            WalletRow current = null;
            for (WalletRow row : wallets()) {
                if (row.id == id) current = row;
                else if (WalletRules.key(row.name).equals(WalletRules.key(name)))
                    throw new IllegalArgumentException("Tên ví đã tồn tại.");
            }
            ContentValues values = new ContentValues();
            values.put("name", name);
            values.put("opening_balance", opening);
            if (id == 0) {
                values.put("balance", opening);
                values.put("icon", "ic_wallet");
                db.insertOrThrow("tbl_wallets", null, values);
            } else {
                if (current == null) throw new IllegalArgumentException("Không tìm thấy ví.");
                values.put("balance", current.balance + (opening - current.opening));
                checkOne(db.update("tbl_wallets", values, "id=?", new String[]{String.valueOf(id)}));
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void saveCategory(int id, String raw, String type) {
        String name = WalletRules.cleanName(raw);
        WalletRules.checkType(type);
        db.beginTransaction();
        try {
            for (CategoryRow row : categories(type)) {
                if (row.id != id && WalletRules.key(row.name).equals(WalletRules.key(name)))
                    throw new IllegalArgumentException("Tên danh mục đã có trong nhóm này.");
            }
            ContentValues values = new ContentValues();
            values.put("name", name);
            values.put("type", type);
            if (id == 0) {
                values.put("icon", "ic_category");
                db.insertOrThrow("tbl_categories", null, values);
            } else {
                String oldType = findType(id);
                if (!type.equals(oldType)) checkUnused(id);
                checkOne(db.update("tbl_categories", values, "id=?", new String[]{String.valueOf(id)}));
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void deleteCategory(int id) {
        db.beginTransaction();
        try {
            findType(id);
            checkUnused(id);
            checkOne(db.delete("tbl_categories", "id=?", new String[]{String.valueOf(id)}));
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private String findType(int id) {
        try (Cursor c = db.rawQuery("SELECT type FROM tbl_categories WHERE id=?",
                new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) return c.getString(0);
            throw new IllegalArgumentException("Không tìm thấy danh mục.");
        }
    }

    private void checkUnused(int id) {
        String sql = "SELECT 1 FROM tbl_transactions WHERE category_id=? UNION ALL " +
                "SELECT 1 FROM tbl_budgets WHERE category_id=? LIMIT 1";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(id), String.valueOf(id)})) {
            if (c.moveToFirst()) throw new IllegalArgumentException(
                    "Danh mục đang có giao dịch hoặc ngân sách. Bạn chỉ có thể đổi tên.");
        }
    }

    // Chuyển nội bộ là một thao tác nguyên tử. Không ghi thêm một khoản thu hay chi.
    void transfer(int from, int to, long amount) {
        WalletRules.checkAmount(amount, true);
        if (from == to) throw new IllegalArgumentException("Hãy chọn hai ví khác nhau.");
        db.beginTransaction();
        try {
            WalletRow source = null, target = null;
            for (WalletRow row : wallets()) {
                if (row.id == from) source = row;
                if (row.id == to) target = row;
            }
            if (source == null || target == null) throw new IllegalArgumentException("Không tìm thấy ví.");
            if (source.balance < amount) throw new IllegalArgumentException("Ví chuyển không đủ tiền.");
            if (target.balance + amount > WalletRules.LIMIT)
                throw new IllegalArgumentException("Số dư ví nhận vượt giới hạn.");
            setBalance(from, source.balance - amount);
            setBalance(to, target.balance + amount);
            db.execSQL("INSERT INTO wallet_transfers(source_id,target_id,amount,created_at) VALUES(?,?,?,?)",
                    new Object[]{from, to, amount, System.currentTimeMillis()});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void setBalance(int id, double balance) {
        ContentValues values = new ContentValues();
        values.put("balance", balance);
        checkOne(db.update("tbl_wallets", values, "id=?", new String[]{String.valueOf(id)}));
    }

    private void checkOne(int rows) {
        if (rows != 1) throw new IllegalArgumentException("Dữ liệu đã thay đổi. Vui lòng thử lại.");
    }
}
