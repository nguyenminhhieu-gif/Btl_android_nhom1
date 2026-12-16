package com.example.btl_nhom1;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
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
    private SessionManager sessionManager;

    // UI Components
    private TextView tvGreeting;
    private ImageView btnLogout, btnToggleBalance;
    private TextView tvTotalBalance, tvTotalIncome, tvTotalExpense;
    private TextView tvBudgetDetail, tvBudgetWarning;
    private ProgressBar pbBudgetProgress;
    private TextView tvNoTransactions;
    private RecyclerView rvRecentTransactions;
    private TransactionAdapter transactionAdapter;

    private boolean isBalanceHidden = false;
    private double currentTotalBalance = 0;

    private final DecimalFormat currencyFormatter = new DecimalFormat("#,### đ");

    private final ActivityResultLauncher<Intent> activityLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> loadDashboardData()
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check Login Session
        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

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
        initViews();

        // Display User Greeting
        tvGreeting.setText("Xin chào, " + sessionManager.getUserFullName() + "! 👋");

        // Setup RecyclerView with Click Listener
        rvRecentTransactions.setLayoutManager(new LinearLayoutManager(this));
        transactionAdapter = new TransactionAdapter(this, new ArrayList<>(), transaction -> {
            Intent intent = new Intent(MainActivity.this, TransactionDetailActivity.class);
            intent.putExtra("transaction_id", transaction.getId());
            activityLauncher.launch(intent);
        });
        rvRecentTransactions.setAdapter(transactionAdapter);

        // Load Data to UI
        loadDashboardData();

        // Listeners
        setupClickListeners();
    }

    private void initViews() {
        tvGreeting = findViewById(R.id.tvGreeting);
        btnLogout = findViewById(R.id.btnLogout);
        btnToggleBalance = findViewById(R.id.btnToggleBalance);

        tvTotalBalance = findViewById(R.id.tvTotalBalance);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpense = findViewById(R.id.tvTotalExpense);

        tvBudgetDetail = findViewById(R.id.tvBudgetDetail);
        tvBudgetWarning = findViewById(R.id.tvBudgetWarning);
        pbBudgetProgress = findViewById(R.id.pbBudgetProgress);

        tvNoTransactions = findViewById(R.id.tvNoTransactions);
        rvRecentTransactions = findViewById(R.id.rvRecentTransactions);
    }

    private void loadDashboardData() {
        // 1. Balance Overview
        currentTotalBalance = dbHelper.getTotalBalance();
        double totalIncome = dbHelper.getTotalIncomeThisMonth();
        double totalExpense = dbHelper.getTotalExpenseThisMonth();

        updateBalanceDisplay();
        tvTotalIncome.setText("+" + currencyFormatter.format(totalIncome));
        tvTotalExpense.setText("-" + currencyFormatter.format(totalExpense));

        // 2. Budget Overview & Alert
        Budget budget = dbHelper.getMainBudget();
        if (budget != null) {
            String detailText = currencyFormatter.format(budget.getUsedAmount()) + " / " + currencyFormatter.format(budget.getLimitAmount());
            tvBudgetDetail.setText(detailText);

            int progress = budget.getProgressPercentage();
            pbBudgetProgress.setProgress(progress);

            if (progress >= 100) {
                tvBudgetWarning.setText("⚠️ CẢNH BÁO: Đã vượt 100% hạn mức danh mục " + budget.getCategoryName() + "!");
                tvBudgetWarning.setTextColor(ContextCompat.getColor(this, R.color.expense_red));
                pbBudgetProgress.setProgressTintList(ContextCompat.getColorStateList(this, R.color.expense_red));
            } else if (progress >= 80) {
                tvBudgetWarning.setText("⚠️ CẢNH BÁO: Đã dùng " + progress + "% hạn mức danh mục " + budget.getCategoryName() + "!");
                tvBudgetWarning.setTextColor(ContextCompat.getColor(this, R.color.warning_orange));
                pbBudgetProgress.setProgressTintList(ContextCompat.getColorStateList(this, R.color.warning_orange));
            } else {
                tvBudgetWarning.setText("Đã sử dụng " + progress + "% hạn mức danh mục " + budget.getCategoryName());
                tvBudgetWarning.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                pbBudgetProgress.setProgressTintList(ContextCompat.getColorStateList(this, R.color.primary));
            }
        } else {
            tvBudgetDetail.setText("Chưa thiết lập");
            pbBudgetProgress.setProgress(0);
            tvBudgetWarning.setText("Hãy tạo ngân sách để kiểm soát chi tiêu");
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

    private void updateBalanceDisplay() {
        if (isBalanceHidden) {
            tvTotalBalance.setText("•••••••• đ");
            btnToggleBalance.setImageResource(R.drawable.ic_visibility_off);
        } else {
            tvTotalBalance.setText(currencyFormatter.format(currentTotalBalance));
            btnToggleBalance.setImageResource(R.drawable.ic_visibility);
        }
    }

    private void setupClickListeners() {
        LinearLayout btnQuickAdd = findViewById(R.id.btnQuickAdd);
        LinearLayout btnQuickWallets = findViewById(R.id.btnQuickWallets);
        LinearLayout btnQuickBudgets = findViewById(R.id.btnQuickBudgets);
        LinearLayout btnQuickReports = findViewById(R.id.btnQuickReports);
        TextView btnViewAll = findViewById(R.id.btnViewAll);
        FloatingActionButton fabAdd = findViewById(R.id.fabAddTransaction);

        View.OnClickListener addListener = v -> showAddTransactionDialog();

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

        // Toggle balance visibility
        btnToggleBalance.setOnClickListener(v -> {
            isBalanceHidden = !isBalanceHidden;
            updateBalanceDisplay();
        });

        // Logout Confirmation Dialog
        btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất khỏi ứng dụng?")
                .setPositiveButton("Đăng xuất", (dialog, which) -> sessionManager.logoutUser())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showAddTransactionDialog() {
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
        ArrayAdapter<String> walletAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, walletNames);
        walletAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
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
            ArrayAdapter<String> catAdapter = new ArrayAdapter<>(MainActivity.this, android.R.layout.simple_spinner_item, catNames);
            catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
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
                loadDashboardData();
                dialog.dismiss();
            } else {
                Toast.makeText(MainActivity.this, "Lỗi khi lưu giao dịch!", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }
}
