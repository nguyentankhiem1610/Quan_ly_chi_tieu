package com.example.quan_ly_chi_tieu;
import com.example.quan_ly_chi_tieu.domain.Money;
import org.junit.Test;
import static org.junit.Assert.*;
public class MoneyTest {
    @Test public void parsesExactDong(){
        assertEquals(45000,Money.parse("45000",false));
        assertEquals(45000,Money.parse("45.000",false));
        assertEquals(100000000,Money.parse("100.000.000",false));
        assertEquals(100000000,Money.parse("100,000,000",false));
        assertEquals(0,Money.parse("0",true));
    }
    @Test public void rejectsInvalidAmounts(){for(String text:new String[]{"0","-1","abc","9000000000001","999999999999999999999"})assertThrows(IllegalArgumentException.class,()->Money.parse(text,false));}
    @Test public void insufficientBalanceDoesNotBecomeNegative(){assertThrows(IllegalArgumentException.class,()->Money.change(100,101*-1));}
    @Test public void preventsBalanceOverflow(){assertThrows(IllegalArgumentException.class,()->Money.change(Money.MAX,1));}
}
