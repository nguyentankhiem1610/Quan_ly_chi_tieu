package com.example.quan_ly_chi_tieu.domain;
import java.text.NumberFormat;
import java.util.Locale;
public final class Money {
    public static final long MAX=9_000_000_000_000L;
    private Money() {}
    public static long parse(String value,boolean allowZero) {
        if(!value.trim().matches("[0-9]{1,13}")) throw new IllegalArgumentException("Nhập số đồng nguyên, không dùng dấu chấm/phẩy.");
        long amount=Long.parseLong(value.trim()); check(amount,allowZero); return amount;
    }
    public static void check(long amount,boolean allowZero) {
        if(amount<(allowZero?0:1)||amount>MAX) throw new IllegalArgumentException("Số tiền phải "+(allowZero?"từ 0":"lớn hơn 0")+" và không quá 9.000 tỷ đồng.");
    }
    public static long change(long balance,long delta) {
        long next=Math.addExact(balance,delta);
        if(next<0) throw new IllegalArgumentException("Túi nguồn không đủ số dư.");
        check(next,true); return next;
    }
    public static String format(long amount) {return NumberFormat.getIntegerInstance(new Locale("vi","VN")).format(amount)+" ₫";}
}
