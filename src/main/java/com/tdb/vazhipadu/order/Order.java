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
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.temple.Temple;

/** A devotee's booking of one or more offerings for a date. The table is {@code orders} (ORDER is reserved). */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "temple_id")
    private Temple temple;

    @Column(nullable = false)
    private LocalDate bookingDate;

    @Column(nullable = false, length = 200)
    private String devoteeName;

    @Column(nullable = false, length = 10)
    private String devoteePhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Nakshatra nakshatra;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private Instant placedAt;

    private Instant cancelledAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {
        // for JPA
    }

    public Order(Temple temple, LocalDate bookingDate, String devoteeName, String devoteePhone,
                 Nakshatra nakshatra, Instant placedAt) {
        this.temple = temple;
        this.bookingDate = bookingDate;
        this.devoteeName = devoteeName;
        this.devoteePhone = devoteePhone;
        this.nakshatra = nakshatra;
        this.placedAt = placedAt;
        this.status = OrderStatus.CONFIRMED;
        this.totalAmount = BigDecimal.ZERO;
    }

    /** Adds a line priced at the offering's current price and keeps the order total in step. */
    public void addLine(Offering offering, int quantity) {
        OrderLine line = new OrderLine(this, offering, quantity);
        lines.add(line);
        totalAmount = totalAmount.add(line.getLineTotal());
    }

    /** Soft cancel: the order stays for the audit trail but no longer counts toward limits or collections. */
    public void cancel(Instant at) {
        if (status == OrderStatus.CANCELLED) {
            throw new BusinessRuleException("ORDER_ALREADY_CANCELLED", "Order " + id + " is already cancelled");
        }
        status = OrderStatus.CANCELLED;
        cancelledAt = at;
    }

    public Long getId() {
        return id;
    }

    public Temple getTemple() {
        return temple;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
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
