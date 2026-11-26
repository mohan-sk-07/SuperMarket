package com.supermarket.exception;

/** Thrown when a bill asks for more units than are in stock. */
public class InsufficientStockException extends Exception {
    public InsufficientStockException(String message) { super(message); }
}
