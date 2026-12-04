
package com.example.swing;

import com.example.gameround.DailyGameSession;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.ResultRepository;
import java.time.Clock;
import java.util.UUID;
import com.example.gameround.SequentialRoundImagePreloader;
import com.example.mapillary_API.MapillaryServiceImplementation;
import com.example.maps.MapServiceImplementation;
import com.example.score.ScoreService;
import com.example.score.ScoreServiceFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;

public class Game_Screen {

    private static final int TOTAL_ROUNDS = 5;
    private static final int ROUND_TIME_SECONDS = 120;
    private JButton leaveButton;
    private boolean retrySave;
    private boolean saving;

    private static final long INITIAL_RETRY_DELAY_MS = 1000;
    private static final long MAX_RETRY_DELAY_MS = 15000;

    private static final String IMAGE_CARD = "IMAGE";
    private static final String MAP_CARD = "MAP";
    private static final String FINAL_CARD = "FINAL";

    public JFrame frame;
    private final JPanel gamePanel = new JPanel(new BorderLayout());
    private boolean closed;

    private JLabel imageLabel;
    private JLabel scoreLabel;
    private JLabel roundLabel;
    private JLabel finalScoreLabel;

    private JPanel topPanel;
    private JPanel screenPanel;

    private CardLayout cardLayout;

    private JButton confirmButton;
    private JButton changeButton;

    private JComboBox<String> mapDropdown;

    private boolean showingMap;
    private boolean roundFinished;
    private boolean waitingForNextRound;
    private boolean initialImageLoadFailed;

    private int roundNumber = 1;

    private double currentScore;
    private double totalScore;

    private BufferedImage loadedImage;
    private double[] imageLocation;

    /*
     * Successfully downloaded future round images.
     * Accessed only on the Swing Event Dispatch Thread.
     */
    private final Map<Integer, RoundData> prefetchedRounds =
            new HashMap<>();

    /*
     * Completed preload results are handed from the background
     * worker to the EDT using this thread-safe queue.
     */
    private final ConcurrentLinkedQueue<PreloadResult>
            pendingPreloadResults =
            new ConcurrentLinkedQueue<>();

    private SwingWorker<RoundData, Void> initialImageWorker;

    private SwingWorker<Void, PreloadResult> preloadWorker;

    private final List<Integer> roundScores =
            new ArrayList<>();

    private final MapillaryServiceImplementation mapillaryService =
            new MapillaryServiceImplementation();

    private final MapServiceImplementation mapService =
            new MapServiceImplementation();

    private final ScoreService scoreService =
            ScoreServiceFactory.getScoreService();

    private final DailyGameSession session;
    private final ResultRepository resultRepository;

    public Game_Screen() {
        this(new DailyGameSession(UUID.randomUUID(), Clock.systemUTC()), null);
    }

    public Game_Screen(DailyGameSession session, ResultRepository resultRepository) {
        this.session = session;
        this.resultRepository = resultRepository;
    }

    private final Timer_in_Swing gameTimer =
            new Timer_in_Swing(ROUND_TIME_SECONDS);

    /*
     * Centralized retry policy.
     *
     * Retry the assigned image without changing the daily target.
     */
    private final SequentialRoundImagePreloader<RoundData>
            roundImagePreloader =
            new SequentialRoundImagePreloader<>(
                    this::searchForRoundData,
                    Thread::sleep,

                    (round, batch, error, delay) -> {

                        System.err.println(
                                "Round " + round
                                        + " | Failed batch " + batch
                                        + " | Retrying in " + delay + " ms"
                                        + " | Reason: "
                                        + error.getMessage()
                        );
                    },

                    INITIAL_RETRY_DELAY_MS,
                    MAX_RETRY_DELAY_MS
            );


    // ==================================================
    // INITIALIZE
    // ==================================================

