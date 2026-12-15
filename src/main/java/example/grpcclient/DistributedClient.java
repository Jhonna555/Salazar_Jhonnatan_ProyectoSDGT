package example.grpcclient;

import com.google.protobuf.Empty;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import io.grpc.Status;

import java.io.BufferedReader;
import java.io.IOException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.function.Function;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import service.*;

public class DistributedClient {

    private static final int TIMEOUT = 3;
    private static final long COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(5);
    // Solo repetir operaciones de tareas si todos los nodos usan el mismo almacen.
    private final boolean sharedTasks = Boolean.parseBoolean(
            System.getenv("SDGT_SHARED_TASKS"));
    private final Map<String, Long> unavailableUntil = new HashMap<>();

    private final RoundRobinBalancer balancer =
        new RoundRobinBalancer();

    private final RegistryGrpc.RegistryBlockingStub registryStub;

    // Servicios compatibles con nuestro cliente
    private static final Set<String> SUPPORTED_SERVICES = Set.of(
            "services.Echo/parrot",
            "services.Joke/getJoke",
            "services.Joke/setJoke",
            "services.RockPaperScissors/play",
            "services.RockPaperScissors/leaderboard",
            "services.Timer/start",
            "services.Timer/check",
            "services.Timer/close",
            "services.Timer/list",
            "services.TaskManager/createTask",
            "services.TaskManager/listTasks",
            "services.TaskManager/completeTask"
    );

    public DistributedClient(ManagedChannel registryChannel) {

        registryStub = RegistryGrpc.newBlockingStub(
                registryChannel
        );
    }

    // Representacion de un servicio encontrado
    private record Endpoint(
            String service,
            String host,
            int port,
            String node
    ) {}

    // ==================================================
    // DESCUBRIMIENTO DINAMICO
    // ==================================================

    private List<Endpoint> discoverServices() {

        List<Endpoint> endpoints = new ArrayList<>();

        ServicesListRes response = registryStub
                .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                .getServices(
                        GetServicesReq.newBuilder().build()
                );

        if (!response.getIsSuccess()) {

            System.out.println(
                    "[REGISTRY] No se pudieron obtener servicios."
            );

            return endpoints;
        }

        // Consultar nodos para cada servicio compatible
        for (String serviceName : response.getServicesList()) {

            if (!SUPPORTED_SERVICES.contains(serviceName)) {
                continue;
            }

            try {

                ServerListRes servers = registryStub
                        .withDeadlineAfter(
                                TIMEOUT, TimeUnit.SECONDS)
                        .findServers(
                                FindServersReq.newBuilder()
                                        .setServiceName(serviceName)
                                        .build()
                        );

                if (!servers.getIsSuccess()) {
                    continue;
                }

                for (var connection
                        : servers.getConnectionsList()) {

                    Endpoint endpoint = new Endpoint(
                            serviceName,
                            connection.getUri(),
                            connection.getPort(),
                            connection.getName()
                    );

                    if (!endpoints.contains(endpoint)) {
                        endpoints.add(endpoint);
                    }
                }

            } catch (StatusRuntimeException e) {

                System.out.println(
                        "[REGISTRY] Error consultando: "
                        + serviceName
                );
            }
        }

        // Ordenar para facilitar la seleccion
        endpoints.sort(
                java.util.Comparator
                        .comparing(Endpoint::service)
                        .thenComparing(Endpoint::host)
                        .thenComparingInt(Endpoint::port)
        );

        return endpoints;
    }

    // ==================================================
    // MENU DISTRIBUIDO
    // ==================================================

