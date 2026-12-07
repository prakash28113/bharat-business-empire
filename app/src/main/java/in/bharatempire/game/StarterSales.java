package in.bharatempire.game;

/** Action ordering for the first-session visual objective; never moves cash or stock. */
final class StarterSales {
    enum Action { OPEN_KIRANA, RESTOCK, HUSTLES, TAXES }
    private StarterSales() {}
    static Action next(double cash,double kiranaPrice,double stockSeconds,double refillPrice,boolean taxClosed){
        if(Economy.canSpend(cash,kiranaPrice))return Action.OPEN_KIRANA;
        if(taxClosed)return Action.TAXES;
        if(stockSeconds<=0&&refillPrice>0&&Economy.canSpend(cash,refillPrice))return Action.RESTOCK;
        return Action.HUSTLES;
    }
}
