/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package compliancetool;

import views.Login;
import com.formdev.flatlaf.FlatDarkLaf;
/**
 *
 * @author loui
 */
public class ComplianceTool {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        try {
           // This is the only line you need for the theme
           FlatDarkLaf.setup();
           } catch( Exception ex ) {
           System.err.println( "Failed to initialize LaF" );
        }

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> {
           new Login().setVisible(true);
        });
        Login lg = new Login();
        lg.setVisible(true);
    }
    
}
