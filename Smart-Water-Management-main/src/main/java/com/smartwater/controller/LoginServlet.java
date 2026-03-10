package com.smartwater.controller;

import com.smartwater.util.DbConnection;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String passwordHash = request.getParameter("password"); // In real app, hash this before comparing!

        try (Connection conn = DbConnection.getConnection()) {
            // Check User
            String sql = "SELECT UserID, RoleID FROM Users WHERE Username = ? AND PasswordHash = ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, username);
            pstmt.setString(2, passwordHash);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                // Login Success
                HttpSession session = request.getSession();
                session.setAttribute("userID", rs.getInt("UserID"));
                session.setAttribute("roleID", rs.getInt("RoleID"));
                session.setAttribute("username", username);
                response.sendRedirect("dashboard.html");
            } else {
                // Login Failed - Create Alert
                logUnauthorizedAccess(username);
                response.sendRedirect("login.html?error=InvalidCredentials");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            response.sendRedirect("login.html?error=DatabaseError");
        }
    }

    private void logUnauthorizedAccess(String username) {
        // Log to Alerts table
        // Note: Alerts are typically bound to a MeterID. For login failures, we might
        // not have a MeterID.
        // Assuming we might have a 'System' meter or using a placeholder, or the schema
        // strictly requires MeterID.
        // If Schema requires MeterID NOT NULL, we need a strategy.
        // Strategy: Lookup MeterID associated with Username if possible, otherwise use
        // a default '0' or system meter if exists.
        // For this assignment, I'll try to find a meter for the user, or default to 1
        // just to satisfy FK.
        // Or better, catch the case where we can't log it to DB if MeterID is strict.

        try (Connection conn = DbConnection.getConnection()) {
            // Try to find a meter ID for this username to attach alert to, if user exists
            // but wrong pass
            int meterId = 1; // Default fallback to ensure insert works for assignment purposes

            String userSql = "SELECT MeterID FROM Water_Meter wm JOIN Users u ON wm.UserID = u.UserID WHERE u.Username = ?";
            PreparedStatement userStmt = conn.prepareStatement(userSql);
            userStmt.setString(1, username);
            ResultSet userRs = userStmt.executeQuery();
            if (userRs.next()) {
                meterId = userRs.getInt("MeterID");
            }

            String alertSql = "INSERT INTO Alerts (MeterID, AlertType, Message, Status) VALUES (?, 'Tamper', ?, 'New')";
            PreparedStatement pstmt = conn.prepareStatement(alertSql);
            pstmt.setInt(1, meterId);
            pstmt.setString(2, "Unauthorized login attempt for user: " + username);
            pstmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
