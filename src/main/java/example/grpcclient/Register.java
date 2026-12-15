
package example.grpcclient;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import service.RegistryGrpc;
import service.Connection;
import service.RegisterReq;
import service.ServicesListRes;

import java.util.concurrent.TimeUnit;

/**
 * Registra un nodo de servicios gRPC
 * en el servidor Registry.
 */
public class Register extends Thread {

    // Configuracion del Registry
    private final String registryHost;
    private final int registryPort;

    // Configuracion del nodo de servicios
    private final String serviceHost;
    private final int servicePort;

    // Nombre del nodo
    private final String name;

    public Register(
            String registryHost,
            int registryPort,
            String serviceHost,
            int servicePort,
            String name) {

        this.registryHost = registryHost;
        this.registryPort = registryPort;

        this.serviceHost = serviceHost;
        this.servicePort = servicePort;

        this.name = name;
    }

    @Override
    public void run() {

        ManagedChannel channel = null;

        try {

            // Permitir que el nodo inicie sus servicios
            Thread.sleep(1000);

            // Conexion con el Registry
            channel = ManagedChannelBuilder
                    .forAddress(registryHost, registryPort)
                    .usePlaintext()
                    .build();

            RegistryGrpc.RegistryBlockingStub blockingStub =
                    RegistryGrpc.newBlockingStub(channel)
                            .withDeadlineAfter(
                                    5, TimeUnit.SECONDS
                            );

            // Informacion del nodo
            Connection oneConn = Connection.newBuilder()
                    .setProtocol("Grpc")
                    .setUri(serviceHost)
                    .setPort(servicePort)
                    .setDiscoveryPort(servicePort)
                    .setName(name)
                    .build();

            // Solicitud de registro
            RegisterReq request = RegisterReq.newBuilder()
                    .setConnection(oneConn)
                    .build();

            System.out.println(
                    "[REGISTRY] Registrando nodo: " + name
            );

            System.out.println(
                    "[REGISTRY] Direccion: "
                    + serviceHost + ":" + servicePort
            );

            // Enviar solicitud al Registry
            ServicesListRes res =
                    blockingStub.register(request);

            // Mostrar la respuesta del Registry
            System.out.println(
                    "[REGISTRY] Respuesta recibida:"
            );

            System.out.println(res);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.err.println(
                    "[REGISTRY] Registro interrumpido."
            );

        } catch (Exception e) {

            System.err.println(
                    "[REGISTRY] Error de registro: "
                    + e.getMessage()
            );

        } finally {

            // Liberar recursos de comunicacion
            if (channel != null) {
                channel.shutdownNow();
            }
        }
    }
}
