package com.example.quan_ly_chi_tieu;
import com.example.quan_ly_chi_tieu.domain.Period;
import org.junit.Test;
import java.time.*;
import static org.junit.Assert.*;
public class PeriodTest {
    @Test public void weekStartsMondayAcrossYear(){Period p=new Period(LocalDate.of(2026,1,1),1,ZoneId.of("Asia/Ho_Chi_Minh"));assertEquals(LocalDate.of(2025,12,29),p.first);assertEquals(LocalDate.of(2026,1,5),p.last);}
    @Test public void leapMonthUsesExclusiveEnd(){Period p=new Period(LocalDate.of(2024,2,15),2,ZoneId.of("Asia/Ho_Chi_Minh"));assertEquals(29,Duration.ofMillis(p.end-p.start).toDays());}
    @Test public void dayHandlesDst(){Period p=new Period(LocalDate.of(2026,3,8),0,ZoneId.of("America/New_York"));assertEquals(23,Duration.ofMillis(p.end-p.start).toHours());}
}
