package ca.utoronto.csc207.geochallenge.entities;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A connection or friend request between two players. */
public final class Friendship {
  /** The stored state of the relationship between two players. */
  public enum Status {
    /** The connection is awaiting a response. */
    PENDING,
    /** The players are connected as friends. */
    ACCEPTED,
    /** The connection request was declined. */
    REJECTED;

    /**
     * Reads a stored status, treating missing or unrecognized values as pending.
     *
     * @param value stored status text, which may be null
     * @return the matching status, or {@link Status#PENDING} for missing or unknown text
     */
    public static Status fromString(String value) {
      if (value == null) {
        return PENDING;
      }
      try {
        return Status.valueOf(value.trim().toUpperCase());
      } catch (IllegalArgumentException e) {
        return PENDING;
      }
    }
  }

  private final UUID requesterId;
  private final UUID addresseeId;
  private final Status status;
  private final Instant createdAt;

  /**
   * Creates a directed relationship from the requester to the addressee.
   *
   * @param requesterId ID of the player who initiated the friendship
   * @param addresseeId ID of the player receiving the request
   * @param status stored state of the relationship
   * @param createdAt creation time, or {@code null} to use the current instant
   */
  public Friendship(UUID requesterId, UUID addresseeId, Status status, Instant createdAt) {
    this.requesterId = Objects.requireNonNull(requesterId, "Requester ID is required.");
    this.addresseeId = Objects.requireNonNull(addresseeId, "Addressee ID is required.");
    if (requesterId.equals(addresseeId)) {
      throw new IllegalArgumentException("Requester and addressee cannot be the same user.");
    }
    this.status = Objects.requireNonNull(status, "Friendship status is required.");
    this.createdAt = createdAt != null ? createdAt : Instant.now();
  }

  /**
   * Returns the requester id.
   *
   * @return ID of the player who initiated the friendship
   */
  public UUID getRequesterId() {
    return requesterId;
  }

  /**
   * Returns the addressee id.
   *
   * @return ID of the other participant
   */
  public UUID getAddresseeId() {
    return addresseeId;
  }

  /**
   * Returns the status.
   *
   * @return current friendship status
   */
  public Status getStatus() {
    return status;
  }

  /**
   * Returns the created at.
   *
   * @return instant the relationship was created
   */
  public Instant getCreatedAt() {
    return createdAt;
  }

  /**
   * Returns whether the player is either participant in the relationship.
   *
   * @param userId ID of the player whose data is being accessed
   * @return whether the ID belongs to the requester or addressee
   */
  public boolean involves(UUID userId) {
    return requesterId.equals(userId) || addresseeId.equals(userId);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Friendship)) {
      return false;
    }
    Friendship that = (Friendship) o;
    return requesterId.equals(that.requesterId)
        && addresseeId.equals(that.addresseeId)
        && status == that.status;
  }

  @Override
  public int hashCode() {
    return Objects.hash(requesterId, addresseeId, status);
  }
}
