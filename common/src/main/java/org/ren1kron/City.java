package org.ren1kron;

import java.io.Serializable;
import java.util.Date;

public class City implements Validatable, Serializable, Comparable<City> {
    private Integer id;                    // > 0, unique, генерируется БД
    private String name;                   // not null, not empty
    private Coordinates coordinates;       // not null
    private Date creationDate;             // not null, генерируется автоматически
    private Integer area;                  // > 0, not null
    private Long population;               // > 0, not null
    private Float metersAboveSeaLevel;     // может быть null
    private int populationDensity;         // > 0
    private float agglomeration;           // примитив (пусть будет >= 0, но ТЗ не требует)
    private Government government;         // not null
    private Human governor;                // not null

    // владелец (требование ТЗ)
    private long ownerId;

    public City() {}

    @Override
    public boolean validate() {
        if (name == null || name.isEmpty()) return false;
        if (coordinates == null || !coordinates.validate()) return false;
        if (creationDate == null) return false;
        if (area == null || area <= 0) return false;
        if (population == null || population <= 0) return false;
        if (populationDensity <= 0) return false;
        if (government == null) return false;
        if (governor == null || !governor.validate()) return false;
        return true;
    }

    @Override
    public int compareTo(City o) {
        int byDensity = Integer.compare(this.populationDensity, o.populationDensity);
        if (byDensity != 0) return byDensity;
        // tie-breaker — id по возрастанию, null считаем «бесконечным хвостом»
        int thisId = this.id == null ? Integer.MAX_VALUE : this.id;
        int thatId = o.id == null ? Integer.MAX_VALUE : o.id;
        return Integer.compare(thisId, thatId);
    }

    // getters/setters

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Coordinates getCoordinates() { return coordinates; }
    public void setCoordinates(Coordinates coordinates) { this.coordinates = coordinates; }

    public Date getCreationDate() { return creationDate; }
    public void setCreationDate(Date creationDate) { this.creationDate = creationDate; }

    public Integer getArea() { return area; }
    public void setArea(Integer area) { this.area = area; }

    public Long getPopulation() { return population; }
    public void setPopulation(Long population) { this.population = population; }

    public Float getMetersAboveSeaLevel() { return metersAboveSeaLevel; }
    public void setMetersAboveSeaLevel(Float metersAboveSeaLevel) { this.metersAboveSeaLevel = metersAboveSeaLevel; }

    public int getPopulationDensity() { return populationDensity; }
    public void setPopulationDensity(int populationDensity) { this.populationDensity = populationDensity; }

    public float getAgglomeration() { return agglomeration; }
    public void setAgglomeration(float agglomeration) { this.agglomeration = agglomeration; }

    public Government getGovernment() { return government; }
    public void setGovernment(Government government) { this.government = government; }

    public Human getGovernor() { return governor; }
    public void setGovernor(Human governor) { this.governor = governor; }

    public long getOwnerId() { return ownerId; }
    public void setOwnerId(long ownerId) { this.ownerId = ownerId; }

    @Override
    public String toString() {
        return "City{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", coordinates=" + coordinates +
                ", creationDate=" + creationDate +
                ", area=" + area +
                ", population=" + population +
                ", metersAboveSeaLevel=" + metersAboveSeaLevel +
                ", populationDensity=" + populationDensity +
                ", agglomeration=" + agglomeration +
                ", government=" + government +
                ", governor=" + governor +
                ", ownerId=" + ownerId +
                '}';
    }
}
