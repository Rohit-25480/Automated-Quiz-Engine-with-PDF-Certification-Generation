package com.quiz.controller;

import java.io.IOException;
import java.io.PrintWriter;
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

import com.google.gson.Gson;
import com.quiz.util.DBConnection;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        
        String name = request.getParameter("name");
        String email = request.getParameter("email");
        
        Gson gson = new Gson();
        ResponseMessage responseMessage = new ResponseMessage();
        
        if (name == null || name.trim().isEmpty() || email == null || email.trim().isEmpty()) {
            responseMessage.setSuccess(false);
            responseMessage.setMessage("Name and email are required");
            out.print(gson.toJson(responseMessage));
            return;
        }
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();
            
            // Check if user exists
            String checkSql = "SELECT id FROM users WHERE email = ?";
            pstmt = conn.prepareStatement(checkSql);
            pstmt.setString(1, email);
            rs = pstmt.executeQuery();
            
            int userId;
            if (rs.next()) {
                // User exists
                userId = rs.getInt("id");
            } else {
                // Create new user
                String insertSql = "INSERT INTO users (name, email) VALUES (?, ?)";
                pstmt.close();
                pstmt = conn.prepareStatement(insertSql, PreparedStatement.RETURN_GENERATED_KEYS);
                pstmt.setString(1, name);
                pstmt.setString(2, email);
                pstmt.executeUpdate();
                
                rs = pstmt.getGeneratedKeys();
                if (rs.next()) {
                    userId = rs.getInt(1);
                } else {
                    throw new SQLException("Creating user failed, no ID obtained.");
                }
            }
            
            // Create session
            HttpSession session = request.getSession();
            session.setAttribute("userId", userId);
            session.setAttribute("userName", name);
            session.setAttribute("userEmail", email);
            
            responseMessage.setSuccess(true);
            responseMessage.setMessage("Login successful");
            responseMessage.setUserId(userId);
            responseMessage.setUserName(name);
            
        } catch (SQLException e) {
            e.printStackTrace();
            responseMessage.setSuccess(false);
            responseMessage.setMessage("Database error: " + e.getMessage());
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
                if (conn != null) DBConnection.closeConnection(conn);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        
        out.print(gson.toJson(responseMessage));
        out.flush();
    }
    
    class ResponseMessage {
        private boolean success;
        private String message;
        private int userId;
        private String userName;
        
        // Getters and Setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
    }
}
