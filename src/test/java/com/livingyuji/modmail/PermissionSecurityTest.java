package com.livingyuji.modmail;

import com.livingyuji.modmail.permissions.PermissionChecker;
import com.livingyuji.modmail.permissions.PermissionNode;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class PermissionSecurityTest {

    @Test
    @DisplayName("Non-OP player is strictly denied from staff reports even with admin permissions")
    void testNonOpCannotAccessStaffReports() {
        Player nonOp = mock(Player.class);
        when(nonOp.isOp()).thenReturn(false);

        // Granting standard and administrative permissions
        when(nonOp.hasPermission(PermissionNode.ADMIN)).thenReturn(true);
        when(nonOp.hasPermission(PermissionNode.STAFF)).thenReturn(true);
        when(nonOp.hasPermission(PermissionNode.HISTORY_OTHERS)).thenReturn(true);
        when(nonOp.hasPermission("*")).thenReturn(true);

        // CRITICAL INVARIANT: Non-OP must NEVER be granted authoritative OP access!
        assertFalse(PermissionChecker.isAuthoritativeOp(nonOp),
                "Security Failure: Non-OP player with admin permission bypassed authoritative OP check!");
    }

    @Test
    @DisplayName("True server operator is granted authoritative OP access")
    void testTrueOpAllowed() {
        Player opPlayer = mock(Player.class);
        when(opPlayer.isOp()).thenReturn(true);

        assertTrue(PermissionChecker.isAuthoritativeOp(opPlayer),
                "True operator must pass authoritative OP check.");
    }

    @Test
    @DisplayName("Console command sender is granted authoritative OP access")
    void testConsoleAllowed() {
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        assertTrue(PermissionChecker.isAuthoritativeOp(console),
                "Console must have authoritative OP access.");
    }

    @Test
    @DisplayName("Permissions check correctly delegates to sender.hasPermission")
    void testStandardPermissionChecking() {
        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(false);
        when(player.hasPermission(PermissionNode.CREATE)).thenReturn(true);
        when(player.hasPermission(PermissionNode.ADMIN)).thenReturn(false);

        assertTrue(PermissionChecker.canCreate(player));
        assertFalse(PermissionChecker.isAdmin(player));
    }
}
