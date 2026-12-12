package org.delcom.ifs25034springboot.domain;

import java.util.Locale;

/** Format uang acuan modul: Rp 1,000,000.00 (pemisah ribuan koma, dua digit desimal). */
public final class Rupiah {
    private Rupiah() {
    }

    public static String format(long amount) {
        return String.format(Locale.US, "Rp %,.2f", (double) amount);
    }
}
