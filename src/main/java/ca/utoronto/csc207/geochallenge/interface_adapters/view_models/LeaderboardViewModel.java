package ca.utoronto.csc207.geochallenge.interface_adapters.view_models;

import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.LeaderboardScope;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Presentation state for the global and friends leaderboard screen. */
public final class LeaderboardViewModel {
    public static final String LEADERBOARD_STATE_CHANGED = "leaderboardStateChanged";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private LeaderboardScope scope = LeaderboardScope.GLOBAL;
    private LocalDate challengeDate;
    private List<LeaderboardRow> rows = Collections.emptyList();
    private String emptyMessage = "";
    private String errorMessage = "";

    public LeaderboardScope getScope() {
        return scope;
    }

    public void setScope(LeaderboardScope scope) {
        this.scope = scope == null ? LeaderboardScope.GLOBAL : scope;
    }

    public LocalDate getChallengeDate() {
        return challengeDate;
    }

    public void setChallengeDate(LocalDate challengeDate) {
        this.challengeDate = challengeDate;
    }

    public List<LeaderboardRow> getRows() {
        return rows;
    }

    public void setRows(List<LeaderboardRow> rows) {
        this.rows = rows == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(rows));
    }

    public String getEmptyMessage() {
        return emptyMessage;
    }

    public void setEmptyMessage(String emptyMessage) {
        this.emptyMessage = emptyMessage == null ? "" : emptyMessage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage == null ? "" : errorMessage;
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public void fireStateChanged() {
        support.firePropertyChange(LEADERBOARD_STATE_CHANGED, null, this);
    }

    /** Formatted presentation row for a player on the leaderboard, including all 5 round scores. */
    public static final class LeaderboardRow {
        private final int rank;
        private final UUID userId;
        private final String username;
        private final String displayName;
        private final boolean currentUser;
        private final int totalScore;
        private final String completedTime;
        private final List<Integer> roundScores;
        private final List<RoundDetail> roundDetails;

        public LeaderboardRow(int rank, UUID userId, String username, String displayName,
                              boolean currentUser, int totalScore, String completedTime,
                              List<Integer> roundScores, List<RoundDetail> roundDetails) {
            this.rank = rank;
            this.userId = userId;
            this.username = username;
            this.displayName = displayName;
            this.currentUser = currentUser;
            this.totalScore = totalScore;
            this.completedTime = completedTime;
            this.roundScores = Collections.unmodifiableList(new ArrayList<>(roundScores));
            this.roundDetails = Collections.unmodifiableList(new ArrayList<>(roundDetails));
        }

        public int getRank() {
            return rank;
        }

        public UUID getUserId() {
            return userId;
        }

        public String getUsername() {
            return username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isCurrentUser() {
            return currentUser;
        }

        public int getTotalScore() {
            return totalScore;
        }

        public String getCompletedTime() {
            return completedTime;
        }

        public List<Integer> getRoundScores() {
            return roundScores;
        }

        public List<RoundDetail> getRoundDetails() {
            return roundDetails;
        }
    }

    /** Formatted per-round detail for inspecting a leaderboard row. */
    public static final class RoundDetail {
        private final int roundNumber;
        private final String locationId;
        private final String distanceText;
        private final int score;

        public RoundDetail(int roundNumber, String locationId, String distanceText, int score) {
            this.roundNumber = roundNumber;
            this.locationId = locationId;
            this.distanceText = distanceText;
            this.score = score;
        }

        public int getRoundNumber() {
            return roundNumber;
        }

        public String getLocationId() {
            return locationId;
        }

        public String getDistanceText() {
            return distanceText;
        }

        public int getScore() {
            return score;
        }
    }
}
