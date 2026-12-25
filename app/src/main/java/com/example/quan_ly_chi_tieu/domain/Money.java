package com.example.quan_ly_chi_tieu.domain;
import java.text.NumberFormat;
import java.util.Locale;
public final class Money {
    public static final long MAX=9_000_000_000_000L;
    private Money() {}
    public static long parse(String value,boolean allowZero) {
        if(value==null||value.trim().isEmpty()) throw new IllegalArgumentException("Vui lòng nhập số tiền.");
        String clean=value.replaceAll("[.,\\s]","").trim();
        if(!clean.matches("[0-9]{1,13}")) throw new IllegalArgumentException("Nhập số tiền hợp lệ (ví dụ: 50.000 hoặc 100.000.000).");
        try{
            long amount=Long.parseLong(clean); check(amount,allowZero); return amount;
        }catch(NumberFormatException e){
            throw new IllegalArgumentException("Số tiền vượt quá giới hạn cho phép.");
        }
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
    public static String formatInput(String raw) {
        if(raw==null||raw.trim().isEmpty()) return "";
        String clean=raw.replaceAll("[^0-9]","");
        if(clean.isEmpty()) return "";
        try{
            long val=Long.parseLong(clean);
            return NumberFormat.getIntegerInstance(new Locale("vi","VN")).format(val)+" ₫";
        }catch(Exception e){return raw;}
    }
}
