package com.corvus.corvus_backend.controller;

import com.corvus.corvus_backend.dto.ApiResponse;
import com.corvus.corvus_backend.dto.EventDtoRequest;
import com.corvus.corvus_backend.dto.EventDtoResponse;
// import com.corvus.corvus_backend.dto.EventUpdateDtoRequest;
import com.corvus.corvus_backend.service.EventService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de eventos, bajo {@code /api/v1/events}. Las respuestas usan {@link ApiResponse}.
 */
@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService eventService;

    /**
     * Crea EventController con sus datos o dependencias.
     *
     * @param eventService lógica de eventos
     */
    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    /**
     * {@code GET /api/v1/events}: eventos ordenados por fecha y hora de inicio. Ruta pública: no requiere token.
     *
     * @return 200 con la lista
     */
    @GetMapping
    public ApiResponse<List<EventDtoResponse>> findAll() {
        return ApiResponse.ok(eventService.findAll());
    }

    /**
     * {@code GET /api/v1/events/{id}}: un evento. Ruta pública: no requiere token.
     *
     * @param id identificador del evento
     * @return 200 con el evento. Errores: 400 si el id no es un número, 404 si no existe
     */
    @GetMapping("/{id}")
    public ApiResponse<EventDtoResponse> findById(@PathVariable Integer id) {
        return ApiResponse.ok(eventService.findById(id));
    }

    /**
     * {@code POST /api/v1/events}: crea un evento.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param request cuerpo JSON del evento
     * @return 201 con el evento creado. Error: 400 si un dato no es válido o la hora final
     *         no es posterior a la inicial
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EventDtoResponse> create(@Valid @RequestBody EventDtoRequest request) {
        return ApiResponse.ok("Evento creado correctamente", eventService.create(request));
    }

    // edicion de eventos opcional
    // implementaci{on futura}
    // @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    // public ApiResponse<EventDtoResponse> update(@PathVariable Long id,
    //                                             @Valid @RequestBody EventUpdateDtoRequest request) {
    //     return ApiResponse.ok("Evento actualizado correctamente", eventService.update(id, request));
    // }

    /**
     * {@code DELETE /api/v1/events/{id}}: borra el evento definitivamente.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param id identificador del evento
     * @return 200 con {@code {success, message}}. Error: 404 si no existe
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        eventService.delete(id);
        return ApiResponse.message("Evento eliminado correctamente");
    }
}
