package gui.panels;

import dao.UserDAO;
import gui.SessionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/**
 * Shared panel to allow any logged-in user to change their password.
 */
public class ChangePasswordPanel extends JPanel {
    private final UserDAO userDao = new UserDAO();
    private final JPasswordField oldPwdField;
    private final JPasswordField newPwdField;
    private final JPasswordField confirmPwdField;

    public ChangePasswordPanel() {
        setLayout(new GridBagLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Change Password"));
        form.setMaximumSize(new Dimension(350, 220));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0; g.gridy = 0;
        form.add(new JLabel("Current Password:"), g);
        oldPwdField = new JPasswordField(18);
        g.gridx = 1; form.add(oldPwdField, g);

        g.gridy = 1; g.gridx = 0;
        form.add(new JLabel("New Password (min 6):"), g);
        newPwdField = new JPasswordField(18);
        g.gridx = 1; form.add(newPwdField, g);

        g.gridy = 2; g.gridx = 0;
        form.add(new JLabel("Confirm New Password:"), g);
        confirmPwdField = new JPasswordField(18);
        g.gridx = 1; form.add(confirmPwdField, g);

        JButton changeBtn = new JButton("Change Password");
        g.gridy = 3; g.gridx = 0; g.gridwidth = 2; g.fill = GridBagConstraints.NONE; g.anchor = GridBagConstraints.CENTER;
        form.add(changeBtn, g);

        changeBtn.addActionListener(e -> handleChangePassword());

        add(form);
    }

    private void handleChangePassword() {
        String oldPwd  = new String(oldPwdField.getPassword());
        String newPwd  = new String(newPwdField.getPassword());
        String confirm = new String(confirmPwdField.getPassword());

        if (oldPwd.isEmpty()) { JOptionPane.showMessageDialog(this, "Current password cannot be empty."); return; }
        if (newPwd.length() < 6) { JOptionPane.showMessageDialog(this, "New password must be at least 6 characters."); return; }
        if (!newPwd.equals(confirm)) { JOptionPane.showMessageDialog(this, "New passwords do not match."); return; }

        try {
            boolean ok = userDao.changePassword(SessionManager.getCurrentUser().getUserId(), oldPwd, newPwd);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Password changed successfully!");
                oldPwdField.setText(""); newPwdField.setText(""); confirmPwdField.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Incorrect current password.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
