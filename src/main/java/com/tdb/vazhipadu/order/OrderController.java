package com.tdb.vazhipadu.order;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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

    @GetMapping("/api/orders/{id}")
    public OrderResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
