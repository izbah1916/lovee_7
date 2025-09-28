package org.ren1kron;

import java.io.Serializable;

public class Coordinates implements Validatable, Serializable {
    private Long x;     // <= 579, not null
    private Double y;   // not null

    public Coordinates() {}

    public Coordinates(Long x, Double y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean validate() {
        if (x == null || x > 579L) return false;
        if (y == null) return false;
        return true;
    }

    public Long getX() { return x; }
    public void setX(Long x) { this.x = x; }
    public Double getY() { return y; }
    public void setY(Double y) { this.y = y; }

    @Override
    public String toString() {
        return "Coordinates{x=" + x + ", y=" + y + "}";
    }
}
