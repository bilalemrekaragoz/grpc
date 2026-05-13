package tr.com.havelsan.gytmap;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public final class Application {
    private static final int GRPC_PORT = 5542;
    private static final int HTTP_PORT = 8080;

    private final MapEventBus eventBus = new MapEventBus();
    private final Server grpcServer = ServerBuilder.forPort(GRPC_PORT)
        .addService(new GrpcMapCommunicationService(eventBus))
        .build();
    private final WebConsoleServer webConsoleServer;

    public Application() throws IOException {
        this.webConsoleServer = new WebConsoleServer(HTTP_PORT, eventBus);
    }

    public static void main(String[] args) throws Exception {
        new Application().start();
    }

    private void start() throws Exception {
        grpcServer.start();
        webConsoleServer.start();

        Runtime.getRuntime().addShutdownHook(new Thread(this::stop, "grpc-map-server-shutdown"));

        System.out.println("gRPC server listening on port " + GRPC_PORT);
        System.out.println("Web console listening on http://localhost:" + HTTP_PORT);

        grpcServer.awaitTermination();
    }

    private void stop() {
        eventBus.completeAll();
        webConsoleServer.stop();
        grpcServer.shutdown();

        try {
            if (!grpcServer.awaitTermination(5, TimeUnit.SECONDS)) {
                grpcServer.shutdownNow();
            }
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            grpcServer.shutdownNow();
        }
    }
}