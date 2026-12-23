package ui;

import model.CalendarEvent;
import model.User;
import service.ServiceRegistry;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Interactive monthly Project Calendar built with LocalDate and Swing GridLayout.
 * Highlights today, shows event counts & overdue flags, and lists events on click.
 */
public class CalendarPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Consumer<String> navigator;

    private YearMonth displayedMonth = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();
    private final JLabel lblMonth = new JLabel("", SwingConstants.CENTER);
    private final JPanel gridPanel = new JPanel(new GridLayout(0, 7, 4, 4));
    private final DefaultListModel<String> dayModel = new DefaultListModel<>();
    private List<CalendarEvent> selectedEvents = new ArrayList<>();

    public CalendarPanel(ServiceRegistry services, User currentUser, Consumer<String> navigator) {
        this.services = services;
        this.currentUser = currentUser;
        this.navigator = navigator;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Project Calendar"));
        titles.add(StyledControls.createSubtitle("Task deadlines, overdue alerts, milestones, project dates, and research activities."));

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        nav.setOpaque(false);
        JButton btnPrev = StyledControls.createButton("< Prev", StyledControls.ButtonVariant.SECONDARY);
        JButton btnToday = StyledControls.createButton("Today", StyledControls.ButtonVariant.GHOST);
        JButton btnNext = StyledControls.createButton("Next >", StyledControls.ButtonVariant.SECONDARY);
        btnPrev.addActionListener(e -> { displayedMonth = displayedMonth.minusMonths(1); refreshData(); });
        btnToday.addActionListener(e -> { displayedMonth = YearMonth.now(); selectedDate = LocalDate.now(); refreshData(); });
        btnNext.addActionListener(e -> { displayedMonth = displayedMonth.plusMonths(1); refreshData(); });

        lblMonth.setFont(ThemeManager.fontSectionTitle());
        lblMonth.setForeground(ThemeManager.textPrimary());
        nav.add(btnPrev);
        nav.add(btnToday);
        nav.add(lblMonth);
        nav.add(btnNext);

        top.add(titles, BorderLayout.WEST);
        top.add(nav, BorderLayout.EAST);

        JPanel detailCard = StyledControls.createCard();
        detailCard.setLayout(new BorderLayout(8, 8));
        detailCard.setPreferredSize(new java.awt.Dimension(300, 0));
        detailCard.add(StyledControls.createFieldLabel("Selected Day Events"), BorderLayout.NORTH);
        JList<String> eventList = new JList<>(dayModel);
        eventList.setFont(ThemeManager.fontSmall());
        detailCard.add(StyledControls.wrapScroll(eventList), BorderLayout.CENTER);
        JButton btnOpen = StyledControls.createButton("Open Linked Section", StyledControls.ButtonVariant.PRIMARY);
        btnOpen.addActionListener(e -> {
            int idx = eventList.getSelectedIndex();
            if (idx >= 0 && idx < selectedEvents.size()) {
                navigator.accept(selectedEvents.get(idx).getTargetSection());
            }
        });
        detailCard.add(btnOpen, BorderLayout.SOUTH);

        JPanel calCard = StyledControls.createCard();
        calCard.setLayout(new BorderLayout(6, 6));
        JPanel dayHeaders = new JPanel(new GridLayout(1, 7, 4, 4));
        dayHeaders.setOpaque(false);
        for (String dn : new String[]{"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"}) {
            JLabel l = new JLabel(dn, SwingConstants.CENTER);
            l.setFont(ThemeManager.fontSmall());
            l.setForeground(ThemeManager.textMuted());
            dayHeaders.add(l);
        }
        gridPanel.setOpaque(false);
        calCard.add(dayHeaders, BorderLayout.NORTH);
        calCard.add(gridPanel, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(calCard, BorderLayout.CENTER);
        add(detailCard, BorderLayout.EAST);
    }

    @Override
    public void refreshData() {
        lblMonth.setText(displayedMonth.getMonth().toString() + " " + displayedMonth.getYear());
        List<CalendarEvent> allEvents = services.calendar.getEvents(currentUser, null);
        Map<LocalDate, List<CalendarEvent>> byDate = new HashMap<>();
        for (CalendarEvent ev : allEvents) {
            byDate.computeIfAbsent(ev.getDate(), k -> new ArrayList<>()).add(ev);
        }

        gridPanel.removeAll();
        LocalDate first = displayedMonth.atDay(1);
        int leadBlank = first.getDayOfWeek().getValue() - 1; // Monday = 0
        for (int i = 0; i < leadBlank; i++) {
            JPanel blank = new JPanel();
            blank.setOpaque(false);
            gridPanel.add(blank);
        }

        LocalDate today = LocalDate.now();
        for (int day = 1; day <= displayedMonth.lengthOfMonth(); day++) {
            LocalDate d = displayedMonth.atDay(day);
            List<CalendarEvent> dayEvents = byDate.getOrDefault(d, new ArrayList<>());
            boolean hasUrgent = dayEvents.stream().anyMatch(CalendarEvent::isUrgent);
            boolean isToday = d.equals(today);
            boolean isSelected = d.equals(selectedDate);

            String label = "<html><b>" + day + "</b>"
                    + (dayEvents.isEmpty() ? "" : "<br><font size='2'>" + (hasUrgent ? "[!] " : "• ") + dayEvents.size() + " evt</font>")
                    + "</html>";
            JButton cell = new JButton(label);
            cell.setVerticalAlignment(SwingConstants.TOP);
            cell.setHorizontalAlignment(SwingConstants.LEFT);
            cell.setFont(ThemeManager.fontSmall());
            cell.setOpaque(true);
            cell.setFocusPainted(false);
            cell.setBackground(isSelected ? ThemeManager.primarySoft()
                    : (isToday ? ThemeManager.bgSurfaceAlt() : ThemeManager.bgSurface()));
            Color borderColor = isToday ? ThemeManager.primary()
                    : (hasUrgent ? ThemeManager.danger() : ThemeManager.border());
            cell.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(borderColor, isToday ? 2 : 1),
                    new EmptyBorder(4, 6, 4, 6)));
            cell.setForeground(hasUrgent ? ThemeManager.danger() : ThemeManager.textPrimary());
            cell.addActionListener(e -> {
                selectedDate = d;
                refreshData();
            });
            gridPanel.add(cell);
        }

        selectedEvents = byDate.getOrDefault(selectedDate, new ArrayList<>());
        dayModel.clear();
        dayModel.addElement("Date: " + UiUtil.fmtDate(selectedDate));
        if (selectedEvents.isEmpty()) {
            dayModel.addElement("No scheduled events.");
        } else {
            selectedEvents = new ArrayList<>(selectedEvents);
            dayModel.clear();
            for (CalendarEvent ev : selectedEvents) {
                dayModel.addElement((ev.isUrgent() ? "[!] " : "• ") + ev.getType() + ": " + ev.getTitle() + " (" + ev.getProjectCode() + ")");
            }
        }

        revalidate();
        repaint();
    }
}
