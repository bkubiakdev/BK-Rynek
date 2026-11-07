package pl.bkubiak.bkrynek.market;

import pl.bkubiak.bkrynek.core.config.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class BundledProfiles {
    private record Starter(String code,String name,String resource) {}
    private static final List<Starter> STARTERS=List.of(
        new Starter("BK-AO0nxQDOD0wy","Anarchia","anarchia.json"),
        new Starter("BK-szJWw39zUP3W","MineStar","minestar.json"));
    private BundledProfiles() {}
    private static ServerEntry read(Starter starter) throws IOException {
        try(var stream=BundledProfiles.class.getResourceAsStream("/assets/bkrynek/default_profiles/"+starter.resource)) {
            if(stream==null)throw new IOException("Brak wbudowanego configu: "+starter.name);
            var profile=ProfileCodec.decode(new String(stream.readAllBytes(),StandardCharsets.UTF_8));
            profile.profileName=starter.name;
            return profile;
        }
    }
    public static ServersConfig createDefaultConfig() {
        var config=new ServersConfig();
        try {for(var starter:STARTERS)config.servers.add(read(starter));}
        catch(IOException e){throw new IllegalStateException("Nie można wczytać wbudowanych configów",e);}
        config.defaultProfile=STARTERS.getFirst().name;
        return config;
    }
    private static com.google.gson.JsonObject content(ServerEntry profile) {
        var json=com.google.gson.JsonParser.parseString(ProfileCodec.encode(profile)).getAsJsonObject();
        json.remove("name");json.remove("date");json.remove("favicon");return json;
    }
    public static boolean install(ProfileStore store,ServersConfig config) throws IOException {
        Path markers=store.directory().getParent().resolve("bundled_profiles");
        List<ServerEntry> bundled=new ArrayList<>();
        for(var starter:STARTERS)bundled.add(read(starter));
        boolean added=false;
        for(int i=0;i<STARTERS.size();i++) {
            var starter=STARTERS.get(i);Path marker=markers.resolve(starter.code+".installed");
            if(Files.exists(marker))continue;
            var profile=bundled.get(i);var expected=content(profile);
            var existing=config.servers.stream().filter(p->content(p).equals(expected)).findFirst();
            String installedName;
            if(existing.isPresent())installedName=existing.get().profileName;
            else {installedName=store.importNew(ProfileCodec.encode(profile),config).profileName;added=true;}
            ProfileCodec.atomicWrite(marker,installedName+"\n");
        }
        return added;
    }
}
