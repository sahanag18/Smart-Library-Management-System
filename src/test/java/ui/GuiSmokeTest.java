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
import javax.swing.JButton;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
                JButton returnNavigation = findButton(
                        adminDashboard, "Return a Book");
                assertNotNull(returnNavigation);
                returnNavigation.doClick();
                ReturnBookPanel returnPanel =
                        findComponent(adminDashboard, ReturnBookPanel.class);
                assertNotNull(returnPanel);
                assertTrue(returnPanel.isVisible());
                assertNotNull(findButton(returnPanel, "Return Selected Book"));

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

    private static JButton findButton(Container parent, String text) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton button
                    && text.equals(button.getText())) {
                return button;
            }
            if (component instanceof Container container) {
                JButton found = findButton(container, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static <T extends Component> T findComponent(
            Container parent, Class<T> componentType) {
        for (Component component : parent.getComponents()) {
            if (componentType.isInstance(component)) {
                return componentType.cast(component);
            }
            if (component instanceof Container container) {
                T found = findComponent(container, componentType);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
