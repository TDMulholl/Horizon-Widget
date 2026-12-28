package ca.horizon.widget;

/** Colours taken from the two wallpapers, so that the drawing belongs to what is behind it. */
final class Palette {
    int darkInk, lightInk, cloudTop, cloudUnder, night, storm, sunHigh, sunLow, moon, rainDark, rainLight, snowDark, snowLight;
    int land, landRim, landDeep, landDark, far, near, tree;
    int neonWarm, neonCool, neonCloud, neonDeep, neonFloor, neonFloorDeep;
    int[] neonSun;

    /** Cover screen: the Argonath. Pale mist, olive stone, river green. */
    private static final Palette MIST = new Palette();
    /** Inner screen: the Enterprise-D. Deep space, planet blue, nebula orange and teal, engine pink. */
    private static final Palette SPACE = new Palette();

    static {
        Palette m = MIST;
        m.darkInk = 0xFF2D2A15; m.lightInk = 0xFFF7F6EA;
        m.cloudTop = 0xFFE9EBE6; m.cloudUnder = 0xFF949C93; m.night = 0xFF4B5350; m.storm = 0xFF434B43;
        m.sunHigh = 0xFFE9B949; m.sunLow = 0xFFDB7A35; m.moon = 0xFFF4F0DC;
        m.rainDark = 0xFF45706B; m.rainLight = 0xFFB9D6CF; m.snowDark = 0xFF76908C; m.snowLight = 0xFFFFFFFF;
        m.land = 0xFF677C5F; m.landRim = 0xFF91A88A; m.landDeep = 0xFF4C5B40; m.landDark = 0xFF2F3A24;
        m.far = 0xFF7C7552; m.near = 0xFF2D2A15; m.tree = 0xFF43512F;
        m.neonWarm = 0xFFD8508F; m.neonCool = 0xFF6CC2B0; m.neonCloud = 0xFF75588F; m.neonDeep = 0xFF3A2C50; m.neonFloor = 0xFF47304F; m.neonFloorDeep = 0xFF1F1A2A;
        m.neonSun = new int[] {0xFFF6DC8A, 0xFFDE9440, 0xFFCB4778};
        Palette s = SPACE;
        s.darkInk = 0xFF191F35; s.lightInk = 0xFFD3E6EC;
        s.cloudTop = 0xFFC3D2DA; s.cloudUnder = 0xFF647D8E; s.night = 0xFF283A4C; s.storm = 0xFF252537;
        s.sunHigh = 0xFFFFC988; s.sunLow = 0xFFE8694F; s.moon = 0xFFD9DEE1;
        s.rainDark = 0xFF025DD4; s.rainLight = 0xFF78D2D6; s.snowDark = 0xFF4373B8; s.snowLight = 0xFFE4F3F6;
        s.land = 0xFF415366; s.landRim = 0xFF95ADB9; s.landDeep = 0xFF202F3E; s.landDark = 0xFF0A0D14;
        s.far = 0xFF5D5A70; s.near = 0xFF8C879C; s.tree = 0xFF2C4457;
        s.neonWarm = 0xFFF960B5; s.neonCool = 0xFF8FE6F6; s.neonCloud = 0xFF553A7C; s.neonDeep = 0xFF191F35; s.neonFloor = 0xFF43204F; s.neonFloorDeep = 0xFF0E1222;
        s.neonSun = new int[] {0xFFFFDFA0, 0xFFF08A5E, 0xFFDE4F7F};
    }

    static Palette of(boolean inner) { return inner ? SPACE : MIST; }
}
