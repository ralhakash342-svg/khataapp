package com.example;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements CustomerAdapter.OnCustomerClickListener {

    private static final int PERMISSION_REQUEST_CODE = 100;

    private DatabaseHelper dbHelper;
    private CustomerAdapter adapter;

    private TextView tvTotalCustomers, tvNetBalance, tvEmptyMessage;
    private TextInputEditText etCustName, etCustMobile, etFilter;
    private TextInputLayout tilCustName, tilCustMobile;
    private RecyclerView rvCustomers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Core Db
        dbHelper = new DatabaseHelper(this);

        // Bind Views
        tvTotalCustomers = findViewById(R.id.tvTotalCustomers);
        tvNetBalance = findViewById(R.id.tvNetBalance);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);

        etCustName = findViewById(R.id.etCustName);
        etCustMobile = findViewById(R.id.etCustMobile);
        tilCustName = findViewById(R.id.tilCustName);
        tilCustMobile = findViewById(R.id.tilCustMobile);

        etFilter = findViewById(R.id.etFilter);
        rvCustomers = findViewById(R.id.rvCustomers);

        MaterialButton btnSearchRegister = findViewById(R.id.btnSearchRegister);
        MaterialButton btnExportExcel = findViewById(R.id.btnExportExcel);

        // Setup Recycler view
        rvCustomers.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CustomerAdapter(this, dbHelper.getAllCustomers(), this);
        rvCustomers.setAdapter(adapter);

        // Listener for registering / searching customer
        btnSearchRegister.setOnClickListener(v -> handleSearchOrRegister());

        // Listener for Export to CSV
        btnExportExcel.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                // Under Android 10, write permission is required
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                            PERMISSION_REQUEST_CODE);
                } else {
                    exportLedgerRecordsToCSV();
                }
            } else {
                // Android 10+ handles this smoothly
                exportLedgerRecordsToCSV();
            }
        });

        // Filter search watcher
        etFilter.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        refreshDashboardData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDashboardData();
    }

    private void refreshDashboardData() {
        List<DatabaseHelper.Customer> list = dbHelper.getAllCustomers();
        adapter.updateData(list);

        // Toggle info message
        if (list.isEmpty()) {
            tvEmptyMessage.setVisibility(View.VISIBLE);
            rvCustomers.setVisibility(View.GONE);
        } else {
            tvEmptyMessage.setVisibility(View.GONE);
            rvCustomers.setVisibility(View.VISIBLE);
        }

        // Apply filter text if any exists
        String filterText = etFilter.getText() != null ? etFilter.getText().toString() : "";
        if (!filterText.isEmpty()) {
            adapter.filter(filterText);
        }

        // Update top-level metrics
        int totalCustomersCount = list.size();
        tvTotalCustomers.setText(String.valueOf(totalCustomersCount));

        double netOutstanding = 0.0;
        for (DatabaseHelper.Customer c : list) {
            netOutstanding += c.balance;
        }

        String outstandingText = String.format(Locale.getDefault(), "₹ %.2f", Math.abs(netOutstanding));
        if (netOutstanding > 0) {
            tvNetBalance.setText(outstandingText);
            tvNetBalance.setTextColor(getResources().getColor(R.color.colorCredit));
        } else if (netOutstanding < 0) {
            tvNetBalance.setText(outstandingText);
            tvNetBalance.setTextColor(getResources().getColor(R.color.colorDebit));
        } else {
            tvNetBalance.setText("₹ 0.00");
            tvNetBalance.setTextColor(getResources().getColor(R.color.colorTextDark));
        }
    }

    private void handleSearchOrRegister() {
        tilCustName.setError(null);
        tilCustMobile.setError(null);

        String name = etCustName.getText() != null ? etCustName.getText().toString().trim() : "";
        String mobile = etCustMobile.getText() != null ? etCustMobile.getText().toString().trim() : "";

        if (name.isEmpty() || mobile.isEmpty() || mobile.length() < 10) {
            if (name.isEmpty()) {
                tilCustName.setError("Enter a valid name");
            }
            if (mobile.isEmpty() || mobile.length() < 10) {
                tilCustMobile.setError("Enter 10-digit mobile number");
            }
            Toast.makeText(this, R.string.msg_invalid_input, Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Check if customer with this mobile number already exists in DB
        DatabaseHelper.Customer existingCustomer = dbHelper.getCustomerByMobile(mobile);
        if (existingCustomer != null) {
            // Already there! Fetch and navigate to details
            Toast.makeText(this, "Existing customer match found!", Toast.LENGTH_SHORT).show();
            navigateToCustomerDetail(existingCustomer.id);
            clearInputFields();
            return;
        }

        // 2. Fallback check if name already exists
        existingCustomer = dbHelper.getCustomerByName(name);
        if (existingCustomer != null) {
            Toast.makeText(this, "Existing customer name matched!", Toast.LENGTH_SHORT).show();
            navigateToCustomerDetail(existingCustomer.id);
            clearInputFields();
            return;
        }

        // 3. Create a new record (No match found)
        long customerId = dbHelper.insertCustomer(name, mobile);
        if (customerId != -1) {
            Toast.makeText(this, "Successfully registered new customer!", Toast.LENGTH_SHORT).show();
            navigateToCustomerDetail(customerId);
            clearInputFields();
        } else {
            Toast.makeText(this, "Error inserting customer records. Try again.", Toast.LENGTH_LONG).show();
        }
    }

    private void clearInputFields() {
        etCustName.setText("");
        etCustMobile.setText("");
        tilCustName.setError(null);
        tilCustMobile.setError(null);
    }

    private void navigateToCustomerDetail(long customerId) {
        Intent intent = new Intent(this, CustomerDetailActivity.class);
        intent.putExtra("CUSTOMER_ID", customerId);
        startActivity(intent);
    }

    @Override
    public void onCustomerClick(DatabaseHelper.Customer customer) {
        navigateToCustomerDetail(customer.id);
    }

    private void exportLedgerRecordsToCSV() {
        List<DatabaseHelper.Customer> list = dbHelper.getAllCustomers();
        if (list.isEmpty()) {
            Toast.makeText(this, "No customer ledger details found to export.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Setup File writing format to public directory (Downloads)
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs();
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String timestamp = dateFormat.format(new Date());
        String filename = "Shop_Records_" + timestamp + ".csv";
        File csvFile = new File(downloadsDir, filename);

        try (FileWriter writer = new FileWriter(csvFile)) {
            // Headers
            writer.append("Customer ID,Name,Mobile Number,Balance (INR),Status\n");

            // Customer details rows
            for (DatabaseHelper.Customer customer : list) {
                String status = "Settled";
                if (customer.balance > 0) {
                    status = "You Owe (Credit)";
                } else if (customer.balance < 0) {
                    status = "Owes You (Debit)";
                }

                writer.append(String.valueOf(customer.id)).append(",")
                        .append(sanitizeCSVField(customer.name)).append(",")
                        .append(sanitizeCSVField(customer.mobile)).append(",")
                        .append(String.format(Locale.getDefault(), "%.2f", customer.balance)).append(",")
                        .append(status).append("\n");
            }

            writer.flush();
            Toast.makeText(this, "Exported successfully!\nPath: Downloads/" + filename, Toast.LENGTH_LONG).show();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String sanitizeCSVField(String field) {
        if (field == null) return "";
        if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                exportLedgerRecordsToCSV();
            } else {
                Toast.makeText(this, R.string.msg_storage_permission_denied, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
