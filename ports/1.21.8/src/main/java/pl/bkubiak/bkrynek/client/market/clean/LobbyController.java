package pl.bkubiak.bkrynek.client.market.clean;



import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

import java.util.List;

public final class LobbyController {

    private volatile long generation;
    private boolean guiScanPending = false;
    private long lastActionMs = 0;
    private boolean flowRunning = false;
    public boolean isAutoReconnectedContext = false;

    private MoveState currentState = MoveState.IDLE;
    private int stateTicks = 0;
    private float initialYaw = 0;
    private float initialPitch = 0;

    private Runnable onFlowComplete;

    private enum MoveState {
        IDLE, START_WAIT, WALK_SHORT, STOP_WAIT, WALK_LONG, CLICK_COMPASS
    }

    public LobbyController() {
    }

    public void setOnFlowComplete(Runnable callback) {
        this.onFlowComplete = callback;
    }


    public void startLobbyFlow() {
        if (flowRunning)
            return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            initialYaw = client.player.getYaw();
            initialPitch = client.player.getPitch();
        }
        flowRunning = true;
        currentState = MoveState.START_WAIT;
        stateTicks = 20;
    }

    public void onAutoReconnectComplete() {
        stopAll();
        isAutoReconnectedContext = true;
        startLobbyFlow();
    }

    public void stopAll() {
        generation++;
        flowRunning = false;
        currentState = MoveState.IDLE;
        stateTicks = 0;
        guiScanPending = false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.options != null) {
            client.options.forwardKey.setPressed(false);
        }
    }

    public boolean isFlowRunning() {
        return flowRunning;
    }


    public void onTick() {
        if (!flowRunning)
            return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null) {
            if (client.options != null) {
                client.options.forwardKey.setPressed(false);
            }
            return;
        }

        if (stateTicks > 0) {
            stateTicks--;

            if (currentState == MoveState.WALK_SHORT || currentState == MoveState.WALK_LONG) {
                client.options.forwardKey.setPressed(true);

                if (currentState == MoveState.WALK_LONG) {
                    float yawOffset = (float) Math.sin(stateTicks * 0.2) * 10.0f;
                    float pitchOffset = (float) Math.cos(stateTicks * 0.1) * 5.0f;
                    client.player.setYaw(initialYaw + yawOffset);
                    client.player.setPitch(initialPitch + pitchOffset);
                }
            } else {
                client.options.forwardKey.setPressed(false);
            }

            if (stateTicks == 0) {
                switch (currentState) {
                    case START_WAIT:
                        currentState = MoveState.WALK_SHORT;
                        stateTicks = 20;
                        break;
                    case WALK_SHORT:
                        currentState = MoveState.STOP_WAIT;
                        stateTicks = 20;
                        break;
                    case STOP_WAIT:
                        if (client.player != null) {
                            initialYaw = client.player.getYaw();
                            initialPitch = client.player.getPitch();
                        }
                        currentState = MoveState.WALK_LONG;
                        stateTicks = 80;
                        break;
                    case WALK_LONG:
                        client.options.forwardKey.setPressed(false);
                        if (client.player != null) {
                            client.player.setYaw(initialYaw);
                            client.player.setPitch(initialPitch);
                        }
                        currentState = MoveState.IDLE;
                        break;
                    case CLICK_COMPASS:
                        if (client.player != null && client.interactionManager != null) {
                            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                            client.player.swingHand(Hand.MAIN_HAND);
                        }
                        guiScanPending = true;
                        lastActionMs = System.currentTimeMillis();
                        currentState = MoveState.IDLE;
                        break;
                    default:
                        break;
                }
            }
        }
    }


    public void onChatMessage(Text message, boolean overlay) {
        String text = message.getString().toLowerCase();

        if (overlay && (text.contains("weryfikacja pozycji") || text.contains("zacznij")
                || text.contains("porusza"))) {
            if (!isAutoReconnectedContext)
                return;
            startLobbyFlow();
            return;
        }

        if (!flowRunning)
            return;

        if (text.contains("trwa przenoszenie")) {
            stopAll();
            return;
        }

        if (text.contains("wyboru trybu") || text.contains("wybierz tryb")
                || text.contains("wybierz serwer") || text.contains("zapraszam do wyboru")
                || text.contains("zweryfikowano czynnik zaufania")) {
            useCompass();
        }
    }


    private void useCompass() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null)
            return;

        currentState = MoveState.IDLE;
        stateTicks = 0;
        if (client.options != null)
            client.options.forwardKey.setPressed(false);

        client.execute(() -> {
            int compassSlot = -1;
            for (int i = 0; i < 9; i++) {
                if (client.player.getInventory().getStack(i).isOf(Items.COMPASS)) {
                    compassSlot = i;
                    break;
                }
            }
            if (compassSlot != -1) {
                client.player.getInventory().setSelectedSlot(compassSlot);
                currentState = MoveState.CLICK_COMPASS;
                stateTicks = 10;
            }
        });
    }


    public void onScreenRender(Text title, ScreenHandler handler, List<Slot> slots) {
        boolean canClick = (flowRunning && guiScanPending) || isAutoReconnectedContext;
        if (!canClick || System.currentTimeMillis() - lastActionMs < 500)
            return;

        for (Slot slot : slots) {
            if (slot.id > 53)
                continue;
            if (!slot.hasStack())
                continue;
            ItemStack stack = slot.getStack();
            String name = stack.getName().getString().toLowerCase();
            if (stack.isOf(Items.RED_DYE) || name.contains("anarchia")) {
                MinecraftClient client = MinecraftClient.getInstance();
                client.interactionManager.clickSlot(handler.syncId, slot.id, 0,
                        SlotActionType.PICKUP, client.player);
                guiScanPending = false;
                flowRunning = false;
                isAutoReconnectedContext = false;
                lastActionMs = System.currentTimeMillis();

                long expectedGeneration=generation;
                ClientAsyncExecutor.execute(() -> {
                    try {
                        Thread.sleep(8000);
                        client.execute(() -> {
                            if (generation==expectedGeneration && client.player != null && onFlowComplete != null) {
                                onFlowComplete.run();
                            }
                        });
                    } catch (InterruptedException ignored) {
                    }
                });
                break;
            }
        }
    }

    public boolean shouldForceForward() {
        return flowRunning
                && (currentState == MoveState.WALK_SHORT || currentState == MoveState.WALK_LONG)
                && stateTicks > 0;
    }

    public void reset() {
        stopAll();
        isAutoReconnectedContext = false;
    }
}
