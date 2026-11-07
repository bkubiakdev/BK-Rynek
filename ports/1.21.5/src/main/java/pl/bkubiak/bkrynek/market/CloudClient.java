package pl.bkubiak.bkrynek.market;

import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.*;
import java.util.zip.*;

public final class CloudClient {
    private static final String CODEC_KEY="BK-Client-Config-Protection-Key-2026";
    private static final ExecutorService IO=Executors.newFixedThreadPool(2,r->{Thread t=new Thread(r,"bkrynek-cloud");t.setDaemon(true);return t;});
    private final URI base;
    private final int readTimeout;
    public CloudClient() { this(null); }
    public CloudClient(URI base) { this(base,10000); }
    CloudClient(URI base,int readTimeout) { this.base=base;this.readTimeout=readTimeout; }
    public record Share(String key,String deletionKey) { public String code(){return "BK-"+key;} }
    public record Code(String key,String credential) {}
    public static boolean validOwnerKey(String value) {
        return value != null && value.matches("(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128})");
    }
    public static Code parseCode(String input) {
        if(input==null)throw new IllegalArgumentException("Nieprawidłowy kod BK-");
        String code=input.trim();if(code.regionMatches(true,0,"BK-",0,3))code=code.substring(3);
        if (!code.matches("[A-Za-z0-9_-]{12}(?:(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128}))?")) throw new IllegalArgumentException("Nieprawidłowy kod BK-");
        return new Code(code.substring(0,12),code.length()>12?code.substring(12):null);
    }
    public CompletableFuture<Share> upload(String json) {
        String clean=ProfileCodec.encode(ProfileCodec.decode(json));
        return CompletableFuture.supplyAsync(()->{
            try {
                JsonObject result=JsonParser.parseString(request("post","POST",null,encode(clean))).getAsJsonObject();
                String key=result.get("key").getAsString();
                String owner=result.has("deletionKey")&&!result.get("deletionKey").isJsonNull()?result.get("deletionKey").getAsString():null;
                if(!key.matches("[A-Za-z0-9_-]{12}") || owner!=null&&!owner.matches("(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128})"))throw new IOException("Nieprawidłowa odpowiedź serwera cloud");
                return new Share(key,owner);
            } catch(Exception e){throw new CompletionException(e);}
        },IO);
    }
    public CompletableFuture<String> download(String input) {
        Code code=parseCode(input);
        return CompletableFuture.supplyAsync(()->{
            try {String json=decode(request(code.key(),"GET",code.credential(),null));ProfileCodec.decode(json);return json;}
            catch(Exception e){throw new CompletionException(e);}
        },IO);
    }
    public CompletableFuture<Void> delete(String key,String credential) {
        Code code=parseCode("BK-"+key);
        if(credential==null || !credential.matches("(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128})")) throw new IllegalArgumentException("Brak klucza właściciela");
        return CompletableFuture.runAsync(()->{try{request(code.key(),"DELETE",credential,null);}catch(Exception e){throw new CompletionException(e);}},IO);
    }
    private String request(String route,String method,String credential,String body) throws IOException {
        if(base==null)throw new IOException("Cloud jest wyłączony w tym wydaniu");
        HttpURLConnection c=(HttpURLConnection)base.resolve(route).toURL().openConnection();
        try {
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(readTimeout);c.setRequestMethod(method);
            c.setRequestProperty("User-Agent","BK-Rynek/3.0.2");c.setUseCaches(false);
            if(credential!=null)c.setRequestProperty("Deletion-Key",credential);
            if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","text/plain; charset=utf-8");try(var out=c.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}}
            int status=c.getResponseCode();
            if(status<200||status>=300)throw new IOException(switch(status){case 401,403->"Brak dostępu do configu";case 404->"Config nie istnieje";case 429->"Za dużo żądań — spróbuj później";case 413->"Config przekracza limit serwera 256 KiB";default->"Cloud: HTTP "+status;});
            try(var in=c.getInputStream()){return new String(limited(in),StandardCharsets.UTF_8);}
        }finally{c.disconnect();}
    }
    private static byte[] limited(InputStream in)throws IOException{
        byte[] bytes=in.readNBytes(ProfileCodec.MAX_BYTES+1);if(bytes.length>ProfileCodec.MAX_BYTES)throw new IOException("Config przekracza limit 2 MiB");return bytes;
    }
    public static String encode(String json)throws IOException{
        if(json.getBytes(StandardCharsets.UTF_8).length>ProfileCodec.MAX_BYTES)throw new IOException("Config przekracza limit");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(GZIPOutputStream gzip=new GZIPOutputStream(bytes)){gzip.write(json.getBytes(StandardCharsets.UTF_8));}
        return xor("BKGZ1:"+Base64.getEncoder().encodeToString(bytes.toByteArray()));
    }
    public static String decode(String input)throws IOException{
        if(input.length()>ProfileCodec.MAX_BYTES)throw new IOException("Config przekracza limit");
        String plain=xor(input);if(!plain.startsWith("BKGZ1:"))return plain;
        try(var gzip=new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(plain.substring(6))))){return new String(limited(gzip),StandardCharsets.UTF_8);}
        catch(IllegalArgumentException e){throw new IOException("Uszkodzony config",e);}
    }
    private static String xor(String input){StringBuilder out=new StringBuilder(input.length());for(int i=0;i<input.length();i++)out.append((char)(input.charAt(i)^CODEC_KEY.charAt(i%CODEC_KEY.length())));return out.toString();}
}
