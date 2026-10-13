package com.example.quan_ly_chi_tieu.domain;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
public final class Period {
    public final LocalDate first,last;
    public final long start,end;
    public Period(LocalDate selected,int mode,ZoneId zone){
        first=mode==0?selected:mode==1?selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)):selected.withDayOfMonth(1);
        last=mode==0?first.plusDays(1):mode==1?first.plusWeeks(1):first.plusMonths(1);
        start=first.atStartOfDay(zone).toInstant().toEpochMilli();
        end=last.atStartOfDay(zone).toInstant().toEpochMilli();
    }
}
