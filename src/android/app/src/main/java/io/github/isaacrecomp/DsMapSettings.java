package io.github.isaacrecomp;
/** Independent map appearance wire; default is hybrid on black. */
final class DsMapSettings {
    static int pack(int size,int background){return size>=0&&size<=2&&background>=0&&background<=2?size|(background<<2):0;}
    static boolean valid(int p){return p>=0&&p<=10&&(p&3)!=3;}
    static int size(int p){return valid(p)?p&3:0;}
    static int background(int p){return valid(p)?p>>2:0;}
}
