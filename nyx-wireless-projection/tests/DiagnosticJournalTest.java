package hmgapi.mods.wireless.dipo;
import java.io.*;
import static hmgapi.mods.wireless.dipo.SessionLogPolicy.Level.*;
import static hmgapi.mods.wireless.dipo.SessionLogPolicy.Category.*;
public final class DiagnosticJournalTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static String read(File f)throws Exception{
        return new String(java.nio.file.Files.readAllBytes(f.toPath()),"UTF-8");
    }
    public static void main(String[] args)throws Exception{
        File dir=java.nio.file.Files.createTempDirectory("nwp-journal").toFile();
        final long[] now={1000};
        DiagnosticJournal journal=new DiagnosticJournal(dir,()->now[0],null);
        try{
            journal.event(INFO,CORE,"boot observed");
            journal.begin();journal.begin();
            journal.event(INFO,BLUETOOTH,"attempt one");
            now[0]+=DiagnosticJournal.ATTEMPT_MS;journal.tick();
            journal.begin();journal.started();
            journal.event(INFO,CORE,"attempt two");
            now[0]+=DiagnosticJournal.ATTEMPT_MS;journal.tick();
            journal.event(ERROR,IAP2,"actual failure");
            journal.end("observed finalization");journal.end("duplicate");
        }finally{journal.close();check(journal.await(20000),"writers stopped");}
        try{
            File[] attempts=new File(dir,"nwp-session-bundles").listFiles();
            check(attempts!=null&&attempts.length==2,"two attempts, duplicate begin ignored");
            String summaries="",timeline="";
            for(File f:attempts){summaries+=read(new File(f,"summary.txt"));timeline+=read(new File(f,"session.log"));}
            check(summaries.contains("attempt observation timed out"),"unstarted attempt expires");
            check(summaries.contains("observed finalization")&&!summaries.contains("termination=duplicate"),"started session not timed out");
            check(timeline.contains("attempt one")&&timeline.contains("actual failure")&&timeline.contains("monotonic_ms="),"recorded events");
            File[] startup=new File(dir,"nwp-startup-bundles").listFiles();
            check(startup!=null&&startup.length==1,"startup finalized separately");
            check(read(new File(startup[0],"session.log")).contains("boot observed"),"startup evidence");
            System.out.println("DiagnosticJournalTest passed");
        }finally{SessionLogWriter.delete(dir);}
    }
}
