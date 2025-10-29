package hcu.info.cne.kexp3_04sample;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.TextView;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.util.Log;
import android.content.Context;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.text.format.Formatter;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;

public class MainActivity extends AppCompatActivity {

    private final String destAdrs = "10.0.6.139";  // r3piの固定
    private String localAdrs; // 自分のIPアドレス
    private final int destPort = 50000;
    private static final String KEY_LINETRACE_ON = "linetrace_on";
    private boolean isLineTraceOn = false;
    // true = ボタンは ON/OFF トグル動作（現在の実装）、false = ボタンは単一のモータコマンド送信
    private boolean linetraceToggleMode = true;

    private TextView tv_destip;
    private TextView tv_destport;
    private TextView tv_localip;
    private TextView tv_recv;
    private TextView tv_msg;
    private TextView[] tv = new TextView[2];
    private int count = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        localAdrs = getLocalIpAddress();
        Log.d("IP", "Local IP (initial): " + localAdrs);

        tv_destip = findViewById(R.id.tv_destip);
        tv_destip.setText(getString(R.string.dest_ip_format, destAdrs));
        tv_destport = findViewById(R.id.tv_destport);
        tv_localip = findViewById(R.id.tv_localip);
        // Display current localAdrs immediately (fallback to Not found); onResume will refresh
        String showLocalNow = (localAdrs == null || "0.0.0.0".equals(localAdrs)) ? "Not found" : localAdrs;
        tv_localip.setText(getString(R.string.local_ip_format, showLocalNow));
        tv_destport.setText(getString(R.string.dest_port_format, destPort));

        tv_recv = findViewById(R.id.tv_recv);
        tv_msg = findViewById(R.id.tv_msg);
        tv[0] = findViewById(R.id.tv0);
        tv[1] = findViewById(R.id.tv1);

