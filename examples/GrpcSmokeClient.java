import com.google.protobuf.Empty;
import io.grpc.ManagedChannel;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Iterator;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import tr.com.havelsan.gytmap.MapCommunicationServiceGrpc;
import tr.com.havelsan.gytmap.NodeGeoPosition;

public final class GrpcSmokeClient {
    public static void main(String[] args) throws Exception {
        ManagedChannel channel = NettyChannelBuilder.forAddress(new InetSocketAddress("127.0.0.1", 5542))
            .usePlaintext()
            .build();

        try {
            MapCommunicationServiceGrpc.MapCommunicationServiceBlockingStub stub = MapCommunicationServiceGrpc.newBlockingStub(channel);
            CompletableFuture<NodeGeoPosition> future = CompletableFuture.supplyAsync(() -> {
                Iterator<NodeGeoPosition> stream = stub.subscribeNodePositionUpdate(Empty.getDefaultInstance());
                return stream.next();
            });

            Thread.sleep(2000L);

            String json = "{\"id\":\"smoke-node\",\"position\":{\"latitude\":40.0,\"longitude\":33.0,\"altitude\":500.0},\"nodeType\":\"APP6\",\"app6SymbolCode\":\"SFGPUCAA---K\"}";
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/api/publish/node-position"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("HTTP=" + response.statusCode());
            System.out.println("HTTP_BODY=" + response.body());
            NodeGeoPosition message = future.get(5, TimeUnit.SECONDS);

            System.out.println("NODE_ID=" + message.getId());
            System.out.println("NODE_TYPE=" + message.getNodeType());
            System.out.println("LAT=" + message.getPosition().getLatitude());
            System.out.println("LON=" + message.getPosition().getLongitude());
            System.out.println("ALT=" + message.getPosition().getAltitude());
        } finally {
            channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}