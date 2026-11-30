package hmgapi.mods.wireless;

import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import hmgapi.hook.Points;
import hmgapi.mods.wireless.api.CarPlayIdentification;

/** Arms the native serializer from one validated snapshot of all contributions. */
final class IdentityInstaller {
    private IdentityInstaller() {}
    private static boolean loaded, armed;
    private static boolean bluetoothStart, startHooksReady;
    private static String startNotice = "";

    private static final class NativeFailure extends IllegalStateException {
        final int code;
        NativeFailure(int code) { super("native CarPlay identification=" + code); this.code = code; }
    }

    static void install(final ModContext mod, final LoadedApp app, IdentityRegistry registry) {
        final IdentityRegistry contributions = registry;
        registry.onChange(new Runnable() {
            @Override public void run() {
                try {
                    apply(contributions);
                    refreshStart(mod, app, contributions);
                    if (armed && contributions.vehicle() != null) enableGroups(app.classLoader);
                }
                catch (Throwable t) { failure(mod, "CarPlay identification contribution change", t); }
            }
        });
        // The verified gate is safe while unarmed and permits consumers loaded live later.
        mod.nativePatch(app, "libiap2session.so");
        // Do not let the JNI library be the first code to dlopen the target: native dlopen
        // bypasses HMG-API's Runtime.load hooks, leaving the queued recipe unapplied.
        try {
            NativeIdentity.loadTarget();
            apply(registry);
        }
        catch (Throwable t) {
            // Identification is an optional extension of the iAP2 server. A native ABI
            // mismatch must not prevent Wireless from installing its bridge hooks.
            failure(mod, "CarPlay identification unavailable; Wireless continues without it", t);
        }
        MethodHook groups = new MethodHook() {
            @Override protected void afterHookedMethod(Param p) {
                try {
                    // appLoaded may precede the iAP2 server's native initialization. This
                    // point runs after it and before the identification message is built.
                    if (!armed) apply(contributions);
                    refreshStart(mod, app, contributions);
                    if (armed && contributions.vehicle() != null) enableGroups(app.classLoader);
                } catch (Throwable t) {
                    failure(mod, "CarPlay identification late initialization", t);
                }
            }
        };
        mod.hook(app.classLoader, "iap2.init_info.check_supports_features", groups);
        try { if (armed && registry.vehicle() != null) enableGroups(app.classLoader); }
        catch (Exception e) { throw new IllegalStateException("CarPlay identification groups", e); }
        mod.log(armed ? "CarPlay identification: contribution serializer installed"
                : "CarPlay identification: waiting for iAP2 native initialization");
        installStartHooks(mod, app, contributions);
    }

    /** No optional preparation unless this exact receiver and both lifecycle points are known. */
    private static void installStartHooks(final ModContext mod, final LoadedApp app,
                                          final IdentityRegistry registry) {
        if (!StartSession.verified() || !Points.has("iap2.service.receive_connect")
                || !Points.has("iap2.service.receive_disconnect")) return;
        try {
            mod.hook(app.classLoader, "iap2.service.receive_connect", new MethodHook() {
                @Override protected void beforeHookedMethod(Param p) {
                    if (p.args.length != 1 || !(p.args[0] instanceof Integer)) return;
                    synchronized (IdentityInstaller.class) {
                        if (!startHooksReady) return;
                        bluetoothStart = ((Integer)p.args[0]) == 4;
                        try {
                            clearStart();
                            if (bluetoothStart && registry.themeSessionStart()) {
                                if (!armed) apply(registry);
                                refreshStart(mod, app, registry);
                            }
                        } catch (Throwable t) { stopStart(mod); notice(mod, "preparation failed"); }
                    }
                }
                @Override protected void afterHookedMethod(Param p) {
                    if (p.hasThrowable()) stopStart(mod);
                }
            });
            mod.hook(app.classLoader, "iap2.service.receive_disconnect", new MethodHook() {
                @Override protected void beforeHookedMethod(Param p) {
                    if (p.args.length == 1 && Integer.valueOf(4).equals(p.args[0])) stopStart(mod);
                }
            });
            synchronized (IdentityInstaller.class) { startHooksReady = true; }
        } catch (Throwable t) {
            mod.log("CarPlayStart: optional lifecycle hooks unavailable; normal identification retained");
        }
    }

