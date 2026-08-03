package com.wevol.trip.dto;

import java.util.List;
import java.util.UUID;

/**
 * Reorders the stops of a single day. {@code stopIds} is the target day's full
 * ordered list; {@code dayNumber} is that target day. A stop id already on
 * another day is moved into this day, and the day it left is recompacted.
 */
public record ReorderStopsRequest(int dayNumber, List<UUID> stopIds) {}
