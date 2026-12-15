/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package compliancetool;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import views.LoadingScreen;
/**
 *
 * @author loui
 */
public class ComplianceTool {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        
        compliancetool.AppFonts.load();

        FlatLaf.registerCustomDefaultsSource("compliancetool");
        
        try {
           FlatDarkLaf.setup();
           } catch( Exception ex ) {
           System.err.println( "Failed to initialize LaF" );
        }
           ComplianceTheme.setup();

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> {
           LoadingScreen ls = new LoadingScreen();
           ls.setVisible(true);
           ls.startSplash();
        });
    }
}
