package com.corvus.corvus_backend.model;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Evento de la cafetería. Entidad de la tabla {@code events}.
 */
@Entity 
@Table (name = "events")
public class Event {
    // atributos
    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name="title",nullable = false, length = 150)
    private String title;

    @Column(name ="start_time", nullable = false)
    private LocalTime startTime;

    @Column(name="place", nullable = false, length = 200)
    private String place;

    @Column(name="end_time", nullable = false)
    private LocalTime endTime;

    @Column(name ="event_date",nullable = false)
    private LocalDate eventDate;

    /**
     * Constructor requerido por JPA.
     */
    protected Event(){}

    /**
     * Crea Event con sus datos o dependencias.
     *
     * @param title título
     * @param starTime hora de inicio
     * @param place lugar
     * @param evenDate fecha
     * @param endTime hora final
     */
    public Event(String title, LocalTime starTime, String place,
        LocalDate evenDate, LocalTime endTime){
        this.title= title;
        this.startTime = starTime;
        this.place= place;
        this.eventDate = evenDate;
        this.endTime = endTime;
    }

    // metodos

    /**
     * Asigna: título.
     *
     * @param title título
     */
    public void setTitle(String title) { this.title = title; }
    /**
     * Asigna: fecha.
     *
     * @param eventDate fecha
     */
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    /**
     * Asigna: hora de inicio.
     *
     * @param startTime hora de inicio
     */
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    /**
     * Asigna: hora final.
     *
     * @param endTime hora final
     */
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    /**
     * Asigna: lugar.
     *
     * @param place lugar
     */
    public void setPlace(String place) { this.place = place; }   

    /**
     * Devuelve: identificador.
     *
     * @return identificador
     */
    public Integer getId() { return id; }
    /**
     * Devuelve: título.
     *
     * @return título
     */
    public String getTitle() { return title; }
    /**
     * Devuelve: fecha.
     *
     * @return fecha
     */
    public LocalDate getEventDate() { return eventDate; }
    /**
     * Devuelve: hora de inicio.
     *
     * @return hora de inicio
     */
    public LocalTime getStartTime() { return startTime; }
    /**
     * Devuelve: hora final.
     *
     * @return hora final
     */
    public LocalTime getEndTime() { return endTime; }
    /**
     * Devuelve: lugar.
     *
     * @return lugar
     */
    public String getPlace() { return place; }
    
}
