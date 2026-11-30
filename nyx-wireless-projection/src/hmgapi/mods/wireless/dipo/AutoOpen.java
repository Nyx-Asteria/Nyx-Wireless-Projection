package hmgapi.mods.wireless.dipo;

/** Once per successful wireless session; no timers, transport changes, retries or Android dependencies. */
final class AutoOpen {
    interface Host {
        boolean post(Runnable task);
        boolean wireless();
        void launch();
        void failed(Throwable t);
    }
    private final Host host;
    private boolean active;
    private long generation;

    AutoOpen(Host host) { this.host = host; }

    synchronized void ended() {
        active = false;
        generation++;
    }

    private synchronized boolean current(long token) {
        return active && generation == token;
    }

    void started() {
        final long token;
        synchronized (this) {
            if (active) return;
            active = true;
            token = ++generation;
        }
        try {
            if (!host.post(new Runnable() {
                @Override public void run() {
                    try {
                        if (current(token) && host.wireless() && current(token)) host.launch();
                    } catch (Throwable t) { host.failed(t); }
                }
            })) host.failed(new IllegalStateException("main thread rejected foreground request"));
        } catch (Throwable t) { host.failed(t); }
    }
}
