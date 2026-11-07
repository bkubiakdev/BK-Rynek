package pl.bkubiak.bkrynek.compat;
import net.minecraft.client.render.BuiltBuffer;
import org.lwjgl.opengl.*;
public final class BufferRenderer {
 private static int vao,vbo,ebo,indexCapacity;
 public static void close(){if(vao!=0)GL30.glDeleteVertexArrays(vao);if(vbo!=0)GL15.glDeleteBuffers(vbo);if(ebo!=0)GL15.glDeleteBuffers(ebo);vao=vbo=ebo=indexCapacity=0;}
 public static void drawWithGlobalProgram(BuiltBuffer buffer){
  int previousVao=GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING),previousVbo=GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
  if(vao==0){vao=GL30.glGenVertexArrays();vbo=GL15.glGenBuffers();ebo=GL15.glGenBuffers();}
  try(buffer){var params=buffer.getDrawParameters();var format=params.format();RenderSystem.current.getUniform("ProjMat").set(RenderSystem.getProjectionMatrix());RenderSystem.current.getUniform("ModelViewMat").set(RenderSystem.getModelViewStack());
   GL30.glBindVertexArray(vao);GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER,vbo);GL15.glBufferData(GL15.GL_ARRAY_BUFFER,buffer.getBuffer(),GL15.GL_STREAM_DRAW);
   var elements=format.getElements();for(int i=0;i<elements.size();i++){var e=elements.get(i);boolean color=format.getElementName(e).equals("Color");GL20.glEnableVertexAttribArray(i);GL20.glVertexAttribPointer(i,e.count(),color?GL11.GL_UNSIGNED_BYTE:GL11.GL_FLOAT,color,format.getVertexSize(),format.getOffset(e));}
   if(params.mode().name().equals("QUADS")){int count=params.vertexCount()/4*6;GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER,ebo);if(count>indexCapacity){int[] indices=new int[count];for(int q=0;q<params.vertexCount()/4;q++){int b=q*4,j=q*6;indices[j]=b;indices[j+1]=b+1;indices[j+2]=b+2;indices[j+3]=b+2;indices[j+4]=b+3;indices[j+5]=b;}GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER,indices,GL15.GL_STATIC_DRAW);indexCapacity=count;}GL11.glDrawElements(GL11.GL_TRIANGLES,count,GL11.GL_UNSIGNED_INT,0L);}
   else GL11.glDrawArrays(GL11.GL_TRIANGLES,0,params.vertexCount());
  }finally{GL30.glBindVertexArray(previousVao);GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER,previousVbo);}
 }
}
