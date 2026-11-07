package pl.bkubiak.bkrynek.market;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class CloudLibraryTest {
    @TempDir Path directory;
    private static final String OWNER="abcdefghijklmnop1234567890";
    @Test void receiptsSurviveRestartAndKeepTheKeyOutOfPublicCodes() throws Exception {
        var store=new CloudLibrary(directory);
        store.remember(new CloudClient.Share("abcdefghijkl",OWNER),"Zażółć - Anarchia");
        var entries=new CloudLibrary(directory).entries();
        assertEquals(1,entries.size());assertEquals("Zażółć - Anarchia",entries.getFirst().name());
        assertEquals("BK-abcdefghijkl",entries.getFirst().code());assertFalse(entries.getFirst().code().contains(OWNER));
        store.forget("abcdefghijkl");assertTrue(new CloudLibrary(directory).entries().isEmpty());
    }
    @Test void oldOwnershipRecordsRemainUsable() throws Exception {
        Files.writeString(directory.resolve("cloud-ownership-private.json"),"{\"abcdefghijkl\":\""+OWNER+"\"}");
        var store=new CloudLibrary(directory);assertEquals(OWNER,store.entries().getFirst().ownerKey());
        store.remember(new CloudClient.Share("mnopqrstuvwx",OWNER),"Nowy");
        assertEquals(2,new CloudLibrary(directory).entries().size());
    }
    @Test void corruptedFileIsNeverOverwritten() throws Exception {
        Path file=directory.resolve("cloud-ownership-private.json");Files.writeString(file,"{broken");
        var store=new CloudLibrary(directory);
        assertThrows(java.io.IOException.class,()->store.remember(new CloudClient.Share("abcdefghijkl",OWNER),"Test"));
        assertEquals("{broken",Files.readString(file));
    }
    @Test void invalidServerCredentialsAreRejectedBeforeWriting() {
        var store=new CloudLibrary(directory);
        assertThrows(java.io.IOException.class,()->store.remember(new CloudClient.Share("abcdefghijkl",null),"Test"));
        assertThrows(java.io.IOException.class,()->store.remember(new CloudClient.Share("../invalid",OWNER),"Test"));
        assertFalse(Files.exists(directory.resolve("cloud-ownership-private.json")));
    }
}
