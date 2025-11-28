package org.example;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public class ChatServer extends JFrame {
    private JTextArea textArea;
    private boolean isOn;
    private ServerSocket serverSocket;
    protected final Map<String, SessionHandler> sessionMap = new HashMap<>();
    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    public ChatServer() {
        initializeUI();
        initializeServer();
    }

    private void initializeUI() {
        setTitle("heh的服务器界面");
        setSize(400, 470);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JPanel buttonPanel = new JPanel(new GridLayout(1, 3));
        JButton startButton = new JButton("启动");
        JButton saveButton = new JButton("聊天记录保存");
        JButton stopButton = new JButton("停止");

        buttonPanel.add(startButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(stopButton);

        textArea = new JTextArea();
        textArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(textArea);

        panel.add(buttonPanel);
        panel.add(scrollPane);
        add(panel);

        startButton.addActionListener(e -> startServer());
        saveButton.addActionListener(e -> saveRecord());
        stopButton.addActionListener(e -> stopServer());
    }

    protected void initializeServer() {
        isOn = false;
        try {
            serverSocket = new ServerSocket(8888);
            System.out.println("服务器初始化成功，监听端口8888");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "服务器初始化失败: " + e.getMessage());
            serverSocket = null;
        }
    }

    protected void startServer() {
        if (!isOn && serverSocket != null) {
            isOn = true;
            new Thread(this::doWork).start();
            textArea.append("服务器开始启动...\n");
        } else if (serverSocket == null) {
            JOptionPane.showMessageDialog(this, "服务器未初始化，无法启动");
        }
    }

    protected void stopServer() {
        if (isOn) {
            isOn = false;
            try {
                if (serverSocket != null) {
                    serverSocket.close();
                    serverSocket = null;
                }
                // 同步遍历sessionMap，避免并发修改
                synchronized (sessionMap) {
                    for (SessionHandler handler : sessionMap.values()) {
                        handler.close();
                    }
                }
                sessionMap.clear();
                textArea.append("服务器已停止\n");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void doWork() {
        textArea.append("服务器开始工作\n");
        while (isOn && serverSocket != null) {
            try {
                Socket clientSocket = serverSocket.accept();
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(clientSocket.getInputStream()));
                String username = reader.readLine();
                if (username == null || username.trim().isEmpty()) {
                    username = "匿名用户";
                }

                SessionHandler handler = new SessionHandler(clientSocket, username, this);
                // 同步添加客户端，避免并发问题
                synchronized (sessionMap) {
                    sessionMap.put(username, handler);
                }
                executor.submit(handler);

                showInfoAndSendToClients("服务器通知", "欢迎" + username + "进入聊天室！");
            } catch (IOException e) {
                if (isOn) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void showInfoAndSendToClients(String source, String data) {
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String message = String.format("%s : %s\n时间：%s\n", source, data, time);

        SwingUtilities.invokeLater(() -> {
            textArea.append("---------------------------------\n");
            textArea.append(message);
        });

        // 同步发送消息给所有客户端
        synchronized (sessionMap) {
            for (SessionHandler handler : sessionMap.values()) {
                handler.sendMessage(message);
            }
        }
    }

    public void removeClient(String username) {
        // 同步移除客户端
        synchronized (sessionMap) {
            sessionMap.remove(username);
        }
    }

    private void saveRecord() {
        try (PrintWriter writer = new PrintWriter(new FileWriter("record.log"))) {
            writer.write(textArea.getText());
            JOptionPane.showMessageDialog(this, "聊天记录已保存");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "保存失败: " + e.getMessage());
        }
    }

    public boolean isOn() {
        return isOn;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatServer().setVisible(true));
    }

    class SessionHandler implements Runnable {
        private final Socket socket;
        private final String username;
        private final ChatServer server;
        private PrintWriter writer;
        private boolean isActive;

        public SessionHandler(Socket socket, String username, ChatServer server) {
            this.socket = socket;
            this.username = username;
            this.server = server;
            this.isActive = true;

            try {
                this.writer = new PrintWriter(socket.getOutputStream(), true);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void run() {
            System.out.println("客户端" + username + "已连接");

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()))) {

                String data;
                while (isActive && (data = reader.readLine()) != null) {
                    if ("A^disconnect^B".equals(data)) {
                        isActive = false;
                        server.removeClient(username); // 立即移除
                        server.showInfoAndSendToClients("服务器通知", username + "离开聊天室！");
                    } else {
                        server.showInfoAndSendToClients(username, data);
                    }
                }
            } catch (IOException e) {
                if (isActive) {
                    e.printStackTrace();
                }
            } finally {
                close();
            }
        }

        public void sendMessage(String message) {
            if (isActive && writer != null) {
                writer.println(message);
            }
        }

        public void close() {
            isActive = false;
            try {
                socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        public boolean isActive() {
            return isActive;
        }
    }
}