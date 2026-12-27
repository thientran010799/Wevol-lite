package com.wevol.trip.dto;

/** Allowed trip stop place types. Must stay in sync with frontend/src/constants/stopTypes.js. */
public final class TripStopTypes {

    public static final String PATTERN = "^(living|moving|food|shopping|other)$";
    public static final String MESSAGE = "Place type must be one of: living, moving, food, shopping, other";
    public static final String DEFAULT = "other";

    private TripStopTypes() {}
}
