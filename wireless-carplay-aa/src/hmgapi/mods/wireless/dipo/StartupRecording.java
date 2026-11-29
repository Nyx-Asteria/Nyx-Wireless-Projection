package hmgapi.mods.wireless.dipo;

import android.content.Context;

/** Independent bounded startup segments; no projection callback required for export. */
public final class StartupRecording {
    private final SessionRecording recorder;
    private boolean active;
    // Random per recorder lifetime, not a phone or vehicle identifier.
    private final String processEpoch=java.util.UUID.randomUUID().toString();
    public StartupRecording(Context context,String folder) {
        recorder=new SessionRecording(context,folder,false);
        checkpoint("WCP independent startup recorder initialized");
        Thread worker=new Thread(new Runnable(){public void run(){
            try {
                for(;;){Thread.sleep(30000);rotate();}
            }catch(InterruptedException stopped){Thread.currentThread().interrupt();rotate();}
        }},"wcp-startup-rotate");
        worker.setDaemon(true);
        worker.start();
    }
    public synchronized void record(String message){ append(message,false,false); }
    public synchronized void checkpoint(String message){ append(message,false,true); }
    public synchronized void error(String message){ append(message,true,true); }
    private void append(String message,boolean error,boolean checkpoint){
        try{
            if(!active){
                recorder.start("WCP startup diagnostic segment process_epoch="+processEpoch
                    +" monotonic_ms="+android.os.SystemClock.elapsedRealtime());
                active=true;
            }
            if(checkpoint)recorder.checkpoint(message,error);
            else recorder.record(message);
        }catch(RuntimeException|LinkageError failure){
            android.util.Log.e("HMG-API","WCP startup recording failed: "+failure.getClass().getSimpleName());
        }
    }
    public synchronized void rotate(){
        try{if(active)recorder.end("periodic startup checkpoint");}
        catch(RuntimeException|LinkageError failure){
            android.util.Log.e("HMG-API","WCP startup checkpoint failed: "+failure.getClass().getSimpleName());
        }finally{active=false;}
    }
}
