package example.grpcclient;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import service.*;

/** Servicio local o intermediario hacia un almacen gRPC comun. */
public class TaskManagerImpl extends TaskManagerGrpc.TaskManagerImplBase {
    private final TaskRepository repository;
    private final TaskManagerGrpc.TaskManagerBlockingStub storage;

    public TaskManagerImpl() {
        String target = System.getenv("SDGT_STORAGE_TARGET");
        if (target != null && !target.isBlank()) {
            ManagedChannel channel = ManagedChannelBuilder.forTarget(target.trim())
                    .usePlaintext().build();
            storage = TaskManagerGrpc.newBlockingStub(channel);
            repository = null;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> channel.shutdownNow()));
            System.out.println("[TASK] Almacen compartido: " + target);
        } else {
            storage = null;
            repository = new TaskRepository();
            System.out.println("[TASK] Almacen local");
        }
    }

    private <T> void forward(Supplier<T> call, StreamObserver<T> observer) {
        try {
            T response = call.get();
            observer.onNext(response);
            observer.onCompleted();
        } catch (StatusRuntimeException e) {
            observer.onError(e.getStatus().asRuntimeException());
        } catch (RuntimeException e) {
            System.err.println("[TASK] " + e.getMessage());
            observer.onError(Status.INTERNAL.withDescription("Error del almacen").asRuntimeException());
        }
    }

    private TaskManagerGrpc.TaskManagerBlockingStub storageCall() {
        return storage.withDeadlineAfter(2, TimeUnit.SECONDS);
    }

    @Override
    public void createTask(CreateTaskRequest request, StreamObserver<CreateTaskResponse> observer) {
        if (storage != null) {
            System.out.println("[TASK] Reenviando createTask al almacen");
            forward(() -> storageCall().createTask(request), observer);
            return;
        }
        var response = CreateTaskResponse.newBuilder();
        try {
            String user = required(request.getUser(), "El usuario no puede estar vacio.");
            String title = required(request.getTitle(), "El titulo no puede estar vacio.");
            String requestId = required(request.getRequestId(), "El identificador de solicitud es obligatorio.");
            Task task = repository.createTask(user, title, requestId);
            response.setIsSuccess(true).setTask(task);
            System.out.println("[TASK] Creacion procesada | Usuario: " + user + " | ID: " + task.getId());
        } catch (IllegalArgumentException e) {
            response.setIsSuccess(false).setError(e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("[TASK] " + e.getMessage());
            observer.onError(Status.INTERNAL.withDescription("Error al guardar la tarea").asRuntimeException());
            return;
        }
        observer.onNext(response.build());
        observer.onCompleted();
    }

    @Override
    public void listTasks(ListTasksRequest request, StreamObserver<ListTasksResponse> observer) {
        if (storage != null) {
            System.out.println("[TASK] Reenviando listTasks al almacen");
            forward(() -> storageCall().listTasks(request), observer);
            return;
        }
        var response = ListTasksResponse.newBuilder();
        try {
            String user = required(request.getUser(), "El usuario no puede estar vacio.");
            response.setIsSuccess(true).addAllTasks(repository.listTasks(user));
            System.out.println("[TASK] Listado | Usuario: " + user + " | Total: " + response.getTasksCount());
        } catch (IllegalArgumentException e) {
            response.setIsSuccess(false).setError(e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("[TASK] " + e.getMessage());
            observer.onError(Status.INTERNAL.withDescription("Error al listar tareas").asRuntimeException());
            return;
        }
        observer.onNext(response.build());
        observer.onCompleted();
    }

    @Override
    public void completeTask(CompleteTaskRequest request, StreamObserver<CompleteTaskResponse> observer) {
        if (storage != null) {
            System.out.println("[TASK] Reenviando completeTask al almacen");
            forward(() -> storageCall().completeTask(request), observer);
            return;
        }
        var response = CompleteTaskResponse.newBuilder();
        try {
            String user = required(request.getUser(), "El usuario no puede estar vacio.");
            String id = required(request.getTaskId(), "El ID de la tarea es obligatorio.");
            Task task = repository.completeTask(user, id);
            response.setIsSuccess(true).setTask(task);
            System.out.println("[TASK] Completada | Usuario: " + user + " | ID: " + id);
        } catch (IllegalArgumentException e) {
            response.setIsSuccess(false).setError(e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("[TASK] " + e.getMessage());
            observer.onError(Status.INTERNAL.withDescription("Error al completar tarea").asRuntimeException());
            return;
        }
        observer.onNext(response.build());
        observer.onCompleted();
    }

    private String required(String value, String error) {
        String clean = value.trim();
        if (clean.isEmpty()) throw new IllegalArgumentException(error);
        return clean;
    }
}