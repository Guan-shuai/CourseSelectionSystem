package com.university.course;

import com.university.course.dao.PersistenceException;
import com.university.course.db.DatabaseManager;
import com.university.course.service.AccountService;
import com.university.course.service.CourseCatalogService;
import com.university.course.service.EnrollmentService;
import com.university.course.view.AppFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MainApp {
    private static final Logger LOG = Logger.getLogger(MainApp.class.getName());

    private MainApp() {
    }

    public static void main(String[] args) {
        Path path = Path.of(System.getProperty("course.db", "data/courseDB")).toAbsolutePath().normalize();
        try {
            Files.createDirectories(path.getParent());
            System.setProperty("derby.stream.error.file", path.getParent().resolve("derby.log").toString());
            var database = new DatabaseManager("jdbc:derby:" + path);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> closeDatabase(database), "derby-shutdown"));
            SwingUtilities.invokeLater(() -> show(database));
        } catch (IOException | PersistenceException exception) {
            startupError(exception);
        }
    }

    private static void show(DatabaseManager database) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException exception) {
            LOG.log(Level.FINE, "Using the default Swing appearance", exception);
        }
        try {
            new AppFrame(new AccountService(database), new CourseCatalogService(database),
                    new EnrollmentService(database)).setVisible(true);
        } catch (PersistenceException exception) {
            startupError(exception);
        }
    }

    private static void closeDatabase(DatabaseManager database) {
        try {
            database.close();
        } catch (PersistenceException exception) {
            LOG.log(Level.WARNING, "Derby shutdown failed", exception);
        }
    }

    private static void startupError(Exception exception) {
        LOG.log(Level.SEVERE, "Course Selection System could not start", exception);
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(null,
                    "Could not open the course database. Close other copies of the app and check that the data folder is writable.",
                    "Course Selection System", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        });
    }
}
