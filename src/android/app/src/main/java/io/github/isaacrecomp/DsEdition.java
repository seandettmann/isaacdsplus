package io.github.isaacrecomp;

/** Only known Windows depots. A catalog entry is not proof of ownership. */
enum DsEdition {
    ORIGINAL(113201, "0", "Original", "og"),
    WRATH(113204, "113204", "Wrath of the Lamb", "wotl"),
    ETERNAL(368010, "368010", "Eternal Edition", "eternal");

    final int depot;
    final String dlc, title, tag;

    DsEdition(int depot, String dlc, String title, String tag) {
        this.depot = depot;
        this.dlc = dlc;
        this.title = title;
        this.tag = tag;
    }

    static DsEdition match(int id, String dlc) {
        for (DsEdition edition : values())
            if (edition.depot == id && edition.dlc.equals(dlc == null || dlc.isEmpty() ? "0" : dlc))
                return edition;
        return null;
    }
}
