package com.arusuvai.dto;

import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record DayCount(String date, long count) {
    }

    public record StatusCount(String status, long count) {
    }

    public record Owner(boolean hasRestaurant,
                        RestaurantDtos.Detail restaurant,
                        long totalReservations, long pendingReservations, long confirmedReservations,
                        long todayReservations, long upcomingReservations, long totalTables,
                        List<StatusCount> byStatus, List<DayCount> last7Days) {
    }

    public record Admin(long totalCustomers, long totalOwners, long totalRestaurants, long activeRestaurants,
                        long totalReservations, long pendingReservations,
                        List<StatusCount> byStatus, List<DayCount> reservationsLast7Days,
                        List<DayCount> registrationsLast7Days,
                        List<AuthDtos.UserDto> recentUsers,
                        List<ReservationDtos.ReservationDto> recentReservations) {
    }
}
