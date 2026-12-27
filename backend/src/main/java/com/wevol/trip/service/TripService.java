package com.wevol.trip.service;

import com.wevol.config.AppConstants;
import com.wevol.exception.AppException;
import com.wevol.trip.dto.*;
import com.wevol.trip.entity.Trip;
import com.wevol.trip.entity.TripChecklistItem;
import com.wevol.trip.entity.TripStop;
import com.wevol.trip.repository.TripChecklistItemRepository;
import com.wevol.trip.repository.TripRepository;
import com.wevol.trip.repository.TripStopRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class TripService {

    private final TripRepository tripRepository;
    private final TripStopRepository stopRepository;
    private final TripChecklistItemRepository checklistRepository;

    public TripService(TripRepository tripRepository,
                       TripStopRepository stopRepository,
                       TripChecklistItemRepository checklistRepository) {
        this.tripRepository = tripRepository;
        this.stopRepository = stopRepository;
        this.checklistRepository = checklistRepository;
    }

    @Transactional(readOnly = true)
    public List<TripResponse> findAll() {
        return tripRepository.findByCoupleIdOrderByStartDateDescCreatedAtDesc(AppConstants.COUPLE_ID)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TripResponse findById(UUID id) {
        return toResponse(requireTrip(id));
    }

    public TripResponse create(CreateTripRequest request) {
        Trip trip = new Trip();
        trip.setCoupleId(AppConstants.COUPLE_ID);
        trip.setCreatedBy(AppConstants.USER_ID);
        applyTripFields(trip, request.name(), request.startDate(), request.endDate(),
                request.status(), request.budget(), request.currency(), request.notes());
        tripRepository.save(trip);
        return toResponse(trip);
    }

    public TripResponse update(UUID id, UpdateTripRequest request) {
        Trip trip = requireTrip(id);
        applyTripFields(trip, request.name(), request.startDate(), request.endDate(),
                request.status(), request.budget(), request.currency(), request.notes());
        tripRepository.save(trip);
        return toResponse(trip);
    }

    public void delete(UUID id) {
        tripRepository.delete(requireTrip(id));
    }

    public TripStopResponse addStop(UUID tripId, CreateTripStopRequest request) {
        Trip trip = requireTrip(tripId);
        int nextPosition = stopRepository.findMaxPositionByTripIdAndDayNumber(tripId, request.dayNumber()) + 1;
        TripStop stop = new TripStop();
        stop.setTrip(trip);
        stop.setDayNumber(request.dayNumber());
        stop.setPosition(nextPosition);
        applyStopFields(stop, request.time(), request.placeName(), request.placeType(),
                request.address(), request.notes(), request.cost(), request.currency());
        stopRepository.save(stop);
        return toStopResponse(stop);
    }

    public TripStopResponse updateStop(UUID tripId, UUID stopId, UpdateTripStopRequest request) {
        requireTrip(tripId);
        TripStop stop = stopRepository.findByIdAndTripId(stopId, tripId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Stop not found"));
        Integer targetDay = request.dayNumber();
        int previousDay = stop.getDayNumber();
        boolean movingDay = targetDay != null && targetDay != previousDay;
        if (movingDay) {
            // Append to the end of the target day; the drag path is what fine-tunes position.
            stop.setDayNumber(targetDay);
            stop.setPosition(stopRepository.findMaxPositionByTripIdAndDayNumber(tripId, targetDay) + 1);
        }
        applyStopFields(stop, request.time(), request.placeName(), request.placeType(),
                request.address(), request.notes(), request.cost(), request.currency());
        stopRepository.save(stop);
        if (movingDay) {
            recompactDay(tripId, previousDay);
        }
        return toStopResponse(stop);
    }

    public void deleteStop(UUID tripId, UUID stopId) {
        requireTrip(tripId);
        TripStop stop = stopRepository.findByIdAndTripId(stopId, tripId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Stop not found"));
        stopRepository.delete(stop);
    }

    public void deleteDay(UUID tripId, int dayNumber) {
        requireTrip(tripId);
        stopRepository.deleteByTripIdAndDayNumber(tripId, dayNumber);
    }

    public void reorderStops(UUID tripId, ReorderStopsRequest request) {
        requireTrip(tripId);
        int dayNumber = request.dayNumber();
        if (dayNumber < 1) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Day number must be at least 1");
        }
        List<UUID> stopIds = request.stopIds();
        // Any day a stop is dragged out of must be recompacted so its positions stay contiguous.
        Set<Integer> sourceDays = new HashSet<>();
        for (int i = 0; i < stopIds.size(); i++) {
            TripStop stop = stopRepository.findByIdAndTripId(stopIds.get(i), tripId)
                    .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Stop not found"));
            if (stop.getDayNumber() != dayNumber) {
                sourceDays.add(stop.getDayNumber());
            }
            stop.setDayNumber(dayNumber);
            stop.setPosition(i);
            stopRepository.save(stop);
        }
        for (int sourceDay : sourceDays) {
            recompactDay(tripId, sourceDay);
        }
    }

    // Rewrites a day's stop positions to a contiguous 0..n-1, preserving current order.
    private void recompactDay(UUID tripId, int dayNumber) {
        List<TripStop> stops = stopRepository.findByTripIdAndDayNumberOrderByPositionAsc(tripId, dayNumber);
        for (int i = 0; i < stops.size(); i++) {
            stops.get(i).setPosition(i);
        }
        stopRepository.saveAll(stops);
    }

    // --- Preparation checklist ---

    @Transactional(readOnly = true)
    public List<TripChecklistItemResponse> findChecklist(UUID tripId) {
        requireTrip(tripId);
        return checklistRepository.findByTripIdOrderByPositionAsc(tripId)
                .stream().map(this::toChecklistItemResponse).toList();
    }

    public TripChecklistItemResponse addChecklistItem(UUID tripId, CreateChecklistItemRequest request) {
        Trip trip = requireTrip(tripId);
        int nextPosition = checklistRepository.findMaxPositionByTripId(tripId) + 1;
        TripChecklistItem item = newChecklistItem(trip, request, nextPosition);
        checklistRepository.save(item);
        return toChecklistItemResponse(item);
    }

    public List<TripChecklistItemResponse> addChecklistItems(UUID tripId, BulkCreateChecklistItemsRequest request) {
        Trip trip = requireTrip(tripId);
        int nextPosition = checklistRepository.findMaxPositionByTripId(tripId) + 1;
        List<TripChecklistItem> created = new ArrayList<>();
        for (CreateChecklistItemRequest itemRequest : request.items()) {
            created.add(newChecklistItem(trip, itemRequest, nextPosition++));
        }
        checklistRepository.saveAll(created);
        return created.stream().map(this::toChecklistItemResponse).toList();
    }

    public TripChecklistItemResponse updateChecklistItem(UUID tripId, UUID itemId,
                                                         UpdateChecklistItemRequest request) {
        requireTrip(tripId);
        TripChecklistItem item = requireChecklistItem(tripId, itemId);
        if (request.title() != null) {
            String title = request.title().trim();
            if (title.isEmpty()) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Title is required");
            }
            item.setTitle(title);
        }
        if (request.category() != null) {
            String category = request.category().trim();
            item.setCategory(category.isEmpty() ? null : category);
        }
        if (request.isDone() != null) {
            item.setDone(request.isDone());
        }
        checklistRepository.saveAndFlush(item);
        return toChecklistItemResponse(item);
    }

    public void deleteChecklistItem(UUID tripId, UUID itemId) {
        requireTrip(tripId);
        checklistRepository.delete(requireChecklistItem(tripId, itemId));
    }

    public void reorderChecklist(UUID tripId, ReorderChecklistRequest request) {
        requireTrip(tripId);
        List<UUID> itemIds = request.itemIds();
        for (int i = 0; i < itemIds.size(); i++) {
            final int pos = i;
            checklistRepository.findByIdAndTripId(itemIds.get(i), tripId).ifPresent(item -> {
                item.setPosition(pos);
                checklistRepository.save(item);
            });
        }
    }

    private TripChecklistItem newChecklistItem(Trip trip, CreateChecklistItemRequest request, int position) {
        TripChecklistItem item = new TripChecklistItem();
        item.setTrip(trip);
        item.setTitle(request.title().trim());
        item.setCategory(request.category());
        item.setDone(false);
        item.setPosition(position);
        return item;
    }

    private TripChecklistItem requireChecklistItem(UUID tripId, UUID itemId) {
        return checklistRepository.findByIdAndTripId(itemId, tripId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Checklist item not found"));
    }

    private Trip requireTrip(UUID tripId) {
        return tripRepository.findByIdAndCoupleId(tripId, AppConstants.COUPLE_ID)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Trip not found"));
    }

    private void applyTripFields(Trip trip, String name, LocalDate startDate, LocalDate endDate,
                                  String status, BigDecimal budget, String currency, String notes) {
        trip.setName(name.trim());
        trip.setStartDate(startDate);
        trip.setEndDate(endDate);
        if (status != null) trip.setStatus(status);
        trip.setBudget(budget);
        if (currency != null) trip.setCurrency(currency);
        trip.setNotes(notes);
    }

    private void applyStopFields(TripStop stop, String time, String placeName, String placeType,
                                  String address, String notes, BigDecimal cost, String currency) {
        stop.setTime(time);
        stop.setPlaceName(placeName.trim());
        stop.setPlaceType(placeType == null ? TripStopTypes.DEFAULT : placeType);
        stop.setAddress(address);
        stop.setNotes(notes);
        stop.setCost(cost);
        if (currency != null) stop.setCurrency(currency);
    }

    private TripResponse toResponse(Trip trip) {
        List<TripStopResponse> stops = trip.getStops().stream().map(this::toStopResponse).toList();
        List<TripChecklistItemResponse> checklist = trip.getChecklistItems().stream()
                .map(this::toChecklistItemResponse).toList();
        return new TripResponse(trip.getId(), trip.getCoupleId(), trip.getCreatedBy(),
                trip.getName(), trip.getStartDate(), trip.getEndDate(),
                trip.getStatus(), trip.getNotes(), trip.getBudget(), trip.getCurrency(),
                stops, checklist, trip.getCreatedAt(), trip.getUpdatedAt());
    }

    private TripChecklistItemResponse toChecklistItemResponse(TripChecklistItem item) {
        return new TripChecklistItemResponse(item.getId(), item.getTrip().getId(),
                item.getTitle(), item.getCategory(), item.isDone(), item.getPosition(),
                item.getCreatedAt(), item.getUpdatedAt());
    }

    private TripStopResponse toStopResponse(TripStop stop) {
        return new TripStopResponse(stop.getId(), stop.getTrip().getId(),
                stop.getDayNumber(), stop.getTime(), stop.getPlaceName(), stop.getPlaceType(),
                stop.getAddress(), stop.getNotes(), stop.getCost(), stop.getCurrency(),
                stop.getPosition(), stop.getCreatedAt());
    }
}
