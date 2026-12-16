package com.example.btl_nhom1;

import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.platform.app.InstrumentationRegistry;

import com.example.btl_nhom1.database.DatabaseHelper;
import com.example.btl_nhom1.model.Transaction;
import org.junit.Test;

import static org.junit.Assert.*;

/** Các bài kiểm thử chạy trên SQLite trong bộ nhớ, không đụng dữ liệu người dùng. */
public class WalletStoreTest {
    private static final String IN = WalletStore.INCOME, OUT = WalletStore.EXPENSE;

    private static DatabaseHelper bind(SQLiteDatabase db) {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        return new DatabaseHelper(context) {
            @Override public SQLiteDatabase getWritableDatabase() { return db; }
            @Override public SQLiteDatabase getReadableDatabase() { return db; }
        };
    }

    private static WalletStore prepare(SQLiteDatabase db) {
        DatabaseHelper helper = bind(db);
        helper.onCreate(db);
        return new WalletStore(db);
    }

    private static void reject(Runnable action) {
        try {
            action.run();
            fail("Dữ liệu sai phải bị từ chối");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage() != null);
        }
    }

    private static double scalar(SQLiteDatabase db, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            assertTrue(c.moveToFirst());
            return c.getDouble(0);
        }
    }

    @Test public void inputValidation() {
        assertEquals("Ví tiết kiệm", WalletRules.cleanName("  Ví   tiết kiệm  "));
        assertEquals(500000, WalletRules.parseMoney("500.000"));
        assertEquals(1000000, WalletRules.parseMoney("1000000"));
        assertEquals(0, WalletRules.parseMoney("0"));
        for (String s : new String[]{"", "-1", "3.5", "1,234", "1.23.456", "1000000000000000", "NaN"}) {
            reject(() -> WalletRules.parseMoney(s));
        }
        reject(() -> WalletRules.cleanName(" \t  "));
    }

    @Test public void addAndEditWallet() {
        try (SQLiteDatabase db = SQLiteDatabase.create(null)) {
            WalletStore store = prepare(db);
            int size = store.wallets().size();
            store.saveWallet(0, "  Quỹ  học phí ", 500000);
            assertEquals(size + 1, store.wallets().size());
            WalletStore.WalletRow added = store.wallets().get(size);
            assertEquals("Quỹ học phí", added.name);
            assertEquals(500000, added.balance, 0.001);
            reject(() -> store.saveWallet(0,"QUỸ HỌC PHÍ",0));
            reject(() -> store.saveWallet(0,"",0));
            reject(() -> store.saveWallet(0,"Nợ",-1));
            store.transfer(added.id, 1, 200000);
            store.saveWallet(added.id, "Quỹ học kỳ 2", 700000);
            WalletStore.WalletRow edited = store.wallets().get(size);
            assertEquals("Quỹ học kỳ 2", edited.name);
            assertEquals(500000, edited.balance, 0.001);
            assertEquals(700000, edited.opening, 0.001);
        }
    }

    @Test public void categoryCrudAndProtection() {
        try (SQLiteDatabase db = SQLiteDatabase.create(null)) {
            WalletStore store = prepare(db);
            int size = store.categories(OUT).size();
            store.saveCategory(0, "Gửi xe", OUT);
            int id = store.categories(OUT).get(size).id;
            reject(() -> store.saveCategory(0, " GỬI   XE  ", OUT));
            reject(() -> store.saveCategory(0, "abc", "OTHER"));
            store.saveCategory(id, "Hoàn tiền", IN);
            assertEquals(size, store.categories(OUT).size());
            assertEquals("Hoàn tiền", store.categories(IN).get(store.categories(IN).size()-1).name);
            store.deleteCategory(id);
            reject(() -> store.deleteCategory(id));
            WalletStore.CategoryRow first = store.categories(OUT).get(0);
            assertTrue(first.count > 0);
            reject(() -> store.deleteCategory(first.id));
            reject(() -> store.saveCategory(first.id, first.name, IN));
            store.saveCategory(first.id, "Ăn trưa", OUT);
            assertEquals("Ăn trưa", store.categories(OUT).get(0).name);
            assertEquals(first.total, store.categories(OUT).get(0).total, 0.001);
            assertEquals("Ăn trưa", bind(db).getTransactionById(2).getCategoryName());
            int study = store.categories(OUT).get(3).id;
            assertTrue(bind(db).insertOrUpdateBudget(study, 250000, "01/2027"));
            reject(() -> store.deleteCategory(study));
        }
    }

    @Test public void transferIsAtomic() {
        try (SQLiteDatabase db = SQLiteDatabase.create(null)) {
            WalletStore store = prepare(db);
            double before = store.wallets().get(0).balance;
            double other = store.wallets().get(1).balance;
            reject(() -> store.transfer(1, 1, 10));
            reject(() -> store.transfer(1, 2, 0));
            reject(() -> store.transfer(1, 2, (long) before + 1));
            reject(() -> store.transfer(1, 98765, 1));
            store.transfer(1, 2, 100000);
            assertEquals(before - 100000, store.wallets().get(0).balance, 0.001);
            assertEquals(other + 100000, store.wallets().get(1).balance, 0.001);
            assertEquals(1, scalar(db, "SELECT COUNT(*) FROM wallet_transfers"), 0);
            assertEquals(18500000, bind(db).getTotalBalance(), 0.001);
            assertEquals(15000000, bind(db).getTotalIncomeThisMonth(), 0.001);
            assertEquals(2600000, bind(db).getTotalExpenseThisMonth(), 0.001);
            db.execSQL("CREATE TRIGGER fail_test BEFORE INSERT ON wallet_transfers " +
                    "BEGIN SELECT RAISE(ABORT, 'test rollback'); END");
            try {
                store.transfer(1, 2, 1000);
                fail("Phải hủy toàn bộ lần chuyển khi gặp lỗi");
            } catch (SQLException expected) {
                assertEquals(before - 100000, store.wallets().get(0).balance, 0.001);
                assertEquals(other + 100000, store.wallets().get(1).balance, 0.001);
            }
        }
    }

    @Test public void transactionsUseNewRows() {
        try (SQLiteDatabase db = SQLiteDatabase.create(null)) {
            WalletStore store = prepare(db);
            DatabaseHelper h = bind(db);
            store.saveWallet(0, "MoMo", 500000);
            store.saveCategory(0, "Học phí", OUT);
            int wallet = h.getAllWallets().get(2).getId();
            int category = h.getCategoriesByType(OUT).get(5).getId();
            assertTrue(h.insertTransaction(new Transaction(50000, "2026-12-01", category, wallet, "Học", OUT)));
            assertEquals(450000, store.wallets().get(2).balance, 0.001);
            assertEquals(50000, store.categories(OUT).get(5).total, 0.001);
            store.saveWallet(wallet, "Ví học tập", 600000);
            assertEquals(550000, store.wallets().get(2).balance, 0.001);
            assertEquals(19050000, h.getTotalBalance(), 0.001);
            assertTrue(h.deleteTransaction(h.getRecentTransactions(1).get(0).getId()));
            assertEquals(600000, store.wallets().get(2).balance, 0.001);
            store.deleteCategory(category);
        }
    }
}
