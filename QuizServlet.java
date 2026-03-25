package com.quiz.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.google.gson.Gson;
import com.quiz.util.DBConnection;

@WebServlet("/quiz")
public class QuizServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        String countParam = request.getParameter("count");
        int count = 10;
        if (countParam != null && !countParam.isEmpty()) {
            try {
                count = Integer.parseInt(countParam);
                if (count <= 0) count = 10;
            } catch (NumberFormatException e) {
                count = 10;
            }
        }

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();
            String sql = "SELECT id, text, optionA, optionB, optionC, optionD FROM questions ORDER BY RAND() LIMIT ?";
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, count);
            rs = pstmt.executeQuery();

            List<Question> questions = new ArrayList<>();
            while (rs.next()) {
                Question q = new Question();
                q.setId(rs.getInt("id"));
                q.setText(rs.getString("text"));
                q.setOptionA(rs.getString("optionA"));
                q.setOptionB(rs.getString("optionB"));
                q.setOptionC(rs.getString("optionC"));
                q.setOptionD(rs.getString("optionD"));
                questions.add(q);
            }
            out.print(new Gson().toJson(questions));

        } catch (SQLException e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"error\": \"Database error: " + e.getMessage() + "\"}");
        } finally {
            closeAll(rs, pstmt, conn);
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        String answersJson = request.getParameter("answers");
        String userId      = request.getParameter("userId");

        // Parse ALL body params so answer0, answer1 … are also captured
        Map<String, String> bodyParams = new HashMap<>();

        if (answersJson == null || userId == null) {
            try {
                StringBuilder sb = new StringBuilder();
                String line;
                BufferedReader reader = request.getReader();
                while ((line = reader.readLine()) != null) sb.append(line);

                for (String pair : sb.toString().split("&")) {
                    String[] kv = pair.split("=", 2);
                    if (kv.length == 2) {
                        String key   = java.net.URLDecoder.decode(kv[0], "UTF-8");
                        String value = java.net.URLDecoder.decode(kv[1], "UTF-8");
                        bodyParams.put(key, value);
                    }
                }

                if (userId      == null) userId      = bodyParams.get("userId");
                if (answersJson == null) answersJson = bodyParams.get("answers");

            } catch (Exception e) {
                System.err.println("Error parsing request body: " + e.getMessage());
            }
        }

        if (answersJson == null || userId == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"error\",\"message\":\"Missing required parameters\"}");
            return;
        }

        Connection conn  = null;
        PreparedStatement pstmt = null;
        ResultSet rs     = null;

        try {
            Gson gson = new Gson();
            int[] questionIds  = gson.fromJson(answersJson, int[].class);
            int   correctCount = 0;
            int   total        = questionIds.length;

            conn = DBConnection.getConnection();

            for (int i = 0; i < questionIds.length; i++) {

                // Try getParameter first, then fall back to parsed bodyParams
                String userAnswer = request.getParameter("answer" + i);
                if (userAnswer == null) userAnswer = bodyParams.get("answer" + i);

                if (userAnswer == null) continue;

                String sql = "SELECT correct_ans FROM questions WHERE id = ?";
                pstmt = conn.prepareStatement(sql);
                pstmt.setInt(1, questionIds[i]);
                rs = pstmt.executeQuery();

                if (rs.next()) {
                    if (userAnswer.equalsIgnoreCase(rs.getString("correct_ans"))) {
                        correctCount++;
                    }
                }

                rs.close();
                pstmt.close();
                rs    = null;
                pstmt = null;
            }

            double percentage = (total > 0) ? ((double) correctCount / total * 100) : 0;
            int    userIdInt  = Integer.parseInt(userId.trim());

            String insertSql = "INSERT INTO scores (user_id, score, total_questions, percentage) VALUES (?, ?, ?, ?)";
            pstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            pstmt.setInt(1, userIdInt);
            pstmt.setInt(2, correctCount);
            pstmt.setInt(3, total);
            pstmt.setDouble(4, percentage);
            pstmt.executeUpdate();

            int scoreId = 0;
            rs = pstmt.getGeneratedKeys();
            if (rs.next()) scoreId = rs.getInt(1);

            String json = String.format(
                "{\"status\":\"success\",\"scoreId\":%d,\"correctAnswers\":%d,\"totalQuestions\":%d,\"percentage\":%.2f}",
                scoreId, correctCount, total, percentage
            );
            out.print(json);

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"status\":\"error\",\"message\":\"" + e.getMessage().replace("\"", "'") + "\"}");
        } finally {
            closeAll(rs, pstmt, conn);
        }
    }

    private void closeAll(ResultSet rs, PreparedStatement pstmt, Connection conn) {
        try { if (rs    != null) rs.close();    } catch (SQLException ignored) {}
        try { if (pstmt != null) pstmt.close(); } catch (SQLException ignored) {}
        try { if (conn  != null) DBConnection.closeConnection(conn); } catch (Exception ignored) {}
    }

    public static class Question {
        private int    id;
        private String text, optionA, optionB, optionC, optionD;

        public int    getId()             { return id;      }
        public void   setId(int id)       { this.id = id;   }
        public String getText()           { return text;    }
        public void   setText(String t)   { this.text    = t; }
        public void   setOptionA(String o){ this.optionA = o; }
        public void   setOptionB(String o){ this.optionB = o; }
        public void   setOptionC(String o){ this.optionC = o; }
        public void   setOptionD(String o){ this.optionD = o; }
        public String getOptionA()        { return optionA; }
        public String getOptionB()        { return optionB; }
        public String getOptionC()        { return optionC; }
        public String getOptionD()        { return optionD; }
    }

    public static class QuizResult {
        private int    correctAnswers, totalQuestions, scoreId;
        private double percentage;
        private boolean passed;
        public void setCorrectAnswers(int c) { this.correctAnswers = c; }
        public void setTotalQuestions(int t) { this.totalQuestions = t; }
        public void setPercentage(double p)  { this.percentage = p;     }
        public void setPassed(boolean p)     { this.passed = p;         }
        public void setScoreId(int s)        { this.scoreId = s;        }
    }
}
