"""Run the actual Bridge receive methods against a controlled Binder double."""
from pathlib import Path
import subprocess
import tempfile

source = Path(__file__).resolve().parents[2] / "src/hmgapi/mods/wireless/dipo/Bridge.java"
body = source.read_text()
def method(signature):
    start = body.index(signature)
    opening = body.index("{", start)
    depth = 1
    end = opening + 1
    while depth:
        depth += (body[end] == "{") - (body[end] == "}")
        end += 1
    return body[start:end]

java = """
import java.util.*;
import java.util.concurrent.*;
public class ReceiveTest {
    interface IIap2Service { void Iap2SvcTransportReadDone(byte[] b, int n); }
    static volatile boolean sCpConnected, sCpClient, sUsb, sCpWireless, sSession;
    static volatile String sAddr;
    static boolean bridgeEnabled = true;
    static boolean enabled() { return bridgeEnabled; }
    static final long SPP_CONNECT_DELAY_MS = 3000;
    static final class FakeHandler {
        final ArrayDeque<Runnable> work = new ArrayDeque<>();
        boolean postDelayed(Runnable r,long delay) { check(delay==3000,"existing delay"); work.add(r); return true; }
        void next() { work.remove().run(); }
    }
    static final FakeHandler queue = new FakeHandler();
    static FakeHandler handler() { return queue; }
    static final class HfDeviceBTCMManager {
        final List<String> queries = new ArrayList<>(), connects = new ArrayList<>();
        Runnable duringQuery;
        boolean connected;
        boolean IbtcmIsSppConnectedDevice(String addr) {
            queries.add(addr);
            if (duringQuery != null) duringQuery.run();
            return connected;
        }
        boolean IbtcmSppConnect(String addr) { connects.add(addr); return true; }
    }
    static volatile HfDeviceBTCMManager sBtcm;
    static volatile SppRequest pendingSppConnect;
    static void log(String s) {}
    static void sendDetach() {}
    static void startCpClient(String why) { sCpClient=true; }
    static final java.util.concurrent.atomic.AtomicInteger btGeneration = new java.util.concurrent.atomic.AtomicInteger();
    static volatile IIap2Service sIap2;
    static volatile Object sCp;
    static final int MAX_PENDING = 64;
    static final ArrayList<byte[]> sPendingIn = new ArrayList<>();
    static long diagnosticRxOverflow;
    static long diagnosticRxAttempts, diagnosticRxFailures, diagnosticRxTotalMs, diagnosticRxMaxMs;
    static long now() { return System.nanoTime()/1000000L; }
    static boolean rxDraining;
    static long rxGeneration;
    static void startCpClient(String why, long generation) {
        synchronized (sPendingIn) {
            if (generation != rxGeneration || sUsb || sCpClient) return;
            sCpClient=true; sCpConnected=false;
        }
    }
    static int errors;
    static void error(String why, Throwable t) { errors++; }
""" + "\n".join(method(s) for s in (
    "static void onCpIapIn(", "static boolean onCpClientConnected(", "private static void acceptReceive(", "private static void flushPending(", "private static void resetReceive(", "private static void replaceReceiveService(", "private static boolean currentBtAttach(", "private static synchronized void failBtAttach(", "private static synchronized void invalidateBtAttach(",
    "private static final class SppRequest", "private static boolean currentSppConnect(",
    "private static synchronized void finishSppConnect(", "static void scheduleSppConnect(final String addr)",
    "private static synchronized void scheduleSppConnect(", "static synchronized void onSppDown("
)) + """
    static void check(boolean v,String msg) { if(!v) throw new AssertionError(msg); }
    static void send(int n) { onCpIapIn(null,new byte[]{(byte)n},1); }
    static void await(CountDownLatch l) {
        try { check(l.await(3,TimeUnit.SECONDS),"latch timeout"); }
        catch(InterruptedException e){ throw new AssertionError(e); }
    }
    public static void main(String[] args) throws Exception {
        List<Integer> seen=Collections.synchronizedList(new ArrayList<Integer>());
        sIap2=(b,n)->seen.add((int)b[0]);
        byte[] reusable={1,99};
        onCpIapIn(null,reusable,1); reusable[0]=55;
        send(2); check(seen.isEmpty(),"buffer until connected");
        onCpClientConnected(rxGeneration); check(seen.equals(Arrays.asList(1,2)),"copy and FIFO");
        seen.clear();
        CountDownLatch entered=new CountDownLatch(1), release=new CountDownLatch(1);
        sIap2=(b,n)->{seen.add((int)b[0]);if(b[0]==3){entered.countDown();await(release);}};
        Thread first=new Thread(()->send(3));first.setDaemon(true);first.start();await(entered);
        Thread producer=new Thread(()->{send(4);send(5);});producer.setDaemon(true);producer.start();
        producer.join(3000);
        check(!producer.isAlive(),"Binder must not hold queue lock");
        check(seen.equals(Arrays.asList(3)),"only one drain owner");
        release.countDown();first.join(3000);
        check(!first.isAlive()&&seen.equals(Arrays.asList(3,4,5)),"concurrent FIFO");
        seen.clear();sCpConnected=false;
        for(int i=0;i<65;i++)send(i);
        check(sPendingIn.size()==64&&diagnosticRxOverflow==1,"bounded queue");
        onCpClientConnected(rxGeneration);check(seen.size()==64&&seen.get(63)==63,"drain retained packets");
        seen.clear();sIap2=(b,n)->{if(b[0]==7)throw new IllegalStateException("fixture");seen.add((int)b[0]);};
        send(7);send(8);check(errors==1&&seen.equals(Arrays.asList(8)),"failure releases drain ownership");
        sUsb=true;send(9);check(seen.equals(Arrays.asList(8)),"USB excludes wireless receive");
        sUsb=false;seen.clear();
        CountDownLatch oldEntered=new CountDownLatch(1), oldRelease=new CountDownLatch(1);
        CountDownLatch newEntered=new CountDownLatch(1), newRelease=new CountDownLatch(1);
        sIap2=(b,n)->{seen.add((int)b[0]);oldEntered.countDown();await(oldRelease);};
        Thread oldDrain=new Thread(()->send(10));oldDrain.setDaemon(true);oldDrain.start();await(oldEntered);
        send(11);resetReceive();
        sIap2=(b,n)->{seen.add((int)b[0]);if(b[0]==12){newEntered.countDown();await(newRelease);}};
        send(12);
        Thread newDrain=new Thread(()->onCpClientConnected(rxGeneration));newDrain.setDaemon(true);newDrain.start();await(newEntered);
        send(13);oldRelease.countDown();oldDrain.join(3000);
        check(!oldDrain.isAlive()&&seen.equals(Arrays.asList(10,12)),"old drain must not consume new queue");
        send(14);check(seen.equals(Arrays.asList(10,12)),"old drain must not release new ownership");
        newRelease.countDown();newDrain.join(3000);
        check(!newDrain.isAlive()&&seen.equals(Arrays.asList(10,12,13,14)),"new generation FIFO and old queue discarded");
        long stale = rxGeneration;
        resetReceive(); sCpClient=false;
        acceptReceive(new Object(),new byte[]{15},stale);
        check(!sCpClient && sPendingIn.isEmpty(),"stale producer cannot resurrect client");
        check(!onCpClientConnected(stale) && !sCpConnected,"stale connection rejected");
        send(16); check(sPendingIn.size()==1,"current producer accepted");
        check(!onCpClientConnected(stale) && !sCpConnected,"old connection cannot drain new queue");
        check(onCpClientConnected(rxGeneration) && seen.get(seen.size()-1)==16,"current connection drains");
        sUsb=true;resetReceive();
        check(!onCpClientConnected(rxGeneration),"USB rejects connection");
        check(diagnosticRxFailures==1 && diagnosticRxAttempts>0,"aggregate receive metrics");
        sUsb=false; sCpClient=true;
        seen.clear();
        CountDownLatch serviceEntered=new CountDownLatch(1), serviceRelease=new CountDownLatch(1);
        IIap2Service oldService=(b,n)->{seen.add((int)b[0]);serviceEntered.countDown();await(serviceRelease);};
        replaceReceiveService(oldService);
        onCpClientConnected(rxGeneration);
        Thread blocked=new Thread(()->send(17));blocked.setDaemon(true);blocked.start();await(serviceEntered);
        send(18);
        long prior=rxGeneration;
        IIap2Service replacement=(b,n)->seen.add((int)b[0]);
        replaceReceiveService(replacement);
        check(rxGeneration!=prior && !sCpConnected && sPendingIn.isEmpty(),"replacement invalidates old link");
        send(19);check(seen.equals(Arrays.asList(17)),"replacement waits for connection");
        check(onCpClientConnected(rxGeneration),"replacement connects");
        serviceRelease.countDown();blocked.join(3000);
        check(!blocked.isAlive() && seen.equals(Arrays.asList(17,19)),"old service cannot drain replacement");
        long stable=rxGeneration;
        replaceReceiveService(replacement);
        check(stable==rxGeneration && sCpConnected,"same service does not reset");
        sUsb=false; sCpClient=false; sCpWireless=false; sAddr="fixture"; sSession=true;
        int oldBt=btGeneration.incrementAndGet();
        check(currentBtAttach(oldBt,sAddr),"current Bluetooth attach accepted");
        invalidateBtAttach();
        sSession=true;
        int newBt=btGeneration.get();
        check(!currentBtAttach(oldBt,sAddr),"invalidated Bluetooth attach cannot revive");
        failBtAttach(oldBt);
        check(currentBtAttach(newBt,sAddr),"stale failure cannot clear newer session");
        sUsb=true;
        check(!currentBtAttach(newBt,sAddr),"USB excludes Bluetooth attach");
        invalidateBtAttach();
        sUsb=false; sSession=true;
        check(!currentBtAttach(newBt,sAddr),"USB takeover invalidates old generation even after unplug");
        // Exercise the actual delayed SPP scheduler, not a duplicate policy.
        sUsb=false; sSession=false; sCpClient=false; sCpWireless=false; sAddr=null;
        HfDeviceBTCMManager m=new HfDeviceBTCMManager(); sBtcm=m;
        scheduleSppConnect("A"); scheduleSppConnect("A");
        check(queue.work.size()==1,"duplicate event does not postpone first request");
        scheduleSppConnect("B"); queue.next();
        check(m.queries.isEmpty(),"superseded phone never queries Binder");
        queue.next();
        check(m.connects.equals(Arrays.asList("B")),"new phone connects with null attachment address");
        scheduleSppConnect("C"); onSppDown("C"); queue.next();
        check(m.queries.equals(Arrays.asList("B")),"matching down cancels pending request before attachment");
        scheduleSppConnect("D"); onSppDown("other"); queue.next();
        check(m.connects.equals(Arrays.asList("B","D")),"unrelated down does not cancel");
        scheduleSppConnect("E"); sUsb=true; invalidateBtAttach(); sUsb=false; queue.next();
        check(m.queries.equals(Arrays.asList("B","D")),"USB takeover invalidates even after unplug");
        scheduleSppConnect("F"); sCpClient=true; queue.next(); sCpClient=false;
        check(m.queries.equals(Arrays.asList("B","D")),"active channel excludes SPP");
        scheduleSppConnect("G"); HfDeviceBTCMManager replacementManager=new HfDeviceBTCMManager(); sBtcm=replacementManager;
        queue.next(); check(m.queries.equals(Arrays.asList("B","D")),"old manager not queried");
        scheduleSppConnect("old-manager",m);
        check(queue.work.isEmpty(),"late ready callback from old manager not admitted");
        sBtcm=m; m.duringQuery=()->scheduleSppConnect("new");
        scheduleSppConnect("H"); queue.next(); m.duringQuery=null;
        check(!m.connects.contains("H"),"superseded during query never connects");
        queue.next(); check(m.connects.contains("new"),"old completion cannot clear replacement");
        m.duringQuery=()->{sUsb=true; invalidateBtAttach(); sUsb=false;};
        scheduleSppConnect("I"); queue.next(); m.duringQuery=null;
        check(!m.connects.contains("I"),"USB generation change during query");
        m.duringQuery=()->{sBtcm=replacementManager;};
        scheduleSppConnect("J"); queue.next(); m.duringQuery=null; sBtcm=m;
        check(!m.connects.contains("J"),"manager replacement during query");
        m.duringQuery=()->{onSppDown("K");};
        scheduleSppConnect("K"); queue.next(); m.duringQuery=null;
        check(!m.connects.contains("K"),"matching down during query");
        m.duringQuery=()->{bridgeEnabled=false;};
        scheduleSppConnect("L"); queue.next(); m.duringQuery=null; bridgeEnabled=true;
        check(!m.connects.contains("L"),"disable during query");
        m.connected=true; scheduleSppConnect("M"); queue.next(); m.connected=false;
        check(!m.connects.contains("M"),"already connected never reconnects");
        int errorsBefore=errors; m.duringQuery=()->{throw new IllegalStateException("fixture");};
        scheduleSppConnect("N"); queue.next(); m.duringQuery=null;
        check(errors==errorsBefore+1 && pendingSppConnect==null,"failed query releases pending request");
        scheduleSppConnect("N"); queue.next();
        check(m.connects.contains("N") && pendingSppConnect==null,"retry after failure");
        System.out.println("Bridge receive, Bluetooth generation and delayed SPP scheduler checks passed");
    }
}
"""
with tempfile.TemporaryDirectory() as tmp:
    path = Path(tmp) / "ReceiveTest.java"
    path.write_text(java)
    subprocess.run(["javac", "--release", "8", str(path)], check=True, timeout=20)
    subprocess.run(["java", "-cp", tmp, "ReceiveTest"], check=True, timeout=20)
