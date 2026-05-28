package com.example;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "ShopLedger.db";
    private static final int DATABASE_VERSION = 1;

    // Table names
    public static final String TABLE_CUSTOMERS = "Customers";
    public static final String TABLE_TRANSACTIONS = "Transactions";

    // Common columns
    public static final String COLUMN_ID = "id";

    // Customers Table Columns
    public static final String COLUMN_CUST_NAME = "name";
    public static final String COLUMN_CUST_MOBILE = "mobile_no";
    public static final String COLUMN_CUST_BALANCE = "current_balance";

    // Transactions Table Columns
    public static final String COLUMN_TX_CUSTOMER_ID = "customer_id";
    public static final String COLUMN_TX_AMOUNT = "amount";
    public static final String COLUMN_TX_TYPE = "transaction_type";
    public static final String COLUMN_TX_DATE = "date";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_CUSTOMERS_TABLE = "CREATE TABLE " + TABLE_CUSTOMERS + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_CUST_NAME + " TEXT, "
                + COLUMN_CUST_MOBILE + " TEXT UNIQUE, "
                + COLUMN_CUST_BALANCE + " REAL DEFAULT 0.0" + ")";

        String CREATE_TRANSACTIONS_TABLE = "CREATE TABLE " + TABLE_TRANSACTIONS + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TX_CUSTOMER_ID + " INTEGER, "
                + COLUMN_TX_AMOUNT + " REAL, "
                + COLUMN_TX_TYPE + " TEXT, "
                + COLUMN_TX_DATE + " TEXT, "
                + "FOREIGN KEY(" + COLUMN_TX_CUSTOMER_ID + ") REFERENCES " + TABLE_CUSTOMERS + "(" + COLUMN_ID + ")" + ")";

        db.execSQL(CREATE_CUSTOMERS_TABLE);
        db.execSQL(CREATE_TRANSACTIONS_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TRANSACTIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CUSTOMERS);
        onCreate(db);
    }

    // Helper models
    public static class Customer {
        public long id;
        public String name;
        public String mobile;
        public double balance;

        public Customer(long id, String name, String mobile, double balance) {
            this.id = id;
            this.name = name;
            this.mobile = mobile;
            this.balance = balance;
        }
    }

    public static class Transaction {
        public long id;
        public long customerId;
        public double amount;
        public String type; // "ADD" or "SUBTRACT"
        public String date;

        public Transaction(long id, long customerId, double amount, String type, String date) {
            this.id = id;
            this.customerId = customerId;
            this.amount = amount;
            this.type = type;
            this.date = date;
        }
    }

    // Add customer
    public long insertCustomer(String name, String mobile) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_CUST_NAME, name);
        values.put(COLUMN_CUST_MOBILE, mobile);
        values.put(COLUMN_CUST_BALANCE, 0.0);
        return db.insert(TABLE_CUSTOMERS, null, values);
    }

    // Search customer by mobile
    public Customer getCustomerByMobile(String mobile) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_CUSTOMERS,
                new String[]{COLUMN_ID, COLUMN_CUST_NAME, COLUMN_CUST_MOBILE, COLUMN_CUST_BALANCE},
                COLUMN_CUST_MOBILE + "=?",
                new String[]{mobile}, null, null, null);

        Customer customer = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                customer = new Customer(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_MOBILE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_CUST_BALANCE))
                );
            }
            cursor.close();
        }
        return customer;
    }

    // Search customer by name
    public Customer getCustomerByName(String name) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_CUSTOMERS,
                new String[]{COLUMN_ID, COLUMN_CUST_NAME, COLUMN_CUST_MOBILE, COLUMN_CUST_BALANCE},
                COLUMN_CUST_NAME + "=? COLLATE NOCASE",
                new String[]{name}, null, null, null);

        Customer customer = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                customer = new Customer(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_MOBILE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_CUST_BALANCE))
                );
            }
            cursor.close();
        }
        return customer;
    }

    // Get customer by ID
    public Customer getCustomerById(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_CUSTOMERS,
                new String[]{COLUMN_ID, COLUMN_CUST_NAME, COLUMN_CUST_MOBILE, COLUMN_CUST_BALANCE},
                COLUMN_ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);

        Customer customer = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                customer = new Customer(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_MOBILE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_CUST_BALANCE))
                );
            }
            cursor.close();
        }
        return customer;
    }

    // Get all customers (sorted by name)
    public List<Customer> getAllCustomers() {
        List<Customer> customersList = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_CUSTOMERS + " ORDER BY " + COLUMN_CUST_NAME + " ASC";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                Customer customer = new Customer(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CUST_MOBILE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_CUST_BALANCE))
                );
                customersList.add(customer);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return customersList;
    }

    // Process record transaction (ADD / SUBTRACT)
    // Wrapped in a database transaction block for ACID guarantee
    public boolean processTransaction(long customerId, double amount, String type, String date) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            // 1. Fetch current customer details mapping
            Customer customer = getCustomerById(customerId);
            if (customer == null) {
                return false;
            }

            // 2. Compute new balance
            double newBalance = customer.balance;
            if ("ADD".equalsIgnoreCase(type)) {
                newBalance += amount;
            } else if ("SUBTRACT".equalsIgnoreCase(type)) {
                newBalance -= amount;
            } else {
                return false;
            }

            // 3. Update customer balance in Table Customers
            ContentValues custValues = new ContentValues();
            custValues.put(COLUMN_CUST_BALANCE, newBalance);
            int rowsUpdated = db.update(TABLE_CUSTOMERS, custValues, COLUMN_ID + "=?", new String[]{String.valueOf(customerId)});
            if (rowsUpdated <= 0) {
                return false;
            }

            // 4. Log transaction in Table Transactions
            ContentValues txValues = new ContentValues();
            txValues.put(COLUMN_TX_CUSTOMER_ID, customerId);
            txValues.put(COLUMN_TX_AMOUNT, amount);
            txValues.put(COLUMN_TX_TYPE, type);
            txValues.put(COLUMN_TX_DATE, date);
            long txId = db.insert(TABLE_TRANSACTIONS, null, txValues);
            if (txId == -1) {
                return false;
            }

            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Retrieve all transactions for specific customer ID (sorted by id DESC)
    public List<Transaction> getTransactionsForCustomer(long customerId) {
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_TRANSACTIONS,
                null,
                COLUMN_TX_CUSTOMER_ID + "=?",
                new String[]{String.valueOf(customerId)},
                null, null, COLUMN_ID + " DESC");

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                do {
                    Transaction tx = new Transaction(
                            cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                            cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TX_CUSTOMER_ID)),
                            cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TX_AMOUNT)),
                            cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TX_TYPE)),
                            cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TX_DATE))
                    );
                    list.add(tx);
                } while (cursor.moveToNext());
            }
            cursor.close();
        }
        return list;
    }
}
