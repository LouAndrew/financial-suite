/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package shop_pos;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import views.openRegisterWindow;

/**
 *
 * @author louis
 */
public class Shop_POS {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        AppFonts.load();
        FlatLaf.registerCustomDefaultsSource("shop_pos");
        
        try {
            FlatDarkLaf.setup();
           } catch( Exception ex ) {
               throw new IllegalStateException("Failed to initialize FlatLaf", ex);
           }
        ShopPosTheme.setup();

         java.awt.EventQueue.invokeLater(() -> {
           openRegisterWindow mw = new openRegisterWindow();
           mw.setVisible(true);
        });
    }
    
}
