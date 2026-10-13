package com.example.quan_ly_chi_tieu.data;
import androidx.annotation.NonNull;
import androidx.room.*;
@Entity(tableName="quick_templates",foreignKeys=@ForeignKey(entity=Category.class,parentColumns="id",childColumns="categoryId",onDelete=ForeignKey.RESTRICT),indices=@Index("categoryId"))
public class QuickTemplate {
    @PrimaryKey(autoGenerate=true) public long id;
    public long categoryId;
    @NonNull public String type="EXPENSE";
    @NonNull public String title="";
    public long defaultAmount;
    @Override @NonNull public String toString() { return title; }
}
