package com.campusflow.repository;

import com.campusflow.entity.*;
import com.campusflow.database.Database;
import java.sql.*;
import java.util.*;

final class Db {
    interface Mapper<T> { T map(ResultSet rs) throws SQLException; }

    static <T> List<T> query(String sql, Mapper<T> mapper, Object... params) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement st = c.prepareStatement(sql)) {
            bind(st, params);
            try (ResultSet rs = st.executeQuery()) {
                List<T> list = new ArrayList<>();
                while (rs.next()) list.add(mapper.map(rs));
                return list;
            }
        }
    }

    static int update(String sql, Object... params) throws SQLException {
        try (Connection c = Database.connect()) {
            return update(c, sql, params);
        }
    }

    static int update(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement st = c.prepareStatement(sql)) {
            bind(st, params);
            return st.executeUpdate();
        }
    }

    private static void bind(PreparedStatement st, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) st.setObject(i + 1, params[i]);
    }
}
