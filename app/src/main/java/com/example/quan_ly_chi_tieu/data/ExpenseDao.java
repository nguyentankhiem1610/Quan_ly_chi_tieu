package com.example.quan_ly_chi_tieu.data;
import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;
@Dao
public interface ExpenseDao {
    @Query("SELECT * FROM wallets ORDER BY id") LiveData<List<Wallet>> wallets();
    @Query("SELECT * FROM wallets ORDER BY id") List<Wallet> getWalletsSync();
    @Query("SELECT * FROM bank_notifications WHERE isProcessed=0 ORDER BY timestamp DESC") LiveData<List<BankNotification>> pendingNotifications();
    @Query("SELECT * FROM bank_notifications ORDER BY timestamp DESC") LiveData<List<BankNotification>> allNotifications();
    @Query("SELECT * FROM bank_notifications WHERE id=:id") BankNotification bankNotification(long id);
    @Query("SELECT * FROM categories ORDER BY type,id") LiveData<List<Category>> categories();
    @Query("SELECT * FROM quick_templates ORDER BY id") LiveData<List<QuickTemplate>> templates();
    @Query("SELECT DISTINCT personName FROM transactions WHERE type='REFUND' ORDER BY personName") LiveData<List<String>> people();
    @Query("SELECT COALESCE(SUM(balance),0) FROM wallets") LiveData<Long> balance();
    @Query("SELECT * FROM wallets WHERE id=:id") Wallet wallet(long id);
    @Query("SELECT * FROM categories WHERE id=:id") Category category(long id);
    @Query("SELECT * FROM transactions WHERE id=:id") Transaction transaction(long id);
    @Query("SELECT COUNT(*) FROM transactions WHERE walletId=:id OR toWalletId=:id OR returnedWalletId=:id") int walletUses(long id);
    @Query("SELECT (SELECT COUNT(*) FROM transactions WHERE categoryId=:id)+(SELECT COUNT(*) FROM quick_templates WHERE categoryId=:id)") int categoryUses(long id);
    @Insert long insertWallet(Wallet value);
    @Insert long insertCategory(Category value);
    @Insert long insertTransaction(Transaction value);
    @Insert long insertTemplate(QuickTemplate value);
    @Insert long insertBankNotification(BankNotification value);
    @Update void updateWallet(Wallet value);
    @Update void updateCategory(Category value);
    @Update void updateBankNotification(BankNotification value);
    @Query("DELETE FROM wallets WHERE id=:id") void deleteWallet(long id);
    @Query("DELETE FROM categories WHERE id=:id") void deleteCategory(long id);
    @Query("DELETE FROM quick_templates WHERE id=:id") void deleteTemplate(long id);
    @Query("DELETE FROM bank_notifications WHERE id=:id") void deleteNotification(long id);
    @Query("UPDATE bank_notifications SET isProcessed=1 WHERE id=:id") void markNotificationProcessed(long id);
    @Query("UPDATE wallets SET balance=:balance WHERE id=:id") void setBalance(long id,long balance);
    @Query("UPDATE transactions SET refundStatus='RETURNED',returnedWalletId=:walletId,returnedAt=:at WHERE id=:id AND type='REFUND' AND refundStatus='PENDING'") int markReturned(long id,long walletId,long at);
    @Query("SELECT t.*,w.name AS walletName,c.name AS categoryName,d.name AS toWalletName,r.name AS returnedWalletName FROM transactions t JOIN wallets w ON w.id=t.walletId LEFT JOIN categories c ON c.id=t.categoryId LEFT JOIN wallets d ON d.id=t.toWalletId LEFT JOIN wallets r ON r.id=t.returnedWalletId WHERE t.timestamp>=:start AND t.timestamp<:end ORDER BY t.timestamp DESC,t.id DESC")
    LiveData<List<TransactionRow>> rows(long start,long end);
    @Query("SELECT t.*,w.name AS walletName,c.name AS categoryName,NULL AS toWalletName,NULL AS returnedWalletName FROM transactions t JOIN wallets w ON w.id=t.walletId LEFT JOIN categories c ON c.id=t.categoryId WHERE t.type='REFUND' AND t.refundStatus='PENDING' ORDER BY t.timestamp DESC")
    LiveData<List<TransactionRow>> pendingRefunds();
    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type=:type AND timestamp>=:start AND timestamp<:end") LiveData<Long> total(String type,long start,long end);
    @Query("SELECT t.categoryId,c.name,SUM(t.amount) AS total FROM transactions t JOIN categories c ON c.id=t.categoryId WHERE t.type='EXPENSE' AND t.timestamp>=:start AND t.timestamp<:end GROUP BY t.categoryId,c.name ORDER BY total DESC")
    LiveData<List<CategoryTotal>> expenseByCategory(long start,long end);
}
