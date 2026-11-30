package com.example.socketchat;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class MainActivity extends AppCompatActivity {

    private static final int PORT = 8080;
    private TextView tvMessages;
    private ServerSocket serverSocket;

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
                    Socket client = serverSocket.accept();   // 會卡在這裡等人連進來
                    String ip = client.getInetAddress().getHostAddress();
                    appendMsg("Client connected: " + ip + ":" + client.getPort());

                    // 每個 Client 一條執行緒,才不會擋住下一個人
                    new Thread(() -> handleClient(client)).start();
                }
            } catch (IOException e) {
                appendMsg("Server stopped");   // serverSocket 被關閉會跳到這裡
            }
        }).start();
    }

    private void handleClient(Socket client) {
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(client.getInputStream()));
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);

            out.println("Server: Welcome!");

            String line;
            while ((line = in.readLine()) != null) {   // null = 對方斷線
                appendMsg("Client: " + line);
                out.println("Echo: " + line);
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try { client.close(); } catch (IOException ignored) {}
            appendMsg("Client left");
        }
    }

    // 背景執行緒不能直接改畫面,要切回 UI thread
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