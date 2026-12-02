package com.example.hotelbooking.ui;

import com.example.hotelbooking.domain.exception.DomainException;
import com.example.hotelbooking.domain.exception.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns application failures into short, human messages for reception staff.
 * SQL text, file paths and stack traces never reach the screen.
 */
public final class UiErrorMapper {

    private static final Logger LOG = LoggerFactory.getLogger(UiErrorMapper.class);

    public String messageFor(Throwable failure) {
        if (failure == null) {
            return "Something went wrong. Please try again.";
        }
        if (failure instanceof PersistenceException persistenceFailure) {
            LOG.error("Database operation failed.", persistenceFailure);
            return "The hotel database is unavailable right now. Please try again in a moment.";
        }
        if (failure instanceof DomainException domainFailure) {
            LOG.info("Request rejected: {}", domainFailure.getMessage());
            return domainFailure.getMessage();
        }
        LOG.error("Unexpected failure in the reception workspace.", failure);
        return "Something went wrong. Please try again; details were written to the log.";
    }
}
