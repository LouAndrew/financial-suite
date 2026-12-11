/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package compliancetool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
/**
 *
 * @author louis
 */
// AuditLogger.java — put this in your compliancetool package
public class AuditLogger {

    public static void log(int userId,
                           Integer invoiceId,
                           String action,
                           String tableName,
                           Integer recordId,
                           String oldValue,
                           String newValue,
                           String description) {
        String query = """
            INSERT INTO audit_log (
                user_id, invoice_id, action,
                table_name, record_id,
                old_value, new_value, description
            ) VALUES (?, ?, CAST(? AS audit_action), ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnections.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {

            ps.setInt(1, userId);
            if (invoiceId != null) ps.setInt(2, invoiceId);
            else ps.setNull(2, java.sql.Types.INTEGER);
            ps.setString(3, action);       // CREATE, UPDATE, DELETE, SUBMIT, LOGIN, LOGOUT
            ps.setString(4, tableName);
            if (recordId != null) ps.setInt(5, recordId);
            else ps.setNull(5, java.sql.Types.INTEGER);
            ps.setString(6, oldValue);
            ps.setString(7, newValue);
            ps.setString(8, description);

            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}