package com.gathergate;

/**
 * Portable Launcher for GatherGate
 * This class is required to run a JavaFX Fat JAR because it does not extend Application.
 */
public class Launcher {
    public static void main(String[] args) {
        // Redirect to the main application class
        com.gathergate.app.GatherGateApplication.main(args);
    }
}
