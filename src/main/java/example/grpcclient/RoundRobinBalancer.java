
package example.grpcclient;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Balanceador de carga Round-Robin.
 * Sistema SDGT.
 * Autor: Jhonnatan Salazar
 */
public class RoundRobinBalancer {

    // Contador independiente para cada servicio RPC
    private final Map<String, AtomicInteger> counters =
            new ConcurrentHashMap<>();

    public <T> T select(
            String serviceName,
            List<T> nodes) {

        if (nodes == null || nodes.isEmpty()) {

            throw new IllegalArgumentException(
                    "No existen nodos disponibles."
            );
        }

        AtomicInteger counter =
                counters.computeIfAbsent(
                        serviceName,
                        key -> new AtomicInteger(0)
                );

        int index = Math.floorMod(
                counter.getAndIncrement(),
                nodes.size()
        );

        return nodes.get(index);
    }
}
