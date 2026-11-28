package ru.personal.finance.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.personal.finance.common.User;
import ru.personal.finance.exception.UserFileException;
import ru.personal.finance.proxy.UserProxy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class FinanceFileUtil {

    public static final String JSON_EXTENSION = "%s.json";

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    public static final Path USERS = Path.of("data", "users");

    private static final Pattern UUID_FILE_NAME_PATTERN = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.json");


    public static UserProxy getUser(String login) {
        try {
            Path file = getUserFile(login);
            String userJson = Files.readString(file);
            return new UserProxy(OBJECT_MAPPER.readValue(userJson, User.class));
        } catch (IOException e) {
            throw new UserFileException(e.getMessage());
        }
    }

    public static void updateUserFile(User user) {
        try {
            if (!Files.isDirectory(USERS)) {
                Files.createDirectories(USERS);
            }
            Path file = getUserFile(user.getLogin());
            String userJson = OBJECT_MAPPER.writeValueAsString(user);
            writeFile(file, userJson);
        } catch (IOException e) {
            throw new UserFileException(e.getMessage());
        }
    }

    public static boolean isUserFilePresent(String login) {
        Path file = getUserFile(login);
        return Files.isRegularFile(file);
    }

    public static boolean hasAnyUsers() {
        if (!Files.isDirectory(USERS)) {
            return false;
        }
        try (Stream<Path> entries = Files.list(USERS)) {
            return entries
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .anyMatch(name -> UUID_FILE_NAME_PATTERN.matcher(name).matches());
        } catch (IOException e) {
            throw new UserFileException(e.getMessage());
        }
    }

    private static Path getUserFile(String login) {
        UUID key = UUID.nameUUIDFromBytes(login.getBytes(StandardCharsets.UTF_8));
        return USERS.resolve(JSON_EXTENSION.formatted(key));
    }

    public static boolean isFilePresent(Path file) throws IOException {
        return Files.isRegularFile(file);
    }

    public static void writeFile(Path file, String text) throws IOException {
        Files.writeString(file, text);
    }
}
