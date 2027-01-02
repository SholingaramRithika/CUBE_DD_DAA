package com.cubeverse;

import com.cubeverse.api.CubeverseServer;
import com.cubeverse.session.SessionManager;

/** Starts the CUBEVERSE backend. Usage: java com.cubeverse.Main [port]  (default 8080). */
public final class Main {

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        CubeverseServer server = new CubeverseServer(port, SessionManager.withDefaults());
        server.start();
        System.out.println("CUBEVERSE backend running at http://localhost:" + server.port() + "/api/health");
        System.out.println("Press Ctrl+C to stop.");
        Thread.currentThread().join();
    }
}
