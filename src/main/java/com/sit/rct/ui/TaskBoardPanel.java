package com.sit.rct.ui;

import com.sit.rct.model.Task;
import com.sit.rct.model.TaskPriority;
import com.sit.rct.model.TaskStatus;
import com.sit.rct.service.TaskService;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class TaskBoardPanel extends JPanel {
    private final TaskService taskService;
    private final Runnable onDataChanged;
    private final JComboBox<String> assigneeFilter;
    private final JTable taskTable;
    private final DefaultTableModel tableModel;
    private List<Task> displayedTasks;

    public TaskBoardPanel(TaskService taskService, Runnable onDataChanged) {
        this.taskService = taskService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel topBar = new JPanel(new BorderLayout(8, 8));
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterPanel.add(new JLabel("Filter by Assignee:"));
        assigneeFilter = new JComboBox<>();
        assigneeFilter.addActionListener(e -> refreshTable());
        filterPanel.add(assigneeFilter);

        JButton addButton = new JButton("+ New Task");
        addButton.addActionListener(e -> openAddTaskDialog());

        topBar.add(filterPanel, BorderLayout.WEST);
        topBar.add(addButton, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        String[] columns = {"Title", "Assignee", "Priority", "Status", "Deadline"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        taskTable = new JTable(tableModel);
        taskTable.setRowHeight(28);
        taskTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        taskTable.setDefaultRenderer(Object.class, new OverdueRowRenderer());
        add(new JScrollPane(taskTable), BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottomBar.add(new JLabel("Change Selected Status:"));
        for (TaskStatus status : TaskStatus.values()) {
            JButton statusBtn = new JButton(status.toString());
            statusBtn.addActionListener(e -> changeSelectedStatus(status));
            bottomBar.add(statusBtn);
        }
        add(bottomBar, BorderLayout.SOUTH);

        reloadAssigneeFilter();
        refreshTable();
    }

    public TaskBoardPanel(TaskService taskService) {
        this(taskService, null);
    }

    private void notifyDataChanged() {
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    private void reloadAssigneeFilter() {
        String selected = (String) assigneeFilter.getSelectedItem();
        assigneeFilter.removeAllItems();
        assigneeFilter.addItem("All Assignees");
        for (String name : taskService.getAssignees()) {
            assigneeFilter.addItem(name);
        }
        if (selected != null) {
            assigneeFilter.setSelectedItem(selected);
        }
    }

    public void refreshTable() {
        String selectedAssignee = (String) assigneeFilter.getSelectedItem();
        displayedTasks = taskService.filterByAssignee(selectedAssignee);
        tableModel.setRowCount(0);

        for (Task task : displayedTasks) {
            String deadlineText = task.getDeadline().toString();
            if (task.isOverdue()) {
                deadlineText += " (Overdue)";
            }
            tableModel.addRow(new Object[]{
                    task.getTitle(),
                    task.getAssignee(),
                    task.getPriority().toString(),
                    task.getStatus().toString(),
                    deadlineText
            });
        }
    }

    private void changeSelectedStatus(TaskStatus newStatus) {
        int row = taskTable.getSelectedRow();
        if (row < 0 || row >= displayedTasks.size()) {
            JOptionPane.showMessageDialog(this, "Please select a task row first.");
            return;
        }
        Task selectedTask = displayedTasks.get(row);
        taskService.updateStatus(selectedTask.getId(), newStatus);
        refreshTable();
        notifyDataChanged();
    }

    private void openAddTaskDialog() {
        JTextField titleField = new JTextField(20);
        JTextField assigneeField = new JTextField("Feruza Wase Muche", 20);
        JTextField deadlineField = new JTextField(LocalDate.now().plusDays(7).toString(), 12);
        JComboBox<TaskPriority> priorityBox = new JComboBox<>(TaskPriority.values());

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Title:"));
        form.add(titleField);
        form.add(new JLabel("Assignee:"));
        form.add(assigneeField);
        form.add(new JLabel("Priority:"));
        form.add(priorityBox);
        form.add(new JLabel("Deadline (YYYY-MM-DD):"));
        form.add(deadlineField);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Create New Task", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String title = titleField.getText().trim();
            String assignee = assigneeField.getText().trim();
            if (title.isEmpty() || assignee.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Title and Assignee are required.");
                return;
            }
            try {
                LocalDate deadline = LocalDate.parse(deadlineField.getText().trim());
                TaskPriority priority = (TaskPriority) priorityBox.getSelectedItem();
                taskService.addTask(new Task(title, assignee, deadline, priority, TaskStatus.TODO));
                reloadAssigneeFilter();
                refreshTable();
                notifyDataChanged();
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Invalid date format. Use YYYY-MM-DD.");
            }
        }
    }

    private class OverdueRowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);

            if (!isSelected && row < displayedTasks.size()) {
                Task task = displayedTasks.get(row);
                if (task.isOverdue()) {
                    c.setBackground(new Color(255, 235, 238));
                    c.setForeground(new Color(183, 28, 28));
                } else {
                    c.setBackground(Color.WHITE);
                    c.setForeground(Color.DARK_GRAY);
                }
            }
            return c;
        }
    }
}