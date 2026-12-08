package com.zly.business;

import com.zly.common.ApiException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.Set;

public final class BusinessRules {
    private BusinessRules() {}
    public static final BigDecimal ZERO = new BigDecimal("0.00");
    public static final BigDecimal HUNDRED = new BigDecimal("100");
    public static final ZoneId LIMA = ZoneId.of("America/Lima");
    public static ApiException bad(String message) { return new ApiException(HttpStatus.BAD_REQUEST,"INVALID_OPERATION",message); }
    public static ApiException conflict(String message) { return new ApiException(HttpStatus.CONFLICT,"OPERATION_CONFLICT",message); }
    public static ApiException missing(String message) { return new ApiException(HttpStatus.NOT_FOUND,"NOT_FOUND",message); }
    public static ApiException denied() { return new ApiException(HttpStatus.FORBIDDEN,"FORBIDDEN","No tienes permiso para realizar esta operación."); }
    public static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    public static String required(String value, int max, String label) {
        String v=clean(value); if(v==null||v.length()>max) throw bad(label+" es obligatorio (máximo "+max+" caracteres)."); return v;
    }
    public static String optional(String value, int max) { String v=clean(value); if(v!=null&&v.length()>max) throw bad("Un texto supera el máximo de "+max+" caracteres."); return v; }
    public static BigDecimal money(BigDecimal v) { return v.setScale(2,RoundingMode.HALF_UP); }
    public static BigDecimal amount(BigDecimal v, boolean allowZero) {
        if(v==null || v.signum()<0 || (!allowZero&&v.signum()==0) || v.stripTrailingZeros().scale()>2 || v.compareTo(new BigDecimal("9999999999.99"))>0) throw bad("Importe inválido (máximo dos decimales)."); return money(v);
    }
    public static BigDecimal quantity(BigDecimal q, String unit, boolean allowZero) {
        if(q==null || q.signum()<0 || (!allowZero&&q.signum()==0) || q.stripTrailingZeros().scale()>3 || q.compareTo(new BigDecimal("100000000"))>0) throw bad("Cantidad inválida (máximo tres decimales).");
        if(!Set.of("Metro","Kilogramo","Litro").contains(unit==null?"Unidad":unit) && q.stripTrailingZeros().scale()>0) throw bad("Esta unidad de medida requiere cantidades enteras.");
        return q.setScale(3);
    }
    public static BigDecimal pct(BigDecimal value) { if(value==null)return ZERO; BigDecimal v=amount(value,true); if(v.compareTo(new BigDecimal("99"))>0)throw bad("El descuento debe estar entre 0 y 99%.");return v; }
    public static BigDecimal effectiveDiscount(BigDecimal line,BigDecimal general) { return HUNDRED.subtract(HUNDRED.subtract(pct(line)).multiply(HUNDRED.subtract(pct(general))).divide(HUNDRED)); }
    public static BigDecimal lineDiscount(BigDecimal gross, BigDecimal line, BigDecimal general) { return money(gross.multiply(effectiveDiscount(line,general)).divide(HUNDRED)); }
    public static BigDecimal refund(BigDecimal subtotal,BigDecimal sold,BigDecimal priorQuantity,BigDecimal newQuantity,BigDecimal priorAmount) {
        return money(subtotal.multiply(priorQuantity.add(newQuantity)).divide(sold, 12,RoundingMode.HALF_UP)).subtract(priorAmount);
    }
    public static void document(String type,String number) {
        if(type==null&&clean(number)==null)return;
        if(type==null||number==null||!(type.equals("DNI")&&number.matches("[0-9]{8}")||type.equals("RUC")&&number.matches("[0-9]{11}")))throw bad("Ingresa un DNI de 8 dígitos o RUC de 11 dígitos.");
    }
    public static String hashText(String text){try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
    public static BigDecimal decimal(Object value) { return value==null?ZERO:new BigDecimal(value.toString()); }
    public static long id(Object value) { return ((Number)value).longValue(); }
}
