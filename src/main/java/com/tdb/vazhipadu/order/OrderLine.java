package com.tdb.vazhipadu.order;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** One offering in an order. The unit price is a snapshot, so later price edits don't change past orders. */
@Entity
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private TempleOrder order;

    @Column(name = "offering_id", nullable = false)
    private Long offeringId;

    private BigDecimal unitPrice;

    private int quantity;

    private BigDecimal lineTotal;

    protected OrderLine() {
    }

    OrderLine(TempleOrder order, Long offeringId, BigDecimal unitPrice, int quantity) {
        this.order = order;
        this.offeringId = offeringId;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() {
        return id;
    }

    public Long getOfferingId() {
        return offeringId;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
