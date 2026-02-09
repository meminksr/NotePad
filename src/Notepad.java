import javax.swing.*;
import javax.swing.event.*;
import javax.swing.undo.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Notepad extends JFrame {

    private JTextArea textArea;
    private JLabel statusBar;
    private JFileChooser fileChooser;
    private File currentFile;
    private boolean isModified = false;
    private UndoManager undoManager;
    private String originalText = "";

    public Notepad() {
        setTitle("Not Defteri");
        setSize(800, 600);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);

        undoManager = new UndoManager();
        fileChooser = new JFileChooser();

        initComponents();
        initMenuBar();
        initKeyboardShortcuts();
        initWindowListener();

        setVisible(true);
    }

    private void initComponents() {
        // Metin Alanı
        textArea = new JTextArea();
        textArea.setFont(new Font("Consolas", Font.PLAIN, 15));
        textArea.setMargin(new Insets(8, 8, 8, 8));
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setBackground(new Color(43, 43, 43));
        textArea.setForeground(new Color(220, 220, 220));
        textArea.setCaretColor(Color.WHITE);
        textArea.setSelectionColor(new Color(51, 102, 153));
        textArea.setSelectedTextColor(Color.WHITE);

        // Undo desteği
        textArea.getDocument().addUndoableEditListener(e -> undoManager.addEdit(e.getEdit()));

        // Değişiklik takibi
        textArea.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { markModified(); }
            public void removeUpdate(DocumentEvent e) { markModified(); }
            public void changedUpdate(DocumentEvent e) { markModified(); }
        });

        // Kaydırma çubuğu
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        add(scrollPane, BorderLayout.CENTER);

        // Durum çubuğu
        statusBar = new JLabel("  Satır: 1  |  Sütun: 1  |  Karakter: 0");
        statusBar.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusBar.setPreferredSize(new Dimension(getWidth(), 28));
        statusBar.setBackground(new Color(60, 63, 65));
        statusBar.setForeground(new Color(180, 180, 180));
        statusBar.setOpaque(true);
        statusBar.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        add(statusBar, BorderLayout.SOUTH);

        // Durum çubuğu güncelleme
        textArea.addCaretListener(e -> updateStatusBar());
    }

    private void initMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(new Color(60, 63, 65));
        menuBar.setBorderPainted(false);

        // ---- Dosya Menüsü ----
        JMenu dosyaMenu = createMenu("Dosya");

        dosyaMenu.add(createMenuItem("Yeni", KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), e -> yeniDosya()));
        dosyaMenu.add(createMenuItem("Aç...", KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK), e -> dosyaAc()));
        dosyaMenu.add(createMenuItem("Kaydet", KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK), e -> dosyaKaydet()));
        dosyaMenu.add(createMenuItem("Farklı Kaydet...", KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK), e -> farkliKaydet()));
        dosyaMenu.addSeparator();
        dosyaMenu.add(createMenuItem("Çıkış", KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK), e -> cikis()));

        // ---- Düzen Menüsü ----
        JMenu duzenMenu = createMenu("Düzen");

        duzenMenu.add(createMenuItem("Geri Al", KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), e -> geriAl()));
        duzenMenu.add(createMenuItem("Yinele", KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), e -> yinele()));
        duzenMenu.addSeparator();
        duzenMenu.add(createMenuItem("Kes", KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.CTRL_DOWN_MASK), e -> textArea.cut()));
        duzenMenu.add(createMenuItem("Kopyala", KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), e -> textArea.copy()));
        duzenMenu.add(createMenuItem("Yapıştır", KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK), e -> textArea.paste()));
        duzenMenu.addSeparator();
        duzenMenu.add(createMenuItem("Tümünü Seç", KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), e -> textArea.selectAll()));
        duzenMenu.add(createMenuItem("Tarih/Saat Ekle", KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), e -> tarihSaatEkle()));

        // ---- Bul Menüsü ----
        JMenu bulMenu = createMenu("Bul");

        bulMenu.add(createMenuItem("Bul...", KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), e -> bulDialog()));
        bulMenu.add(createMenuItem("Bul ve Değiştir...", KeyStroke.getKeyStroke(KeyEvent.VK_H, InputEvent.CTRL_DOWN_MASK), e -> bulDegistirDialog()));

        // ---- Görünüm Menüsü ----
        JMenu gorunumMenu = createMenu("Görünüm");

        gorunumMenu.add(createMenuItem("Yazı Boyutu Artır", KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK), e -> yaziBoyutuDegistir(2)));
        gorunumMenu.add(createMenuItem("Yazı Boyutu Azalt", KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK), e -> yaziBoyutuDegistir(-2)));
        gorunumMenu.addSeparator();
        JCheckBoxMenuItem satirKaydir = new JCheckBoxMenuItem("Satır Kaydır", true);
        satirKaydir.setForeground(new Color(200, 200, 200));
        satirKaydir.addActionListener(e -> {
            textArea.setLineWrap(satirKaydir.isSelected());
            textArea.setWrapStyleWord(satirKaydir.isSelected());
        });
        gorunumMenu.add(satirKaydir);

        // ---- Hakkında Menüsü ----
        JMenu hakkindaMenu = createMenu("Hakkında");
        hakkindaMenu.add(createMenuItem("Hakkında", null, e ->
                JOptionPane.showMessageDialog(this,
                        "☕ Java Not Defteri v1.0\n\nJava Swing ile geliştirilmiştir.\n\nKısayollar:\nCtrl+N  Yeni\nCtrl+O  Aç\nCtrl+S  Kaydet\nCtrl+F  Bul\nCtrl+H  Bul ve Değiştir\nCtrl+Z  Geri Al\nCtrl+Y  Yinele\nCtrl++  Yazı Büyüt\nCtrl+-  Yazı Küçült\nF5     Tarih/Saat",
                        "Hakkında", JOptionPane.INFORMATION_MESSAGE)));

        menuBar.add(dosyaMenu);
        menuBar.add(duzenMenu);
        menuBar.add(bulMenu);
        menuBar.add(gorunumMenu);
        menuBar.add(hakkindaMenu);

        setJMenuBar(menuBar);
    }

    private JMenu createMenu(String title) {
        JMenu menu = new JMenu(title);
        menu.setForeground(new Color(200, 200, 200));
        return menu;
    }

    private JMenuItem createMenuItem(String title, KeyStroke keyStroke, ActionListener action) {
        JMenuItem item = new JMenuItem(title);
        if (keyStroke != null) item.setAccelerator(keyStroke);
        item.addActionListener(action);
        item.setForeground(new Color(200, 200, 200));
        item.setBackground(new Color(60, 63, 65));
        return item;
    }

    private void initKeyboardShortcuts() {
        // Ekstra kısayollar zaten menü accelerator'larında tanımlı
    }

    private void initWindowListener() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cikis();
            }
        });
    }

    // ---- Dosya İşlemleri ----

    private void yeniDosya() {
        if (!kaydetKontrol()) return;
        textArea.setText("");
        currentFile = null;
        originalText = "";
        isModified = false;
        setTitle("Not Defteri");
        undoManager.discardAllEdits();
    }

    private void dosyaAc() {
        if (!kaydetKontrol()) return;
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                textArea.read(reader, null);
                currentFile = file;
                originalText = textArea.getText();
                isModified = false;
                setTitle("Not Defteri - " + file.getName());
                undoManager.discardAllEdits();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Dosya açılamadı:\n" + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void dosyaKaydet() {
        if (currentFile != null) {
            kaydetDosyaya(currentFile);
        } else {
            farkliKaydet();
        }
    }

    private void farkliKaydet() {
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            if (!file.getName().contains(".")) {
                file = new File(file.getAbsolutePath() + ".txt");
            }
            kaydetDosyaya(file);
        }
    }

    private void kaydetDosyaya(File file) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            textArea.write(writer);
            currentFile = file;
            originalText = textArea.getText();
            isModified = false;
            setTitle("Not Defteri - " + file.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Dosya kaydedilemedi:\n" + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean kaydetKontrol() {
        if (isModified) {
            int result = JOptionPane.showConfirmDialog(this,
                    "Değişiklikler kaydedilmedi. Kaydetmek ister misiniz?",
                    "Kaydet", JOptionPane.YES_NO_CANCEL_OPTION);
            if (result == JOptionPane.YES_OPTION) {
                dosyaKaydet();
                return true;
            } else return result != JOptionPane.CANCEL_OPTION;
        }
        return true;
    }

    private void cikis() {
        if (kaydetKontrol()) {
            System.exit(0);
        }
    }

    // ---- Düzenleme İşlemleri ----

    private void geriAl() {
        if (undoManager.canUndo()) undoManager.undo();
    }

    private void yinele() {
        if (undoManager.canRedo()) undoManager.redo();
    }

    private void tarihSaatEkle() {
        String tarih = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"));
        textArea.insert(tarih, textArea.getCaretPosition());
    }

    // ---- Bul & Değiştir ----

    private void bulDialog() {
        String aranan = JOptionPane.showInputDialog(this, "Aranacak metin:", "Bul", JOptionPane.PLAIN_MESSAGE);
        if (aranan != null && !aranan.isEmpty()) {
            String text = textArea.getText();
            int index = text.indexOf(aranan, textArea.getCaretPosition());
            if (index == -1) index = text.indexOf(aranan); // baştan ara
            if (index >= 0) {
                textArea.setCaretPosition(index);
                textArea.select(index, index + aranan.length());
                textArea.requestFocus();
            } else {
                JOptionPane.showMessageDialog(this, "\"" + aranan + "\" bulunamadı.", "Bul", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private void bulDegistirDialog() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 5, 5));
        JTextField bulField = new JTextField(20);
        JTextField degistirField = new JTextField(20);
        panel.add(new JLabel("Bul:"));
        panel.add(bulField);
        panel.add(new JLabel("Değiştir:"));
        panel.add(degistirField);

        String[] options = {"Tümünü Değiştir", "İptal"};
        int result = JOptionPane.showOptionDialog(this, panel, "Bul ve Değiştir",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);

        if (result == 0) {
            String aranan = bulField.getText();
            String yeni = degistirField.getText();
            if (!aranan.isEmpty()) {
                String text = textArea.getText();
                String updated = text.replace(aranan, yeni);
                if (!text.equals(updated)) {
                    textArea.setText(updated);
                    JOptionPane.showMessageDialog(this, "Değiştirildi!", "Bul ve Değiştir", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "\"" + aranan + "\" bulunamadı.", "Bul ve Değiştir", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        }
    }

    // ---- Görünüm ----

    private void yaziBoyutuDegistir(int delta) {
        Font current = textArea.getFont();
        int newSize = Math.max(8, Math.min(48, current.getSize() + delta));
        textArea.setFont(new Font(current.getFontName(), current.getStyle(), newSize));
    }

    // ---- Durum Çubuğu ----

    private void updateStatusBar() {
        try {
            int pos = textArea.getCaretPosition();
            int line = textArea.getLineOfOffset(pos) + 1;
            int col = pos - textArea.getLineStartOffset(line - 1) + 1;
            int chars = textArea.getText().length();
            statusBar.setText("  Satır: " + line + "  |  Sütun: " + col + "  |  Karakter: " + chars);
        } catch (Exception ignored) {}
    }

    private void markModified() {
        if (!isModified) {
            isModified = true;
            String title = getTitle();
            if (!title.startsWith("*")) setTitle("*" + title);
        }
    }

    // ---- Ana Metod ----

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(Notepad::new);
    }
}