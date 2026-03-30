package gui.panels;

import dao.FacultyDAO;
import models.Student;
import models.TimetableSlot;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/**
 * Faculty panel showing student attendance per course.
 */
public class CourseAttendancePanel extends JPanel {
    private final FacultyDAO facultyDao = new FacultyDAO();
    private final int facultyId;
    private final JComboBox<String> slotCombo;
    private final DefaultTableModel model;
    private List<TimetableSlot> slots;

    public CourseAttendancePanel(int facultyId) {
        this.facultyId = facultyId;
        setLayout(new BorderLayout(5, 5));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // Top
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        topPanel.add(new JLabel("Select Course:"));
        slotCombo = new JComboBox<>();
        topPanel.add(slotCombo);
        JButton loadBtn = new JButton("Load Attendance");
        topPanel.add(loadBtn);
        add(topPanel, BorderLayout.NORTH);

        // Table
        String[] cols = {"Roll Number", "Name", "Present", "Total Sessions", "Percentage", "Status"};
        model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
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
        
        add(new JScrollPane(table), BorderLayout.CENTER);

        loadBtn.addActionListener(e -> loadCourseAttendance());

        loadSlots();
    }

    private void loadSlots() {
        slotCombo.removeAllItems();
        try {
            slots = facultyDao.getDistinctCourseSlots(facultyId);
            if (slots.isEmpty()) {
                slotCombo.addItem("No courses assigned");
            } else {
                for (TimetableSlot t : slots)
                    slotCombo.addItem(t.getCourseCode() + " | " + t.getSectionName());
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void loadCourseAttendance() {
        if (slots == null || slots.isEmpty()) { JOptionPane.showMessageDialog(this, "No slots available today."); return; }
        int idx = slotCombo.getSelectedIndex();
        if (idx < 0 || idx >= slots.size()) return;
        TimetableSlot selected = slots.get(idx);
        model.setRowCount(0);
        try {
            List<Student> students = facultyDao.getStudentsBySection(selected.getSectionId());
            int total = facultyDao.getTotalSessionsCount(selected.getCourseId(), selected.getSectionId());
            for (Student s : students) {
                int present = facultyDao.getStudentPresentCount(s.getRollNumber(), selected.getCourseId());
                String pctStr;
                String status;
                if (total == 0) {
                    pctStr = "N/A";
                    status = "N/A";
                } else {
                    double pct = (present * 100.0) / total;
                    pctStr = String.format("%.2f%%", pct);
                    if (pct >= 75.0) status = "Good";
                    else if (pct >= 65.0) status = "Warning";
                    else status = "Low";
                }
                model.addRow(new Object[]{s.getRollNumber(), s.getName(), present, total, pctStr, status});
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
