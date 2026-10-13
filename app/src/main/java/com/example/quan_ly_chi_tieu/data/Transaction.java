package com.example.quan_ly_chi_tieu.data;
import androidx.annotation.NonNull;
import androidx.room.*;
@Entity(tableName="transactions", foreignKeys={
    @ForeignKey(entity=Wallet.class,parentColumns="id",childColumns="walletId",onDelete=ForeignKey.RESTRICT),
    @ForeignKey(entity=Wallet.class,parentColumns="id",childColumns="toWalletId",onDelete=ForeignKey.RESTRICT),
    @ForeignKey(entity=Wallet.class,parentColumns="id",childColumns="returnedWalletId",onDelete=ForeignKey.RESTRICT),
    @ForeignKey(entity=Category.class,parentColumns="id",childColumns="categoryId",onDelete=ForeignKey.RESTRICT)
}, indices={@Index("walletId"),@Index("toWalletId"),@Index("returnedWalletId"),@Index("categoryId"),@Index("timestamp")})
public class Transaction {
    @PrimaryKey(autoGenerate=true) public long id;
    public long walletId;
    public Long categoryId;
    @NonNull public String type="EXPENSE";
    public long amount;
    @NonNull public String note="";
    @NonNull public String personName="";
    public Long toWalletId;
    public long timestamp;
    @NonNull public String refundStatus="PENDING";
    public Long returnedWalletId;
    public Long returnedAt;
}
