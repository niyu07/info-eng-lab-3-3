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

public class MainActivity extends AppCompatActivity {

    private final String destAdrs = "10.0.6.139";  // r3pi
    private final int destPort = 50000;

    private TextView tv_destip;
    private TextView tv_destport;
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

        tv_destip = findViewById(R.id.tv_destip);
        tv_destip.setText(getString(R.string.dest_ip_format, destAdrs));
        tv_destport = findViewById(R.id.tv_destport);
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
        bt_linetrace.setOnClickListener(new ButtonClickListenerMotor(getString(R.string.linetrace)));

        // Row5: TP / Distance (Light removed)
        Button bt_tp = findViewById(R.id.bt_tp);
        Button bt_distance = findViewById(R.id.bt_distance);
        bt_tp.setOnClickListener(new ButtonClickListenerSensor(getString(R.string.tp)));
        bt_distance.setOnClickListener(new ButtonClickListenerSensor(getString(R.string.dt)));

        UDP_Receive udpr = new UDP_Receive(mHandler);
        udpr.start();
    }

    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == 1) {
                String readMessage = (String) msg.obj;
                count++;
                TextView tv_recv = findViewById(R.id.tv_recv);
                tv_recv.setText(getString(R.string.recv_data_format, count, readMessage));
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
}
