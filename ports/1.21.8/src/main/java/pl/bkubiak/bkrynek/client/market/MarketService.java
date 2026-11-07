package pl.bkubiak.bkrynek.client.market;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.client.util.*;
import pl.bkubiak.bkrynek.core.config.*;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.market.*;
import net.minecraft.client.MinecraftClient;
import java.util.*;
public final class MarketService implements MarketFacade {
    private static class Shared { static final MarketService INSTANCE=new MarketService(); }
    public static MarketService shared(){return Shared.INSTANCE;}
    public ServerEntry profile(){return BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());}
    public List<PriceEntry> items(){return ClientPriceListManager.getPriceListForProfile(ClientPriceListManager.getActiveProfile());}
    public boolean running(){return SearchAutomationController.isActive();}
    public void start(){
        if(MinecraftClient.getInstance().player==null)throw new IllegalStateException("Dołącz do serwera przed uruchomieniem rynku");
        if(profile()==null)throw new IllegalStateException("Wybierz profil");
        save();BkRynekClient.isSumMode=!Boolean.TRUE.equals(profile().unitMode);
        if(Boolean.TRUE.equals(profile().autoJump))AfkController.enable();
        SearchAutomationController.start(-1);
    }
    public void stop(){SearchAutomationController.cancel();AfkController.disable();}
    public void select(String name){stop();ClientPriceListManager.setActiveProfile(name);BkRynekClient.serversConfig.defaultProfile=name;save();}
    public void save(){ClientPriceListManager.syncMemoryToConfig(BkRynekClient.serversConfig);ConfigLoader.saveAllConfigs(BkRynekClient.serversConfig);}
    public void update(ServerEntry draft){
        ProfileCodec.validate(draft);
        try{ConfigLoader.profiles().save(draft);}catch(java.io.IOException e){throw new IllegalStateException("Nie udało się zapisać profilu",e);}
        var config=BkRynekClient.serversConfig;
        for(int i=0;i<config.servers.size();i++)if(Objects.equals(config.servers.get(i).profileName,draft.profileName)){
            config.servers.set(i,draft);ClientPriceListManager.fullReloadMemory(config);save();SearchAutomationController.refreshSettings();return;
        }
    }
    public void create(String name)throws Exception{
        var p=ProfileCodec.defaults(name);ProfileCodec.validate(p);
        if(BkRynekClient.findServerEntryByProfile(name)!=null)throw new IllegalArgumentException("Profil już istnieje");
        ConfigLoader.profiles().save(p);BkRynekClient.serversConfig.servers.add(p);ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);select(name);
    }
    public void importProfile(String text)throws Exception{
        var p=ConfigLoader.profiles().importNew(text,BkRynekClient.serversConfig);
        ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);select(p.profileName);
    }
    public String exportProfile(){save();return ProfileCodec.encode(profile());}
    private final CloudClient cloud;
    public MarketService(){this(new CloudClient());}
    public MarketService(CloudClient cloud){this.cloud=cloud;}
    private static final CloudLibrary library=new CloudLibrary(ConfigLoader.directory());
    private volatile boolean busy;
    private volatile String operation="Gotowy";
    public List<ServerEntry> profiles(){return List.copyOf(BkRynekClient.serversConfig.servers);}
    public void rename(String name)throws Exception {
        var old=profile();if(old==null)throw new IllegalArgumentException("Wybierz profil");
        ConfigLoader.profiles().rename(old,name);stop();old.profileName=name;
        ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);select(name);
    }
    public void delete(String name)throws Exception {
        if(profiles().size()<2)throw new IllegalArgumentException("Zostaw przynajmniej jeden profil");
        ConfigLoader.profiles().remove(name);stop();BkRynekClient.serversConfig.servers.removeIf(p->name.equals(p.profileName));
        ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);select(profiles().getFirst().profileName);
    }
    public List<SearchAutomationController.SnipeEntry> history(){return SearchAutomationController.getSnipeHistory();}
    public String statistics(){return "Kupiono: "+SearchAutomationController.getSessionBought()+"   Sprzedano: "+SearchAutomationController.getSessionSold()+"   Zysk: "+money(SearchAutomationController.getSessionProfit());}
    public String finances(){var h=pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.getInstance();double balance=h.getWalletBalance();return "Portfel: "+(balance<0?"brak danych z serwera":money(balance))+"   Wydano: "+money(h.getTotalSpent())+"   Przychód: "+money(h.getTotalRevenue());}
    private static String money(double value){return pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.formatPrice(value)+" $";}
    public void resetHistory(){SearchAutomationController.resetSessionStats();}
    public boolean busy(){return busy;}public String operation(){return operation;}
    private static List<CloudLibrary.Entry> shares;
    public List<CloudLibrary.Entry> shares()throws Exception{if(shares==null)shares=library.entries();return shares;}
    private <T> void async(String text,java.util.function.Supplier<java.util.concurrent.CompletableFuture<T>> request,java.util.function.Consumer<T> success){
        if(busy)throw new IllegalStateException("Poczekaj na zakończenie operacji");busy=true;operation=text;
        try{request.get().whenComplete((value,error)->MinecraftClient.getInstance().execute(()->{
            try{if(error!=null)throw new IllegalStateException(error.getCause()==null?error.getMessage():error.getCause().getMessage());success.accept(value);operation="Gotowe";}
            catch(Exception e){operation=Objects.toString(e.getMessage(),"Błąd operacji cloud");}finally{busy=false;}
        }));}catch(Exception e){busy=false;operation=Objects.toString(e.getMessage(),"Błąd operacji cloud");throw e;}
    }
    public void share(){String json=exportProfile(),name=profile().profileName;
        async("Udostępnianie…",()->cloud.upload(json),share->{try{library.remember(share,name);shares=null;MinecraftClient.getInstance().keyboard.setClipboard(share.code());}catch(Exception e){throw new IllegalStateException("Udostępniono, ale nie zapisano klucza: "+e.getMessage(),e);}});
    }
    public void importCode(String code){async("Pobieranie…",()->cloud.download(code),json->{try{importProfile(json);}catch(Exception e){throw new IllegalArgumentException(e.getMessage(),e);}});}
    public void deleteShare(CloudLibrary.Entry e){async("Usuwanie…",()->cloud.delete(e.key(),e.ownerKey()),nothing->{try{library.forget(e.key());shares=null;}catch(Exception ex){throw new IllegalStateException(ex.getMessage(),ex);}});}
}
