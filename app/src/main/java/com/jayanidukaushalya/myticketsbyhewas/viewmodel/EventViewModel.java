package com.jayanidukaushalya.myticketsbyhewas.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.jayanidukaushalya.myticketsbyhewas.data.model.Event;
import com.jayanidukaushalya.myticketsbyhewas.data.repository.EventRepository;

import java.util.ArrayList;
import java.util.List;

public class EventViewModel extends AndroidViewModel {

    private static final int PAGE_SIZE = 8;

    private final EventRepository eventRepository;

    private int currentPage = 1;
    private int totalItems  = 0;
    private boolean isLastPage = false;

    private String searchQuery     = null;
    private final List<String> eventTypeFilter = new ArrayList<>();
    private String scheduleTypeFilter = null;
    private String dateFromFilter = null;
    private String dateToFilter   = null;

    private final MutableLiveData<List<Event>> events       = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Event>       selectedEvent = new MutableLiveData<>();
    private final MutableLiveData<Boolean>     isLoading    = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean>     isLoadingMore = new MutableLiveData<>(false);
    private final MutableLiveData<String>      errorMessage = new MutableLiveData<>();

    private final MutableLiveData<List<Event>>  pageSink  = new MutableLiveData<>();
    private final MutableLiveData<Integer>      totalSink = new MutableLiveData<>();

    public EventViewModel(@NonNull Application application) {
        super(application);
        eventRepository = new EventRepository();

        pageSink.observeForever(page -> {
            if (page == null) return;
            if (currentPage == 1) {
                events.postValue(new ArrayList<>(page));
            } else {
                List<Event> existing = events.getValue();
                List<Event> merged = new ArrayList<>(existing != null ? existing : new ArrayList<>());
                merged.addAll(page);
                events.postValue(merged);
            }
            isLoading.postValue(false);
            isLoadingMore.postValue(false);
        });

        totalSink.observeForever(total -> {
            if (total == null) return;
            totalItems = total;
            List<Event> current = events.getValue();
            isLastPage = (current != null && current.size() >= totalItems);
        });

        errorMessage.observeForever(msg -> {
            if (msg != null) {
                isLoading.postValue(false);
                isLoadingMore.postValue(false);
            }
        });
    }

    public void refresh() {
        currentPage = 1;
        totalItems  = 0;
        isLastPage  = false;
        isLoading.setValue(true);
        errorMessage.setValue(null);
        fetchPage(1);
    }

    public void loadNextPage() {
        Boolean loading = isLoading.getValue();
        Boolean loadingMore = isLoadingMore.getValue();
        if (Boolean.TRUE.equals(loading) || Boolean.TRUE.equals(loadingMore) || isLastPage) return;
        currentPage++;
        isLoadingMore.setValue(true);
        fetchPage(currentPage);
    }

    public void setSearch(@Nullable String query) {
        searchQuery = (query == null || query.trim().isEmpty()) ? null : query.trim();
        refresh();
    }

    public void toggleEventTypeFilter(String eventType, boolean enabled) {
        if (enabled) {
            if (!eventTypeFilter.contains(eventType)) {
                eventTypeFilter.add(eventType);
            }
        } else {
            eventTypeFilter.remove(eventType);
        }
        refresh();
    }

    public void setScheduleTypeFilter(@Nullable String scheduleType) {
        scheduleTypeFilter = scheduleType;
        refresh();
    }

    public void setDateRange(@Nullable Long startMs, @Nullable Long endMs) {
        java.text.SimpleDateFormat sdf =
            new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US);
        sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));

        dateFromFilter = (startMs != null) ? sdf.format(new java.util.Date(startMs)) : null;
        dateToFilter = (endMs != null) ? sdf.format(new java.util.Date(endMs)) : null;
        refresh();
    }

    public void clearDateRange() {
        dateFromFilter = null;
        dateToFilter = null;
        refresh();
    }

    public void loadEventById(String eventId) {
        isLoading.setValue(true);
        errorMessage.setValue(null);
        eventRepository.fetchEventById(eventId, selectedEvent, errorMessage);
        selectedEvent.observeForever(result -> isLoading.postValue(false));
        errorMessage.observeForever(error -> { if (error != null) isLoading.postValue(false); });
    }

    public LiveData<List<Event>> getEvents()       { return events; }
    public LiveData<Event> getSelectedEvent()      { return selectedEvent; }
    public LiveData<Boolean> getIsLoading()        { return isLoading; }
    public LiveData<Boolean> getIsLoadingMore()    { return isLoadingMore; }
    public LiveData<String> getErrorMessage()      { return errorMessage; }
    public boolean isLastPage()                    { return isLastPage; }
    public String getSearchQuery()                 { return searchQuery; }
    public List<String> getEventTypeFilter()       { return eventTypeFilter; }
    public String getScheduleTypeFilter()          { return scheduleTypeFilter; }
    public String getDateFromFilter()              { return dateFromFilter; }
    public String getDateToFilter()                { return dateToFilter; }

    private void fetchPage(int page) {
        eventRepository.fetchEvents(
                page,
                searchQuery,
                eventTypeFilter,
                scheduleTypeFilter,
                dateFromFilter,
                dateToFilter,
                pageSink,
                totalSink,
                errorMessage
        );
    }
}
