
package example.grpcclient;

import io.grpc.Channel;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;

import com.google.protobuf.Empty;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import service.*;

/**
 * Sistema Distribuido de Gestion de Tareas - SDGT
 * Autor: Jhonnatan Salazar
 *
 * Cliente interactivo y automatico.
 */
public class EchoClient {

    private static final int TIMEOUT_SECONDS = 3;

    // Stubs gRPC
    private final EchoGrpc.EchoBlockingStub echoStub;
    private final JokeGrpc.JokeBlockingStub jokeStub;
    private final RegistryGrpc.RegistryBlockingStub registryStub;

    private final RockPaperScissorsGrpc
            .RockPaperScissorsBlockingStub rpsStub;

    private final TimerGrpc.TimerBlockingStub timerStub;

    private final TaskManagerGrpc
            .TaskManagerBlockingStub taskStub;

    // Contadores de pruebas automaticas
    private int passed;
    private int failed;

    public EchoClient(Channel channel, Channel regChannel) {

        echoStub = EchoGrpc.newBlockingStub(channel);
        jokeStub = JokeGrpc.newBlockingStub(channel);
        registryStub = RegistryGrpc.newBlockingStub(regChannel);
        rpsStub = RockPaperScissorsGrpc.newBlockingStub(channel);
        timerStub = TimerGrpc.newBlockingStub(channel);
        taskStub = TaskManagerGrpc.newBlockingStub(channel);
    }

    // ==================================================
    // METODOS AUXILIARES
    // ==================================================

    private void header(String title) {

        System.out.println(
                "\n=============================================="
        );

        System.out.println("       " + title);

        System.out.println(
                "=============================================="
        );
    }

    private String readText(
            BufferedReader reader, String message)
            throws IOException {

        while (true) {

            System.out.print(message);

            String value = reader.readLine();

            if (value == null) {
                return null;
            }

            if (!value.isBlank()) {
                return value.trim();
            }

            System.out.println(
                    "El valor no puede estar vacio."
            );
        }
    }

    private void showError(StatusRuntimeException e) {

        System.out.println(
                "[ERROR gRPC] " + e.getStatus()
        );
    }

    private void invalidOption() {

        System.out.println(
                "Opcion incorrecta. Intente nuevamente."
        );
    }

    // ==================================================
    // SERVICIO ECHO
    // ==================================================

    private ServerResponse callEcho(String message) {

        ClientRequest request = ClientRequest.newBuilder()
                .setMessage(message)
                .build();

        return echoStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .parrot(request);
    }

    public void showEchoMenu(BufferedReader reader)
            throws IOException {

        header("SERVICIO ECHO");

        String message = readText(
                reader, "Ingrese su mensaje: "
        );

        if (message == null) {
            return;
        }

        try {

            ServerResponse response = callEcho(message);

            System.out.println(
                    "Respuesta del servidor: "
                    + response.getMessage()
            );

        } catch (StatusRuntimeException e) {

            showError(e);
        }
    }

    // ==================================================
    // SERVICIO JOKE
    // ==================================================

    private JokeRes callGetJoke(int number) {

        JokeReq request = JokeReq.newBuilder()
                .setNumber(number)
                .build();

        return jokeStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .getJoke(request);
    }

    private JokeSetRes callSetJoke(String joke) {

        JokeSetReq request = JokeSetReq.newBuilder()
                .setJoke(joke)
                .build();

        return jokeStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .setJoke(request);
    }

