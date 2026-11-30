package hmgapi.mods.wireless.dipo;

/** Internal SPP timing trial. Only these four values are valid. */
final class SppTiming {
    static final long BASELINE_MS=3000;
    private SppTiming(){}
    static long initialDelay(String selected){
        if("1500".equals(selected))return 1500;
        if("500".equals(selected))return 500;
        if("0".equals(selected))return 0;
        return BASELINE_MS;
    }
    static long usbRecoveryDelay(){return BASELINE_MS;}
}
