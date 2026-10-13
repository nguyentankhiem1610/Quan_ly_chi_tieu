package com.example.quan_ly_chi_tieu.data;
import androidx.annotation.NonNull;
import androidx.room.*;
@Entity(tableName="categories")
public class Category {
    @PrimaryKey(autoGenerate=true) public long id;
    @NonNull public String name="";
    @NonNull public String type="EXPENSE";
    @NonNull public String iconName="category";
    public boolean isDefault;
    @Override @NonNull public String toString() { return name; }
}