    public void showJokeMenu(BufferedReader reader)
            throws IOException {

        while (true) {

            header("SERVICIO JOKE");

            System.out.println("1. Solicitar chistes");
            System.out.println("2. Agregar un chiste");
            System.out.println("0. Volver");
            System.out.print("Seleccione una opcion: ");

            String option = reader.readLine();

            if (option == null) {
                return;
            }

            try {

                switch (option.trim()) {

                    case "1":

                        String quantity = readText(
                                reader,
                                "Cuantos chistes desea?: "
                        );

                        if (quantity == null) {
                            return;
                        }

                        int number = Integer.parseInt(quantity);

                        if (number < 1 || number > 100) {

                            System.out.println(
                                "Ingrese una cantidad entre 1 y 100."
                            );

                            break;
                        }

                        JokeRes jokes = callGetJoke(number);

                        System.out.println("\nChistes recibidos:");

                        for (String joke : jokes.getJokeList()) {
                            System.out.println("--- " + joke);
                        }

                        break;

                    case "2":

                        String joke = readText(
                                reader,
                                "Ingrese el nuevo chiste: "
                        );

                        if (joke == null) {
                            return;
                        }

                        JokeSetRes response = callSetJoke(joke);

                        if (response.getOk()) {

                            System.out.println(
                                    "Chiste agregado correctamente."
                            );

                        } else {

                            System.out.println(
                                    "Error: " + response.getMessage()
                            );
                        }

                        break;

                    case "0":
                        return;

                    default:
                        invalidOption();
                }

            } catch (NumberFormatException e) {

                System.out.println(
                        "Ingrese un numero entero valido."
                );

            } catch (StatusRuntimeException e) {

                showError(e);
            }
        }
    }

    // ==================================================
    // SERVICIO ROCK PAPER SCISSORS
    // ==================================================

    private PlayRes callPlay(
            String name, PlayReq.Played move) {

        PlayReq request = PlayReq.newBuilder()
                .setName(name)
                .setPlay(move)
                .build();

        return rpsStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .play(request);
    }

    private LeaderboardRes callLeaderboard() {

        return rpsStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .leaderboard(Empty.getDefaultInstance());
    }

    private void printPlayResponse(PlayRes response) {

        if (response.getIsSuccess()) {

            System.out.println("\n--- RESULTADO ---");
            System.out.println(response.getMessage());

        } else {

            System.out.println(
                    "Error: " + response.getError()
            );
        }
    }

    private void printLeaderboard(LeaderboardRes response) {

        if (!response.getIsSuccess()) {

            System.out.println(
                    "Error: " + response.getError()
            );

            return;
        }

        header("CLASIFICACION DE JUGADORES");

        if (response.getLeaderboardCount() == 0) {

            System.out.println(
                    "No existen jugadores registrados."
            );

            return;
        }

        System.out.printf(
                "%-8s %-22s %-10s %-10s%n",
                "POS.", "JUGADOR", "VICTORIAS", "DERROTAS"
        );

        for (LeaderboardEntry player
                : response.getLeaderboardList()) {

            System.out.printf(
                    "%-8d %-22s %-10d %-10d%n",
                    player.getRank(),
                    player.getName(),
                    player.getWins(),
                    player.getLost()
            );
        }
    }

    public void showRpsMenu(BufferedReader reader)
            throws IOException {

        while (true) {

            header("PIEDRA, PAPEL O TIJERA");

            System.out.println("1. Jugar partida");
            System.out.println("2. Ver clasificacion");
            System.out.println("0. Volver");
            System.out.print("Seleccione una opcion: ");

            String option = reader.readLine();

            if (option == null) {
                return;
            }

            try {

                switch (option.trim()) {

                    case "1":

                        String name = readText(
                                reader,
                                "Ingrese el nombre del jugador: "
                        );

                        if (name == null) {
                            return;
                        }

                        System.out.println("1. Piedra");
                        System.out.println("2. Papel");
                        System.out.println("3. Tijera");

                        System.out.print(
                                "Seleccione su jugada: "
                        );

                        String selection = reader.readLine();

                        if (selection == null) {
                            return;
                        }

                        PlayReq.Played move = switch (
                                selection.trim()) {

                            case "1" -> PlayReq.Played.ROCK;
                            case "2" -> PlayReq.Played.PAPER;
                            case "3" -> PlayReq.Played.SCISSORS;
                            default -> null;
                        };

                        if (move == null) {

                            System.out.println(
                                    "Jugada incorrecta."
                            );

                            break;
                        }

                        printPlayResponse(callPlay(name, move));

                        break;

                    case "2":

                        printLeaderboard(callLeaderboard());
                        break;

                    case "0":
                        return;

                    default:
                        invalidOption();
                }

            } catch (StatusRuntimeException e) {

                showError(e);
            }
        }
    }

    // ==================================================
    // SERVICIO TIMER
    // ==================================================

