package dete.org.gdx.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import dete.org.gdx.RpgGame;

/** Desktop entry point generated from the gdx-liftoff LWJGL3 launcher. */
public final class Lwjgl3Launcher {
    private Lwjgl3Launcher() {
    }

    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return;

        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("RPG CLI");
        configuration.useVsync(true);
        configuration.setForegroundFPS(60);
        configuration.setWindowedMode(1120, 720);
        configuration.setWindowSizeLimits(640, 400, -1, -1);
        new Lwjgl3Application(new RpgGame(), configuration);
    }
}
