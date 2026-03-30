package gui.panels;

import dao.AdminDAO;
import models.Course;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;

/**
 * Admin panel for managing courses. Supports Add, Edit, Deactivate.
 */
public class CourseManagePanel extends JPanel {
    private final AdminDAO adminDao = new AdminDAO();
    private final DefaultTableModel model;
    private final JTable table;

    public CourseManagePanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        String[] cols = {"Course ID", "Code", "Course Name", "Status"};
        model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s && c == 3) {
                    if ("Inactive".equals(String.valueOf(v))) comp.setForeground(Color.RED);
                    else comp.setForeground(t.getForeground());
                } else if (!s) {
                    comp.setForeground(t.getForeground());
                }
                return comp;
            }
        });
        
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton addBtn   = new JButton("Add Course");
        JButton editBtn  = new JButton("Edit Course");
        JButton deactBtn = new JButton("Deactivate");
        JButton refBtn   = new JButton("Refresh");
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() != -1) {
                String status = (String) model.getValueAt(table.getSelectedRow(), 3);
                if ("Active".equals(status)) deactBtn.setText("Deactivate");
                else deactBtn.setText("Reactivate");
            }
        });

        addBtn.addActionListener(e -> showAddDialog());
        editBtn.addActionListener(e -> showEditDialog());
        deactBtn.addActionListener(e -> toggleStatusSelected());
        refBtn.addActionListener(e -> loadData());
        btnBar.add(addBtn); btnBar.add(editBtn); btnBar.add(deactBtn); btnBar.add(refBtn);
        add(btnBar, BorderLayout.SOUTH);

        loadData();
    }

    public void loadData() {
        model.setRowCount(0);
        try {
            for (Course c : adminDao.getAllCourses())
                model.addRow(new Object[]{c.getCourseId(), c.getCourseCode(), c.getCourseName(), c.isActive() ? "Active" : "Inactive"});
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showAddDialog() {
        JTextField codeField = new JTextField(10);
        JTextField nameField = new JTextField(20);
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Course Code (e.g. CS101):")); p.add(codeField);
        p.add(new JLabel("Course Name:")); p.add(nameField);

        int res = JOptionPane.showConfirmDialog(this, p, "Add Course", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String code = codeField.getText().trim().toUpperCase();
        String name = nameField.getText().trim();
        if (!code.matches("[A-Z]{2,5}[0-9]{3}")) { JOptionPane.showMessageDialog(this, "Invalid code: 2-5 uppercase letters + 3 digits."); return; }
        if (!name.matches("[A-Za-z][A-Za-z0-9 ,()'\\-]{1,99}")) { JOptionPane.showMessageDialog(this, "Invalid course name."); return; }
        try {
            adminDao.addCourse(new Course(0, code, name));
            JOptionPane.showMessageDialog(this, "Course added successfully.");
            loadData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Please select a course to edit."); return; }
        int cid = (int) model.getValueAt(row, 0);
        try {
            Course c = adminDao.getCourseById(cid);
            if (c == null || !c.isActive()) { JOptionPane.showMessageDialog(this, "Cannot edit an inactive course."); return; }

            JTextField nameField = new JTextField(c.getCourseName(), 20);
            JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
            p.add(new JLabel("Code (read-only):")); p.add(new JLabel(c.getCourseCode()));
            p.add(new JLabel("New Course Name:"));  p.add(nameField);

            int res = JOptionPane.showConfirmDialog(this, p, "Edit Course: " + c.getCourseCode(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (res != JOptionPane.OK_OPTION) return;

            String name = nameField.getText().trim();
            if (!name.matches("[A-Za-z][A-Za-z0-9 ,()'\\-]{1,99}")) { JOptionPane.showMessageDialog(this, "Invalid course name."); return; }
            c.setCourseName(name);
            adminDao.updateCourse(c);
            JOptionPane.showMessageDialog(this, "Course updated successfully.");
            loadData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleStatusSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Please select a course."); return; }
        int cid = (int) model.getValueAt(row, 0);
        String code = (String) model.getValueAt(row, 1);
        String status = (String) model.getValueAt(row, 3);

        if ("Active".equals(status)) {
            int confirm = JOptionPane.showConfirmDialog(this, "Deactivate course " + code + "?\nTimetable and history preserved.", "Confirm Deactivate", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;
            try {
                adminDao.softDeleteCourse(cid);
                JOptionPane.showMessageDialog(this, "Course deactivated.");
                loadData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            int confirm = JOptionPane.showConfirmDialog(this, "Reactivate course " + code + "?", "Confirm Reactivate", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;
            try {
                adminDao.reactivateCourse(cid);
                JOptionPane.showMessageDialog(this, "Course reactivated.");
                loadData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