    private TimerResponse callTimer(
            String operation, String name) {

        TimerRequest request = TimerRequest.newBuilder()
                .setName(name)
                .build();

        TimerGrpc.TimerBlockingStub stub = timerStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS);

        return switch (operation) {

            case "start" -> stub.start(request);
            case "check" -> stub.check(request);
            case "close" -> stub.close(request);

            default -> throw new IllegalArgumentException(
                    "Operacion no reconocida."
            );
        };
    }

    private TimerList callTimerList() {

        return timerStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .list(Empty.getDefaultInstance());
    }

    private void printTimerResponse(
            String operation, TimerResponse response) {

        System.out.println(
                "\n--- TIMER: "
                + operation.toUpperCase()
                + " ---"
        );

        if (response.getIsSuccess()) {

            System.out.println("Operacion exitosa.");

            System.out.println(
                    "Temporizador: "
                    + response.getTimer().getName()
            );

            System.out.printf(
                    "Tiempo transcurrido: %.2f segundos%n",
                    response.getTimer().getSecondsPassed()
            );

        } else {

            System.out.println(
                    "Error: " + response.getError()
            );
        }
    }

    private void printTimerList(TimerList response) {

        header("TEMPORIZADORES ACTIVOS");

        if (response.getTimersCount() == 0) {

            System.out.println(
                    "No existen temporizadores activos."
            );

            return;
        }

        System.out.printf(
                "%-25s %15s%n",
                "NOMBRE", "SEGUNDOS"
        );

        for (service.Time timer
                : response.getTimersList()) {

            System.out.printf(
                    "%-25s %15.2f%n",
                    timer.getName(),
                    timer.getSecondsPassed()
            );
        }

        System.out.println(
                "Total de temporizadores: "
                + response.getTimersCount()
        );
    }

    public void showTimerMenu(BufferedReader reader)
            throws IOException {

        while (true) {

            header("SERVICIO TIMER");

            System.out.println("1. Iniciar temporizador");
            System.out.println("2. Consultar temporizador");
            System.out.println("3. Cerrar temporizador");
            System.out.println("4. Listar temporizadores");
            System.out.println("0. Volver");
            System.out.print("Seleccione una opcion: ");

            String option = reader.readLine();

            if (option == null) {
                return;
            }

            option = option.trim();

            if (option.equals("0")) {
                return;
            }

            try {

                if (option.equals("4")) {

                    printTimerList(callTimerList());
                    continue;
                }

                String operation = switch (option) {

                    case "1" -> "start";
                    case "2" -> "check";
                    case "3" -> "close";
                    default -> null;
                };

                if (operation == null) {

                    invalidOption();
                    continue;
                }

                String name = readText(
                        reader,
                        "Ingrese el nombre del temporizador: "
                );

                if (name == null) {
                    return;
                }

                printTimerResponse(
                        operation,
                        callTimer(operation, name)
                );

            } catch (StatusRuntimeException e) {

                showError(e);
            }
        }
    }

    // ==================================================
    // SERVICIO TASKMANAGER
    // ==================================================

    // RPC: Crear tarea
    private CreateTaskResponse callCreateTask(
            String user, String title, String requestId) {

        CreateTaskRequest request =
                CreateTaskRequest.newBuilder()
                        .setUser(user)
                        .setTitle(title)
                        .setRequestId(requestId)
                        .build();

        return taskStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .createTask(request);
    }

    // RPC: Listar tareas
    private ListTasksResponse callListTasks(String user) {

        ListTasksRequest request =
                ListTasksRequest.newBuilder()
                        .setUser(user)
                        .build();

        return taskStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .listTasks(request);
    }

    // RPC: Completar tarea
    private CompleteTaskResponse callCompleteTask(
            String user, String taskId) {

        CompleteTaskRequest request =
                CompleteTaskRequest.newBuilder()
                        .setUser(user)
                        .setTaskId(taskId)
                        .build();

        return taskStub
                .withDeadlineAfter(
                        TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .completeTask(request);
    }

    // Mostrar informacion de una tarea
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
    }

    // Mostrar resultado de creacion
    private void printCreateTaskResponse(
            CreateTaskResponse response) {

        if (response.getIsSuccess()) {

            System.out.println(
                    "\n[OK] Tarea creada o recuperada correctamente."
            );

            printTask(response.getTask());

        } else {

            System.out.println(
                    "Error: " + response.getError()
            );
        }
    }

    // Mostrar listado numerado
    private void printTasks(List<Task> tasks) {

        header("LISTADO DE TAREAS");

        if (tasks.isEmpty()) {

            System.out.println(
                    "No existen tareas registradas."
            );

            return;
        }

        int completed = 0;

        for (int i = 0; i < tasks.size(); i++) {

            Task task = tasks.get(i);

            System.out.printf(
                    "%d. [%s] %s%n",
                    i + 1,
                    task.getCompleted()
                            ? "COMPLETADA"
                            : "PENDIENTE",
                    task.getTitle()
            );

            if (task.getCompleted()) {
                completed++;
            }
        }

        System.out.println(
                "\nTotal de tareas: " + tasks.size()
        );

        System.out.println(
                "Pendientes: " + (tasks.size() - completed)
        );

        System.out.println(
                "Completadas: " + completed
        );
    }

    // Mostrar resultado de finalizacion
    private void printCompleteTaskResponse(
            CompleteTaskResponse response) {

        if (response.getIsSuccess()) {

            System.out.println(
                    "\n[OK] Tarea completada correctamente."
            );

            printTask(response.getTask());

        } else {

            System.out.println(
                    "Error: " + response.getError()
            );
        }
    }

    // Menu interactivo TaskManager
    public void showTaskMenu(BufferedReader reader)
            throws IOException {

        while (true) {

            header("GESTION DE TAREAS");

            System.out.println("1. Crear tarea");
            System.out.println("2. Listar tareas");
            System.out.println("3. Completar tarea");
            System.out.println("0. Volver");
            System.out.print("Seleccione una opcion: ");

            String option = reader.readLine();

            if (option == null) {
                return;
            }

            option = option.trim();

            if (option.equals("0")) {
                return;
            }

            if (!option.equals("1")
                    && !option.equals("2")
                    && !option.equals("3")) {

                invalidOption();
                continue;
            }

            String user = readText(
                    reader, "Ingrese su nombre de usuario: "
            );

            if (user == null) {
                return;
            }

            try {

                switch (option) {

                    // CREAR TAREA
                    case "1":

                        String title = readText(
                                reader,
                                "Ingrese el titulo de la tarea: "
                        );

                        if (title == null) {
                            return;
                        }

                        String requestId =
                                UUID.randomUUID().toString();

                        CreateTaskResponse created =
                                callCreateTask(
                                        user, title, requestId
                                );

                        printCreateTaskResponse(created);

                        break;

                    // LISTAR TAREAS
                    case "2":

                        ListTasksResponse listed =
                                callListTasks(user);

                        if (listed.getIsSuccess()) {

                            printTasks(listed.getTasksList());

                        } else {

                            System.out.println(
                                    "Error: " + listed.getError()
                            );
                        }

                        break;

                    // COMPLETAR TAREA
                    case "3":

                        ListTasksResponse available =
                                callListTasks(user);

                        if (!available.getIsSuccess()) {

                            System.out.println(
                                    "Error: " + available.getError()
                            );

                            break;
                        }

                        List<Task> pending =
                                available.getTasksList()
                                        .stream()
                                        .filter(t ->
                                                !t.getCompleted())
                                        .toList();

                        if (pending.isEmpty()) {

                            System.out.println(
                                    "No existen tareas pendientes."
                            );

                            break;
                        }

                        header("TAREAS PENDIENTES");

                        for (int i = 0; i < pending.size(); i++) {

                            System.out.println(
                                    (i + 1) + ". "
                                    + pending.get(i).getTitle()
                            );
                        }

                        System.out.println("0. Cancelar");

                        System.out.print(
                                "Seleccione la tarea a completar: "
                        );

                        String selection = reader.readLine();

                        if (selection == null) {
                            return;
                        }

                        int index;

                        try {

                            index = Integer.parseInt(
                                    selection.trim()
                            );

                        } catch (NumberFormatException e) {

                            invalidOption();
                            break;
                        }

                        if (index == 0) {
                            break;
                        }

                        if (index < 1 || index > pending.size()) {

                            invalidOption();
                            break;
                        }

                        String taskId =
                                pending.get(index - 1).getId();

                        CompleteTaskResponse completed =
                                callCompleteTask(user, taskId);

                        printCompleteTaskResponse(completed);

                        break;

                    default:
                        invalidOption();
                }

            } catch (StatusRuntimeException e) {

                showError(e);
            }
        }
    }

    // ==================================================
    // SERVICIO REGISTRY
    // ==================================================

    public void getServices() {

        try {

            GetServicesReq request =
                    GetServicesReq.newBuilder().build();

            ServicesListRes response = registryStub
                    .withDeadlineAfter(
                            TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .getServices(request);

            System.out.println(response);

        } catch (StatusRuntimeException e) {

            showError(e);
        }
    }

    public void findServer(String name) {

        try {

            FindServerReq request =
                    FindServerReq.newBuilder()
                            .setServiceName(name)
                            .build();

            SingleServerRes response = registryStub
                    .withDeadlineAfter(
                            TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .findServer(request);

            System.out.println(response);

        } catch (StatusRuntimeException e) {

            showError(e);
        }
    }

    public void findServers(String name) {

        try {

            FindServersReq request =
                    FindServersReq.newBuilder()
                            .setServiceName(name)
                            .build();

            ServerListRes response = registryStub
                    .withDeadlineAfter(
                            TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .findServers(request);

            System.out.println(response);

        } catch (StatusRuntimeException e) {

            showError(e);
        }
    }

    // ==================================================
    // MENU PRINCIPAL
    // ==================================================

    public void showMainMenu(
            BufferedReader reader, boolean regOn)
            throws IOException {

        while (true) {

            header("MENU PRINCIPAL SDGT");

            System.out.println("1. Servicio Echo");
            System.out.println("2. Servicio Joke");
            System.out.println("3. Piedra, papel o tijera");
            System.out.println("4. Servicio Timer");
            System.out.println("5. Gestion de tareas");

            if (regOn) {

                System.out.println(
                        "6. Consultar Registry"
                );
            }

            System.out.println("0. Salir");
            System.out.print("Seleccione una opcion: ");

            String option = reader.readLine();

            if (option == null) {
                return;
            }

            switch (option.trim()) {

                case "1":
                    showEchoMenu(reader);
                    break;

                case "2":
                    showJokeMenu(reader);
                    break;

                case "3":
                    showRpsMenu(reader);
                    break;

                case "4":
                    showTimerMenu(reader);
                    break;

                case "5":
                    showTaskMenu(reader);
                    break;

                case "6":

                    if (regOn) {
                        getServices();
                    } else {
                        System.out.println(
                                "Registry desactivado."
                        );
                    }

                    break;

                case "0":

                    System.out.println(
                            "\nCliente SDGT finalizado correctamente."
                    );

                    return;

                default:
                    invalidOption();
            }
        }
    }

    // ==================================================
    // MODO AUTOMATICO
    // ==================================================

    @FunctionalInterface
    private interface TestAction {

        boolean execute() throws Exception;
    }

    private void runTest(String name, TestAction action) {

        System.out.println("\n[TEST] " + name);

        try {

            if (action.execute()) {

                passed++;
                System.out.println("[PASS] Prueba exitosa.");

            } else {

                failed++;
                System.out.println("[FAIL] Resultado inesperado.");
            }

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            failed++;

            System.out.println(
                    "[FAIL] Prueba interrumpida."
            );

        } catch (Exception e) {

            failed++;

            System.out.println(
                    "[FAIL] " + e.getMessage()
            );
        }
    }

    public boolean runAutomaticTests() {

        passed = 0;
        failed = 0;

        header("MODO AUTOMATICO - SDGT");

        System.out.println("Registry: Desactivado");
        System.out.println("Conexion directa con el nodo.");

        String id = UUID.randomUUID()
                .toString().substring(0, 8);

        String player = "Auto_" + id;
        String timerName = "Timer_" + id;
        String autoJoke = "Chiste automatico SDGT " + id;

        String user = "Usuario_" + id;

        String requestId1 =
                UUID.randomUUID().toString();

        String requestId2 =
                UUID.randomUUID().toString();

        String[] taskIds = new String[2];

        // --------------------------------------------------
        // ECHO - 1 PRUEBA
        // --------------------------------------------------

        runTest("Echo / parrot", () -> {

            String message = "Prueba automatica SDGT";

            ServerResponse response = callEcho(message);

            System.out.println("Enviado: " + message);

            System.out.println(
                    "Recibido: " + response.getMessage()
            );

            return message.equals(response.getMessage());
        });

        // --------------------------------------------------
        // JOKE - 2 PRUEBAS
        // --------------------------------------------------

        runTest("Joke / setJoke", () -> {

            JokeSetRes response = callSetJoke(autoJoke);

            System.out.println(
                    "Chiste agregado: " + autoJoke
            );

            return response.getOk();
        });

        runTest("Joke / getJoke", () -> {

            JokeRes response = callGetJoke(1);

            for (String joke : response.getJokeList()) {

                System.out.println(
                        "Chiste recibido: " + joke
                );
            }

            return response.getJokeList().contains(autoJoke);
        });

        // --------------------------------------------------
        // ROCK PAPER SCISSORS - 5 PRUEBAS
        // --------------------------------------------------

        runTest("RockPaperScissors / Piedra", () -> {

            PlayRes response = callPlay(
                    player, PlayReq.Played.ROCK
            );

            printPlayResponse(response);

            return response.getIsSuccess();
        });

        runTest("RockPaperScissors / Papel", () -> {

            PlayRes response = callPlay(
                    player, PlayReq.Played.PAPER
            );

            printPlayResponse(response);

            return response.getIsSuccess();
        });

        runTest("RockPaperScissors / Tijera", () -> {

            PlayRes response = callPlay(
                    player, PlayReq.Played.SCISSORS
            );

            printPlayResponse(response);

            return response.getIsSuccess();
        });

        runTest("RockPaperScissors / leaderboard", () -> {

            LeaderboardRes response = callLeaderboard();

            printLeaderboard(response);

            return response.getIsSuccess()
                    && response.getLeaderboardList()
                    .stream()
                    .anyMatch(p -> p.getName().equals(player));
        });

        runTest("RockPaperScissors / nombre vacio", () -> {

            PlayRes response = callPlay(
                    "", PlayReq.Played.ROCK
            );

            System.out.println(
                    "Respuesta esperada: " + response.getError()
            );

            return !response.getIsSuccess();
        });

        // --------------------------------------------------
        // TIMER - 8 PRUEBAS
        // --------------------------------------------------

        runTest("Timer / start", () -> {

            TimerResponse response =
                    callTimer("start", timerName);

            printTimerResponse("start", response);

            return response.getIsSuccess()
                    && response.getTimer().getName()
                    .equals(timerName);
        });

        runTest("Timer / check", () -> {

            Thread.sleep(1000);

            TimerResponse response =
                    callTimer("check", timerName);

            printTimerResponse("check", response);

            return response.getIsSuccess()
                    && response.getTimer()
                    .getSecondsPassed() > 0;
        });

        runTest("Timer / list", () -> {

            TimerList response = callTimerList();

            printTimerList(response);

            return response.getTimersList()
                    .stream()
                    .anyMatch(t ->
                            t.getName().equals(timerName));
        });

        runTest("Timer / temporizador duplicado", () -> {

            TimerResponse response =
                    callTimer("start", timerName);

            printTimerResponse("start", response);

            return !response.getIsSuccess();
        });

        runTest("Timer / close", () -> {

            TimerResponse response =
                    callTimer("close", timerName);

            printTimerResponse("close", response);

            return response.getIsSuccess()
                    && response.getTimer().getName()
                    .equals(timerName);
        });

        runTest("Timer / verificar eliminacion", () -> {

            TimerList response = callTimerList();

            printTimerList(response);

            return response.getTimersList()
                    .stream()
                    .noneMatch(t ->
                            t.getName().equals(timerName));
        });

        runTest("Timer / consulta inexistente", () -> {

            TimerResponse response =
                    callTimer("check", timerName);

            printTimerResponse("check", response);

            return !response.getIsSuccess();
        });

        runTest("Timer / cierre inexistente", () -> {

            TimerResponse response =
                    callTimer("close", timerName);

            printTimerResponse("close", response);

            return !response.getIsSuccess();
        });

        // --------------------------------------------------
        // TASKMANAGER - 10 PRUEBAS
        // --------------------------------------------------

        // PRUEBA 17: Crear primera tarea
        runTest("TaskManager / crear primera tarea", () -> {

            CreateTaskResponse response =
                    callCreateTask(
                            user,
                            "Preparar informe final",
                            requestId1
                    );

            printCreateTaskResponse(response);

            taskIds[0] = response.getTask().getId();

            return response.getIsSuccess()
                    && !taskIds[0].isEmpty()
                    && response.getTask().getUser().equals(user)
                    && response.getTask().getTitle()
                            .equals("Preparar informe final")
                    && !response.getTask().getCompleted();
        });

        // PRUEBA 18: Crear segunda tarea
        runTest("TaskManager / crear segunda tarea", () -> {

            CreateTaskResponse response =
                    callCreateTask(
                            user,
                            "Grabar video demostrativo",
                            requestId2
                    );

            printCreateTaskResponse(response);

            taskIds[1] = response.getTask().getId();

            return response.getIsSuccess()
                    && !taskIds[1].isEmpty()
                    && !taskIds[1].equals(taskIds[0])
                    && response.getTask().getUser().equals(user)
                    && response.getTask().getTitle()
                            .equals("Grabar video demostrativo")
                    && !response.getTask().getCompleted();
        });

        // PRUEBA 19: Listar las dos tareas
        runTest("TaskManager / listar tareas", () -> {

            ListTasksResponse response =
                    callListTasks(user);

            if (!response.getIsSuccess()) {
                System.out.println(response.getError());
                return false;
            }

            printTasks(response.getTasksList());

            return response.getTasksCount() == 2
                    && response.getTasksList().stream()
                    .anyMatch(t -> t.getId().equals(taskIds[0]))
                    && response.getTasksList().stream()
                    .anyMatch(t -> t.getId().equals(taskIds[1]));
        });

        // PRUEBA 20: Repetir una solicitud de creacion
        runTest("TaskManager / evitar duplicados", () -> {

            CreateTaskResponse response =
                    callCreateTask(
                            user,
                            "Preparar informe final",
                            requestId1
                    );

            printCreateTaskResponse(response);

            ListTasksResponse listed =
                    callListTasks(user);

            System.out.println(
                    "Total despues del reintento: "
                    + listed.getTasksCount()
            );

            return response.getIsSuccess()
                    && response.getTask().getId()
                    .equals(taskIds[0])
                    && listed.getIsSuccess()
                    && listed.getTasksCount() == 2;
        });

        // PRUEBA 21: Completar una tarea
        runTest("TaskManager / completar tarea", () -> {

            CompleteTaskResponse response =
                    callCompleteTask(user, taskIds[0]);

            printCompleteTaskResponse(response);

            return response.getIsSuccess()
                    && response.getTask().getCompleted()
                    && response.getTask().getId()
                            .equals(taskIds[0]);
        });

        // PRUEBA 22: Verificar cambio de estado
        runTest("TaskManager / verificar estado", () -> {

            ListTasksResponse response =
                    callListTasks(user);

            if (!response.getIsSuccess()) {
                System.out.println(response.getError());
                return false;
            }

            printTasks(response.getTasksList());

            return response.getTasksCount() == 2

                    && response.getTasksList()
                    .stream()
                    .anyMatch(t ->
                            t.getId().equals(taskIds[0])
                            && t.getCompleted())

                    && response.getTasksList()
                    .stream()
                    .anyMatch(t ->
                            t.getId().equals(taskIds[1])
                            && !t.getCompleted());
        });

        // PRUEBA 23: Completar nuevamente la misma tarea
        runTest("TaskManager / finalizacion idempotente", () -> {

            CompleteTaskResponse response =
                    callCompleteTask(user, taskIds[0]);

            printCompleteTaskResponse(response);

            return response.getIsSuccess()
                    && response.getTask().getCompleted()
                    && response.getTask().getId()
                            .equals(taskIds[0]);
        });

        // PRUEBA 24: Rechazar titulo vacio
        runTest("TaskManager / titulo vacio", () -> {

            CreateTaskResponse response =
                    callCreateTask(
                            user,
                            "",
                            UUID.randomUUID().toString()
                    );

            System.out.println(
                    "Respuesta esperada: " + response.getError()
            );

            return !response.getIsSuccess()
                    && !response.getError().isBlank();
        });

        // PRUEBA 25: Completar tarea inexistente
        runTest("TaskManager / tarea inexistente", () -> {

            CompleteTaskResponse response =
                    callCompleteTask(
                            user,
                            UUID.randomUUID().toString()
                    );

            System.out.println(
                    "Respuesta esperada: " + response.getError()
            );

            return !response.getIsSuccess()
                    && !response.getError().isBlank();
        });

        // PRUEBA 26: Separacion de tareas por usuario
        runTest("TaskManager / filtrar por usuario", () -> {

            ListTasksResponse response =
                    callListTasks("Otro_" + id);

            System.out.println(
                    "Tareas de otro usuario: "
                    + response.getTasksCount()
            );

            return response.getIsSuccess()
                    && response.getTasksCount() == 0;
        });

        // --------------------------------------------------
        // RESUMEN FINAL
        // --------------------------------------------------

        header("RESULTADO DE PRUEBAS AUTOMATICAS");

        System.out.println(
                "Total ejecutadas: " + (passed + failed)
        );

        System.out.println(
                "Pruebas aprobadas: " + passed
        );

        System.out.println(
                "Pruebas fallidas: " + failed
        );

        if (failed == 0) {

            System.out.println(
                    "\nTODAS LAS PRUEBAS FUERON EXITOSAS."
            );

        } else {

            System.out.println(
                    "\nEXISTEN PRUEBAS PENDIENTES DE CORREGIR."
            );
        }

        return failed == 0;
    }

    // ==================================================
    // METODO PRINCIPAL
    // ==================================================

    public static void main(String[] args) throws Exception {

        if (args.length != 6 && args.length != 7) {

            System.out.println(
                    "Argumentos esperados: "
                    + "<host> <port> <regHost> <regPort> "
                    + "<message> <regOn> [auto]"
            );

            return;
        }

        String host = args[0];
        String regHost = args[2];

        int port;
        int regPort;

        try {

            port = Integer.parseInt(args[1]);
            regPort = Integer.parseInt(args[3]);

            if (port < 1 || port > 65535
                    || regPort < 1 || regPort > 65535) {

                System.out.println("Puerto no valido.");
                return;
            }

        } catch (NumberFormatException e) {

            System.out.println(
                    "Los puertos deben ser numeros enteros."
            );

            return;
        }

        boolean auto = args.length == 7
                && args[6].equals("1");

        boolean regOn =
                Boolean.parseBoolean(args[5]) && !auto;

        String target = host + ":" + port;

        ManagedChannel channel =
                ManagedChannelBuilder.forTarget(target)
                        .usePlaintext()
                        .build();

        ManagedChannel regChannel =
                ManagedChannelBuilder.forTarget(
                                regHost + ":" + regPort)
                        .usePlaintext()
                        .build();

        boolean success = true;

        try {

            EchoClient client =
                    new EchoClient(channel, regChannel);

            client.header(
                    "SISTEMA DISTRIBUIDO DE GESTION DE TAREAS"
            );

            System.out.println(
                    "Autor: Jhonnatan Salazar"
            );

            System.out.println(
                    "Servidor: " + target
            );

            System.out.println(
                    "Registry: "
                    + (regOn ? "Activado" : "Desactivado")
            );

            System.out.println(
                    "Modo: "
                    + (auto ? "Automatico" : "Interactivo")
            );

            if (auto) {

                success = client.runAutomaticTests();

            } else {

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(System.in)
                );

                if (regOn) {

                  DistributedClient distributedClient =
                        new DistributedClient(regChannel);

                distributedClient.showMenu(reader);

        } else {

                client.showMainMenu(reader, false);
        }
            }

        } finally {

            channel.shutdownNow();
            regChannel.shutdownNow();

            channel.awaitTermination(
                    5, TimeUnit.SECONDS
            );

            regChannel.awaitTermination(
                    5, TimeUnit.SECONDS
            );
        }

        if (!success) {
            System.exit(1);
        }
    }
}
