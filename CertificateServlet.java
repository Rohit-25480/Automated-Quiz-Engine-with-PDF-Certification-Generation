package com.quiz.controller;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.quiz.util.DBConnection;

@WebServlet("/certificate")
public class CertificateServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String userId  = request.getParameter("userId");
        String scoreId = request.getParameter("scoreId");

        // ---- Validate params -------------------------------------------------
        if (userId == null || scoreId == null
                || scoreId.trim().isEmpty() || "undefined".equalsIgnoreCase(scoreId)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Missing or invalid parameters: userId=" + userId + ", scoreId=" + scoreId);
            return;
        }

        int scoreIdInt;
        int userIdInt;
        try {
            scoreIdInt = Integer.parseInt(scoreId.trim());
            userIdInt  = Integer.parseInt(userId.trim());
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/index.html");
            return;
        }

        // ---- Query DB --------------------------------------------------------
        Connection conn  = null;
        PreparedStatement pstmt = null;
        ResultSet rs     = null;

        try {
            conn = DBConnection.getConnection();

            String sql =
                "SELECT u.name, u.email, s.score, s.total_questions, s.percentage, s.quiz_date " +
                "FROM users u JOIN scores s ON u.id = s.user_id " +
                "WHERE u.id = ? AND s.id = ? AND s.percentage >= 70";

            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, userIdInt);
            pstmt.setInt(2, scoreIdInt);
            rs = pstmt.executeQuery();

            if (!rs.next()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND,
                        "Certificate not found. Either the score ID is wrong or the pass mark was not reached.");
                return;
            }

            String userName      = rs.getString("name");
            String userEmail     = rs.getString("email");
            int    score         = rs.getInt("score");
            int    totalQ        = rs.getInt("total_questions");
            double percentage    = rs.getDouble("percentage");
            Date   quizDate      = rs.getTimestamp("quiz_date");

            // ---- Stream PDF --------------------------------------------------
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition",
                    "attachment; filename=\"certificate_" + userName.replace(" ", "_") + ".pdf\"");
            response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            response.setHeader("Pragma",  "no-cache");
            response.setHeader("Expires", "0");

            generateCertificate(response.getOutputStream(),
                    userName, userEmail, score, totalQ, percentage, quizDate);

        } catch (SQLException e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Database error: " + e.getMessage());
        } catch (DocumentException e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "PDF generation error: " + e.getMessage());
        } finally {
            try { if (rs    != null) rs.close();    } catch (SQLException ignored) {}
            try { if (pstmt != null) pstmt.close(); } catch (SQLException ignored) {}
            DBConnection.closeConnection(conn);
        }
    }

    // -------------------------------------------------------------------------
    // PDF generation
    // -------------------------------------------------------------------------
    private void generateCertificate(OutputStream out,
            String userName, String userEmail,
            int score, int totalQuestions, double percentage, Date quizDate)
            throws DocumentException, IOException {

        Document document = new Document(PageSize.A4.rotate(), 40, 40, 40, 40);
        PdfWriter writer = PdfWriter.getInstance(document, out);
        document.open();

        // ---- Decorative border -----------------------------------------------
        PdfContentByte cb = writer.getDirectContent();
        cb.setColorStroke(new Color(0, 102, 204));
        cb.setLineWidth(6f);
        cb.rectangle(30, 30, PageSize.A4.rotate().getWidth() - 60, PageSize.A4.rotate().getHeight() - 60);
        cb.stroke();
        cb.setColorStroke(new Color(0, 153, 255));
        cb.setLineWidth(2f);
        cb.rectangle(38, 38, PageSize.A4.rotate().getWidth() - 76, PageSize.A4.rotate().getHeight() - 76);
        cb.stroke();

        // ---- Fonts -----------------------------------------------------------
        Font titleFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,  30, new Color(0,  51, 102));
        Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD,  18, new Color(0,  51, 102));
        Font subFont     = FontFactory.getFont(FontFactory.HELVETICA,       13, new Color(50, 50,  50));
        Font nameFont    = FontFactory.getFont(FontFactory.HELVETICA_BOLD,  22, new Color(0, 102, 204));
        Font smallFont   = FontFactory.getFont(FontFactory.HELVETICA,       11, new Color(80, 80,  80));
        Font scoreFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,  16, new Color(0, 128,   0));

        // ---- Title -----------------------------------------------------------
        addParagraph(document, "CERTIFICATE OF ACHIEVEMENT", titleFont, Element.ALIGN_CENTER, 30, 6);
        addParagraph(document, "Automated Quiz Engine", headingFont, Element.ALIGN_CENTER, 0, 20);

        // Divider line
        PdfPTable divider = new PdfPTable(1);
        divider.setWidthPercentage(70);
        PdfPCell divCell = new PdfPCell();
        divCell.setBackgroundColor(new Color(0, 102, 204));
        divCell.setFixedHeight(3f);
        divCell.setBorder(Rectangle.NO_BORDER);
        divider.addCell(divCell);
        document.add(divider);

        // ---- Body text -------------------------------------------------------
        addParagraph(document, "This is to certify that", subFont, Element.ALIGN_CENTER, 20, 4);
        addParagraph(document, userName, nameFont, Element.ALIGN_CENTER, 4, 4);
        addParagraph(document, "(" + userEmail + ")", smallFont, Element.ALIGN_CENTER, 2, 10);
        addParagraph(document,
            "has successfully completed the Online Quiz with a passing score.",
            subFont, Element.ALIGN_CENTER, 0, 20);

        // ---- Score table -----------------------------------------------------
        PdfPTable scoreTable = new PdfPTable(3);
        scoreTable.setWidthPercentage(60);
        scoreTable.setSpacingBefore(10);
        scoreTable.setSpacingAfter(20);

        addScoreCell(scoreTable, "Score",       score + " / " + totalQuestions, scoreFont, smallFont);
        addScoreCell(scoreTable, "Percentage",  String.format("%.1f%%", percentage), scoreFont, smallFont);
        addScoreCell(scoreTable, "Grade",       percentage >= 90 ? "A" : percentage >= 80 ? "B" : "C",
                                                scoreFont, smallFont);
        document.add(scoreTable);

        // ---- Date & footer ---------------------------------------------------
        String dateStr = quizDate != null
                ? new SimpleDateFormat("MMMM dd, yyyy").format(quizDate)
                : new SimpleDateFormat("MMMM dd, yyyy").format(new Date());

        addParagraph(document, "Date Achieved: " + dateStr, smallFont, Element.ALIGN_CENTER, 0, 30);
        addParagraph(document, "QuizEngine – Powered by Java EE & OpenPDF",
                     smallFont, Element.ALIGN_CENTER, 0, 0);

        document.close();
    }

    // ---- Helpers ------------------------------------------------------------
    private void addParagraph(Document doc, String text, Font font, int alignment,
                               float spaceBefore, float spaceAfter) throws DocumentException {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(alignment);
        p.setSpacingBefore(spaceBefore);
        p.setSpacingAfter(spaceAfter);
        doc.add(p);
    }

    private void addScoreCell(PdfPTable table, String label, String value,
                               Font valueFont, Font labelFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderColor(new Color(200, 200, 200));
        cell.setBackgroundColor(new Color(240, 248, 255));
        cell.setPadding(10);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        Paragraph content = new Paragraph();
        content.add(new Phrase(value + "\n", valueFont));
        content.add(new Phrase(label, labelFont));
        content.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(content);
        table.addCell(cell);
    }
}
