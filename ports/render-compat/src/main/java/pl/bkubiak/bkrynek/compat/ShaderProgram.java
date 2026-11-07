package pl.bkubiak.bkrynek.compat;
import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL20;
public final class ShaderProgram implements AutoCloseable {
 private final int program;
 private final Map<String,GlUniform> uniforms=new HashMap<>();
 public ShaderProgram(ShaderProgramKey key){
  int vs=0,fs=0,p=0;
  try {
   var resources=MinecraftClient.getInstance().getResourceManager();
   JsonObject json;try(var input=resources.open(key.id().withPath("shaders/"+key.id().getPath()+".json"))){json=JsonParser.parseString(new String(input.readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();}
   vs=compile(GL20.GL_VERTEX_SHADER,read(key.id(),json.get("vertex").getAsString(),".vsh"));
   fs=compile(GL20.GL_FRAGMENT_SHADER,read(key.id(),json.get("fragment").getAsString(),".fsh"));
   p=GL20.glCreateProgram();GL20.glAttachShader(p,vs);GL20.glAttachShader(p,fs);
   var names=key.format().getElementAttributeNames();for(int i=0;i<names.size();i++)GL20.glBindAttribLocation(p,i,names.get(i));
   GL20.glLinkProgram(p);if(GL20.glGetProgrami(p,GL20.GL_LINK_STATUS)==0)throw new IllegalStateException(GL20.glGetProgramInfoLog(p));
   program=p;GL20.glUseProgram(program);
   for(var value:json.getAsJsonArray("uniforms")){var u=value.getAsJsonObject();var uniform=getUniform(u.get("name").getAsString());var values=u.getAsJsonArray("values");if(u.get("type").getAsString().equals("int"))uniform.set(values.get(0).getAsInt());else{float[] f=new float[values.size()];for(int i=0;i<f.length;i++)f[i]=values.get(i).getAsFloat();uniform.set(f);}}
   int index=0;for(var s:json.getAsJsonArray("samplers"))getUniform(s.getAsJsonObject().get("name").getAsString()).set(index++);
  }catch(Exception e){if(p!=0)GL20.glDeleteProgram(p);throw new IllegalStateException("SystemDLC shader "+key.id(),e);}finally{if(vs!=0)GL20.glDeleteShader(vs);if(fs!=0)GL20.glDeleteShader(fs);}
 }
 private static String read(Identifier owner,String name,String suffix)throws Exception{Identifier id=name.contains(":")?Identifier.of(name):Identifier.of(owner.getNamespace(),name);try(var input=MinecraftClient.getInstance().getResourceManager().open(id.withPath("shaders/"+id.getPath()+suffix))){return new String(input.readAllBytes(),StandardCharsets.UTF_8);}}
 private static int compile(int kind,String source){int shader=GL20.glCreateShader(kind);GL20.glShaderSource(shader,source);GL20.glCompileShader(shader);if(GL20.glGetShaderi(shader,GL20.GL_COMPILE_STATUS)==0){String error=GL20.glGetShaderInfoLog(shader);GL20.glDeleteShader(shader);throw new IllegalStateException(error);}return shader;}
 public GlUniform getUniform(String name){return uniforms.computeIfAbsent(name,n->new GlUniform(GL20.glGetUniformLocation(program,n)));}
 public void bind(){GL20.glUseProgram(program);}
 public int getGlRef(){return program;}
 public void close(){GL20.glDeleteProgram(program);}
}
