package com.tdb.vazhipadu.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** A devotee's order at a temple. Named TempleOrder because ORDER is a reserved word in SQL and JPQL. */
@Entity
@Table(name = "orders")
public class TempleOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "temple_id", nullable = false, updatable = false)
    private Long templeId;

    private String devoteeName;

    private String devoteePhone;

    @Enumerated(EnumType.STRING)
    private Nakshatra nakshatra;

    /** The date the ritual is performed (chosen by the devotee). */
    private LocalDate bookingDate;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private BigDecimal totalAmount;

    /** When the order was placed, in UTC. */
    private Instant placedAt;

    /** When staff cancelled the order; null while confirmed. */
    private Instant cancelledAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected TempleOrder() {
    }

    public TempleOrder(Long templeId, String devoteeName, String devoteePhone, Nakshatra nakshatra,
                       LocalDate bookingDate, Instant placedAt) {
        this.templeId = templeId;
        this.devoteeName = devoteeName;
        this.devoteePhone = devoteePhone;
        this.nakshatra = nakshatra;
        this.bookingDate = bookingDate;
        this.placedAt = placedAt;
        this.status = OrderStatus.CONFIRMED;
        this.totalAmount = BigDecimal.ZERO;
    }

    /** Adds a line and keeps the total in step, so the total is always the sum of its lines. */
    public void addLine(Long offeringId, BigDecimal unitPrice, int quantity) {
        OrderLine line = new OrderLine(this, offeringId, unitPrice, quantity);
        lines.add(line);
        totalAmount = totalAmount.add(line.getLineTotal());
    }

    public Long getId() {
        return id;
    }

    public Long getTempleId() {
        return templeId;
    }

    public String getDevoteeName() {
        return devoteeName;
    }

    public String getDevoteePhone() {
        return devoteePhone;
    }

    public Nakshatra getNakshatra() {
        return nakshatra;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public List<OrderLine> getLines() {
        return lines;
    }
}
