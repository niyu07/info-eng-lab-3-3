package hcu.info.cne.kexp3_04sample;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import android.util.Log;

public class UDP_Send extends Thread
{
    private InetAddress dAddr;
    private int dPort;
    private DatagramSocket dSocket;

    private String sendingMessage;

    public UDP_Send(String addr, int port, String msg)
    {
        super();
        setDestAdrs(addr);
        setDestPort(port);
        sendingMessage = msg;
        try{
            dSocket = new DatagramSocket();  // データグラムソケットを開く
        } catch (SocketException e) {
            e.printStackTrace();
        }
    }

    public  void run()
    {
        sendMessage(sendingMessage);
    }

    public String sendMessage(String str)
    {
        byte[] bytes = null;
        int str_len = str.length();
        bytes = str.getBytes();
        // 送信するパケットの情報を Log.d に表示
        Log.d("udp", "msg:"+str);
        Log.d("udp", "msgLen:"+str_len);
        Log.d("udp", "addr:"+dAddr.getHostAddress());
        Log.d("udp", "port:"+dPort);
        // パケットを作成
        DatagramPacket sendPacket = new DatagramPacket(bytes, str_len, dAddr, dPort);
        
        try {
            // パケットを送信
            dSocket.send(sendPacket);
            // 正しく送信された場合は Log.d にメッセージを表示
            Log.d("udp","the message sent");
        } catch (IOException e) {
            e.printStackTrace();
        }
        return str;
    }
    //アドレスを設定するメソッド
    private void setDestAdrs(String str){
        try {
            dAddr = InetAddress.getByName(str);
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
    }
    //ポート番号を設定するメソッド
    private void setDestPort(int p){
        dPort = p;
    }
}