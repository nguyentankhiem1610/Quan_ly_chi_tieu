package com.example.quan_ly_chi_tieu.ui;
import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import com.example.quan_ly_chi_tieu.data.*;
import com.example.quan_ly_chi_tieu.domain.*;
import java.time.*;
import java.util.List;
import java.util.concurrent.*;

public class ExpenseViewModel extends AndroidViewModel {
    private final ExpenseRepository repository;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    public final LiveData<List<Wallet>> wallets;
    public final LiveData<List<Category>> categories;
    public final LiveData<List<QuickTemplate>> templates;
    public final LiveData<List<String>> people;
    public final LiveData<List<TransactionRow>> pending;
    public final LiveData<Long> balance;
    public final MutableLiveData<Boolean> busy=new MutableLiveData<>(false);
    public final MutableLiveData<String> message=new MutableLiveData<>();
    public final MutableLiveData<Integer> saved=new MutableLiveData<>(0);
    public final MutableLiveData<QuickTemplate> selectedTemplate=new MutableLiveData<>();
    public final MutableLiveData<com.example.quan_ly_chi_tieu.domain.Period> period=new MutableLiveData<>();
    public final LiveData<List<TransactionRow>> rows;
    public final LiveData<List<CategoryTotal>> categoryTotals;
    public final LiveData<List<BankNotification>> pendingNotifications;
    public final LiveData<List<BankNotification>> allNotifications;
    public LocalDate selectedDate=LocalDate.now();
    public int reportMode=0;
    public ExpenseViewModel(@NonNull Application app){
        super(app);repository=new RoomExpenseRepository(AppDatabase.get(app));
        wallets=repository.wallets();categories=repository.categories();templates=repository.templates();
        people=repository.people();balance=repository.balance();pending=repository.pendingRefunds();
        pendingNotifications=repository.pendingNotifications();allNotifications=repository.allNotifications();
        rows=Transformations.switchMap(period,p->repository.rows(p.start,p.end));
        categoryTotals=Transformations.switchMap(period,p->repository.expenseByCategory(p.start,p.end));
        selectPeriod(selectedDate,0);
    }
    public void selectPeriod(LocalDate date,int mode){selectedDate=date;reportMode=mode;period.setValue(new com.example.quan_ly_chi_tieu.domain.Period(date,mode,ZoneId.systemDefault()));}
    private void execute(Runnable action,boolean transaction){
        if(Boolean.TRUE.equals(busy.getValue()))return;
        busy.setValue(true);
        worker.execute(()->{
            String error=null;
            try{action.run();}catch(IllegalArgumentException|IllegalStateException e){error=e.getMessage();}
            catch(Exception e){Log.e("ExpenseTracker","Database operation failed",e);error="Không thể lưu dữ liệu. Vui lòng thử lại.";}
            final String result=error;
            main.post(()->{busy.setValue(false);message.setValue(result==null?"Đã lưu thành công.":result);if(result==null&&transaction)saved.setValue(saved.getValue()+1);});
        });
    }
    public void record(Transaction t){execute(()->repository.record(t),true);}
    public void settle(long id,long walletId){execute(()->repository.settle(id,walletId,System.currentTimeMillis()),false);}
    public void wallet(long id,String name,String type,long opening){execute(()->repository.saveWallet(id,name,type,opening),false);}
    public void deleteWallet(long id){execute(()->repository.deleteWallet(id),false);}
    public void category(long id,String name,String type,String icon){execute(()->repository.saveCategory(id,name,type,icon),false);}
    public void deleteCategory(long id){execute(()->repository.deleteCategory(id),false);}
    public void template(QuickTemplate t){execute(()->repository.saveTemplate(t),false);}
    public void deleteTemplate(long id){execute(()->repository.deleteTemplate(id),false);}
    public void processNotification(long notificationId,long walletId,long categoryId,String note){execute(()->repository.processNotification(notificationId,walletId,categoryId,note),true);}
    public void deleteNotification(long id){execute(()->repository.deleteNotification(id),false);}
    @Override protected void onCleared(){worker.shutdown();}
}
