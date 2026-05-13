package tr.com.havelsan.gytmap;

import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

final class StreamBroadcaster<T> {
    private final CopyOnWriteArrayList<ServerCallStreamObserver<T>> subscribers = new CopyOnWriteArrayList<>();

    void register(StreamObserver<T> observer) {
        if (!(observer instanceof ServerCallStreamObserver)) {
            throw new IllegalArgumentException("Observer is not server-side stream capable.");
        }

        @SuppressWarnings("unchecked")
        ServerCallStreamObserver<T> serverObserver = (ServerCallStreamObserver<T>) observer;
        subscribers.add(serverObserver);
        serverObserver.setOnCancelHandler(() -> subscribers.remove(serverObserver));
    }

    void broadcast(T message) {
        List<ServerCallStreamObserver<T>> staleSubscribers = new ArrayList<>();
        for (ServerCallStreamObserver<T> subscriber : subscribers) {
            if (subscriber.isCancelled()) {
                staleSubscribers.add(subscriber);
                continue;
            }

            try {
                subscriber.onNext(message);
            } catch (RuntimeException runtimeException) {
                staleSubscribers.add(subscriber);
            }
        }

        subscribers.removeAll(staleSubscribers);
    }

    int size() {
        return subscribers.size();
    }

    void completeAll() {
        for (ServerCallStreamObserver<T> subscriber : subscribers) {
            try {
                subscriber.onCompleted();
            } catch (RuntimeException ignored) {
            }
        }
        subscribers.clear();
    }
}