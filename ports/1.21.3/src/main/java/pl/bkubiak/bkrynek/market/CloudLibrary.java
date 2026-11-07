package pl.bkubiak.bkrynek.market;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class CloudLibrary {
    public record Entry(String key, String ownerKey, String name, long created) {
        public String code() { return "BK-" + key; }
    }
    private final Path file;
    public CloudLibrary(Path directory) { file = directory.resolve("cloud-ownership-private.json"); }
    public synchronized List<Entry> entries() throws IOException {
        if (!Files.exists(file)) return List.of();
        if (Files.size(file) > ProfileCodec.MAX_BYTES) throw new IOException("Za duża biblioteka kodów cloud");
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            List<Entry> entries = new ArrayList<>();
            for (var member : root.entrySet()) {
                if (!member.getKey().matches("[A-Za-z0-9_-]{12}")) throw new IllegalArgumentException("Kod");
                JsonElement value = member.getValue();
                String owner = value.isJsonPrimitive() ? value.getAsString() : value.getAsJsonObject().get("ownerKey").getAsString();
                if (!CloudClient.validOwnerKey(owner)) throw new IllegalArgumentException("Klucz");
                String name = value.isJsonPrimitive() ? "Udostępniony profil" : value.getAsJsonObject().get("name").getAsString();
                long created = value.isJsonPrimitive() ? 0 : value.getAsJsonObject().get("created").getAsLong();
                entries.add(new Entry(member.getKey(), owner, name, created));
            }
            entries.sort(Comparator.comparingLong(Entry::created).reversed().thenComparing(Entry::key));
            return List.copyOf(entries);
        } catch (RuntimeException e) { throw new IOException("Nie można odczytać lokalnych kluczy cloud; oryginał zachowany", e); }
    }
    public synchronized void remember(CloudClient.Share share, String name) throws IOException {
        if (!CloudClient.validOwnerKey(share.deletionKey()))
            throw new IOException("Serwer nie zwrócił poprawnego klucza właściciela");
        if (!share.key().matches("[A-Za-z0-9_-]{12}")) throw new IOException("Nieprawidłowy kod serwera");
        List<Entry> entries = new ArrayList<>(entries());
        entries.removeIf(entry -> entry.key().equals(share.key()));
        entries.add(new Entry(share.key(), share.deletionKey(), name, System.currentTimeMillis()));
        write(entries);
    }
    public synchronized void forget(String key) throws IOException {
        List<Entry> entries = new ArrayList<>(entries()); entries.removeIf(entry -> entry.key().equals(key)); write(entries);
    }
    private void write(List<Entry> entries) throws IOException {
        JsonObject root = new JsonObject();
        for (Entry entry : entries) {
            JsonObject value = new JsonObject();
            value.addProperty("ownerKey", entry.ownerKey()); value.addProperty("name", entry.name()); value.addProperty("created", entry.created());
            root.add(entry.key(), value);
        }
        ProfileCodec.atomicWrite(file, ProfileCodec.GSON.toJson(root));
    }
}
