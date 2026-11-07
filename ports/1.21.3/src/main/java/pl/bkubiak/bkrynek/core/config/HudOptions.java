package pl.bkubiak.bkrynek.core.config;
public final class HudOptions {
    public boolean hudAlwaysDisplay=false,hudBought=true,hudSold=true,hudListed=true,hudProfit=true,hudWallet=true,hudStatus=true;
    public int hudHistoryLimit=3,hudX=10,hudY=10;
    public void validate(){if(hudHistoryLimit<0||hudHistoryLimit>10||hudX<0||hudY<0)throw new IllegalArgumentException("HUD: historia 0–10, pozycja minimum 0");}
}
