package foodrescue.web;

import java.awt.Desktop;
import java.io.IOException;
import java.net.BindException;
import java.net.URI;

/**
 * Entry point aplikasi web Smart Food Rescue & Distribution System.
 * Menjalankan Java HTTP Server bawaan JDK dan membuka UI web di browser.
 */
public final class FoodRescueWebApp {
    private FoodRescueWebApp() { }

    public static void main(String[] args) throws IOException {
        int requestedPort = 8080;
        boolean openBrowser = true;
        for (String arg : args) {
            if ("--no-browser".equalsIgnoreCase(arg)) {
                openBrowser = false;
            } else {
                try {
                    requestedPort = Integer.parseInt(arg);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        FoodRescueWebServer server = startWithFallback(requestedPort);
        String url = "http://localhost:" + server.getPort();
        System.out.println("============================================================");
        System.out.println(" Smart Food Rescue & Distribution Web Server berjalan!");
        System.out.println(" URL     : " + url);
        System.out.println(" Storage : " + server.getRepository().getStorageMode());
        System.out.println(" Info    : " + server.getRepository().getStatusMessage());
        System.out.println(" Akun Demo (password: 1234):");
        System.out.println("   Admin     : admin@foodrescue.id");
        System.out.println("   Donor     : donor1@foodrescue.id");
        System.out.println("   Penerima  : penerima1@foodrescue.id");
        System.out.println("   Relawan   : kurir1@foodrescue.id");
        System.out.println(" Tekan Ctrl+C di terminal untuk menghentikan server.");
        System.out.println("============================================================");

        if (openBrowser) {
            tryOpenBrowser(url);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
    }

    private static FoodRescueWebServer startWithFallback(int port) throws IOException {
        try {
            FoodRescueWebServer s = new FoodRescueWebServer(port);
            s.start();
            return s;
        } catch (BindException e) {
            FoodRescueWebServer s = new FoodRescueWebServer(0);
            s.start();
            return s;
        }
    }

    private static void tryOpenBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {
        }
    }
}
