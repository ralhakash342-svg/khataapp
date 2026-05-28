package com.example;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    private final Context context;
    private final List<DatabaseHelper.Transaction> transactionsList;

    public TransactionAdapter(Context context, List<DatabaseHelper.Transaction> list) {
        this.context = context;
        this.transactionsList = list;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        DatabaseHelper.Transaction transaction = transactionsList.get(position);

        holder.tvTxDate.setText(transaction.date);

        if ("ADD".equalsIgnoreCase(transaction.type)) {
            holder.tvTxTypeTag.setText("CREDIT");
            holder.tvTxTypeTag.setTextColor(context.getResources().getColor(R.color.colorCredit));
            holder.cardTxTypeTag.setCardBackgroundColor(context.getResources().getColor(R.color.colorCreditLight));

            holder.tvTxAmountText.setText(String.format(Locale.getDefault(), "+ ₹ %.2f", transaction.amount));
            holder.tvTxAmountText.setTextColor(context.getResources().getColor(R.color.colorCredit));
        } else {
            holder.tvTxTypeTag.setText("DEBIT");
            holder.tvTxTypeTag.setTextColor(context.getResources().getColor(R.color.colorDebit));
            holder.cardTxTypeTag.setCardBackgroundColor(context.getResources().getColor(R.color.colorDebitLight));

            holder.tvTxAmountText.setText(String.format(Locale.getDefault(), "- ₹ %.2f", transaction.amount));
            holder.tvTxAmountText.setTextColor(context.getResources().getColor(R.color.colorDebit));
        }
    }

    @Override
    public int getItemCount() {
        return transactionsList == null ? 0 : transactionsList.size();
    }

    public static class TransactionViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardTxTypeTag;
        TextView tvTxTypeTag, tvTxDate, tvTxAmountText;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            cardTxTypeTag = itemView.findViewById(R.id.cardTxTypeTag);
            tvTxTypeTag = itemView.findViewById(R.id.tvTxTypeTag);
            tvTxDate = itemView.findViewById(R.id.tvTxDate);
            tvTxAmountText = itemView.findViewById(R.id.tvTxAmountText);
        }
    }
}
