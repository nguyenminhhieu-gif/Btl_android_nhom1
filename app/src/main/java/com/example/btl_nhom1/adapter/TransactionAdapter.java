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
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Transaction transaction);
    }

    private final Context context;
    private List<Transaction> transactionList;
    private OnItemClickListener listener;
    private final DecimalFormat formatter = new DecimalFormat("#,###");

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

        String subtext = t.getNote() != null && !t.getNote().isEmpty()
                ? t.getNote() + " • " + t.getWalletName() + " • " + t.getDate()
                : t.getWalletName() + " • " + t.getDate();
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

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            imgCategoryIcon = itemView.findViewById(R.id.imgCategoryIcon);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvTransactionSubtext = itemView.findViewById(R.id.tvTransactionSubtext);
            tvAmount = itemView.findViewById(R.id.tvAmount);
        }
    }
}
