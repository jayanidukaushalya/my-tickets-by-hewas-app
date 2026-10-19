package com.jayanidukaushalya.myticketsbyhewas.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class Event {

    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    @SerializedName("description")
    private String description;

    @SerializedName("image")
    private String image;

    @SerializedName("eventType")
    private String eventType;

    @SerializedName("scheduleType")
    private String scheduleType;

    @SerializedName("languages")
    private String languages;

    @SerializedName("eventDates")
    private List<EventDate> eventDates;

    @SerializedName("location")
    private EventLocation location;

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getImage() { return image; }
    public String getEventType() { return eventType; }
    public String getScheduleType() { return scheduleType; }
    public String getLanguages() { return languages; }
    public List<EventDate> getEventDates() { return eventDates; }
    public EventLocation getLocation() { return location; }

    public String getFirstDate() {
        if (eventDates == null || eventDates.isEmpty()) return null;
        return eventDates.get(0).getDate();
    }

    public String getLastDate() {
        List<String> unique = getUniqueDates();
        if (unique.isEmpty()) return null;
        return unique.get(unique.size() - 1);
    }

    private List<String> getUniqueDates() {
        List<String> unique = new java.util.ArrayList<>();
        if (eventDates == null) return unique;
        for (EventDate d : eventDates) {
            String date = d.getDate();
            if (date != null && !unique.contains(date)) unique.add(date);
        }
        return unique;
    }

    public String getFirstStartTime() {
        if (eventDates == null || eventDates.isEmpty()) return null;
        List<EventTimeSlot> slots = eventDates.get(0).getTimeSlots();
        if (slots == null || slots.isEmpty()) return null;
        return slots.get(0).getStartTime();
    }

    public String getVenueName() {
        return location != null ? location.getVenue() : null;
    }

    public String getVenueAddress() {
        return location != null ? location.getAddress() : null;
    }

    public double getLowestPrice() {
        if (eventDates == null) return 0;
        double min = Double.MAX_VALUE;
        boolean found = false;
        for (EventDate date : eventDates) {
            if (date.getTimeSlots() == null) continue;
            for (EventTimeSlot slot : date.getTimeSlots()) {
                if (slot.getTickets() == null) continue;
                for (EventTicket ticket : slot.getTickets()) {
                    double p = ticket.getPriceAsDouble();
                    if (p < min) { min = p; found = true; }
                }
            }
        }
        return found ? min : 0;
    }

    public boolean isFree() { return getLowestPrice() <= 0; }

    public boolean hasMultiplePrices() {
        if (eventDates == null) return false;
        double firstPrice = -1;
        for (EventDate date : eventDates) {
            if (date.getTimeSlots() == null) continue;
            for (EventTimeSlot slot : date.getTimeSlots()) {
                if (slot.getTickets() == null) continue;
                for (EventTicket ticket : slot.getTickets()) {
                    double p = ticket.getPriceAsDouble();
                    if (firstPrice < 0) {
                        firstPrice = p;
                    } else if (Math.abs(p - firstPrice) > 0.01) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
