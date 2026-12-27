package com.example.btl_nhom1;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl_nhom1.adapter.TransactionAdapter;
import com.example.btl_nhom1.database.DatabaseHelper;
import com.example.btl_nhom1.model.Category;
import com.example.btl_nhom1.model.Transaction;
import com.example.btl_nhom1.model.Wallet;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class TransactionHistoryActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;

    private ImageView btnBackHistory;
    private EditText etSearchKeyword;
    private RadioGroup rgTimeFilter;
    private Spinner spFilterWallet, spFilterCategory;
    private TextView tvNoHistory, tvHistoryIncome, tvHistoryExpense;
    private final DecimalFormat currencyFormatter = new DecimalFormat("#,##0 đ");
    private RecyclerView rvHistoryTransactions;
    private TransactionAdapter adapter;

    private List<Wallet> walletList = new ArrayList<>();
    private List<Category> categoryList = new ArrayList<>();

    private String selectedTimeFilter = "ALL";
    private int selectedWalletId = 0;
    private int selectedCategoryId = 0;
    private String searchKeyword = "";

    private final ActivityResultLauncher<Intent> detailLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    thucHienTimKiemVaLoc();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        dbHelper = new DatabaseHelper(this);

        khoiTaoGiaoDien();
        thietLapCacSpinnerFilter();
        thietLapCacSuKienLangNghe();

        // Initial Data Load
        thucHienTimKiemVaLoc();
    }

    private void khoiTaoGiaoDien() {
        btnBackHistory = findViewById(R.id.btnBackHistory);
        etSearchKeyword = findViewById(R.id.etSearchKeyword);
        rgTimeFilter = findViewById(R.id.rgTimeFilter);
        spFilterWallet = findViewById(R.id.spFilterWallet);
        spFilterCategory = findViewById(R.id.spFilterCategory);
        tvNoHistory = findViewById(R.id.tvNoHistory);
        tvHistoryIncome = findViewById(R.id.tvHistoryIncome);
        tvHistoryExpense = findViewById(R.id.tvHistoryExpense);
        rvHistoryTransactions = findViewById(R.id.rvHistoryTransactions);

        rvHistoryTransactions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(this, new ArrayList<>(), transaction -> {
            Intent intent = new Intent(TransactionHistoryActivity.this, TransactionDetailActivity.class);
            intent.putExtra("transaction_id", transaction.getId());
            detailLauncher.launch(intent);
        });
        adapter.setShowDateHeaders(true); // nhóm theo ngày, mới nhất ở trên
        rvHistoryTransactions.setAdapter(adapter);
    }

    private void thietLapCacSpinnerFilter() {
        // Setup Wallet Spinner
        walletList = dbHelper.getAllWallets();
        List<String> walletNames = new ArrayList<>();
        walletNames.add("Tất cả ví");
        for (Wallet w : walletList) {
            walletNames.add(w.getName());
        }
        ArrayAdapter<String> walletAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, walletNames);
        walletAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spFilterWallet.setAdapter(walletAdapter);

        // Setup Category Spinner
        categoryList = new ArrayList<>();
        categoryList.addAll(dbHelper.getCategoriesByType("EXPENSE"));
        categoryList.addAll(dbHelper.getCategoriesByType("INCOME"));
        List<String> catNames = new ArrayList<>();
        catNames.add("Tất cả danh mục");
        for (Category c : categoryList) {
            catNames.add(c.getName());
        }
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, catNames);
        catAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spFilterCategory.setAdapter(catAdapter);
    }

    private void thietLapCacSuKienLangNghe() {
        btnBackHistory.setOnClickListener(v -> finish());

        // Search Keyword TextWatcher
        etSearchKeyword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchKeyword = s.toString().trim();
                thucHienTimKiemVaLoc();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // RadioGroup Time Filter
        rgTimeFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbFilterToday) {
                selectedTimeFilter = "TODAY";
            } else if (checkedId == R.id.rbFilterWeek) {
                selectedTimeFilter = "THIS_WEEK";
            } else if (checkedId == R.id.rbFilterMonth) {
                selectedTimeFilter = "THIS_MONTH";
            } else {
                selectedTimeFilter = "ALL";
            }
            thucHienTimKiemVaLoc();
        });

        // Wallet Spinner Listener
        spFilterWallet.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    selectedWalletId = 0;
                } else {
                    selectedWalletId = walletList.get(position - 1).getId();
                }
                thucHienTimKiemVaLoc();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Category Spinner Listener
        spFilterCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    selectedCategoryId = 0;
                } else {
                    selectedCategoryId = categoryList.get(position - 1).getId();
                }
                thucHienTimKiemVaLoc();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void thucHienTimKiemVaLoc() {
        List<Transaction> transactions = dbHelper.searchAndFilterTransactions(
                searchKeyword,
                selectedTimeFilter,
                selectedCategoryId,
                selectedWalletId
        );

        // Tổng thu / tổng chi của kết quả đang lọc
        double income = 0, expense = 0;
        for (Transaction t : transactions) {
            if ("INCOME".equals(t.getType())) income += t.getAmount();
            else expense += t.getAmount();
        }
        if (tvHistoryIncome != null) tvHistoryIncome.setText("Thu: +" + currencyFormatter.format(income));
        if (tvHistoryExpense != null) tvHistoryExpense.setText("Chi: -" + currencyFormatter.format(expense));

        if (transactions.isEmpty()) {
            tvNoHistory.setVisibility(View.VISIBLE);
            rvHistoryTransactions.setVisibility(View.GONE);
        } else {
            tvNoHistory.setVisibility(View.GONE);
            rvHistoryTransactions.setVisibility(View.VISIBLE);
            adapter.updateData(transactions);
        }
    }
}
