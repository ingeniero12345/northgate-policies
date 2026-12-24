package com.northgate.policies.common;

import java.sql.Connection;
import java.sql.SQLException;
import org.h2.api.Trigger;

/** Makes a table append-only: the database itself refuses to change recorded history (NFR1). */
public class AppendOnlyTrigger implements Trigger {

    private String table;

    @Override
    public void init(Connection connection, String schema, String trigger, String table, boolean before, int type) {
        this.table = table;
    }

    @Override
    public void fire(Connection connection, Object[] oldRow, Object[] newRow) throws SQLException {
        throw new SQLException(table + " is append-only: rows cannot be changed or deleted");
    }
}