        // Row1: Forward1..3
        Button bt_forward1 = findViewById(R.id.bt_forward1);
        Button bt_forward2 = findViewById(R.id.bt_forward2);
        Button bt_forward3 = findViewById(R.id.bt_forward3);
        bt_forward1.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.forward1)));
        bt_forward2.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.forward2)));
        bt_forward3.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.forward3)));

        // Row2: Right / Stop / Left
        Button bt_right = findViewById(R.id.bt_right);
        Button bt_stop = findViewById(R.id.bt_stop);
        Button bt_left = findViewById(R.id.bt_left);
        bt_right.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.right)));
        bt_stop.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.stop)));
        bt_left.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.left)));

        // Row3: Backward1..3
        Button bt_backward1 = findViewById(R.id.bt_backward1);
        Button bt_backward2 = findViewById(R.id.bt_backward2);
        Button bt_backward3 = findViewById(R.id.bt_backward3);
        bt_backward1.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.backward1)));
        bt_backward2.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.backward2)));
        bt_backward3.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.backward3)));

        // Row4: LineTrace
        Button bt_linetrace = findViewById(R.id.bt_linetrace);
        if (linetraceToggleMode) {
            // トグルモード：表示は on/off を切り替える
            bt_linetrace.setText(isLineTraceOn ? getString(R.string.linetrace_on) : getString(R.string.linetrace_off));
            bt_linetrace.setOnClickListener(new LineTraceToggleListener(bt_linetrace));
        } else {
            // モータ送信モード：ボタンは単にコマンドを送る（表示は短いコマンド名）
            bt_linetrace.setText(getString(R.string.linetrace_cmd));
            bt_linetrace.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.linetrace_cmd)));
        }

        // Row5: TP / Distance (Light removed)
        Button bt_tp = findViewById(R.id.bt_tp);
        Button bt_distance = findViewById(R.id.bt_distance);
        bt_tp.setOnClickListener(new ButtonClickListenerSensor(getString(R.string.tp)));
        bt_distance.setOnClickListener(new ButtonClickListenerSensor(getString(R.string.dt)));

        UDP_Receive udpr = new UDP_Receive(mHandler);
        udpr.start();

        // 初回起動時はトグルモードなら LineTrace を OFF としてデバイス側に送信して同期する
        if (savedInstanceState == null) {
            isLineTraceOn = false;
            if (linetraceToggleMode) {
                String payload = getString(R.string.linetrace_off) + "\n";
                Log.d("LineTrace", "Initial sync: sending \"" + payload.trim() + "\"");
                UDP_Send us = new UDP_Send(destAdrs, destPort, payload);
                try { us.start(); } catch (IllegalThreadStateException e) { Log.e("UDP", "Thread error", e); }
                try { us.join(); } catch (InterruptedException e) { Log.e("UDP", "Join error", e); }
            }
        }
    }

    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == 1) {
                String readMessage = (String) msg.obj;
                if (readMessage == null) return;
                String trimmed = readMessage.trim();

                // 受信表示は常に更新
                count++;
                TextView tv_recv = findViewById(R.id.tv_recv);
                tv_recv.setText(getString(R.string.recv_data_format, count, trimmed));

                // 受信文字列が "linetrace" のときはトグルモードのみフラグをトグルして表示を切り替える
                if (trimmed.equalsIgnoreCase("linetrace") && linetraceToggleMode) {
                    isLineTraceOn = !isLineTraceOn;
                    Button bt_linetrace = findViewById(R.id.bt_linetrace);
                    bt_linetrace.setText(isLineTraceOn ? getString(R.string.linetrace_on) : getString(R.string.linetrace_off));
                    Log.d("LineTrace", "Received 'linetrace' -> toggled to " + (isLineTraceOn ? "ON" : "OFF"));
                }
            }
        }
    };

    class ButtonClickListenerMotor implements OnClickListener{
        String btn;
        ButtonClickListenerMotor(String arg_btn) { btn = arg_btn; }
        public void onClick(View v){
            Log.d("UDP test", "Button Click:"+btn);
            String sendStr = btn + "\n";
            UDP_Send us = new UDP_Send(destAdrs, destPort, sendStr);
            try { us.start(); } catch (IllegalThreadStateException e) { Log.e("UDP", "Thread error", e); }
            try { us.join(); } catch (InterruptedException e) { Log.e("UDP", "Join error", e); }
        }
    }

    class ButtonClickListenerSensor implements OnClickListener{
        String btn;
        ButtonClickListenerSensor(String arg_btn) { btn = arg_btn; }
        public void onClick(View v){
            Log.d("UDP test", "Sensor Button Click: "+btn);
            UDP_Client uc = new UDP_Client(destAdrs, destPort, "Sensor="+btn+"\n", mHandler);
            try { uc.start(); } catch (IllegalThreadStateException e) { Log.e("UDP", "Thread error", e); }
            try { uc.join(); } catch (InterruptedException e) { Log.e("UDP", "Join error", e); }
        }
    }

    // LineTrace のトグルリスナ
    class LineTraceToggleListener implements OnClickListener {
        private final Button btn;
        LineTraceToggleListener(Button b) { btn = b; }

        @Override
        public void onClick(View v) {
            isLineTraceOn = !isLineTraceOn;
            String label = isLineTraceOn ? getString(R.string.linetrace_on) : getString(R.string.linetrace_off);
            btn.setText(label);
            Log.d("LineTrace", "Toggled: " + (isLineTraceOn ? "ON" : "OFF"));
            // 送信は文字列で ON/OFF を表現する（"LineTraceOn" / "LineTraceOff"）
            String payload = (isLineTraceOn ? getString(R.string.linetrace_on) : getString(R.string.linetrace_off)) + "\n";
            Log.d("LineTrace", "Sending: \"" + payload.trim() + "\"");
            UDP_Send us = new UDP_Send(destAdrs, destPort, payload);
            try { us.start(); } catch (IllegalThreadStateException e) { Log.e("UDP", "Thread error", e); }
            try { us.join(); } catch (InterruptedException e) { Log.e("UDP", "Join error", e); }
         }
     }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_LINETRACE_ON, isLineTraceOn);
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        if (savedInstanceState != null) {
            isLineTraceOn = savedInstanceState.getBoolean(KEY_LINETRACE_ON, false);
            Button bt_linetrace = findViewById(R.id.bt_linetrace);
            if (linetraceToggleMode) {
                bt_linetrace.setText(isLineTraceOn ? getString(R.string.linetrace_on) : getString(R.string.linetrace_off));
                // 復元時にデバイス側にも現在状態を通知して UI と同期させる（文字列で送信）
                String payload = (isLineTraceOn ? getString(R.string.linetrace_on) : getString(R.string.linetrace_off)) + "\n";
                Log.d("LineTrace", "Restore sync: sending \"" + payload.trim() + "\"");
                UDP_Send us = new UDP_Send(destAdrs, destPort, payload);
                try { us.start(); } catch (IllegalThreadStateException e) { Log.e("UDP", "Thread error", e); }
                try { us.join(); } catch (InterruptedException e) { Log.e("UDP", "Join error", e); }
             } else {
                 // モードが変わっている場合は表示だけ更新
                 bt_linetrace.setText(getString(R.string.linetrace_cmd));
             }
         }
     }

    @Override
    protected void onResume() {
        super.onResume();
        // 更新処理を走らせて UI に表示
        updateLocalIpDisplay();
    }

    // 非同期で IP を取得して UI を更新する
    private void updateLocalIpDisplay() {
        new Thread(() -> {
            String ip = getLocalIpAddressEnhanced();
            localAdrs = ip;
            Log.d("IP", "updateLocalIpDisplay -> " + ip);
            runOnUiThread(() -> {
                if (tv_localip != null) {
                    String show = (ip == null || "0.0.0.0".equals(ip)) ? "Not found" : ip;
                    tv_localip.setText(getString(R.string.local_ip_format, show));
                }
            });
        }).start();
    }

    // WifiManager で取得を試し、失敗したら NetworkInterface 列挙にフォールバック
    private String getLocalIpAddressEnhanced() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                WifiInfo wi = wm.getConnectionInfo();
                if (wi != null) {
                    int ip = wi.getIpAddress();
                    if (ip != 0) {
                        try {
                            String formatted = Formatter.formatIpAddress(ip);
                            if (formatted != null && formatted.length() > 0 && !formatted.equals("0.0.0.0")) return formatted;
                        } catch (Exception e) {
                            // ignore and fallback
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.w("IP", "Wifi IP retrieval failed", e);
        }
        return getLocalIpAddress();
    }

    private String getLocalIpAddress() {
        try {
            for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces(); en.hasMoreElements();) {
                NetworkInterface intf = en.nextElement();
                if (!intf.isUp() || intf.isLoopback()) continue;
                for (Enumeration<InetAddress> enumIpAddr = intf.getInetAddresses(); enumIpAddr.hasMoreElements();) {
                    InetAddress inetAddress = enumIpAddr.nextElement();
                    if (!inetAddress.isLoopbackAddress() && inetAddress instanceof Inet4Address) {
                        return inetAddress.getHostAddress();
                    }
                }
            }
        } catch (SocketException ex) {
            Log.e("IP", "Failed to get local IP", ex);
        }
        return "0.0.0.0";
    }
 }