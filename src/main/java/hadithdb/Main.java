package hadithdb;

import java.util.logging.Level;
import java.util.logging.Logger;

import hadithdb.bll.BLLFacade;
import hadithdb.dal.AbstractDAOFactory;
import hadithdb.dal.DALFacade;
import hadithdb.dal.DBConnection;
import hadithdb.exception.ConfigurationException;
import hadithdb.exception.DataAccessException;
import hadithdb.pl.ErrorHandler;
import hadithdb.pl.MainWindow;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class Main extends Application {
    private static final Logger logger = Logger.getLogger(Main.class.getName());

    @Override
    public void start(Stage stage) {
        Thread.setDefaultUncaughtExceptionHandler(Main::reportUnexpectedError);
        Thread.currentThread().setUncaughtExceptionHandler(Main::reportUnexpectedError);
        try {
            DBConnection.initializeSchema();
            DALFacade data = new DALFacade(AbstractDAOFactory.getInstance());
            BLLFacade business = new BLLFacade(data);
            MainWindow window = new MainWindow(stage, business);
            window.showCollections();
        } catch (DataAccessException | ConfigurationException error) {
            logger.log(Level.SEVERE, "Startup failed", error);
            ErrorHandler.showError(null, "Startup error / آغاز میں خرابی", error.getMessage());
            Platform.exit();
        }
    }

    private static void reportUnexpectedError(Thread thread, Throwable error) {
        logger.log(Level.SEVERE, thread.getName(), error);
        String message = "Something went wrong. The application is still running."
                + "\nکچھ غلط ہو گیا۔ ایپلیکیشن بدستور چل رہی ہے۔";
        Runnable show = () -> ErrorHandler.showError(null, "Error / خرابی", message);
        if (Platform.isFxApplicationThread()) {
            show.run();
        } else {
            Platform.runLater(show);
        }
    }
}
