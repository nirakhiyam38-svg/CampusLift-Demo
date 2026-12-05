import service.RideService;
import storage.FileManager;
import ui.MainFrame;
import ui.UIHelper;

import javax.swing.*;

/** Starts CampusLift. Run this class from the project folder so the "data" folder is found. */
public class Main {

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // the default look and feel is fine as a fallback
        }
        UIHelper.applyDefaultFonts();

        SwingUtilities.invokeLater(() -> {
            FileManager fileManager = new FileManager();
            RideService service = new RideService(fileManager);
            new MainFrame(service).setVisible(true);
        });
    }
}
