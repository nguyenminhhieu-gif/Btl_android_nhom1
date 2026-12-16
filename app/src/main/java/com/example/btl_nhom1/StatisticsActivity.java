package com.example.btl_nhom1;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.btl_nhom1.database.DatabaseHelper;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StatisticsActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private Calendar selectedCalendar;
    private TextView tvCurrentMonth, tvTotalIncome, tvTotalExpense, tvBalanceDiff, tvNoExpenseChart;
    private ProgressBar pbChartIncome, pbChartExpense;
    private LinearLayout layoutCategoryChartContainer;

    private final DecimalFormat formatter = new DecimalFormat("#,### đ");
    private final String[] chartColors = {"#2563EB", "#EA580C", "#16A34A", "#9333EA", "#DC2626", "#0891B2"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        dbHelper = new DatabaseHelper(this);
        selectedCalendar = Calendar.getInstance();

        tvCurrentMonth = findViewById(R.id.tvCurrentMonthStats);
        tvTotalIncome = findViewById(R.id.tvStatTotalIncome);
        tvTotalExpense = findViewById(R.id.tvStatTotalExpense);
        tvBalanceDiff = findViewById(R.id.tvBalanceDiff);
        tvNoExpenseChart = findViewById(R.id.tvNoExpenseChart);
        pbChartIncome = findViewById(R.id.pbChartIncome);
        pbChartExpense = findViewById(R.id.pbChartExpense);
        layoutCategoryChartContainer = findViewById(R.id.layoutCategoryChartContainer);

        Button btnBack = findViewById(R.id.btnBackStats);
        Button btnPrev = findViewById(R.id.btnPrevMonthStats);
        Button btnNext = findViewById(R.id.btnNextMonthStats);

        btnBack.setOnClickListener(v -> finish());

        btnPrev.setOnClickListener(v -> {
            selectedCalendar.add(Calendar.MONTH, -1);
            loadStatistics();
        });

        btnNext.setOnClickListener(v -> {
            selectedCalendar.add(Calendar.MONTH, 1);
            loadStatistics();
        });

        loadStatistics();
    }

    private void loadStatistics() {
        SimpleDateFormat sdf = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        String monthYear = sdf.format(selectedCalendar.getTime());
        tvCurrentMonth.setText("Tháng " + monthYear);

        double totalIncome = dbHelper.getTotalByTypeAndMonth("INCOME", monthYear);
        double totalExpense = dbHelper.getTotalByTypeAndMonth("EXPENSE", monthYear);
        double diff = totalIncome - totalExpense;

        tvTotalIncome.setText("+" + formatter.format(totalIncome));
        tvTotalExpense.setText("-" + formatter.format(totalExpense));

        if (diff >= 0) {
            tvBalanceDiff.setText("Chênh lệch (Dư): +" + formatter.format(diff));
            tvBalanceDiff.setTextColor(Color.parseColor("#16A34A"));
        } else {
            tvBalanceDiff.setText("Chênh lệch (Âm): " + formatter.format(diff));
            tvBalanceDiff.setTextColor(Color.parseColor("#DC2626"));
        }

        double maxVal = Math.max(totalIncome, totalExpense);
        if (maxVal > 0) {
            pbChartIncome.setProgress((int) Math.round((totalIncome / maxVal) * 100));
            pbChartExpense.setProgress((int) Math.round((totalExpense / maxVal) * 100));
        } else {
            pbChartIncome.setProgress(0);
            pbChartExpense.setProgress(0);
        }

        layoutCategoryChartContainer.removeAllViews();
        List<DatabaseHelper.CategoryStat> stats = dbHelper.getExpenseStatsByCategory(monthYear);

        if (stats.isEmpty() || totalExpense <= 0) {
            tvNoExpenseChart.setVisibility(View.VISIBLE);
        } else {
            tvNoExpenseChart.setVisibility(View.GONE);
            for (int i = 0; i < stats.size(); i++) {
                DatabaseHelper.CategoryStat stat = stats.get(i);
                int percent = (int) Math.round((stat.totalAmount / totalExpense) * 100);
                int color = Color.parseColor(chartColors[i % chartColors.length]);

                TextView tvLabel = new TextView(this);
                tvLabel.setText(stat.categoryName + " - " + formatter.format(stat.totalAmount) + " (" + percent + "%)");
                tvLabel.setTextSize(13f);
                tvLabel.setTextColor(Color.parseColor("#1E293B"));
                tvLabel.setPadding(0, 12, 0, 4);

                ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                pb.setMax(100);
                pb.setProgress(percent);
                pb.setProgressTintList(ColorStateList.valueOf(color));

                layoutCategoryChartContainer.addView(tvLabel);
                layoutCategoryChartContainer.addView(pb);
            }
        }
    }
}
