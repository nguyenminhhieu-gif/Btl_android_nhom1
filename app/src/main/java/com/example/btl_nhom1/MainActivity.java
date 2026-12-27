package com.example.btl_nhom1;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl_nhom1.adapter.BudgetAdapter;
import com.example.btl_nhom1.adapter.TransactionAdapter;
import com.example.btl_nhom1.database.DatabaseHelper;
import com.example.btl_nhom1.model.Budget;
import com.example.btl_nhom1.model.Category;
import com.example.btl_nhom1.model.Transaction;
import com.example.btl_nhom1.model.Wallet;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;

    // UI Components
    private TextView tvTotalBalance, tvTotalIncome, tvTotalExpense;
    private TextView tvNoMainBudgets, btnManageBudgets;
    private RecyclerView rvHomeBudgets;
    private BudgetAdapter homeBudgetAdapter;
    private TextView tvNoTransactions;
    private RecyclerView rvRecentTransactions;
    private TransactionAdapter transactionAdapter;

    private final DecimalFormat currencyFormatter = new DecimalFormat("#,### đ");

    private final ActivityResultLauncher<Intent> activityLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> taiDuLieuTrangChu()
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Database
        dbHelper = new DatabaseHelper(this);

        // Bind Views
        khoiTaoGiaoDien();

        // User Greeting & Profile Setup
        TextView tvGreeting = findViewById(R.id.nhanLoiChao);
        View.OnClickListener openProfileListener = v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            activityLauncher.launch(intent);
        };

        tvGreeting.setOnClickListener(openProfileListener);

        android.widget.ImageView ivProfile = findViewById(R.id.anhDaiDienProfile);
        ivProfile.setOnClickListener(openProfileListener);

        // Setup RecyclerView with Click Listener
        rvRecentTransactions.setLayoutManager(new LinearLayoutManager(this));
        transactionAdapter = new TransactionAdapter(this, new ArrayList<>(), transaction -> {
            Intent intent = new Intent(MainActivity.this, TransactionDetailActivity.class);
            intent.putExtra("transaction_id", transaction.getId());
            activityLauncher.launch(intent);
        });
        rvRecentTransactions.setAdapter(transactionAdapter);

        // Load Data to UI
        taiDuLieuTrangChu();

        // Listeners
        thietLapCacSuKienLangNghe();
    }

    private void khoiTaoGiaoDien() {
        tvTotalBalance = findViewById(R.id.nhanTongSoDu);
        tvTotalIncome = findViewById(R.id.nhanTongThuNhap);
        tvTotalExpense = findViewById(R.id.nhanTongChiTieu);

        tvNoMainBudgets = findViewById(R.id.nhanChuaCoHanMucTrangChu);
        btnManageBudgets = findViewById(R.id.nutQuanLyHanMuc);
        rvHomeBudgets = findViewById(R.id.danhSachHanMucTrangChu);

        if (btnManageBudgets != null) {
            btnManageBudgets.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, BudgetActivity.class);
                activityLauncher.launch(intent);
            });
        }

        if (rvHomeBudgets != null) {
            rvHomeBudgets.setLayoutManager(new LinearLayoutManager(this));
            homeBudgetAdapter = new BudgetAdapter(this, new ArrayList<>(), false, budget -> {
                Intent intent = new Intent(MainActivity.this, BudgetActivity.class);
                activityLauncher.launch(intent);
            });
            rvHomeBudgets.setAdapter(homeBudgetAdapter);
        }

        tvNoTransactions = findViewById(R.id.nhanChuaCoGiaoDich);
        rvRecentTransactions = findViewById(R.id.danhSachGiaoDichGanDay);
    }

    private void taiDuLieuTrangChu() {
        TextView tvGreeting = findViewById(R.id.nhanLoiChao);
        if (tvGreeting != null) {
            String username = getIntent().getStringExtra("username");
            if (username == null) {
                android.content.SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
                username = prefs.getString("username", "admin");
            }
            String fullName = dbHelper.getUserFullName(username);
            tvGreeting.setText("Xin chào, " + fullName + " 👋");
        }

        // 1. Balance Overview
        double totalBalance = dbHelper.getTotalBalance();
        double totalIncome = dbHelper.getTotalIncomeThisMonth();
        double totalExpense = dbHelper.getTotalExpenseThisMonth();

        tvTotalBalance.setText(currencyFormatter.format(totalBalance));
        tvTotalIncome.setText("+" + currencyFormatter.format(totalIncome));
        tvTotalExpense.setText("-" + currencyFormatter.format(totalExpense));

        // 2. All Budget Items Overview for Current Month (Vertical Scroll List)
        SimpleDateFormat monthFormat = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        String currentMonthYear = monthFormat.format(new Date());

        List<Budget> budgetList = dbHelper.getBudgetsByMonth(currentMonthYear);
        if (budgetList == null || budgetList.isEmpty()) {
            if (tvNoMainBudgets != null) tvNoMainBudgets.setVisibility(View.VISIBLE);
            if (rvHomeBudgets != null) rvHomeBudgets.setVisibility(View.GONE);
        } else {
            if (tvNoMainBudgets != null) tvNoMainBudgets.setVisibility(View.GONE);
            if (rvHomeBudgets != null) {
                rvHomeBudgets.setVisibility(View.VISIBLE);
                homeBudgetAdapter.updateData(budgetList);
            }
        }

        // 3. Recent Transactions
        List<Transaction> transactions = dbHelper.getRecentTransactions(10);
        if (transactions.isEmpty()) {
            tvNoTransactions.setVisibility(View.VISIBLE);
            rvRecentTransactions.setVisibility(View.GONE);
        } else {
            tvNoTransactions.setVisibility(View.GONE);
            rvRecentTransactions.setVisibility(View.VISIBLE);
            transactionAdapter.updateData(transactions);
        }
    }

    private void thietLapCacSuKienLangNghe() {
        LinearLayout btnQuickAdd = findViewById(R.id.nutThaoTacThemGiaoDich);
        LinearLayout btnQuickWallets = findViewById(R.id.nutThaoTacVi);
        LinearLayout btnQuickBudgets = findViewById(R.id.nutThaoTacNgansach);
        LinearLayout btnQuickReports = findViewById(R.id.nutThaoTacThongKe);
        TextView btnViewAll = findViewById(R.id.nutXemTatCaGiaoDich);
        FloatingActionButton fabAdd = findViewById(R.id.nutFabThemGiaoDich);

        View.OnClickListener addListener = v -> hienThiHopChoThemGiaoDichNhanh();

        btnQuickAdd.setOnClickListener(addListener);
        fabAdd.setOnClickListener(addListener);

        btnQuickWallets.setOnClickListener(v ->
                activityLauncher.launch(new Intent(MainActivity.this, WalletActivity.class))
        );

        btnQuickBudgets.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, BudgetActivity.class);
            activityLauncher.launch(intent);
        });

        btnQuickReports.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, StatisticsActivity.class);
            activityLauncher.launch(intent);
        });

        btnViewAll.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TransactionHistoryActivity.class);
            activityLauncher.launch(intent);
        });
    }

    private void hienThiHopChoThemGiaoDichNhanh() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_transaction, null);
        builder.setView(view);

        RadioGroup rgType = view.findViewById(R.id.rgTransactionType);
        RadioButton rbExpense = view.findViewById(R.id.rbExpense);
        EditText etAmount = view.findViewById(R.id.etAmount);
        Spinner spCategory = view.findViewById(R.id.spCategory);
        Spinner spWallet = view.findViewById(R.id.spWallet);
        EditText etNote = view.findViewById(R.id.etNote);
        Button btnCancel = view.findViewById(R.id.btnCancel);
        Button btnSave = view.findViewById(R.id.btnSave);

        AlertDialog dialog = builder.create();

        // Setup Wallets Spinner
        List<Wallet> wallets = dbHelper.getAllWallets();
        List<String> walletNames = new ArrayList<>();
        for (Wallet w : wallets) {
            walletNames.add(w.getName() + " (" + currencyFormatter.format(w.getBalance()) + ")");
        }
        ArrayAdapter<String> walletAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, walletNames);
        walletAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spWallet.setAdapter(walletAdapter);

        // Helper method to load categories based on type
        final List<Category>[] currentCategories = new List[]{new ArrayList<>()};
        Runnable updateCategories = () -> {
            String selectedType = rbExpense.isChecked() ? "EXPENSE" : "INCOME";
            currentCategories[0] = dbHelper.getCategoriesByType(selectedType);
            List<String> catNames = new ArrayList<>();
            for (Category c : currentCategories[0]) {
                catNames.add(c.getName());
            }
            ArrayAdapter<String> catAdapter = new ArrayAdapter<>(MainActivity.this, R.layout.spinner_item, catNames);
            catAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
            spCategory.setAdapter(catAdapter);
        };

        updateCategories.run();
        rgType.setOnCheckedChangeListener((group, checkedId) -> updateCategories.run());

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String amountStr = etAmount.getText().toString().trim();
            if (amountStr.isEmpty()) {
                etAmount.setError("Vui lòng nhập số tiền!");
                return;
            }

            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                etAmount.setError("Số tiền phải lớn hơn 0!");
                return;
            }

            if (currentCategories[0].isEmpty() || wallets.isEmpty()) {
                Toast.makeText(MainActivity.this, "Thiếu dữ liệu danh mục hoặc ví!", Toast.LENGTH_SHORT).show();
                return;
            }

            Category selectedCategory = currentCategories[0].get(spCategory.getSelectedItemPosition());
            Wallet selectedWallet = wallets.get(spWallet.getSelectedItemPosition());
            String note = etNote.getText().toString().trim();
            String type = rbExpense.isChecked() ? "EXPENSE" : "INCOME";

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String today = sdf.format(new Date());

            Transaction t = new Transaction(amount, today, selectedCategory.getId(), selectedWallet.getId(), note, type);
            boolean success = dbHelper.insertTransaction(t);

            if (success) {
                Toast.makeText(MainActivity.this, "Đã thêm giao dịch thành công!", Toast.LENGTH_SHORT).show();
                taiDuLieuTrangChu();
                dialog.dismiss();
            } else {
                Toast.makeText(MainActivity.this, "Lỗi khi lưu giao dịch!", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }
}
