package com.example.quan_ly_chi_tieu.data;
import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.*;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.room.migration.Migration;
@Database(entities={Wallet.class,Category.class,Transaction.class,QuickTemplate.class,BankNotification.class},version=2,exportSchema=true)
public abstract class AppDatabase extends RoomDatabase {
    public abstract ExpenseDao dao();
    private static volatile AppDatabase instance;
    public static AppDatabase get(Context context) {
        if(instance==null) synchronized(AppDatabase.class) {
            if(instance==null) instance=Room.databaseBuilder(context.getApplicationContext(),AppDatabase.class,"expenses.db").addMigrations(MIGRATION_1_2).addCallback(DEFAULTS).build();
        }
        return instance;
    }
    public static final Migration MIGRATION_1_2=new Migration(1,2) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `bank_notifications` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `packageName` TEXT NOT NULL, `bankName` TEXT NOT NULL, `type` TEXT NOT NULL, `amount` INTEGER NOT NULL, `balance` INTEGER, `note` TEXT NOT NULL, `rawContent` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `walletId` INTEGER, `isProcessed` INTEGER NOT NULL DEFAULT 0)");
        }
    };
    public static final Callback DEFAULTS=new Callback() {
        @Override public void onCreate(@NonNull SupportSQLiteDatabase db) {
            String[] names={"Ăn uống","Nhà ở & Sinh hoạt","Di chuyển & Phương tiện","Y tế & Sức khỏe","Học tập","Công nghệ & Thiết bị","Giải trí","Mua sắm & Trang phục","Hiếu hỷ & Mối quan hệ","Phí duy trì/Chuyển tiền","Chi phí phát sinh","Lương","Thưởng","Thu nhập khác"};
            String[] icons={"restaurant","home","commute","health","school","computer","movie","shopping","people","bank","more","salary","gift","income"};
            for(int i=0;i<names.length;i++) db.execSQL("INSERT INTO categories(id,name,type,iconName,isDefault) VALUES(?,?,?,?,1)",new Object[]{i+1,names[i],i<11?"EXPENSE":"INCOME",icons[i]});
            db.execSQL("INSERT INTO quick_templates(categoryId,type,title,defaultAmount) VALUES(1,'EXPENSE','Cà phê',45000)");
            db.execSQL("INSERT INTO quick_templates(categoryId,type,title,defaultAmount) VALUES(1,'EXPENSE','Ăn sáng',30000)");
        }
    };
}
