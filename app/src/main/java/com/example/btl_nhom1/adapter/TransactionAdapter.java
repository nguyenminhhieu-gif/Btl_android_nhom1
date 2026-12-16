package com.example.btl_nhom1.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl_nhom1.R;
import com.example.btl_nhom1.model.Transaction;

import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Transaction transaction);
    }

    private final Context context;
    private List<Transaction> transactionList;
    private OnItemClickListener listener;
    private boolean showDateHeaders = false;
    private final DecimalFormat formatter = new DecimalFormat("#,###");
    private final SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final SimpleDateFormat displayFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.US);

    public TransactionAdapter(Context context, List<Transaction> transactionList) {
        this.context = context;
        this.transactionList = transactionList;
    }

    public TransactionAdapter(Context context, List<Transaction> transactionList, OnItemClickListener listener) {
        this.context = context;
        this.transactionList = transactionList;
        this.listener = listener;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    /** Bật nhóm giao dịch theo ngày (Hôm nay / Hôm qua / dd/MM/yyyy) - dùng ở màn hình Lịch sử. */
    public void setShowDateHeaders(boolean show) {
        this.showDateHeaders = show;
        notifyDataSetChanged();
    }

    /** yyyy-MM-dd -> "Hôm nay" / "Hôm qua" / dd/MM/yyyy. Nếu lỗi định dạng thì giữ nguyên chuỗi gốc. */
    private String friendlyDate(String date) {
        if (date == null) return "";
        try {
            java.util.Date d = dbFormat.parse(date);
            if (d == null) return date;
            Calendar today = Calendar.getInstance();
            Calendar yesterday = Calendar.getInstance();
            yesterday.add(Calendar.DAY_OF_MONTH, -1);
            if (dbFormat.format(today.getTime()).equals(date)) return "Hôm nay";
            if (dbFormat.format(yesterday.getTime()).equals(date)) return "Hôm qua";
            return displayFormat.format(d);
        } catch (ParseException e) {
            return date;
        }
    }

    private String shortDate(String date) {
        try {
            java.util.Date d = dbFormat.parse(date);
            return d == null ? date : displayFormat.format(d);
        } catch (ParseException | NullPointerException e) {
            return date;
        }
    }

    public void updateData(List<Transaction> newList) {
        this.transactionList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        Transaction t = transactionList.get(position);

        holder.tvCategoryName.setText(t.getCategoryName());

        // Tiêu đề nhóm ngày: chỉ hiện ở giao dịch đầu tiên của mỗi ngày
        boolean newDay = position == 0
                || t.getDate() == null
                || !t.getDate().equals(transactionList.get(position - 1).getDate());
        if (showDateHeaders && newDay) {
            holder.tvDateHeader.setText(friendlyDate(t.getDate()));
            holder.tvDateHeader.setVisibility(View.VISIBLE);
        } else {
            holder.tvDateHeader.setVisibility(View.GONE);
        }

        boolean hasNote = t.getNote() != null && !t.getNote().isEmpty();
        String subtext = t.getWalletName();
        if (hasNote) subtext = t.getNote() + " • " + subtext;
        if (!showDateHeaders) subtext = subtext + " • " + shortDate(t.getDate());
        holder.tvTransactionSubtext.setText(subtext);

        String formattedAmount = formatter.format(t.getAmount()) + " đ";

        if ("INCOME".equals(t.getType())) {
            holder.tvAmount.setText("+" + formattedAmount);
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.income_green));
            holder.imgCategoryIcon.setImageResource(R.drawable.ic_income);
            holder.imgCategoryIcon.setBackground(ContextCompat.getDrawable(context, R.color.income_light));
        } else {
            holder.tvAmount.setText("-" + formattedAmount);
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.expense_red));
            holder.imgCategoryIcon.setImageResource(R.drawable.ic_expense);
            holder.imgCategoryIcon.setBackground(ContextCompat.getDrawable(context, R.color.expense_light));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(t);
            }
        });
    }

    @Override
    public int getItemCount() {
        return transactionList != null ? transactionList.size() : 0;
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        ImageView imgCategoryIcon;
        TextView tvCategoryName;
        TextView tvTransactionSubtext;
        TextView tvAmount;
        TextView tvDateHeader;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            imgCategoryIcon = itemView.findViewById(R.id.imgCategoryIcon);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvTransactionSubtext = itemView.findViewById(R.id.tvTransactionSubtext);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDateHeader = itemView.findViewById(R.id.tvDateHeader);
        }
    }
}
