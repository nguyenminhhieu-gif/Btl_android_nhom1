package com.example.btl_nhom1;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.btl_nhom1.database.DatabaseHelper;
import com.example.btl_nhom1.model.Category;
import com.example.btl_nhom1.model.Transaction;
import com.example.btl_nhom1.model.Wallet;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionDetailActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private int transactionId = -1;
    private Transaction currentTransaction;

    private ImageView btnBack, imgDetailIcon;
    private TextView tvDetailCategory, tvDetailAmount, tvDetailDate, tvDetailWallet, tvDetailNote;
    private Button btnEditTransaction, btnDeleteTransaction;

    private final DecimalFormat currencyFormatter = new DecimalFormat("#,### đ");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_detail);

        dbHelper = new DatabaseHelper(this);

        transactionId = getIntent().getIntExtra("transaction_id", -1);
        if (transactionId == -1) {
            Toast.makeText(this, "Không tìm thấy thông tin giao dịch!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        loadTransactionDetails();
        setupClickListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        imgDetailIcon = findViewById(R.id.imgDetailIcon);

        tvDetailCategory = findViewById(R.id.tvDetailCategory);
        tvDetailAmount = findViewById(R.id.tvDetailAmount);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailWallet = findViewById(R.id.tvDetailWallet);
        tvDetailNote = findViewById(R.id.tvDetailNote);

        btnEditTransaction = findViewById(R.id.btnEditTransaction);
        btnDeleteTransaction = findViewById(R.id.btnDeleteTransaction);
    }

    private void loadTransactionDetails() {
        currentTransaction = dbHelper.getTransactionById(transactionId);
        if (currentTransaction == null) {
            Toast.makeText(this, "Giao dịch không tồn tại hoặc đã bị xóa!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvDetailCategory.setText(currentTransaction.getCategoryName());
        tvDetailDate.setText(currentTransaction.getDate());
        tvDetailWallet.setText(currentTransaction.getWalletName());

        String note = currentTransaction.getNote();
        tvDetailNote.setText(note != null && !note.trim().isEmpty() ? note : "(Không có ghi chú)");

        String formattedAmount = currencyFormatter.format(currentTransaction.getAmount());

        if ("INCOME".equals(currentTransaction.getType())) {
            tvDetailAmount.setText("+" + formattedAmount);
            tvDetailAmount.setTextColor(ContextCompat.getColor(this, R.color.income_green));
            imgDetailIcon.setImageResource(R.drawable.ic_income);
            imgDetailIcon.setBackground(ContextCompat.getDrawable(this, R.color.income_light));
        } else {
            tvDetailAmount.setText("-" + formattedAmount);
            tvDetailAmount.setTextColor(ContextCompat.getColor(this, R.color.expense_red));
            imgDetailIcon.setImageResource(R.drawable.ic_expense);
            imgDetailIcon.setBackground(ContextCompat.getDrawable(this, R.color.expense_light));
        }
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnDeleteTransaction.setOnClickListener(v -> confirmDeleteTransaction());

        btnEditTransaction.setOnClickListener(v -> showEditTransactionDialog());
    }

    private void confirmDeleteTransaction() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận xóa giao dịch")
                .setMessage("Bạn có chắc chắn muốn xóa giao dịch này? Số dư ví sẽ tự động được hoàn lại!")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    boolean success = dbHelper.deleteTransaction(transactionId);
                    if (success) {
                        Toast.makeText(TransactionDetailActivity.this, "Đã xóa giao dịch thành công!", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        Toast.makeText(TransactionDetailActivity.this, "Lỗi khi xóa giao dịch!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showEditTransactionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_transaction, null);
        builder.setView(view);

        TextView tvTitle = view.findViewById(R.id.tvTransactionDialogTitle);
        tvTitle.setText("Sửa giao dịch");
        RadioGroup rgType = view.findViewById(R.id.rgTransactionType);
        RadioButton rbExpense = view.findViewById(R.id.rbExpense);
        RadioButton rbIncome = view.findViewById(R.id.rbIncome);
        EditText etAmount = view.findViewById(R.id.etAmount);
        Spinner spCategory = view.findViewById(R.id.spCategory);
        Spinner spWallet = view.findViewById(R.id.spWallet);
        EditText etNote = view.findViewById(R.id.etNote);
        Button btnCancel = view.findViewById(R.id.btnCancel);
        Button btnSave = view.findViewById(R.id.btnSave);

        btnSave.setText("Cập nhật");

        if ("INCOME".equals(currentTransaction.getType())) {
            rbIncome.setChecked(true);
        } else {
            rbExpense.setChecked(true);
        }

        etAmount.setText(String.valueOf((long) currentTransaction.getAmount()));
        etNote.setText(currentTransaction.getNote());

        AlertDialog dialog = builder.create();

        // Setup Wallets Spinner
        List<Wallet> wallets = dbHelper.getAllWallets();
        List<String> walletNames = new ArrayList<>();
        int selectedWalletIndex = 0;
        for (int i = 0; i < wallets.size(); i++) {
            Wallet w = wallets.get(i);
            walletNames.add(w.getName() + " (" + currencyFormatter.format(w.getBalance()) + ")");
            if (w.getId() == currentTransaction.getWalletId()) {
                selectedWalletIndex = i;
            }
        }
        ArrayAdapter<String> walletAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, walletNames);
        walletAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spWallet.setAdapter(walletAdapter);
        spWallet.setSelection(selectedWalletIndex);

        // Category Spinner Setup
        final List<Category>[] currentCategories = new List[]{new ArrayList<>()};
        Runnable updateCategories = () -> {
            String selectedType = rbExpense.isChecked() ? "EXPENSE" : "INCOME";
            currentCategories[0] = dbHelper.getCategoriesByType(selectedType);
            List<String> catNames = new ArrayList<>();
            int selectedCatIndex = 0;
            for (int i = 0; i < currentCategories[0].size(); i++) {
                Category c = currentCategories[0].get(i);
                catNames.add(c.getName());
                if (c.getId() == currentTransaction.getCategoryId()) {
                    selectedCatIndex = i;
                }
            }
            ArrayAdapter<String> catAdapter = new ArrayAdapter<>(TransactionDetailActivity.this, android.R.layout.simple_spinner_item, catNames);
            catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spCategory.setAdapter(catAdapter);
            spCategory.setSelection(selectedCatIndex);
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
                Toast.makeText(TransactionDetailActivity.this, "Thiếu dữ liệu danh mục hoặc ví!", Toast.LENGTH_SHORT).show();
                return;
            }

            Category selectedCategory = currentCategories[0].get(spCategory.getSelectedItemPosition());
            Wallet selectedWallet = wallets.get(spWallet.getSelectedItemPosition());
            String note = etNote.getText().toString().trim();
            String type = rbExpense.isChecked() ? "EXPENSE" : "INCOME";

            Transaction newTransaction = new Transaction(
                    currentTransaction.getId(),
                    amount,
                    currentTransaction.getDate(),
                    selectedCategory.getId(),
                    selectedCategory.getName(),
                    selectedWallet.getId(),
                    selectedWallet.getName(),
                    note,
                    type
            );

            boolean success = dbHelper.updateTransaction(currentTransaction, newTransaction);
            if (success) {
                Toast.makeText(TransactionDetailActivity.this, "Đã cập nhật giao dịch thành công!", Toast.LENGTH_SHORT).show();
                loadTransactionDetails();
                setResult(RESULT_OK);
                dialog.dismiss();
            } else {
                Toast.makeText(TransactionDetailActivity.this, "Lỗi khi cập nhật giao dịch!", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }
}
