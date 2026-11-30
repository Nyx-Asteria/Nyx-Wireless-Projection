package hmgapi.mods.wireless.dipo;
import java.io.*;
public final class IdentityJournalTest {
    public static void main(String[] args)throws Exception{
        File dir=java.nio.file.Files.createTempDirectory("nwp-iap2").toFile();
        final long[] now={1000};
        IdentityJournal j=new IdentityJournal(dir,()->now[0]);
        try{
            j.event("identity configured",false);
            j.event("psk=private",false);
            now[0]+=30000;j.tick();
            j.event("availability offers=1 answers attempted=1 last result=0",false);
            j.close();j.event("not accepted after close",false);
        }finally{j.close();if(!j.await(20000))throw new AssertionError("writer running");}
        try{
            File[] files=new File(dir,"nwp-iap2-startup-bundles").listFiles();
            if(files==null||files.length!=2)throw new AssertionError("segments");
            String text="";
            for(File f:files)text+=new String(java.nio.file.Files.readAllBytes(new File(f,"session.log").toPath()),"UTF-8");
            if(!text.contains("identity configured")||!text.contains("availability offers=1")||text.contains("psk=private")||text.contains("not accepted after close"))throw new AssertionError("evidence");
            System.out.println("IdentityJournalTest passed");
        }finally{SessionLogWriter.delete(dir);}
    }
}
