package tr.com.havelsan.gytmap;

import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;

public final class GrpcMapCommunicationService extends MapCommunicationServiceGrpc.MapCommunicationServiceImplBase {
    private final MapEventBus eventBus;

    public GrpcMapCommunicationService(MapEventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public void subscribeNodePositionUpdate(Empty request, StreamObserver<NodeGeoPosition> responseObserver) {
        eventBus.registerNodePositionSubscriber(responseObserver);
    }

    @Override
    public void subscribeNodeRemove(Empty request, StreamObserver<NodeGeoPosition> responseObserver) {
        eventBus.registerNodeRemoveSubscriber(responseObserver);
    }

    @Override
    public void subscribePlanUpdate(Empty request, StreamObserver<Plan> responseObserver) {
        eventBus.registerPlanSubscriber(responseObserver);
    }

    @Override
    public void sendPosition(Position request, StreamObserver<Empty> responseObserver) {
        eventBus.publishPosition(request);
        responseObserver.onNext(Empty.getDefaultInstance());
        responseObserver.onCompleted();
    }
}