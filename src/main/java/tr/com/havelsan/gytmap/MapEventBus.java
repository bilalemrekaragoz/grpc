package tr.com.havelsan.gytmap;

import io.grpc.stub.StreamObserver;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MapEventBus {
    private final StreamBroadcaster<NodeGeoPosition> nodePositionBroadcaster = new StreamBroadcaster<>();
    private final StreamBroadcaster<NodeGeoPosition> nodeRemoveBroadcaster = new StreamBroadcaster<>();
    private final StreamBroadcaster<Plan> planBroadcaster = new StreamBroadcaster<>();

    public void registerNodePositionSubscriber(StreamObserver<NodeGeoPosition> observer) {
        nodePositionBroadcaster.register(observer);
    }

    public void registerNodeRemoveSubscriber(StreamObserver<NodeGeoPosition> observer) {
        nodeRemoveBroadcaster.register(observer);
    }

    public void registerPlanSubscriber(StreamObserver<Plan> observer) {
        planBroadcaster.register(observer);
    }

    public void publishNodePosition(NodeGeoPosition nodeGeoPosition) {
        nodePositionBroadcaster.broadcast(nodeGeoPosition);
    }

    public void publishNodeRemove(NodeGeoPosition nodeGeoPosition) {
        nodeRemoveBroadcaster.broadcast(nodeGeoPosition);
    }

    public void publishPlan(Plan plan) {
        planBroadcaster.broadcast(plan);
    }

    public NodeGeoPosition publishPosition(Position position) {
        NodeGeoPosition nodeGeoPosition = NodeGeoPosition.newBuilder()
            .setId("position-" + Instant.now().toEpochMilli())
            .setPosition(position)
            .setNodeType(NodeType.GCS)
            .build();
        publishNodePosition(nodeGeoPosition);
        return nodeGeoPosition;
    }

    public Map<String, Integer> snapshotSubscriberCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("nodePositionUpdate", nodePositionBroadcaster.size());
        counts.put("nodeRemove", nodeRemoveBroadcaster.size());
        counts.put("planUpdate", planBroadcaster.size());
        return counts;
    }

    public void completeAll() {
        nodePositionBroadcaster.completeAll();
        nodeRemoveBroadcaster.completeAll();
        planBroadcaster.completeAll();
    }
}