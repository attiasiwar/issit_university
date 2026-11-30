package com.campusflow.repository;

import com.campusflow.entity.*;
import com.campusflow.database.Database;

import java.sql.*;
import java.util.*;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Creates the new tables at startup. Your existing tables are not modified. */
public class SchemaRepository {
    public void createMissingTables() throws SQLException, IOException {
        try (InputStream in = SchemaRepository.class.getResourceAsStream("/extra_tables.sql");
             Connection c = Database.connect(); Statement st = c.createStatement()) {
            for (String sql : new String(in.readAllBytes(), StandardCharsets.UTF_8).split(";")) {
                if (!sql.isBlank()) st.execute(sql);
            }
        }
    }
}
