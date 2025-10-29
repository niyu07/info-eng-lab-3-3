package hcu.info.cne.kexp3_04sample;

import android.util.Log;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import android.os.Handler;

public class UDP_Client extends Thread
{
    private final int RECEIVEMAX = 255;

    private InetAddress dAddr;
    private int dPort;
    private DatagramSocket dSocket;
    private DatagramPacket recvPacket;

    private String sendingMessage;
    private String receivedMessage;

    private Handler mHandler;

    public UDP_Client(String addr, int port, String msg, Handler argHandler)
    {
        super();
        setDestAdrs(addr);
        setDestPort(port);
        sendingMessage = msg;
        mHandler = argHandler;
        try{
            dSocket = new DatagramSocket();  // データグラムソケットを開く
        } catch (SocketException e) {
            Log.e("udp", "soket:"+e.getMessage());
        }
        recvPacket = new DatagramPacket(new byte[RECEIVEMAX], RECEIVEMAX);
        receivedMessage = new String("");
    }

    public void run()
    {
        // サーバに UDP パケット送信する
        sendMessage(sendingMessage);
        // サーバから UDP パケットを受信する
        receiveMessage();
        // 文字列 orgStr の末尾が改行文字('\n')なら，削除した文字列を返す．
        // そうでなければ，そのまま文字列を返す．
        receivedMessage = deleteLF(receivedMessage);        
        // receivedMessage を番号1で Activity のスレッドに返す
        mHandler.obtainMessage(1, receivedMessage.length(), -1, receivedMessage)
                .sendToTarget();
    }

    protected String sendMessage(String str)
    {
        byte[] bytes = null;
        int str_len = str.length();
        bytes = str.getBytes();
        // 送信するパケットの情報を Log.d に表示
        Log.d("udp", "msg:"+str);
        Log.d("udp", "msgLen:"+str_len);
        Log.d("udp", "addr:"+dAddr.getHostAddress());
        Log.d("udp", "port:"+dPort);
        // パケットを生成        
        DatagramPacket sendPacket = new DatagramPacket(bytes, str_len, dAddr, dPort);//パケットを作成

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

    // UDPパケットを受信して receivedMessage に保存する
    private void receiveMessage()
    {
        try {
            dSocket.receive(recvPacket);
        } catch (IOException e) {
            Log.e("udp", "receive():"+e.getMessage());
        }
        String tmpMessage = new String(recvPacket.getData());
        receivedMessage = tmpMessage.substring(0, recvPacket.getLength());
        Log.d("udp", "msg:"+receivedMessage);
        Log.d("udp", "msgLen:"+receivedMessage.length());
        Log.d("udp", "addr:"+recvPacket.getAddress().getHostAddress());
        Log.d("udp", "port:"+recvPacket.getPort());
        recvPacket.setLength(RECEIVEMAX);      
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

    public String get_data()
    {
        return receivedMessage;
    }

    // 文字列 orgStr の末尾が改行文字('\n')なら，削除した文字列を返す．
    // そうでなければ，そのまま文字列を返す．
    private String deleteLF(String orgStr)
    {
        String retStr;
        if (orgStr.charAt(orgStr.length()-1) == '\n') {
            retStr = orgStr.substring(0, orgStr.length()-1);
            Log.d("udp", "deleteLF:"+retStr);
        } else {
            retStr = new String(orgStr);
        }
        Log.d("udp", "deleteLF len:"+retStr.length());
        return retStr;
    }    
}
