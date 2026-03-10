package com.smartwater.controller;

import com.smartwater.util.DbConnection;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/logUsage")
public class UsageServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String meterIdStr = request.getParameter("meterId");
        String readingValueStr = request.getParameter("readingValue");

        if (meterIdStr == null || readingValueStr == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing parameters");
            return;
        }

        int meterId = Integer.parseInt(meterIdStr);
        BigDecimal currentReading = new BigDecimal(readingValueStr);

        try (Connection conn = DbConnection.getConnection()) {
            // 1. Get Previous Reading
            BigDecimal previousReading = BigDecimal.ZERO;
            String prevSql = "SELECT TOP 1 ReadingValue FROM Consumption_Log WHERE MeterID = ? ORDER BY Timestamp DESC";
            PreparedStatement prevStmt = conn.prepareStatement(prevSql);
            prevStmt.setInt(1, meterId);
            ResultSet rs = prevStmt.executeQuery();
            if (rs.next()) {
                previousReading = rs.getBigDecimal("ReadingValue");
            }

            // 2. Calculate Consumption
            BigDecimal consumption = currentReading.subtract(previousReading);
            if (consumption.compareTo(BigDecimal.ZERO) < 0) {
                // Meter rollover or error? Assuming error for now or just set to 0
                consumption = BigDecimal.ZERO;
            }

            // 3. Insert Log
            String insertSql = "INSERT INTO Consumption_Log (MeterID, Timestamp, ReadingValue, ConsumptionAmount) VALUES (?, CURRENT_TIMESTAMP, ?, ?)";
            PreparedStatement insertStmt = conn.prepareStatement(insertSql);
            insertStmt.setInt(1, meterId);
            insertStmt.setBigDecimal(2, currentReading);
            insertStmt.setBigDecimal(3, consumption);
            insertStmt.executeUpdate();

            // 4. Check for Spike (Simple Logic: > 2x average of last 5 readings)
            checkAndAlertSpike(conn, meterId, consumption);

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write("Usage logged successfully. Consumption: " + consumption);

        } catch (SQLException e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database Error");
        }
    }

    private void checkAndAlertSpike(Connection conn, int meterId, BigDecimal currentConsumption) throws SQLException {
        // Calculate average of last 5 distinct readings excluding current one
        String avgSql = "SELECT AVG(ConsumptionAmount) as AvgConsumption FROM (SELECT TOP 5 ConsumptionAmount FROM Consumption_Log WHERE MeterID = ? ORDER BY Timestamp DESC) as RecentLogs";
        PreparedStatement avgStmt = conn.prepareStatement(avgSql);
        avgStmt.setInt(1, meterId);
        ResultSet rs = avgStmt.executeQuery();

        if (rs.next()) {
            BigDecimal avg = rs.getBigDecimal("AvgConsumption");
            if (avg != null && avg.compareTo(BigDecimal.ZERO) > 0) {
                // Threshold: 200% of average (2x) AND raw value > 10 (to avoid alerts on small
                // variance)
                BigDecimal threshold = avg.multiply(new BigDecimal("2.0"));

                if (currentConsumption.compareTo(threshold) > 0
                        && currentConsumption.compareTo(new BigDecimal("10")) > 0) {
                    // Create Alert
                    String alertSql = "INSERT INTO Alerts (MeterID, AlertType, Message, Status, Timestamp) VALUES (?, 'HighUsage', ?, 'New', CURRENT_TIMESTAMP)";
                    PreparedStatement alertStmt = conn.prepareStatement(alertSql);
                    alertStmt.setInt(1, meterId);
                    alertStmt.setString(2, "Spike detected: " + currentConsumption + "L (Avg: " + avg + "L)");
                    alertStmt.executeUpdate();
                }
            }
        }
    }
}
