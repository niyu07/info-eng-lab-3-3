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

// 発展課題用
import java.net.*;
import java.util.Enumeration;

public class MainActivity extends AppCompatActivity {

    private String destAdrs = "10.0.6.139";  // r3pi
    private int destPort = 50000;

    private TextView tv_destip;
    private TextView tv_destport;

    private TextView tv_recv;
    private TextView tv_msg;
    private TextView[] tv = new TextView[2];
    private int count = 0;
    //private SensingDataView sdView;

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

        tv_destip = findViewById(R.id.tv_destip);
        tv_destip.setText("Destination IPv4 Address="+destAdrs);
        tv_destport = findViewById(R.id.tv_destport);
        tv_destport.setText("Destination Port="+destPort);

        tv_recv = findViewById(R.id.tv_recv);

        tv_msg = findViewById(R.id.tv_msg);
        //TextView tv_ip = findViewById(R.id.tv_msg);
        //tv_ip.setText(getIpAddress());

        tv[0] = findViewById(R.id.tv0);
        tv[1] = findViewById(R.id.tv1);

        Button bt_forward = findViewById(R.id.bt_forward);
        bt_forward.setText("Forward");
        Button bt_left = findViewById(R.id.bt_left);
        bt_left.setText("Left");
        Button bt_stop = findViewById(R.id.bt_stop);
        bt_stop.setText("Stop");
        Button bt_right = findViewById(R.id.bt_right);
        bt_right.setText("Right");
        Button bt_backward = findViewById(R.id.bt_backward);
        bt_backward.setText("Backward");

        // ボタンを押したときに呼ばれるメソッドを指定
        bt_forward.setOnClickListener(new ButtonClickListenerMotor("Forward"));
        bt_stop.setOnClickListener(new ButtonClickListenerMotor("Stop"));
        // 他のボタン用のリスナも登録してください

        Button bt_linetrace = findViewById(R.id.bt_linetrace);
        bt_linetrace.setText("Linetrace (現在はOFF)");
        // ボタンを押したときに呼ばれるメソッドを指定
        // bt_linetrace.setOnClickListener(new ButtonClickListenerLineTrace());

        Button bt_tp = findViewById(R.id.bt_tp);
        bt_tp.setText("Temperature");
        bt_tp.setOnClickListener(new ButtonClickListenerSensor("TP"));

        //sdView = findViewById(R.id.sdView1);

        UDP_Receive udpr;
        udpr = new UDP_Receive(mHandler);
        udpr.start();
    }

    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    String readMessage = (String) msg.obj;
                    count++;
                    tv_recv.setText(count + " 受信: " + readMessage);

                    break;
            }
        }
    };
    class ButtonClickListenerMotor implements OnClickListener{
        //ボタンを押したときに呼ばれるメソッド
        String btn;
        ButtonClickListenerMotor(String arg_btn)
        {
            btn = arg_btn;
        }

        public void onClick(View v){
            Log.d("UDP test", "Button Click:"+btn);

            // UDPパケット送信用のソケットを作成
            // データ送信の実行
            if (btn.equals("Forward")) {
                UDP_Send us = new UDP_Send(destAdrs, destPort, "Forward\n");

                try {
                    us.start();
                } catch (IllegalThreadStateException e) {
                    e.printStackTrace();
                }

                try {
                    us.join();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            } else if (btn.equals("Stop")) {
                UDP_Send us = new UDP_Send(destAdrs, destPort, "Stop\n");

                try {
                    us.start();
                } catch (IllegalThreadStateException e) {
                    e.printStackTrace();
                }

                try {
                    us.join();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    class ButtonClickListenerSensor implements OnClickListener{
        //ボタンを押したときに呼ばれるメソッド
        String btn;
        ButtonClickListenerSensor(String arg_btn)
        {
            btn = arg_btn;
        }

        public void onClick(View v){
            Log.d("UDP test", "Sensor Button Click");

            // UDPパケット送受信用のソケットを作成
            UDP_Client uc = new UDP_Client(destAdrs, destPort,
                    "Sensor="+btn+"\n", mHandler);
            try {
                uc.start();
            } catch (IllegalThreadStateException e) {
                e.printStackTrace();
            }

            try {
                uc.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
}
