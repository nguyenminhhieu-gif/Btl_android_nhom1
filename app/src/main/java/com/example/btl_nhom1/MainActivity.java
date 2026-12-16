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
    private LinearLayout layoutHomeBudgetsContainer;
    private TextView tvNoTransactions;
    private RecyclerView rvRecentTransactions;
    private TransactionAdapter transactionAdapter;

    private final DecimalFormat currencyFormatter = new DecimalFormat("#,### đ");

    private final ActivityResultLauncher<Intent> activityLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> loadDashboardData()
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
        initViews();

        // User Greeting & Profile Setup
        TextView tvGreeting = findViewById(R.id.tvGreeting);
        View.OnClickListener openProfileListener = v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            activityLauncher.launch(intent);
        };

        tvGreeting.setOnClickListener(openProfileListener);

        android.widget.ImageView ivProfile = findViewById(R.id.ivProfile);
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
        loadDashboardData();

        // Listeners
        setupClickListeners();
    }

    private void initViews() {
        tvTotalBalance = findViewById(R.id.tvTotalBalance);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpense = findViewById(R.id.tvTotalExpense);

        tvNoMainBudgets = findViewById(R.id.tvNoMainBudgets);
        btnManageBudgets = findViewById(R.id.btnManageBudgets);
        layoutHomeBudgetsContainer = findViewById(R.id.layoutHomeBudgetsContainer);

        if (btnManageBudgets != null) {
            btnManageBudgets.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, BudgetActivity.class);
                activityLauncher.launch(intent);
            });
        }

        tvNoTransactions = findViewById(R.id.tvNoTransactions);
        rvRecentTransactions = findViewById(R.id.rvRecentTransactions);
    }

    private void loadDashboardData() {
        TextView tvGreeting = findViewById(R.id.tvGreeting);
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

        // 2. All Budget Items Overview for Current Month
        SimpleDateFormat monthFormat = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        String currentMonthYear = monthFormat.format(new Date());

        List<Budget> budgetList = dbHelper.getBudgetsByMonth(currentMonthYear);
        if (layoutHomeBudgetsContainer != null) {
            layoutHomeBudgetsContainer.removeAllViews();
            if (budgetList == null || budgetList.isEmpty()) {
                if (tvNoMainBudgets != null) tvNoMainBudgets.setVisibility(View.VISIBLE);
            } else {
                if (tvNoMainBudgets != null) tvNoMainBudgets.setVisibility(View.GONE);
                for (Budget b : budgetList) {
                    View itemView = LayoutInflater.from(this).inflate(R.layout.item_budget, layoutHomeBudgetsContainer, false);
                    TextView tvCat = itemView.findViewById(R.id.tvItemBudgetCat);
                    TextView tvPercent = itemView.findViewById(R.id.tvItemBudgetPercent);
                    TextView tvAmount = itemView.findViewById(R.id.tvItemBudgetAmount);
                    TextView tvWarning = itemView.findViewById(R.id.tvItemBudgetWarning);
                    ProgressBar pbProgress = itemView.findViewById(R.id.pbItemBudget);
                    View btnDelete = itemView.findViewById(R.id.btnDeleteBudget);

                    if (btnDelete != null) btnDelete.setVisibility(View.GONE); // Hide delete button on home page

                    tvCat.setText(b.getCategoryName());
                    double used = b.getUsedAmount();
                    double limit = b.getLimitAmount();
                    int actualPercent = limit > 0 ? (int) Math.round((used / limit) * 100) : 0;

                    tvPercent.setText(actualPercent + "%");
                    tvAmount.setText("Đã chi: " + currencyFormatter.format(used) + " / Hạn mức: " + currencyFormatter.format(limit));
                    pbProgress.setProgress(Math.min(100, actualPercent));

                    if (actualPercent >= 100) {
                        int colorRed = android.graphics.Color.parseColor("#B91C1C");
                        tvPercent.setTextColor(colorRed);
                        tvPercent.setBackgroundResource(R.drawable.bg_badge_expense);
                        tvWarning.setTextColor(colorRed);
                        tvWarning.setBackgroundResource(R.drawable.bg_badge_expense);
                        pbProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(colorRed));
                        tvWarning.setText("🚨 CẢNH BÁO: Vượt hạn mức " + currencyFormatter.format(used - limit) + "!");
                    } else if (actualPercent >= 80) {
                        int colorOrange = android.graphics.Color.parseColor("#B45309");
                        tvPercent.setTextColor(colorOrange);
                        tvPercent.setBackgroundResource(R.drawable.bg_badge_warning);
                        tvWarning.setTextColor(colorOrange);
                        tvWarning.setBackgroundResource(R.drawable.bg_badge_warning);
                        pbProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#F59E0B")));
                        tvWarning.setText("⚠️ CẢNH BÁO: Sắp chạm trần! Còn " + currencyFormatter.format(limit - used));
                    } else {
                        int colorGreen = android.graphics.Color.parseColor("#15803D");
                        tvPercent.setTextColor(android.graphics.Color.parseColor("#1D4ED8"));
                        tvPercent.setBackgroundResource(R.drawable.bg_month_bar);
                        tvWarning.setTextColor(colorGreen);
                        tvWarning.setBackgroundResource(R.drawable.bg_badge_income);
                        pbProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#10B981")));
                        tvWarning.setText("✅ Trong tầm kiểm soát. Còn lại " + currencyFormatter.format(limit - used));
                    }

                    itemView.setOnClickListener(v -> {
                        Intent intent = new Intent(MainActivity.this, BudgetActivity.class);
                        activityLauncher.launch(intent);
                    });

                    layoutHomeBudgetsContainer.addView(itemView);
                }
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