    public void showMenu(BufferedReader reader)
            throws IOException {

        while (true) {

            System.out.println(
                    "\n=============================================="
            );

            System.out.println(
                    "       DESCUBRIMIENTO DINAMICO SDGT"
            );

            System.out.println(
                    "=============================================="
            );

            System.out.println(
                    "[REGISTRY] Consultando servicios disponibles..."
            );

            List<Endpoint> endpoints;

            try {

                endpoints = discoverServices();

            } catch (StatusRuntimeException e) {

                System.out.println(
                        "[ERROR REGISTRY] " + e.getStatus()
                );

                System.out.print(
                        "Presione Enter para reintentar "
                        + "o 0 para salir: "
                );

                String retry = reader.readLine();

                if (retry == null || retry.equals("0")) {
                    return;
                }

                continue;
            }

            if (endpoints.isEmpty()) {

                System.out.println(
                        "No se encontraron servicios compatibles."
                );
            }

            System.out.printf(
                    "%-4s %-38s %-24s %s%n",
                    "N.",
                    "SERVICIO",
                    "DIRECCION",
                    "NODO"
            );

            for (int i = 0; i < endpoints.size(); i++) {

                Endpoint endpoint = endpoints.get(i);

                System.out.printf(
                        "%-4d %-38s %-24s %s%n",
                        i + 1,
                        endpoint.service(),
                        endpoint.host() + ":" + endpoint.port(),
                        endpoint.node()
                );
            }

            System.out.println(
                    "\nTotal de servicios encontrados: "
                    + endpoints.size()
            );
            System.out.println("A. Balanceo automatico Round-Robin");
            System.out.println("R. Actualizar servicios");
            System.out.println("0. Salir");

            System.out.print(
                    "Seleccione un servicio: "
            );

            String option = reader.readLine();

            if (option == null
                    || option.trim().equals("0")) {

                return;
            }

            if (option.trim().equalsIgnoreCase("A")) {
                showRoundRobinMenu(reader);
                continue;
            }

            if (option.trim().equalsIgnoreCase("R")) {  
                continue;
            }

            try {

                int index = Integer.parseInt(option.trim());

                if (index < 1 || index > endpoints.size()) {

                    System.out.println("Opcion incorrecta.");
                    continue;
                }

                Endpoint selected = endpoints.get(index - 1);

                executeService(selected, reader, endpoints.stream()
                        .filter(e -> e.service().equals(selected.service()))
                        .toList());

            } catch (NumberFormatException e) {

                System.out.println(
                        "Ingrese una opcion numerica valida."
                );
            }
        }
    }


    // ==================================================
    // BALANCEO DE CARGA ROUND-ROBIN
    // ==================================================

    private void showRoundRobinMenu(
            BufferedReader reader) throws IOException {

        while (true) {

            System.out.println(
                    "\n=============================================="
            );

            System.out.println(
                    "       BALANCEO DE CARGA ROUND-ROBIN"
            );

            System.out.println(
                    "=============================================="
            );

            List<Endpoint> endpoints;

            try {

                endpoints = discoverServices();

            } catch (StatusRuntimeException e) {

                System.out.println(
                        "[ERROR REGISTRY] " + e.getStatus()
                );

                return;
            }

            List<String> services = endpoints.stream()
                    .map(Endpoint::service)
                    .distinct()
                    .sorted()
                    .toList();

            if (services.isEmpty()) {

                System.out.println(
                        "No existen servicios disponibles."
                );

                return;
            }

            for (int i = 0; i < services.size(); i++) {

                System.out.println(
                        (i + 1) + ". " + services.get(i)
                );
            }

            System.out.println("0. Volver");

            System.out.print(
                    "Seleccione un servicio: "
            );

            String option = reader.readLine();

            if (option == null
                    || option.trim().equals("0")) {

                return;
            }

            try {

                int index = Integer.parseInt(option.trim());

                if (index < 1 || index > services.size()) {

                    System.out.println("Opcion incorrecta.");
                    continue;
                }

                String serviceName = services.get(index - 1);

                // Obtener los nodos que ofrecen el servicio
                List<Endpoint> candidates = endpoints.stream()
                        .filter(e -> e.service().equals(serviceName))
                        .toList();
                List<Endpoint> eligible = candidates.stream()
                        .filter(e -> !isCoolingDown(e))
                        .toList();
                if (eligible.isEmpty()) {
                    eligible = candidates;
                }

                // Seleccionar automaticamente el siguiente nodo
                Endpoint selected = balancer.select(
                        serviceName,
                        eligible
                );

                System.out.println(
                        "\n[ROUND-ROBIN] Servicio: "
                        + serviceName
                );

                System.out.println(
                        "[ROUND-ROBIN] Nodos elegibles: "
                        + eligible.size()
                );

                System.out.println(
                        "[ROUND-ROBIN] Nodo asignado: "
                        + selected.node()
                );

                System.out.println(
                        "[ROUND-ROBIN] Destino: "
                        + selected.host()
                        + ":"
                        + selected.port()
                );

                executeService(selected, reader, candidates);

            } catch (NumberFormatException e) {

                System.out.println(
                        "Ingrese una opcion numerica valida."
                );

            } catch (IllegalArgumentException e) {

                System.out.println(
                        "Error: " + e.getMessage()
                );
            }
        }
    }


    // ==================================================
    // EJECUCION DEL SERVICIO SELECCIONADO
    // ==================================================

    // ==================================================
    // TOLERANCIA A FALLOS: TIMEOUT Y REINTENTO SEGURO
    // ==================================================

