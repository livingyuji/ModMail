package com.livingyuji.modmail.permissions;

import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

/**
 * Authoritative permission and security checker for ModMail.
 * Developed and credited to LivingYuji.
 */
public final class PermissionChecker {

    private PermissionChecker() {}

    /**
     * Checks if a CommandSender has a specific permission node.
     */
    public static boolean hasPermission(CommandSender sender, String node) {
        if (sender == null) return false;
        if (sender instanceof ConsoleCommandSender) return true;
        return sender.hasPermission(node);
    }

    /**
     * CRITICAL SECURITY CHECK:
     * Authoritative operator verification.
     * Only true server operators (player.isOp() == true) or the server Console
     * are granted access to confidential staff complaints.
     *
     * Custom permissions, admin permissions (e.g. modmail.admin), and LuckPerms
     * wildcards CANNOT and MUST NOT bypass this server-authoritative OP check.
     */
    public static boolean isAuthoritativeOp(CommandSender sender) {
        if (sender == null) {
            return false;
        }
        if (sender instanceof ConsoleCommandSender) {
            return true;
        }
        if (sender instanceof Player player) {
            return player.isOp();
        }
        return false;
    }

    public static boolean canUse(CommandSender sender) {
        return hasPermission(sender, PermissionNode.USE);
    }

    public static boolean canCreate(CommandSender sender) {
        return hasPermission(sender, PermissionNode.CREATE);
    }

    public static boolean canReport(CommandSender sender) {
        return hasPermission(sender, PermissionNode.REPORT);
    }

    public static boolean canReportStaff(CommandSender sender) {
        return hasPermission(sender, PermissionNode.REPORT_STAFF);
    }

    public static boolean canViewSelfHistory(CommandSender sender) {
        return hasPermission(sender, PermissionNode.HISTORY_SELF);
    }

    public static boolean isStaff(CommandSender sender) {
        return hasPermission(sender, PermissionNode.STAFF) || isAuthoritativeOp(sender);
    }

    public static boolean canViewTickets(CommandSender sender) {
        return hasPermission(sender, PermissionNode.TICKETS_VIEW) || isStaff(sender);
    }

    public static boolean canClaim(CommandSender sender) {
        return hasPermission(sender, PermissionNode.CLAIM) || isStaff(sender);
    }

    public static boolean canAssign(CommandSender sender) {
        return hasPermission(sender, PermissionNode.ASSIGN) || isStaff(sender);
    }

    public static boolean canReply(CommandSender sender) {
        return hasPermission(sender, PermissionNode.REPLY);
    }

    public static boolean canAddNotes(CommandSender sender) {
        return hasPermission(sender, PermissionNode.NOTES) || isStaff(sender);
    }

    public static boolean canViewReports(CommandSender sender) {
        return hasPermission(sender, PermissionNode.REPORTS_VIEW) || isStaff(sender);
    }

    public static boolean canManageReports(CommandSender sender) {
        return hasPermission(sender, PermissionNode.REPORTS_MANAGE) || isStaff(sender);
    }

    public static boolean canViewOthersHistory(CommandSender sender) {
        return hasPermission(sender, PermissionNode.HISTORY_OTHERS) || isStaff(sender);
    }

    public static boolean isAdmin(CommandSender sender) {
        return hasPermission(sender, PermissionNode.ADMIN) || isAuthoritativeOp(sender);
    }

    public static boolean canReload(CommandSender sender) {
        return hasPermission(sender, PermissionNode.RELOAD) || isAdmin(sender);
    }

    public static boolean canExport(CommandSender sender) {
        return hasPermission(sender, PermissionNode.EXPORT) || isAdmin(sender);
    }

    public static boolean canBackup(CommandSender sender) {
        return hasPermission(sender, PermissionNode.BACKUP) || isAdmin(sender);
    }
}
