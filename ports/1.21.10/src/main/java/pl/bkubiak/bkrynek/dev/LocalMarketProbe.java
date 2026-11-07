package pl.bkubiak.bkrynek.dev;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.text.Text;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import java.util.List;
public final class LocalMarketProbe {
 public static volatile int purchases, confirmations; public static int confirmSlot=10;
 public static volatile int sales,saleQuantity;public static volatile double salePrice;
 static ItemStack offer(Item item){var s=new ItemStack(item);s.set(DataComponentTypes.CUSTOM_NAME,Text.literal(item==Items.DIAMOND?"Diamond":"Emerald"));s.set(DataComponentTypes.LORE,new LoreComponent(List.of(Text.literal("Cena: 90"),Text.literal("Seller: LocalProbe"))));return s;}
 private static boolean installed;private static java.util.UUID pendingPlayer;private static int openAt;
 public static void open(){var client=MinecraftClient.getInstance();var server=client.getServer();var id=client.player.getUuid();
  if(!installed){installed=true;net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s->{if(pendingPlayer!=null&&s.getTicks()>=openAt){var player=s.getPlayerManager().getPlayer(pendingPlayer);pendingPlayer=null;if(player!=null)market(player);}});}
  server.execute(()->{pendingPlayer=id;openAt=server.getTicks()+3;});
 }

 static void market(ServerPlayerEntity player){wallet(player);var inv=new SimpleInventory(54);inv.setStack(2,offer(Items.DIAMOND));inv.setStack(3,offer(Items.EMERALD));player.openHandledScreen(new SimpleNamedScreenHandlerFactory((sync,bag,p)->new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X6,sync,bag,inv,6){@Override public void onSlotClick(int slot,int button,SlotActionType type,PlayerEntity who){if(slot==2){System.out.println("PROBE_BUY sync="+sync);purchases++;MinecraftClient.getInstance().getServer().execute(()->confirm(player));}}},Text.literal("Rynek testowy")));}
 static void confirm(ServerPlayerEntity player){var inv=new SimpleInventory(27);var yes=new ItemStack(Items.LIME_WOOL);yes.set(DataComponentTypes.CUSTOM_NAME,Text.literal("Potwierdź zakup"));inv.setStack(confirmSlot,yes);player.openHandledScreen(new SimpleNamedScreenHandlerFactory((sync,bag,p)->new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X3,sync,bag,inv,3){private boolean done; @Override public void onSlotClick(int slot,int button,SlotActionType type,PlayerEntity who){System.out.println("PROBE_CONFIRM_CLICK sync="+sync+" slot="+slot+" target="+confirmSlot);if(slot==confirmSlot&&!done){done=true;confirmations++;wallet(player);player.sendMessage(Text.literal("§aKupiłeś przedmiot za 90$"),false);player.closeHandledScreen();}}},Text.literal("Potwierdź zakup")));}
 private static void wallet(ServerPlayerEntity player){
  var scoreboard=MinecraftClient.getInstance().getServer().getScoreboard();var objective=scoreboard.getNullableObjective("wallet_probe");
  if(objective!=null)scoreboard.removeObjective(objective);
  objective=scoreboard.addObjective("wallet_probe",net.minecraft.scoreboard.ScoreboardCriterion.DUMMY,Text.literal("Portfel"),net.minecraft.scoreboard.ScoreboardCriterion.RenderType.INTEGER,false,null);
  scoreboard.getOrCreateScore(net.minecraft.scoreboard.ScoreHolder.fromName("Portfel: "+(1000-confirmations*90)+"$"),objective).setScore(1);
  scoreboard.setObjectiveSlot(net.minecraft.scoreboard.ScoreboardDisplaySlot.SIDEBAR,objective);
 }
 public static void prepareSale(){var client=MinecraftClient.getInstance();var id=client.player.getUuid();client.getServer().execute(()->{var server=client.getServer();server.getCommandManager().getDispatcher().register(net.minecraft.server.command.CommandManager.literal("wystaw").then(net.minecraft.server.command.CommandManager.argument("quantity",com.mojang.brigadier.arguments.IntegerArgumentType.integer(1)).then(net.minecraft.server.command.CommandManager.argument("price",com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0)).executes(ctx->{saleQuantity=com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx,"quantity");salePrice=com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx,"price");sales++;var p=ctx.getSource().getPlayer();p.getMainHandStack().decrement(saleQuantity);p.currentScreenHandler.sendContentUpdates();return 1;}))));var p=server.getPlayerManager().getPlayer(id);p.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);p.closeHandledScreen();p.getInventory().clear();var stack=offer(Items.DIAMOND);stack.setCount(3);p.getInventory().setStack(0,stack);p.playerScreenHandler.syncState();});}
}
