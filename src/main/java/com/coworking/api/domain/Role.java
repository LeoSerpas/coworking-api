package com.coworking.api.domain;

/**
 * Roles soportados por el sistema.
 *
 * Se modela como enum (no como tabla Role/Permission) porque el alcance
 * de la Fase 1 solo requiere dos roles fijos: ADMIN y USER. Un enum es
 * mas simple, mas rapido de tener solido en el tiempo disponible, y
 * evita el riesgo de N+1 / fetch EAGER que aparece facilmente en
 * esquemas de permisos mas complejos (Role -> Permission -> Operation).
 *
 * Trade-off documentado: si mas adelante se necesitan permisos granulares
 * (ej. "puede crear espacios pero no eliminarlos"), este enum se puede
 * evolucionar a una entidad Role + Permission sin romper el contrato de
 * UserDetails, ya que getAuthorities() es el unico punto de contacto.
 */
public enum Role {
    ADMIN,
    USER
}