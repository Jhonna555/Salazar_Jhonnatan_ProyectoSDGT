
package example.grpcclient;

import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;

import service.TimerGrpc;
import service.TimerRequest;
import service.TimerResponse;
import service.TimerList;
import service.Time;

import java.util.Map;
import java.util.TreeMap;

public class TimerImpl extends TimerGrpc.TimerImplBase {

    // Temporizadores activos almacenados en memoria
    private final Map<String, Long> timers = new TreeMap<>();

    // Iniciar un temporizador
    @Override
    public synchronized void start(
            TimerRequest request,
            StreamObserver<TimerResponse> responseObserver) {

        String name = request.getName().trim();

        if (name.isEmpty()) {
            sendError(responseObserver,
                    "El nombre no puede estar vacio.");
            return;
        }

        if (timers.containsKey(name)) {
            sendError(responseObserver,
                    "El temporizador ya existe: " + name);
            return;
        }

        timers.put(name, System.nanoTime());

        System.out.println("[TIMER] Iniciado: " + name);

        sendSuccess(responseObserver, name, 0.0);
    }

    // Consultar un temporizador
    @Override
    public synchronized void check(
            TimerRequest request,
            StreamObserver<TimerResponse> responseObserver) {

        String name = request.getName().trim();

        Long startTime = timers.get(name);

        if (startTime == null) {
            sendError(responseObserver,
                    "El temporizador no existe: " + name);
            return;
        }

        double seconds = elapsedSeconds(startTime);

        System.out.printf(
                "[TIMER] Consultado: %s | %.2f segundos%n",
                name, seconds
        );

        sendSuccess(responseObserver, name, seconds);
    }

    // Cerrar un temporizador
    @Override
    public synchronized void close(
            TimerRequest request,
            StreamObserver<TimerResponse> responseObserver) {

        String name = request.getName().trim();

        Long startTime = timers.remove(name);

        if (startTime == null) {
            sendError(responseObserver,
                    "El temporizador no existe: " + name);
            return;
        }

        double seconds = elapsedSeconds(startTime);

        System.out.printf(
                "[TIMER] Cerrado: %s | %.2f segundos%n",
                name, seconds
        );

        sendSuccess(responseObserver, name, seconds);
    }

    // Listar todos los temporizadores activos
    @Override
    public synchronized void list(
            Empty request,
            StreamObserver<TimerList> responseObserver) {

        TimerList.Builder response =
                TimerList.newBuilder();

        for (Map.Entry<String, Long> entry
                : timers.entrySet()) {

            Time timer = Time.newBuilder()
                    .setName(entry.getKey())
                    .setSecondsPassed(
                            elapsedSeconds(entry.getValue()))
                    .build();

            response.addTimers(timer);
        }

        System.out.println(
                "[TIMER] Listado consultado. Activos: "
                + timers.size()
        );

        responseObserver.onNext(response.build());
        responseObserver.onCompleted();
    }

    // Calcular el tiempo transcurrido en segundos
    private double elapsedSeconds(long startTime) {

        return (System.nanoTime() - startTime)
                / 1_000_000_000.0;
    }

    // Enviar una respuesta exitosa
    private void sendSuccess(
            StreamObserver<TimerResponse> responseObserver,
            String name,
            double seconds) {

        Time timer = Time.newBuilder()
                .setName(name)
                .setSecondsPassed(seconds)
                .build();

        TimerResponse response =
                TimerResponse.newBuilder()
                    .setIsSuccess(true)
                    .setTimer(timer)
                    .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    // Enviar una respuesta de error
    private void sendError(
            StreamObserver<TimerResponse> responseObserver,
            String error) {

        System.out.println("[TIMER] Error: " + error);

        TimerResponse response =
                TimerResponse.newBuilder()
                    .setIsSuccess(false)
                    .setError(error)
                    .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
