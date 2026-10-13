package com.example.quan_ly_chi_tieu.data;
import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.*;
import androidx.sqlite.db.SupportSQLiteDatabase;
@Database(entities={Wallet.class,Category.class,Transaction.class,QuickTemplate.class},version=1,exportSchema=true)
public abstract class AppDatabase extends RoomDatabase {
    public abstract ExpenseDao dao();
    private static volatile AppDatabase instance;
    public static AppDatabase get(Context context) {
        if(instance==null) synchronized(AppDatabase.class) {
            if(instance==null) instance=Room.databaseBuilder(context.getApplicationContext(),AppDatabase.class,"expenses.db").addCallback(DEFAULTS).build();
        }
        return instance;
    }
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
