package com.example.client;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * 第二頁:聊天室。
 * 進來時才開始連線;連不上、Server 關閉、按 Leave,都會安全地回到第一頁。
 */
public class ChatActivity extends AppCompatActivity {

    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_IP = "ip";
    public static final String EXTRA_PORT = "port";

    private static final int CONNECT_TIMEOUT_MS = 5000;

    private TextView tvMessages;
    private ScrollView scrollView;
    private EditText etMsg;

    private volatile Socket socket;
    private volatile PrintWriter out;

    // 是不是「我自己主動離開」。是的話,連線中斷就不要再顯示錯誤
    private volatile boolean leaving = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvMessages = findViewById(R.id.tvMessages);
        scrollView = findViewById(R.id.scrollView);
        etMsg = findViewById(R.id.etMsg);
        Button btnSend = findViewById(R.id.btnSend);
        Button btnLeave = findViewById(R.id.btnLeave);

        String name = getIntent().getStringExtra(EXTRA_NAME);
        String ip = getIntent().getStringExtra(EXTRA_IP);
        int port = getIntent().getIntExtra(EXTRA_PORT, 0);

        tvTitle.setText(name + " @ " + ip + ":" + port);

        btnSend.setOnClickListener(v -> sendMessage());
        btnLeave.setOnClickListener(v -> leaveChat());

        connect(name, ip, port);
    }

    private void connect(String name, String ip, int port) {
        new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(ip, port), CONNECT_TIMEOUT_MS);
                socket = s;
                if (leaving) {                  // 連線完成前就按了 Leave:直接關掉
                    s.close();
                    return;
                }
                out = new PrintWriter(s.getOutputStream(), true);
                out.println(name);              // 第一行:送出名稱
                appendMsg("Connected");

                BufferedReader in = new BufferedReader(
                        new InputStreamReader(s.getInputStream()));
                String line;
                while ((line = in.readLine()) != null) {
                    appendMsg(line);
                }
                // 走到這裡 = 對方關閉了連線
                if (!leaving) {
                    exitWithToast("Server closed the connection");
                }
            } catch (IOException e) {
                if (!leaving) {
                    exitWithToast("Connection failed: " + e.getMessage());
                }
            }
        }).start();
    }

    private void sendMessage() {
        String msg = etMsg.getText().toString().trim();
        if (msg.isEmpty()) return;
        etMsg.setText("");

        new Thread(() -> {                      // 送資料不能在主執行緒
            if (out != null) out.println(msg);
        }).start();
    }

    // 按 Leave:先標記是自己離開,再關閉連線並回到第一頁
    private void leaveChat() {
        leaving = true;
        closeSocket();
        finish();
    }

    private void closeSocket() {
        new Thread(() -> {
            try {
                if (socket != null) socket.close();
            } catch (IOException ignored) {
            }
        }).start();
    }

    // 背景執行緒呼叫:提示一句話並回到第一頁
    private void exitWithToast(String text) {
        runOnUiThread(() -> {
            Toast.makeText(getApplicationContext(), text, Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void appendMsg(String text) {
        runOnUiThread(() -> {
            tvMessages.append(text + "\n");
            scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }

    // 按系統的 Back 鍵或被關閉時,也要把連線收乾淨
    @Override
    protected void onDestroy() {
        super.onDestroy();
        leaving = true;
        closeSocket();
    }
}
