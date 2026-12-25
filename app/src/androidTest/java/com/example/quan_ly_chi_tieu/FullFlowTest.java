package com.example.quan_ly_chi_tieu;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.quan_ly_chi_tieu.data.*;
import com.example.quan_ly_chi_tieu.domain.BankParser;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.List;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class FullFlowTest {
    private AppDatabase db;
    private RoomExpenseRepository repo;
    private ExpenseDao dao;

    @Before
    public void setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class).build();
        dao = db.dao();
        repo = new RoomExpenseRepository(db);
    }

    @After
    public void close() {
        db.close();
    }

    @Test
    public void testWalletFullLifecycle() {
        repo.saveWallet(0, "Ví VCB", "BANK", 2000000);
        repo.saveWallet(0, "Tiền mặt", "CASH", 500000);
        
        List<Wallet> wallets = dao.getWalletsSync();
        assertEquals(2, wallets.size());
        
        Wallet vcb = wallets.get(0);
        Wallet cash = wallets.get(1);
        assertEquals(2000000, vcb.balance);
        assertEquals(500000, cash.balance);

        repo.saveWallet(vcb.id, "Ví VCB Chính", "BANK", 0);
        assertEquals("Ví VCB Chính", dao.wallet(vcb.id).name);

        repo.saveWallet(0, "Túi phụ", "OTHER", 0);
        List<Wallet> updatedWallets = dao.getWalletsSync();
        Wallet extra = updatedWallets.get(2);
        assertEquals(0, extra.balance);

        repo.deleteWallet(extra.id);
        assertNull(dao.wallet(extra.id));

        assertThrows(IllegalArgumentException.class, () -> repo.deleteWallet(cash.id));
    }

    @Test
    public void testCategoryFullLifecycle() {
        repo.saveCategory(0, "Ăn sáng", "EXPENSE", "restaurant");
        repo.saveCategory(0, "Thưởng dự án", "INCOME", "gift");

        repo.saveWallet(0, "Ví Test", "BANK", 1000000);
        long walletId = dao.getWalletsSync().get(0).id;

        long catExpId = dao.insertCategory(new Category() {{
            name = "Ăn tối";
            type = "EXPENSE";
            iconName = "restaurant";
        }});

        repo.saveCategory(catExpId, "Ăn tối sang trọng", "EXPENSE", "restaurant");
        assertEquals("Ăn tối sang trọng", dao.category(catExpId).name);

        repo.saveCategory(catExpId, "Ăn tối sang trọng", "INCOME", "restaurant");
        assertEquals("INCOME", dao.category(catExpId).type);

        Transaction t = new Transaction();
        t.walletId = walletId;
        t.type = "INCOME";
        t.amount = 100000;
        t.categoryId = catExpId;
        t.timestamp = System.currentTimeMillis();
        repo.record(t);

        assertThrows(IllegalArgumentException.class, () -> repo.saveCategory(catExpId, "Ăn tối sang trọng", "EXPENSE", "restaurant"));
        assertThrows(IllegalArgumentException.class, () -> repo.deleteCategory(catExpId));
    }

    @Test
    public void testTransactionFullFlowAndValidations() {
        repo.saveWallet(0, "Ví VCB", "BANK", 1000000);
        repo.saveWallet(0, "Momo", "OTHER", 200000);
        List<Wallet> wallets = dao.getWalletsSync();
        long vcbId = wallets.get(0).id;
        long momoId = wallets.get(1).id;

        long expCatId = dao.insertCategory(new Category() {{ name = "Mua sắm"; type = "EXPENSE"; }});
        long incCatId = dao.insertCategory(new Category() {{ name = "Lương"; type = "INCOME"; }});

        Transaction inc = new Transaction();
        inc.walletId = vcbId;
        inc.type = "INCOME";
        inc.amount = 500000;
        inc.categoryId = incCatId;
        inc.timestamp = System.currentTimeMillis();
        repo.record(inc);
        assertEquals(1500000, dao.wallet(vcbId).balance);

        Transaction exp = new Transaction();
        exp.walletId = vcbId;
        exp.type = "EXPENSE";
        exp.amount = 300000;
        exp.categoryId = expCatId;
        exp.timestamp = System.currentTimeMillis();
        repo.record(exp);
        assertEquals(1200000, dao.wallet(vcbId).balance);

        Transaction trf = new Transaction();
        trf.walletId = vcbId;
        trf.toWalletId = momoId;
        trf.type = "TRANSFER";
        trf.amount = 200000;
        trf.timestamp = System.currentTimeMillis();
        repo.record(trf);
        assertEquals(1000000, dao.wallet(vcbId).balance);
        assertEquals(400000, dao.wallet(momoId).balance);

        Transaction ref = new Transaction();
        ref.walletId = vcbId;
        ref.type = "REFUND";
        ref.amount = 100000;
        ref.personName = "Nguyễn Văn A";
        ref.timestamp = System.currentTimeMillis();
        long refId = repo.record(ref);

        assertEquals(900000, dao.wallet(vcbId).balance);
        assertEquals("PENDING", dao.transaction(refId).refundStatus);

        repo.settle(refId, momoId, System.currentTimeMillis());
        assertEquals(500000, dao.wallet(momoId).balance);
        assertEquals("RETURNED", dao.transaction(refId).refundStatus);

        assertThrows(IllegalArgumentException.class, () -> repo.settle(refId, momoId, System.currentTimeMillis()));
    }

    @Test
    public void testBankNotificationRegexAndProcessing() {
        assertTrue(BankParser.isBankPackage("com.vietcombank.phone"));
        assertTrue(BankParser.isBankPackage("com.mbmobile"));
        assertTrue(BankParser.isBankPackage("com.mservice.momopay"));
        assertFalse(BankParser.isBankPackage("com.facebook.katana"));

        BankParser.Result vcbExp = BankParser.parse("com.vietcombank.phone", "VCB", "SD TK 0123 -150.000VND vao 25/12. SD: 1.850.000VND. ND: Thanh toan sieu thi");
        assertNotNull(vcbExp);
        assertEquals("VCB", vcbExp.bankName);
        assertEquals("EXPENSE", vcbExp.type);
        assertEquals(150000, vcbExp.amount);
        assertEquals(Long.valueOf(1850000), vcbExp.balance);
        assertEquals("Thanh toan sieu thi", vcbExp.note);

        BankParser.Result mbInc = BankParser.parse("com.mbmobile", "MB Bank", "TK 9999 GD: +2.000.000VND SD: 5.000.000VND ND: Thu luong thang 12");
        assertNotNull(mbInc);
        assertEquals("MB Bank", mbInc.bankName);
        assertEquals("INCOME", mbInc.type);
        assertEquals(2000000, mbInc.amount);
        assertEquals(Long.valueOf(5000000), mbInc.balance);
        assertEquals("Thu luong thang 12", mbInc.note);

        repo.saveWallet(0, "VCB", "BANK", 2000000);
        long walletId = dao.getWalletsSync().get(0).id;
        long catId = dao.insertCategory(new Category() {{ name = "Ăn uống"; type = "EXPENSE"; }});

        BankNotification bn = new BankNotification();
        bn.packageName = "com.vietcombank.phone";
        bn.bankName = "VCB";
        bn.type = "EXPENSE";
        bn.amount = 50000;
        bn.balance = 1950000L;
        bn.note = "Cà phê";
        bn.timestamp = System.currentTimeMillis();
        long bnId = dao.insertBankNotification(bn);

        repo.processNotification(bnId, walletId, catId, "Cà phê sáng");

        BankNotification processedBn = dao.bankNotification(bnId);
        assertTrue(processedBn.isProcessed);
        assertEquals(1950000, dao.wallet(walletId).balance);

        dao.deleteNotification(bnId);
        assertNull(dao.bankNotification(bnId));
    }

    @Test
    public void testSavingsAndZeroAmountNotificationIgnored() {
        // Thông báo GD: 0đ SD: 50.000.000đ
        BankParser.Result zeroResult = BankParser.parse("com.vietcombank.phone", "VCB", "GD: 0đ. SD: 50.000.000đ. ND: Thong bao cap nhat");
        assertNull(zeroResult);

        // Thông báo Sổ tiết kiệm
        BankParser.Result savingsResult = BankParser.parse("com.mbmobile", "MB Bank", "Tài khoản sổ tiết kiệm 100.000.000VND SD: 100.000.000VND");
        assertNull(savingsResult);
    }

    @Test
    public void testQuickTemplateFlow() {
        long catId = dao.insertCategory(new Category() {{ name = "Cà phê"; type = "EXPENSE"; }});
        
        QuickTemplate template = new QuickTemplate();
        template.categoryId = catId;
        template.type = "EXPENSE";
        template.title = "Cà phê sáng";
        template.defaultAmount = 45000;
        repo.saveTemplate(template);

        assertThrows(IllegalArgumentException.class, () -> repo.deleteCategory(catId));
    }
}
