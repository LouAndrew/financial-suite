/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package compliancetool;

/**
 *
 * @author louis
 */
// AppFonts.java — put in compliancetool package
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;

public class AppFonts {

    public static Font REGULAR;
    public static Font MEDIUM;
    public static Font BOLD;

    // Call this once in ComplianceTool.java before anything opens
    public static void load() {
        try {
            GraphicsEnvironment ge =
                GraphicsEnvironment.getLocalGraphicsEnvironment();

            // Load regular
            InputStream regStream = AppFonts.class
                .getResourceAsStream("/compliancetool/fonts/SpaceGrotesk-Regular.ttf");
            REGULAR = Font.createFont(Font.TRUETYPE_FONT, regStream);
            ge.registerFont(REGULAR);

            // Load medium
            InputStream medStream = AppFonts.class
                .getResourceAsStream("/compliancetool/fonts/SpaceGrotesk-Medium.ttf");
            MEDIUM = Font.createFont(Font.TRUETYPE_FONT, medStream);
            ge.registerFont(MEDIUM);

            // Load bold
            InputStream boldStream = AppFonts.class
                .getResourceAsStream("/compliancetool/fonts/SpaceGrotesk-Bold.ttf");
            BOLD = Font.createFont(Font.TRUETYPE_FONT, boldStream);
            ge.registerFont(BOLD);

            System.out.println("Fonts loaded successfully");

        } catch (FontFormatException | IOException e) {
            System.out.println("Font load failed — falling back to system font");
            // Fallback to Ubuntu which is already on Zorin
            REGULAR = new Font("Ubuntu", Font.PLAIN,  13);
            MEDIUM  = new Font("Ubuntu", Font.PLAIN,  13);
            BOLD    = new Font("Ubuntu", Font.BOLD,   13);
        }
    }

    // Convenience methods for common sizes
    public static Font regular(float size) {
        return REGULAR.deriveFont(size);
    }

    public static Font medium(float size) {
        return MEDIUM.deriveFont(size);
    }

    public static Font bold(float size) {
        return BOLD.deriveFont(size);
    }
}
