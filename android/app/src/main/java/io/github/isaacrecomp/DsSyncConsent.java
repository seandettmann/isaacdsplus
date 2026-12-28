package io.github.isaacrecomp;

/** Preselection grants no permission. Only a confirmed, remembered, new
 * Steam setup can produce an enrollment. Existing preferences stay explicit. */
final class DsSyncConsent {
    final boolean saves,awards,confirmed;
    private final boolean fresh;
    private DsSyncConsent(boolean fresh,boolean saves,boolean awards,boolean confirmed){
        this.fresh=fresh;
        this.saves=saves;
        this.awards=awards;
        this.confirmed=confirmed;
    }
    static DsSyncConsent initial(boolean freshSteamSetup,boolean saves,boolean awards){
        return new DsSyncConsent(freshSteamSetup,freshSteamSetup || saves,freshSteamSetup || awards,false);
    }
    DsSyncConsent confirm(boolean remember,boolean syncSaves,boolean syncAwards){
        if(!fresh || confirmed || !remember)throw new IllegalStateException("No new Steam enrollment");
        return new DsSyncConsent(true,syncSaves,syncAwards,true);
    }
}
