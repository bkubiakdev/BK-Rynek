package pl.bkubiak.bkrynek.client.util;
import net.minecraft.client.MinecraftClient;
public final class AfkController {
 private static final MinecraftClient mc=MinecraftClient.getInstance();
 private static final java.util.Random random=new java.util.Random();
 private static boolean enabled,wasScreenOpen;
 private static long nextJumpTime,jumpStartTime,lastJumpCloseAttempt,reopenTime;
 private static int jumpTicksRemaining;
 public static void enable(){enabled=true;}
 public static void disable(){enabled=false;resetAntiAfkState();}
 public static boolean isEnabled(){return enabled;}
 public static boolean shouldJump(){return enabled&&jumpTicksRemaining>0&&mc.player!=null&&mc.currentScreen==null;}
 public static void onTick(MinecraftClient client){handleAntiAfk();}
    private static void handleAntiAfk() {
        if (!enabled || mc.player == null) {
            resetAntiAfkState();
            return;
        }

        long now = System.currentTimeMillis();

        if (reopenTime > 0) {
            if (now >= reopenTime) {
                reopenTime = 0;
                if (SearchAutomationController.isActive()) {
                    SearchAutomationController.forceMarketOpen();
                }
            }
            return;
        }

        if (jumpStartTime > 0) {
            if (now - lastJumpCloseAttempt >= 500) {
                closeScreenForJump();
                lastJumpCloseAttempt = now;
            }
            if (now >= jumpStartTime) {
                if (mc.currentScreen != null) {
                    jumpStartTime = now + 500;
                    return;
                }
                jumpStartTime = 0;
                lastJumpCloseAttempt = 0;
                jumpTicksRemaining = 30;
                scheduleNextJump();
            }
            return;
        }

        if (jumpTicksRemaining > 0) {
            jumpTicksRemaining--;
            if (jumpTicksRemaining == 0) {
                if (wasScreenOpen) {
                    reopenTime = now + 2000;
                    wasScreenOpen = false;
                }
            }
            return;
        }

        if (nextJumpTime == 0) {
            scheduleNextJump();
            return;
        }

        if (now >= nextJumpTime) {
            if (mc.currentScreen != null) {
                wasScreenOpen = true;
                closeScreenForJump();
                lastJumpCloseAttempt = now;
                jumpStartTime = now + 3000;
            } else {
                wasScreenOpen = false;
                jumpTicksRemaining = 30;
                scheduleNextJump();
            }
        }
    }

    private static void closeScreenForJump() {
        if (mc.player != null) {
            mc.player.closeHandledScreen();
        }
        if (mc.currentScreen != null) {
            mc.setScreen(null);
        }
    }

    private static void resetAntiAfkState() {
        nextJumpTime = 0;
        jumpTicksRemaining = 0;
        wasScreenOpen = false;
        jumpStartTime = 0;
        lastJumpCloseAttempt = 0;
        reopenTime = 0;
    }

    private static void scheduleNextJump() {
        long min = 120000;
        long max = 150000;
        nextJumpTime = System.currentTimeMillis() + min + (long) (random.nextDouble() * (max - min));
    }


}