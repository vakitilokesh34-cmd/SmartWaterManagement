package com.smartwater.controller;

import com.smartwater.util.DbConnection;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/dashboardData")
public class DashboardDataServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Fixed MeterID for simulation (John Doe's meter)
        int meterId = 1;

        try (Connection conn = DbConnection.getConnection()) {
            // 1. Get Today's Usage
            BigDecimal todayUsage = BigDecimal.ZERO;
            String todaySql = "SELECT SUM(ConsumptionAmount) as Total FROM Consumption_Log WHERE MeterID = ? AND CAST(Timestamp AS DATE) = CAST(GETDATE() AS DATE)";
            try (PreparedStatement stmt = conn.prepareStatement(todaySql)) {
                stmt.setInt(1, meterId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next() && rs.getBigDecimal("Total") != null) {
                        todayUsage = rs.getBigDecimal("Total");
                    }
                }
            }

            // 2. Get Weekly Usage (Last 7 days)
            BigDecimal weeklyUsage = BigDecimal.ZERO;
            String weekSql = "SELECT SUM(ConsumptionAmount) as Total FROM Consumption_Log WHERE MeterID = ? AND Timestamp >= DATEADD(day, -7, GETDATE())";
            try (PreparedStatement stmt = conn.prepareStatement(weekSql)) {
                stmt.setInt(1, meterId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next() && rs.getBigDecimal("Total") != null) {
                        weeklyUsage = rs.getBigDecimal("Total");
                    }
                }
            }

            // 3. Get Active Alerts Count
            int alertCount = 0;
            String alertSql = "SELECT COUNT(*) as Count FROM Alerts WHERE MeterID = ? AND Status = 'New'";
            try (PreparedStatement stmt = conn.prepareStatement(alertSql)) {
                stmt.setInt(1, meterId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        alertCount = rs.getInt("Count");
                    }
                }
            }

            // 4. Projected Bill (Simple estimation: Monthly Usage * Rate)
            // Currently just using today's usage * 30 * 2.50 as a rough projection for demo
            BigDecimal projectedBill = todayUsage.multiply(new BigDecimal("30")).multiply(new BigDecimal("2.50"));

            // Construct JSON manually
            String jsonResponse = String.format(
                    "{\"todayUsage\": %.2f, \"weeklyUsage\": %.2f, \"projectedBill\": %.2f, \"alertCount\": %d}",
                    todayUsage, weeklyUsage, projectedBill, alertCount);

            response.getWriter().write(jsonResponse);

        } catch (SQLException e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\": \"Database error\"}");
        }
    }
}
