package com.example.btl_nhom1.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl_nhom1.R;
import com.example.btl_nhom1.model.Budget;

import java.text.DecimalFormat;
import java.util.List;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.BudgetViewHolder> {

    private final Context context;
    private List<Budget> budgetList;
    private final OnBudgetDeleteListener deleteListener;
    private final DecimalFormat formatter = new DecimalFormat("#,### đ");

    public interface OnBudgetDeleteListener {
        void onDelete(Budget budget);
    }

    public BudgetAdapter(Context context, List<Budget> budgetList, OnBudgetDeleteListener deleteListener) {
        this.context = context;
        this.budgetList = budgetList;
        this.deleteListener = deleteListener;
    }

    public void updateData(List<Budget> newList) {
        this.budgetList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BudgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_budget, parent, false);
        return new BudgetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetViewHolder holder, int position) {
        Budget b = budgetList.get(position);
        holder.tvCat.setText(b.getCategoryName());

        double used = b.getUsedAmount();
        double limit = b.getLimitAmount();
        int actualPercent = limit > 0 ? (int) Math.round((used / limit) * 100) : 0;

        holder.tvPercent.setText(actualPercent + "%");
        holder.tvAmount.setText("Đã chi: " + formatter.format(used) + " / Hạn mức: " + formatter.format(limit));
        holder.pbProgress.setProgress(Math.min(100, actualPercent));

        if (actualPercent >= 100) {
            int colorRed = Color.parseColor("#DC2626");
            holder.tvPercent.setTextColor(colorRed);
            holder.tvWarning.setTextColor(colorRed);
            holder.pbProgress.setProgressTintList(ColorStateList.valueOf(colorRed));
            holder.tvWarning.setText("🚨 CẢNH BÁO ĐỎ: Đã vượt hạn mức " + formatter.format(used - limit) + "!");
        } else if (actualPercent >= 80) {
            int colorOrange = Color.parseColor("#EA580C");
            holder.tvPercent.setTextColor(colorOrange);
            holder.tvWarning.setTextColor(colorOrange);
            holder.pbProgress.setProgressTintList(ColorStateList.valueOf(colorOrange));
            holder.tvWarning.setText("⚠️ CẢNH BÁO: Sắp chạm trần ngân sách! Còn lại " + formatter.format(limit - used));
        } else {
            int colorGreen = Color.parseColor("#16A34A");
            holder.tvPercent.setTextColor(Color.parseColor("#2563EB"));
            holder.tvWarning.setTextColor(colorGreen);
            holder.pbProgress.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#2563EB")));
            holder.tvWarning.setText("✅ Trong tầm kiểm soát. Còn lại " + formatter.format(limit - used));
        }

        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) deleteListener.onDelete(b);
        });
    }

    @Override
    public int getItemCount() {
        return budgetList.size();
    }

    static class BudgetViewHolder extends RecyclerView.ViewHolder {
        TextView tvCat, tvPercent, tvAmount, tvWarning, btnDelete;
        ProgressBar pbProgress;

        public BudgetViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCat = itemView.findViewById(R.id.tvItemBudgetCat);
            tvPercent = itemView.findViewById(R.id.tvItemBudgetPercent);
            tvAmount = itemView.findViewById(R.id.tvItemBudgetAmount);
            tvWarning = itemView.findViewById(R.id.tvItemBudgetWarning);
            pbProgress = itemView.findViewById(R.id.pbItemBudget);
            btnDelete = itemView.findViewById(R.id.btnDeleteBudget);
        }
    }
}