    private static synchronized void stopStart(ModContext mod) {
        bluetoothStart = false;
        try { clearStart(); }
        catch (Throwable t) {
            // A native failure is not a reason to stop stock projection.
            armed = false;
            try { if (loaded) NativeIdentity.shutdown(); } catch (Throwable ignored) {}
            notice(mod, "native clear failed; identity disabled until next preparation");
        }
    }

    private static void clearStart() {
        if (loaded) {
            int rc = NativeIdentity.startSession(new byte[0]);
            if (rc != 0) throw new NativeFailure(rc);
        }
    }

    private static void notice(ModContext mod, String message) {
        if (!message.equals(startNotice)) {
            startNotice = message;
            mod.log("CarPlayStart: " + message);
        }
    }

    private static synchronized void refreshStart(ModContext mod, LoadedApp app, IdentityRegistry registry) {
        if (!loaded || !armed || !startHooksReady || !bluetoothStart) return;
        try {
            CarPlayIdentification.ThemeIdentity theme;
            synchronized (registry) {
                theme = mod.enabled() && registry.themeSessionStart() ? registry.theme() : null;
            }
            if (theme == null) { clearStart(); return; }
            byte[] msg = StartSession.build(app.context, theme);
            if (msg == null) {
                clearStart();
                notice(mod, "receiver or Projection AP not ready; normal identification retained");
                return;
            }
            try {
                // The provider can withdraw or replace its request while local facts are read.
                synchronized (registry) {
                    if (!mod.enabled() || !registry.themeSessionStart() || registry.theme() != theme) {
                        clearStart();
                        return;
                    }
                    int rc = NativeIdentity.startSession(msg);
                    if (rc != 0) {
                        clearStart();
                        notice(mod, "extension refused (" + rc + "); normal identification retained");
                    } else notice(mod, "optional extension armed (" + msg.length + " bytes; contents not logged)");
                }
            } finally { java.util.Arrays.fill(msg, (byte)0); }
        } catch (Throwable t) {
            stopStart(mod);
            notice(mod, "extension unavailable (" + t.getClass().getSimpleName() + ")");
        }
    }

    private static synchronized void apply(IdentityRegistry registry) {
        CarPlayIdentification.VehicleIdentity vehicle;
        CarPlayIdentification.ThemeIdentity theme;
        synchronized (registry) { vehicle = registry.vehicle(); theme = registry.theme(); }
        if (loaded) NativeIdentity.shutdown();
        armed = false;
        if (vehicle == null && theme == null) return;
        int dcType = -1, dcPower = 0, acType = -1, acPower = 0;
        if (vehicle != null) {
            for (CarPlayIdentification.Connector connector : vehicle.connectors) {
                if (connector.type == CarPlayIdentification.VehicleIdentity.CONNECTOR_AC) {
                    if (acType != -1) throw new IllegalStateException("more than one CarPlay AC connector");
                    acType = connector.type; acPower = connector.maximumPowerW;
                } else {
                    if (dcType != -1) throw new IllegalStateException("more than one CarPlay DC connector");
                    dcType = connector.type; dcPower = connector.maximumPowerW;
                }
            }
            if (dcType == -1 || acType == -1)
                throw new IllegalStateException("CarPlay EV identity requires one DC and one AC connector");
        }
        if (!loaded) { NativeIdentity.load(); loaded = true; }
        try {
            byte[] name = vehicle == null ? new byte[0] : vehicle.displayName.getBytes("UTF-8");
            byte[] themeId = theme == null ? new byte[0] : theme.encoded().getBytes("US-ASCII");
            int rc = NativeIdentity.configure(name, vehicle == null ? -1 : vehicle.engineType,
                    dcType, dcPower, acType, acPower, themeId);
            if (rc != 0) throw new NativeFailure(rc);
            armed = true;
        } catch (java.io.UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static void failure(ModContext mod, String message, Throwable t) {
        if (t instanceof NativeFailure && ((NativeFailure) t).code == -21)
            mod.log(message + ": native gate not ready; will retry before identification");
        else mod.error(message, t);
    }

    private static void enableGroups(ClassLoader cl) throws Exception {
        Points.field(cl, "iap2.init_info.use_vehicle_information").setInt(null, 1);
        Points.field(cl, "iap2.init_info.use_vehicle_status").setInt(null, 1);
    }
}
