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

    private EditText etName, etIp, etPort, etMsg;
    private TextView tvMessages;
    private Socket socket;
    private PrintWriter out;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etName = findViewById(R.id.etName);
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
        String name = etName.getText().toString();
        String ip = etIp.getText().toString();
        int port = Integer.parseInt(etPort.getText().toString());

        new Thread(() -> {
            try {
                socket = new Socket(ip, port);
                out = new PrintWriter(socket.getOutputStream(), true);
                out.println(name);                 // 第一行:送出名稱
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
        new Thread(() -> {
            if (out != null) out.println(msg);
        }).start();
        etMsg.setText("");
    }

    private void appendMsg(String text) {
        runOnUiThread(() -> tvMessages.append(text + "\n"));
    }
}