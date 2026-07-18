package com.coworking.api.domain;

/**
 * Tipos de espacio soportados. Modelado como enum (no texto libre) para
 * que el tipo sea un valor controlado y verificable en tiempo de
 * compilacion, y porque en la Fase 3 el patron Strategy va a usar este
 * valor para decidir la politica de calculo de tarifa aplicable.
 */
public enum SpaceType {
    SALA_REUNIONES,
    PUESTO_TRABAJO,
    OFICINA_PRIVADA
}