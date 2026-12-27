package ui;

import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.InputStream;

/**
 * Built-in Audio Navigation Guide player using standard sound playback libraries.
 * Helps users listen to a full walkthrough of every button, tab, and benefit of Yengnacollab.
 */
public class AudioGuidePlayer extends JDialog {
    private static final String AUDIO_RESOURCE = "navigation_guide.wav";
    private static final String[] AUDIO_DISK_PATHS = {
            "resources/navigation_guide.wav",
            "java-app/resources/navigation_guide.wav"
    };

    private Clip clip;
    private long pausePositionMicros = 0L;
    private long totalMicros = 0L;
    private boolean userScrubbing = false;

    private final JLabel lblStatus = new JLabel("Ready to play the Yengnacollab navigation guide.");
    private final JLabel lblTime = new JLabel("00:00 / 00:00");
    private final JSlider slider = new JSlider(0, 1000, 0);
    private final JButton btnPlayPause = StyledControls.createButton("Play Guide", StyledControls.ButtonVariant.PRIMARY);
    private final JButton btnRestart = StyledControls.createButton("Restart", StyledControls.ButtonVariant.SECONDARY);
    private final JButton btnStop = StyledControls.createButton("Stop", StyledControls.ButtonVariant.SECONDARY);
    private final Timer progressTimer;

    private static AudioGuidePlayer activeInstance;

    public static void open(Window owner) {
        if (activeInstance != null && activeInstance.isDisplayable()) {
            activeInstance.toFront();
            activeInstance.requestFocus();
            return;
        }
        activeInstance = new AudioGuidePlayer(owner);
        activeInstance.setVisible(true);
    }

    public static void stopActiveIfOpen() {
        if (activeInstance != null) {
            activeInstance.disposePlayer();
            activeInstance.dispose();
            activeInstance = null;
        }
    }

