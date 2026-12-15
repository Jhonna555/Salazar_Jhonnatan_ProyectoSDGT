
package example.grpcclient;

import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;

import service.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class RockPaperScissorsImpl
        extends RockPaperScissorsGrpc.RockPaperScissorsImplBase {

    // Estadisticas individuales de cada jugador
    private static class PlayerStats {
        int wins = 0;
        int lost = 0;
    }

    // Almacenamiento de jugadores en memoria
    private final Map<String, PlayerStats> players =
            new HashMap<>();

    // Opciones validas del juego
    private static final PlayReq.Played[] OPTIONS = {
        PlayReq.Played.ROCK,
        PlayReq.Played.PAPER,
        PlayReq.Played.SCISSORS
    };

    // Operacion RPC: jugar
    @Override
    public synchronized void play(
            PlayReq request,
            StreamObserver<PlayRes> responseObserver) {

        String name = request.getName().trim();

        PlayReq.Played playerMove = request.getPlay();

        // Validar el nombre
        if (name.isEmpty()) {
            responseObserver.onNext(
                PlayRes.newBuilder()
                    .setIsSuccess(false)
                    .setError("El nombre no puede estar vacio.")
                    .build()
            );

            responseObserver.onCompleted();
            return;
        }

        // Validar la jugada
        if (playerMove == PlayReq.Played.UNRECOGNIZED) {
            responseObserver.onNext(
                PlayRes.newBuilder()
                    .setIsSuccess(false)
                    .setError("Jugada no valida.")
                    .build()
            );

            responseObserver.onCompleted();
            return;
        }

        // Jugada aleatoria del servidor
        PlayReq.Played computerMove = OPTIONS[
            ThreadLocalRandom.current().nextInt(OPTIONS.length)
        ];

        // Obtener o crear las estadisticas
        PlayerStats stats = players.computeIfAbsent(
            name,
            key -> new PlayerStats()
        );

        boolean draw = playerMove == computerMove;

        boolean win =
            (playerMove == PlayReq.Played.ROCK
                && computerMove == PlayReq.Played.SCISSORS)
            ||
            (playerMove == PlayReq.Played.PAPER
                && computerMove == PlayReq.Played.ROCK)
            ||
            (playerMove == PlayReq.Played.SCISSORS
                && computerMove == PlayReq.Played.PAPER);

        String result;

        if (draw) {
            result = "EMPATE";
        } else if (win) {
            stats.wins++;
            result = "GANASTE";
        } else {
            stats.lost++;
            result = "PERDISTE";
        }

        String message =
            "Jugador: " + name
            + " | Tu jugada: " + translate(playerMove)
            + " | Servidor: " + translate(computerMove)
            + " | Resultado: " + result;

        // Registro de actividad en el servidor
        System.out.println("[RPS] " + message);

        // Construir respuesta gRPC
        PlayRes response = PlayRes.newBuilder()
                .setIsSuccess(true)
                .setWin(win)
                .setMessage(message)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    // Operacion RPC: consultar clasificacion
    @Override
    public synchronized void leaderboard(
            Empty request,
            StreamObserver<LeaderboardRes> responseObserver) {

        List<Map.Entry<String, PlayerStats>> ranking =
                new ArrayList<>(players.entrySet());

        // Ordenar por victorias, derrotas y nombre
        ranking.sort(
            Comparator
                .<Map.Entry<String, PlayerStats>>
                    comparingInt(entry -> entry.getValue().wins)
                .reversed()
                .thenComparingInt(entry -> entry.getValue().lost)
                .thenComparing(Map.Entry::getKey)
        );

        LeaderboardRes.Builder response =
                LeaderboardRes.newBuilder()
                    .setIsSuccess(true);

        int rank = 1;

        for (Map.Entry<String, PlayerStats> entry : ranking) {

            LeaderboardEntry player =
                LeaderboardEntry.newBuilder()
                    .setName(entry.getKey())
                    .setRank(rank++)
                    .setWins(entry.getValue().wins)
                    .setLost(entry.getValue().lost)
                    .build();

            response.addLeaderboard(player);
        }

        System.out.println(
            "[RPS] Clasificacion consultada. Jugadores: "
            + ranking.size()
        );

        responseObserver.onNext(response.build());
        responseObserver.onCompleted();
    }

    // Traduccion de las opciones al espanol
    private String translate(PlayReq.Played move) {

        return switch (move) {
            case ROCK -> "PIEDRA";
            case PAPER -> "PAPEL";
            case SCISSORS -> "TIJERA";
            default -> "DESCONOCIDO";
        };
    }
}
