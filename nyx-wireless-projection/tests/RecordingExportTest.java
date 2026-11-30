package hmgapi.mods.sessionexport;
import java.io.*;
import java.nio.file.Files;
import hmgapi.mods.wireless.dipo.RecordingExportFixture;
public final class RecordingExportTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void delete(File f){File[] entries=f.listFiles();if(entries!=null)for(File e:entries)delete(e);f.delete();}
    static String read(File f)throws Exception{return new String(Files.readAllBytes(f.toPath()),"UTF-8");}
    public static void main(String[] args)throws Exception{
        File root=Files.createTempDirectory("nwp-record-export").toFile();
        try{
            File local=new File(root,"local");check(local.mkdir(),"local");
            File usb=new File(root,"usb");check(usb.mkdir(),"usb");
            RecordingExportFixture.record(local);
            String[] sources={"nwp-session-bundles","nwp-startup-bundles","nwp-iap2-startup-bundles"};
            String[] targets={"sessions","startup-dipo","startup-iap2"};
            String[] evidence={"synthetic delivery failure","DiPO ready","native identity configure result=0"};
            for(int k=0;k<sources.length;k++){
                File src=new File(local,sources[k]),dst=new File(usb,targets[k]);
                File[] bundles=src.listFiles();check(bundles!=null&&bundles.length==1,"one finalized bundle "+sources[k]);
                SessionExporter.exportBundles(src,dst,()->{});
                File exported=new File(dst,bundles[0].getName());
                check(new File(exported,"COMPLETE.txt").isFile(),"verified completion");
                check(SessionExporter.verifiedBundleMarker(bundles[0]),"source marker");
                String log=read(new File(exported,"session.log"));
                check(log.equals(read(new File(bundles[0],"session.log"))),"exact payload");
                check(log.contains(evidence[k])&&!log.contains("fixture-private"),"safe expected evidence");
                SessionExporter.exportBundles(src,dst,()->{});
                check(dst.listFiles().length==1,"idempotent export");
            }
            System.out.println("RecordingExportTest passed");
        }finally{delete(root);}
    }
}
