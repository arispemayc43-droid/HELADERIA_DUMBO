package com.dumbo.patrones.decorator;

/**
 * PATRÓN DECORATOR: cada sabor o topping envuelve a la copa y le suma descripción y precio.
 * Se pueden apilar en cualquier orden: new ConTopping(new ConSabor(base, ...), ...).
 */
public abstract class CopaDecorator implements Copa {

    protected final Copa copa;

    protected CopaDecorator(Copa copa) {
        this.copa = copa;
    }
}
