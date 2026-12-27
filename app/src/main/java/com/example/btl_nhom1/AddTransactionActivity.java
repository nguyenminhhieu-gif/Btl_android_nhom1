package com.example.btl_nhom1;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.btl_nhom1.database.DatabaseHelper;
import com.example.btl_nhom1.model.Category;
import com.example.btl_nhom1.model.Transaction;
import com.example.btl_nhom1.model.Wallet;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Thành viên 2 - Chức năng 3: Thêm mới giao dịch.
 * Nhập số tiền, loại thu/chi, ngày, ví, danh mục, ghi chú.
 * Khi lưu, DatabaseHelper.insertTransaction() tự cộng (thu) hoặc trừ (chi) số dư ví.
 */
public class AddTransactionActivity extends AppCompatActivity {

    private static final String TYPE_EXPENSE = "EXPENSE";
    private static final String TYPE_INCOME = "INCOME";

    private DatabaseHelper dbHelper;

    private RadioGroup rgType;
    private RadioButton rbExpense;
    private TextInputLayout tilAmount;
    private TextInputEditText etAmount, etNote;
    private TextView tvDate;
    private Spinner spWallet, spCategory;

    private List<Wallet> wallets = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();

    private final Calendar selectedDate = Calendar.getInstance();
    private final SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final SimpleDateFormat displayFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
    private final DecimalFormat currencyFormatter = new DecimalFormat("#,##0 đ");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_transaction);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);

        khoiTaoThanhPhanGiaoDien();
        thietLapSpinnerVi();
        thietLapSpinnerDanhMuc();
        thietLapDinhDangSoTien();
        capNhatNgayHienThi();
        thietLapSuKienLangNghe();
    }

    private void khoiTaoThanhPhanGiaoDien() {
        rgType = findViewById(R.id.rgTransactionType);
        rbExpense = findViewById(R.id.rbExpense);
        tilAmount = findViewById(R.id.tilAmount);
        etAmount = findViewById(R.id.etAmount);
        etNote = findViewById(R.id.etNote);
        tvDate = findViewById(R.id.tvDate);
        spWallet = findViewById(R.id.spWallet);
        spCategory = findViewById(R.id.spCategory);
    }

    // ------------------------------------------------------------------ Spinners

    private void thietLapSpinnerVi() {
        wallets = dbHelper.getAllWallets();
        List<String> names = new ArrayList<>();
        for (Wallet w : wallets) {
            names.add(w.getName() + " (" + currencyFormatter.format(w.getBalance()) + ")");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, names);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spWallet.setAdapter(adapter);
    }

    /** Danh mục thay đổi theo loại Thu nhập / Chi tiêu. */
    private void thietLapSpinnerDanhMuc() {
        categories = dbHelper.getCategoriesByType(layLoaiGiaoDichHienTai());
        List<String> names = new ArrayList<>();
        for (Category c : categories) {
            names.add(c.getName());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, names);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spCategory.setAdapter(adapter);
    }

    private String layLoaiGiaoDichHienTai() {
        return rbExpense.isChecked() ? TYPE_EXPENSE : TYPE_INCOME;
    }

    // ------------------------------------------------------------------ Amount input

    /** Tự chèn dấu chấm phân cách hàng nghìn khi gõ: 1500000 -> 1.500.000 */
    private void thietLapDinhDangSoTien() {
        etAmount.addTextChangedListener(new TextWatcher() {
            private boolean editing = false;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (editing) return;
                editing = true;

                String digits = s.toString().replaceAll("[^0-9]", "");
                digits = digits.replaceFirst("^0+(?!$)", ""); // bỏ số 0 đứng đầu
                if (digits.length() > 15) digits = digits.substring(0, 15);
                String formatted = dinhDangPhanCachHangNghin(digits);
                if (!formatted.equals(s.toString())) {
                    s.replace(0, s.length(), formatted);
                }

                tilAmount.setError(null);
                editing = false;
            }
        });
    }

    private static String dinhDangPhanCachHangNghin(String digits) {
        StringBuilder sb = new StringBuilder();
        int len = digits.length();
        for (int i = 0; i < len; i++) {
            if (i > 0 && (len - i) % 3 == 0) sb.append('.');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ Date

    private void capNhatNgayHienThi() {
        tvDate.setText(displayFormat.format(selectedDate.getTime()));
    }

    private void hienThiChonNgay() {
        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    capNhatNgayHienThi();
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH));
        // Không cho chọn ngày trong tương lai
        picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    // ------------------------------------------------------------------ Listeners & save

    private void thietLapSuKienLangNghe() {
        ImageView btnBack = findViewById(R.id.btnBackAdd);
        Button btnSave = findViewById(R.id.btnSaveTransaction);

        btnBack.setOnClickListener(v -> finish());
        tvDate.setOnClickListener(v -> hienThiChonNgay());
        rgType.setOnCheckedChangeListener((group, checkedId) -> thietLapSpinnerDanhMuc());
        btnSave.setOnClickListener(v -> luuGiaoDichMoi());
    }

    private void luuGiaoDichMoi() {
        // 1. Số tiền
        String raw = etAmount.getText() == null ? "" : etAmount.getText().toString().trim();
        if (raw.isEmpty()) {
            tilAmount.setError("Vui lòng nhập số tiền!");
            return;
        }
        long amount;
        try {
            amount = WalletRules.parseMoney(raw);
        } catch (IllegalArgumentException e) {
            tilAmount.setError(e.getMessage());
            return;
        }
        if (amount <= 0) {
            tilAmount.setError("Số tiền phải lớn hơn 0!");
            return;
        }

        // 2. Ví & danh mục
        if (wallets.isEmpty()) {
            Toast.makeText(this, "Chưa có ví nào. Hãy tạo ví trước!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (categories.isEmpty()) {
            Toast.makeText(this, "Chưa có danh mục cho loại giao dịch này. Hãy tạo danh mục trước!",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        int walletPos = spWallet.getSelectedItemPosition();
        int catPos = spCategory.getSelectedItemPosition();
        if (walletPos < 0 || catPos < 0) {
            Toast.makeText(this, "Vui lòng chọn ví và danh mục!", Toast.LENGTH_SHORT).show();
            return;
        }
        Wallet wallet = wallets.get(walletPos);
        Category category = categories.get(catPos);
        String type = layLoaiGiaoDichHienTai();

        // 3. Chi tiêu không được vượt quá số dư của ví
        if (TYPE_EXPENSE.equals(type) && amount > wallet.getBalance()) {
            tilAmount.setError("Số dư ví không đủ (còn " + currencyFormatter.format(wallet.getBalance()) + ")");
            return;
        }

        // 4. Lưu (insertTransaction tự cộng/trừ số dư ví)
        String note = etNote.getText() == null ? "" : etNote.getText().toString().trim();
        String date = dbFormat.format(selectedDate.getTime());

        Transaction t = new Transaction(amount, date, category.getId(), wallet.getId(), note, type);
        if (dbHelper.insertTransaction(t)) {
            Toast.makeText(this, "Đã thêm giao dịch thành công!", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Lỗi khi lưu giao dịch!", Toast.LENGTH_SHORT).show();
        }
    }
}
