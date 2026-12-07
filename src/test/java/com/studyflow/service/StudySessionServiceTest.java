package com.studyflow.service;

import com.studyflow.util.SessionStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the functionality of StudySessionService.
 */
class StudySessionServiceTest {

    /**
     * Verifies session creation and retrieval by ID.
     */
    @Test
    void createsSessionAndFindsItById() {
        StudySessionService service = new StudySessionService();

        var created = service.create("Java", 25);

        assertNotNull(created.id());
        assertEquals(SessionStatus.CREATED.name(), created.status());
        assertEquals(25, created.durationMinutes());
        assertEquals(created, service.findById(created.id()));
    }

    /**
     * Verifies that a deleted session cannot be retrieved.
     */
    @Test
    void deletedSessionCanNoLongerBeFound() {
        StudySessionService service = new StudySessionService();
        var created = service.create("Java", 25);

        service.delete(created.id());

        assertNull(service.findById(created.id()));
    }
    /**
     * Verifies that a created session can be started.
     */
    @Test
    void startsCreatedSession() {
        StudySessionService service = new StudySessionService();
        var session = service.create("Java", 25);

        var started = service.start(session.id());

        assertEquals(SessionStatus.ACTIVE.name(), started.status());
    }

    /**
     * Verifies pause, break and resume operations.
     */
    @Test
    void pausesAndResumesSession() {
        StudySessionService service = new StudySessionService();
        var session = service.create("Java", 25);

        service.start(session.id());

        assertEquals(SessionStatus.PAUSED.name(),
                service.pause(session.id()).status());

        assertEquals(SessionStatus.ACTIVE.name(),
                service.resume(session.id()).status());

        assertEquals(SessionStatus.ON_BREAK.name(),
                service.takeBreak(session.id()).status());

        assertEquals(SessionStatus.ACTIVE.name(),
                service.resume(session.id()).status());
    }

    /**
     * Verifies that a completed session cannot be restarted.
     */
    @Test
    void preventsRestartingCompletedSession() {
        StudySessionService service = new StudySessionService();
        var session = service.create("Java", 25);

        service.start(session.id());
        service.finish(session.id(), SessionStatus.COMPLETED.name());

        assertThrows(IllegalStateException.class,
                () -> service.start(session.id()));
    }

    /**
     * Verifies that only active sessions are returned.
     */
    @Test
    void findsOnlyActiveSessions() {
        StudySessionService service = new StudySessionService();

        var first = service.create("Java", 25);
        service.create("Python", 40);

        service.start(first.id());

        assertEquals(1, service.findActiveSessions().size());

        assertEquals(first.id(),
                service.findActiveSessions().get(0).id());
    }
}