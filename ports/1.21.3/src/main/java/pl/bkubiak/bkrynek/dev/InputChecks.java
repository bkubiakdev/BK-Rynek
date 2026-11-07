package pl.bkubiak.bkrynek.dev;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyboardInput;
import pl.bkubiak.bkrynek.client.util.LobbyAutomationController;
import pl.bkubiak.bkrynek.client.util.AfkController;
public final class InputChecks {
 static java.lang.reflect.Field field(Class<?> c,String n)throws Exception{var f=c.getDeclaredField(n);f.setAccessible(true);return f;}
 static void check(boolean b,String n){if(!b)throw new AssertionError(n);System.out.println("INPUT_CHECK "+n);}
 public static void run()throws Exception{
  var c=MinecraftClient.getInstance();var oldScreen=c.currentScreen;c.setScreen(null);
  var lobby=field(LobbyAutomationController.class,"CLEAN").get(null);
  var running=field(lobby.getClass(),"flowRunning");var state=field(lobby.getClass(),"currentState");var ticks=field(lobby.getClass(),"stateTicks");
  var afk=field(AfkController.class,"enabled");var jumps=field(AfkController.class,"jumpTicksRemaining");
  Object oldRunning=running.get(lobby),oldState=state.get(lobby),oldTicks=ticks.get(lobby),oldAfk=afk.get(null),oldJumps=jumps.get(null);
  boolean oldForward=c.options.forwardKey.isPressed(),oldBack=c.options.backKey.isPressed(),oldJump=c.options.jumpKey.isPressed();
  try {
   c.options.forwardKey.setPressed(false);c.options.backKey.setPressed(false);c.options.jumpKey.setPressed(false);
   var input=new KeyboardInput(c.options);
   running.set(lobby,true);state.set(lobby,java.util.Arrays.stream(state.getType().getEnumConstants()).filter(e->e.toString().equals("WALK_SHORT")).findFirst().orElseThrow());ticks.set(lobby,10);
   input.tick(false,1.0f);
   check(input.movementForward>0.99f,"Lobby forces actual forward movement");
   running.set(lobby,false);input.tick(false,1.0f);
   check(input.movementForward==0,"Stopping lobby clears forced movement");
   c.options.forwardKey.setPressed(true);input.tick(false,1.0f);
   check(input.movementForward>0.99f,"Manual forward still works");c.options.forwardKey.setPressed(false);
   afk.set(null,true);jumps.set(null,2);input.tick(false,1.0f);
   check(input.playerInput.jump(),"Anti-AFK injects jump");afk.set(null,false);jumps.set(null,0);input.tick(false,1.0f);
   check(!input.playerInput.jump(),"Disabled anti-AFK releases jump");
   System.out.println("INPUT_CHECKS_PASS checks=5");
  }finally{running.set(lobby,oldRunning);state.set(lobby,oldState);ticks.set(lobby,oldTicks);afk.set(null,oldAfk);jumps.set(null,oldJumps);c.options.forwardKey.setPressed(oldForward);c.options.backKey.setPressed(oldBack);c.options.jumpKey.setPressed(oldJump);c.setScreen(oldScreen);}
 }
}
