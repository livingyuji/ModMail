package com.livingyuji.modmail;

import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.services.InputSessionService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class InputSessionTest {

    @Test
    @DisplayName("Input session lifecycle and cancellation function properly")
    void testSessionLifecycle() {
        ModMailConfig config = new ModMailConfig(Logger.getLogger("TestLogger"));
        MessageConfig messages = new MessageConfig();
        InputSessionService service = new InputSessionService(config, messages);

        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("TestUser");

        AtomicBoolean executed = new AtomicBoolean(false);
        service.startSession(player, InputSessionService.InputType.TICKET_DESCRIPTION, null, null, "Prompt", text -> {
            executed.set(true);
        });

        assertTrue(service.hasActiveSession(uuid), "Session should be active after start.");

        // Cancel session
        boolean cancelled = service.cancelSession(player);
        assertTrue(cancelled, "Cancel session must succeed.");
        assertFalse(service.hasActiveSession(uuid), "Session should no longer be active after cancellation.");
        assertFalse(executed.get(), "Callback must not be executed after cancellation.");
    }

    @Test
    @DisplayName("Expired input session is automatically detected and removed")
    void testSessionExpiration() {
        ModMailConfig config = new ModMailConfig(Logger.getLogger("TestLogger"));
        MessageConfig messages = new MessageConfig();
        InputSessionService service = new InputSessionService(config, messages);

        UUID uuid = UUID.randomUUID();
        // Create an already-expired session by passing negative timeout
        InputSessionService.InputSession session = new InputSessionService.InputSession(
                uuid, InputSessionService.InputType.TICKET_DESCRIPTION, null, null, -10, text -> {}
        );

        assertTrue(session.isExpired(), "Session with negative timeout should be expired.");
    }
}
