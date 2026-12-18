package com.tdb.vazhipadu.offering;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Offering {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "temple_id", nullable = false, updatable = false)
    private Long templeId;

    private String name;

    private BigDecimal price;

    private boolean active;

    /** Max quantity bookable per booking date; null means unlimited. */
    private Integer dailyLimit;

    protected Offering() {
    }

    public Offering(Long templeId, String name, BigDecimal price, boolean active) {
        this(templeId, name, price, active, null);
    }

    public Offering(Long templeId, String name, BigDecimal price, boolean active, Integer dailyLimit) {
        this.templeId = templeId;
        this.name = name;
        this.price = price;
        this.active = active;
        this.dailyLimit = dailyLimit;
    }

    public void update(String name, BigDecimal price, boolean active, Integer dailyLimit) {
        this.name = name;
        this.price = price;
        this.active = active;
        this.dailyLimit = dailyLimit;
    }

    public Integer getDailyLimit() {
        return dailyLimit;
    }

    public Long getId() {
        return id;
    }

    public Long getTempleId() {
        return templeId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isActive() {
        return active;
    }
}
