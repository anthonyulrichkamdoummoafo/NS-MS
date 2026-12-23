package com.nsms.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Human-readable permission labels derived from assigned roles. */
public final class PermissionCatalog {
    private PermissionCatalog() {}

    public static List<String> forRoles(List<String> roles) {
        Set<String> perms = new LinkedHashSet<>();
        if (roles == null || roles.isEmpty()) {
            perms.add("Sign in only");
            return new ArrayList<>(perms);
        }
        for (String role : roles) {
            switch (role) {
                case "ADMIN" -> {
                    perms.add("Full system administration");
                    perms.add("Manage academic years, classes & subjects");
                    perms.add("Manage students, parents & teachers");
                    perms.add("Record fees, payments & receipts");
                    perms.add("Import Excel data");
                    perms.add("View dashboards & reports");
                }
                case "SECRETARY" -> {
                    perms.add("Manage academic years, classes & subjects");
                    perms.add("Manage students & parents");
                    perms.add("Assign class teachers");
                    perms.add("Import Excel data");
                    perms.add("View dashboards");
                }
                case "TEACHER" -> {
                    perms.add("View assigned classes & subjects");
                    perms.add("View pupil lists for own classes");
                    perms.add("View dashboards (limited)");
                }
                case "ACCOUNTANT" -> {
                    perms.add("Record fees, payments & receipts");
                    perms.add("View pupil fee balances");
                    perms.add("Email payment summaries");
                    perms.add("View fee dashboards");
                }
                case "VIEWER" -> perms.add("Read-only access to dashboards & lists");
                default -> perms.add("Role: " + role);
            }
        }
        return new ArrayList<>(perms);
    }
}
