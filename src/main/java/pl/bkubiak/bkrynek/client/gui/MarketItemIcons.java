package pl.bkubiak.bkrynek.client.gui;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.*;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import java.util.*;
public final class MarketItemIcons {
 private record Key(String material,Integer model,Integer dye,String texture){}
 private static final Map<Key,ItemStack> CACHE=new LinkedHashMap<>(64,.75f,true){protected boolean removeEldestEntry(Map.Entry<Key,ItemStack> e){return size()>256;}};
 public static ItemStack of(PriceEntry e){return CACHE.computeIfAbsent(new Key(e.material,e.customModelData,e.dyeColor,e.headTextureValue),MarketItemIcons::create);}
 private static ItemStack create(Key key){
  try{
   var id=Identifier.tryParse(Objects.toString(key.material,""));var stack=(id==null?Items.PAPER:Registries.ITEM.get(id)).getDefaultStack().copy();
   if(stack.isEmpty())return Items.BARRIER.getDefaultStack();
   if(key.model!=null)stack.set(DataComponentTypes.CUSTOM_MODEL_DATA,new CustomModelDataComponent(List.of(key.model.floatValue()),List.of(),List.of(),List.of()));
   if(key.dye!=null)stack.set(DataComponentTypes.DYED_COLOR,new DyedColorComponent(key.dye,false));
   if(key.texture!=null&&!key.texture.isBlank()){
    var profile=new com.mojang.authlib.GameProfile(UUID.nameUUIDFromBytes(key.texture.getBytes(java.nio.charset.StandardCharsets.UTF_8)),"Rynek");
    profile.getProperties().put("textures",new com.mojang.authlib.properties.Property("textures",key.texture));
    stack.set(DataComponentTypes.PROFILE,new ProfileComponent(profile));
   }
   return stack;
  }catch(RuntimeException invalid){return Items.BARRIER.getDefaultStack();}
 }
}
