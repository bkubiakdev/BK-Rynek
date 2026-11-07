package pl.bkubiak.bkrynek.compat;
import org.lwjgl.opengl.GL20;
import org.joml.Matrix4f;
public final class GlUniform {
 private final int location;
 GlUniform(int location){this.location=location;}
 public void set(float v){GL20.glUniform1f(location,v);}
 public void set(int v){GL20.glUniform1i(location,v);}
 public void set(float a,float b){GL20.glUniform2f(location,a,b);}
 public void set(float a,float b,float c){GL20.glUniform3f(location,a,b,c);}
 public void set(float a,float b,float c,float d){GL20.glUniform4f(location,a,b,c,d);}
 public void set(float[] v){switch(v.length){case 1->set(v[0]);case 2->set(v[0],v[1]);case 3->set(v[0],v[1],v[2]);case 4->set(v[0],v[1],v[2],v[3]);case 16->GL20.glUniformMatrix4fv(location,false,v);default->GL20.glUniform1fv(location,v);}}
 public void set(Matrix4f m){GL20.glUniformMatrix4fv(location,false,m.get(new float[16]));}
}
