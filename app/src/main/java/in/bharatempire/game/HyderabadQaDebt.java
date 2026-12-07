package in.bharatempire.game;

/** Explicitly initiated QA bill and loan fixtures using the active city's logical time only. */
final class HyderabadQaDebt {
    static final long DAY=86_400_000L, SAMPLE_BILL=25_000L, SAMPLE_LOAN_LIMIT=500_000L;
    private static final int[] RATE={5,8,12};
    final long[] taxDue=new long[17];
    final Loan[] loans=new Loan[3];
    boolean used;
    static final class Loan {
        final int shop;
        final long principal,opened;
        int paid,penaltyDaysCharged;
        Loan(int shop,long principal,long opened){this.shop=shop;this.principal=principal;this.opened=opened;}
        long nextDue(){return opened+(paid+1)*DAY;}
    }
    boolean issueBill(RegionalDistrict d,int i){
        if(!d.hasLocalServices()||i<0||i>=d.shops.length||d.shops[i].level==0||taxDue[i]!=0||d.clock>Long.MAX_VALUE-2*DAY)return false;
        d.enableWorkforce();
        taxDue[i]=d.clock+DAY;used=true;return true;
    }
    long due(int i,long now){
        long time=taxDue[i];
        if(time==0)return 0;
        long periods=Math.min(90,Math.max(0,now-time)/DAY);
        long balance=SAMPLE_BILL;
        for(int k=0;k<periods;k++)balance+=balance/10;
        return balance;
    }
    boolean payBill(RegionalDistrict d,int i){
        if(!d.hasLocalServices()||i<0||i>=d.shops.length)return false;
        long amount=due(i,d.clock);
        if(taxDue[i]==0||d.clock<taxDue[i]||amount>d.cash)return false;
        d.cash-=amount;taxDue[i]=0;used=true;return true;
    }
    int freeSlot(){for(int i=0;i<loans.length;i++)if(loans[i]==null)return i;return -1;}
    long loanQuote(RegionalDistrict d,int i){
        if(!d.hasLocalServices()||i<0||i>=d.shops.length||d.shops[i].level==0||d.shops[i].target!=0
           ||d.shops[i].stock==0||d.isClosed(i)||d.licenseLocked(i)||salesCutoff(i)<=d.clock||freeSlot()<0)return 0;
        long rate=d.baseRate(i); // Conservative: exclude boosts, staffing and trade gains.
        long already=0;
        for(Loan l:loans)if(l!=null&&l.shop==i)already+=l.principal;
        return Math.max(0,Math.min(SAMPLE_LOAN_LIMIT,rate*4320-already));
    }
    boolean borrow(RegionalDistrict d,int i,long expected){
        int slot=freeSlot();
        long amount=loanQuote(d,i);
        if(slot<0||amount==0||amount!=expected||amount>RegionalDistrict.LIMIT-d.savings-d.cash||d.clock>Long.MAX_VALUE-10*DAY)return false;
        d.enableWorkforce();
        loans[slot]=new Loan(i,amount,d.clock);d.cash+=amount;used=true;return true;
    }
    static long sampleContract(int slot,long principal){return principal+principal*RATE[slot]/100;}
    long contract(int slot){return sampleContract(slot,loans[slot].principal);}
    long scheduled(int slot){
        Loan l=loans[slot];
        return contract(slot)*(l.paid+1)/7-contract(slot)*l.paid/7;
    }
    int penaltyDays(int slot,long now){
        Loan l=loans[slot];
        if(now<l.nextDue())return 0;
        return (int)Math.min(30-l.penaltyDaysCharged,(now-l.nextDue())/DAY);
    }
    long penalty(int slot,long now){return scheduled(slot)*2*penaltyDays(slot,now)/100;}
    long loanDue(int slot,long now){
        Loan l=loans[slot];
        return l==null?0:contract(slot)-contract(slot)*l.paid/7+penalty(slot,now);
    }
    long installmentDue(int slot,long now){
        return loans[slot]==null?0:scheduled(slot)+penalty(slot,now);
    }
    boolean repay(RegionalDistrict d,int slot,boolean full,long expected){
        if(!d.hasLocalServices()||slot<0||slot>=loans.length||loans[slot]==null)return false;
        Loan loan=loans[slot];
        if(!full&&d.clock<loan.nextDue())return false;
        long amount=full?loanDue(slot,d.clock):installmentDue(slot,d.clock);
        if(amount!=expected||amount>d.cash)return false;
        d.cash-=amount;
        if(full||loan.paid==6)loans[slot]=null;
        else{
            loan.penaltyDaysCharged+=penaltyDays(slot,d.clock);
            loan.paid++;
        }
        used=true;return true;
    }
    long salesCutoff(int i){
        long cut=taxDue[i]==0?Long.MAX_VALUE:taxDue[i]+DAY;
        for(Loan l:loans)if(l!=null&&l.shop==i&&l.paid<=4)cut=Math.min(cut,l.nextDue()+2*DAY);
        return cut;
    }
    boolean taxLocked(int i,long now){return taxDue[i]!=0&&now>=taxDue[i]+DAY;}
    boolean loanLocked(int i,long now){
        for(Loan l:loans)if(l!=null&&l.shop==i&&l.paid<=4&&now>=l.nextDue()+2*DAY)return true;
        return false;
    }
    long obligations(long now){
        long amount=0;
        for(int i=0;i<taxDue.length;i++)amount+=due(i,now);
        for(int i=0;i<loans.length;i++)amount+=loanDue(i,now);
        return amount;
    }
    String encode(){
        StringBuilder s=new StringBuilder("debts");
        for(long due:taxDue)s.append('|').append(due);
        for(Loan l:loans){
            s.append('|');
            if(l==null)s.append('-');
            else s.append(l.shop).append(':').append(l.principal).append(':').append(l.opened)
                  .append(':').append(l.paid).append(':').append(l.penaltyDaysCharged);
        }
        return s.toString();
    }
    boolean read(String s,RegionalDistrict d){
        String[] b=s.split("\\|",-1);
        if(b.length!=1+taxDue.length+loans.length||!"debts".equals(b[0]))return false;
        try{
            for(int i=0;i<taxDue.length;i++){
                long n=Long.parseLong(b[1+i]);
                if(n<0||n>Long.MAX_VALUE-DAY||n>0&&(d.shops[i].level==0||n>d.clock&&n-d.clock>DAY))return false;
                taxDue[i]=n;
            }
            for(int i=0;i<loans.length;i++){
                String row=b[1+taxDue.length+i];
                if("-".equals(row))continue;
                String[] l=row.split(":",-1);
                if(l.length!=5)return false;
                int shop=Integer.parseInt(l[0]),paid=Integer.parseInt(l[3]),pen=Integer.parseInt(l[4]);
                long principal=Long.parseLong(l[1]),opened=Long.parseLong(l[2]);
                if(shop<0||shop>=d.shops.length||d.shops[shop].level==0||principal<=0||principal>SAMPLE_LOAN_LIMIT
                   ||opened<0||opened>d.clock||opened>Long.MAX_VALUE-10*DAY||paid<0||paid>6||pen<0||pen>30
                   ||paid==0&&pen!=0||opened+paid*DAY>d.clock)return false;
                Loan q=new Loan(shop,principal,opened);q.paid=paid;q.penaltyDaysCharged=pen;loans[i]=q;
            }
            used=true;
            return encode().equals(s);
        }catch(IllegalArgumentException e){return false;}
    }
}
