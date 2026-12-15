
package example.grpcclient;

import io.grpc.stub.StreamObserver;

import service.*;

import java.util.Stack;

/**
 * Implementacion del servicio gRPC de chistes.
 *
 * Operaciones:
 * - getJoke: obtener chistes.
 * - setJoke: agregar un nuevo chiste.
 */
class JokeImpl extends JokeGrpc.JokeImplBase {

    private final Stack<String> jokes = new Stack<>();

    // Constructor
    public JokeImpl() {

        super();

        jokes.add(
            "How do you get a squirrel to like you? Act like a nut."
        );

        jokes.add(
            "I don't trust stairs. They're always up to something."
        );

        jokes.add(
            "What do you call someone with no body and no nose? Nobody knows."
        );

        jokes.add(
            "Did you hear the rumor about butter? Well, I'm not going to spread it!"
        );
    }

    // Obtener chistes
    @Override
    public synchronized void getJoke(
            JokeReq req,
            StreamObserver<JokeRes> responseObserver) {

        System.out.println(
                "Received from client: " + req.getNumber()
        );

        JokeRes.Builder response = JokeRes.newBuilder();

        for (int i = 0; i < req.getNumber(); i++) {

            if (!jokes.empty()) {

                response.addJoke(jokes.pop());

            } else {

                response.addJoke("I am out of jokes...");
                break;
            }
        }

        JokeRes resp = response.build();

        responseObserver.onNext(resp);
        responseObserver.onCompleted();
    }

    // Agregar un nuevo chiste
    @Override
    public synchronized void setJoke(
            JokeSetReq req,
            StreamObserver<JokeSetRes> responseObserver) {

        System.out.println(
                "Received from client: " + req.getJoke()
        );

        jokes.add(req.getJoke());

        JokeSetRes resp = JokeSetRes.newBuilder()
                .setOk(true)
                .build();

        responseObserver.onNext(resp);
        responseObserver.onCompleted();
    }
}
