package com.finco.dashboard.dto;

import java.util.List;
import java.util.Map;

public record AdminDashboardDto(int exercice, Map<String, DashboardKpi> kpis,
                                Map<String, Long> usersByRole,
                                Map<String, Long> usersByStatus,
                                Map<Integer, Long> accountsByClass,
                                List<AdminDashboardMonthly> entriesByMonth) {
}