package org.ren1kron;

import java.sql.*;
import java.util.Date;

public class DbMapper {

    /** Чтение City из ResultSet – имена колонок совпадают со схемой. */
    public static City mapCity(ResultSet rs) throws SQLException {
        City c = new City();

        c.setId(rs.getInt("id"));
        c.setName(rs.getString("name"));

        c.setCoordinates(new Coordinates(
                rs.getLong("coord_x"),
                rs.getDouble("coord_y")
        ));

        Timestamp created = rs.getTimestamp("creation_date");
        c.setCreationDate(created == null ? null : new Date(created.getTime()));

        c.setArea(rs.getInt("area"));
        c.setPopulation(rs.getLong("population"));

        // meters_above_sea_level (REAL, nullable)
        Object maslObj = rs.getObject("meters_above_sea_level");
        c.setMetersAboveSeaLevel(maslObj == null ? null : ((Number) maslObj).floatValue());

        c.setPopulationDensity(rs.getInt("population_density"));
        c.setAgglomeration(rs.getFloat("agglomeration"));

        c.setGovernment(Government.valueOf(rs.getString("government")));

        long height = rs.getLong("gov_height"); // NOT NULL
        Timestamp gb = rs.getTimestamp("gov_birthday"); // nullable

        c.setGovernor(new Human(height, gb == null ? null : new Date(gb.getTime())));

        c.setOwnerId(rs.getLong("owner_id"));

        return c;
    }

    /** Заполнение INSERT для cities — порядок должен соответствовать SQL в CollectionManager.add(). */
    public static void fillInsertCity(PreparedStatement ps, City c, long userId) throws SQLException {
        int k = 1;

        ps.setString(k++, c.getName());
        ps.setLong(k++, c.getCoordinates().getX());
        ps.setDouble(k++, c.getCoordinates().getY());
        // creation_date не ставим — БД подставит DEFAULT now()

        ps.setInt(k++, c.getArea());
        ps.setLong(k++, c.getPopulation());

        if (c.getMetersAboveSeaLevel() != null) ps.setFloat(k++, c.getMetersAboveSeaLevel());
        else ps.setNull(k++, Types.REAL);

        ps.setInt(k++, c.getPopulationDensity());
        ps.setFloat(k++, c.getAgglomeration());

        // ENUM government_enum: надёжный способ — Types.OTHER
        ps.setObject(k++, c.getGovernment().name(), Types.OTHER);

        ps.setLong(k++, c.getGovernor().getHeight());

        if (c.getGovernor().getBirthday() != null)
            ps.setTimestamp(k++, new Timestamp(c.getGovernor().getBirthday().getTime()));
        else
            ps.setNull(k++, Types.TIMESTAMP);

        ps.setLong(k, userId);
    }
}
