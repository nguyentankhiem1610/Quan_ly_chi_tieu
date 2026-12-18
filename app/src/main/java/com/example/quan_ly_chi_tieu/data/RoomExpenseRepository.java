package com.example.quan_ly_chi_tieu.data;
import androidx.lifecycle.LiveData;
import com.example.quan_ly_chi_tieu.domain.*;
import java.util.List;

public final class RoomExpenseRepository implements ExpenseRepository {
    private final AppDatabase db;
    private final ExpenseDao dao;
    public RoomExpenseRepository(AppDatabase db) {this.db=db;this.dao=db.dao();}
    public LiveData<List<Wallet>> wallets(){return dao.wallets();}
    public LiveData<List<Category>> categories(){return dao.categories();}
    public LiveData<List<QuickTemplate>> templates(){return dao.templates();}
    public LiveData<List<String>> people(){return dao.people();}
    public LiveData<Long> balance(){return dao.balance();}
    public LiveData<List<TransactionRow>> rows(long start,long end){return dao.rows(start,end);}
    public LiveData<List<TransactionRow>> pendingRefunds(){return dao.pendingRefunds();}
    public LiveData<List<CategoryTotal>> expenseByCategory(long start,long end){return dao.expenseByCategory(start,end);}
    public LiveData<List<BankNotification>> pendingNotifications(){return dao.pendingNotifications();}
    public LiveData<List<BankNotification>> allNotifications(){return dao.allNotifications();}
    private static String required(String text,String label){
        if(text==null||text.trim().isEmpty())throw new IllegalArgumentException("Vui lòng nhập "+label+".");
        return text.trim();
    }
    private Wallet wallet(long id){Wallet w=dao.wallet(id);if(w==null)throw new IllegalArgumentException("Túi tiền không tồn tại.");return w;}
    private Category category(long id,String type){
        Category c=dao.category(id);
        if(c==null||!c.type.equals(type))throw new IllegalArgumentException("Danh mục không phù hợp với loại giao dịch.");
        return c;
    }
    @Override public long record(Transaction input){
        Money.check(input.amount,false);
        if(input.id!=0)throw new IllegalArgumentException("Chỉ thêm giao dịch mới.");
        if(input.timestamp<=0||input.timestamp>System.currentTimeMillis()+60000)throw new IllegalArgumentException("Ngày giao dịch không hợp lệ.");
        // Copy only accepted fields; settlement metadata cannot be supplied by callers.
        Transaction t=new Transaction();t.walletId=input.walletId;t.type=input.type;t.amount=input.amount;
        t.timestamp=input.timestamp;t.note=input.note==null?"":input.note.trim();
        return db.runInTransaction(()->{
            Wallet source=wallet(t.walletId);
            switch(t.type){
                case "INCOME": case "EXPENSE":
                    if(input.categoryId==null)throw new IllegalArgumentException("Vui lòng chọn danh mục.");
                    category(input.categoryId,t.type);t.categoryId=input.categoryId;
                    dao.setBalance(source.id,Money.change(source.balance,t.type.equals("INCOME")?t.amount:-t.amount));break;
                case "REFUND":
                    t.personName=required(input.personName,"người hoàn tiền");
                    dao.setBalance(source.id,Money.change(source.balance,-t.amount));break;
                case "TRANSFER":
                    if(input.toWalletId==null||input.toWalletId==source.id)throw new IllegalArgumentException("Chọn túi đích khác túi nguồn.");
                    Wallet target=wallet(input.toWalletId);t.toWalletId=target.id;
                    dao.setBalance(source.id,Money.change(source.balance,-t.amount));
                    // If credit or insert fails, Room rolls back BOTH wallet updates.
                    dao.setBalance(target.id,Money.change(target.balance,t.amount));break;
                default:throw new IllegalArgumentException("Loại giao dịch không hợp lệ.");
            }
            return dao.insertTransaction(t);
        });
    }
    @Override public void settle(long id,long walletId,long at){
        db.runInTransaction(()->{
            Transaction t=dao.transaction(id);
            if(t==null||!"REFUND".equals(t.type)||!"PENDING".equals(t.refundStatus))throw new IllegalArgumentException("Khoản này không còn chờ hoàn.");
            if(at<t.timestamp||at>System.currentTimeMillis()+60000)throw new IllegalArgumentException("Ngày hoàn tiền không hợp lệ.");
            Wallet target=wallet(walletId);
            if(dao.markReturned(id,walletId,at)!=1)throw new IllegalStateException("Khoản này đã được hoàn.");
            dao.setBalance(target.id,Money.change(target.balance,t.amount));
        });
    }
    @Override public void saveWallet(long id,String name,String type,long openingBalance){
        String clean=required(name,"tên túi");
        if(!"BANK".equals(type)&&!"CASH".equals(type)&&!"OTHER".equals(type))throw new IllegalArgumentException("Loại túi không hợp lệ.");
        db.runInTransaction(()->{
            Wallet w=id==0?new Wallet():wallet(id);w.name=clean;w.type=type;
            if(id==0){Money.check(openingBalance,true);w.balance=openingBalance;dao.insertWallet(w);}else dao.updateWallet(w);
        });
    }
    @Override public void deleteWallet(long id){db.runInTransaction(()->{
        Wallet w=wallet(id);
        if(w.balance!=0||dao.walletUses(id)>0)throw new IllegalArgumentException("Chỉ xóa túi có số dư 0 và chưa có giao dịch.");
        dao.deleteWallet(id);
    });}
    @Override public void saveCategory(long id,String name,String type,String icon){
        String clean=required(name,"tên danh mục");
        if(!"EXPENSE".equals(type)&&!"INCOME".equals(type))throw new IllegalArgumentException("Loại danh mục không hợp lệ.");
        db.runInTransaction(()->{
            Category c=id==0?new Category():dao.category(id);
            if(c==null)throw new IllegalArgumentException("Danh mục không tồn tại.");
            if(id!=0&&!c.type.equals(type)&&dao.categoryUses(id)>0)throw new IllegalArgumentException("Danh mục đã dùng không thể đổi loại.");
            c.name=clean;c.type=type;c.iconName=required(icon,"tên biểu tượng");
            if(id==0)dao.insertCategory(c);else dao.updateCategory(c);
        });
    }
    @Override public void deleteCategory(long id){db.runInTransaction(()->{
        Category c=dao.category(id);
        if(c==null)throw new IllegalArgumentException("Danh mục không tồn tại.");
        if(dao.categoryUses(id)>0)throw new IllegalArgumentException("Không thể xóa danh mục đã được sử dụng trong giao dịch hoặc mẫu nhập nhanh.");
        dao.deleteCategory(id);
    });}
    @Override public void saveTemplate(QuickTemplate value){db.runInTransaction(()->{
        if(value.id!=0)throw new IllegalArgumentException("Chỉ thêm mẫu mới.");
        category(value.categoryId,value.type);Money.check(value.defaultAmount,false);
        value.title=required(value.title,"tên mẫu");dao.insertTemplate(value);
    });}
    @Override public void deleteTemplate(long id){dao.deleteTemplate(id);}
    @Override public void processNotification(long notificationId,long walletId,long categoryId,String note){
        db.runInTransaction(()->{
            BankNotification item=dao.bankNotification(notificationId);
            if(item==null)throw new IllegalArgumentException("Thông báo không tồn tại.");
            Transaction t=new Transaction();
            t.walletId=walletId;
            t.type=item.type;
            t.amount=item.amount;
            t.categoryId=categoryId;
            t.note=note==null?"":note.trim();
            t.timestamp=item.timestamp;
            record(t);
            dao.markNotificationProcessed(notificationId);
        });
    }
    @Override public void deleteNotification(long id){dao.deleteNotification(id);}
}
