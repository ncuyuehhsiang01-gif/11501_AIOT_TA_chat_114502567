package com.example.socketchat;

import android.os.Bundle;
import android.util.Log;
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
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 第二頁:Server 聊天室。
 * 進來時啟動 ServerSocket;接受多個 Client、廣播訊息、通知進出。
 * 按 Leave(或 Back)會通知所有 Client 並安全關閉。
 */
public class ServerActivity extends AppCompatActivity {

    public static final String EXTRA_NAME = "name";
    private static final int PORT = 8080;

    private TextView tvTitle, tvMessages;
    private ScrollView scrollView;
    private EditText etMsg;

    private String serverName;
    private volatile String localIp;
    private volatile ServerSocket serverSocket;

    // 記住每一位 Client(多執行緒同時增減,所以用 CopyOnWriteArrayList)
    private final List<ClientInfo> clients = new CopyOnWriteArrayList<>();

    // 避免重複關閉(Leave 與 onDestroy 都會呼叫 shutdown)
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);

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
        setContentView(R.layout.activity_server);

        tvTitle = findViewById(R.id.tvTitle);
        tvMessages = findViewById(R.id.tvMessages);
        scrollView = findViewById(R.id.scrollView);
        etMsg = findViewById(R.id.etMsg);
        Button btnSend = findViewById(R.id.btnSend);
        Button btnLeave = findViewById(R.id.btnLeave);

        serverName = getIntent().getStringExtra(EXTRA_NAME);
        updateTitle();

        btnSend.setOnClickListener(v -> sendMessage());
        btnLeave.setOnClickListener(v -> leaveServer());

        startServer();
    }

    private void startServer() {
        new Thread(() -> {
            try {
                ServerSocket ss = new ServerSocket(PORT);
                serverSocket = ss;
                localIp = getLocalIpAddress();
                updateTitle();
                appendMsg("Server started (" + (localIp == null ? "unknown IP" : localIp)
                        + ":" + PORT + ")");

                while (true) {
                    Socket client = ss.accept();            // 卡在這裡等人連進來
                    new Thread(() -> handleClient(client)).start();
                }
            } catch (IOException e) {
                if (shuttingDown.get()) return;             // 自己關閉造成的,不用處理
                if (serverSocket == null) {                 // 還沒綁定成功 = 啟動失敗(例如 Port 被占用)
                    runOnUiThread(() -> {
                        Toast.makeText(getApplicationContext(),
                                "Cannot start server: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                        finish();
                    });
                } else {
                    appendMsg("Server stopped");
                }
            }
        }).start();
    }

    private void handleClient(Socket client) {
        ClientInfo info = null;
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(client.getInputStream()));
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);

            String name = in.readLine();                    // 第一行 = Client 名稱
            if (name == null) return;

            info = new ClientInfo(client, out, name);
            clients.add(info);
            updateTitle();
            broadcast("Server: Welcome " + name + " join us!");

            String line;
            while ((line = in.readLine()) != null) {
                broadcast(name + ": " + line);              // 轉發給所有人
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (info != null) {
                clients.remove(info);
                updateTitle();
                if (!shuttingDown.get()) {                  // Server 自己關閉時不用再通知
                    broadcast("Server: " + info.name + " left");
                }
            }
            closeQuietly(client);
        }
    }

    // 顯示在 Server 畫面,並送給目前所有 Client
    private void broadcast(String msg) {
        appendMsg(msg);
        for (ClientInfo c : clients) {
            c.out.println(msg);
        }
    }

    // Server 自己也能發話
    private void sendMessage() {
        String msg = etMsg.getText().toString().trim();
        if (msg.isEmpty()) return;
        etMsg.setText("");

        new Thread(() -> broadcast(serverName + ": " + msg)).start();   // 寫入網路不能在主執行緒
    }

    private void leaveServer() {
        shutdown();
        finish();
    }

    // 通知所有 Client → 關閉所有 Client 連線 → 關閉 ServerSocket
    private void shutdown() {
        if (!shuttingDown.compareAndSet(false, true)) return;

        new Thread(() -> {
            broadcast("Server: " + serverName + " left");
            for (ClientInfo c : clients) {
                closeQuietly(c.socket);
            }
            clients.clear();
            try {
                if (serverSocket != null) serverSocket.close();
            } catch (IOException ignored) {
            }
        }).start();
    }

    private void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    private void updateTitle() {
        runOnUiThread(() -> tvTitle.setText(serverName + " | "
                + (localIp == null ? "..." : localIp) + ":" + PORT
                + " | online: " + clients.size()));
    }

    private void appendMsg(String text) {
        runOnUiThread(() -> {
            tvMessages.append(text + "\n");
            scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }

    // 取得本機 IPv4 位址(顯示用;模擬器內通常是 10.0.2.15)
    private static String getLocalIpAddress() {
        try {
            for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
                 en.hasMoreElements(); ) {
                NetworkInterface intf = en.nextElement();
                for (Enumeration<InetAddress> addrs = intf.getInetAddresses();
                     addrs.hasMoreElements(); ) {
                    InetAddress addr = addrs.nextElement();
                    if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (SocketException ex) {
            Log.e("ServerActivity", "getLocalIpAddress failed", ex);
        }
        return null;
    }

    // 按系統 Back 鍵或被關閉時,也要把連線收乾淨
    @Override
    protected void onDestroy() {
        super.onDestroy();
        shutdown();
    }
}
