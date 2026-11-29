package de.flugzeugmod.police;

/** Markiert alles, was zur Polizei / zum Militär gehört (Beamte, Hubschrauber, Panzer, Jets, Drohnen). */
public interface PoliceUnit {
    /** Befehls-Tag für alles, was die Fahndung erzeugt hat – wird beim Abrücken wieder entfernt. */
    String TAG = "flugzeugmod_police";

    /** Wie weit die Einheit den Spieler sehen kann (Blöcke). */
    default double sightRange() {
        return 48;
    }
}
