package com.marco.otherside.client.computer;

import com.marco.otherside.computer.Computers;

/** Hooks the Computer's messages up to its screens on the client, and keeps the GPS's point for the HUD. */
public final class ComputerClient {

    private ComputerClient() {
    }

    public static void init() {
        Computers.clientState = ComputerScreen::receive;
        Computers.clientGps = GpsHud::set;
    }
}
