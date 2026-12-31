package io.github.isaacrecomp;

/** Version-independent startup settings wire. Zero means inherit the INI. */
final class DsDisplaySettings {
    private DsDisplaySettings() {}
    static final int INHERIT=0, MIRROR=1, SPLIT=2;
    static int defaultMode(boolean thor) { return thor ? SPLIT : INHERIT; }
    static int pack(int mode,int rate) {
        if(mode<0||mode>2||!(rate==0||rate>=5&&rate<=30)) return 0;
        return mode | (rate<<2);
    }
    static boolean valid(int packed) {
        return packed>=0 && packed<=122 && (packed&3)!=3 && pack(packed&3,packed>>>2)==packed;
    }
    static int mode(int packed){return valid(packed)?packed&3:0;}
    static int rate(int packed){return valid(packed)?packed>>>2:0;}
}
