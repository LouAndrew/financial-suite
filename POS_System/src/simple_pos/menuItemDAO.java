/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package simple_pos;


import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
/**
 *
 * @author louis
 */

public class menuItemDAO {

    public List<menuItem> findAvailable() throws SQLException {
        String sql = "SELECT m.id, c.name AS category, m.name, m.base_price, m.vat_rate, m.image_path "
                   + "FROM menu_item m LEFT JOIN category c ON c.id = m.category_id "
                   + "WHERE m.is_available ORDER BY m.id";

        List<menuItem> items = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                 java.math.BigDecimal vatRate = rs.getBigDecimal("vat_rate");
                 if (vatRate == null || vatRate.signum() < 0
                         || vatRate.compareTo(new java.math.BigDecimal("100")) > 0) {
                     throw new SQLException("Menu item " + rs.getInt("id")
                             + " has an invalid VAT rate.");
                 }
                items.add(new menuItem(
                    rs.getInt("id"),
                    rs.getString("category"),
                    rs.getString("name"),
                    rs.getBigDecimal("base_price"),
                    vatRate,
                    rs.getString("image_path")
                ));
            }
        }
        return items;
    }
}