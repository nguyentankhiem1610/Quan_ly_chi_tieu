package com.example.quan_ly_chi_tieu.data;
import androidx.annotation.NonNull;
import androidx.room.*;
@Entity(tableName="wallets")
public class Wallet {
    @PrimaryKey(autoGenerate=true) public long id;
    @NonNull public String name="";
    @NonNull public String type="CASH";
    public long balance;
    @Override @NonNull public String toString() { return name; }
}
