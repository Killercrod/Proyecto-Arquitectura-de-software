package com.corvus.corvus_backend.service;

import com.corvus.corvus_backend.dto.EventDtoRequest;
import com.corvus.corvus_backend.dto.EventDtoResponse;
// import com.corvus.corvus_backend.dto.EventUpdateDtoRequest;
import com.corvus.corvus_backend.model.Event;
import com.corvus.corvus_backend.repository.EventRepository;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Lógica de eventos.
 */
@Service
public class EventService {

    private final EventRepository eventRepository;

    /**
     * Crea EventService con sus datos o dependencias.
     *
     * @param eventRepository acceso a eventos
     */
    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    /**
     * Lista los eventos.
     *
     * @return eventos ordenados por fecha y hora de inicio
     */
    @Transactional(readOnly = true)
    public List<EventDtoResponse> findAll() {
        return eventRepository.findAll(Sort.by("eventDate", "startTime"))
                .stream().map(this::toResponse).toList();
    }

    /**
     * Busca un evento.
     *
     * @param id identificador
     * @return el evento
     * @throws ResponseStatusException 404 si no existe
     */
    @Transactional(readOnly = true)
    public EventDtoResponse findById(Integer id) {
        return toResponse(getOrThrow(id));
    }

    /**
     * Crea un evento.
     *
     * @param request datos del evento
     * @return el evento creado
     * @throws ResponseStatusException 400 si la hora final no es posterior a la inicial
     */
    @Transactional
    public EventDtoResponse create(EventDtoRequest request) {
        validateTimes(request.startTime(), request.endTime());

        Event event = new Event(request.title().trim(), request.startTime(), 
                    request.location().trim(), request.date(), request.endTime());

        return toResponse(eventRepository.save(event));
    }

    // @Transactional
    // implementacion futura
    // public EventDtoResponse update(Long id, EventUpdateDtoRequest request) {}

    /**
     * Borra un evento.
     *
     * @param id identificador
     * @throws ResponseStatusException 404 si no existe
     */
    @Transactional
    public void delete(Integer id) {
        eventRepository.delete(getOrThrow(id));
    }

    private Event getOrThrow(Integer id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
    }

    private void validateTimes(LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La hora de finalización debe ser posterior a la de inicio");
        }
    }

    private EventDtoResponse toResponse(Event event) {
        return new EventDtoResponse(event.getId(), event.getTitle(), event.getPlace(),
                event.getEventDate(), event.getStartTime(), event.getEndTime());
    }
}
