package org.example;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;

public class ChatClient extends JFrame {
    private JTextArea chatArea;
    private JTextArea inputArea;
    private String username;
    private boolean isConnected;
    private Socket socket;
    private PrintWriter writer;

    public ChatClient(String username) {
        this.username = username;
        initializeUI();
    }

    public boolean isConnected() { // 暴露连接状态
        return this.isConnected;
    }

    private void initializeUI() {
        setTitle(username + "的客户端界面");
        setSize(400, 470);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JPanel topButtonPanel = new JPanel(new GridLayout(1, 2));
        JButton connectButton = new JButton("连接");
        JButton disconnectButton = new JButton("离开");
        topButtonPanel.add(connectButton);
        topButtonPanel.add(disconnectButton);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane chatScrollPane = new JScrollPane(chatArea);

        inputArea = new JTextArea(5, 20);
        JScrollPane inputScrollPane = new JScrollPane(inputArea);

        JPanel bottomButtonPanel = new JPanel(new GridLayout(1, 2));
        JButton clearButton = new JButton("重置");
        JButton sendButton = new JButton("发送");
        bottomButtonPanel.add(clearButton);
        bottomButtonPanel.add(sendButton);

        panel.add(topButtonPanel);
        panel.add(chatScrollPane);
        panel.add(inputScrollPane);
        panel.add(bottomButtonPanel);
        add(panel);

        connectButton.addActionListener(e -> connectToServer());
        disconnectButton.addActionListener(e -> disconnect());
        sendButton.addActionListener(e -> sendMessage());
        clearButton.addActionListener(e -> inputArea.setText(""));
    }

    private void connectToServer() {
        if (!isConnected) {
            try {
                socket = new Socket("localhost", 8888); // 匹配服务器端口
                writer = new PrintWriter(socket.getOutputStream(), true);
                writer.println(username);

                isConnected = true;
                chatArea.append("已连接到服务器\n");
                new Thread(this::receiveMessages).start();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "连接服务器失败: " + e.getMessage());
            }
        }
    }

    private void disconnect() {
        if (isConnected) {
            writer.println("A^disconnect^B");
            isConnected = false;

            try {
                socket.close();
                chatArea.append("已断开与服务器的连接\n");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void receiveMessages() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream()))) {

            String message;
            while (isConnected && (message = reader.readLine()) != null) {
                String finalMessage = message;
                SwingUtilities.invokeLater(() -> chatArea.append(finalMessage + "\n"));
            }
        } catch (IOException e) {
            if (isConnected) {
                SwingUtilities.invokeLater(() ->
                        chatArea.append("与服务器的连接已断开\n"));
            }
        }
    }

    private void sendMessage() {
        if (isConnected) {
            String message = inputArea.getText().trim();
            if (!message.isEmpty()) {
                writer.println(message);
                inputArea.setText("");
            }
        } else {
            JOptionPane.showMessageDialog(this, "请先连接服务器");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String username = JOptionPane.showInputDialog("请输入客户端名字:");
            if (username != null && !username.trim().isEmpty()) {
                new ChatClient(username.trim()).setVisible(true);
            } else {
                System.exit(0);
            }
        });
    }
}