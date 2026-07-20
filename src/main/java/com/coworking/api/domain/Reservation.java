package com.coworking.api.domain;

import com.coworking.api.domain.state.ReservationState;
import com.coworking.api.domain.state.ReservationStateFactory;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "RESERVATION")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    // FetchType.LAZY explicito: el default de @ManyToOne en JPA es EAGER,
    // lo que traeria el Space/User completo en CADA consulta de reservas
    // aunque no se necesite, generando cargas innecesarias. El PDF pide
    // explicitamente evitar N+1 / cargas innecesarias.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SPACE_ID", nullable = false)
    private Space space;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_ID", nullable = false)
    private User user;

    @Column(name = "START_TIME", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "END_TIME", nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", length = 20, nullable = false)
    private ReservationStatus status;

    // Snapshot del costo calculado al momento de crear la reserva: no se
    // recalcula despues aunque cambie la tarifa del espacio (decision
    // documentada en el README).
    @Column(name = "TOTAL_COST", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now(ZoneId.systemDefault());
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now(ZoneId.systemDefault());
    }

    // ---- Puente con el patron State ----
    // Reservation actua como el "Context" del patron State (GoF): no
    // conoce las reglas de transicion, solo le delega la decision al
    // objeto de estado correspondiente y actualiza su campo persistido
    // con el resultado.

    public void confirm() {
        this.status = currentState().confirm().status();
    }

    public void cancel() {
        this.status = currentState().cancel().status();
    }

    public void complete() {
        this.status = currentState().complete().status();
    }

    private ReservationState currentState() {
        return ReservationStateFactory.from(this.status);
    }

    public void markPendingPayment() {
        this.status = currentState().markPendingPayment().status();
    }
}