package com.example.quan_ly_chi_tieu.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "bank_notifications")
public class BankNotification {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String packageName = "";

    @NonNull
    public String bankName = "";

    @NonNull
    public String type = "EXPENSE";

    public long amount;

    @Nullable
    public Long balance;

    @NonNull
    public String note = "";

    @NonNull
    public String rawContent = "";

    public long timestamp;

    @Nullable
    public Long walletId;

    public boolean isProcessed;
}
