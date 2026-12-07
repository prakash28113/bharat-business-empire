package in.bharatempire.game;

/** Read-only projection from Mumbai's committed QA district into the city's travel rollup. */
final class MumbaiTravelProgress {
    private MumbaiTravelProgress() {}

    static CityTravelState sync(CityTravelState.Store store,String committedMumbai,long now) {
        String expected=store.read();
        CityTravelState old=expected==null?CityTravelState.start(now):CityTravelState.decode(expected);
        if(old==null)return null;
        MumbaiDistrict m=committedMumbai==null?null:MumbaiDistrict.read(committedMumbai);
        if(committedMumbai!=null&&m==null)return null; // A malformed saved district cannot unlock travel.
        int opened=0,prestige=0;
        if(m!=null)for(MumbaiDistrict.Shop shop:m.shops){
            if(shop.level>0)opened++;
            if(shop.level==10)prestige++;
        }
        if(old.active!=CityTravelState.City.MUMBAI){
            // While away the city uses its last settled rollup. Fail closed on missing/invalid authority.
            return prestige==CityTravelState.SHOPS_PER_CITY?old:null;
        }
        long cash=m==null?0:m.wallet();
        long assets=m==null?0:m.operatingAssets()+m.investments.assets();
        long debt=m==null?0:m.debt()+m.taxDebt();
        CityTravelState.Account previous=old.account(old.active);
        // Committed shop levels never go backwards in this flow; avoid writing over unexpected data.
        if(prestige<previous.prestige||opened<previous.businesses)return null;
        if(expected!=null&&previous.cash==cash&&previous.investments==assets&&previous.obligations==debt
                &&previous.businesses==opened&&previous.prestige==prestige)return old;
        try{
            CityTravelState next=old.tick(now).withActiveAccount(cash,assets,debt,opened,prestige,0);
            return store.replaceIfUnchanged(expected,next.encode())?next:null;
        }catch(IllegalArgumentException e){return null;}
    }
}
