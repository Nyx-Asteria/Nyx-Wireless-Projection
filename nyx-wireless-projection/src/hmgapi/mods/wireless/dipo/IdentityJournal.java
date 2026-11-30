package hmgapi.mods.wireless.dipo;

import java.io.File;
import java.util.EnumSet;

/** Independent iAP2 observation, no projection control or packet/credential access. */
public final class IdentityJournal {
    public interface Clock { long now(); }
    private final Clock clock;
    private final SessionLogWriter writer;
    private final SessionLogPolicy policy;
    private final String epoch=java.util.UUID.randomUUID().toString();
    private long generation, began;
    private boolean active, closed;
    public IdentityJournal(File files, Clock clock) {
        this.clock=clock;
        policy=new SessionLogPolicy(SessionLogPolicy.diagnosticCategories(true,false));
        writer=new SessionLogWriter(new File(files,"nwp-iap2-startup-bundles"),null,
                EnumSet.noneOf(SessionLogPolicy.Category.class),null,SessionLogWriter.STARTUP_TOTAL);
    }
    public synchronized void event(String message, boolean error) {
        if(closed)return;
        long now=clock.now();
        if(!active){
            active=true;began=now;generation++;policy.reset();
            writer.start(generation,"NWP iAP2 process_epoch="+epoch+" monotonic_ms="+now);
        }
        SessionLogPolicy.Level level=error?SessionLogPolicy.Level.ERROR:SessionLogPolicy.Level.INFO;
        String safe=policy.accept(level,SessionLogPolicy.Category.IDENTITY,message,now);
        if(safe!=null)writer.record(generation,level,SessionLogPolicy.Category.IDENTITY,"monotonic_ms="+now+" "+safe);
    }
    public synchronized void tick() {
        if(active&&clock.now()-began>=30000)finish("periodic iAP2 checkpoint");
    }
    private void finish(String reason) {
        if(active)writer.finish(generation,reason,policy.suppressed());
        active=false;
    }
    public synchronized void close() { if(closed)return;closed=true;finish("recorder shutdown");writer.shutdown(); }
    boolean await(long ms)throws InterruptedException{return writer.await(ms);}
}
