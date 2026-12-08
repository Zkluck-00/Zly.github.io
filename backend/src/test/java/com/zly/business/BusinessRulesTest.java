package com.zly.business;
import com.zly.common.ApiException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BusinessRulesTest {
  static BigDecimal d(String s){return new BigDecimal(s);}
  static void eq(String expected,BigDecimal actual){assertEquals(0,d(expected).compareTo(actual));}
  @Test void discounts(){eq("14.5",BusinessRules.effectiveDiscount(d("10"),d("5")));eq("0.75",BusinessRules.lineDiscount(d("15"),d("0"),d("5")));eq("0.63",BusinessRules.lineDiscount(d("12.50"),d("0"),d("5")));assertThrows(ApiException.class,()->BusinessRules.pct(d("100")));}
  @Test void fractionalUnits(){eq("1.25",BusinessRules.quantity(d("1.250"),"Metro",false));assertThrows(ApiException.class,()->BusinessRules.quantity(d("1.25"),"Unidad",false));assertThrows(ApiException.class,()->BusinessRules.quantity(d("1.2501"),"Metro",false));assertThrows(ApiException.class,()->BusinessRules.quantity(d("-1"),"Metro",false));}
  @Test void refundRounding(){eq("3.33",BusinessRules.refund(d("10"),d("3"),d("0"),d("1"),d("0")));eq("3.34",BusinessRules.refund(d("10"),d("3"),d("1"),d("1"),d("3.33")));eq("3.33",BusinessRules.refund(d("10"),d("3"),d("2"),d("1"),d("6.67")));}
  @Test void documents(){assertDoesNotThrow(()->BusinessRules.document("DNI","12345678"));assertDoesNotThrow(()->BusinessRules.document("RUC","12345678901"));assertThrows(ApiException.class,()->BusinessRules.document("DNI","1234567"));}
  @Test void amounts(){assertThrows(ApiException.class,()->BusinessRules.amount(d("0.001"),true));assertThrows(ApiException.class,()->BusinessRules.amount(d("-10"),true));eq("12.50",BusinessRules.amount(d("12.5"),false));}
  @Test void requestHash(){assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",BusinessRules.hashText("abc"));}
}
