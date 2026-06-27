package exp4;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.net.Socket;

public class ChatClient extends JFrame {
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton;
    private PrintWriter out;
    private String username;

    public ChatClient() {
        // 1. 启动时先弹窗输入名字（如图中最下方的那个窗口）
        username = JOptionPane.showInputDialog(null, "Enter your name:");
        if (username == null || username.trim().isEmpty()) {
            System.exit(0);
        }

        // 2. 构建 GUI 界面
        setTitle("Chat Client");
        setSize(350, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        sendButton = new JButton("Send");
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        setVisible(true);

        // 3. 开启网络连接和接收线程
        connectToServer();

        // 4. 发送按钮和回车键事件监听
        ActionListener sendAction = e -> sendMessage();
        sendButton.addActionListener(sendAction);
        inputField.addActionListener(sendAction);
    }

    private void connectToServer() {
        try {
            // 连接到本地服务器 127.0.0.1，端口 8888
            Socket socket = new Socket("127.0.0.1", 8888);
            out = new PrintWriter(socket.getOutputStream(), true);

            // 先发送自己的名字告诉服务器
            out.println(username);

            // 开启后台线程专门接收服务器发来的消息
            new Thread(() -> {
                try {
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                    String msg;
                    while ((msg = in.readLine()) != null) {
                        final String finalMsg = msg;
                        // 因为是非 UI 线程，必须使用 invokeLater 更新 UI
                        SwingUtilities.invokeLater(() -> chatArea.append(finalMsg + "\n"));
                    }
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> chatArea.append("Connection lost.\n"));
                }
            }).start();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Cannot connect to server.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sendMessage() {
        String msg = inputField.getText().trim();
        if (!msg.isEmpty()) {
            // 按照截图显示的格式发送：名字: 消息
            out.println(username + ": " + msg);
            inputField.setText("");
        }
    }

    public static void main(String[] args) {
        // 建议在 EventQueue 中启动 GUI
        SwingUtilities.invokeLater(ChatClient::new);
    }
}