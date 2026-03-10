package com.smartwater.controller;

import com.smartwater.util.DbConnection;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/billing")
public class BillingServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final BigDecimal RATE_PER_UNIT = new BigDecimal("2.50");

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String userIdStr = request.getParameter("userId");
        String meterIdStr = request.getParameter("meterId");

        if (userIdStr == null || meterIdStr == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing userId or meterId");
            return;
        }

        int userId = Integer.parseInt(userIdStr);
        int meterId = Integer.parseInt(meterIdStr);

        // Calculate bill for current month
        LocalDate now = LocalDate.now();
        LocalDate startOfMonth = now.withDayOfMonth(1);
        LocalDate endOfMonth = now.withDayOfMonth(now.lengthOfMonth());

        try (Connection conn = DbConnection.getConnection()) {
            // 1. Calculate Total Consumption for the period
            String sumSql = "SELECT SUM(ConsumptionAmount) as TotalUsage FROM Consumption_Log WHERE MeterID = ? AND Timestamp BETWEEN ? AND ?";
            PreparedStatement sumStmt = conn.prepareStatement(sumSql);
            sumStmt.setInt(1, meterId);
            sumStmt.setDate(2, Date.valueOf(startOfMonth));
            sumStmt.setDate(3, Date.valueOf(endOfMonth));
            ResultSet rs = sumStmt.executeQuery();

            BigDecimal totalUsage = BigDecimal.ZERO;
            if (rs.next()) {
                totalUsage = rs.getBigDecimal("TotalUsage");
                if (totalUsage == null)
                    totalUsage = BigDecimal.ZERO;
            }

            // 2. Calculate Amount Due
            BigDecimal amountDue = totalUsage.multiply(RATE_PER_UNIT);

            // 3. Insert or Update Billing Record
            // Check if bill already exists for this period
            String checkSql = "SELECT BillID FROM Billing WHERE MeterID = ? AND PeriodStart = ? AND PeriodEnd = ?";
            PreparedStatement checkStmt = conn.prepareStatement(checkSql);
            checkStmt.setInt(1, meterId);
            checkStmt.setDate(2, Date.valueOf(startOfMonth));
            checkStmt.setDate(3, Date.valueOf(endOfMonth));
            ResultSet checkRs = checkStmt.executeQuery();

            if (checkRs.next()) {
                // Update existing
                String updateSql = "UPDATE Billing SET TotalConsumption = ?, AmountDue = ?, GeneratedAt = GETDATE() WHERE BillID = ?";
                PreparedStatement updateStmt = conn.prepareStatement(updateSql);
                updateStmt.setBigDecimal(1, totalUsage);
                updateStmt.setBigDecimal(2, amountDue);
                updateStmt.setInt(3, checkRs.getInt("BillID"));
                updateStmt.executeUpdate();
            } else {
                // Insert new
                String insertSql = "INSERT INTO Billing (UserID, MeterID, PeriodStart, PeriodEnd, TotalConsumption, RatePerUnit, AmountDue, PaymentStatus, GeneratedAt) VALUES (?, ?, ?, ?, ?, ?, ?, 'Pending', GETDATE())";
                PreparedStatement insertStmt = conn.prepareStatement(insertSql);
                insertStmt.setInt(1, userId);
                insertStmt.setInt(2, meterId);
                insertStmt.setDate(3, Date.valueOf(startOfMonth));
                insertStmt.setDate(4, Date.valueOf(endOfMonth));
                insertStmt.setBigDecimal(5, totalUsage);
                insertStmt.setBigDecimal(6, RATE_PER_UNIT);
                insertStmt.setBigDecimal(7, amountDue);
                insertStmt.executeUpdate();
            }

            response.getWriter()
                    .write("Billing generated successfully. Total Usage: " + totalUsage + "L, Amount: $" + amountDue);

        } catch (SQLException e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database Error");
        }
    }
}