    public AudioGuidePlayer(Window owner) {
        super(owner, "Audio Navigation Guide — " + AppAssets.APP_NAME, ModalityType.MODELESS);
        AppAssets.applyWindowIcon(this);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        progressTimer = new Timer(250, e -> updateProgressUi());

        buildUi();
        loadAudio();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                disposePlayer();
                if (activeInstance == AudioGuidePlayer.this) {
                    activeInstance = null;
                }
            }
        });

        setSize(560, 320);
        setMinimumSize(new Dimension(480, 290));
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.bgApp());
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Top brand header
        JPanel header = StyledControls.createCard();
        header.setLayout(new BorderLayout(12, 4));
        JPanel logoBadge = AppAssets.createLogoBadge(130, 44, 10, 6);
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 2, 2));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("Audio Navigation Guide");
        title.setFont(ThemeManager.fontSectionTitle());
        title.setForeground(ThemeManager.textPrimary());
        JLabel desc = StyledControls.createSubtitle(
                "<html>Listen to a guided walkthrough explaining each section, button, and how your research team benefits from "
                        + AppAssets.APP_NAME + ".</html>");
        titleBox.add(title);
        titleBox.add(desc);
        header.add(logoBadge, BorderLayout.WEST);
        header.add(titleBox, BorderLayout.CENTER);

        // Player controls card
        JPanel playerCard = StyledControls.createCard();
        playerCard.setLayout(new BorderLayout(8, 10));

        lblStatus.setFont(ThemeManager.fontBodyBold());
        lblStatus.setForeground(ThemeManager.textPrimary());
        lblTime.setFont(ThemeManager.fontSmall());
        lblTime.setForeground(ThemeManager.textSecondary());

        JPanel statusRow = new JPanel(new BorderLayout());
        statusRow.setOpaque(false);
        statusRow.add(lblStatus, BorderLayout.WEST);
        statusRow.add(lblTime, BorderLayout.EAST);

        slider.setOpaque(false);
        slider.setForeground(ThemeManager.primary());
        slider.setBackground(ThemeManager.bgSurface());
        slider.addChangeListener(e -> {
            if (slider.getValueIsAdjusting()) {
                userScrubbing = true;
                if (totalMicros > 0) {
                    long target = (totalMicros * slider.getValue()) / 1000L;
                    lblTime.setText(formatMicros(target) + " / " + formatMicros(totalMicros));
                }
            } else if (userScrubbing) {
                userScrubbing = false;
                seekToSlider();
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        buttons.setOpaque(false);
        btnPlayPause.addActionListener(e -> togglePlayPause());
        btnRestart.addActionListener(e -> restartPlayback());
        btnStop.addActionListener(e -> stopPlayback());
        JButton btnClose = StyledControls.createButton("Close", StyledControls.ButtonVariant.GHOST);
        btnClose.addActionListener(e -> dispose());

        buttons.add(btnPlayPause);
        buttons.add(btnRestart);
        buttons.add(btnStop);
        buttons.add(btnClose);

        playerCard.add(statusRow, BorderLayout.NORTH);
        playerCard.add(slider, BorderLayout.CENTER);
        playerCard.add(buttons, BorderLayout.SOUTH);

        JLabel tip = StyledControls.createSubtitle(
                "Tip: You can keep this guide open while exploring tabs in the workspace.");
        tip.setFont(ThemeManager.fontSmall());

        root.add(header, BorderLayout.NORTH);
        root.add(playerCard, BorderLayout.CENTER);
        root.add(tip, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void loadAudio() {
        try {
            AudioInputStream ais = null;
            InputStream raw = AudioGuidePlayer.class.getResourceAsStream("/" + AUDIO_RESOURCE);
            if (raw != null) {
                ais = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
            } else {
                for (String path : AUDIO_DISK_PATHS) {
                    File f = new File(path);
                    if (f.isFile()) {
                        ais = AudioSystem.getAudioInputStream(f);
                        break;
                    }
                }
            }
            if (ais == null) {
                setUnavailable("Navigation audio file was not found in the resources folder.");
                return;
            }
            try (AudioInputStream managed = ais) {
                clip = AudioSystem.getClip();
                clip.open(managed);
                totalMicros = clip.getMicrosecondLength();
                lblTime.setText("00:00 / " + formatMicros(totalMicros));
                clip.addLineListener(ev -> {
                    if (ev.getType() == LineEvent.Type.STOP) {
                        javax.swing.SwingUtilities.invokeLater(() -> {
                            if (clip != null && !clip.isRunning() && clip.getMicrosecondPosition() >= totalMicros - 50_000L) {
                                pausePositionMicros = 0L;
                                clip.setMicrosecondPosition(0L);
                                btnPlayPause.setText("Play Guide");
                                lblStatus.setText("Guide finished. Click Play Guide to listen again.");
                                slider.setValue(0);
                                lblTime.setText("00:00 / " + formatMicros(totalMicros));
                                progressTimer.stop();
                            }
                        });
                    }
                });
            }
        } catch (Exception ex) {
            setUnavailable("Audio playback is unavailable on this computer right now.");
        }
    }

    private void setUnavailable(String msg) {
        lblStatus.setText(msg);
        lblStatus.setForeground(ThemeManager.warning());
        btnPlayPause.setEnabled(false);
        btnRestart.setEnabled(false);
        btnStop.setEnabled(false);
        slider.setEnabled(false);
    }

    private void togglePlayPause() {
        if (clip == null) return;
        if (clip.isRunning()) {
            pausePositionMicros = clip.getMicrosecondPosition();
            clip.stop();
            progressTimer.stop();
            btnPlayPause.setText("Resume Guide");
            lblStatus.setText("Paused.");
        } else {
            if (pausePositionMicros >= totalMicros - 50_000L) {
                pausePositionMicros = 0L;
            }
            clip.setMicrosecondPosition(Math.max(0L, pausePositionMicros));
            clip.start();
            progressTimer.start();
            btnPlayPause.setText("Pause");
            lblStatus.setText("Playing navigation guide...");
        }
    }

    private void restartPlayback() {
        if (clip == null) return;
        pausePositionMicros = 0L;
        clip.stop();
        clip.setMicrosecondPosition(0L);
        clip.start();
        progressTimer.start();
        btnPlayPause.setText("Pause");
        lblStatus.setText("Playing navigation guide...");
        updateProgressUi();
    }

    private void stopPlayback() {
        if (clip == null) return;
        progressTimer.stop();
        clip.stop();
        pausePositionMicros = 0L;
        clip.setMicrosecondPosition(0L);
        slider.setValue(0);
        btnPlayPause.setText("Play Guide");
        lblStatus.setText("Stopped. Click Play Guide to start.");
        lblTime.setText("00:00 / " + formatMicros(totalMicros));
    }

    private void seekToSlider() {
        if (clip == null || totalMicros <= 0) return;
        long pos = (totalMicros * slider.getValue()) / 1000L;
        pausePositionMicros = pos;
        clip.setMicrosecondPosition(pos);
        lblTime.setText(formatMicros(pos) + " / " + formatMicros(totalMicros));
    }

    private void updateProgressUi() {
        if (clip == null || totalMicros <= 0 || userScrubbing) return;
        long pos = Math.min(totalMicros, Math.max(0L, clip.getMicrosecondPosition()));
        int pct = (int) Math.round((pos * 1000.0) / totalMicros);
        slider.setValue(Math.max(0, Math.min(1000, pct)));
        lblTime.setText(formatMicros(pos) + " / " + formatMicros(totalMicros));
    }

    private void disposePlayer() {
        progressTimer.stop();
        if (clip != null) {
            try {
                clip.stop();
                clip.close();
            } catch (Exception ignored) {
                // Safe cleanup.
            }
            clip = null;
        }
    }

    private static String formatMicros(long micros) {
        long totalSec = Math.max(0L, micros / 1_000_000L);
        long min = totalSec / 60L;
        long sec = totalSec % 60L;
        return String.format("%02d:%02d", min, sec);
    }
}
