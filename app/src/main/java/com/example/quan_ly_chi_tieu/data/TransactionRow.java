package com.example.quan_ly_chi_tieu.data;
import androidx.room.Embedded;
public class TransactionRow {
    @Embedded public Transaction transaction;
    public String walletName;
    public String categoryName;
    public String toWalletName;
    public String returnedWalletName;
}
