package com.nadir.agent;

/** كل ألوان الواجهة في مكان واحد — هوية داكنة جديدة: بنفسجي + تيل */
final class Theme {
    private Theme() { }

    static final int BG        = 0xFF06070C;
    static final int BG2       = 0xFF0B0E18;
    static final int SURF      = 0xFF10121C;
    static final int SURF2     = 0xFF171A28;
    static final int SURF3     = 0xFF1E2233;
    static final int TEXT      = 0xFFEDEFF7;
    static final int TEXT2     = 0xFFC3C8D8;
    static final int MUTED     = 0xFF868DA4;
    static final int ACCENT    = 0xFF7C5CFF;
    static final int ACCENT_D  = 0xFF5B3FE0;
    static final int CYAN      = 0xFF22D3EE;
    static final int OK        = 0xFF2BD97C;
    static final int WARN      = 0xFFFFB020;
    static final int ERR       = 0xFFFF5C7A;
    static final int STROKE    = 0x1AFFFFFF;
    static final int STROKE2   = 0x33FFFFFF;
    static final int USER_A    = 0xFF7C5CFF;
    static final int USER_B    = 0xFF4E8BFF;

    static int accent = ACCENT;

    /** خيارات لون التمييز في الإعدادات */
    static final String[] ACCENT_NAMES = {"بنفسجي", "تيل", "أزرق", "أخضر", "وردي"};
    static final int[] ACCENTS = {0xFF7C5CFF, 0xFF14C8B4, 0xFF3B82F6, 0xFF2BD97C, 0xFFF0518B};

    static int accent2() {
        return 0xFF22D3EE;
    }

    static int withAlpha(int color, float a) {
        int al = Math.round(255 * Math.max(0f, Math.min(1f, a)));
        return (color & 0x00FFFFFF) | (al << 24);
    }
}
