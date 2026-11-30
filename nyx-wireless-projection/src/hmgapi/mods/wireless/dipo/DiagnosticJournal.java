package hmgapi.mods.wireless.dipo;

import java.io.File;
import java.util.EnumSet;

/** Diagnostic-only session ownership. No transport calls or disk IO on callbacks. */
final class DiagnosticJournal {
    interface Clock { long now(); }
    static final long ATTEMPT_MS=90000, STARTUP_MS=30000;
    private final Clock clock;
    private final SessionLogWriter sessions, startup;
    private final SessionLogPolicy sessionPolicy, startupPolicy;
    private long generation, startupGeneration, attemptAt, startupAt;
    private boolean active, started, startupActive;
    private final String epoch=java.util.UUID.randomUUID().toString();
    DiagnosticJournal(File files, Clock clock, SessionLogWriter.Health health) {
        this.clock=clock;
        EnumSet<SessionLogPolicy.Category> detail=SessionLogPolicy.diagnosticCategories(true,false);
        sessionPolicy=new SessionLogPolicy(detail);
        startupPolicy=new SessionLogPolicy(detail);
        sessions=new SessionLogWriter(new File(files,"nwp-session-bundles"),null,EnumSet.noneOf(SessionLogPolicy.Category.class),health);
        startup=new SessionLogWriter(new File(files,"nwp-startup-bundles"),null,EnumSet.noneOf(SessionLogPolicy.Category.class),health,SessionLogWriter.STARTUP_TOTAL);
    }
    synchronized void begin() {
        if(active)return;
        active=true; started=false; attemptAt=clock.now(); generation++;
        sessionPolicy.reset();
        sessions.start(generation,"NWP projection attempt process_epoch="+epoch+" monotonic_ms="+attemptAt);
    }
    synchronized void started() { begin(); started=true; }
    synchronized void event(SessionLogPolicy.Level level, SessionLogPolicy.Category category, String message) {
        long now=clock.now();
        if(active){
            String safe=sessionPolicy.accept(level,category,message,now);
            if(safe!=null)sessions.record(generation,level,category,"monotonic_ms="+now+" "+safe);
        }else{
            if(!startupActive){
                startupActive=true; startupAt=now; startupGeneration++; startupPolicy.reset();
                startup.start(startupGeneration,"NWP DiPO startup process_epoch="+epoch+" monotonic_ms="+now);
            }
            String safe=startupPolicy.accept(level,category,message,now);
            if(safe!=null)startup.record(startupGeneration,level,category,"monotonic_ms="+now+" "+safe);
        }
    }
    synchronized void end(String reason) {
        if(!active)return;
        sessions.finish(generation,reason+" monotonic_ms="+clock.now(),sessionPolicy.suppressed());
        active=false; started=false;
    }
    synchronized void tick() {
        long now=clock.now();
        if(active&&!started&&now-attemptAt>=ATTEMPT_MS)end("attempt observation timed out; projection state unchanged");
        if(startupActive&&now-startupAt>=STARTUP_MS){
            startup.finish(startupGeneration,"periodic startup checkpoint",startupPolicy.suppressed());
            startupActive=false;
        }
    }
    synchronized void close() {
        end("recorder shutdown");
        if(startupActive)startup.finish(startupGeneration,"recorder shutdown",startupPolicy.suppressed());
        startupActive=false;
        sessions.shutdown(); startup.shutdown();
    }
    boolean await(long ms) throws InterruptedException { return sessions.await(ms)&&startup.await(ms); }
}
