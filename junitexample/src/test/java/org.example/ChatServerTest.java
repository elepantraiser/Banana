package org.example;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import static org.junit.Assert.*;

public class ChatServerTest {
    private ChatServer server;
    private Thread serverThread;

    @Before
    public void startServer() {
        server = new ChatServer();
        serverThread = new Thread(() -> {
            server.startServer();
        });
        serverThread.start();
        try { Thread.sleep(1000); } catch (InterruptedException e) { e.printStackTrace(); }
    }

    @After
    public void stopServer() {
        server.stopServer();
        serverThread.interrupt();
        // 确保线程终止
        if (serverThread.isAlive()) {
            try {
                serverThread.join(1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    @Test
    public void testServerStart() throws Exception {
        if (server.isOn()) {
            try (Socket socket = new Socket("localhost", 8888)) {
                assertTrue("服务器未监听8888端口", socket.isConnected());
            }
        } else {
            fail("服务器启动失败");
        }
    }

    @Test
    public void testClientConnectAndMessage() throws Exception {
        if (!server.isOn()) {
            fail("服务器未启动");
            return;
        }

        // 客户端1连接
        Socket client1 = new Socket("localhost", 8888);
        PrintWriter writer1 = new PrintWriter(client1.getOutputStream(), true);
        BufferedReader reader1 = new BufferedReader(new InputStreamReader(client1.getInputStream()));
        writer1.println("client1");

        // 客户端2连接
        Socket client2 = new Socket("localhost", 8888);
        PrintWriter writer2 = new PrintWriter(client2.getOutputStream(), true);
        BufferedReader reader2 = new BufferedReader(new InputStreamReader(client2.getInputStream()));
        writer2.println("client2");

        // 读取所有欢迎消息（清空缓冲区）
        while (reader1.ready()) {
            reader1.readLine();
        }
        while (reader2.ready()) {
            reader2.readLine();
        }

        // 发送测试消息
        String testMsg = "Hello from client1";
        writer1.println(testMsg);
        Thread.sleep(1000); // 延长等待时间，确保消息转发

        // 读取客户端2的所有消息，查找目标内容
        boolean found = false;
        String line;
        // 最多读取10行，避免无限阻塞
        int maxReads = 10;
        while (maxReads-- > 0 && (line = reader2.readLine()) != null) {
            if (line.contains(testMsg) && line.contains("client1")) {
                found = true;
                break;
            }
        }

        assertTrue("消息未转发", found);

        // 关闭连接
        client1.close();
        client2.close();
    }

    @Test
    public void testClientDisconnect() throws Exception {
        if (!server.isOn()) {
            fail("服务器未启动");
            return;
        }

        Socket client = new Socket("localhost", 8888);
        PrintWriter writer = new PrintWriter(client.getOutputStream(), true);
        writer.println("testClient");

        // 发送断开指令
        writer.println("A^disconnect^B");
        // 延长等待并循环检查
        long startTime = System.currentTimeMillis();
        while (server.sessionMap.containsKey("testClient") && System.currentTimeMillis() - startTime < 2000) {
            Thread.sleep(100);
        }

        assertFalse("客户端未被移除", server.sessionMap.containsKey("testClient"));
        client.close();
    }
}