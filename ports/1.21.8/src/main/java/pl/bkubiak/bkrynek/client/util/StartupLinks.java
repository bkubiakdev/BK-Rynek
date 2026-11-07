package pl.bkubiak.bkrynek.client.util;

import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.util.Util;
import org.slf4j.LoggerFactory;
import pl.bkubiak.bkrynek.client.market.clean.ClientAsyncExecutor;

public final class StartupLinks {
    private static final AtomicBoolean OPENED = new AtomicBoolean();
    private static final URI[] LINKS = {
        URI.create("https://bkubiak.dev/mods"),
        URI.create("https://dc.bkubiak.dev")
    };

    private StartupLinks() {
    }

    public static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (Boolean.getBoolean("bkrynek.guiSmoke") || Boolean.getBoolean("bkrynek.parity")
                    || !OPENED.compareAndSet(false, true)) return;
            ClientAsyncExecutor.execute(() -> {
                for (URI link : LINKS) {
                    try {
                        Util.getOperatingSystem().open(link);
                    } catch (RuntimeException error) {
                        LoggerFactory.getLogger("BK-Rynek").warn("Could not open {}", link, error);
                    }
                }
            });
        });
    }
}
