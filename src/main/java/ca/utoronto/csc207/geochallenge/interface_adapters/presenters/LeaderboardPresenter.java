package ca.utoronto.csc207.geochallenge.interface_adapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LeaderboardViewModel.LeaderboardRow;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LeaderboardViewModel.RoundDetail;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.GetLeaderboardOutputBoundary;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.GetLeaderboardOutputData;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.LeaderboardScope;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Formats leaderboard output data into display-ready rows for {@link LeaderboardViewModel}. */
public final class LeaderboardPresenter implements GetLeaderboardOutputBoundary {
    private static final ZoneId CHALLENGE_ZONE = ZoneId.of("America/Toronto");
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US).withZone(CHALLENGE_ZONE);

    private final LeaderboardViewModel viewModel;

    public LeaderboardPresenter(LeaderboardViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "View model is required.");
    }

    @Override
    public void prepareSuccessView(GetLeaderboardOutputData outputData) {
        Objects.requireNonNull(outputData, "Output data is required.");

        viewModel.setScope(outputData.getScope());
        viewModel.setChallengeDate(outputData.getChallengeDate());
        viewModel.setErrorMessage("");

        UUID currentUserId = outputData.getCurrentUserId();
        List<LeaderboardEntry> entries = outputData.getEntries();

        if (entries.isEmpty()) {
            viewModel.setRows(Collections.emptyList());
            viewModel.setEmptyMessage(emptyMessageFor(outputData.getScope()));
        }
        else {
            List<LeaderboardRow> rows = new ArrayList<>(entries.size());
            for (LeaderboardEntry entry : entries) {
                rows.add(toRow(entry, currentUserId));
            }
            viewModel.setRows(rows);
            viewModel.setEmptyMessage("");
        }

        viewModel.fireStateChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setRows(Collections.emptyList());
        viewModel.setEmptyMessage("");
        viewModel.setErrorMessage(errorMessage == null || errorMessage.trim().isEmpty()
                ? "Could not load leaderboard."
                : errorMessage);
        viewModel.fireStateChanged();
    }

    private static LeaderboardRow toRow(LeaderboardEntry entry, UUID currentUserId) {
        List<RoundResult> roundResults = entry.getRoundResults();
        List<Integer> roundScores = new ArrayList<>(roundResults.size());
        List<RoundDetail> roundDetails = new ArrayList<>(roundResults.size());

        for (RoundResult rr : roundResults) {
            roundScores.add(rr.getScore());
            roundDetails.add(new RoundDetail(
                    rr.getRoundNumber(),
                    rr.getLocationId(),
                    rr.getGuess() == null ? "No guess" : String.format(Locale.US, "%.1f km", rr.getDistanceKm()),
                    rr.getScore()));
        }

        boolean isCurrent = currentUserId != null && currentUserId.equals(entry.getUserId());
        String formattedTime = TIME_FORMATTER.format(entry.getCompletedAt());

        return new LeaderboardRow(
                entry.getRank(),
                entry.getUserId(),
                entry.getUsername(),
                entry.getDisplayName(),
                isCurrent,
                entry.getTotalScore(),
                formattedTime,
                roundScores,
                roundDetails);
    }

    private static String emptyMessageFor(LeaderboardScope scope) {
        return scope == LeaderboardScope.FRIENDS
                ? "No friends have completed today's challenge yet."
                : "No players have completed today's challenge yet.";
    }
}
