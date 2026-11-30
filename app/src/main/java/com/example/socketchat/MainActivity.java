package com.example.socketchat;   // ← 用你自己的

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class MainActivity extends AppCompatActivity {

    private static final int PORT = 8080;
    private TextView tvMessages;
    private ServerSocket serverSocket;

    // 記住每一位 Client
    private final List<ClientInfo> clients = new CopyOnWriteArrayList<>();

    private static class ClientInfo {
        final Socket socket;
        final PrintWriter out;
        final String name;

        ClientInfo(Socket socket, PrintWriter out, String name) {
            this.socket = socket;
            this.out = out;
            this.name = name;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        tvMessages = findViewById(R.id.tvMessages);
        startServer();
    }

    private void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(PORT);
                appendMsg("Server started, port " + PORT);

                while (true) {
                    Socket client = serverSocket.accept();
                    new Thread(() -> handleClient(client)).start();
                }
            } catch (IOException e) {
                appendMsg("Server stopped");
            }
        }).start();
    }

    private void handleClient(Socket client) {
        ClientInfo info = null;
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(client.getInputStream()));
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);

            String name = in.readLine();          // 第一行 = 名稱
            if (name == null) return;

            info = new ClientInfo(client, out, name);
            clients.add(info);
            broadcast("Server: Welcome " + name + " join us!");

            String line;
            while ((line = in.readLine()) != null) {
                broadcast(name + ": " + line);    // 轉發給所有人
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (info != null) {
                clients.remove(info);
                broadcast("Server: " + info.name + " left");
            }
            try { client.close(); } catch (IOException ignored) {}
        }
    }

    // 顯示在 Server 畫面,並送給目前所有 Client
    private void broadcast(String msg) {
        appendMsg(msg);
        for (ClientInfo c : clients) {
            c.out.println(msg);
        }
    }

    private void appendMsg(String text) {
        runOnUiThread(() -> tvMessages.append(text + "\n"));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        new Thread(() -> {
            try { if (serverSocket != null) serverSocket.close(); }
            catch (IOException ignored) {}
        }).start();
    }
}