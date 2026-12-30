package com.codealpha.gradetracker.config;

import java.sql.*;
import java.util.*;

/** Thin helper over ONE connection. Parameterised SQL only; never concatenate user input. */
public final class Db {
    @FunctionalInterface
    public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    private final Connection conn;

    Db(Connection conn) { this.conn = conn; }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
        try (PreparedStatement ps = prepare(sql, args); ResultSet rs = ps.executeQuery()) {
            List<T> out = new ArrayList<>();
            while (rs.next()) out.add(mapper.map(rs));
            return out;
        } catch (SQLException e) { throw new DataAccessException(e); }
    }

    public int update(String sql, Object... args) {
        try (PreparedStatement ps = prepare(sql, args)) { return ps.executeUpdate(); }
        catch (SQLException e) { throw new DataAccessException(e); }
    }

    /** Runs an INSERT and returns the new row id. */
    public long insert(String sql, Object... args) {
        update(sql, args);
        return query("SELECT last_insert_rowid()", rs -> rs.getLong(1)).get(0);
    }

    /** For DDL and other constant statements. */
    public void execute(String sql) {
        try (Statement st = conn.createStatement()) { st.execute(sql); }
        catch (SQLException e) { throw new DataAccessException(e); }
    }

    private PreparedStatement prepare(String sql, Object[] args) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps;
        } catch (SQLException e) { ps.close(); throw e; }
    }
}
