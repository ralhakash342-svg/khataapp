package com.example;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CustomerDetailActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private long customerId;
    private DatabaseHelper.Customer currentCustomer;

    private TextView tvDetailInitials, tvDetailName, tvDetailMobile, tvDetailBalance, tvEmptyTxMessage;
    private TextInputLayout tilAmount;
    private TextInputEditText etAmount;
    private RecyclerView rvTransactions;
    private TransactionAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_detail);

        dbHelper = new DatabaseHelper(this);

        // Fetch Customer ID passed from Home Dashboard
        customerId = getIntent().getLongExtra("CUSTOMER_ID", -1);
        if (customerId == -1) {
            Toast.makeText(this, "Customer details not found. Closing.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Setup toolbar & Up Back Navigation
        Toolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        // Bind layouts
        tvDetailInitials = findViewById(R.id.tvDetailInitials);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailMobile = findViewById(R.id.tvDetailMobile);
        tvDetailBalance = findViewById(R.id.tvDetailBalance);
        tvEmptyTxMessage = findViewById(R.id.tvEmptyTxMessage);

        tilAmount = findViewById(R.id.tilAmount);
        etAmount = findViewById(R.id.etAmount);

        MaterialButton btnAddMoney = findViewById(R.id.btnAddMoney);
        MaterialButton btnSubtractMoney = findViewById(R.id.btnSubtractMoney);
        rvTransactions = findViewById(R.id.rvTransactions);

        // Configure Recycler View for history logger
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));

        // Connect Credit/Debit actions
        btnAddMoney.setOnClickListener(v -> performTransaction("ADD"));
        btnSubtractMoney.setOnClickListener(v -> performTransaction("SUBTRACT"));

        refreshCustomerDetails();
    }

    private void refreshCustomerDetails() {
        // Fetch fresh copy from Database
        currentCustomer = dbHelper.getCustomerById(customerId);
        if (currentCustomer == null) {
            Toast.makeText(this, "Customer records modified or missing.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Bind values
        tvDetailName.setText(currentCustomer.name);
        tvDetailMobile.setText(currentCustomer.mobile);

        // Name initials calculation
        String initials = "C";
        if (currentCustomer.name != null && !currentCustomer.name.trim().isEmpty()) {
            String trimmed = currentCustomer.name.trim();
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
        tvDetailInitials.setText(initials);

        // Set Balance color styling
        double balance = currentCustomer.balance;
        String balanceStr = String.format(Locale.getDefault(), "₹ %.2f", Math.abs(balance));
        if (balance > 0) {
            tvDetailBalance.setText(balanceStr);
            tvDetailBalance.setTextColor(getResources().getColor(R.color.colorCredit));
        } else if (balance < 0) {
            tvDetailBalance.setText(balanceStr);
            tvDetailBalance.setTextColor(getResources().getColor(R.color.colorDebit));
        } else {
            tvDetailBalance.setText("₹ 0.00");
            tvDetailBalance.setTextColor(getResources().getColor(R.color.colorTextDark));
        }

        // Fetch transaction list and update Adapter
        List<DatabaseHelper.Transaction> transactions = dbHelper.getTransactionsForCustomer(customerId);
        adapter = new TransactionAdapter(this, transactions);
        rvTransactions.setAdapter(adapter);

        if (transactions.isEmpty()) {
            tvEmptyTxMessage.setVisibility(View.VISIBLE);
            rvTransactions.setVisibility(View.GONE);
        } else {
            tvEmptyTxMessage.setVisibility(View.GONE);
            rvTransactions.setVisibility(View.VISIBLE);
        }
    }

    private void performTransaction(String type) {
        tilAmount.setError(null);
        String amountStr = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";

        if (amountStr.isEmpty()) {
            tilAmount.setError("Please enter a valid amount");
            Toast.makeText(this, R.string.msg_invalid_amount, Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            tilAmount.setError("Invalid number decimal format!");
            Toast.makeText(this, R.string.msg_invalid_amount, Toast.LENGTH_SHORT).show();
            return;
        }

        if (amount <= 0) {
            tilAmount.setError("Amount must be greater than 0");
            Toast.makeText(this, R.string.msg_invalid_amount, Toast.LENGTH_SHORT).show();
            return;
        }

        // Prepare local timestamp
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        String dateStr = sdf.format(new Date());

        // Process database transaction
        boolean success = dbHelper.processTransaction(customerId, amount, type, dateStr);
        if (success) {
            String logMsg = "ADD".equalsIgnoreCase(type) ? "Credit update saved!" : "Debit update saved!";
            Toast.makeText(this, logMsg, Toast.LENGTH_SHORT).show();

            etAmount.setText("");
            hideKeyboard();
            refreshCustomerDetails();
        } else {
            Toast.makeText(this, "Failed to complete ledger balance update.", Toast.LENGTH_LONG).show();
        }
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Standard back navigation
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
