package com.cityfix.backend.requests.service;

import com.cityfix.backend.requests.entity.ServiceRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class ServiceRequestCsvExporter {

    private static final String HEADER = "ID,Title,Status,Priority,Category,District,Address,"
            + "Citizen,Employee,ResolutionNote,CreatedAt,UpdatedAt\r\n";

    private ServiceRequestCsvExporter() {
    }

    public static byte[] toCsvBytes(List<ServiceRequest> requests) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append(HEADER);
        for (ServiceRequest req : requests) {
            sb.append(csvCell(String.valueOf(req.getId()))).append(',')
                    .append(csvCell(req.getTitle())).append(',')
                    .append(csvCell(req.getStatus().name())).append(',')
                    .append(csvCell(req.getPriority().name())).append(',')
                    .append(csvCell(req.getCategory().getName())).append(',')
                    .append(csvCell(req.getDistrict().getName())).append(',')
                    .append(csvCell(req.getAddress())).append(',')
                    .append(csvCell(req.getCitizen().getName())).append(',')
                    .append(csvCell(req.getEmployee() != null ? req.getEmployee().getName() : "")).append(',')
                    .append(csvCell(req.getResolutionNote())).append(',')
                    .append(csvCell(req.getCreatedAt().toString())).append(',')
                    .append(csvCell(req.getUpdatedAt().toString()))
                    .append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    static String csvCell(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String sanitized = neutralizeFormula(raw);
        boolean needsQuoting = sanitized.contains(",")
                || sanitized.contains("\"")
                || sanitized.contains("\n")
                || sanitized.contains("\r");
        if (!needsQuoting) {
            return sanitized;
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }

    private static String neutralizeFormula(String value) {
        char first = value.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            return "'" + value;
        }
        return value;
    }
}
