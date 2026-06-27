package exp4;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

public class ChatServer extends JFrame {
    private JTextArea logArea;
    private ServerSocket serverSocket;
    // 使用线程安全的列表存储所有客户端的输出流
    private List<PrintWriter> clientOutputs = Collections.synchronizedList(new ArrayList<>());

    public ChatServer() {
        setTitle("Chat Server");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        logArea = new JTextArea();
        logArea.setEditable(false);
        add(new JScrollPane(logArea), BorderLayout.CENTER);

        setVisible(true);
        startServer();
    }

    private void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(8888); // 监听端口 8888
                appendLog("Chat Server is running...");

                while (true) {
                    Socket clientSocket = serverSocket.accept();
                    appendLog("New client connected: " + clientSocket.getRemoteSocketAddress());
                    // 为每个客户端创建一个独立的处理线程
                    new Thread(new ClientHandler(clientSocket)).start();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    // 将日志追加到服务器界面
    private void appendLog(String message) {
        SwingUtilities.invokeLater(() -> logArea.append(message + "\n"));
    }

    // 广播消息给所有客户端
    private void broadcast(String message) {
        synchronized (clientOutputs) {
            for (PrintWriter out : clientOutputs) {
                out.println(message);
            }
        }
    }

    // 内部类：处理单个客户端的连接
    private class ClientHandler implements Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true); // true 表示自动刷新

                // 读取客户端名字 (客户端连接后的第一句话一般是名字)
                String name = in.readLine();
                appendLog(name + " joined the chat");

                // 将客户端的输出流加入广播列表
                clientOutputs.add(out);

                // 广播有人加入
                broadcast(name + " joined the chat!");

                String message;
                while ((message = in.readLine()) != null) {
                    broadcast(message); // 收到消息，原样广播给所有客户端
                }

            } catch (IOException e) {
                System.out.println("Client disconnected: " + e.getMessage());
            } finally {
                if (out != null) {
                    clientOutputs.remove(out);
                }
                try {
                    if (socket != null && !socket.isClosed()) {
                        socket.close();
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public static void main(String[] args) {
        new ChatServer();
    }
}