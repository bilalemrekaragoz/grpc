# gRPC Map Server

Bu proje, mevcut `map.proto` sözleşmesini baz alan bir Java 11 gRPC yayın sunucusudur.

## Özellikler

- `MapCommunicationService` gRPC servisini 5542 portunda yayınlar.
- `subscribeNodePositionUpdate`, `subscribeNodeRemove` ve `subscribePlanUpdate` akışlarına aynı uygulama içinden broadcast yapar.
- Web arayüzü üzerinden `NodeGeoPosition`, `NodeRemove`, `Plan` ve `Position` mesajları girilebilir.
- `Position` mesajı gönderildiğinde sunucu bunu varsayılan `NodeType.GCS` ile `NodeGeoPosition` yayınına dönüştürür.

## Çalıştırma

```bash
mvn clean package
java -jar target/grpc-map-server-1.0.0.jar
```

Alternatif olarak:

```bash
mvn exec:java
```

## Portlar

- gRPC sunucusu: `localhost:5542`
- Web arayüzü: `http://localhost:8080`

## Arayüz

Arayüzde şu yayın türleri bulunur:

- Node konum güncellemesi (`NodeGeoPosition`)
- Node silme bildirimi (`NodeGeoPosition`)
- Plan yayını (`Plan` ve içindeki `Waypoint` listesi)
- Ham pozisyon girdisi (`Position`)

`Gönder` butonları, ilgili stream'e abone olan tüm istemcilere mesajı iletir.