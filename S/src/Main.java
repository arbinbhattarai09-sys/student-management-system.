import com.formdev.flatlaf.FlatLightLaf;
import ui.LoginFrame;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        FlatLightLaf.setup(); // modern look for the whole app
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

