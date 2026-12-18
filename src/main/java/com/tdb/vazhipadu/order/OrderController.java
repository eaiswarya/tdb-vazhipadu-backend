package com.tdb.vazhipadu.order;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tdb.vazhipadu.order.OrderDtos.OrderPage;
import com.tdb.vazhipadu.order.OrderDtos.OrderRequest;
import com.tdb.vazhipadu.order.OrderDtos.OrderResponse;

@RestController
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping("/api/temples/{templeId}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@PathVariable Long templeId, @Validated @RequestBody OrderRequest req) {
        return service.place(templeId, req);
    }

    /** Newest first. To get the next page, pass the previous response's {@code nextCursor} as {@code cursor}. */
    @GetMapping("/api/temples/{templeId}/orders")
    public OrderPage search(@PathVariable Long templeId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam(required = false) OrderStatus status,
                            @RequestParam(required = false) @Pattern(regexp = "^[6-9]\\d{9}$",
                                    message = "must be a 10-digit Indian mobile number") String phone,
                            @RequestParam(required = false) @Min(1) Long cursor,
                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.search(templeId, date, status, phone, cursor, size);
    }

    @GetMapping("/api/orders/{id}")
    public OrderResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /** Staff cancellation. 409 if already cancelled or the booking date has passed. */
    @PostMapping("/api/orders/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }
}
