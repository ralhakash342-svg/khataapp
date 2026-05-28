package com.example;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.CustomerViewHolder> {

    private final Context context;
    private List<DatabaseHelper.Customer> originalList;
    private List<DatabaseHelper.Customer> filteredList;
    private final OnCustomerClickListener clickListener;

    public interface OnCustomerClickListener {
        void onCustomerClick(DatabaseHelper.Customer customer);
    }

    public CustomerAdapter(Context context, List<DatabaseHelper.Customer> list, OnCustomerClickListener listener) {
        this.context = context;
        this.originalList = list;
        this.filteredList = new ArrayList<>(list);
        this.clickListener = listener;
    }

    public void updateData(List<DatabaseHelper.Customer> newList) {
        this.originalList = newList;
        this.filteredList = new ArrayList<>(newList);
        notifyDataSetChanged();
    }

    // Programmatic filter method for searching
    public void filter(String query) {
        filteredList.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredList.addAll(originalList);
        } else {
            String lowerQuery = query.toLowerCase(Locale.getDefault()).trim();
            for (DatabaseHelper.Customer customer : originalList) {
                if (customer.name.toLowerCase(Locale.getDefault()).contains(lowerQuery) ||
                        customer.mobile.contains(lowerQuery)) {
                    filteredList.add(customer);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CustomerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_customer, parent, false);
        return new CustomerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CustomerViewHolder holder, int position) {
        DatabaseHelper.Customer customer = filteredList.get(position);

        holder.tvName.setText(customer.name);
        holder.tvMobile.setText(customer.mobile);

        // Generate Initials
        String initials = "C";
        if (customer.name != null && !customer.name.trim().isEmpty()) {
            String trimmed = customer.name.trim();
            if (trimmed.contains(" ")) {
                String[] parts = trimmed.split("\\s+");
                if (parts.length >= 2) {
                    initials = (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
                } else {
                    initials = trimmed.substring(0, Math.min(2, trimmed.length())).toUpperCase();
                }
            } else {
                initials = trimmed.substring(0, Math.min(2, trimmed.length())).toUpperCase();
            }
        }
        holder.tvInitials.setText(initials);

        // Color balance and set status
        double balance = customer.balance;
        String balanceStr = String.format(Locale.getDefault(), "₹ %.2f", Math.abs(balance));
        if (balance > 0) {
            holder.tvBalance.setText(balanceStr);
            holder.tvBalance.setTextColor(context.getResources().getColor(R.color.colorCredit));
            holder.tvBalanceStatus.setText("You Owe / Credit");
            holder.tvBalanceStatus.setTextColor(context.getResources().getColor(R.color.colorCredit));
            holder.cardInitials.setCardBackgroundColor(context.getResources().getColor(R.color.colorCreditLight));
            holder.tvInitials.setTextColor(context.getResources().getColor(R.color.colorPrimary));
        } else if (balance < 0) {
            // Negative balance means debit (customer owes money)
            holder.tvBalance.setText(balanceStr);
            holder.tvBalance.setTextColor(context.getResources().getColor(R.color.colorDebit));
            holder.tvBalanceStatus.setText("Owes You / Debit");
            holder.tvBalanceStatus.setTextColor(context.getResources().getColor(R.color.colorDebit));
            holder.cardInitials.setCardBackgroundColor(context.getResources().getColor(R.color.colorDebitLight));
            holder.tvInitials.setTextColor(context.getResources().getColor(R.color.colorDebit));
        } else {
            holder.tvBalance.setText("₹ 0.00");
            holder.tvBalance.setTextColor(context.getResources().getColor(R.color.colorTextDark));
            holder.tvBalanceStatus.setText("Settled");
            holder.tvBalanceStatus.setTextColor(context.getResources().getColor(R.color.colorTextLight));
            holder.cardInitials.setCardBackgroundColor(context.getResources().getColor(R.color.colorDivider));
            holder.tvInitials.setTextColor(context.getResources().getColor(R.color.colorTextLight));
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onCustomerClick(customer);
            }
        });
    }

    @Override
    public int getItemCount() {
        return filteredList.size();
    }

    public static class CustomerViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitials, tvName, tvMobile, tvBalance, tvBalanceStatus;
        com.google.android.material.card.MaterialCardView cardInitials;

        public CustomerViewHolder(@NonNull View itemView) {
            super(itemView);
            cardInitials = itemView.findViewById(R.id.cardInitials);
            tvInitials = itemView.findViewById(R.id.tvInitials);
            tvName = itemView.findViewById(R.id.tvName);
            tvMobile = itemView.findViewById(R.id.tvMobile);
            tvBalance = itemView.findViewById(R.id.tvBalance);
            tvBalanceStatus = itemView.findViewById(R.id.tvBalanceStatus);
        }
    }
}
