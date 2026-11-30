"""Exercise the actual scheduling methods with a fake Android handler and BTCM."""
from pathlib import Path
import tempfile, subprocess
root=Path(__file__).resolve().parents[2]
src=root/"src/hmgapi/mods/wireless/dipo"
bridge=(src/"Bridge.java").read_text()
def method(signature):
    start=bridge.index(signature)
    i=bridge.index("{",start)
    depth=1
    j=i+1
    while depth:
        if bridge[j]=="{": depth+=1
        if bridge[j]=="}": depth-=1
        j+=1
    return bridge[start:j]
java="""
import java.util.*;
public class SppScheduleTest {
    static final long SPP_CONNECT_DELAY_MS=SppTiming.BASELINE_MS;
    static volatile long initialSppDelayMs=SPP_CONNECT_DELAY_MS;
    static boolean sUsb,sSession,sCpWireless;
    static String sAddr="fixture";
    static Object sIap2=new Object();
    static HfDeviceBTCMManager sBtcm=new HfDeviceBTCMManager();
    static boolean enabled(){return true;}
    static long clock;
    static long now(){return clock;}
    static class HfDeviceBTCMManager {
        boolean connected;
        int calls;
        boolean IbtcmIsSppConnectedDevice(String addr){return connected;}
        boolean IbtcmSppConnect(String addr){calls++;return true;}
    }
    static class Handler {
        Runnable run; long delay;
        void postDelayed(Runnable task,long d){run=task;delay=d;}
    }
    static Handler h=new Handler();
    static Handler handler(){return h;}
    static void onSppUp(String addr){}
    static void log(String m){}
    static void error(String m,Throwable t){throw new AssertionError(t);}
    static class SessionLogPolicy {enum Category{BLUETOOTH}}
    static class Dipo {
        static List<String> messages=new ArrayList<>();
        static void diagnosticBegin(){}
        static void diag(SessionLogPolicy.Category c,String m){messages.add(m);}
    }
    static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
""" + "\n".join(method(x) for x in ["static void configureSppTiming(", "static void scheduleSppConnect(", "static void onUsbGone("]) + """
    public static void main(String[] args){
        String[] choices={"3000","1500","500","0",null,"-1","999","garbage"};
        long[] expected={3000,1500,500,0,3000,3000,3000,3000};
        for(int k=0;k<choices.length;k++){
            configureSppTiming(choices[k]);
            scheduleSppConnect("fixture","btcm_connection_event");
            check(h.delay==expected[k],"initial delay "+choices[k]);
            int prior=sBtcm.calls; clock+=h.delay;h.run.run();
            check(sBtcm.calls==prior+1,"one existing connect call");
            onUsbGone();check(h.delay==3000,"USB recovery fixed");
        }
        configureSppTiming("0");scheduleSppConnect("fixture","manager_ready_existing_hfp");
        int prior=sBtcm.calls;sUsb=true;h.run.run();
        check(sBtcm.calls==prior,"USB guard unchanged");
        sUsb=false;sBtcm.connected=true;scheduleSppConnect("fixture","btcm_connection_event");
        h.run.run();check(sBtcm.calls==prior,"already-up guard unchanged");
        check(Dipo.messages.toString().contains("schedule_to_execute_ms="),"actual timing recorded");
        check(Dipo.messages.toString().contains("USB recovery scheduled delay_ms=3000"),"USB timing evidence");
        System.out.println("SPP timing trial policy and actual scheduling methods passed");
    }
}
"""
with tempfile.TemporaryDirectory() as tmp:
    p=Path(tmp)
    (p/"SppScheduleTest.java").write_text(java)
    (p/"SppTiming.java").write_text((src/"SppTiming.java").read_text().replace("package hmgapi.mods.wireless.dipo;",""))
    subprocess.run(["javac","--release","8",str(p/"SppScheduleTest.java"),str(p/"SppTiming.java")],check=True)
    subprocess.run(["java","-cp",tmp,"SppScheduleTest"],check=True)
