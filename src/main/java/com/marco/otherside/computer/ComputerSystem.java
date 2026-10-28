package com.marco.otherside.computer;

/**
 * What a Computer runs, from the best processor in it: the plain system of the Basic Processor (a Notepad and the
 * system's details), or Saf's system (her processor): a desktop with Saf herself in the corner, the Notepad, the Wi-Fi
 * chat and the GPS.
 */
public enum ComputerSystem {
    BASIC("basic", 1),
    SAF("saf", 2);

    private final String id;
    /** Energy it uses a tick while on. */
    public final int use;

    ComputerSystem(String id, int use) {
        this.id = id;
        this.use = use;
    }

    public String id() {
        return this.id;
    }

    public static ComputerSystem byId(String id) {
        return "saf".equals(id) ? SAF : BASIC;
    }
}
