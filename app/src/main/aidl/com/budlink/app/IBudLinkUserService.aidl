package com.budlink.app;

interface IBudLinkUserService {
    boolean isAlive();

    /** Result per profile [a2dp, headset]: 1 = ok, 0 = failed, -1 = unavailable. */
    int[] connectDevice(String macAddress);
    int[] disconnectDevice(String macAddress);

    /** Turns Bluetooth on without a confirmation popup. */
    boolean enableBluetooth();

    /** Battery percent 0-100, or -1 if the device does not report it. */
    int batteryLevel(String macAddress);
}