    private String address(Endpoint endpoint) {
        return endpoint.host() + ":" + endpoint.port();
    }

    private boolean isCoolingDown(Endpoint endpoint) {
        Long until = unavailableUntil.get(address(endpoint));
        return until != null && until - System.nanoTime() > 0;
    }

    private boolean isTransportFailure(StatusRuntimeException error) {
        Status.Code code = error.getStatus().getCode();
        return code == Status.Code.UNAVAILABLE
                || code == Status.Code.DEADLINE_EXCEEDED;
    }

    private <T> T callWithFailover(Endpoint primary,
            List<Endpoint> candidates, boolean safeToRetry,
            Function<ManagedChannel, T> operation) {

        // El destino elegido por el usuario o Round-Robin siempre va primero.
        List<Endpoint> attempts = new ArrayList<>();
        attempts.add(primary);
        if (safeToRetry) {
            int start = candidates.indexOf(primary);
            if (start < 0) start = 0;
            for (int i = 1; i <= candidates.size(); i++) {
                Endpoint candidate = candidates.get((start + i) % candidates.size());
                if (attempts.stream().noneMatch(e -> address(e).equals(address(candidate)))) {
                    attempts.add(candidate);
                }
            }
            // Preferir alternativas no marcadas como caidas; las demas se prueban al final.
            attempts.subList(1, attempts.size()).sort(
                    java.util.Comparator.comparing(this::isCoolingDown));
        }

        StatusRuntimeException last = null;
        for (int i = 0; i < attempts.size(); i++) {
            Endpoint endpoint = attempts.get(i);
            ManagedChannel channel = ManagedChannelBuilder
                    .forAddress(endpoint.host(), endpoint.port())
                    .usePlaintext().build();
            try {
                System.out.println("[RPC] Destino: " + endpoint.node()
                        + " " + address(endpoint));
                T result = operation.apply(channel);
                unavailableUntil.remove(address(endpoint));
                if (i > 0) {
                    System.out.println("[FAILOVER] Respuesta recibida desde: "
                            + endpoint.node() + " " + address(endpoint));
                }
                return result;
            } catch (StatusRuntimeException e) {
                last = e;
                if (!isTransportFailure(e)) throw e;
                unavailableUntil.put(address(endpoint),
                        System.nanoTime() + COOLDOWN_NANOS);
                System.out.println("[FALLO] " + endpoint.node() + " "
                        + address(endpoint) + " | " + e.getStatus().getCode());
                if (i + 1 < attempts.size()) {
                    System.out.println("[FAILOVER] Reintentando la misma solicitud en "
                            + attempts.get(i + 1).node());
                }
            } finally {
                channel.shutdownNow();
            }
        }
        if (last != null) throw last;
        throw Status.UNAVAILABLE.withDescription("No hay nodos alternativos").asRuntimeException();
    }

