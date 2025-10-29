package hcu.info.cne.kexp3_04sample;

import java.net.DatagramSocket;
import java.net.DatagramPacket;
import java.net.SocketException;
import java.io.IOException;

import android.os.Handler;
import android.util.Log;

public class UDP_Receive extends Thread
{
    final int RECEIVEMAX = 255;
    final int servPort = 50000;
    private Handler mHandler;
    private DatagramSocket dSocket;
    private DatagramPacket recvPacket;
    private String receivedMessage;

    public UDP_Receive(Handler tmpHandler)
    {
        super();
        mHandler = tmpHandler;
        try {
            dSocket = new DatagramSocket(servPort);
        } catch (SocketException e) {
            Log.e("udp", "socket:"+e.getMessage());
        }
        recvPacket = new DatagramPacket(new byte[RECEIVEMAX], RECEIVEMAX);
        receivedMessage = new String("");
    }

    public void run()
    {
        for (;;) {
            // UDPパケットを受信して receivedMessage に保存する
            receiveMessage();
            // 文字列 orgStr の末尾が改行文字('\n')なら，削除した文字列を返す．
            // そうでなければ，そのまま文字列を返す．
            receivedMessage = deleteLF(receivedMessage);

            // receivedMessage を番号1で Activity のスレッドに返す
            mHandler.obtainMessage(1, receivedMessage.length(), -1, receivedMessage)
                    .sendToTarget();
        }
    }

    public String get_data()
    {
        return receivedMessage;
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
