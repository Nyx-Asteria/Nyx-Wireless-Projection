package hmgapi.mods.wireless.dipo;
import java.io.File;
import static hmgapi.mods.wireless.dipo.SessionLogPolicy.Level.*;
import static hmgapi.mods.wireless.dipo.SessionLogPolicy.Category.*;
/** Cross-package test adapter; not shipped in hooks.jar. */
public final class RecordingExportFixture {
    public static void record(File root)throws Exception{
        final long[] time={1000};
        DiagnosticJournal j=new DiagnosticJournal(root,()->time[0],null);
        IdentityJournal i=new IdentityJournal(root,()->time[0]);
        try{
            j.event(INFO,CORE,"DiPO ready");
            j.begin();j.event(INFO,BLUETOOTH,"SPP scheduled");
            j.started();j.event(ERROR,TRANSPORT,"synthetic delivery failure");
            j.event(INFO,CORE,"psk=fixture-private");
            j.end("projection finalized");
            i.event("native identity configure result=0",false);
            time[0]+=30000;i.tick();j.tick();
        }finally{
            j.close();i.close();
            if(!j.await(20000)||!i.await(20000))throw new AssertionError("writers did not stop");
        }
    }
}
