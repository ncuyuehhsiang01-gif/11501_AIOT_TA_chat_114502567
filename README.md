# Socket Chat

Android Socket 聊天室(IOT & Social Robot 課程作業)。
一個 Server App + 一個 Client App,可多人同時連線聊天。

## 專案結構
| Module | 角色 | 說明 |
|---|---|---|
| `app` | Server | 接受多個 Client 連線、廣播訊息、通知進出 |
| `client` | Client | 輸入名稱/IP/Port 後進入聊天室 |

## 通訊協議
1. Client 連線後,**第一行**送出自己的名稱
2. 之後每一行都是聊天內容(以換行分隔,Server 用 `readLine()` 讀取)
3. Server 加上 `名稱: ` 前綴後,廣播給所有 Client(含發話者),同時顯示在 Server 畫面
4. Client 加入 → `Server: Welcome <name> join us!`
5. Client 離開(連線中斷)→ `Server: <name> left`

## 執行方式(模擬器)
1. 啟動兩台模擬器:一台跑 Server(`app`),一台跑 Client(`client`)
2. 用 `adb devices` 與 `adb -s <id> emu avd name` 確認哪個 id 是 Server
3. Run `app` 到 Server 模擬器
4. 設定 adb 轉接(id 用 Server 那台):
   ```
   adb -s <server-id> forward tcp:8080 tcp:8080
   ```
5. Run `client` 到 Client 模擬器,輸入名稱、IP `10.0.2.2`、Port `8080`,按 Connect

> `10.0.2.2` 是模擬器對「宿主電腦」的固定位址;連線路徑為 Client → 電腦:8080 → adb forward → Server 模擬器:8080。
> adb 重啟或模擬器重開後,forward 設定會消失,需要重設。

## 版本紀錄
| 版本 | 內容 |
|---|---|
| **v0.2-b** | Server 兩頁 UI:第一頁輸入 Server 名稱,第二頁顯示名稱/IP/在線人數與訊息;Server 可發話;按 Leave 時通知所有 Client 並安全關閉 |
| **v0.2-a** | Client 兩頁 UI:第一頁輸入名稱/IP/Port,第二頁聊天室;新增 Leave 按鈕;連不上或 Server 關閉時 Toast 提示並回到第一頁 |
| **v0.1** | 多 Client 連線、名稱、訊息廣播、進入/離開通知(Server 以 `CopyOnWriteArrayList` 記錄 Client) |
| **v0.0** | 專案與 Module 建立、網路權限、Server/Client 最小版(連線、收發一行文字、Echo)、模擬器 adb 轉接 |

## 開發環境
- Android Studio、Java 11
- `minSdk` 25
