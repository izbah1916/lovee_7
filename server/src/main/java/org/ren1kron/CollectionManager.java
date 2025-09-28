package org.ren1kron;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.locks.*;

public class CollectionManager {
    private static CollectionManager instance;
    private final List<City> col = new ArrayList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final LocalDateTime lastInitTime;
    private LocalDateTime lastSaveTime;

    private CollectionManager() throws SQLException {
        this.lastInitTime = LocalDateTime.now();
        loadFromDb();
    }

    public static synchronized void init() throws SQLException {
        if (instance == null) {
            DatabaseManager.init();
            instance = new CollectionManager();
        }
    }

    public static CollectionManager getInstance() { return instance; }

    public LocalDateTime getLastInitTime() { return lastInitTime; }
    public LocalDateTime getLastSaveTime() { return lastSaveTime; }

    private void loadFromDb() throws SQLException {
        try (Connection c = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM cities");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) col.add(DbMapper.mapCity(rs));
        }
    }

    public List<City> getAll() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(col);
        } finally {
            lock.readLock().unlock();
        }
    }

    public City getById(int id) {
        lock.readLock().lock();
        try {
            return col.stream().filter(o -> Objects.equals(o.getId(), id)).findFirst().orElse(null);
        } finally {
            lock.readLock().unlock();
        }
    }

    /** INSERT: creation_date ставит БД (DEFAULT now()); читаем id и creation_date из RETURNING. */
    public boolean add(City city, long userId) throws SQLException {
        String sql = """
            INSERT INTO cities
              (name, coord_x, coord_y,
               area, population, meters_above_sea_level,
               population_density, agglomeration, government,
               gov_height, gov_birthday, owner_id)
            VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
            RETURNING id, creation_date
            """;
        lock.writeLock().lock();
        try (Connection c = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            DbMapper.fillInsertCity(ps, city, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    city.setId(rs.getInt("id"));
                    Timestamp ts = rs.getTimestamp("creation_date");
                    city.setCreationDate(new java.util.Date(ts.getTime()));
                    city.setOwnerId(userId);

                    col.add(city);
                    lastSaveTime = LocalDateTime.now();
                    return true;
                }
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** UPDATE с правильными колонками и ENUM через setObject(..., Types.OTHER). */
    public boolean update(int id, City city, long userId) throws SQLException {
        String sql = """
            UPDATE cities SET
              name=?, coord_x=?, coord_y=?,
              area=?, population=?, meters_above_sea_level=?,
              population_density=?, agglomeration=?,
              government=?, gov_height=?, gov_birthday=?
            WHERE id=? AND owner_id=?
            RETURNING id
            """;
        lock.writeLock().lock();
        try (Connection c = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            int k = 1;
            ps.setString(k++, city.getName());
            ps.setLong(k++, city.getCoordinates().getX());
            ps.setDouble(k++, city.getCoordinates().getY());
            ps.setInt(k++, city.getArea());
            ps.setLong(k++, city.getPopulation());

            if (city.getMetersAboveSeaLevel() != null) ps.setFloat(k++, city.getMetersAboveSeaLevel());
            else ps.setNull(k++, Types.REAL);

            ps.setInt(k++, city.getPopulationDensity());
            ps.setFloat(k++, city.getAgglomeration());

            // ENUM government_enum
            ps.setObject(k++, city.getGovernment().name(), Types.OTHER);

            ps.setLong(k++, city.getGovernor().getHeight());
            if (city.getGovernor().getBirthday() != null)
                ps.setTimestamp(k++, new Timestamp(city.getGovernor().getBirthday().getTime()));
            else
                ps.setNull(k++, Types.TIMESTAMP);

            ps.setInt(k++, id);
            ps.setLong(k,   userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    // В памяти заменяем старый объект новым (creationDate сохраняем)
                    for (int i = 0; i < col.size(); i++) {
                        if (Objects.equals(col.get(i).getId(), id)) {
                            City old = col.get(i);
                            city.setId(id);
                            city.setCreationDate(old.getCreationDate()); // неизменно
                            city.setOwnerId(userId);
                            col.set(i, city);
                            lastSaveTime = LocalDateTime.now();
                            return true;
                        }
                    }
                }
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean removeById(int id, long userId) throws SQLException {
        String sql = "DELETE FROM cities WHERE id = ? AND owner_id = ?";
        lock.writeLock().lock();
        try (Connection c = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setLong(2, userId);
            int affected = ps.executeUpdate();
            if (affected > 0) {
                col.removeIf(o -> Objects.equals(o.getId(), id));
                lastSaveTime = LocalDateTime.now();
                return true;
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Удаление по плотности только своих объектов; сначала определяем id в памяти. */
    public int removeAllByPopulationDensity(int density, long userId) throws SQLException {
        lock.writeLock().lock();
        try {
            List<Integer> ids = new ArrayList<>();
            for (City c : col) {
                if (c.getOwnerId() == userId && c.getPopulationDensity() == density) {
                    ids.add(c.getId());
                }
            }
            if (ids.isEmpty()) return 0;

            int removed = 0;
            String sql = "DELETE FROM cities WHERE id = ? AND owner_id = ?";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Integer rid : ids) {
                    ps.setInt(1, rid);
                    ps.setLong(2, userId);
                    removed += ps.executeUpdate();
                }
            }
            if (removed > 0) {
                col.removeIf(c -> c.getOwnerId() == userId && c.getPopulationDensity() == density);
                lastSaveTime = LocalDateTime.now();
            }
            return removed;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public City head() {
        lock.readLock().lock();
        try {
            if (col.isEmpty()) return null;
            return Collections.min(col);
        } finally {
            lock.readLock().unlock();
        }
    }

    public City removeHead(long userId) throws SQLException {
        lock.writeLock().lock();
        try {
            if (col.isEmpty()) return null;
            City first = Collections.min(col);
            if (first.getOwnerId() != userId) return null;
            if (removeById(first.getId(), userId)) return first;
            return null;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean addIfMax(City city, long userId) throws SQLException {
        lock.readLock().lock();
        City currentMax;
        try {
            currentMax = col.stream().max(City::compareTo).orElse(null);
        } finally {
            lock.readLock().unlock();
        }
        if (currentMax == null || city.compareTo(currentMax) > 0) {
            return add(city, userId);
        }
        return false;
    }

    public void save() {
        lock.writeLock().lock();
        try {
            lastSaveTime = LocalDateTime.now();
        } finally {
            lock.writeLock().unlock();
        }
    }
}
