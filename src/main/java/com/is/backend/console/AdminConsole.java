package com.is.backend.console;

import com.is.backend.domains.entities.ActivityEntity;
import com.is.backend.domains.entities.ActivityType;
import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.repositories.ActivityRepository;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.services.components.ConnectedClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

@Component
public class AdminConsole {

    private static final int MAX_LINES = 50;
    private static final int MAX_LINE_LENGTH = 200;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final ConnectedClients connectedClients;
    private final ActivityRepository activityRepository;
    private final CompetitionRepository competitionRepository;
    private final Path historyDir;
    private final Instant startedAt = Instant.now();

    public AdminConsole(ConnectedClients connectedClients,
                        ActivityRepository activityRepository,
                        CompetitionRepository competitionRepository,
                        @Value("${app.history-dir:history}") String historyDir) {
        this.connectedClients = connectedClients;
        this.activityRepository = activityRepository;
        this.competitionRepository = competitionRepository;
        this.historyDir = Path.of(historyDir);
    }

    // The console reads on its own thread, so it never blocks the server
    public void start() {
        var thread = new Thread(this::readCommands, "admin-console");
        thread.setDaemon(true);
        thread.start();
    }

    private void readCommands() {
        System.out.println("Admin console is ready. Type help to see the commands.");

        var scanner = new Scanner(System.in);

        while (scanner.hasNextLine()) {
            execute(scanner.nextLine());
        }
    }

    public void execute(String line) {
        if (line.isBlank()) {
            return;
        }

        String[] words = line.trim().split("\\s+");

        // A wrong command must not stop the console
        try {
            switch (words[0].toLowerCase(Locale.ROOT)) {
                case "status" -> showStatus();
                case "clients" -> showClients();
                case "kick" -> kick(words);
                case "connections" -> showHistory(ActivityType.CONNECT, words);
                case "disconnections" -> showHistory(ActivityType.DISCONNECT, words);
                case "requests" -> showRequests(words);
                case "stop" -> stop();
                default -> showHelp();
            }
        } catch (DateTimeParseException e) {
            System.out.println("Wrong moment. Use 14:30 for today or 2026-12-30T14:30");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (Exception e) {
            System.out.println("The command failed: " + e);
        }
    }

    private void showHelp() {
        System.out.println("""
                status                                   server state
                clients                                  connected clients
                kick <id>                                disconnect a client
                connections <from> <to> [file]           connection history
                disconnections <from> <to> [file]        disconnection history
                requests <email> <from> <to> [file]      requests of a client, with responses
                stop                                     stop the server
                A moment is 14:30 for today or 2026-12-30T14:30""");
    }

    private void showStatus() {
        var uptime = Duration.between(startedAt, Instant.now());

        System.out.println("Running since " + FORMAT.format(startedAt)
                + " (" + uptime.toHours() + "h " + uptime.toMinutesPart() + "m)");
        System.out.println("Connected clients: " + connectedClients.getAll().size());
        System.out.println("Competitions in progress: "
                + competitionRepository.countByStatus(CompetitionStatus.IN_PROGRESS));
        System.out.println("Competitions waiting: "
                + competitionRepository.countByStatus(CompetitionStatus.WAITING));
    }

    private void showClients() {
        var clients = connectedClients.getAll();

        System.out.println("Connected clients: " + clients.size());

        for (var client : clients) {
            System.out.println(client.id() + "  " + client.email()
                    + "  since " + FORMAT.format(client.connectedAt()));
        }
    }

    private void kick(String[] words) {
        checkLength(words, 2, 2, "kick <id>");

        var client = connectedClients.getAll().stream()
                .filter(c -> c.id().toString().equals(words[1]))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("There is no client with id " + words[1]));

        // SessionListener removes the client and saves the disconnection
        client.session().invalidate();

        System.out.println("Disconnected " + client.email());
    }

    private void showHistory(ActivityType type, String[] words) throws IOException {
        checkLength(words, 3, 4, words[0] + " <from> <to> [file]");

        var activities = activityRepository.findAllByTypeAndMomentBetweenOrderByMomentAscIdAsc(
                type, parseMoment(words[1]), parseMoment(words[2]));

        print(activities, words.length == 4 ? words[3] : null);
    }

    private void showRequests(String[] words) throws IOException {
        checkLength(words, 4, 5, "requests <email> <from> <to> [file]");

        var activities = activityRepository.findAllByTypeAndUserEmailAndMomentBetweenOrderByMomentAscIdAsc(
                ActivityType.REQUEST, words[1].toLowerCase(Locale.ROOT),
                parseMoment(words[2]), parseMoment(words[3]));

        print(activities, words.length == 5 ? words[4] : null);
    }

    private void stop() {
        System.out.println("Stopping the server");
        System.exit(0);
    }

    // The screen shows only the last lines, the file gets all of them
    private void print(List<ActivityEntity> activities, String fileName) throws IOException {
        var lines = activities.stream().map(this::toLine).toList();

        if (fileName != null) {
            saveToFile(lines, fileName);
            return;
        }

        lines.stream()
                .skip(Math.max(0, lines.size() - MAX_LINES))
                .map(l -> l.length() <= MAX_LINE_LENGTH ? l : l.substring(0, MAX_LINE_LENGTH) + "...")
                .forEach(System.out::println);

        System.out.println("Total: " + lines.size()
                + (lines.size() > MAX_LINES ? ", only the last " + MAX_LINES + " are shown" : ""));
    }

    private void saveToFile(List<String> lines, String fileName) throws IOException {
        // Only the name is used, so the file always stays in the history folder
        var file = historyDir.resolve(Path.of(fileName).getFileName()).toAbsolutePath();

        Files.createDirectories(historyDir);

        try {
            Files.write(file, lines, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException e) {
            throw new IllegalArgumentException("The file already exists, choose another name: " + file);
        }

        System.out.println("Saved " + lines.size() + " lines in " + file);
    }

    private String toLine(ActivityEntity activity) {
        var line = FORMAT.format(activity.getMoment()) + "  " + activity.getUserEmail();

        if (activity.getType() != ActivityType.REQUEST) {
            return line + "  " + activity.getType();
        }

        return line + "  " + activity.getMethod() + " " + activity.getPath() + "  " + activity.getStatus()
                + (activity.getResponse() == null ? "" : "  " + activity.getResponse());
    }

    private Instant parseMoment(String text) {
        var moment = text.contains("T")
                ? LocalDateTime.parse(text)
                : LocalDate.now().atTime(LocalTime.parse(text));

        return moment.atZone(ZoneId.systemDefault()).toInstant();
    }

    private void checkLength(String[] words, int min, int max, String usage) {
        if (words.length < min || words.length > max) {
            throw new IllegalArgumentException("Usage: " + usage);
        }
    }
}
