package com.cateringbox.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "quantity_changes", indexes = @Index(columnList = "order_id"))
public class QuantityChange {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;
  @Column(name = "order_id", nullable = false)
  public Long orderId;
  public int oldQuantity;
  public int newQuantity;
  public int addedQuantity;
  public int fee;
  public LocalDate createdAt;
}
