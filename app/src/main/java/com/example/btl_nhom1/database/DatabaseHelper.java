package com.example.btl_nhom1.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.btl_nhom1.WalletStore;
import com.example.btl_nhom1.model.Budget;
import com.example.btl_nhom1.model.Category;
import com.example.btl_nhom1.model.Transaction;
import com.example.btl_nhom1.model.Wallet;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "QuanLyChiTieu.db";
    private static final int DATABASE_VERSION = 3;

    private final Context context;

    // Table Users
    public static final String TABLE_USERS = "tbl_users";
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NAME = "username";
    public static final String COL_USER_PASS = "password";
    public static final String COL_USER_FULLNAME = "full_name";

    // Table Wallets
    public static final String TABLE_WALLETS = "tbl_wallets";
    public static final String COL_WALLET_ID = "id";
    public static final String COL_WALLET_NAME = "name";
    public static final String COL_WALLET_BALANCE = "balance";
    public static final String COL_WALLET_ICON = "icon";
    public static final String COL_WALLET_USER_ID = "user_id";

    // Table Categories
    public static final String TABLE_CATEGORIES = "tbl_categories";
    public static final String COL_CAT_ID = "id";
    public static final String COL_CAT_NAME = "name";
    public static final String COL_CAT_TYPE = "type"; // INCOME / EXPENSE
    public static final String COL_CAT_ICON = "icon";
    public static final String COL_CAT_USER_ID = "user_id";

    // Table Transactions
    public static final String TABLE_TRANSACTIONS = "tbl_transactions";
    public static final String COL_TRANS_ID = "id";
    public static final String COL_TRANS_AMOUNT = "amount";
    public static final String COL_TRANS_DATE = "date";
    public static final String COL_TRANS_CAT_ID = "category_id";
    public static final String COL_TRANS_WALLET_ID = "wallet_id";
    public static final String COL_TRANS_NOTE = "note";
    public static final String COL_TRANS_TYPE = "type"; // INCOME / EXPENSE
    public static final String COL_TRANS_USER_ID = "user_id";

    // Table Budgets
    public static final String TABLE_BUDGETS = "tbl_budgets";
    public static final String COL_BUDGET_ID = "id";
    public static final String COL_BUDGET_CAT_ID = "category_id";
    public static final String COL_BUDGET_LIMIT = "limit_amount";
    public static final String COL_BUDGET_MONTH_YEAR = "month_year";
    public static final String COL_BUDGET_USER_ID = "user_id";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context;
    }

    public int getCurrentUserId() {
        if (context != null) {
            android.content.SharedPreferences prefs = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
            String username = prefs.getString("username", "admin");
            return getUserIdByUsername(username);
        }
        return 1;
    }

    public int getUserIdByUsername(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_NAME + " = ?", new String[]{username}, null, null, null);
        int userId = 1;
        if (cursor != null && cursor.moveToFirst()) {
            userId = cursor.getInt(0);
            cursor.close();
        }
        return userId;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create Users Table
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USER_NAME + " TEXT UNIQUE, " +
                COL_USER_PASS + " TEXT, " +
                COL_USER_FULLNAME + " TEXT)";
        db.execSQL(createUsersTable);

        // Create Wallets Table
        String createWalletsTable = "CREATE TABLE " + TABLE_WALLETS + " (" +
                COL_WALLET_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_WALLET_NAME + " TEXT, " +
                COL_WALLET_BALANCE + " REAL, " +
                COL_WALLET_ICON + " TEXT, " +
                COL_WALLET_USER_ID + " INTEGER DEFAULT 1)";
        db.execSQL(createWalletsTable);

        // Create Categories Table
        String createCategoriesTable = "CREATE TABLE " + TABLE_CATEGORIES + " (" +
                COL_CAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CAT_NAME + " TEXT, " +
                COL_CAT_TYPE + " TEXT, " +
                COL_CAT_ICON + " TEXT, " +
                COL_CAT_USER_ID + " INTEGER DEFAULT 1)";
        db.execSQL(createCategoriesTable);

        // Create Transactions Table
        String createTransactionsTable = "CREATE TABLE " + TABLE_TRANSACTIONS + " (" +
                COL_TRANS_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TRANS_AMOUNT + " REAL, " +
                COL_TRANS_DATE + " TEXT, " +
                COL_TRANS_CAT_ID + " INTEGER, " +
                COL_TRANS_WALLET_ID + " INTEGER, " +
                COL_TRANS_NOTE + " TEXT, " +
                COL_TRANS_TYPE + " TEXT, " +
                COL_TRANS_USER_ID + " INTEGER DEFAULT 1)";
        db.execSQL(createTransactionsTable);

        // Create Budgets Table
        String createBudgetsTable = "CREATE TABLE " + TABLE_BUDGETS + " (" +
                COL_BUDGET_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_BUDGET_CAT_ID + " INTEGER, " +
                COL_BUDGET_LIMIT + " REAL, " +
                COL_BUDGET_MONTH_YEAR + " TEXT, " +
                COL_BUDGET_USER_ID + " INTEGER DEFAULT 1)";
        db.execSQL(createBudgetsTable);

        // Seed Default Sample Data for admin (user_id = 1)
        seedDefaultData(db);
        WalletStore.createSchema(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            WalletStore.createSchema(db);
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_WALLETS + " ADD COLUMN " + COL_WALLET_USER_ID + " INTEGER DEFAULT 1");
                db.execSQL("ALTER TABLE " + TABLE_CATEGORIES + " ADD COLUMN " + COL_CAT_USER_ID + " INTEGER DEFAULT 1");
                db.execSQL("ALTER TABLE " + TABLE_TRANSACTIONS + " ADD COLUMN " + COL_TRANS_USER_ID + " INTEGER DEFAULT 1");
                db.execSQL("ALTER TABLE " + TABLE_BUDGETS + " ADD COLUMN " + COL_BUDGET_USER_ID + " INTEGER DEFAULT 1");
            } catch (Exception ignored) {}
        }
    }

    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_NAME + " = ? AND " + COL_USER_PASS + " = ?",
                new String[]{username, password}, null, null, null);
        boolean exists = (cursor != null && cursor.getCount() > 0);
        if (cursor != null) cursor.close();
        return exists;
    }

    public boolean registerUser(String username, String password, String fullName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_NAME, username);
        cv.put(COL_USER_PASS, password);
        cv.put(COL_USER_FULLNAME, fullName != null && !fullName.isEmpty() ? fullName : username);
        long newUserId = db.insert(TABLE_USERS, null, cv);
        if (newUserId != -1) {
            seedUserData((int) newUserId, db);
            return true;
        }
        return false;
    }

    /** Tạo môi trường dữ liệu trắng (chỉ có khung ví 0đ & danh mục cơ bản) cho người dùng mới */
    private void seedUserData(int userId, SQLiteDatabase db) {
        // Ví mặc định 0đ cho người dùng mới
        ContentValues w1 = new ContentValues();
        w1.put(COL_WALLET_NAME, "Ví tiền mặt");
        w1.put(COL_WALLET_BALANCE, 0);
        w1.put(COL_WALLET_ICON, "ic_wallet");
        w1.put(COL_WALLET_USER_ID, userId);
        db.insert(TABLE_WALLETS, null, w1);

        ContentValues w2 = new ContentValues();
        w2.put(COL_WALLET_NAME, "Tài khoản ngân hàng");
        w2.put(COL_WALLET_BALANCE, 0);
        w2.put(COL_WALLET_ICON, "ic_wallet");
        w2.put(COL_WALLET_USER_ID, userId);
        db.insert(TABLE_WALLETS, null, w2);

        // Danh mục chi tiêu mặc định cho người dùng mới
        addCategory(db, "Ăn uống", "EXPENSE", "ic_category", userId);
        addCategory(db, "Đi lại", "EXPENSE", "ic_category", userId);
        addCategory(db, "Mua sắm", "EXPENSE", "ic_category", userId);
        addCategory(db, "Học tập", "EXPENSE", "ic_category", userId);
        addCategory(db, "Giải trí", "EXPENSE", "ic_category", userId);

        // Danh mục thu nhập mặc định cho người dùng mới
        addCategory(db, "Lương", "INCOME", "ic_category", userId);
        addCategory(db, "Tiền thưởng", "INCOME", "ic_category", userId);
        addCategory(db, "Thu nhập khác", "INCOME", "ic_category", userId);
    }

    public boolean checkUsernameExists(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_NAME + " = ?", new String[]{username}, null, null, null);
        boolean exists = (cursor != null && cursor.getCount() > 0);
        if (cursor != null) cursor.close();
        return exists;
    }

    public String getUserFullName(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_FULLNAME},
                COL_USER_NAME + " = ?", new String[]{username}, null, null, null);
        String fullName = "Người dùng";
        if (cursor != null && cursor.moveToFirst()) {
            fullName = cursor.getString(0);
            cursor.close();
        }
        return fullName;
    }

    public boolean updateUserFullName(String username, String newFullName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_FULLNAME, newFullName);
        int rows = db.update(TABLE_USERS, cv, COL_USER_NAME + " = ?", new String[]{username});
        return rows > 0;
    }

    public boolean updateUserPassword(String username, String oldPassword, String newPassword) {
        if (!checkUser(username, oldPassword)) return false;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_PASS, newPassword);
        int rows = db.update(TABLE_USERS, cv, COL_USER_NAME + " = ?", new String[]{username});
        return rows > 0;
    }

    public int getUserTransactionCount(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_TRANSACTIONS + " WHERE " + COL_TRANS_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
        int count = 0;
        if (c.moveToFirst()) {
            count = c.getInt(0);
        }
        c.close();
        return count;
    }

    public int getUserWalletCount(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_WALLETS + " WHERE " + COL_WALLET_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
        int count = 0;
        if (c.moveToFirst()) {
            count = c.getInt(0);
        }
        c.close();
        return count;
    }

    private void seedDefaultData(SQLiteDatabase db) {
        int adminUserId = 1;

        // Seed Default Admin User
        ContentValues userVal = new ContentValues();
        userVal.put(COL_USER_NAME, "admin");
        userVal.put(COL_USER_PASS, "123456");
        userVal.put(COL_USER_FULLNAME, "Nguyễn Văn A");
        db.insert(TABLE_USERS, null, userVal);

        // Seed Default Wallets for Admin
        ContentValues w1 = new ContentValues();
        w1.put(COL_WALLET_NAME, "Ví tiền mặt");
        w1.put(COL_WALLET_BALANCE, 3500000);
        w1.put(COL_WALLET_ICON, "ic_wallet");
        w1.put(COL_WALLET_USER_ID, adminUserId);
        db.insert(TABLE_WALLETS, null, w1);

        ContentValues w2 = new ContentValues();
        w2.put(COL_WALLET_NAME, "Tài khoản ngân hàng");
        w2.put(COL_WALLET_BALANCE, 15000000);
        w2.put(COL_WALLET_ICON, "ic_wallet");
        w2.put(COL_WALLET_USER_ID, adminUserId);
        db.insert(TABLE_WALLETS, null, w2);

        // Seed Default Categories for Admin
        addCategory(db, "Ăn uống", "EXPENSE", "ic_category", adminUserId);
        addCategory(db, "Đi lại", "EXPENSE", "ic_category", adminUserId);
        addCategory(db, "Mua sắm", "EXPENSE", "ic_category", adminUserId);
        addCategory(db, "Học tập", "EXPENSE", "ic_category", adminUserId);
        addCategory(db, "Giải trí", "EXPENSE", "ic_category", adminUserId);

        addCategory(db, "Lương", "INCOME", "ic_category", adminUserId);
        addCategory(db, "Tiền thưởng", "INCOME", "ic_category", adminUserId);
        addCategory(db, "Thu nhập khác", "INCOME", "ic_category", adminUserId);

        // Current Date Format
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = sdf.format(new Date());

        // Seed Sample Transactions for Admin
        addTransaction(db, 15000000, today, 6, 2, "Lương tháng này", "INCOME", adminUserId);
        addTransaction(db, 1500000, today, 1, 1, "Ăn uống tuần đầu", "EXPENSE", adminUserId);
        addTransaction(db, 300000, today, 2, 1, "Đổ xăng & gửi xe", "EXPENSE", adminUserId);
        addTransaction(db, 800000, today, 3, 2, "Mua quần áo mới", "EXPENSE", adminUserId);

        // Seed Default Budget for Admin
        SimpleDateFormat monthFormat = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        String currentMonthYear = monthFormat.format(new Date());

        ContentValues b1 = new ContentValues();
        b1.put(COL_BUDGET_CAT_ID, 1);
        b1.put(COL_BUDGET_LIMIT, 3000000);
        b1.put(COL_BUDGET_MONTH_YEAR, currentMonthYear);
        b1.put(COL_BUDGET_USER_ID, adminUserId);
        db.insert(TABLE_BUDGETS, null, b1);
    }

    private void addCategory(SQLiteDatabase db, String name, String type, String icon, int userId) {
        ContentValues cv = new ContentValues();
        cv.put(COL_CAT_NAME, name);
        cv.put(COL_CAT_TYPE, type);
        cv.put(COL_CAT_ICON, icon);
        cv.put(COL_CAT_USER_ID, userId);
        db.insert(TABLE_CATEGORIES, null, cv);
    }

    private void addTransaction(SQLiteDatabase db, double amount, String date, int catId, int walletId, String note, String type, int userId) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TRANS_AMOUNT, amount);
        cv.put(COL_TRANS_DATE, date);
        cv.put(COL_TRANS_CAT_ID, catId);
        cv.put(COL_TRANS_WALLET_ID, walletId);
        cv.put(COL_TRANS_NOTE, note);
        cv.put(COL_TRANS_TYPE, type);
        cv.put(COL_TRANS_USER_ID, userId);
        db.insert(TABLE_TRANSACTIONS, null, cv);
    }

    // --- DATABASE HELPER QUERIES (SEPARATED BY LOGGED-IN USER) ---

    public double getTotalBalance() {
        int userId = getCurrentUserId();
        double total = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(" + COL_WALLET_BALANCE + ") FROM " + TABLE_WALLETS +
                " WHERE " + COL_WALLET_USER_ID + " = ?", new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        return total;
    }

    public double getTotalIncomeThisMonth() {
        int userId = getCurrentUserId();
        SimpleDateFormat monthSdf = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        String thisMonth = monthSdf.format(new Date());

        double total = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                " WHERE " + COL_TRANS_TYPE + " = 'INCOME' AND " + COL_TRANS_USER_ID + " = ? AND " + COL_TRANS_DATE + " LIKE ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId), thisMonth + "%"});
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        return total;
    }

    public double getTotalExpenseThisMonth() {
        int userId = getCurrentUserId();
        SimpleDateFormat monthSdf = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        String thisMonth = monthSdf.format(new Date());

        double total = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                " WHERE " + COL_TRANS_TYPE + " = 'EXPENSE' AND " + COL_TRANS_USER_ID + " = ? AND " + COL_TRANS_DATE + " LIKE ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId), thisMonth + "%"});
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        return total;
    }

    public List<Transaction> getRecentTransactions(int limit) {
        int userId = getCurrentUserId();
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT t." + COL_TRANS_ID + ", t." + COL_TRANS_AMOUNT + ", t." + COL_TRANS_DATE +
                ", t." + COL_TRANS_CAT_ID + ", c." + COL_CAT_NAME +
                ", t." + COL_TRANS_WALLET_ID + ", w." + COL_WALLET_NAME +
                ", t." + COL_TRANS_NOTE + ", t." + COL_TRANS_TYPE +
                " FROM " + TABLE_TRANSACTIONS + " t " +
                " LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_TRANS_CAT_ID + " = c." + COL_CAT_ID +
                " LEFT JOIN " + TABLE_WALLETS + " w ON t." + COL_TRANS_WALLET_ID + " = w." + COL_WALLET_ID +
                " WHERE t." + COL_TRANS_USER_ID + " = ?" +
                " ORDER BY t." + COL_TRANS_DATE + " DESC, t." + COL_TRANS_ID + " DESC LIMIT " + limit;

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                Transaction t = new Transaction(
                        cursor.getInt(0),
                        cursor.getDouble(1),
                        cursor.getString(2),
                        cursor.getInt(3),
                        cursor.getString(4) != null ? cursor.getString(4) : "Chưa phân loại",
                        cursor.getInt(5),
                        cursor.getString(6) != null ? cursor.getString(6) : "Ví chính",
                        cursor.getString(7),
                        cursor.getString(8)
                );
                list.add(t);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public Transaction getTransactionById(int id) {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t." + COL_TRANS_ID + ", t." + COL_TRANS_AMOUNT + ", t." + COL_TRANS_DATE +
                ", t." + COL_TRANS_CAT_ID + ", c." + COL_CAT_NAME +
                ", t." + COL_TRANS_WALLET_ID + ", w." + COL_WALLET_NAME +
                ", t." + COL_TRANS_NOTE + ", t." + COL_TRANS_TYPE +
                " FROM " + TABLE_TRANSACTIONS + " t " +
                " LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_TRANS_CAT_ID + " = c." + COL_CAT_ID +
                " LEFT JOIN " + TABLE_WALLETS + " w ON t." + COL_TRANS_WALLET_ID + " = w." + COL_WALLET_ID +
                " WHERE t." + COL_TRANS_ID + " = ? AND t." + COL_TRANS_USER_ID + " = ?";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(id), String.valueOf(userId)});
        Transaction t = null;
        if (cursor.moveToFirst()) {
            t = new Transaction(
                    cursor.getInt(0),
                    cursor.getDouble(1),
                    cursor.getString(2),
                    cursor.getInt(3),
                    cursor.getString(4) != null ? cursor.getString(4) : "Chưa phân loại",
                    cursor.getInt(5),
                    cursor.getString(6) != null ? cursor.getString(6) : "Ví chính",
                    cursor.getString(7),
                    cursor.getString(8)
            );
        }
        cursor.close();
        return t;
    }

    public boolean deleteTransaction(int transactionId) {
        Transaction t = getTransactionById(transactionId);
        if (t == null) return false;

        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            if ("INCOME".equals(t.getType())) {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " - " + t.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + t.getWalletId());
            } else {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " + " + t.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + t.getWalletId());
            }

            int deletedRows = db.delete(TABLE_TRANSACTIONS, COL_TRANS_ID + " = ?", new String[]{String.valueOf(transactionId)});
            if (deletedRows > 0) {
                db.setTransactionSuccessful();
                return true;
            }
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public boolean updateTransaction(Transaction oldT, Transaction newT) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            if ("INCOME".equals(oldT.getType())) {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " - " + oldT.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + oldT.getWalletId());
            } else {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " + " + oldT.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + oldT.getWalletId());
            }

            if ("INCOME".equals(newT.getType())) {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " + " + newT.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + newT.getWalletId());
            } else {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " - " + newT.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + newT.getWalletId());
            }

            ContentValues cv = new ContentValues();
            cv.put(COL_TRANS_AMOUNT, newT.getAmount());
            cv.put(COL_TRANS_DATE, newT.getDate());
            cv.put(COL_TRANS_CAT_ID, newT.getCategoryId());
            cv.put(COL_TRANS_WALLET_ID, newT.getWalletId());
            cv.put(COL_TRANS_NOTE, newT.getNote());
            cv.put(COL_TRANS_TYPE, newT.getType());

            int updatedRows = db.update(TABLE_TRANSACTIONS, cv, COL_TRANS_ID + " = ?", new String[]{String.valueOf(oldT.getId())});
            if (updatedRows > 0) {
                db.setTransactionSuccessful();
                return true;
            }
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public List<Transaction> searchAndFilterTransactions(String keyword, String timeFilter, int catId, int walletId) {
        int userId = getCurrentUserId();
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        StringBuilder query = new StringBuilder("SELECT t." + COL_TRANS_ID + ", t." + COL_TRANS_AMOUNT + ", t." + COL_TRANS_DATE +
                ", t." + COL_TRANS_CAT_ID + ", c." + COL_CAT_NAME +
                ", t." + COL_TRANS_WALLET_ID + ", w." + COL_WALLET_NAME +
                ", t." + COL_TRANS_NOTE + ", t." + COL_TRANS_TYPE +
                " FROM " + TABLE_TRANSACTIONS + " t " +
                " LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_TRANS_CAT_ID + " = c." + COL_CAT_ID +
                " LEFT JOIN " + TABLE_WALLETS + " w ON t." + COL_TRANS_WALLET_ID + " = w." + COL_WALLET_ID +
                " WHERE t." + COL_TRANS_USER_ID + " = ?");

        List<String> selectionArgs = new ArrayList<>();
        selectionArgs.add(String.valueOf(userId));

        if (keyword != null && !keyword.trim().isEmpty()) {
            query.append(" AND (t.").append(COL_TRANS_NOTE).append(" LIKE ? OR c.").append(COL_CAT_NAME).append(" LIKE ?)");
            String k = "%" + keyword.trim() + "%";
            selectionArgs.add(k);
            selectionArgs.add(k);
        }

        if (catId > 0) {
            query.append(" AND t.").append(COL_TRANS_CAT_ID).append(" = ?");
            selectionArgs.add(String.valueOf(catId));
        }

        if (walletId > 0) {
            query.append(" AND t.").append(COL_TRANS_WALLET_ID).append(" = ?");
            selectionArgs.add(String.valueOf(walletId));
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();

        if ("TODAY".equalsIgnoreCase(timeFilter)) {
            String today = sdf.format(cal.getTime());
            query.append(" AND t.").append(COL_TRANS_DATE).append(" = ?");
            selectionArgs.add(today);
        } else if ("THIS_WEEK".equalsIgnoreCase(timeFilter)) {
            cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
            String weekStart = sdf.format(cal.getTime());
            cal.add(Calendar.DAY_OF_MONTH, 6);
            String weekEnd = sdf.format(cal.getTime());
            query.append(" AND t.").append(COL_TRANS_DATE).append(" BETWEEN ? AND ?");
            selectionArgs.add(weekStart);
            selectionArgs.add(weekEnd);
        } else if ("THIS_MONTH".equalsIgnoreCase(timeFilter)) {
            SimpleDateFormat monthSdf = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
            String thisMonth = monthSdf.format(cal.getTime());
            query.append(" AND t.").append(COL_TRANS_DATE).append(" LIKE ?");
            selectionArgs.add(thisMonth + "%");
        }

        query.append(" ORDER BY t.").append(COL_TRANS_DATE).append(" DESC, t.").append(COL_TRANS_ID).append(" DESC");

        Cursor cursor = db.rawQuery(query.toString(), selectionArgs.toArray(new String[0]));
        if (cursor.moveToFirst()) {
            do {
                Transaction t = new Transaction(
                        cursor.getInt(0),
                        cursor.getDouble(1),
                        cursor.getString(2),
                        cursor.getInt(3),
                        cursor.getString(4) != null ? cursor.getString(4) : "Chưa phân loại",
                        cursor.getInt(5),
                        cursor.getString(6) != null ? cursor.getString(6) : "Ví chính",
                        cursor.getString(7),
                        cursor.getString(8)
                );
                list.add(t);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public Budget getMainBudget() {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getReadableDatabase();
        SimpleDateFormat monthFormat = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        String currentMonthYear = monthFormat.format(new Date());

        String query = "SELECT b." + COL_BUDGET_ID + ", b." + COL_BUDGET_CAT_ID + ", c." + COL_CAT_NAME +
                ", b." + COL_BUDGET_LIMIT + ", b." + COL_BUDGET_MONTH_YEAR +
                " FROM " + TABLE_BUDGETS + " b " +
                " LEFT JOIN " + TABLE_CATEGORIES + " c ON b." + COL_BUDGET_CAT_ID + " = c." + COL_CAT_ID +
                " WHERE b." + COL_BUDGET_MONTH_YEAR + " = ? AND b." + COL_BUDGET_USER_ID + " = ? LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{currentMonthYear, String.valueOf(userId)});
        Budget budget = null;
        if (cursor.moveToFirst()) {
            int budgetId = cursor.getInt(0);
            int catId = cursor.getInt(1);
            String catName = cursor.getString(2);
            double limit = cursor.getDouble(3);
            String my = cursor.getString(4);

            double used = getUsedAmountForCategory(catId);
            budget = new Budget(budgetId, catId, catName, limit, used, my);
        }
        cursor.close();
        return budget;
    }

    public boolean insertOrUpdateBudget(int categoryId, double limitAmount, String monthYear) {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_BUDGET_CAT_ID, categoryId);
        cv.put(COL_BUDGET_LIMIT, limitAmount);
        cv.put(COL_BUDGET_MONTH_YEAR, monthYear);
        cv.put(COL_BUDGET_USER_ID, userId);

        String checkQuery = "SELECT " + COL_BUDGET_ID + " FROM " + TABLE_BUDGETS +
                " WHERE " + COL_BUDGET_CAT_ID + " = ? AND " + COL_BUDGET_MONTH_YEAR + " = ? AND " + COL_BUDGET_USER_ID + " = ?";
        Cursor cursor = db.rawQuery(checkQuery, new String[]{String.valueOf(categoryId), monthYear, String.valueOf(userId)});

        if (cursor.moveToFirst()) {
            int budgetId = cursor.getInt(0);
            cursor.close();
            int updated = db.update(TABLE_BUDGETS, cv, COL_BUDGET_ID + " = ?", new String[]{String.valueOf(budgetId)});
            return updated > 0;
        } else {
            cursor.close();
            long inserted = db.insert(TABLE_BUDGETS, null, cv);
            return inserted != -1;
        }
    }

    private double getUsedAmountForCategory(int categoryId) {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                " WHERE " + COL_TRANS_CAT_ID + " = ? AND " + COL_TRANS_TYPE + " = 'EXPENSE' AND " + COL_TRANS_USER_ID + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(categoryId), String.valueOf(userId)});
        double total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        return total;
    }

    public List<Category> getCategoriesByType(String type) {
        int userId = getCurrentUserId();
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_CATEGORIES + " WHERE " + COL_CAT_TYPE + " = ? AND " + COL_CAT_USER_ID + " = ?",
                new String[]{type, String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                Category c = new Category(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3)
                );
                list.add(c);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public List<Wallet> getAllWallets() {
        int userId = getCurrentUserId();
        List<Wallet> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_WALLETS + " WHERE " + COL_WALLET_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                Wallet w = new Wallet(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getDouble(2),
                        cursor.getString(3)
                );
                list.add(w);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public boolean insertTransaction(Transaction transaction) {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_TRANS_AMOUNT, transaction.getAmount());
            cv.put(COL_TRANS_DATE, transaction.getDate());
            cv.put(COL_TRANS_CAT_ID, transaction.getCategoryId());
            cv.put(COL_TRANS_WALLET_ID, transaction.getWalletId());
            cv.put(COL_TRANS_NOTE, transaction.getNote());
            cv.put(COL_TRANS_TYPE, transaction.getType());
            cv.put(COL_TRANS_USER_ID, userId);

            long result = db.insert(TABLE_TRANSACTIONS, null, cv);
            if (result == -1) {
                return false;
            }

            if ("INCOME".equals(transaction.getType())) {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " + " + transaction.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + transaction.getWalletId());
            } else {
                db.execSQL("UPDATE " + TABLE_WALLETS + " SET " + COL_WALLET_BALANCE + " = " + COL_WALLET_BALANCE + " - " + transaction.getAmount() +
                        " WHERE " + COL_WALLET_ID + " = " + transaction.getWalletId());
            }

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public List<Budget> getBudgetsByMonth(String monthYear) {
        int userId = getCurrentUserId();
        List<Budget> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT b." + COL_BUDGET_ID + ", b." + COL_BUDGET_CAT_ID + ", c." + COL_CAT_NAME +
                ", b." + COL_BUDGET_LIMIT + ", b." + COL_BUDGET_MONTH_YEAR +
                " FROM " + TABLE_BUDGETS + " b " +
                " LEFT JOIN " + TABLE_CATEGORIES + " c ON b." + COL_BUDGET_CAT_ID + " = c." + COL_CAT_ID +
                " WHERE b." + COL_BUDGET_MONTH_YEAR + " = ? AND b." + COL_BUDGET_USER_ID + " = ?" +
                " ORDER BY b." + COL_BUDGET_ID + " DESC";

        Cursor cursor = db.rawQuery(query, new String[]{monthYear, String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                int budgetId = cursor.getInt(0);
                int catId = cursor.getInt(1);
                String catName = cursor.getString(2) != null ? cursor.getString(2) : "Danh mục khác";
                double limit = cursor.getDouble(3);
                String my = cursor.getString(4);

                double used = getUsedAmountByCategoryAndMonth(catId, monthYear);
                list.add(new Budget(budgetId, catId, catName, limit, used, my));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public double getUsedAmountByCategoryAndMonth(int categoryId, String monthYear) {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getReadableDatabase();
        String[] parts = monthYear.split("/");
        String dbMonthPrefix = parts.length == 2 ? (parts[1] + "-" + parts[0]) : "";

        String query = "SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                " WHERE " + COL_TRANS_CAT_ID + " = ? AND " + COL_TRANS_TYPE + " = 'EXPENSE'" +
                " AND " + COL_TRANS_DATE + " LIKE ? AND " + COL_TRANS_USER_ID + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(categoryId), dbMonthPrefix + "%", String.valueOf(userId)});
        double total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        return total;
    }

    public boolean deleteBudget(int budgetId) {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_BUDGETS, COL_BUDGET_ID + " = ? AND " + COL_BUDGET_USER_ID + " = ?",
                new String[]{String.valueOf(budgetId), String.valueOf(userId)}) > 0;
    }

    public double getTotalByTypeAndMonth(String type, String monthYear) {
        int userId = getCurrentUserId();
        SQLiteDatabase db = this.getReadableDatabase();
        String[] parts = monthYear.split("/");
        String dbMonthPrefix = parts.length == 2 ? (parts[1] + "-" + parts[0]) : "";

        String query = "SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                " WHERE " + COL_TRANS_TYPE + " = ? AND " + COL_TRANS_DATE + " LIKE ? AND " + COL_TRANS_USER_ID + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{type, dbMonthPrefix + "%", String.valueOf(userId)});
        double total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        return total;
    }

    public List<CategoryStat> getExpenseStatsByCategory(String monthYear) {
        int userId = getCurrentUserId();
        List<CategoryStat> stats = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String[] parts = monthYear.split("/");
        String dbMonthPrefix = parts.length == 2 ? (parts[1] + "-" + parts[0]) : "";

        String query = "SELECT c." + COL_CAT_NAME + ", SUM(t." + COL_TRANS_AMOUNT + ") as total_amount " +
                " FROM " + TABLE_TRANSACTIONS + " t " +
                " LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_TRANS_CAT_ID + " = c." + COL_CAT_ID +
                " WHERE t." + COL_TRANS_TYPE + " = 'EXPENSE' AND t." + COL_TRANS_DATE + " LIKE ? AND t." + COL_TRANS_USER_ID + " = ? " +
                " GROUP BY t." + COL_TRANS_CAT_ID +
                " ORDER BY total_amount DESC";

        Cursor cursor = db.rawQuery(query, new String[]{dbMonthPrefix + "%", String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                String name = cursor.getString(0) != null ? cursor.getString(0) : "Khác";
                double amount = cursor.getDouble(1);
                stats.add(new CategoryStat(name, amount));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return stats;
    }

    public static class CategoryStat {
        public String categoryName;
        public double totalAmount;

        public CategoryStat(String categoryName, double totalAmount) {
            this.categoryName = categoryName;
            this.totalAmount = totalAmount;
        }
    }
}
