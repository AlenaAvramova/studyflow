package com.studyflow.controller;

import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.List;
import com.studyflow.service.StudySessionService;
import com.studyflow.service.StudySessionService.StudySession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import com.studyflow.util.Constants;
import com.studyflow.util.SessionStatus;

/**
 * REST controller responsible for handling
 * study session requests.
 */
@RestController
@RequestMapping("/api/sessions")
public class StudySessionController {

    private final StudySessionService sessionService;

    /**
     * Initializes the controller with the study session service.
     *
     * @param sessionService service responsible for session operations
     */
    public StudySessionController(StudySessionService sessionService) {
        this.sessionService = sessionService;
    }

    /**
     * Creates a new study session after validating the request.
     *
     * @param request contains the subject and planned duration
     * @return the newly created study session
     * @throws ResponseStatusException if validation or creation fails
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudySession createSession(@RequestBody CreateSessionRequest request) {
        try {
            if (request.subject() == null || request.subject().isBlank()
                    || request.durationMinutes() < Constants.MIN_DURATION_MINUTES
                    || request.durationMinutes() > Constants.MAX_DURATION_MINUTES) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Subject is required and duration must be between "
                                + Constants.MIN_DURATION_MINUTES + " and "
                                + Constants.MAX_DURATION_MINUTES + " minutes."
                );
            }

            return sessionService.create(
                    request.subject(), request.durationMinutes());

        } catch (ResponseStatusException e) {
            throw e;

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to create study session.", e);
        }
    }

    /**
     * Represents the data required to create a session.
     *
     * @param subject the subject being studied
     * @param durationMinutes the planned duration in minutes
     */
    public record CreateSessionRequest(
            String subject, int durationMinutes
    ) {}

    /**
     * Returns an example study session for demonstration.
     *
     * @return a map containing sample session information
     */
    @GetMapping("/demo")
    public Map<String, Object> getDemoSession() {
        return Map.of(
                "id", 1,
                "subject", "Java",
                "durationMinutes", 50,
                "status", SessionStatus.ACTIVE.name()
        );
    }

    /**
     * Returns basic information about the backend application.
     *
     * @return a map containing application information
     */
    @GetMapping("/status")
    public Map<String, String> getStatus() {
        return Map.of(
                "application", "StudyFlow",
                "backend", "Spring Boot",
                "status", "RUNNING"
        );
    }

    /**
     * Retrieves all stored study sessions.
     *
     * @return a list of study sessions
     * @throws ResponseStatusException if retrieval fails
     */
    @GetMapping
    public List<StudySession> listSessions() {
        try {
            return sessionService.list();

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to retrieve study sessions.", e);
        }
    }
    /**
     * Retrieves all currently active study sessions.
     *
     * @return a list of active sessions
     * @throws ResponseStatusException if retrieval fails
     */
    @GetMapping("/active")
    public List<StudySession> getActiveSessions() {
        try {
            return sessionService.findActiveSessions();

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to retrieve active sessions.", e);
        }
    }
    /**
     * Retrieves a specific study session by its ID.
     *
     * @param id the unique session identifier
     * @return the requested study session
     * @throws ResponseStatusException if not found or retrieval fails
     */
    @GetMapping("/{id}")
    public StudySession getSession(@PathVariable("id") UUID id) {
        try {
            StudySession session = sessionService.findById(id);

            if (session == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Session not found.");
            }

            return session;

        } catch (ResponseStatusException e) {
            throw e;

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to retrieve study session.", e);
        }
    }
    /**
     * Starts a previously created study session.
     *
     * @param id the unique session identifier
     * @return the activated study session
     * @throws ResponseStatusException if the session cannot be started
     */
    @PostMapping("/{id}/start")
    public StudySession startSession(@PathVariable("id") UUID id) {
        try {
            StudySession session = sessionService.start(id);

            if (session == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Session not found.");
            }

            return session;

        } catch (ResponseStatusException e) {
            throw e;

        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Session cannot be started.", e);

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to start study session.", e);
        }
    }
    /**
     * Pauses an active study session.
     *
     * @param id the unique session identifier
     * @return the paused session
     */
    @PostMapping("/{id}/pause")
    public StudySession pauseSession(@PathVariable("id") UUID id) {
        try {
            StudySession session = sessionService.pause(id);

            if (session == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Session not found.");
            }

            return session;

        } catch (ResponseStatusException e) {
            throw e;
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Session cannot be paused.", e);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to pause session.", e);
        }
    }

    /**
     * Starts a break during an active study session.
     *
     * @param id the unique session identifier
     * @return the updated session
     */
    @PostMapping("/{id}/break")
    public StudySession breakSession(@PathVariable("id") UUID id) {
        try {
            StudySession session = sessionService.takeBreak(id);

            if (session == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Session not found.");
            }

            return session;

        } catch (ResponseStatusException e) {
            throw e;
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Break cannot be started.", e);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to start break.", e);
        }
    }

    /**
     * Resumes a paused session or a session on break.
     *
     * @param id the unique session identifier
     * @return the resumed session
     */
    @PostMapping("/{id}/resume")
    public StudySession resumeSession(@PathVariable("id") UUID id) {
        try {
            StudySession session = sessionService.resume(id);

            if (session == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Session not found.");
            }

            return session;

        } catch (ResponseStatusException e) {
            throw e;
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Session cannot be resumed.", e);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to resume session.", e);
        }
    }
    /**
     * Finishes or stops an existing study session.
     *
     * @param id the unique session identifier
     * @param request contains the requested finish action
     * @return the updated study session
     * @throws ResponseStatusException if the action is invalid,
     * the session is not found, or the operation fails
     */
    @PutMapping("/{id}")
    public StudySession finishSession(
            @PathVariable("id") UUID id,
            @RequestBody FinishSessionRequest request) {

        try {
            String status;

            if ("COMPLETE".equals(request.action())) {
                status = SessionStatus.COMPLETED.name();

            } else if ("STOP".equals(request.action())) {
                status = SessionStatus.STOPPED.name();

            } else {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Action must be COMPLETE or STOP.");
            }

            StudySession session = sessionService.finish(id, status);

            if (session == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Session not found.");
            }

            return session;

        } catch (ResponseStatusException e) {
            throw e;

        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Session cannot be finished in its current state.", e);

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to finish study session.", e);
        }
    }
    /**
     * Deletes an existing study session.
     *
     * @param id the unique session identifier
     * @throws ResponseStatusException if the session is not found
     * or deletion fails
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSession(@PathVariable("id") UUID id) {
        try {
            if (!sessionService.delete(id)) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Session not found.");
            }

        } catch (ResponseStatusException e) {
            throw e;

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to delete study session.", e);
        }
    }

    /**
     * Represents the action requested when finishing a session.
     *
     * @param action either COMPLETE or STOP
     */
    public record FinishSessionRequest(String action) {}
}