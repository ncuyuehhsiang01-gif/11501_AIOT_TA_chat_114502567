package com.example.client;   // ← 用你自己的

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class MainActivity extends AppCompatActivity {

    private EditText etIp, etPort, etMsg;
    private TextView tvMessages;
    private Socket socket;
    private PrintWriter out;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etIp = findViewById(R.id.etIp);
        etPort = findViewById(R.id.etPort);
        etMsg = findViewById(R.id.etMsg);
        tvMessages = findViewById(R.id.tvMessages);
        Button btnConnect = findViewById(R.id.btnConnect);
        Button btnSend = findViewById(R.id.btnSend);

        btnConnect.setOnClickListener(v -> connect());
        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void connect() {
        String ip = etIp.getText().toString();
        int port = Integer.parseInt(etPort.getText().toString());

        new Thread(() -> {
            try {
                socket = new Socket(ip, port);               // 這行會嘗試 TCP 連線
                out = new PrintWriter(socket.getOutputStream(), true);
                appendMsg("Connected");

                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));
                String line;
                while ((line = in.readLine()) != null) {
                    appendMsg(line);
                }
                appendMsg("Disconnected");
            } catch (IOException e) {
                appendMsg("Error: " + e.getMessage());
            }
        }).start();
    }

    private void sendMessage() {
        String msg = etMsg.getText().toString();
        new Thread(() -> {                                   // 送資料也不能在主執行緒
            if (out != null) out.println(msg);
        }).start();
        etMsg.setText("");
    }

    private void appendMsg(String text) {
        runOnUiThread(() -> tvMessages.append(text + "\n"));
    }
}