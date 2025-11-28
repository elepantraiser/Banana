package org.example;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import javax.swing.*;
import java.awt.Component;
import java.util.Locale;
import static org.junit.Assert.*;

public class ChatClientTest {
    private ChatClient client;
    private ChatServer server;
    private Thread serverThread;

    @Before
    public void setUp() {
        // 启动服务器
        server = new ChatServer();
        serverThread = new Thread(() -> {
            server.startServer();
        });
        serverThread.start();
        try { Thread.sleep(1000); } catch (InterruptedException e) { e.printStackTrace(); }

        // 初始化客户端
        client = new ChatClient("testUser");
        client.setVisible(false);
    }

    @After
    public void tearDown() {
        server.stopServer();
        serverThread.interrupt();
    }

    @Test
    public void testSendMessageWithoutConnect() {
        JButton sendButton = findButtonByName("发送");
        assertNotNull("发送按钮未找到", sendButton);
        sendButton.doClick();
        JOptionPane.setDefaultLocale(Locale.getDefault());
    }

    @Test
    public void testConnectAndDisconnect() {
        JButton connectButton = findButtonByName("连接");
        assertNotNull("连接按钮未找到", connectButton);
        connectButton.doClick();
        assertTrue("客户端未连接", client.isConnected());

        JButton disconnectButton = findButtonByName("离开");
        assertNotNull("离开按钮未找到", disconnectButton);
        disconnectButton.doClick();
        assertFalse("客户端未断开", client.isConnected());
    }

    private JButton findButtonByName(String text) {
        Component[] components = client.getContentPane().getComponents();
        for (Component comp : components) {
            if (comp instanceof JPanel) {
                Component[] subComps = ((JPanel) comp).getComponents();
                for (Component subComp : subComps) {
                    if (subComp instanceof JButton && ((JButton) subComp).getText().equals(text)) {
                        return (JButton) subComp;
                    }
                    // 递归查找嵌套面板中的按钮
                    if (subComp instanceof JPanel) {
                        JButton btn = findButtonInPanel((JPanel) subComp, text);
                        if (btn != null) return btn;
                    }
                }
            }
        }
        return null;
    }

    // 辅助方法：递归查找面板中的按钮
    private JButton findButtonInPanel(JPanel panel, String text) {
        for (Component comp : panel.getComponents()) {
            if (comp instanceof JButton && ((JButton) comp).getText().equals(text)) {
                return (JButton) comp;
            }
            if (comp instanceof JPanel) {
                JButton btn = findButtonInPanel((JPanel) comp, text);
                if (btn != null) return btn;
            }
        }
        return null;
    }
}