    private void executeService(
            Endpoint endpoint,
            BufferedReader reader,
            List<Endpoint> candidates) throws IOException {

        System.out.println(
                "\n[NODO SELECCIONADO] " + endpoint.node()
        );

        System.out.println(
                "[DIRECCION] "
                + endpoint.host() + ":" + endpoint.port()
        );

        System.out.println(
                "[SERVICIO] " + endpoint.service()
        );

        ManagedChannel channel = ManagedChannelBuilder
                .forAddress(endpoint.host(), endpoint.port())
                .usePlaintext()
                .build();

        try {

            switch (endpoint.service()) {

                // ECHO
                case "services.Echo/parrot" -> {

                    String message = readText(
                            reader, "Ingrese un mensaje: "
                    );

                    ClientRequest request = ClientRequest.newBuilder()
                            .setMessage(message).build();
                    ServerResponse response = callWithFailover(
                            endpoint, candidates, true,
                            ch -> EchoGrpc.newBlockingStub(ch)
                                    .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                                    .parrot(request));

                    System.out.println(
                            "Respuesta: " + response.getMessage()
                    );
                }

                // JOKE - CONSULTAR
                case "services.Joke/getJoke" -> {

                    int number = Integer.parseInt(
                            readText(reader,
                                    "Cantidad de chistes: ")
                    );

                    if (number < 1 || number > 100) {

                        System.out.println(
                                "Cantidad permitida: 1 a 100."
                        );

                        return;
                    }

                    JokeRes response = JokeGrpc
                            .newBlockingStub(channel)
                            .withDeadlineAfter(
                                    TIMEOUT, TimeUnit.SECONDS)
                            .getJoke(
                                    JokeReq.newBuilder()
                                            .setNumber(number)
                                            .build()
                            );

                    response.getJokeList().forEach(
                            joke -> System.out.println("- " + joke)
                    );
                }

                // JOKE - AGREGAR
                case "services.Joke/setJoke" -> {

                    String joke = readText(
                            reader, "Ingrese el chiste: "
                    );

                    JokeSetRes response = JokeGrpc
                            .newBlockingStub(channel)
                            .withDeadlineAfter(
                                    TIMEOUT, TimeUnit.SECONDS)
                            .setJoke(
                                    JokeSetReq.newBuilder()
                                            .setJoke(joke)
                                            .build()
                            );

                    System.out.println(
                            "Resultado: " + response.getOk()
                    );
                }

                // ROCK PAPER SCISSORS - JUGAR
                case "services.RockPaperScissors/play" -> {

                    String name = readText(
                            reader, "Nombre del jugador: "
                    );

                    System.out.println("1. Piedra");
                    System.out.println("2. Papel");
                    System.out.println("3. Tijera");

                    String option = readText(
                            reader, "Seleccione jugada: "
                    );

                    PlayReq.Played move = switch (option) {

                        case "1" -> PlayReq.Played.ROCK;
                        case "2" -> PlayReq.Played.PAPER;
                        case "3" -> PlayReq.Played.SCISSORS;

                        default -> throw
                                new IllegalArgumentException(
                                        "Jugada incorrecta."
                                );
                    };

                    PlayRes response = RockPaperScissorsGrpc
                            .newBlockingStub(channel)
                            .withDeadlineAfter(
                                    TIMEOUT, TimeUnit.SECONDS)
                            .play(
                                    PlayReq.newBuilder()
                                            .setName(name)
                                            .setPlay(move)
                                            .build()
                            );

                    System.out.println(
                            response.getIsSuccess()
                                    ? response.getMessage()
                                    : response.getError()
                    );
                }

                // ROCK PAPER SCISSORS - CLASIFICACION
                case "services.RockPaperScissors/leaderboard" -> {

                    LeaderboardRes response =
                            RockPaperScissorsGrpc
                                    .newBlockingStub(channel)
                                    .withDeadlineAfter(
                                            TIMEOUT,
                                            TimeUnit.SECONDS)
                                    .leaderboard(
                                            Empty.getDefaultInstance()
                                    );

                    System.out.println(response);
                }

                // TIMER
                case "services.Timer/start",
                     "services.Timer/check",
                     "services.Timer/close" -> {

                    String name = readText(
                            reader, "Nombre del temporizador: "
                    );

                    TimerRequest request =
                            TimerRequest.newBuilder()
                                    .setName(name)
                                    .build();

                    var stub = TimerGrpc
                            .newBlockingStub(channel)
                            .withDeadlineAfter(
                                    TIMEOUT, TimeUnit.SECONDS);

                    TimerResponse response =
                            switch (endpoint.service()) {

                                case "services.Timer/start" ->
                                        stub.start(request);

                                case "services.Timer/check" ->
                                        stub.check(request);

                                default -> stub.close(request);
                            };

                    if (response.getIsSuccess()) {

                        System.out.println(
                                "Operacion exitosa."
                        );

                        System.out.println(
                                "Temporizador: "
                                + response.getTimer().getName()
                        );

                        System.out.printf(
                                "Segundos: %.2f%n",
                                response.getTimer()
                                        .getSecondsPassed()
                        );

                    } else {

                        System.out.println(
                                "Error: " + response.getError()
                        );
                    }
                }

                // TIMER - LISTADO
                case "services.Timer/list" -> {

                    TimerList response = TimerGrpc
                            .newBlockingStub(channel)
                            .withDeadlineAfter(
                                    TIMEOUT, TimeUnit.SECONDS)
                            .list(Empty.getDefaultInstance());

                    System.out.println(response);
                }

                // TASKMANAGER - CREAR
                case "services.TaskManager/createTask" -> {

                    String user = readText(
                            reader, "Usuario: "
                    );

                    String title = readText(
                            reader, "Titulo de la tarea: "
                    );

                    // El mismo requestId viaja en todos los reintentos.
                    CreateTaskRequest request = CreateTaskRequest.newBuilder()
                            .setUser(user).setTitle(title)
                            .setRequestId(UUID.randomUUID().toString()).build();
                    CreateTaskResponse response = callWithFailover(
                            endpoint, candidates, sharedTasks,
                            ch -> TaskManagerGrpc.newBlockingStub(ch)
                                    .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                                    .createTask(request));

                    if (response.getIsSuccess()) {

                        System.out.println(
                                "[OK] Tarea creada."
                        );

                        printTask(response.getTask());

                    } else {

                        System.out.println(
                                "Error: " + response.getError()
                        );
                    }
                }

                // TASKMANAGER - LISTAR
                case "services.TaskManager/listTasks" -> {

                    String user = readText(
                            reader, "Usuario: "
                    );

                    ListTasksRequest request = ListTasksRequest.newBuilder()
                            .setUser(user).build();
                    ListTasksResponse response = callWithFailover(
                            endpoint, candidates, sharedTasks,
                            ch -> TaskManagerGrpc.newBlockingStub(ch)
                                    .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                                    .listTasks(request));

                    if (response.getIsSuccess()) {

                        System.out.println(
                                "\nLISTADO DE TAREAS"
                        );

                        for (Task task : response.getTasksList()) {

                            printTask(task);
                        }

                        System.out.println(
                                "Total: "
                                + response.getTasksCount()
                        );

                    } else {

                        System.out.println(
                                "Error: " + response.getError()
                        );
                    }
                }

                // TASKMANAGER - COMPLETAR
                case "services.TaskManager/completeTask" -> {

                    String user = readText(
                            reader, "Usuario: "
                    );

                    ListTasksRequest listRequest = ListTasksRequest.newBuilder()
                            .setUser(user).build();
                    ListTasksResponse listed = callWithFailover(
                            endpoint, candidates, sharedTasks,
                            ch -> TaskManagerGrpc.newBlockingStub(ch)
                                    .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                                    .listTasks(listRequest));

                    if (!listed.getIsSuccess()) {

                        System.out.println(listed.getError());
                        return;
                    }

                    List<Task> pending = listed.getTasksList()
                            .stream()
                            .filter(t -> !t.getCompleted())
                            .toList();

                    if (pending.isEmpty()) {

                        System.out.println(
                                "No existen tareas pendientes."
                        );

                        return;
                    }

                    for (int i = 0; i < pending.size(); i++) {

                        System.out.println(
                                (i + 1) + ". "
                                + pending.get(i).getTitle()
                        );
                    }

                    System.out.println("0. Cancelar");

                    int index = Integer.parseInt(
                            readText(reader,
                                    "Seleccione tarea: ")
                    );

                    if (index == 0) {
                        return;
                    }

                    if (index < 1 || index > pending.size()) {

                        System.out.println("Opcion incorrecta.");
                        return;
                    }

                    CompleteTaskRequest request = CompleteTaskRequest.newBuilder()
                            .setUser(user)
                            .setTaskId(pending.get(index - 1).getId()).build();
                    CompleteTaskResponse response = callWithFailover(
                            endpoint, candidates, sharedTasks,
                            ch -> TaskManagerGrpc.newBlockingStub(ch)
                                    .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                                    .completeTask(request));

                    if (response.getIsSuccess()) {

                        System.out.println(
                                "[OK] Tarea completada."
                        );

                        printTask(response.getTask());

                    } else {

                        System.out.println(response.getError());
                    }
                }

                default -> System.out.println(
                        "Servicio no soportado."
                );
            }

        } catch (StatusRuntimeException e) {

            System.out.println(
                    "[ERROR gRPC] La operacion no pudo completarse."
            );

            System.out.println(
                    "Detalle: " + e.getStatus()
            );

            System.out.println(
                    "Puede volver a seleccionar un servicio desde el menu."
            );

        } catch (IllegalArgumentException e) {

            System.out.println(
                    "Entrada incorrecta: " + e.getMessage()
            );

        } finally {

            channel.shutdownNow();
        }
    }

    // ==================================================
    // METODOS AUXILIARES
    // ==================================================

    private String readText(
            BufferedReader reader,
            String prompt) throws IOException {

        System.out.print(prompt);

        String value = reader.readLine();

        if (value == null || value.isBlank()) {

            throw new IllegalArgumentException(
                    "El valor no puede estar vacio."
            );
        }

        return value.trim();
    }

    private void printTask(Task task) {

        System.out.println(
                "ID: " + task.getId()
        );

        System.out.println(
                "Usuario: " + task.getUser()
        );

        System.out.println(
                "Titulo: " + task.getTitle()
        );

        System.out.println(
                "Estado: "
                + (task.getCompleted()
                        ? "COMPLETADA"
                        : "PENDIENTE")
        );

        System.out.println(
                "----------------------------------------------"
        );
    }
}