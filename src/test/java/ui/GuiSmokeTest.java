package ui;

import database.DatabaseInitializer;
import model.Student;
import model.User;
import service.AuthenticationService;
import service.StudentService;
import ui.panels.BookPanel;
import ui.panels.DashboardPanel;
import ui.panels.FinePanel;
import ui.panels.HistoryPanel;
import ui.panels.IssueBookPanel;
import ui.panels.ReturnBookPanel;
import ui.panels.ReportsPanel;
import ui.panels.StudentPanel;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import org.junit.jupiter.api.Test;

public class GuiSmokeTest {
    @Test
    void mainScreensAndPanelsCanBeConstructed() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(),
                "Swing construction test requires a graphical session.");
        DatabaseInitializer.initialize();

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                UITheme.configure();
                LoginFrame login = new LoginFrame();
                assertNotNull(login);

                SplashScreen splash = new SplashScreen();
                assertNotNull(splash);

                User admin = new AuthenticationService()
                        .authenticate("admin", "admin123");
                AdminDashboard adminDashboard = new AdminDashboard(admin);
                assertNotNull(adminDashboard);

                Student student = new StudentService().findByUserId(
                        new AuthenticationService()
                                .authenticate("student", "student123")
                                .getId());
                assertNotNull(student);
                StudentDashboard studentDashboard =
                        new StudentDashboard(
                                new AuthenticationService()
                                        .authenticate("student", "student123"),
                                student);
                assertNotNull(studentDashboard);

                assertNotNull(new DashboardPanel());
                assertNotNull(new BookPanel());
                assertNotNull(new StudentPanel());
                assertNotNull(new IssueBookPanel());
                assertNotNull(new ReturnBookPanel());
                assertNotNull(new HistoryPanel());
                assertNotNull(new FinePanel());
                assertNotNull(new ReportsPanel());

                login.dispose();
                splash.dispose();
                adminDashboard.dispose();
                studentDashboard.dispose();
            } catch (Exception | AssertionError ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(
                    "Swing screen construction failed.",
                    failure.get());
        }
    }
}
