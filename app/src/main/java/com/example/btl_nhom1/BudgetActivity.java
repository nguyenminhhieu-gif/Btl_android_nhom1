package com.example.btl_nhom1;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl_nhom1.adapter.BudgetAdapter;
import com.example.btl_nhom1.database.DatabaseHelper;
import com.example.btl_nhom1.model.Budget;
import com.example.btl_nhom1.model.Category;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BudgetActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private Calendar selectedCalendar;
    private TextView tvCurrentMonth, tvEmptyBudget;
    private Spinner spCategory;
    private EditText etLimit;
    private RecyclerView rvBudgets;
    private BudgetAdapter budgetAdapter;
    private List<Category> expenseCategories;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        dbHelper = new DatabaseHelper(this);
        selectedCalendar = Calendar.getInstance();

        tvCurrentMonth = findViewById(R.id.tvCurrentMonthBudget);
        tvEmptyBudget = findViewById(R.id.tvEmptyBudget);
        spCategory = findViewById(R.id.spBudgetCategory);
        etLimit = findViewById(R.id.etBudgetLimit);
        rvBudgets = findViewById(R.id.rvBudgets);

        View btnBack = findViewById(R.id.btnBackBudget);
        View btnPrev = findViewById(R.id.btnPrevMonthBudget);
        View btnNext = findViewById(R.id.btnNextMonthBudget);
        Button btnSave = findViewById(R.id.btnSaveBudget);

        btnBack.setOnClickListener(v -> finish());

        expenseCategories = dbHelper.getCategoriesByType("EXPENSE");
        List<String> catNames = new ArrayList<>();
        for (Category c : expenseCategories) {
            catNames.add(c.getName());
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, catNames);
        spinnerAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spCategory.setAdapter(spinnerAdapter);

        rvBudgets.setLayoutManager(new LinearLayoutManager(this));
        budgetAdapter = new BudgetAdapter(this, new ArrayList<>(), budget -> {
            new AlertDialog.Builder(this)
                    .setTitle("Xóa ngân sách")
                    .setMessage("Bạn có chắc muốn xóa hạn mức cho danh mục " + budget.getCategoryName() + "?")
                    .setPositiveButton("Xóa", (dialog, which) -> {
                        if (dbHelper.deleteBudget(budget.getId())) {
                            Toast.makeText(this, "Đã xóa hạn mức!", Toast.LENGTH_SHORT).show();
                            taiDanhSachHanMuc();
                        }
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });
        rvBudgets.setAdapter(budgetAdapter);

        btnPrev.setOnClickListener(v -> {
            selectedCalendar.add(Calendar.MONTH, -1);
            taiDanhSachHanMuc();
        });

        btnNext.setOnClickListener(v -> {
            selectedCalendar.add(Calendar.MONTH, 1);
            taiDanhSachHanMuc();
        });

        btnSave.setOnClickListener(v -> luuHanMucChiTieu());

        taiDanhSachHanMuc();
    }

    private String layDinhDangThangNam() {
        SimpleDateFormat sdf = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        return sdf.format(selectedCalendar.getTime());
    }

    private void taiDanhSachHanMuc() {
        String monthYear = layDinhDangThangNam();
        tvCurrentMonth.setText("Tháng " + monthYear);

        List<Budget> list = dbHelper.getBudgetsByMonth(monthYear);
        if (list.isEmpty()) {
            tvEmptyBudget.setVisibility(View.VISIBLE);
            rvBudgets.setVisibility(View.GONE);
        } else {
            tvEmptyBudget.setVisibility(View.GONE);
            rvBudgets.setVisibility(View.VISIBLE);
            budgetAdapter.updateData(list);
        }
    }

    private void luuHanMucChiTieu() {
        if (expenseCategories.isEmpty()) {
            Toast.makeText(this, "Không có danh mục chi tiêu!", Toast.LENGTH_SHORT).show();
            return;
        }
        String limitStr = etLimit.getText().toString().trim();
        if (limitStr.isEmpty()) {
            etLimit.setError("Vui lòng nhập số tiền!");
            return;
        }
        double limit = Double.parseDouble(limitStr);
        if (limit <= 0) {
            etLimit.setError("Hạn mức phải lớn hơn 0!");
            return;
        }

        Category selectedCat = expenseCategories.get(spCategory.getSelectedItemPosition());
        String monthYear = layDinhDangThangNam();

        boolean success = dbHelper.insertOrUpdateBudget(selectedCat.getId(), limit, monthYear);
        if (success) {
            Toast.makeText(this, "Đã lưu hạn mức cho " + selectedCat.getName(), Toast.LENGTH_SHORT).show();
            etLimit.setText("");
            taiDanhSachHanMuc();
        } else {
            Toast.makeText(this, "Lỗi khi lưu hạn mức!", Toast.LENGTH_SHORT).show();
        }
    }
}
