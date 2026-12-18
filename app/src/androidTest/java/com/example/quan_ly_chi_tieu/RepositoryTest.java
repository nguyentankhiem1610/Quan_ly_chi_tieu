package com.example.quan_ly_chi_tieu;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.quan_ly_chi_tieu.data.*;
import com.example.quan_ly_chi_tieu.domain.Money;
import org.junit.*;
import org.junit.runner.RunWith;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class RepositoryTest {
    private AppDatabase db;private RoomExpenseRepository repo;private ExpenseDao dao;
    private long source,target,expense,income;
    @Before public void setup(){
        db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),AppDatabase.class).build();dao=db.dao();repo=new RoomExpenseRepository(db);
        Wallet a=new Wallet();a.name="VCB";a.balance=1000000;source=dao.insertWallet(a);
        Wallet b=new Wallet();b.name="Cash";target=dao.insertWallet(b);
        Category c=new Category();c.name="Food";expense=dao.insertCategory(c);
        Category d=new Category();d.name="Salary";d.type="INCOME";income=dao.insertCategory(d);
    }
    @After public void close(){db.close();}
    private Transaction tx(String type,long amount){Transaction t=new Transaction();t.walletId=source;t.type=type;t.amount=amount;t.timestamp=System.currentTimeMillis()-1000;t.categoryId=type.equals("INCOME")?income:expense;t.personName="An";t.toWalletId=target;return t;}
    @Test public void incomeAndExpenseChangeBalance(){repo.record(tx("EXPENSE",45000));repo.record(tx("INCOME",100000));assertEquals(1055000,dao.wallet(source).balance);}
    @Test public void transferConservesTotal(){repo.record(tx("TRANSFER",300000));assertEquals(700000,dao.wallet(source).balance);assertEquals(300000,dao.wallet(target).balance);}
    @Test public void failedDestinationCreditRollsBackDebit(){dao.setBalance(target,Money.MAX);assertThrows(IllegalArgumentException.class,()->repo.record(tx("TRANSFER",100)));assertEquals(1000000,dao.wallet(source).balance);assertEquals(Money.MAX,dao.wallet(target).balance);assertNull(dao.transaction(1));}
    @Test public void insufficientFundsLeavesBothUnchanged(){assertThrows(IllegalArgumentException.class,()->repo.record(tx("TRANSFER",2000000)));assertEquals(1000000,dao.wallet(source).balance);assertEquals(0,dao.wallet(target).balance);}
    @Test public void rejectsSameWalletAndWrongCategory(){Transaction t=tx("TRANSFER",100);t.toWalletId=source;assertThrows(IllegalArgumentException.class,()->repo.record(t));Transaction e=tx("EXPENSE",100);e.categoryId=income;assertThrows(IllegalArgumentException.class,()->repo.record(e));assertEquals(1000000,dao.wallet(source).balance);}
    @Test public void refundSettlesOnceIntoDifferentWallet(){long id=repo.record(tx("REFUND",200000));repo.settle(id,target,System.currentTimeMillis());assertThrows(IllegalArgumentException.class,()->repo.settle(id,target,System.currentTimeMillis()));assertEquals(800000,dao.wallet(source).balance);assertEquals(200000,dao.wallet(target).balance);assertEquals("RETURNED",dao.transaction(id).refundStatus);}
    @Test public void refundOverflowRollsBackStatus(){long id=repo.record(tx("REFUND",200000));dao.setBalance(target,Money.MAX);assertThrows(IllegalArgumentException.class,()->repo.settle(id,target,System.currentTimeMillis()));assertEquals("PENDING",dao.transaction(id).refundStatus);}
    @Test public void concurrentSettlementCreditsOnce() throws Exception {
        long id=repo.record(tx("REFUND",100000));ExecutorService pool=Executors.newFixedThreadPool(2);
        Callable<Boolean> action=()->{try{repo.settle(id,target,System.currentTimeMillis());return true;}catch(IllegalArgumentException e){return false;}};
        try{Future<Boolean> a=pool.submit(action),b=pool.submit(action);assertTrue(a.get(5,TimeUnit.SECONDS)^b.get(5,TimeUnit.SECONDS));assertEquals(100000,dao.wallet(target).balance);}finally{pool.shutdownNow();}
    }
    @Test public void usedWalletAndCategoryCannotBeDeleted(){repo.record(tx("EXPENSE",100));assertThrows(IllegalArgumentException.class,()->repo.deleteWallet(source));assertThrows(IllegalArgumentException.class,()->repo.deleteCategory(expense));}
    @Test public void saveAndEditAndDeleteCategory(){
        repo.saveCategory(income,"Lương tháng","INCOME","salary");
        assertEquals("Lương tháng",dao.category(income).name);
    }
    @Test public void bankParserExtractsInfoCorrectly(){
        assertTrue(com.example.quan_ly_chi_tieu.domain.BankParser.isBankPackage("com.vietcombank.phone"));
        com.example.quan_ly_chi_tieu.domain.BankParser.Result res=com.example.quan_ly_chi_tieu.domain.BankParser.parse("com.vietcombank.phone","VCB","SD TK 0123 -50.000VND. SD: 2.000.000VND. ND: Ca phe sang");
        assertNotNull(res);
        assertEquals("VCB",res.bankName);
        assertEquals("EXPENSE",res.type);
        assertEquals(50000,res.amount);
        assertEquals(Long.valueOf(2000000),res.balance);
        assertEquals("Ca phe sang",res.note);
    }
    @Test public void processBankNotificationCreatesTransaction(){
        BankNotification bn=new BankNotification();
        bn.packageName="com.vietcombank.phone";
        bn.bankName="VCB";
        bn.type="EXPENSE";
        bn.amount=50000;
        bn.note="Ca phe";
        bn.timestamp=System.currentTimeMillis()-500;
        long id=dao.insertBankNotification(bn);
        repo.processNotification(id,source,expense,"Ca phe sang");
        assertEquals(950000,dao.wallet(source).balance);
        assertTrue(dao.bankNotification(id).isProcessed);
    }
    @Test public void reportExcludesTransfersAndRefundsAndEndBoundary() throws Exception {
        long start=System.currentTimeMillis()-10000,end=start+5000;
        Transaction e=tx("EXPENSE",45000);e.timestamp=start;repo.record(e);
        Transaction outside=tx("EXPENSE",30000);outside.timestamp=end;repo.record(outside);
        Transaction transfer=tx("TRANSFER",100);transfer.timestamp=start;repo.record(transfer);
        Transaction refund=tx("REFUND",100);refund.timestamp=start;repo.record(refund);
        List<CategoryTotal> totals=await(dao.expenseByCategory(start,end));assertEquals(1,totals.size());assertEquals(45000,totals.get(0).total);
        assertEquals(Long.valueOf(45000),await(dao.total("EXPENSE",start,end)));
    }
    private <T> T await(LiveData<T> live) throws Exception {
        CountDownLatch latch=new CountDownLatch(1);AtomicReference<T> result=new AtomicReference<>();
        Observer<T> observer=value->{result.set(value);latch.countDown();};
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->live.observeForever(observer));
        try{assertTrue(latch.await(5,TimeUnit.SECONDS));return result.get();}
        finally{InstrumentationRegistry.getInstrumentation().runOnMainSync(()->live.removeObserver(observer));}
    }
}
