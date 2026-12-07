package com.studyflow.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.studyflow.util.SessionStatus;

/**
 * Manages the creation, retrieval, updating
 * and deletion of study sessions.
 * Currently stores sessions in application memory.
 */
@Service
public class StudySessionService {

    private final Map<UUID, StudySession> sessions =
            new ConcurrentHashMap<>();

    /**
     * Creates and stores a new study session.
     *
     * @param subject the subject being studied
     * @param durationMinutes the planned duration in minutes
     * @return the newly created study session
     * @throws IllegalStateException if creation fails
     */
    public StudySession create(String subject, int durationMinutes) {
        try {
            StudySession session = new StudySession(
                    UUID.randomUUID(),
                    subject.trim(),
                    durationMinutes,
                    SessionStatus.CREATED.name()
            );

            sessions.put(session.id(), session);
            return session;

        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "Unable to create study session.", e);
        }
    }
    /**
     * Starts a previously created study session.
     *
     * @param id the unique session identifier
     * @return the activated session, or null if not found
     * @throws IllegalStateException if the session cannot be started
     */
    public StudySession start(UUID id) {
        try {
            return sessions.computeIfPresent(id, (key, session) -> {

                if (!SessionStatus.CREATED.name().equals(session.status())) {
                    throw new IllegalStateException(
                            "Only created sessions can be started.");
                }

                return new StudySession(
                        key,
                        session.subject(),
                        session.durationMinutes(),
                        SessionStatus.ACTIVE.name()
                );
            });
        } catch (RuntimeException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
    /**
     * Pauses an active study session.
     *
     * @param id the unique session identifier
     * @return the paused session, or null if not found
     */
    public StudySession pause(UUID id) {
        return changeStatus(id, SessionStatus.ACTIVE,
                SessionStatus.PAUSED);
    }

    /**
     * Starts a break during an active session.
     *
     * @param id the unique session identifier
     * @return the updated session, or null if not found
     */
    public StudySession takeBreak(UUID id) {
        return changeStatus(id, SessionStatus.ACTIVE,
                SessionStatus.ON_BREAK);
    }

    /**
     * Resumes a paused session or a session on break.
     *
     * @param id the unique session identifier
     * @return the resumed session, or null if not found
     */
    public StudySession resume(UUID id) {
        return changeStatus(id, SessionStatus.PAUSED,
                SessionStatus.ACTIVE, SessionStatus.ON_BREAK);
    }

    /**
     * Changes a session's status after validating its current state.
     *
     * @param id the unique session identifier
     * @param expected the expected current status
     * @param target the new status
     * @param alternatives additional allowed current statuses
     * @return the updated session, or null if not found
     * @throws IllegalStateException if the transition fails
     */
    private StudySession changeStatus(
            UUID id,
            SessionStatus expected,
            SessionStatus target,
            SessionStatus... alternatives) {

        try {
            return sessions.computeIfPresent(id, (key, session) -> {

                boolean allowed = expected.name().equals(session.status());

                for (SessionStatus alternative : alternatives) {
                    if (alternative.name().equals(session.status())) {
                        allowed = true;
                    }
                }

                if (!allowed) {
                    throw new IllegalStateException(
                            "Invalid session status transition.");
                }

                return new StudySession(
                        key,
                        session.subject(),
                        session.durationMinutes(),
                        target.name()
                );
            });
        } catch (IllegalStateException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new RuntimeException(
                    "Unable to update session status.", e);
        }
    }
    /**
     * Retrieves a study session by its unique ID.
     *
     * @param id the unique session identifier
     * @return the study session, or null if not found
     * @throws IllegalStateException if retrieval fails
     */
    public StudySession findById(UUID id) {
        try {
            return sessions.get(id);
        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "Unable to retrieve study session.", e);
        }
    }

    /**
     * Retrieves all stored study sessions.
     *
     * @return an unmodifiable list of study sessions
     * @throws IllegalStateException if retrieval fails
     */
    public List<StudySession> list() {
        try {
            return List.copyOf(sessions.values());
        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "Unable to list study sessions.", e);
        }
    }
    /**
     * Retrieves sessions that are currently active.
     *
     * @return a list of active study sessions
     * @throws IllegalStateException if retrieval fails
     */
    public List<StudySession> findActiveSessions() {
        try {
            return sessions.values().stream()
                    .filter(session ->
                            SessionStatus.ACTIVE.name()
                                    .equals(session.status()))
                    .toList();

        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "Unable to retrieve active sessions.", e);
        }
    }
    /**
     * Completes or stops an ongoing study session.
     *
     * @param id the unique session identifier
     * @param status the requested final status
     * @return the updated session, or null if not found
     * @throws IllegalStateException if the transition is invalid
     */
    public StudySession finish(UUID id, String status) {

        SessionStatus target = SessionStatus.valueOf(status);

        if (target != SessionStatus.COMPLETED
                && target != SessionStatus.STOPPED) {
            throw new IllegalStateException(
                    "Invalid final session status.");
        }

        return changeStatus(
                id,
                SessionStatus.ACTIVE,
                target,
                SessionStatus.PAUSED,
                SessionStatus.ON_BREAK
        );
    }

    /**
     * Deletes a study session by its unique ID.
     *
     * @param id the unique session identifier
     * @return true if deleted, false if not found
     * @throws IllegalStateException if deletion fails
     */
    public boolean delete(UUID id) {
        try {
            return sessions.remove(id) != null;
        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "Unable to delete study session.", e);
        }
    }

    /**
     * Represents a study session and its information.
     *
     * @param id the unique session identifier
     * @param subject the subject being studied
     * @param durationMinutes the planned duration in minutes
     * @param status the current session status
     */
    public record StudySession(
            UUID id, String subject, int durationMinutes, String status
    ) {}
}