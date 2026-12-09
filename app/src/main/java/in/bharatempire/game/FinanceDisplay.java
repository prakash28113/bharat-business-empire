package in.bharatempire.game;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Presentation only. Legacy simulation rates and save values remain per second.
 * Rules: approved handoff 62:3856 and Home currency component 4:219. */
final class FinanceDisplay {
    private static final BigDecimal LAKH=new BigDecimal("100000");
    private static final BigDecimal CRORE=new BigDecimal("10000000");
    private static final BigDecimal THOUSAND=new BigDecimal("1000");
    /** At or above ₹10^16 grouped crore strings exceed a phone header; use a compact power of ten. */
    private static final BigDecimal COMPACT=new BigDecimal("1e16");
    private FinanceDisplay() {}

    /** Spendable in-game cash, without lakh/crore abbreviations. */
    static String wallet(double value) {
        java.text.NumberFormat f=java.text.NumberFormat.getNumberInstance(java.util.Locale.US);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        f.setRoundingMode(java.math.RoundingMode.DOWN);
        return "₹"+f.format(Double.isFinite(value)?Math.max(0,value):0);
    }
    /** The wallet headline may abbreviate but never round an amount up. */
    static String walletHeadline(double value) {
        if (!Double.isFinite(value) || value <= 0) return "₹0";
        BigDecimal amount=BigDecimal.valueOf(value);
        if (amount.compareTo(LAKH)<0)
            return "₹"+group(decimal(amount.setScale(2,RoundingMode.DOWN)));
        if (amount.compareTo(COMPACT)>=0) {
            int exponent=amount.precision()-amount.scale()-1;
            return "₹"+decimal(amount.movePointLeft(exponent).setScale(2,RoundingMode.DOWN))+"×10^"+exponent;
        }
        boolean crore=amount.compareTo(CRORE)>=0;
        String units=group(decimal(amount.divide(crore?CRORE:LAKH,2,RoundingMode.DOWN)));
        return "₹"+units+(crore?" crore":" lakh");
    }

    static String money(double value) {
        return Economy.finite(value)?format(BigDecimal.valueOf(value)):"—";
    }

    static String perMinute(double perSecond) {
        // Decimal multiplication avoids binary artefacts and intermediate double overflow.
        return Economy.finite(perSecond)?format(BigDecimal.valueOf(perSecond).multiply(BigDecimal.valueOf(60)))+"/min":"—/min";
    }

    private static String format(BigDecimal value) {
        BigDecimal amount=value.abs().setScale(2,RoundingMode.HALF_UP);
        // Simple display: whole rupees from ₹1,000 up (no "₹4,000.01").
        if(amount.compareTo(THOUSAND)>=0&&amount.compareTo(LAKH)<0)amount=amount.setScale(0,RoundingMode.HALF_UP).setScale(2);
        String sign=value.signum()<0&&amount.signum()!=0?"−":"";
        // Compare rounded magnitudes so 99.999999 lakh promotes to 1 crore.
        String result;
        if(amount.compareTo(COMPACT)>=0)return sign+"₹"+compact(amount);
        if(amount.divide(CRORE,2,RoundingMode.HALF_UP).compareTo(THOUSAND)>=0)result=group(decimal(amount.divide(CRORE,2,RoundingMode.HALF_UP)))+" cr";
        else if(amount.compareTo(CRORE)>=0||(amount.compareTo(LAKH)>=0&&amount.divide(LAKH,2,RoundingMode.HALF_UP).compareTo(new BigDecimal("100"))>=0))result=decimal(amount.divide(CRORE,2,RoundingMode.HALF_UP))+" crore";
        else if(amount.compareTo(LAKH)>=0)result=decimal(amount.divide(LAKH,2,RoundingMode.HALF_UP))+" lakh";
        else result=group(decimal(amount));
        return sign+"₹"+result;
    }

    private static String compact(BigDecimal amount) {
        int exponent=amount.precision()-amount.scale()-1;
        BigDecimal mantissa=amount.movePointLeft(exponent).setScale(2,RoundingMode.HALF_UP);
        if(mantissa.compareTo(BigDecimal.TEN)>=0){mantissa=mantissa.movePointLeft(1).setScale(2,RoundingMode.HALF_UP);exponent++;}
        return decimal(mantissa)+"×10^"+exponent;
    }

    private static String decimal(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static String group(String value) {
        int dot=value.indexOf('.');
        String integer=dot<0?value:value.substring(0,dot),fraction=dot<0?"":value.substring(dot);
        if(integer.length()<=3)return integer+fraction;
        StringBuilder grouped=new StringBuilder();
        int head=integer.length()-3;
        for(int i=0;i<head;i++){
            grouped.append(integer.charAt(i));
            if((head-i-1)%2==0)grouped.append(',');
        }
        return grouped.append(integer.substring(head)).append(fraction).toString();
    }
}

