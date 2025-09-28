package org.ren1kron;

import java.io.Serializable;
import java.util.Date;

public class Human implements Validatable, Serializable {
    private Long height;     // > 0
    private Date birthday;   // может быть null

    public Human() {}

    public Human(Long height, Date birthday) {
        this.height = height;
        this.birthday = birthday;
    }

    @Override
    public boolean validate() {
        return height != null && height > 0;
    }

    public Long getHeight() { return height; }
    public void setHeight(Long height) { this.height = height; }
    public Date getBirthday() { return birthday; }
    public void setBirthday(Date birthday) { this.birthday = birthday; }

    @Override
    public String toString() {
        return "Human{height=" + height + ", birthday=" + birthday + "}";
    }
}
