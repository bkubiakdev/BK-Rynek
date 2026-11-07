package pl.bkubiak.bkrynek.system.render;
import aethereal.render.DrawCtx;
import pl.bkubiak.bkrynek.system.module.CategoryType;
public final class UiIcons {
 public static void draw(DrawCtx d,String name,float x,float y,float size,int color) {
  CategoryType icon=switch(name){
   case "dottedPlay" -> CategoryType.PLAY;case "audio" -> CategoryType.SPEAKER;
   case "items" -> CategoryType.CUBE;case "buttons" -> CategoryType.SETTINGS;
   case "time" -> CategoryType.COOLDOWN;case "folder_fill","cloud" -> CategoryType.CLOUDS;
   case "cross" -> CategoryType.CLOSE;case "plus" -> CategoryType.PLUS;
   case "save" -> CategoryType.SAVE;case "trash" -> CategoryType.TRASH;
   case "copy" -> CategoryType.COPY;case "pencil" -> CategoryType.EDIT;
   case "search" -> CategoryType.SEARCH;case "arrow" -> CategoryType.CHEVRON_RIGHT;
   case "checkmark" -> CategoryType.SUCCESS_CHECKBOX;case "arrow_rotation" -> CategoryType.RESET;
   case "display" -> CategoryType.CLIENT;default -> CategoryType.BOLT;
  };
  float s=d.layoutContext().scaleFactor();
  SvgShader.onFloatCategoryTypeIntMatrix4fFloatFloatFloat(y*s,icon,color,d.matrixStack().peek().getPositionMatrix(),1,size*s,x*s);
 }
}
