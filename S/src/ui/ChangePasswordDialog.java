package ui;

import dao.UserDAO;

import javax.swing.*;
import java.awt.*;

// A small popup that lets the logged-in user change their own password
public class ChangePasswordDialog {

    public static void open(Component parent, String username) {
        JPasswordField currentField = new JPasswordField(15);
        JPasswordField newField = new JPasswordField(15);
        JPasswordField confirmField = new JPasswordField(15);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Current password:"));
        form.add(currentField);
        form.add(new JLabel("New password:"));
        form.add(newField);
        form.add(new JLabel("Confirm new password:"));
        form.add(confirmField);

        int choice = JOptionPane.showConfirmDialog(parent, form, "Change Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        String current = new String(currentField.getPassword());
        String newPassword = new String(newField.getPassword());
        String confirm = new String(confirmField.getPassword());

        if (newPassword.length() < 6) {
            JOptionPane.showMessageDialog(parent, "The new password must be at least 6 characters.");
            return;
        }
        if (!newPassword.equals(confirm)) {
            JOptionPane.showMessageDialog(parent, "The new passwords do not match.");
            return;
        }

        if (new UserDAO().changePassword(username, current, newPassword)) {
            JOptionPane.showMessageDialog(parent, "Password changed.");
        } else {
            JOptionPane.showMessageDialog(parent, "The current password is wrong.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}