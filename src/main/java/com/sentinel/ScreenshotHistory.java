package com.sentinel;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Local SQLite storage for screenshots submitted for analysis. */
public final class ScreenshotHistory {
    private static final Path DB = Path.of(System.getProperty("user.home"), ".genuine", "history.sqlite");
    private ScreenshotHistory() {}

    private static Connection connect() throws Exception {
        Files.createDirectories(DB.getParent());
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + DB);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS screenshots (id INTEGER PRIMARY KEY AUTOINCREMENT, saved_at TEXT NOT NULL, image BLOB NOT NULL)");
        }
        return connection;
    }

    public static void save(List<BufferedImage> images) throws Exception {
        try (Connection connection = connect(); PreparedStatement insert = connection.prepareStatement("INSERT INTO screenshots(saved_at,image) VALUES(?,?)")) {
            for (BufferedImage image : images) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ImageIO.write(image, "png", bytes);
                insert.setString(1, Instant.now().toString());
                insert.setBytes(2, bytes.toByteArray());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    public static List<Entry> list() throws Exception {
        List<Entry> entries = new ArrayList<>();
        try (Connection connection = connect(); Statement query = connection.createStatement(); ResultSet rows = query.executeQuery("SELECT id,saved_at,image FROM screenshots ORDER BY id DESC")) {
            while (rows.next()) {
                entries.add(new Entry(rows.getLong(1), rows.getString(2),
                        ImageIO.read(new ByteArrayInputStream(rows.getBytes(3)))));
            }
        }
        return entries;
    }

    public static void delete(long id) throws Exception {
        try (Connection connection = connect(); PreparedStatement delete = connection.prepareStatement("DELETE FROM screenshots WHERE id=?")) {
            delete.setLong(1, id); delete.executeUpdate();
        }
    }

    public record Entry(long id, String savedAt, BufferedImage image) {}
}
