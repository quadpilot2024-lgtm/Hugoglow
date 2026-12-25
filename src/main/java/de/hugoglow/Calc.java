package de.hugoglow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class Calc {
    /** Versteht 1500, 1.500, 1,5 sowie 2k, 1,5m, 1b. Ungültig oder negativ = null. */
    public static BigDecimal parse(String text) {
        String s = text.trim().toLowerCase(Locale.ROOT).replace(" ", "");
        int zeros = 0;
        if (s.endsWith("k")) zeros = 3;
        else if (s.endsWith("m")) zeros = 6;
        else if (s.endsWith("b")) zeros = 9;
        if (zeros > 0) s = s.substring(0, s.length() - 1);
        if (s.contains(",")) s = s.replace(".", "").replace(',', '.');
        else if (s.matches("[1-9]\\d{0,2}(\\.\\d{3})+") && zeros == 0) s = s.replace(".", "");
        if (!s.matches("\\d{1,12}(\\.\\d{1,6})?")) return null;
        return new BigDecimal(s).scaleByPowerOfTen(zeros);
    }

    public static String format(BigDecimal value) {
        DecimalFormat f = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.GERMANY));
        f.setRoundingMode(RoundingMode.HALF_UP);
        return f.format(value);
    }

    public static String stacks(long items, int stackSize) {
        long shulker = 27L * stackSize;
        return items / shulker + " Shulker, " + items % shulker / stackSize + " Stacks, " + items % stackSize + " Items";
    }
}
