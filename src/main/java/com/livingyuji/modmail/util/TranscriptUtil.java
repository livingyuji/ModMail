package com.livingyuji.modmail.util;

import com.livingyuji.modmail.models.CaseNote;
import com.livingyuji.modmail.models.PlayerReport;
import com.livingyuji.modmail.models.StaffReport;
import com.livingyuji.modmail.models.StatusHistoryEntry;
import com.livingyuji.modmail.models.Ticket;
import com.livingyuji.modmail.models.TicketMessage;

import java.util.List;

public final class TranscriptUtil {

    private TranscriptUtil() {}

    public static String buildTicketTranscript(Ticket ticket, List<TicketMessage> messages, List<CaseNote> notes, List<StatusHistoryEntry> history, boolean includeInternal) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append("                          MODMAIL TICKET TRANSCRIPT                             \n");
        sb.append("                     ModMail v1.0.0 — Created by LivingYuji                     \n");
        sb.append("================================================================================\n\n");

        sb.append("Ticket ID:       ").append(ticket.getId()).append("\n");
        sb.append("Owner:           ").append(ticket.getOwnerName()).append(" (").append(ticket.getOwnerUuid()).append(")\n");
        sb.append("Category:        ").append(ticket.getCategory().getDisplayName()).append("\n");
        sb.append("Priority:        ").append(ticket.getPriority().getDisplayName()).append("\n");
        sb.append("Status:          ").append(ticket.getStatus().getDisplayName()).append("\n");
        sb.append("Assigned Staff:  ").append(ticket.getAssignedStaffName() != null ? ticket.getAssignedStaffName() : "Unassigned").append("\n");
        sb.append("Created At:      ").append(TimeUtil.formatDate(ticket.getCreatedAt())).append("\n");
        sb.append("Updated At:      ").append(TimeUtil.formatDate(ticket.getUpdatedAt())).append("\n");
        if (ticket.getClosedAt() > 0) {
            sb.append("Closed At:       ").append(TimeUtil.formatDate(ticket.getClosedAt())).append("\n");
        }
        sb.append("\nInitial Description:\n");
        sb.append("  ").append(ticket.getInitialMessage()).append("\n\n");

        sb.append("-------------------------------- CONVERSATION ----------------------------------\n");
        if (messages == null || messages.isEmpty()) {
            sb.append("  (No messages recorded)\n");
        } else {
            for (TicketMessage msg : messages) {
                if (!includeInternal && !msg.getMessageType().isVisibleToPlayer()) {
                    continue; // Skip internal notes for public/player view
                }
                sb.append("[").append(TimeUtil.formatDate(msg.getTimestamp())).append("] ");
                sb.append("[").append(msg.getMessageType().getDisplayName()).append("] ");
                sb.append(msg.getSenderName()).append(": ");
                sb.append(msg.getContent()).append("\n");
            }
        }

        if (includeInternal && notes != null && !notes.isEmpty()) {
            sb.append("\n------------------------------ INTERNAL STAFF NOTES ----------------------------\n");
            for (CaseNote note : notes) {
                sb.append("[").append(TimeUtil.formatDate(note.getTimestamp())).append("] ");
                sb.append(note.getAuthorName()).append(": ");
                sb.append(note.getNote()).append("\n");
            }
        }

        if (history != null && !history.isEmpty()) {
            sb.append("\n-------------------------------- STATUS HISTORY --------------------------------\n");
            for (StatusHistoryEntry entry : history) {
                sb.append("[").append(TimeUtil.formatDate(entry.getTimestamp())).append("] ");
                sb.append(entry.getActorName()).append(" changed status from ");
                sb.append(entry.getPreviousStatus()).append(" to ").append(entry.getNewStatus());
                if (entry.getReason() != null && !entry.getReason().isEmpty()) {
                    sb.append(" (Reason: ").append(entry.getReason()).append(")");
                }
                sb.append("\n");
            }
        }

