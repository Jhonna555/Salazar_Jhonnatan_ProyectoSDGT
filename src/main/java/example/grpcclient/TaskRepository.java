package example.grpcclient;

import service.Task;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Almacen local; opcionalmente persistente en el nodo de almacenamiento. */
public class TaskRepository {
    private static final int MAGIC = 0x53444754;
    private static final int MAX_RECORD = 8 * 1024 * 1024;
    private record RequestKey(String user, String requestId) {}
    private final Path file;
    private Map<String, Task> tasks = new LinkedHashMap<>();
    private Map<RequestKey, String> requests = new LinkedHashMap<>();

    public TaskRepository() {
        String configured = System.getenv("SDGT_STORAGE_FILE");
        file = configured == null || configured.isBlank() ? null
                : Path.of(configured).toAbsolutePath().normalize();
        if (file != null) {
            load();
            System.out.println("[ALMACEN] Archivo persistente: " + file);
        }
    }

    public synchronized Task createTask(String user, String title, String requestId) {
        RequestKey key = new RequestKey(user, requestId);
        String oldId = requests.get(key);
        if (oldId != null) {
            Task old = tasks.get(oldId);
            if (!old.getTitle().equals(title)) {
                throw new IllegalArgumentException("El identificador de solicitud ya fue utilizado.");
            }
            return old;
        }
        Task task = Task.newBuilder().setId(UUID.randomUUID().toString())
                .setUser(user).setTitle(title).setCompleted(false).build();
        Map<String, Task> nextTasks = new LinkedHashMap<>(tasks);
        Map<RequestKey, String> nextRequests = new LinkedHashMap<>(requests);
        nextTasks.put(task.getId(), task);
        nextRequests.put(key, task.getId());
        commit(nextTasks, nextRequests);
        return task;
    }

    public synchronized List<Task> listTasks(String user) {
        return tasks.values().stream().filter(t -> t.getUser().equals(user)).toList();
    }

    public synchronized Task completeTask(String user, String taskId) {
        Task old = tasks.get(taskId);
        if (old == null || !old.getUser().equals(user)) {
            throw new IllegalArgumentException("La tarea no existe para este usuario.");
        }
        if (old.getCompleted()) return old;
        Task updated = old.toBuilder().setCompleted(true).build();
        Map<String, Task> next = new LinkedHashMap<>(tasks);
        next.put(taskId, updated);
        commit(next, requests);
        return updated;
    }

    // Guardar antes de publicar el nuevo estado en memoria.
    private void commit(Map<String, Task> nextTasks, Map<RequestKey, String> nextRequests) {
        if (file != null) save(nextTasks, nextRequests);
        tasks = nextTasks;
        requests = nextRequests;
    }

    private void save(Map<String, Task> nextTasks, Map<RequestKey, String> nextRequests) {
        Path temp = null;
        try {
            Files.createDirectories(file.getParent());
            temp = Files.createTempFile(file.getParent(), "sdgt-", ".tmp");
            try (FileOutputStream stream = new FileOutputStream(temp.toFile());
                 DataOutputStream out = new DataOutputStream(new BufferedOutputStream(stream))) {
                out.writeInt(MAGIC);
                out.writeInt(nextTasks.size());
                for (Task task : nextTasks.values()) writeBytes(out, task.toByteArray());
                out.writeInt(nextRequests.size());
                for (var entry : nextRequests.entrySet()) {
                    writeString(out, entry.getKey().user());
                    writeString(out, entry.getKey().requestId());
                    writeString(out, entry.getValue());
                }
                out.flush();
                stream.getFD().sync();
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el almacen SDGT", e);
        } finally {
            if (temp != null) {
                try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
            }
        }
    }

    private void load() {
        if (Files.notExists(file)) return;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) throw new IOException("Formato SDGT invalido");
            int taskCount = readCount(in);
            for (int i = 0; i < taskCount; i++) {
                Task task = Task.parseFrom(readBytes(in));
                tasks.put(task.getId(), task);
            }
            int requestCount = readCount(in);
            for (int i = 0; i < requestCount; i++) {
                RequestKey key = new RequestKey(readString(in), readString(in));
                String id = readString(in);
                if (!tasks.containsKey(id)) throw new IOException("Solicitud sin tarea asociada");
                requests.put(key, id);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el almacen SDGT", e);
        }
    }

    private static int readCount(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > 1_000_000) throw new IOException("Cantidad de registros invalida");
        return n;
    }
    private static void writeBytes(DataOutputStream out, byte[] bytes) throws IOException {
        if (bytes.length > MAX_RECORD) throw new IOException("Registro demasiado grande");
        out.writeInt(bytes.length);
        out.write(bytes);
    }
    private static byte[] readBytes(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX_RECORD) throw new IOException("Tamano de registro invalido");
        byte[] data = new byte[n];
        in.readFully(data);
        return data;
    }
    private static void writeString(DataOutputStream out, String value) throws IOException {
        writeBytes(out, value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    private static String readString(DataInputStream in) throws IOException {
        return new String(readBytes(in), java.nio.charset.StandardCharsets.UTF_8);
    }
}