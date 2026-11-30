package hmgapi.mods.sessionexport;

import java.io.*;
import java.nio.file.Files;
import java.util.Arrays;

public final class SessionExporterTest {
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    static void put(File f, String text) throws IOException {
        Files.write(f.toPath(), text.getBytes("UTF-8"));
    }
    static void remove(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File c : children) remove(c);
        f.delete();
    }

    static String hex(byte[] bytes) {
        StringBuilder out=new StringBuilder();
        for(byte b:bytes) out.append(String.format("%02x",b&255));
        return out.toString();
    }
    static void hashRegression() throws Exception {
        check(hex(SessionExporter.digest(new byte[0])).equals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"),"empty SHA-256");
        check(hex(SessionExporter.digest("abc".getBytes("UTF-8"))).equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),"abc SHA-256");
        byte[] million=new byte[1000000];Arrays.fill(million,(byte)'a');
        check(hex(SessionExporter.digest(million)).equals("cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0"),"million a SHA-256");
        java.util.Random rng=new java.util.Random(12345);
        for(int len:new int[]{1,55,56,57,63,64,65,119,120,127,128,129,32767,32768,32769,4194304}){
            byte[] data=new byte[len];rng.nextBytes(data);
            byte[] expected=java.security.MessageDigest.getInstance("SHA-256").digest(data);
            check(Arrays.equals(expected,SessionExporter.digest(data)),"one-shot boundary "+len);
            SessionExporter.Sha256 stream=new SessionExporter.Sha256();
            for(int off=0;off<len;){int n=Math.min(37,len-off);stream.update(data,off,n);off+=n;}
            check(Arrays.equals(expected,stream.digest()),"stream boundary "+len);
        }
    }
    private static void fakeProcess(File proc,String pid,String name,String ticks)throws Exception{
        File dir=new File(proc,pid);check(dir.isDirectory()||dir.mkdir(),"fake process");
        put(new File(dir,"cmdline"),name+"\u0000PRIVATE_ARGUMENT");
        StringBuilder stat=new StringBuilder(pid+" (name with ) spaces) S");
        for(int i=4;i<=21;i++)stat.append(" 0");
        stat.append(" ").append(ticks).append(" 0");
        put(new File(dir,"stat"),stat.toString());
    }
    private static String processLogs(File spool)throws Exception{
        StringBuilder out=new StringBuilder();
        File[] entries=spool.listFiles();check(entries!=null,"process spool");
        for(File entry:entries)if(entry.isDirectory() && new File(entry,"session.log").isFile())
            out.append(new String(Files.readAllBytes(new File(entry,"session.log").toPath()),"UTF-8"));
        return out.toString();
    }
    private static void processEvidence(File root)throws Exception{
        File proc=new File(root,"proc-fixture"),spool=new File(root,"process-spool"),dest=new File(root,"process-usb");
        check(proc.mkdir(),"proc fixture");
        fakeProcess(proc,"10","com.tcc.iap2server","111");
        fakeProcess(proc,"20","com.daudio.app.dipo","222");
        fakeProcess(proc,"30","com.tcc.iap2server:other","333");
        SessionExporter.ProcessEvidence observer=new SessionExporter.ProcessEvidence(proc,spool);
        observer.poll();observer.poll();
        check(spool.list().length==1,"unchanged process sample not written");
        fakeProcess(proc,"10","com.tcc.iap2server","444");
        observer.poll();
        check(spool.list().length==2,"same PID with changed start time is replacement evidence");
        remove(new File(proc,"10"));observer.poll();
        String logs=processLogs(spool);
        check(logs.contains("iap2 process_identity_changed observed_count=1"),"replacement metadata");
        check(logs.contains("iap2 not_observed observed_count=0"),"disappearance metadata");
        check(!logs.contains("PRIVATE_ARGUMENT")&&!logs.contains("10:444")&&!logs.contains("com.tcc"),"raw names, args and start tokens excluded");
        fakeProcess(proc,"11","com.tcc.iap2server","555");observer.poll();
        check(processLogs(spool).contains("iap2 observed observed_count=1"),"return metadata");
        SessionExporter.exportBundles(spool,dest,()->{});
        for(File folder:spool.listFiles())check(SessionExporter.verifiedBundleMarker(folder),"verified process export");
        for(int k=0;k<SessionExporter.ProcessEvidence.LIMIT-4;k++){
            fakeProcess(proc,"11","com.tcc.iap2server",Integer.toString(600+k));observer.poll();
        }
        check(spool.list().length==SessionExporter.ProcessEvidence.LIMIT,"bounded storage");
        for(int k=0;k<4;k++){
            fakeProcess(proc,"11","com.tcc.iap2server",Integer.toString(700+k));observer.poll();
        }
        check(spool.list().length==SessionExporter.ProcessEvidence.LIMIT,"only verified samples reclaimed");
        fakeProcess(proc,"11","com.tcc.iap2server","999");
        try{observer.poll();throw new AssertionError("unexported process evidence overwritten");}catch(IOException expected){}
        check(spool.list().length==SessionExporter.ProcessEvidence.LIMIT,"retention preserves unexported samples");
    }
    private static void processObservationGap(File root)throws Exception{
        File proc=new File(root,"proc-gap-fixture"),spool=new File(root,"process-gap-spool");
        check(proc.mkdir(),"gap fixture");
        fakeProcess(proc,"10","com.tcc.iap2server","111");
        fakeProcess(proc,"20","com.daudio.app.dipo","222");
        SessionExporter.ProcessEvidence observer=new SessionExporter.ProcessEvidence(proc,spool);
        observer.poll();
        check(new File(proc,"10/stat").delete(),"simulate unreadable target stat with PID still present");
        try{observer.poll();throw new AssertionError("incomplete scan accepted");}catch(IOException expected){}
        check(spool.list().length==1,"failed observation cannot publish a transition");
        remove(new File(proc,"10"));
        observer.poll();
        String logs=processLogs(spool);
        check(logs.contains("iap2 baseline observed_count=0")&&!logs.contains("iap2 not_observed"),"gap cannot imply disappearance");
        boolean marked=false;
        for(File f:spool.listFiles()){
            String summary=new String(Files.readAllBytes(new File(f,"summary.txt").toPath()),"UTF-8");
            if(summary.contains("observation_gap=true"))marked=true;
        }
        check(marked,"persist gap on next reliable observation");
        fakeProcess(proc,"11","com.tcc.iap2server","333");
        observer.poll();remove(new File(proc,"11"));observer.poll();
        check(processLogs(spool).contains("iap2 not_observed observed_count=0"),"continuous observations retain disappearance evidence");
        File unknown=new File(proc,"30");check(unknown.mkdir(),"unreadable candidate");
        try{observer.poll();throw new AssertionError("unknown unreadable PID accepted");}catch(IOException expected){}
        check(spool.list().length==4,"unknown PID cannot publish misleading observation");
        remove(unknown);
        observer.poll();
        check(spool.list().length==5,"new baseline follows incomplete enumeration");
    }
    public static void main(String[] args) throws Exception {
        check(SessionExporter.explicitOptIn(Boolean.TRUE),"true opt-in");
        check(!SessionExporter.explicitOptIn(Boolean.FALSE) && !SessionExporter.explicitOptIn("true") && !SessionExporter.explicitOptIn(null),"fail closed unless boolean true");
        check(!SessionExporter.loggingEnabled(new File("/nonexistent-nwp-setting-fixture")),"absent settings disabled");
        hashRegression();
        File root = Files.createTempDirectory("java-session-export").toFile();
        // Remove every JCA provider during the actual export regression.
        java.security.Provider[] providers=java.security.Security.getProviders();
        for(java.security.Provider provider:providers) java.security.Security.removeProvider(provider.getName());
        try {
        try { java.security.MessageDigest.getInstance("SHA-256"); throw new AssertionError("provider unexpectedly available"); }
        catch(java.security.NoSuchAlgorithmException expected) {}
        try {
            processEvidence(root);
            processObservationGap(root);
            File spool = new File(root, "spool"), usb = new File(root, "usb");
            check(spool.mkdir() && usb.mkdir(), "directories");
            File mounts = new File(root, "mounts");
            put(mounts, "");
            check(!SessionExporter.mounted(usb, mounts), "unmounted");
            put(mounts, "31 20 8:1 / " + usb.getCanonicalPath() + " rw - vfat /dev/block/sda1 rw\n");
            check(SessionExporter.mounted(usb, mounts), "mounted");
            File logs = new File(usb, "LOGS");
            File bundles=new File(root,"bundles");check(bundles.mkdir(),"bundle spool");
            String id="2026-11-27_13-00-00_session-7_12345678-1234-1234-1234-123456789abc";
            File bundle=new File(bundles,id);check(bundle.mkdir(),"bundle");
            put(new File(bundle,"summary.txt"),"end");
            put(new File(bundle,"session.log"),"data");
            put(new File(bundle,"errors.log"),"");
            File diag=new File(bundle,"diagnostics");check(diag.mkdir(),"diagnostics");put(new File(diag,"core.log"),"metadata");
            put(new File(bundle,"secret.bin"),"excluded");
            File open=new File(bundles,id+".open");check(open.mkdir(),"open session");
            File bundleDest=new File(logs,id);
            put(mounts,"41 20 8:1 / "+usb.getCanonicalPath()+" rw - vfat /dev/block/sda1 rw\n");
            SessionExporter.MountGuard bundleGuard=new SessionExporter.MountGuard(usb,mounts);
            SessionExporter.exportBundles(bundles,logs,bundleGuard);
            check(new File(bundleDest,"COMPLETE.txt").isFile(),"bundle complete");
            check(new File(bundleDest,"diagnostics/core.log").isFile(),"category exported");
            check(!new File(bundleDest,"secret.bin").exists(),"unapproved file excluded");
            check(!new File(logs,open.getName()).exists(),"open excluded");
            check(new File(bundle,".exported").delete(),"simulate local marker loss");
            SessionExporter.exportBundles(bundles,logs,bundleGuard);
            check(new File(bundle,".exported").delete(),"marker recovered");
            put(new File(bundleDest,"session.log"),"corrupt");
            try{SessionExporter.exportBundles(bundles,logs,bundleGuard);throw new AssertionError("corrupt bundle accepted");}catch(IOException expected){}
            check(!new File(bundle,".exported").exists(),"conflict not marked");
            put(new File(bundleDest,"session.log"),"data");
            put(mounts,"42 20 8:1 / "+usb.getCanonicalPath()+" rw - vfat /dev/block/sda1 rw\n");
            try{SessionExporter.exportBundles(bundles,logs,bundleGuard);throw new AssertionError("remount accepted");}catch(IOException expected){}
            check(!new File(bundle,".exported").exists(),"remount not marked");
            SessionExporter.exportBundles(bundles,logs,new SessionExporter.MountGuard(usb,mounts));
            check(new File(bundle,".exported").isFile(),"retry verified");
            put(new File(bundle,".exported"),"verif");
            check(!SessionExporter.verifiedBundleMarker(bundle),"torn marker rejected");
            SessionExporter.exportBundles(bundles,logs,new SessionExporter.MountGuard(usb,mounts));
            check(SessionExporter.verifiedBundleMarker(bundle),"torn marker repaired");
            check(!new File(bundle,".exported.part").exists(),"marker published atomically");
            // Interrupted directory export on a removed mount: retain source, do not mark.
            String nextId="2026-11-27_13-01-00_session-8_12345678-1234-1234-1234-123456789abc";
            File next=new File(bundles,nextId);check(next.mkdir(),"next bundle");
            put(new File(next,"summary.txt"),"end");
            put(new File(next,"session.log"),"new session");
            put(new File(next,"errors.log"),"");
            final File partial=new File(logs,nextId+".partial");
            final SessionExporter.MountGuard live=new SessionExporter.MountGuard(usb,mounts);
            try {
                SessionExporter.exportBundles(bundles,logs,()->{
                    if(partial.exists())put(mounts,"");
                    live.check();
                });
                throw new AssertionError("mid-copy removal accepted");
            }catch(IOException expected){}
            check(next.isDirectory()&&!SessionExporter.verifiedBundleMarker(next),"source retained after removal");
            check(!new File(logs,nextId).exists(),"no publication on changed mount");
            put(mounts,"43 20 8:1 / "+usb.getCanonicalPath()+" rw - vfat /dev/block/sda1 rw\n");
            final java.util.List<String> flushes=new java.util.ArrayList<String>();
            SessionExporter.DirectorySync original=SessionExporter.directorySync;
            try{
                SessionExporter.directorySync=dir->flushes.add(dir.getName());
                SessionExporter.exportBundles(bundles,logs,new SessionExporter.MountGuard(usb,mounts));
                check(SessionExporter.verifiedBundleMarker(next),"retry verified");
                check(!partial.exists(),"staging cleared");
                check(flushes.contains(logs.getName())&&flushes.contains(next.getName()),"destination and source directory sync");
            }finally{SessionExporter.directorySync=original;}
            System.out.println("Java session export tests passed");
        } finally { remove(root); }
    } finally { for(java.security.Provider provider:providers) java.security.Security.addProvider(provider); }
    }
}