        sb.append("\n================================================================================\n");
        sb.append("                          END OF TICKET TRANSCRIPT                              \n");
        sb.append("================================================================================\n");
        return sb.toString();
    }

    public static String buildReportTranscript(PlayerReport report, List<CaseNote> notes, List<StatusHistoryEntry> history) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append("                       MODMAIL PLAYER REPORT TRANSCRIPT                         \n");
        sb.append("                     ModMail v1.0.0 — Created by LivingYuji                     \n");
        sb.append("================================================================================\n\n");

        sb.append("Report ID:       ").append(report.getId()).append("\n");
        sb.append("Reporter:        ").append(report.getReporterName()).append(" (").append(report.getReporterUuid()).append(")\n");
        sb.append("Accused Player:  ").append(report.getAccusedName()).append(report.getAccusedUuid() != null ? " (" + report.getAccusedUuid() + ")" : "").append("\n");
        sb.append("Category:        ").append(report.getCategory().getDisplayName()).append("\n");
        sb.append("Priority:        ").append(report.getPriority().getDisplayName()).append("\n");
        sb.append("Status:          ").append(report.getStatus().getDisplayName()).append("\n");
        sb.append("Investigator:    ").append(report.getAssignedStaffName() != null ? report.getAssignedStaffName() : "Unassigned").append("\n");
        sb.append("Incident Time:   ").append(report.getIncidentTime() != null ? report.getIncidentTime() : "Unspecified").append("\n");
        sb.append("Witnesses:       ").append(report.getWitnessNames() != null ? report.getWitnessNames() : "None").append("\n");
        sb.append("Evidence URL:    ").append(report.getEvidenceUrl() != null ? report.getEvidenceUrl() : "None").append("\n");
        sb.append("Created At:      ").append(TimeUtil.formatDate(report.getCreatedAt())).append("\n");
        sb.append("Updated At:      ").append(TimeUtil.formatDate(report.getUpdatedAt())).append("\n");

        if (report.getActionTaken() != null && !report.getActionTaken().isEmpty()) {
            sb.append("Action Taken:    ").append(report.getActionTaken()).append("\n");
        }

        sb.append("\nDescription of Incident:\n");
        sb.append("  ").append(report.getDescription()).append("\n\n");

        if (notes != null && !notes.isEmpty()) {
            sb.append("---------------------------- INVESTIGATION NOTES -------------------------------\n");
            for (CaseNote note : notes) {
                sb.append("[").append(TimeUtil.formatDate(note.getTimestamp())).append("] ");
                sb.append(note.getAuthorName()).append(": ");
                sb.append(note.getNote()).append("\n");
            }
        }

        if (history != null && !history.isEmpty()) {
            sb.append("\n-------------------------------- STATUS HISTORY --------------------------------\n");
            for (StatusHistoryEntry entry : history) {
                sb.append("[").append(TimeUtil.formatDate(entry.getTimestamp())).append("] ");
                sb.append(entry.getActorName()).append(" transitioned status from ");
                sb.append(entry.getPreviousStatus()).append(" to ").append(entry.getNewStatus());
                if (entry.getReason() != null && !entry.getReason().isEmpty()) {
                    sb.append(" (Reason: ").append(entry.getReason()).append(")");
                }
                sb.append("\n");
            }
        }

        sb.append("\n================================================================================\n");
        sb.append("                          END OF REPORT TRANSCRIPT                              \n");
        sb.append("================================================================================\n");
        return sb.toString();
    }

    public static String buildStaffReportTranscript(StaffReport report, List<CaseNote> notes, List<StatusHistoryEntry> history) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append("                 CONFIDENTIAL STAFF COMPLAINT TRANSCRIPT                        \n");
        sb.append("          RESTRICTED ACCESS — AUTHORIZED OPERATORS ONLY (OP-ONLY)               \n");
        sb.append("                     ModMail v1.0.0 — Created by LivingYuji                     \n");
        sb.append("================================================================================\n\n");

        sb.append("Staff Report ID: ").append(report.getId()).append("\n");
        sb.append("Reporter:        ").append(report.getReporterName()).append(" (").append(report.getReporterUuid()).append(")\n");
        sb.append("Accused Staff:   ").append(report.getAccusedStaffName()).append("\n");
        sb.append("Category:        ").append(report.getCategory()).append("\n");
        sb.append("Status:          ").append(report.getStatus().getDisplayName()).append("\n");
        sb.append("Reviewing OP:    ").append(report.getAssignedOpName() != null ? report.getAssignedOpName() : "Unassigned").append("\n");
        sb.append("Incident Time:   ").append(report.getIncidentTime() != null ? report.getIncidentTime() : "Unspecified").append("\n");
        sb.append("Witnesses:       ").append(report.getWitnessNames() != null ? report.getWitnessNames() : "None").append("\n");
        sb.append("Evidence URL:    ").append(report.getEvidenceUrl() != null ? report.getEvidenceUrl() : "None").append("\n");
        sb.append("Created At:      ").append(TimeUtil.formatDate(report.getCreatedAt())).append("\n");
        sb.append("Updated At:      ").append(TimeUtil.formatDate(report.getUpdatedAt())).append("\n");

        if (report.getResolutionNote() != null && !report.getResolutionNote().isEmpty()) {
            sb.append("Resolution Note: ").append(report.getResolutionNote()).append("\n");
        }

        sb.append("\nComplaint Description:\n");
        sb.append("  ").append(report.getDescription()).append("\n\n");

        if (notes != null && !notes.isEmpty()) {
            sb.append("---------------------------- OP CONFIDENTIAL NOTES -----------------------------\n");
            for (CaseNote note : notes) {
                sb.append("[").append(TimeUtil.formatDate(note.getTimestamp())).append("] ");
                sb.append(note.getAuthorName()).append(": ");
                sb.append(note.getNote()).append("\n");
            }
        }

        if (history != null && !history.isEmpty()) {
            sb.append("\n-------------------------------- STATUS HISTORY --------------------------------\n");
            for (StatusHistoryEntry entry : history) {
                sb.append("[").append(TimeUtil.formatDate(entry.getTimestamp())).append("] ");
                sb.append(entry.getActorName()).append(" transitioned status from ");
                sb.append(entry.getPreviousStatus()).append(" to ").append(entry.getNewStatus());
                if (entry.getReason() != null && !entry.getReason().isEmpty()) {
                    sb.append(" (Reason: ").append(entry.getReason()).append(")");
                }
                sb.append("\n");
            }
        }

        sb.append("\n================================================================================\n");
        sb.append("                     END OF CONFIDENTIAL TRANSCRIPT                             \n");
        sb.append("================================================================================\n");
        return sb.toString();
    }
}
