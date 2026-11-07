package pl.bkubiak.bkrynek.client.market;
import pl.bkubiak.bkrynek.core.config.*;
import pl.bkubiak.bkrynek.market.CloudLibrary;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import java.util.List;
public interface MarketFacade {
 ServerEntry profile(); List<PriceEntry> items(); boolean running(); void start(); void stop(); void select(String name); void save();
 List<ServerEntry> profiles();void update(ServerEntry draft);void create(String name)throws Exception;void rename(String name)throws Exception;void delete(String name)throws Exception;
 void importProfile(String text)throws Exception;String exportProfile();
 List<SearchAutomationController.SnipeEntry> history();String statistics();String finances();void resetHistory();
 boolean busy();String operation();List<CloudLibrary.Entry> shares()throws Exception;void share();void importCode(String code);void deleteShare(CloudLibrary.Entry entry);
}
