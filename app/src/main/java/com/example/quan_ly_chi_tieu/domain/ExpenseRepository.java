package com.example.quan_ly_chi_tieu.domain;
import androidx.lifecycle.LiveData;
import com.example.quan_ly_chi_tieu.data.*;
import java.util.List;
/** Application boundary. All commands must run on a worker thread. */
public interface ExpenseRepository {
    LiveData<List<Wallet>> wallets();
    LiveData<List<Category>> categories();
    LiveData<List<QuickTemplate>> templates();
    LiveData<List<String>> people();
    LiveData<Long> balance();
    LiveData<List<TransactionRow>> rows(long start,long end);
    LiveData<List<TransactionRow>> pendingRefunds();
    LiveData<List<CategoryTotal>> expenseByCategory(long start,long end);
    LiveData<List<BankNotification>> pendingNotifications();
    LiveData<List<BankNotification>> allNotifications();
    long record(Transaction value);
    void settle(long transactionId,long walletId,long at);
    void saveWallet(long id,String name,String type,long openingBalance);
    void deleteWallet(long id);
    void saveCategory(long id,String name,String type,String icon);
    void deleteCategory(long id);
    void saveTemplate(QuickTemplate value);
    void deleteTemplate(long id);
    void processNotification(long notificationId,long walletId,long categoryId,String note);
    void deleteNotification(long id);
}
