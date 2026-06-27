package exp4;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.util.concurrent.CountDownLatch;

public class MultiThreadDownloader extends JFrame {
    private JTextField sourceField, targetField, threadField;
    private JProgressBar overallProgress;
    private JTextArea logArea;
    private JButton startBtn, chooseSourceBtn, chooseTargetBtn;

    public MultiThreadDownloader() {
        setTitle("多线程文件下载模拟器");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);
        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());

        // 顶部面板：路径选择
        JPanel topPanel = new JPanel(new GridLayout(3, 3, 5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        topPanel.add(new JLabel("源文件:"));
        sourceField = new JTextField();
        topPanel.add(sourceField);
        chooseSourceBtn = new JButton("浏览");
        topPanel.add(chooseSourceBtn);

        topPanel.add(new JLabel("目标目录:"));
        targetField = new JTextField();
        topPanel.add(targetField);
        chooseTargetBtn = new JButton("浏览");
        topPanel.add(chooseTargetBtn);

        topPanel.add(new JLabel("线程数:"));
        threadField = new JTextField("4");
        topPanel.add(threadField);
        startBtn = new JButton("开始下载");
        topPanel.add(startBtn);

        add(topPanel, BorderLayout.NORTH);

        // 进度条
        overallProgress = new JProgressBar(0, 100);
        overallProgress.setStringPainted(true);
        add(overallProgress, BorderLayout.CENTER);

        // 日志区
        logArea = new JTextArea(10, 40);
        logArea.setEditable(false);
        add(new JScrollPane(logArea), BorderLayout.SOUTH);

        // 事件绑定
        chooseSourceBtn.addActionListener(ignored -> chooseFile(sourceField));
        chooseTargetBtn.addActionListener(ignored -> chooseDir(targetField));
        startBtn.addActionListener(this::startDownload);

        setVisible(true);
    }

    private void chooseFile(JTextField field) {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            field.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    private void chooseDir(JTextField field) {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            field.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    private void startDownload(ActionEvent e) {
        String sourcePath = sourceField.getText().trim();
        String targetDir = targetField.getText().trim();
        String threadStr = threadField.getText().trim();

        if (sourcePath.isEmpty() || targetDir.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请选择源文件和目标目录");
            return;
        }

        int threadCount = 1; // 默认值，防止未赋值
        try {
            threadCount = Integer.parseInt(threadStr);
            if (threadCount < 1) threadCount = 1;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "线程数必须为整数");
            return;
        }

        File sourceFile = new File(sourcePath);
        if (!sourceFile.exists() || !sourceFile.isFile()) {
            JOptionPane.showMessageDialog(this, "源文件不存在");
            return;
        }

        File targetDirFile = new File(targetDir);
        if (!targetDirFile.exists()) {
            if (!targetDirFile.mkdirs()) {
                JOptionPane.showMessageDialog(this, "无法创建目标目录");
                return;
            }
        }

        // 禁止重复点击
        startBtn.setEnabled(false);
        overallProgress.setValue(0);
        logArea.setText("");

        final long fileSize = sourceFile.length();
        final String targetPath = targetDir + File.separator + sourceFile.getName();
        final int finalThreadCount = threadCount; // 用于内部类

        new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() throws Exception {
                long partSize = fileSize / finalThreadCount;
                CountDownLatch latch = new CountDownLatch(finalThreadCount);
                long[] progress = new long[finalThreadCount];

                // 创建目标文件
                try (RandomAccessFile target = new RandomAccessFile(targetPath, "rw")) {
                    target.setLength(fileSize);
                }

                // 启动每个线程
                for (int i = 0; i < finalThreadCount; i++) {
                    long start = i * partSize;
                    long end = (i == finalThreadCount - 1) ? fileSize : (i + 1) * partSize;
                    final int idx = i;
                    new Thread(() -> {
                        try (RandomAccessFile source = new RandomAccessFile(sourceFile, "r");
                             RandomAccessFile target = new RandomAccessFile(targetPath, "rw")) {
                            source.seek(start);
                            target.seek(start);
                            byte[] buffer = new byte[8192];
                            long remaining = end - start;
                            long totalRead = 0;
                            while (remaining > 0) {
                                int read = source.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                                if (read == -1) break;
                                target.write(buffer, 0, read);
                                totalRead += read;
                                remaining -= read;
                                progress[idx] = totalRead;
                                long totalDone = 0;
                                for (long p : progress) totalDone += p;
                                int percent = (int) (totalDone * 100 / fileSize);
                                publish("线程" + (idx + 1) + " 进度: " + (totalRead * 100 / (end - start)) + "%");
                                SwingUtilities.invokeLater(() -> overallProgress.setValue(percent));
                            }
                        } catch (IOException ex) {
                            publish("线程" + (idx + 1) + " 出错: " + ex.getMessage());
                        } finally {
                            latch.countDown();
                        }
                    }).start();
                }

                latch.await();
                publish("所有线程完成，文件下载成功！");
                return null;
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                for (String msg : chunks) {
                    logArea.append(msg + "\n");
                }
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }

            @Override
            protected void done() {
                startBtn.setEnabled(true);
                JOptionPane.showMessageDialog(MultiThreadDownloader.this, "下载完成！");
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MultiThreadDownloader::new);
    }
}