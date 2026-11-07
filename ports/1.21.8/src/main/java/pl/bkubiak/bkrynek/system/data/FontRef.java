package pl.bkubiak.bkrynek.system.data;

import pl.bkubiak.bkrynek.system.render.IconAtlas;

public record FontRef(IconAtlas font, float weight) {
   public float getWeight() {
      return this.weight;
   }

   public IconAtlas getFont() {
      return this.font;
   }
}