    public void initialize() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::initialize);
            return;
        }

        frame = new JFrame("GeoChallenge : CSC207 UofT");

        frame.setDefaultCloseOperation(
                JFrame.EXIT_ON_CLOSE
        );

        frame.setSize(1100, 750);

        frame.setMinimumSize(
                new Dimension(850, 600)
        );

        frame.setLayout(
                new BorderLayout()
        );

        frame.setContentPane(createPanel(frame::dispose));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /** Builds a fresh five-round challenge on the Swing event thread. */
    public JPanel createPanel(Runnable returnHome) {
        gamePanel.setPreferredSize(new Dimension(1000, 680));
        mapService.loadMap();

        mapService.enableUserMarker();

        buildTopPanel();
        buildCenterPanel();
        buildBottomPanel(returnHome);
        loadFirstRound();
        return gamePanel;
    }

    public void close() {
        closed = true;
        gameTimer.stop();
        if (initialImageWorker != null) initialImageWorker.cancel(true);
        if (preloadWorker != null) preloadWorker.cancel(true);
    }


    // ==================================================
    // TOP PANEL
    // LEFT: MAP DROPDOWN
    // CENTER: ROUND NUMBER
    // RIGHT: TIMER
    // ==================================================

    private void buildTopPanel() {

        topPanel = new JPanel(
                new BorderLayout()
        );

        topPanel.setBorder(
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        );

        topPanel.setPreferredSize(
                new Dimension(1000, 52)
        );

        mapDropdown = new JComboBox<>(
                new String[]{
                        "Virtual Earth",
                        "Hybrid",
                        "Satellite"
                }
        );

        mapDropdown.setVisible(false);

        mapDropdown.addActionListener(event -> {

            String selected =
                    (String) mapDropdown.getSelectedItem();

            if (selected != null) {
                mapService.setMapType(selected);
            }
        });

        JPanel leftSlot = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT,
                        0,
                        0
                )
        );

        leftSlot.setPreferredSize(
                new Dimension(180, 32)
        );

        leftSlot.add(mapDropdown);

        roundLabel = new JLabel(
                "ROUND 1 / " + TOTAL_ROUNDS,
                SwingConstants.CENTER
        );

        roundLabel.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        19
                )
        );

        gameTimer.createTimerLabel();

        gameTimer.setTimeUpAction(
                this::finishRoundFromTimer
        );

        JPanel rightSlot = new JPanel(
                new FlowLayout(
                        FlowLayout.RIGHT,
                        0,
                        0
                )
        );

        rightSlot.setPreferredSize(
                new Dimension(180, 32)
        );

        rightSlot.add(
                gameTimer.getTimerLabel()
        );

        topPanel.add(leftSlot, BorderLayout.WEST);
        topPanel.add(roundLabel, BorderLayout.CENTER);
        topPanel.add(rightSlot, BorderLayout.EAST);

        gamePanel.add(
                topPanel,
                BorderLayout.NORTH
        );
    }

    private void setMapDropdownVisible(boolean visible) {

        if (mapDropdown == null) {
            return;
        }

        mapDropdown.setVisible(visible);

        topPanel.revalidate();
        topPanel.repaint();
    }


    // ==================================================
    // CENTER PANEL
    // ==================================================

    private void buildCenterPanel() {

        cardLayout = new CardLayout();

        screenPanel = new JPanel(cardLayout);

        // IMAGE SCREEN

        imageLabel = new JLabel(
                "Finding a Mapillary image...",
                SwingConstants.CENTER
        );

        imageLabel.setForeground(Color.WHITE);

        imageLabel.setFont(
                new Font(
                        "Arial",
                        Font.PLAIN,
                        22
                )
        );

        JPanel imagePanel = new JPanel(
                new BorderLayout()
        );

        imagePanel.setBackground(Color.BLACK);

        imagePanel.add(
                imageLabel,
                BorderLayout.CENTER
        );

        imagePanel.addComponentListener(
                new java.awt.event.ComponentAdapter() {

                    @Override
                    public void componentResized(
                            java.awt.event.ComponentEvent event) {

                        if (loadedImage != null) {

                            imageLabel.setIcon(
                                    scaleImage(loadedImage)
                            );
                        }
                    }
                }
        );

        // FINAL SCREEN

        JPanel finalPanel = new JPanel(
                new GridBagLayout()
        );

        finalScoreLabel = new JLabel();

        finalScoreLabel.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        26
                )
        );

        finalPanel.add(finalScoreLabel);

        screenPanel.add(
                imagePanel,
                IMAGE_CARD
        );

        screenPanel.add(
                mapService.getMapPanel(),
                MAP_CARD
        );

        screenPanel.add(
                finalPanel,
                FINAL_CARD
        );

        gamePanel.add(
                screenPanel,
                BorderLayout.CENTER
        );
    }


    // ==================================================
    // BOTTOM PANEL
    // ==================================================

    private void buildBottomPanel(Runnable returnHome) {

        JPanel bottomPanel = new JPanel(
                new BorderLayout()
        );

        bottomPanel.setBorder(
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
        );

        scoreLabel = new JLabel(
                "Round 1: 0 | Total: 0"
        );

        scoreLabel.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        15
                )
        );

        changeButton = new JButton("Show Map");
        changeButton.setFocusable(false);

        changeButton.addActionListener(
                event -> toggleMapAndImage()
        );

        confirmButton = new JButton("Confirm");

        confirmButton.setEnabled(false);
        confirmButton.setFocusable(false);

        confirmButton.addActionListener(event -> {

            if (retrySave) {
                saveCompletedGame();
            } else if (initialImageLoadFailed) {

                loadFirstRound();

            } else if (roundFinished) {

                nextRound();

            } else {

                finishRound();
            }
        });

        JPanel leftPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT)
        );

        JPanel centerPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER)
        );

        JPanel rightPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        leftPanel.add(scoreLabel);
        centerPanel.add(changeButton);
        rightPanel.add(confirmButton);
        leaveButton = new JButton("Return home");
        leaveButton.addActionListener(event -> {
            close();
            returnHome.run();
        });
        rightPanel.add(leaveButton);

        bottomPanel.add(leftPanel, BorderLayout.WEST);
        bottomPanel.add(centerPanel, BorderLayout.CENTER);
        bottomPanel.add(rightPanel, BorderLayout.EAST);

        gamePanel.add(
                bottomPanel,
                BorderLayout.SOUTH
        );
    }


    // ==================================================
    // Fetch the same image on every attempt, including after transient failures.
    private RoundData searchForRoundData(int targetRound) throws Exception {
        BufferedImage image = mapillaryService.getImage(session.target(targetRound));
        double[] location = mapillaryService.getImageLocation();
        if (image == null || !isValidCoordinate(location)) {
            throw new java.io.IOException("Daily target unavailable for round " + targetRound);
        }
        return new RoundData(image, location);
    }

    private boolean isValidCoordinate(double[] coordinate) {

        if (coordinate == null || coordinate.length < 2) {
            return false;
        }

        double latitude = coordinate[0];
        double longitude = coordinate[1];

        return Double.isFinite(latitude)
                && Double.isFinite(longitude)
                && latitude >= -90.0
                && latitude <= 90.0
                && longitude >= -180.0
                && longitude <= 180.0;
    }


    // ==================================================
    // LOAD FIRST ROUND
    // ==================================================

    private void loadFirstRound() {

        if (initialImageWorker != null) {
            return;
        }

        initialImageLoadFailed = false;

        setMapDropdownVisible(false);

        confirmButton.setEnabled(false);
        confirmButton.setText("Loading Image...");

        imageLabel.setIcon(null);
        imageLabel.setText("Finding a Mapillary image...");

        SwingWorker<RoundData, Void> worker =
                new SwingWorker<RoundData, Void>() {

                    @Override
                    protected RoundData doInBackground()
                            throws Exception {

                        return roundImagePreloader.loadRoundUntilSuccess(
                                1,
                                this::isCancelled
                        );
                    }

                    @Override
                    protected void done() {
                        if (closed) return;

                        if (initialImageWorker == this) {
                            initialImageWorker = null;
                        }

                        try {

                            RoundData firstRound = get();

                            roundNumber = 1;

                            activateRound(firstRound, false);

                            // Only begin future round generation
                            // after round 1 is successfully downloaded.
                            preloadAllRemainingRounds();

                        } catch (InterruptedException exception) {

                            Thread.currentThread().interrupt();

                            showInitialLoadFailure(exception);

                        } catch (ExecutionException exception) {

                            showInitialLoadFailure(
                                    exception.getCause() == null
                                            ? exception
                                            : exception.getCause()
                            );

                        } catch (CancellationException exception) {

                            showInitialLoadFailure(exception);
                        }
                    }
                };

        initialImageWorker = worker;

        worker.execute();
    }

    private void showInitialLoadFailure(Throwable error) {

        initialImageLoadFailed = true;

        imageLabel.setIcon(null);

        imageLabel.setText(
                "Image search interrupted. Click retry."
        );

        confirmButton.setText("Retry Image Search");

        confirmButton.setEnabled(true);

        if (error != null) {
            error.printStackTrace();
        }
    }


    // ==================================================
    // PRELOAD ALL REMAINING ROUNDS
    //
    // Round 2 must succeed before round 3 starts.
    // Round 3 must succeed before round 4 starts.
    // Round 4 must succeed before round 5 starts.
    //
    // Each completed round is cached immediately.
    // ==================================================

    private void preloadAllRemainingRounds() {

        if (preloadWorker != null
                || roundNumber >= TOTAL_ROUNDS) {

            return;
        }

        List<Integer> roundsToLoad = new ArrayList<>();

        for (
                int targetRound = roundNumber + 1;
                targetRound <= TOTAL_ROUNDS;
                targetRound++
        ) {

            if (!prefetchedRounds.containsKey(targetRound)) {
                roundsToLoad.add(targetRound);
            }
        }

        if (roundsToLoad.isEmpty()) {
            return;
        }

        SwingWorker<Void, PreloadResult> worker =
                new SwingWorker<Void, PreloadResult>() {

                    @Override
                    protected Void doInBackground()
                            throws Exception {

                        roundImagePreloader.preloadSequentially(
                                roundsToLoad,
                                this::isCancelled,

                                (targetRound, data) -> {

                                    PreloadResult result =
                                            new PreloadResult(
                                                    targetRound,
                                                    data
                                            );

                                    /*
                                     * Add to the thread-safe queue first.
                                     * This ensures done() can also drain
                                     * the result if process() is delayed.
                                     */
                                    pendingPreloadResults.add(result);

                                    publish(result);
                                }
                        );

                        return null;
                    }

                    @Override
                    protected void process(
                            List<PreloadResult> publishedResults) {

                        /*
                         * The queue is the source of truth.
                         * process() and done() both drain it.
                         * A result cannot be consumed twice.
                         */
                        if (closed) return;
                        drainPendingPreloadResults();
                    }

                    @Override
                    protected void done() {
                        if (closed) return;

                        if (preloadWorker == this) {
                            preloadWorker = null;
                        }

                        // Process any results still waiting in the queue.
                        drainPendingPreloadResults();

                        boolean interrupted = false;

                        try {

                            get();

                        } catch (InterruptedException exception) {

                            Thread.currentThread().interrupt();

                            interrupted = true;

                        } catch (ExecutionException exception) {

                            Throwable cause = exception.getCause();

                            System.err.println(
                                    "Preloading worker stopped: "
                                            + (cause == null
                                            ? exception.getMessage()
                                            : cause.getMessage())
                            );

                        } catch (CancellationException exception) {

                            System.err.println(
                                    "Preloading worker was cancelled."
                            );
                        }

                        if (waitingForNextRound) {

                            RoundData next =
                                    prefetchedRounds.remove(roundNumber + 1);

                            if (next != null) {

                                waitingForNextRound = false;

                                activateNextRound(next);

                            } else if (!interrupted) {

                                /*
                                 * The next round is still missing.
                                 * Retry the remaining sequence.
                                 */
                                confirmButton.setText(
                                        "Loading Next Round..."
                                );

                                confirmButton.setEnabled(false);

                                preloadAllRemainingRounds();

                            } else {

                                waitingForNextRound = false;

                                confirmButton.setText(
                                        "Retry Next Round"
                                );

                                confirmButton.setEnabled(true);
                            }

                        } else if (!interrupted
                                && roundNumber < TOTAL_ROUNDS) {

                            // Resume any missing future rounds.
                            preloadAllRemainingRounds();
                        }
                    }
                };

        preloadWorker = worker;

        worker.execute();
    }


    // ==================================================
    // HANDLE COMPLETED PRELOAD RESULTS
    // ==================================================

    private void drainPendingPreloadResults() {

        PreloadResult result;

        while ((result = pendingPreloadResults.poll()) != null) {

            acceptPreloadResult(result);
        }
    }

    private void acceptPreloadResult(PreloadResult result) {

        if (result.roundNumber <= roundNumber
                || result.roundNumber > TOTAL_ROUNDS) {

            return;
        }

        prefetchedRounds.put(
                result.roundNumber,
                result.data
        );

        System.out.println(
                "Round " + result.roundNumber
                        + " image downloaded and cached."
        );

        // Activate immediately if the player is waiting for it.
        if (waitingForNextRound
                && result.roundNumber == roundNumber + 1) {

            RoundData next =
                    prefetchedRounds.remove(result.roundNumber);

            waitingForNextRound = false;

            activateNextRound(next);
        }
    }


    // ==================================================
    // ACTIVATE ROUND
    // ==================================================

    private void activateRound(
            RoundData data,
            boolean resetMap) {

        if (resetMap) {
            mapService.resetMarkers();
        }

        mapService.setUserMarkerEnabled(true);

        roundFinished = false;

        waitingForNextRound = false;

        initialImageLoadFailed = false;

        currentScore = 0.0;

        imageLocation = data.imageLocation.clone();

        loadedImage = data.image;

        roundLabel.setText(
                "ROUND " + roundNumber + " / " + TOTAL_ROUNDS
        );

        updateScoreLabel();

        imageLabel.setText("");

        imageLabel.setIcon(
                scaleImage(loadedImage)
        );

        showingMap = false;

        cardLayout.show(
                screenPanel,
                IMAGE_CARD
        );

        setMapDropdownVisible(false);

        changeButton.setText("Show Map");

        changeButton.setEnabled(true);

        confirmButton.setText("Confirm");

        confirmButton.setEnabled(true);

        gameTimer.reset(ROUND_TIME_SECONDS);

        gameTimer.start();
    }

    private void activateNextRound(RoundData data) {

        if (roundNumber >= TOTAL_ROUNDS || data == null) {
            return;
        }

        roundNumber++;

        prefetchedRounds.remove(roundNumber);

        activateRound(data, true);

        /*
         * Do not start another preload worker here.
         * The existing sequential worker continues with
         * the following round, or done() restarts it.
         */
    }


    // ==================================================
    // MAP / IMAGE TOGGLE
    // ==================================================

    private void toggleMapAndImage() {

        if (roundFinished || initialImageLoadFailed) {
            return;
        }

        if (showingMap) {

            showingMap = false;

            cardLayout.show(
                    screenPanel,
                    IMAGE_CARD
            );

            setMapDropdownVisible(false);

            changeButton.setText("Show Map");

        } else {

            showingMap = true;

            cardLayout.show(
                    screenPanel,
                    MAP_CARD
            );

            setMapDropdownVisible(true);

            changeButton.setText("Show Image");
        }
    }


    // ==================================================
    // FINISH ROUND
    // ==================================================

    private void finishRound() {

        if (roundFinished || !gameTimer.isRunning()) {
            return;
        }

        roundFinished = true;

        gameTimer.stop();

        calculateScoreAndShowResult();
    }

    private void finishRoundFromTimer() {

        if (roundFinished) {
            return;
        }

        roundFinished = true;

        calculateScoreAndShowResult();
    }


    // ==================================================
    // SCORE AND RESULT
    // ==================================================

    private void calculateScoreAndShowResult() {

        mapService.setUserMarkerEnabled(false);

        // Always read the latest marker placed by the player.
        double[] latestUserMarker =
                mapService.getUserMarker();

        currentScore = 0.0;

        if (latestUserMarker != null
                && imageLocation != null) {

            currentScore = scoreService.getScore(
                    latestUserMarker,
                    imageLocation
            );
        }

        if (imageLocation != null) {

            mapService.showCorrectLocation(
                    imageLocation[0],
                    imageLocation[1]
            );
        }

        session.record(roundNumber, latestUserMarker, imageLocation, (int) currentScore);
        totalScore += currentScore;

        roundScores.add(
                (int) Math.round(currentScore)
        );

        updateScoreLabel();

        showingMap = true;

        cardLayout.show(
                screenPanel,
                MAP_CARD
        );

        setMapDropdownVisible(true);

        changeButton.setText("Show Image");

        changeButton.setEnabled(false);

        confirmButton.setText(
                roundNumber < TOTAL_ROUNDS
                        ? "Next Round"
                        : "View Final Results"
        );

        confirmButton.setEnabled(true);
        if (roundNumber == TOTAL_ROUNDS && resultRepository != null) {
            saveCompletedGame();
        }
    }

    private void saveCompletedGame() {
        if (saving) return;
        saving = true;
        retrySave = false;
        confirmButton.setEnabled(false);
        leaveButton.setEnabled(false);
        confirmButton.setText("Saving score…");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                session.save(resultRepository);
                return null;
            }

            @Override
            protected void done() {
                saving = false;
                leaveButton.setEnabled(true);
                confirmButton.setEnabled(true);
                try {
                    get();
                    confirmButton.setText("View Final Results");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    saveFailed();
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof IllegalStateException) {
                        confirmButton.setText("View Final Results");
                        JOptionPane.showMessageDialog(gamePanel, "Today's score was already recorded.");
                    } else {
                        saveFailed();
                    }
                }
            }
        }.execute();
    }

    private void saveFailed() {
        retrySave = true;
        confirmButton.setText("Retry save");
        scoreLabel.setText("Score could not be saved. Retry before leaving.");
    }

    private void updateScoreLabel() {

        scoreLabel.setText(
                "Round " + roundNumber + ": "
                        + (int) Math.round(currentScore)
                        + " | Total: "
                        + (int) Math.round(totalScore)
        );
    }


    // ==================================================
    // NEXT ROUND
    // ==================================================

    private void nextRound() {

        if (!roundFinished) {
            return;
        }

        if (roundNumber >= TOTAL_ROUNDS) {

            showFinalResults();

            return;
        }

        int nextRoundNumber = roundNumber + 1;

        RoundData cached =
                prefetchedRounds.remove(nextRoundNumber);

        if (cached != null) {

            activateNextRound(cached);

            return;
        }

        waitingForNextRound = true;

        confirmButton.setText(
                "Loading Next Round..."
        );

        confirmButton.setEnabled(false);

        if (preloadWorker == null) {
            preloadAllRemainingRounds();
        }
    }


    // ==================================================
    // FINAL RESULTS
    // ==================================================

    private void showFinalResults() {

        gameTimer.stop();

        // The timer is hidden on the final results screen.
        gameTimer.getTimerLabel().setVisible(false);

        mapService.setUserMarkerEnabled(false);

        StringBuilder html = new StringBuilder(
                "<html><center><h1>GAME COMPLETE</h1>"
        );

        for (int i = 0; i < roundScores.size(); i++) {

            html.append("Round ")
                    .append(i + 1)
                    .append(": ")
                    .append(roundScores.get(i))
                    .append("<br>");
        }

        html.append("<br><h2>Final Score: ")
                .append((int) Math.round(totalScore))
                .append(" / ")
                .append(TOTAL_ROUNDS * 5000)
                .append("</h2></center></html>");

        finalScoreLabel.setText(
                html.toString()
        );

        roundLabel.setText("GAME COMPLETE");

        confirmButton.setEnabled(false);

        changeButton.setEnabled(false);

        mapDropdown.setEnabled(false);

        setMapDropdownVisible(false);

        cardLayout.show(
                screenPanel,
                FINAL_CARD
        );
    }


    // ==================================================
    // IMAGE SCALING
    // ==================================================

    private ImageIcon scaleImage(BufferedImage image) {

        if (image == null) {
            return null;
        }

        int panelWidth = imageLabel.getWidth();

        int panelHeight = imageLabel.getHeight();

        if (panelWidth <= 0 || panelHeight <= 0) {
            return new ImageIcon(image);
        }

        double scale = Math.min(
                (double) panelWidth / image.getWidth(),
                (double) panelHeight / image.getHeight()
        );

        int width = Math.max(
                1,
                (int) (image.getWidth() * scale)
        );

        int height = Math.max(
                1,
                (int) (image.getHeight() * scale)
        );

        Image scaledImage = image.getScaledInstance(
                width,
                height,
                Image.SCALE_SMOOTH
        );

        return new ImageIcon(scaledImage);
    }


    // ==================================================
    // GETTERS
    // ==================================================

    public double[] getUserMarker() {
        return mapService.getUserMarker();
    }

    public double[] getImageLocation() {

        if (imageLocation == null) {
            return null;
        }

        return new double[]{
                imageLocation[0],
                imageLocation[1]
        };
    }

    public double getScore() {
        return currentScore;
    }

    public double getTotalScore() {
        return totalScore;
    }


    // ==================================================
    // ROUND DATA
    // ==================================================

    private static class RoundData {

        private final BufferedImage image;
        private final double[] imageLocation;

        private RoundData(
                BufferedImage image,
                double[] imageLocation) {

            if (image == null) {
                throw new IllegalArgumentException(
                        "Round image cannot be null."
                );
            }

            if (imageLocation == null
                    || imageLocation.length < 2) {

                throw new IllegalArgumentException(
                        "Invalid image coordinates."
                );
            }

            this.image = image;

            this.imageLocation = new double[]{
                    imageLocation[0],
                    imageLocation[1]
            };
        }
    }


    // ==================================================
    // PRELOAD RESULT
    // ==================================================

    private static class PreloadResult {

        private final int roundNumber;
        private final RoundData data;

        private PreloadResult(
                int roundNumber,
                RoundData data) {

            this.roundNumber = roundNumber;
            this.data = data;
        }
    }
}
