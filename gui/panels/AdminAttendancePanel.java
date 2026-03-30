package gui.panels;

import dao.AdminDAO;
import models.Course;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/**
 * Admin panel to view and edit attendance records for a student.
 */
public class AdminAttendancePanel extends JPanel {
    private final AdminDAO adminDao = new AdminDAO();
    private final DefaultTableModel summaryModel;
    private String currentRoll;
    private final JTextField rollField = new JTextField(10);
    private final JButton searchBtn = new JButton("Search");

    public AdminAttendancePanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // Top: roll number search
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        searchBar.add(new JLabel("Student Roll Number:"));
        JButton viewAllBtn = new JButton("View All");
        searchBar.add(rollField); 
        searchBar.add(searchBtn);
        searchBar.add(viewAllBtn);
        add(searchBar, BorderLayout.NORTH);

        // Summary table
        String[] sumCols = {"Code", "Course Name", "Present", "Total", "%", "Status"};
        summaryModel = new DefaultTableModel(sumCols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable summaryTable = new JTable(summaryModel);
        summaryTable.setRowHeight(24);
        summaryTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 11));
        
        summaryTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s && c == 5) {
                    String st = String.valueOf(v);
                    if ("Low".equals(st)) comp.setForeground(Color.RED);
                    else if ("Warning".equals(st)) comp.setForeground(Color.ORANGE);
                    else comp.setForeground(t.getForeground());
                } else if (!s) {
                    comp.setForeground(t.getForeground());
                }
                return comp;
            }
        });
        
        JPanel centerPanel = new JPanel(new BorderLayout());
        JLabel instrLabel = new JLabel(" Select the row to see the detailed attendance");
        instrLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        instrLabel.setBorder(new EmptyBorder(0, 0, 4, 0));
        centerPanel.add(instrLabel, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(summaryTable), BorderLayout.CENTER);
        
        add(centerPanel, BorderLayout.CENTER);

        // Search button action
        searchBtn.addActionListener(e -> {
            currentRoll = rollField.getText().trim().toUpperCase();
            if (!currentRoll.matches("[A-Za-z][0-9]{3}")) {
                JOptionPane.showMessageDialog(this, "Invalid roll number format (e.g. A001).");
                return;
            }
            loadSummary();
        });

        // View All button action
        viewAllBtn.addActionListener(e -> showAllStudentsDialog());

        summaryTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int row = summaryTable.getSelectedRow();
                if (row >= 0) {
                    String code = (String) summaryModel.getValueAt(row, 0);
                    if (!"OVERALL".equals(code) && !code.equals("—")) {
                        try {
                            for (Course c : adminDao.getAllCourses()) {
                                if (c.getCourseCode().equals(code)) {
                                    showDateWiseAttendanceDialog(c.getCourseId(), code, (String) summaryModel.getValueAt(row, 1));
                                    break;
                                }
                            }
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(AdminAttendancePanel.this, "Error finding course ID: " + ex.getMessage());
                        }
                    }
                }
            }
        });
    }

    private void showAllStudentsDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "All Students Overall Attendance", true);
        dialog.setSize(650, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(5, 5));

        String[] cols = {"Roll Number", "Name", "Section", "Total Classes", "Present", "Overall %", "Status"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(new Font("Arial", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s && c == 6) {
                    String st = String.valueOf(v);
                    if ("Low".equals(st)) comp.setForeground(Color.RED);
                    else if ("Warning".equals(st)) comp.setForeground(Color.ORANGE);
                    else comp.setForeground(t.getForeground());
                } else if (!s) {
                    comp.setForeground(t.getForeground());
                }
                return comp;
            }
        });
        
        try {
            List<models.Student> students = adminDao.getAllStudents();
            for (models.Student s : students) {
                if (!s.isActive()) continue; // Skip deactivated students
                int totPres = 0;
                int totClass = 0;
                for (String[] row : adminDao.getAttendanceSummaryByRoll(s.getRollNumber())) {
                    if (!row[4].equals("N/A")) {
                        totPres += Integer.parseInt(row[2]);
                        totClass += Integer.parseInt(row[3]);
                    }
                }
                
                String pctStr = "N/A";
                String status = "N/A";
                if (totClass > 0) {
                    double pct = (totPres * 100.0) / totClass;
                    pctStr = String.format("%.1f%%", pct);
                    if (pct >= 75.0) status = "Good";
                    else if (pct >= 65.0) status = "Warning";
                    else status = "Low";
                }
                model.addRow(new Object[]{s.getRollNumber(), s.getName(), s.getSectionName(), totClass, totPres, pctStr, status});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading students: " + ex.getMessage());
        }

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 1 || evt.getClickCount() == 2) {
                    int row = table.getSelectedRow();
                    if (row >= 0) {
                        String roll = (String) model.getValueAt(row, 0);
                        rollField.setText(roll);
                        dialog.dispose();
                        searchBtn.doClick();
                    }
                }
            }
        });

        JLabel instr = new JLabel("Click any row to load the student's detailed attendance.");
        instr.setBorder(new EmptyBorder(8, 8, 8, 8));
        instr.setFont(new Font("Arial", Font.ITALIC, 12));
        
        dialog.add(instr, BorderLayout.NORTH);
        dialog.add(new JScrollPane(table), BorderLayout.CENTER);
        
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        bottom.add(closeBtn);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private void loadSummary() {
        summaryModel.setRowCount(0);
        try {
            int totalPresent = 0;
            int totalClasses = 0;
            for (String[] row : adminDao.getAttendanceSummaryByRoll(currentRoll)) {
                String status = "N/A";
                if (!row[4].equals("N/A")) {
                    double pct = Double.parseDouble(row[4].replace("%",""));
                    if (pct >= 75.0) status = "Good";
                    else if (pct >= 65.0) status = "Warning";
                    else status = "Low";
                }
                summaryModel.addRow(new Object[]{row[0], row[1], row[2], row[3], row[4], status});
                
                totalPresent += Integer.parseInt(row[2]);
                totalClasses += Integer.parseInt(row[3]);
            }
            
            if (totalClasses >= 0) {
                String pctStr;
                String status;
                if (totalClasses == 0) {
                    pctStr = "N/A";
                    status = "N/A";
                } else {
                    double overallPct = (totalPresent * 100.0) / totalClasses;
                    if (overallPct >= 75.0) status = "Good";
                    else if (overallPct >= 65.0) status = "Warning";
                    else status = "Low";
                    pctStr = String.format("%.1f%%", overallPct);
                }
                summaryModel.addRow(new Object[]{
                    "OVERALL", 
                    "Total Attendance", 
                    String.valueOf(totalPresent), 
                    String.valueOf(totalClasses), 
                    pctStr,
                    status
                });
            }
            
            if (summaryModel.getRowCount() == 0)
                JOptionPane.showMessageDialog(this, "No attendance records for " + currentRoll);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showDateWiseAttendanceDialog(int courseId, String courseCode, String courseName) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Detailed Attendance: " + courseCode + " - " + courseName, true);
        dialog.setSize(550, 400);
        dialog.setLocationRelativeTo(this);

        String[] cols = {"Attend. ID", "Date", "Period", "Day", "Status"};
        DefaultTableModel recordModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable recordTable = new JTable(recordModel);
        recordTable.setRowHeight(24);
        recordTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        
        recordTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, row, col);
                if (!s && col == 4) {
                    String st = String.valueOf(v);
                    if ("ABSENT".equalsIgnoreCase(st)) {
                        comp.setForeground(Color.RED);
                    } else {
                        comp.setForeground(t.getForeground());
                    }
                } else if (!s) {
                    comp.setForeground(t.getForeground());
                }
                return comp;
            }
        });

        Runnable loadData = () -> {
            recordModel.setRowCount(0);
            try {
                for (String[] row : adminDao.getAttendanceByRollAndCourse(currentRoll, courseId)) {
                    recordModel.addRow(row);
                }
                if (recordModel.getRowCount() == 0) {
                    recordModel.addRow(new Object[]{"—", "—", "—", "No records found", "—"});
                }
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(dialog, "Error loading records: " + e.getMessage());
            }
        };

        loadData.run();

        dialog.add(new JScrollPane(recordTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton editBtn = new JButton("Edit Record");
        JButton closeBtn = new JButton("Close");

        editBtn.addActionListener(e -> {
            if (recordModel.getRowCount() == 0 || "—".equals(recordModel.getValueAt(0, 0))) { 
                JOptionPane.showMessageDialog(dialog, "No valid records to edit."); return; 
            }
            String aidStr = JOptionPane.showInputDialog(dialog, "Enter Attendance ID to edit:");
            if (aidStr == null || aidStr.trim().isEmpty()) return;
            String[] options = {"PRESENT", "ABSENT"};
            String newStatus = (String) JOptionPane.showInputDialog(dialog, "New Status:", "Edit Attendance",
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (newStatus == null) return;
            try {
                adminDao.updateAttendance(Integer.parseInt(aidStr.trim()), newStatus);
                JOptionPane.showMessageDialog(dialog, "Attendance updated.");
                loadData.run();
                loadSummary(); 
            } catch (NumberFormatException | SQLException ex) {
                JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
            }
        });

        closeBtn.addActionListener(e -> dialog.dispose());

        bottom.add(editBtn);
        bottom.add(closeBtn);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }
}
